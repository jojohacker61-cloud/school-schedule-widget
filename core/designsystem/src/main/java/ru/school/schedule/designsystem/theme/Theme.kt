package ru.school.schedule.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.school.schedule.domain.model.ThemeSource
import ru.school.schedule.domain.model.ThemeSpec
import java.time.LocalTime

/** Colours the remote-views renderer needs; plain ARGB for cross-process safety. */
data class WidgetColors(
    val surface: Int,
    val onSurface: Int,
    val surfaceContainer: Int,
    val onSurfaceVariant: Int,
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val outline: Int,
    val error: Int,
    val onError: Int,
    val isDark: Boolean,
)

fun M3ColorRoles.toWidgetColors(): WidgetColors = WidgetColors(
    surface = surface,
    onSurface = onSurface,
    surfaceContainer = surfaceContainerHigh,
    onSurfaceVariant = onSurfaceVariant,
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    outline = outline,
    error = error,
    onError = onError,
    isDark = isDark,
)

/** Resolves the widget palette without touching Compose. */
object WidgetTheme {
    fun colors(spec: ThemeSpec, systemDark: Boolean, nowMinute: Int? = null): WidgetColors {
        val dark = if (nowMinute != null) spec.isDark(systemDark, nowMinute) else spec.isDark(systemDark)
        val roles = M3SchemeGenerator.generate(
            seedArgb = spec.resolvedSeed(),
            dark = dark,
            variant = spec.schemeVariant,
            contrast = spec.contrast.m3Level,
            amoled = spec.amoled,
        )
        return roles.toWidgetColors()
    }

    fun roles(spec: ThemeSpec, systemDark: Boolean): M3ColorRoles {
        val dark = spec.isDark(systemDark)
        return M3SchemeGenerator.generate(
            seedArgb = spec.resolvedSeed(),
            dark = dark,
            variant = spec.schemeVariant,
            contrast = spec.contrast.m3Level,
            amoled = spec.amoled,
        )
    }
}

fun M3ColorRoles.toColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        inversePrimary = Color(inversePrimary),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        onTertiary = Color(onTertiary),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(onTertiaryContainer),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onSurface),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        surfaceTint = Color(primary),
        inverseSurface = Color(inverseSurface),
        inverseOnSurface = Color(inverseOnSurface),
        error = Color(error),
        onError = Color(onError),
        errorContainer = Color(errorContainer),
        onErrorContainer = Color(onErrorContainer),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        scrim = Color(scrim),
        surfaceBright = Color(surfaceBright),
        surfaceDim = Color(surfaceDim),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        surfaceContainerHighest = Color(surfaceContainerHighest),
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainerLowest = Color(surfaceContainerLowest),
        primaryFixed = Color(primaryFixed),
        primaryFixedDim = Color(primaryFixedDim),
        onPrimaryFixed = Color(onPrimaryFixed),
        onPrimaryFixedVariant = Color(onPrimaryFixedVariant),
        secondaryFixed = Color(secondaryFixed),
        secondaryFixedDim = Color(secondaryFixedDim),
        onSecondaryFixed = Color(onSecondaryFixed),
        onSecondaryFixedVariant = Color(onSecondaryFixedVariant),
        tertiaryFixed = Color(tertiaryFixed),
        tertiaryFixedDim = Color(tertiaryFixedDim),
        onTertiaryFixed = Color(onTertiaryFixed),
        onTertiaryFixedVariant = Color(onTertiaryFixedVariant),
    )
} else {
    lightColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        inversePrimary = Color(inversePrimary),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        onTertiary = Color(onTertiary),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(onTertiaryContainer),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onSurface),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        surfaceTint = Color(primary),
        inverseSurface = Color(inverseSurface),
        inverseOnSurface = Color(inverseOnSurface),
        error = Color(error),
        onError = Color(onError),
        errorContainer = Color(errorContainer),
        onErrorContainer = Color(onErrorContainer),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        scrim = Color(scrim),
        surfaceBright = Color(surfaceBright),
        surfaceDim = Color(surfaceDim),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        surfaceContainerHighest = Color(surfaceContainerHighest),
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainerLowest = Color(surfaceContainerLowest),
        primaryFixed = Color(primaryFixed),
        primaryFixedDim = Color(primaryFixedDim),
        onPrimaryFixed = Color(onPrimaryFixed),
        onPrimaryFixedVariant = Color(onPrimaryFixedVariant),
        secondaryFixed = Color(secondaryFixed),
        secondaryFixedDim = Color(secondaryFixedDim),
        onSecondaryFixed = Color(onSecondaryFixed),
        onSecondaryFixedVariant = Color(onSecondaryFixedVariant),
        tertiaryFixed = Color(tertiaryFixed),
        tertiaryFixedDim = Color(tertiaryFixedDim),
        onTertiaryFixed = Color(onTertiaryFixed),
        onTertiaryFixedVariant = Color(onTertiaryFixedVariant),
    )
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = (fontSize.value * scale).sp,
    lineHeight = (lineHeight.value * scale).sp,
)

