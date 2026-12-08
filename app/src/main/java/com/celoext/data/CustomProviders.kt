package com.celoext.data

import com.celoext.Graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Curated OpenAI-compatible gateways shown in Settings → Providers:
 * - 9Router (local loopback gateway)
 * - GPT Xiangphi (api.xingchiapi.com/v1)
 * - DKEY (dkey.my.id/v1)
 */
object CustomProviders {
    class ModelSpec(
        val id: String,
        val name: String,
        val context: Int,
        val output: Int,
        val variants: List<String> = emptyList(),
        val storeFalse: Boolean = false,
    )

    class Preset(
        val id: String,
        val name: String,
        val baseUrl: String,
        val exampleModel: String,
        val preferredModel: String = exampleModel,
        val fallbackModels: List<Pair<String, Int>> = emptyList(),
        val explicitModels: List<ModelSpec> = emptyList(),
        val reasoningEfforts: List<String>? = null,
        /** Runtime package: chat/completions by default, "/responses" variant for gateways that only serve /v1/responses. */
        val pkg: String = "@opencode/ai/providers/openai-compatible",
        /** true = classic opencode.json shape: `provider` + `npm` + `options` (instead of `providers` + `package` + `settings`). */
        val legacy: Boolean = false,
    )

    val XIANGPHI = Preset(
        id = "openai",
        name = "GPT Xiangphi",
        baseUrl = "https://api.xingchiapi.com/v1",
        exampleModel = "gpt-6.1-sol",
        preferredModel = "gpt-6.1-sol",
        pkg = "@opencode/ai/providers/openai",
        explicitModels = listOf(
            ModelSpec("gpt-6.1-sol", "GPT-6.1 Sol", 1_050_000, 128_000, listOf("low", "medium", "high", "xhigh", "max"), true),
            ModelSpec("gpt-6.1-astra", "GPT-6.1 Astra", 1_050_000, 128_000, listOf("low", "medium", "high", "xhigh", "max"), true),
        ),
    )

    val DKEY = Preset(
        id = "dkey",
        name = "DKEY",
        baseUrl = "https://dkey.my.id/v1",
        exampleModel = "dkey/gpt-6-luna",
        preferredModel = "dkey/gpt-6-luna",
        explicitModels = listOf(
            ModelSpec("dkey/gpt-6-luna", "GPT-6 Luna (DKEY)", 128_000, 16_384),
            ModelSpec("dkey/gpt-6.1-terra", "GPT-6.1 Terra (DKEY)", 128_000, 16_384),
            ModelSpec("dkey/deepseek-v4.1-flash-1017", "DeepSeek v4.1 Flash (DKEY)", 128_000, 16_384),
            ModelSpec("dkey/glm-5.3", "GLM-5.3 (DKEY)", 128_000, 16_384),
            ModelSpec("dkey/glm-5.3-flash", "GLM-5.3 Flash (DKEY)", 128_000, 16_384),
            ModelSpec("dkey/minimax-m3.1-flash", "MiniMax M3.1 Flash (DKEY)", 128_000, 16_384),
        ),
        legacy = true,
    )

    val ZROUTER = Preset(
        id = "zrouter",
        name = "ZRouter",
        baseUrl = "https://api.zrouter.dev/v1",
        exampleModel = "gpt-5.4",
        preferredModel = "gpt-5.4",
        fallbackModels = listOf(
            "gpt-5.4" to 200_000,
        ),
    )

    val MAVY = Preset(
        id = "mavy",
        name = "Mavy",
        baseUrl = "https://bansos.mavy.me/v1",
        exampleModel = "claude-sonnet-5-5",
        preferredModel = "claude-sonnet-5-5",
        fallbackModels = listOf(
            "claude-sonnet-5-5" to 200_000,
            "claude-opus-5-5" to 200_000,
            "gpt-6-luna" to 200_000,
            "gpt-6-1-sol" to 200_000,
        ),
    )

    fun NINEROUTER(port: Int) = Preset(
        id = "9router",
        name = "9Router",
        baseUrl = "http://127.0.0.1:$port/v1",
        exampleModel = "kr/claude-sonnet-4.5",
        preferredModel = "kr/claude-sonnet-4.5",
        fallbackModels = listOf(
            "kr/claude-sonnet-4.5" to 200_000,
            "kr/glm-5" to 128_000,
            "kr/claude-haiku-4.5" to 200_000,
            "kr/MiniMax-M2.5" to 200_000,
        ),
    )

    class Connected(val count: Int, val model: String, val warning: String?)

