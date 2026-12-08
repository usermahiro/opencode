package com.celoext.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celoext.Graph
import com.celoext.runtime.RuntimeState
import com.celoext.ui.components.Heading
import com.celoext.ui.components.Ico
import com.celoext.ui.components.Pill
import com.celoext.ui.components.Txt
import com.celoext.ui.components.UsageBar
import com.celoext.ui.theme.Ic
import com.celoext.ui.theme.Oc
import com.celoext.ui.theme.screenBackdrop
import kotlinx.coroutines.launch

/** First launch: install native CeloAgent runtime and CLI tools (no Ubuntu rootfs). */
@Composable
fun SetupScreen(rt: RuntimeState) {
    val c = Oc.c
    val scope = rememberCoroutineScope()
    val log by Graph.runtime.log.collectAsState()
    Column(
        Modifier.fillMaxSize().screenBackdrop("SetupScreen1").statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF247BFF)),
            contentAlignment = Alignment.Center,
        ) {
            Ico(Ic.Sparkle, tint = Color.White, size = 36.dp)
        }
        Spacer(Modifier.height(24.dp))
        Heading("CeloAgent", size = 32.sp, align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Txt(
            "100% Native Android AI Coding Agent",
            size = 15.sp, color = c.textDim, align = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (rt) {
                is RuntimeState.Installing -> {
                    Txt(rt.step, size = 16.sp, weight = FontWeight.Medium)
                    Spacer(Modifier.height(14.dp))
                    UsageBar(rt.progress ?: 0.05f)
                    if (rt.detail.isNotBlank()) {
                        Txt(rt.detail, size = 13.sp, color = c.textDim, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                is RuntimeState.InstallFailed -> {
                    Txt(rt.message, size = 15.sp, color = c.danger, align = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Txt(
                        "Downloads resume automatically. Check your connection and free space, then retry.",
                        size = 13.sp, color = c.textDim, align = TextAlign.Center, lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    Pill("Try again", { scope.launch { Graph.runtime.install() } }, modifier = Modifier.fillMaxWidth())
                }
                else -> {
                    Txt(
                        "Installs native bun, Node.js, Python, Java/Smali/APK tools, and CeloAgent runtime directly on your phone — no Ubuntu container needed (~400 MB free space).",
                        size = 14.sp, color = c.textDim, align = TextAlign.Center, lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(20.dp))
                    Pill("Set up CeloAgent", { scope.launch { Graph.runtime.install() } }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (log.isNotEmpty() && rt !is RuntimeState.NotInstalled) {
            Spacer(Modifier.height(16.dp))
            Txt(
                log.takeLast(6).joinToString("\n"),
                size = 11.sp, color = c.textDim, family = Oc.mono, maxLines = 8,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).padding(14.dp),
            )
        }
    }
}
