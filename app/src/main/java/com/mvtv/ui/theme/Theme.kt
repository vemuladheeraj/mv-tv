package com.mvtv.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.mvtv.domain.AccentId
import com.mvtv.domain.MotionLevel
import com.mvtv.domain.ThemeId

@Immutable
data class Palette(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val focusRing: Color,
)

/** Spacing scale (dp). TV layouts are authored on a 960 x 540 dp canvas. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp

    /** 5% overscan-safe margins. */
    val safeH = 48.dp
    val safeV = 27.dp
}

object Radius {
    val card = 10.dp
    const val PILL_PERCENT = 50
}

@Immutable
data class Motion(val level: MotionLevel) {
    val focusScale: Float
        get() = when (level) {
            MotionLevel.FULL -> 1.08f
            MotionLevel.REDUCED -> 1.03f
            MotionLevel.OFF -> 1f
        }

    private fun millis(full: Int) = when (level) {
        MotionLevel.FULL -> full
        MotionLevel.REDUCED -> full / 2
        MotionLevel.OFF -> 0
    }

    fun <T> ambient(): FiniteAnimationSpec<T> = spec(millis(700))

    private fun <T> spec(duration: Int): FiniteAnimationSpec<T> =
        if (duration == 0) snap() else tween(duration, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
}

fun paletteOf(theme: ThemeId, accentId: AccentId): Palette {
    val light = theme == ThemeId.LINEN
    val accent = when (accentId) {
        AccentId.IVORY -> if (light) Color(0xFF3B3427) else Color(0xFFF2EBDD)
        AccentId.SKY -> if (light) Color(0xFF0B5E96) else Color(0xFF8FD0FF)
        AccentId.AMBER -> if (light) Color(0xFF8A5200) else Color(0xFFFFC46B)
        AccentId.ROSE -> if (light) Color(0xFF9C2F55) else Color(0xFFFF9DB8)
        AccentId.MINT -> if (light) Color(0xFF12664A) else Color(0xFF8FE3BF)
    }
    return when (theme) {
        ThemeId.MIDNIGHT -> Palette(
            false, Color(0xFF07090F), Color(0xFF141925), Color(0xFF212839),
            Color(0xFFF4F5F8), Color(0xFFA7AEBE), accent, Color(0xFF0B0E17), accent,
        )
        ThemeId.ONYX -> Palette(
            false, Color(0xFF000000), Color(0xFF151515), Color(0xFF242424),
            Color(0xFFF5F5F5), Color(0xFFA8A8A8), accent, Color(0xFF0A0A0A), accent,
        )
        ThemeId.LINEN -> Palette(
            true, Color(0xFFF1EDE5), Color(0xFFFFFDF8), Color(0xFFE4DED2),
            Color(0xFF17150F), Color(0xFF565145), accent, Color(0xFFFFFDF8), accent,
        )
    }
}

private val sans = FontFamily.SansSerif

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = sans, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp,
)

/** Type scale: nothing below 12sp, which is the smallest legible size from a sofa. */
private val typography = Typography(
    displayLarge = style(54, 62, FontWeight.Light, -0.5),
    headlineMedium = style(28, 36, FontWeight.Normal),
    titleLarge = style(20, 28, FontWeight.Medium),
    titleMedium = style(16, 22, FontWeight.Medium, 0.1),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium, 0.2),
    labelMedium = style(12, 16, FontWeight.Medium, 0.4),
)

val LocalPalette = staticCompositionLocalOf { paletteOf(ThemeId.MIDNIGHT, AccentId.IVORY) }
val LocalMotion = staticCompositionLocalOf { Motion(MotionLevel.FULL) }

@Composable
fun MvTvTheme(theme: ThemeId, accent: AccentId, motion: MotionLevel, content: @Composable () -> Unit) {
    val palette = paletteOf(theme, accent)
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent, onPrimary = palette.onAccent,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text,
        )
    } else {
        darkColorScheme(
            primary = palette.accent, onPrimary = palette.onAccent,
            background = palette.background, onBackground = palette.text,
            surface = palette.surface, onSurface = palette.text,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette, LocalMotion provides Motion(motion)) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
