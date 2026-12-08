package com.celoext.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.celoext.Graph
import com.celoext.api.Session
import com.celoext.ui.Nav
import com.celoext.ui.Route
import com.celoext.ui.components.Heading
import com.celoext.ui.components.Ico
import com.celoext.ui.components.IconBtn
import com.celoext.ui.components.Pill
import com.celoext.ui.components.Txt
import com.celoext.ui.components.tap
import com.celoext.ui.theme.Ic
import com.celoext.ui.theme.Oc
import com.celoext.ui.theme.screenBackdrop
import java.io.File

@Composable
fun DrawerContent(nav: Nav, close: () -> Unit) {
    val c = Oc.c
    val sessions = Graph.chats.chatsOnly(Graph.chats.sessions.collectAsState().value)
    val statuses by Graph.chats.statuses.collectAsState()
    val pinnedIds = Graph.prefs.pinnedSet()
    val pinned = sessions.filter { it.id in pinnedIds }
    val recent = sessions.filter { it.id !in pinnedIds }.take(15)
    fun go(r: Route) { close(); nav.root(r) }

    Box(Modifier.fillMaxSize().screenBackdrop("DrawerContent1")) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Heading("CeloAgent", size = 26.sp)
                        Txt(
                            Graph.catalog.selectedLabel().ifBlank { "No model selected" },
                            size = 13.sp,
                            color = c.textDim,
                            maxLines = 1,
                        )
                    }
                    IconBtn(Ic.Search, { SearchHandoff.pending = true; go(Route.Recents) })
                }
            }
            item {
                val navs = listOf(
                    Triple("Projects", Ic.Folder to Color(0xFF247BFF), Route.Projects),
                    Triple("Providers", Ic.Key to Color(0xFFF7B500), Route.Providers),
                    Triple("9Router", Ic.Router to Color(0xFF19C358), Route.NineRouter),
                    Triple("Settings", Ic.Sliders to Color(0xFF7B61FF), Route.Settings),
                )
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    navs.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (label, iconPair, route) ->
                                Row(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(c.surface)
                                        .tap(scale = 0.97f) { go(route) }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(iconPair.second),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Ico(iconPair.first, tint = Color.White, size = 18.dp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Txt(label, size = 14.sp, weight = FontWeight.Medium, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().height(1.dp).background(c.border))
            }
            if (pinned.isNotEmpty()) {
                item { Txt("PINNED", Modifier.padding(start = 22.dp, top = 4.dp, bottom = 6.dp), size = 11.sp, color = c.textDim, weight = FontWeight.SemiBold) }
                items(pinned, key = { "p" + it.id }) { SessionRow(it, statuses[it.id], nav, close) }
            }
            item { Txt("RECENTS", Modifier.padding(start = 22.dp, top = 12.dp, bottom = 6.dp), size = 11.sp, color = c.textDim, weight = FontWeight.SemiBold) }
            items(recent, key = { "r" + it.id }) { SessionRow(it, statuses[it.id], nav, close) }
            if (recent.isEmpty() && pinned.isEmpty()) {
                item { Txt("No sessions yet", Modifier.padding(start = 22.dp, top = 8.dp), size = 15.sp, color = c.textDim) }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0f), c.bg, c.bg)))
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill("New chat", { go(Route.Home) }, icon = Ic.Plus, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun Avatar(size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val c = Oc.c
    val path = Graph.prefs.avatarPath
    Box(Modifier.size(size).clip(CircleShape).background(c.surfaceHigh).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (path.isNotBlank() && File(path).exists()) AsyncImage(File(path), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Txt(Graph.prefs.userName.take(1).uppercase().ifBlank { "O" }, size = (size.value * 0.42f).sp, color = c.text)
    }
}

@Composable
private fun SessionRow(s: Session, status: String?, nav: Nav, close: () -> Unit) {
    var actions by remember { mutableStateOf(false) }
    if (actions) SessionActionsSheet(s) { actions = false }
    val c = Oc.c
    val current = (nav.current as? Route.Chat)?.id == s.id
    val needs = Graph.chats.questions.collectAsState().value.any { it.sessionID == s.id } ||
        Graph.chats.permissions.collectAsState().value.any { it.sessionID == s.id }
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (current) c.surfaceHigh else Color.Transparent)
            .tap(scale = 1f, onLongClick = { actions = true }) { close(); nav.openChat(s.id) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico(
            if (s.directory == com.celoext.data.CHAT_DIR) Ic.Chat else Ic.Code,
            tint = if (current) c.accent else c.textDim,
            size = 18.dp,
        )
        Spacer(Modifier.width(12.dp))
        Txt(
            s.displayTitle,
            Modifier.weight(1f),
            size = 15.sp,
            weight = if (current) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
        )
        if (needs || status != null) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (needs) c.warn else c.accent))
        }
    }
}

/** One-shot flag so tapping Search in the drawer opens the search box on RecentsScreen. */
object SearchHandoff {
    var pending = false
}
