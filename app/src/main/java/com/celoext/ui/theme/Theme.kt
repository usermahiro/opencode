package com.celoext.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import android.os.Build
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.celoext.R
import androidx.compose.ui.unit.Density
import com.celoext.Graph

@Immutable
class OcColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textDim: Color,
    val border: Color,
    val accent: Color,
    val link: Color,
    val toggleOn: Color,
    val progressTrack: Color,
    val progressFill: Color,
    val danger: Color,
    val ok: Color,
    val warn: Color,
    val userBubble: Color,
    val codeBg: Color,
    val scrim: Color,
)

// HyperOS 4.0 AMOLED palette: pure black background, #18181A rounded cards, vivid HyperOS blue accent.
val DarkColors = OcColors(
    isDark = true,
    bg = Color(0xFF000000), surface = Color(0xFF18181A), surfaceHigh = Color(0xFF232326),
    text = Color(0xFFFFFFFF), textDim = Color(0xFF8E8E93), border = Color(0xFF262629),
    accent = Color(0xFF247BFF), link = Color(0xFF3B8BFF), toggleOn = Color(0xFF247BFF),
    progressTrack = Color(0xFF1C2A45), progressFill = Color(0xFF247BFF),
    danger = Color(0xFFFF453A), ok = Color(0xFF19C358), warn = Color(0xFFF7B500),
    userBubble = Color(0xFF1C2438), codeBg = Color(0xFF111113), scrim = Color(0xAA000000),
)

val LightColors = OcColors(
    isDark = false,
    bg = Color(0xFFF2F2F7), surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFE5E5EA),
    text = Color(0xFF000000), textDim = Color(0xFF6C6C70), border = Color(0xFFE5E5EA),
    accent = Color(0xFF007AFF), link = Color(0xFF007AFF), toggleOn = Color(0xFF007AFF),
    progressTrack = Color(0xFFD6E6FF), progressFill = Color(0xFF007AFF),
    danger = Color(0xFFFF3B30), ok = Color(0xFF34C759), warn = Color(0xFFFF9500),
    userBubble = Color(0xFFE5F0FF), codeBg = Color(0xFFF2F2F7), scrim = Color(0x66000000),
)

// OpenCode desktop: tokens taken from the app's stylesheets (dark #151515, text #ededed, accent #9dbefe, Inter).
val DesktopDark = OcColors(
    isDark = true,
    bg = Color(0xFF151515), surface = Color(0xFF1C1C1C), surfaceHigh = Color(0xFF262626),
    text = Color(0xFFEDEDED), textDim = Color(0xFF9B9B9B), border = Color(0xFF2C2C2C),
    accent = Color(0xFF9DBEFE), link = Color(0xFF9DBEFE), toggleOn = Color(0xFF5B8DEF),
    progressTrack = Color(0xFF091F52), progressFill = Color(0xFF9DBEFE),
    danger = Color(0xFFFC533A), ok = Color(0xFF35C02D), warn = Color(0xFFF5B238),
    userBubble = Color(0xFF222222), codeBg = Color(0xFF101010), scrim = Color(0x99000000),
)

val DesktopLight = OcColors(
    isDark = false,
    bg = Color(0xFFFCFCFC), surface = Color(0xFFF4F4F4), surfaceHigh = Color(0xFFEAEAEA),
    text = Color(0xFF171717), textDim = Color(0xFF6F6F6F), border = Color(0xFFDADADA),
    accent = Color(0xFF3D6FE8), link = Color(0xFF3D6FE8), toggleOn = Color(0xFF3D6FE8),
    progressTrack = Color(0xFFECF3FF), progressFill = Color(0xFF3D6FE8),
    danger = Color(0xFFD93A22), ok = Color(0xFF2A9D24), warn = Color(0xFFB87A10),
    userBubble = Color(0xFFF0F0F0), codeBg = Color(0xFFF4F4F4), scrim = Color(0x66000000),
)

// OpenCode in the terminal: near-black, peach accent and a blue bar on the left, like the TUI.
val TerminalDark = OcColors(
    isDark = true,
    bg = Color(0xFF0A0A0A), surface = Color(0xFF141414), surfaceHigh = Color(0xFF1E1E1E),
    text = Color(0xFFEEEEEE), textDim = Color(0xFF808080), border = Color(0xFF3C3C3C),
    accent = Color(0xFFFAB283), link = Color(0xFF5C9CF5), toggleOn = Color(0xFF5C9CF5),
    progressTrack = Color(0xFF14243E), progressFill = Color(0xFF5C9CF5),
    danger = Color(0xFFE06C75), ok = Color(0xFF7FD88F), warn = Color(0xFFF5A742),
    userBubble = Color(0xFF141414), codeBg = Color(0xFF0F0F0F), scrim = Color(0x99000000),
)

