package com.celoext.data

import com.celoext.Graph
import com.celoext.api.AgentInfo
import com.celoext.api.EventHub
import com.celoext.api.ModelInfo
import com.celoext.api.OpenCodeApi
import com.celoext.api.ProviderInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Connected providers, their models and agents: what model selection needs. */
class Catalog(private val api: OpenCodeApi, private val prefs: Prefs, private val events: EventHub) {
    val providers = MutableStateFlow<List<ProviderInfo>>(emptyList())
    val agents = MutableStateFlow<List<AgentInfo>>(emptyList())
    /** Built-in OpenCode slash commands that work locally in every chat. */
    val builtinCommands: List<com.celoext.api.NamedItem> = listOf(
        com.celoext.api.NamedItem("compact", "Compact and summarize session context", source = "builtin"),
        com.celoext.api.NamedItem("new", "Start a new chat session", source = "builtin"),
        com.celoext.api.NamedItem("clear", "Start a fresh chat session", source = "builtin"),
        com.celoext.api.NamedItem("undo", "Revert the last message and file changes", source = "builtin"),
        com.celoext.api.NamedItem("fork", "Fork this session into a new chat", source = "builtin"),
        com.celoext.api.NamedItem("diff", "Show file changes in this session", source = "builtin"),
        com.celoext.api.NamedItem("rename", "Rename this session (/rename new title)", source = "builtin"),
        com.celoext.api.NamedItem("models", "Switch active model", source = "builtin"),
        com.celoext.api.NamedItem("providers", "Manage AI providers and API keys", source = "builtin"),
        com.celoext.api.NamedItem("agents", "Switch active agent", source = "builtin"),
        com.celoext.api.NamedItem("skills", "Manage skills and commands", source = "builtin"),
        com.celoext.api.NamedItem("stop", "Stop the current generation", source = "builtin"),
        com.celoext.api.NamedItem("settings", "Open app settings", source = "builtin"),
        com.celoext.api.NamedItem("help", "List available slash commands", source = "builtin"),
    )

    /** Commands and skills for the "/" menu in the input. */
    val commands = MutableStateFlow<List<com.celoext.api.NamedItem>>(builtinCommands)
    val loaded = MutableStateFlow(false)
    private var defaults: Map<String, String> = emptyMap()

    fun start() {
        Graph.scope.launch { events.generation.collect { if (it > 0) refresh() } }
    }

    suspend fun refresh() {
        runCatching {
            val r = api.connectedProviders()
            // Server warming up returns [] for a few seconds. Never wipe a good list with an empty one,
            // but when the server answers for real its list is authoritative: a provider that is gone
            // (disconnected) has to disappear from here at once, or Disconnect looks like it does nothing.
            if (r.providers.isNotEmpty()) {
                providers.value = r.providers.sortedWith(compareBy({ rank(it.id) }, { it.name }))
                defaults = r.default.ifEmpty { defaults }
                loaded.value = true
            } else if (providers.value.isEmpty()) {
                loaded.value = false
            }
        }
        runCatching { agents.value = api.agents().filter { !it.hidden && it.mode != "subagent" } }
        runCatching {
            val cmds = runCatching { api.commands() }.getOrDefault(emptyList())
            val sks = runCatching { api.skills() }.getOrDefault(emptyList())
            val seen = HashSet<String>()
            val merged = ArrayList<com.celoext.api.NamedItem>()
            // Built-in OpenCode commands first, then server commands, then skills (deduped by name)
            (builtinCommands + cmds + sks).forEach { item ->
                if (item.name.isNotBlank() && seen.add(item.name.lowercase())) merged.add(item)
            }
            commands.value = merged.sortedWith(compareBy({
                when (it.source) { "builtin" -> 0; "command" -> 1; "skill" -> 2; else -> 3 }
            }, { it.name }))
        }
        ensureSelection()
    }

    private fun rank(id: String) = when (id) { "opencode" -> 0; "opencode-go" -> 1; "9router" -> 2; "google" -> 3; "openai" -> 4; "dkey" -> 5; else -> 9 }

    fun model(providerId: String, modelId: String): ModelInfo? =
        providers.value.firstOrNull { it.id == providerId }?.models?.get(modelId)

    fun provider(id: String): ProviderInfo? = providers.value.firstOrNull { it.id == id }

    /**
     * After a connect, the server reloads its config asynchronously and /api/provider keeps answering
     * the old list for a few seconds: poll until the provider shows up, so the Connected section
     * updates right away instead of after the next app start.
     */
    suspend fun awaitProvider(id: String, timeoutMs: Long = 12_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            refresh()
            if (provider(id) != null) return true
            kotlinx.coroutines.delay(600)
        }
        return provider(id) != null
    }

    /** If the selected model is gone (first launch or the provider was disconnected), take the best available one. */
    private fun ensureSelection() {
        val list = providers.value
        if (list.isEmpty()) return
        // Keep a saved selection that still exists somewhere. Only replace a truly missing one.
        if (prefs.hasModel) {
            val p = list.firstOrNull { it.id == prefs.providerId }
            if (p != null && p.models.containsKey(prefs.modelId)) return
            if (p != null && list.any { q -> q.models.containsKey(prefs.modelId) }) {
                // Model moved provider: keep the model id, just fix the provider.
                prefs.providerId = list.first { q -> q.models.containsKey(prefs.modelId) }.id
                return
            }
        }
        for (p in list) {
            val m = defaults[p.id]?.let { p.models[it] } ?: p.models.values.firstOrNull() ?: continue
            prefs.providerId = p.id; prefs.modelId = m.id; prefs.variant = ""
            return
        }
    }

    /** After a provider is connected, select its model: prefer fast ("flash") ones and the server's recommended ones. */
    fun selectBestFor(providerId: String) {
        val p = provider(providerId) ?: return
        val m = defaults[providerId]?.let { p.models[it] }
            ?: p.models.values.filter { it.id.contains("flash", true) && !it.id.contains("lite", true) }.maxByOrNull { it.id }
            ?: p.models.values.firstOrNull() ?: return
        prefs.providerId = p.id; prefs.modelId = m.id; prefs.variant = ""
    }

    fun selectedLabel(): String {
        val m = model(prefs.providerId, prefs.modelId)
        if (m != null && m.name.isNotBlank()) return m.name
        if (prefs.modelId.isNotBlank()) return prefs.modelId
        if (providers.value.isEmpty()) return "Connecting…"
        return "Select model"
    }
}
