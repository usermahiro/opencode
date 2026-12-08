package com.celoext.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.celoext.Graph
import com.celoext.runtime.RuntimeState
import com.celoext.ui.Nav
import com.celoext.ui.Route
import com.celoext.ui.components.ChoiceRow
import com.celoext.ui.components.IconBtn
import com.celoext.ui.components.ModelSheet
import com.celoext.ui.components.OcSwitch
import com.celoext.ui.components.SectionLabel
import com.celoext.ui.components.SettingsGroup
import com.celoext.ui.components.SettingsRow
import com.celoext.ui.components.TopBar
import com.celoext.ui.components.Txt
import com.celoext.ui.theme.Ic
import com.celoext.ui.theme.Oc
import com.celoext.ui.theme.screenBackdrop

@Composable
fun ChoiceDialog(
    title: String,
    options: List<Triple<String, String, ImageVector?>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Oc.c
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.clip(Oc.round(24.dp))
                .background(c.surface)
                .border(1.dp, c.border, Oc.round(24.dp))
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
        ) {
            Txt(title, Modifier.padding(start = 22.dp, top = 14.dp, bottom = 8.dp), size = 20.sp)
            options.forEach { (k, l, ic) -> ChoiceRow(l, k == selected, { onSelect(k); onDismiss() }, icon = ic) }
        }
    }
}

@Composable
fun SettingsScreen(nav: Nav, onMenu: () -> Unit) {
    val prefs = Graph.prefs
    val rt by Graph.runtime.state.collectAsState()
    var dialog by remember { mutableStateOf<String?>(null) }
    var modelSheet by remember { mutableStateOf(false) }
    val modelLabel = Graph.catalog.selectedLabel().ifBlank { "Select model" }
    val serverText = when (rt) {
        is RuntimeState.Running -> "Running · OpenCode ${(rt as RuntimeState.Running).version}"
        is RuntimeState.Starting -> "Starting…"
        is RuntimeState.Crashed -> "Crashed"
        else -> "Stopped"
    }

    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen1")) {
        TopBar("Settings", left = { IconBtn(Ic.Menu, onMenu) }, right = { IconBtn(Ic.Info, { nav.push(Route.About) }) })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp)) {
            SectionLabel("AI & Providers")
            SettingsGroup {
                SettingsRow("Providers", subtitle = "OpenCode, 9Router, Google, GPT Xiangphi, DKEY", icon = Ic.Key, chevron = true, onClick = { nav.push(Route.Providers) })
                SettingsRow("Active model", subtitle = modelLabel, icon = Ic.Cpu, chevron = true, onClick = { modelSheet = true })
                SettingsRow("Agents", subtitle = prefs.agent.replaceFirstChar { it.uppercase() }, icon = Ic.Bot, chevron = true, onClick = { nav.push(Route.Agents) })
                SettingsRow("Skills", subtitle = "${com.celoext.data.Skills.local().size} skills · type / in chat", icon = Ic.Scroll, chevron = true, onClick = { nav.push(Route.Skills) })
            }

            SectionLabel("Runtime")
            SettingsGroup {
                SettingsRow("Local server", subtitle = serverText, icon = Ic.Server, chevron = true, onClick = { nav.push(Route.Server) })
                SettingsRow("9Router gateway", subtitle = "Local AI router on this phone", icon = Ic.Router, chevron = true, onClick = { nav.push(Route.NineRouter) })
                SettingsRow("Permissions", subtitle = mapOf("ask" to "Ask", "edits" to "Auto-edit", "auto" to "Auto")[prefs.permissionMode], icon = Ic.Shield, chevron = true, onClick = { nav.push(Route.PermissionsCfg) })
                SettingsRow("Config (opencode.json)", icon = Ic.Code, chevron = true, onClick = { nav.push(Route.ConfigEditor) })
            }

            SectionLabel("Appearance & App")
            SettingsGroup {
                SettingsRow("Color mode", subtitle = prefs.colorMode.replaceFirstChar { it.uppercase() }, icon = Ic.Moon, onClick = { dialog = "color" })
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    SettingsRow("Dynamic color", subtitle = "Material You wallpaper palette", icon = Ic.Sparkle, trailing = { OcSwitch(prefs.dynamicColor) { prefs.dynamicColor = it } })
                }
                SettingsRow("Typography & scale", subtitle = if (prefs.fontStyle == "default") "Default" else "System", icon = Ic.FontSize, chevron = true, onClick = { nav.push(Route.Appearance) })
                SettingsRow("Haptic feedback", icon = Ic.Vibrate, trailing = { OcSwitch(prefs.haptics) { prefs.haptics = it } })
                SettingsRow("Lock screen progress", subtitle = "Live status with Allow / Deny", icon = Ic.ListCheck, trailing = { OcSwitch(prefs.liveNotify) { prefs.liveNotify = it } })
                SettingsRow("Backup & restore", subtitle = "Export or import settings", icon = Ic.Archive, chevron = true, onClick = { nav.push(Route.Backup) })
            }
        }
    }

    when (dialog) {
        "color" -> ChoiceDialog("Color mode", listOf(Triple("system", "System", Ic.Phone), Triple("light", "Light", Ic.Sun), Triple("dark", "Dark", Ic.Moon)), prefs.colorMode, { prefs.colorMode = it }) { dialog = null }
    }
    if (modelSheet) ModelSheet { modelSheet = false }
}