val TerminalLight = OcColors(
    isDark = false,
    bg = Color(0xFFFFFFFF), surface = Color(0xFFF3F3F3), surfaceHigh = Color(0xFFE8E8E8),
    text = Color(0xFF1A1A1A), textDim = Color(0xFF8A8A8A), border = Color(0xFFC8C8C8),
    accent = Color(0xFFD68C27), link = Color(0xFF3B7DD8), toggleOn = Color(0xFF3B7DD8),
    progressTrack = Color(0xFFDCE8F8), progressFill = Color(0xFF3B7DD8),
    danger = Color(0xFFD1383D), ok = Color(0xFF3D9A57), warn = Color(0xFFB87A10),
    userBubble = Color(0xFFF3F3F3), codeBg = Color(0xFFF3F3F3), scrim = Color(0x66000000),
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

/** Serif for replies and headings in the Claude edition: Source Serif 4 (OFL), the closest to Claude's font. */
val SerifFamily = FontFamily(
    Font(R.font.source_serif_regular, FontWeight.Normal),
    Font(R.font.source_serif_semibold, FontWeight.Medium),
    Font(R.font.source_serif_semibold, FontWeight.SemiBold),
    Font(R.font.source_serif_semibold, FontWeight.Bold),
)
val SerifDisplay = FontFamily(Font(R.font.source_serif_display, FontWeight.Normal), Font(R.font.source_serif_semibold, FontWeight.SemiBold))

val LocalOc = staticCompositionLocalOf { DarkColors }

/** Material 3 radius scale: 4 / 8 / 12 / 16 / 24 / 28 dp. */
fun m3Radius(r: Dp): Dp = when {
    r <= 4.dp -> 4.dp
    r <= 8.dp -> 8.dp
    r <= 12.dp -> 12.dp
    r <= 18.dp -> 16.dp
    r <= 24.dp -> 24.dp
    else -> 28.dp
}

/** App palette derived from a Material 3 color scheme (tonal surfaces, no hard borders). */
internal fun m3Colors(s: ColorScheme, dark: Boolean) = OcColors(
    isDark = dark,
    bg = s.surface, surface = s.surfaceContainer, surfaceHigh = s.surfaceContainerHigh,
    text = s.onSurface, textDim = s.onSurfaceVariant, border = s.outlineVariant,
    accent = s.primary, link = s.primary, toggleOn = s.primary,
    progressTrack = s.secondaryContainer, progressFill = s.primary,
    danger = s.error,
    ok = if (dark) Color(0xFF7BD88F) else Color(0xFF1B7F3B),
    warn = if (dark) Color(0xFFFFB74D) else Color(0xFF9A6200),
    userBubble = s.secondaryContainer, codeBg = s.surfaceContainerLow, scrim = s.scrim.copy(alpha = 0.4f),
)

/** The single interface: Material 3 (Material You). Fonts are the system's, shapes follow the M3 scale. */
object Oc {
    val c: OcColors @Composable @ReadOnlyComposable get() = LocalOc.current

    val edition: String @Composable @ReadOnlyComposable get() = "m3"
    val terminal: Boolean @Composable @ReadOnlyComposable get() = false
    val desktop: Boolean @Composable @ReadOnlyComposable get() = false
    val look: Look @Composable @ReadOnlyComposable get() = Looks.m3
    val claudeLike: Boolean @Composable @ReadOnlyComposable get() = true

    val heading: FontFamily @Composable @ReadOnlyComposable get() = FontFamily.Default
    val body: FontFamily @Composable @ReadOnlyComposable get() = FontFamily.Default
    val reply: FontFamily @Composable @ReadOnlyComposable get() = FontFamily.Default
    val label: FontFamily @Composable @ReadOnlyComposable get() = FontFamily.Default
    val mono: FontFamily @Composable @ReadOnlyComposable get() = if (Graph.prefs.codeFont == "mono") FontFamily.Monospace else FontFamily.Default

    @Composable @ReadOnlyComposable
    fun round(r: Dp): Shape = RoundedCornerShape(m3Radius(r))

    /** Buttons and chips: stadium. */
    val pill: Shape @Composable @ReadOnlyComposable get() = CircleShape
}

@Composable
fun OcTheme(content: @Composable () -> Unit) {
    val dark = when (Graph.prefs.colorMode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val dynamic = Build.VERSION.SDK_INT >= 31 && Graph.prefs.dynamicColor
    val scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(ctx)
        dynamic -> dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(
            primary = DarkColors.accent,
            background = DarkColors.bg,
            surface = DarkColors.bg,
            surfaceContainer = DarkColors.surface,
            surfaceContainerHigh = DarkColors.surfaceHigh,
            onSurface = DarkColors.text,
            onSurfaceVariant = DarkColors.textDim,
            outlineVariant = DarkColors.border,
            error = DarkColors.danger,
        )
        else -> lightColorScheme(
            primary = LightColors.accent,
            background = LightColors.bg,
            surface = LightColors.bg,
            surfaceContainer = LightColors.surface,
            surfaceContainerHigh = LightColors.surfaceHigh,
            onSurface = LightColors.text,
            onSurfaceVariant = LightColors.textDim,
            outlineVariant = LightColors.border,
            error = LightColors.danger,
        )
    }
    val colors = if (dynamic) m3Colors(scheme, dark) else if (dark) DarkColors else LightColors
    val scale = when (Graph.prefs.textSize) { "small" -> 0.84f; "large" -> 1.04f; else -> 0.94f }
    val ui = (Graph.prefs.uiScale.toFloatOrNull() ?: 100f) / 100f
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalOc provides colors,
        LocalDensity provides Density(d.density * ui, d.fontScale * scale),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