fun scaledTypography(scale: Float): Typography {
    val base = Typography()
    val safe = scale.coerceIn(0.85f, 1.35f)
    return base.copy(
        displayLarge = base.displayLarge.scaled(safe),
        displayMedium = base.displayMedium.scaled(safe),
        displaySmall = base.displaySmall.scaled(safe),
        headlineLarge = base.headlineLarge.scaled(safe),
        headlineMedium = base.headlineMedium.scaled(safe),
        headlineSmall = base.headlineSmall.scaled(safe),
        titleLarge = base.titleLarge.scaled(safe),
        titleMedium = base.titleMedium.scaled(safe),
        titleSmall = base.titleSmall.scaled(safe),
        bodyLarge = base.bodyLarge.scaled(safe),
        bodyMedium = base.bodyMedium.scaled(safe),
        bodySmall = base.bodySmall.scaled(safe),
        labelLarge = base.labelLarge.scaled(safe),
        labelMedium = base.labelMedium.scaled(safe),
        labelSmall = base.labelSmall.scaled(safe),
    )
}

fun scaledShapes(cornerRadiusDp: Float): Shapes {
    val base = cornerRadiusDp.coerceIn(0f, 48f)
    return Shapes(
        extraSmall = androidx.compose.foundation.shape.RoundedCornerShape((base * 0.25f).dp),
        small = androidx.compose.foundation.shape.RoundedCornerShape((base * 0.5f).dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape((base * 0.75f).dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape(base.dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape((base * 1.25f).dp),
    )
}

private fun ColorScheme.asAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF050505),
    surfaceContainer = Color(0xFF0A0A0A),
    surfaceContainerHigh = Color(0xFF121212),
    surfaceContainerHighest = Color(0xFF1B1B1B),
    surfaceBright = Color(0xFF262626),
)

/**
 * Applies the full theme: 12 presets, 8 scheme variants, 3 contrast levels,
 * dynamic colour, AMOLED and the automatic light/dark schedule.
 */
@Composable
fun SchoolScheduleTheme(
    themeSpec: ThemeSpec = ThemeSpec(),
    systemDark: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = themeSpec.source == ThemeSource.DYNAMIC,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val nowMinute = rememberMinuteOfDay(refresh = themeSpec.autoSwitchEnabled)
    val dark = themeSpec.isDark(systemDark, nowMinute)
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = remember(themeSpec, dark, useDynamic, context) {
        when {
            useDynamic -> {
                val scheme = if (dark) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
                if (themeSpec.amoled) scheme.asAmoled() else scheme
            }
            else -> WidgetTheme.roles(themeSpec, dark).toColorScheme()
        }
    }
    val typography = remember(themeSpec.fontScale) { scaledTypography(themeSpec.fontScale) }
    val shapes = remember(themeSpec.cornerRadiusDp) { scaledShapes(themeSpec.cornerRadiusDp) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}

/**
 * Minute of day used for the automatic light/dark schedule. When auto-switching is
 * enabled the value is refreshed at every minute boundary so the UI flips without a
 * manual refresh; otherwise it is captured once per composition.
 */
@Composable
private fun rememberMinuteOfDay(refresh: Boolean): Int {
    val minute = remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    if (refresh) {
        LaunchedEffect(Unit) {
            while (true) {
                val now = LocalTime.now()
                val untilNextMinute = 60_000L - (now.second * 1000L + now.nano / 1_000_000L)
                delay(untilNextMinute.coerceAtLeast(1_000L))
                minute.intValue = LocalTime.now().let { it.hour * 60 + it.minute }
            }
        }
    }
    return minute.intValue
}