@Composable
fun CapabilitiesScreen(nav: Nav) {
    val prefs = Graph.prefs
    var modelSheet by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen2")) {
        TopBar("Capabilities", left = { IconBtn(Ic.Back, { nav.pop() }) })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Model", subtitle = Graph.catalog.selectedLabel(), icon = Ic.Cpu, onClick = { modelSheet = true })
                SettingsRow("Models & small model", icon = Ic.Sparkle, onClick = { nav.push(Route.Models) })
                SettingsRow("Agents", subtitle = prefs.agent.replaceFirstChar { it.uppercase() }, icon = Ic.Bot, onClick = { nav.push(Route.Agents) })
                SettingsRow("Skills", subtitle = "${com.celoext.data.Skills.local().size} skills", icon = Ic.Scroll, onClick = { nav.push(Route.Skills) })
            }
        }
    }
    if (modelSheet) ModelSheet { modelSheet = false }
}

@Composable
fun OcSettingsScreen(nav: Nav) {
    val rt by Graph.runtime.state.collectAsState()
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen3")) {
        TopBar("OpenCode", left = { IconBtn(Ic.Back, { nav.pop() }) })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Providers", subtitle = "OpenCode, 9Router, Google, GPT Xiangphi, DKEY", icon = Ic.Key, onClick = { nav.push(Route.Providers) })
                SettingsRow("Local server", subtitle = when (rt) {
                    is RuntimeState.Running -> "Running · OpenCode ${(rt as RuntimeState.Running).version}"
                    is RuntimeState.Starting -> "Starting…"
                    is RuntimeState.Crashed -> "Restarting…"
                    else -> "Stopped"
                }, icon = Ic.Server, onClick = { nav.push(Route.Server) })
                SettingsRow("Config (opencode.json)", icon = Ic.Code, onClick = { nav.push(Route.ConfigEditor) })
                SettingsRow("Backup & move", subtitle = "Everything in one file", icon = Ic.Archive, onClick = { nav.push(Route.Backup) })
            }
        }
    }
}

@Composable
fun AppearanceScreen(nav: Nav) {
    val prefs = Graph.prefs
    var dialog by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen4")) {
        TopBar("Typography & scale", left = { IconBtn(Ic.Back, { nav.pop() }) })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Font", subtitle = if (prefs.fontStyle == "default") "Default" else "System", icon = Ic.FontSize, onClick = { dialog = "font" })
                SettingsRow("Text size", subtitle = prefs.textSize.replaceFirstChar { it.uppercase() }, icon = Ic.File, onClick = { dialog = "size" })
                SettingsRow("Display size", subtitle = when (prefs.uiScale) { "90" -> "Compact"; "110" -> "Large"; "120" -> "Extra large"; else -> "Default" }, icon = Ic.Expand, onClick = { dialog = "scale" })
                SettingsRow("Code font", subtitle = if (prefs.codeFont == "mono") "Monospace" else "System", icon = Ic.Terminal, onClick = { dialog = "code" })
            }
        }
    }
    when (dialog) {
        "font" -> ChoiceDialog("Font style", listOf(Triple("default", "Default", null), Triple("system", "System", Ic.Phone)), prefs.fontStyle, { prefs.fontStyle = it }) { dialog = null }
        "size" -> ChoiceDialog("Text size", listOf(Triple("small", "Small", null), Triple("medium", "Medium", null), Triple("large", "Large", null)), prefs.textSize, { prefs.textSize = it }) { dialog = null }
        "scale" -> ChoiceDialog("Display size", listOf(Triple("90", "Compact", null), Triple("100", "Default", null), Triple("110", "Large", null), Triple("120", "Extra large", null)), prefs.uiScale, { prefs.uiScale = it }) { dialog = null }
        "code" -> ChoiceDialog("Code font", listOf(Triple("mono", "Monospace", null), Triple("system", "System", null)), prefs.codeFont, { prefs.codeFont = it }) { dialog = null }
    }
}