    suspend fun connect(p: Preset, rawKey: String): Connected = withContext(Dispatchers.IO) {
        val key = rawKey.trim()
        require(key.isNotEmpty() && key.none { it.isWhitespace() || it.isISOControl() }) { "The API key has spaces or line breaks in it" }

        val models = if (p.explicitModels.isNotEmpty()) {
            JSONObject().apply {
                p.explicitModels.forEach { m -> put(m.id, explicitModelEntry(m)) }
            }
        } else {
            fetchModels(p, key)
        }

        val ids = models.keys().asSequence().toList()
        val candidates = (listOf(p.preferredModel, p.exampleModel) + ids).distinct().take(3)
        var chosen: String? = null
        var lastError: String? = null
        if (p.explicitModels.isEmpty()) {
            for (id in candidates) {
                val r = probeChat(p, key, id)
                if (r == null) { chosen = id; break }
                if (r.startsWith("unauthorized")) error("${p.name} refused the API key (HTTP 401)")
                lastError = "$id: $r"
            }
        } else {
            chosen = p.preferredModel
        }

        val model = chosen ?: p.preferredModel
        if (!models.has(model)) models.put(model, modelEntry(model, 128_000, 8192, p.reasoningEfforts))

        val block = if (p.legacy) {
            JSONObject()
                .put("npm", "@ai-sdk/openai-compatible")
                .put("name", p.name)
                .put("options", JSONObject().put("baseURL", p.baseUrl).put("apiKey", key))
                .put("models", JSONObject().apply {
                    models.keys().asSequence().toList().forEach { id ->
                        put(id, JSONObject().put("name", models.getJSONObject(id).optString("name", id)))
                    }
                })
        } else {
            JSONObject()
                .put("name", p.name)
                .put("package", p.pkg)
                .put("settings", JSONObject().put("baseURL", p.baseUrl).put("apiKey", key))
                .put("models", models)
        }

        FreeModels.apply(
            p.id, block,
            namespace = if (p.legacy) "provider" else "providers",
            extra = if (p.legacy) JSONObject().put("model", "${p.id}/$model") else null,
        )
        runCatching { Graph.api.setApiKey(p.id, key) }
        runCatching { Graph.api.disposeAll() }
        runCatching { Graph.catalog.refresh() }
        FreeModels.finish(p.id, model)
        Connected(models.length(), model, if (chosen == null) "No model answered a test message (${lastError.orEmpty().take(140)})" else null)
    }

    private fun explicitModelEntry(m: ModelSpec): JSONObject {
        val entry = JSONObject()
            .put("name", m.name)
            .put("capabilities", JSONObject()
                .put("tools", true)
                .put("input", JSONArray(listOf("text")))
                .put("output", JSONArray(listOf("text")))
                .put("reasoning", JSONObject()
                    .put("supported", m.variants.isNotEmpty())
                    .put("effort", JSONArray(m.variants))))
            .put("limit", JSONObject().put("context", m.context).put("output", m.output))
        if (m.storeFalse) {
            entry.put("options", JSONObject().put("store", false))
        }
        return entry
    }

    private fun probeChat(p: Preset, key: String, model: String): String? {
        val c = URL(p.baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
        return try {
            c.requestMethod = "POST"; c.doOutput = true
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("Authorization", "Bearer $key")
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "opencode-mobile")
            val body = JSONObject().put("model", model).put("max_tokens", 8)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "halo"))).toString()
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            if (code in 200..299) return null
            val text = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty() }.getOrDefault("").trim().replace(Regex("\\s+"), " ").take(120)
            when (code) {
                401 -> "unauthorized (HTTP 401)"
                403 -> "forbidden (HTTP 403)" + if (text.isBlank()) "" else ": $text"
                else -> "HTTP $code" + if (text.isBlank()) "" else " $text"
            }
        } catch (e: Exception) {
            e.message ?: e.javaClass.simpleName
        } finally {
            c.disconnect()
        }
    }

    private fun modelEntry(id: String, context: Int, output: Int, efforts: List<String>? = null) = JSONObject()
        .put("name", id)
        .put("capabilities", JSONObject()
            .put("tools", true)
            .put("input", JSONArray(listOf("text")))
            .put("output", JSONArray(listOf("text")))
            .put("reasoning", JSONObject()
                .put("supported", efforts != null)
                .put("effort", JSONArray(efforts ?: emptyList<String>()))))
        .put("limit", JSONObject().put("context", context).put("output", output))

    private fun fallback(p: Preset): JSONObject {
        val ids = p.fallbackModels.ifEmpty { listOf(p.exampleModel to 128_000) }
        return JSONObject().apply {
            ids.forEach { (id, ctx) -> put(id, modelEntry(id, ctx, minOf(8192, ctx), p.reasoningEfforts)) }
        }
    }

    private fun fetchModels(p: Preset, key: String): JSONObject {
        val c = URL(p.baseUrl.trimEnd('/') + "/models").openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 15_000; c.readTimeout = 20_000
            c.setRequestProperty("Authorization", "Bearer $key")
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "opencode-mobile")
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = runCatching { stream?.bufferedReader()?.use { it.readText() }.orEmpty() }.getOrDefault("")
            when {
                code == 401 || code == 403 -> error("${p.name} refused the API key (HTTP $code)")
                code == 404 || code == 405 -> fallback(p)
                code in 500..599 -> fallback(p)
                code !in 200..299 -> error("${p.name} answered HTTP $code" + body.trim().take(160).let { if (it.isBlank()) "" else ": $it" })
                else -> parseModels(p, body) ?: fallback(p)
            }
        } finally {
            c.disconnect()
        }
    }

    private fun parseModels(p: Preset, body: String): JSONObject? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val data = root.optJSONArray("data")
        if (data == null) {
            val err = root.optString("error").takeIf { it.isNotBlank() && it != "null" }
                ?: root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            if (err != null) error("${p.name}: $err")
            return null
        }
        val out = JSONObject()
        for (i in 0 until data.length()) {
            val m = data.optJSONObject(i) ?: continue
            val id = m.optString("id").takeIf { it.isNotBlank() } ?: continue
            val ctx = m.optInt("context_length", m.optInt("context_window", 128_000)).takeIf { it > 0 } ?: 128_000
            out.put(id, modelEntry(id, ctx, minOf(8192, ctx), p.reasoningEfforts))
        }
        return out.takeIf { it.length() > 0 }
    }
}
