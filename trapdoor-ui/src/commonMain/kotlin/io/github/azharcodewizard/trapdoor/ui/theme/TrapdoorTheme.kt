package io.github.azharcodewizard.trapdoor.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.ibm_plex_sans_bold
import io.github.azharcodewizard.trapdoor.ui.resources.ibm_plex_sans_medium
import io.github.azharcodewizard.trapdoor.ui.resources.ibm_plex_sans_regular
import io.github.azharcodewizard.trapdoor.ui.resources.ibm_plex_sans_semibold
import io.github.azharcodewizard.trapdoor.ui.resources.jetbrains_mono_medium
import io.github.azharcodewizard.trapdoor.ui.resources.jetbrains_mono_regular
import io.github.azharcodewizard.trapdoor.ui.resources.jetbrains_mono_semibold
import org.jetbrains.compose.resources.Font

@Immutable
data class TrapdoorColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val inkMuted: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val live: Color,
    val liveContainer: Color,
    val mocked: Color,
    val mockedContainer: Color,
    val patched: Color,
    val patchedContainer: Color,
    val fault: Color,
    val faultContainer: Color
)

@Immutable
data class TrapdoorTypography(
    val ui: Typography,
    val monoBody: TextStyle,
    val monoSmall: TextStyle,
    val monoBadge: TextStyle,
    val monoMetric: TextStyle
)

object TrapdoorMotion {
    const val STANDARD_DURATION_MS: Int = 180
    val StandardSpec = tween<Float>(durationMillis = STANDARD_DURATION_MS, easing = FastOutSlowInEasing)
}

object TrapdoorSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val minTouch = 48.dp
}

object TrapdoorRadii {
    val badge = RoundedCornerShape(4.dp)
    val card = RoundedCornerShape(6.dp)
    val sheet = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    val panel = RoundedCornerShape(8.dp)
}

val LightTrapdoorColors = TrapdoorColors(
    isDark = false,
    canvas = Color(0xFFF6F6F2),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFECECE6),
    ink = Color(0xFF191C20),
    inkMuted = Color(0xFF555A5E),
    border = Color(0xFFDCDED8),
    accent = Color(0xFFB54414),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFF8E9E2),
    live = Color(0xFF1B6140),
    liveContainer = Color(0xFFE7F2EC),
    mocked = Color(0xFFB54414),
    mockedContainer = Color(0xFFF8E9E2),
    patched = Color(0xFF854D00),
    patchedContainer = Color(0xFFFBF2E2),
    fault = Color(0xFFA32016),
    faultContainer = Color(0xFFFCEBE9)
)

val DarkTrapdoorColors = TrapdoorColors(
    isDark = true,
    canvas = Color(0xFF16181B),
    surface = Color(0xFF1F2227),
    surfaceMuted = Color(0xFF272B31),
    ink = Color(0xFFE6E8EC),
    inkMuted = Color(0xFF9AA1AA),
    border = Color(0xFF31363E),
    accent = Color(0xFFF08C5C),
    onAccent = Color(0xFF16181B),
    accentContainer = Color(0xFF342119),
    live = Color(0xFF74D2A4),
    liveContainer = Color(0xFF182D24),
    mocked = Color(0xFFF08C5C),
    mockedContainer = Color(0xFF342119),
    patched = Color(0xFFF2BE68),
    patchedContainer = Color(0xFF2E2516),
    fault = Color(0xFFF28B82),
    faultContainer = Color(0xFF311C1B)
)

private val LocalTrapdoorColors = staticCompositionLocalOf { LightTrapdoorColors }
private val LocalTrapdoorTypography = staticCompositionLocalOf {
    TrapdoorTypography(
        ui = Typography(),
        monoBody = TextStyle.Default,
        monoSmall = TextStyle.Default,
        monoBadge = TextStyle.Default,
        monoMetric = TextStyle.Default
    )
}

object TrapdoorTheme {
    val colors: TrapdoorColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTrapdoorColors.current

    val typography: TrapdoorTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalTrapdoorTypography.current
}

@Composable
private fun rememberTrapdoorFontFamilies(): Pair<FontFamily, FontFamily> {
    val sansFamily = FontFamily(
        Font(Res.font.ibm_plex_sans_regular, FontWeight.Normal),
        Font(Res.font.ibm_plex_sans_medium, FontWeight.Medium),
        Font(Res.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
        Font(Res.font.ibm_plex_sans_bold, FontWeight.Bold)
    )
    val monoFamily = FontFamily(
        Font(Res.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(Res.font.jetbrains_mono_medium, FontWeight.Medium),
        Font(Res.font.jetbrains_mono_semibold, FontWeight.SemiBold)
    )
    return sansFamily to monoFamily
}

private fun TrapdoorColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = accent,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = inkMuted,
        outline = border,
        error = fault,
        onError = onAccent,
        errorContainer = faultContainer,
        onErrorContainer = fault
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = accent,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = inkMuted,
        outline = border,
        error = fault,
        onError = onAccent,
        errorContainer = faultContainer,
        onErrorContainer = fault
    )
}

@Composable
fun TrapdoorTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkTrapdoorColors else LightTrapdoorColors
    val (sans, mono) = rememberTrapdoorFontFamilies()

    val uiTypography = Typography(
        titleLarge = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        titleSmall = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.4.sp
        )
    )

    val trapdoorTypography = TrapdoorTypography(
        ui = uiTypography,
        monoBody = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = "tnum"
        ),
        monoSmall = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontFeatureSettings = "tnum"
        ),
        monoBadge = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.3.sp,
            fontFeatureSettings = "tnum"
        ),
        monoMetric = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum"
        )
    )

    val shapes = Shapes(
        small = TrapdoorRadii.badge,
        medium = TrapdoorRadii.card,
        large = TrapdoorRadii.panel
    )

    CompositionLocalProvider(
        LocalTrapdoorColors provides colors,
        LocalTrapdoorTypography provides trapdoorTypography
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = uiTypography,
            shapes = shapes,
            content = content
        )
    }
}
