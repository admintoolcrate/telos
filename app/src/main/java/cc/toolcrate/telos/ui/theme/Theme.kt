package cc.toolcrate.telos.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * The palette: the ToolCrate family look (docs/family-look.md, "Colour"). Black on white, or white
 * on true black, with neutral greys; colour comes only from the accent theme the person chooses
 * (Mono, where the accent is the ink itself, until they do). Text stays ink.
 */
@Immutable
data class Paper(
    val page: Color,
    val card: Color,
    /** Pressed and selected containers. */
    val raised: Color,
    val ink: Color,
    val muted: Color,
    /** A card's outline: soft, because it only groups. */
    val line: Color,
    /** The edge of a field, a chip, a choice or a secondary button: 3:1 against the page. */
    val outline: Color,
    /** Dividers between rows. */
    val hairline: Color,
    /** An empty progress bar or ring. */
    val off: Color,
    val accent: Color,
    /** The tint: a soft fill for a chosen thing. */
    val accentSoft: Color,
    /** Text and icons on the accent: the page colour. */
    val onAccent: Color,
    val isDark: Boolean,
)

/** The five accent themes, the same in every ToolCrate app (docs/family-look.md, "Accent themes"). */
enum class Accent(val label: String, val day: Long, val night: Long, val tintDay: Long, val tintNight: Long) {
    Mono("Mono", 0xFF111111, 0xFFEDEDED, 0xFFE7E7E7, 0xFF262626),
    Slate("Slate", 0xFF3D5A73, 0xFF9FB3C6, 0xFFECEEF1, 0xFF191D20),
    Sage("Sage", 0xFF4C6A55, 0xFFA5BFAB, 0xFFEDF0EE, 0xFF1A1F1B),
    Dusk("Dusk", 0xFF5A5675, 0xFFB4B0CC, 0xFFEEEEF1, 0xFF1D1C21),
    Tide("Tide", 0xFF2E6A6C, 0xFF8EC3C2, 0xFFEAF0F0, 0xFF171F1F);

    fun accent(dark: Boolean) = Color(if (dark) night else day)
    fun tint(dark: Boolean) = Color(if (dark) tintNight else tintDay)

    companion object {
        /** The stored name, or Mono when there is none (or it is one we no longer have). */
        fun of(name: String?): Accent = entries.firstOrNull { it.name == name } ?: Mono
    }
}

fun paper(dark: Boolean, accent: Accent = Accent.Mono): Paper =
    if (dark) {
        Paper(
            page = Color(0xFF000000), card = Color(0xFF0E0E0E), raised = Color(0xFF171717),
            ink = Color(0xFFEDEDED), muted = Color(0xFF8E8E8E), line = Color(0xFF363636), outline = Color(0xFF636363),
            hairline = Color(0xFF1C1C1C), off = Color(0xFF1E1E1E),
            accent = accent.accent(true), accentSoft = accent.tint(true), onAccent = Color(0xFF000000),
            isDark = true,
        )
    } else {
        Paper(
            page = Color(0xFFFFFFFF), card = Color(0xFFF7F7F7), raised = Color(0xFFF0F0F0),
            ink = Color(0xFF111111), muted = Color(0xFF6E6E6E), line = Color(0xFFD0D0D0), outline = Color(0xFF8E8E8E),
            hairline = Color(0xFFEAEAEA), off = Color(0xFFEBEBEB),
            accent = accent.accent(false), accentSoft = accent.tint(false), onAccent = Color(0xFFFFFFFF),
            isDark = false,
        )
    }

val LightPaper = paper(dark = false)
val DarkPaper = paper(dark = true)

/** Family shapes (docs/family-look.md, "Shape and space"): chips 4, buttons and fields 10, cards 14, sheets 20. */
val FamilyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private fun Paper.scheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent, onPrimary = onAccent,
        primaryContainer = accentSoft, onPrimaryContainer = ink,
        secondary = ink, onSecondary = page,
        secondaryContainer = accentSoft, onSecondaryContainer = ink,
        tertiary = accent, onTertiary = onAccent,
        background = page, onBackground = ink,
        surface = page, onSurface = ink,
        surfaceVariant = card, onSurfaceVariant = muted,
        surfaceContainerLowest = page, surfaceContainerLow = card,
        surfaceContainer = card, surfaceContainerHigh = raised, surfaceContainerHighest = raised,
        surfaceTint = page,
        outline = outline, outlineVariant = hairline,
        inverseSurface = ink, inverseOnSurface = page,
        error = ink, onError = page,
    )
}

val LocalPaper = staticCompositionLocalOf { LightPaper }

/** True when animations should be skipped: the system's animator scale is 0, or the user asked. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Light or dark. `System` is only the starting value: until you choose, Telos follows the phone. */
enum class ThemeMode { System, Light, Dark }

@Composable
fun TelosTheme(
    mode: ThemeMode = ThemeMode.System,
    accent: Accent = Accent.Mono,
    reduceMotionOverride: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val paper = paper(dark, accent)
    val context = LocalContext.current
    val systemReduce = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    CompositionLocalProvider(
        LocalPaper provides paper,
        LocalReduceMotion provides (systemReduce || reduceMotionOverride),
    ) {
        MaterialTheme(colorScheme = paper.scheme(), typography = TelosTypography, shapes = FamilyShapes) {
            CompositionLocalProvider(LocalContentColor provides paper.ink, content = content)
        }
    }
}
