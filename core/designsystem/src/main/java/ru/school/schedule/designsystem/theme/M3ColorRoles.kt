package ru.school.schedule.designsystem.theme

import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeContent
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFidelity
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeNeutral
import com.google.android.material.color.utilities.SchemeRainbow
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant
import ru.school.schedule.domain.model.SchemeVariant

/**
 * Complete Material 3 colour role set (49 role tokens).
 *
 * Kept free of Android and Compose types so that palette generation can be unit
 * tested on the JVM.
 */
data class M3ColorRoles(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val onSecondary: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val tertiary: Int,
    val onTertiary: Int,
    val tertiaryContainer: Int,
    val onTertiaryContainer: Int,
    val error: Int,
    val onError: Int,
    val errorContainer: Int,
    val onErrorContainer: Int,
    val background: Int,
    val onBackground: Int,
    val surface: Int,
    val onSurface: Int,
    val surfaceVariant: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val outlineVariant: Int,
    val scrim: Int,
    val inverseSurface: Int,
    val inverseOnSurface: Int,
    val inversePrimary: Int,
    val surfaceDim: Int,
    val surfaceBright: Int,
    val surfaceContainerLowest: Int,
    val surfaceContainerLow: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val surfaceContainerHighest: Int,
    val primaryFixed: Int,
    val primaryFixedDim: Int,
    val onPrimaryFixed: Int,
    val onPrimaryFixedVariant: Int,
    val secondaryFixed: Int,
    val secondaryFixedDim: Int,
    val onSecondaryFixed: Int,
    val onSecondaryFixedVariant: Int,
    val tertiaryFixed: Int,
    val tertiaryFixedDim: Int,
    val onTertiaryFixed: Int,
    val onTertiaryFixedVariant: Int,
    val isDark: Boolean,
    val contrast: Double,
    val seedArgb: Int,
) {
    /** ARGB with a custom alpha, used by the widget background. */
    fun withAlpha(color: Int, percent: Int): Int {
        val alpha = (percent.coerceIn(0, 100) * 255) / 100
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }
}

object M3SchemeGenerator {

    fun generate(
        seedArgb: Int,
        dark: Boolean,
        variant: SchemeVariant,
        contrast: Double,
        amoled: Boolean = false,
    ): M3ColorRoles {
        val hct = Hct.fromInt(seedArgb)
        val scheme = schemeFor(variant, hct, dark, contrast)
        val colors = MaterialDynamicColors()

        fun argb(color: com.google.android.material.color.utilities.DynamicColor): Int =
            color.getArgb(scheme)

        val roles = M3ColorRoles(
            primary = argb(colors.primary()),
            onPrimary = argb(colors.onPrimary()),
            primaryContainer = argb(colors.primaryContainer()),
            onPrimaryContainer = argb(colors.onPrimaryContainer()),
            secondary = argb(colors.secondary()),
            onSecondary = argb(colors.onSecondary()),
            secondaryContainer = argb(colors.secondaryContainer()),
            onSecondaryContainer = argb(colors.onSecondaryContainer()),
            tertiary = argb(colors.tertiary()),
            onTertiary = argb(colors.onTertiary()),
            tertiaryContainer = argb(colors.tertiaryContainer()),
            onTertiaryContainer = argb(colors.onTertiaryContainer()),
            error = argb(colors.error()),
            onError = argb(colors.onError()),
            errorContainer = argb(colors.errorContainer()),
            onErrorContainer = argb(colors.onErrorContainer()),
            background = argb(colors.background()),
            onBackground = argb(colors.onBackground()),
            surface = argb(colors.surface()),
            onSurface = argb(colors.onSurface()),
            surfaceVariant = argb(colors.surfaceVariant()),
            onSurfaceVariant = argb(colors.onSurfaceVariant()),
            outline = argb(colors.outline()),
            outlineVariant = argb(colors.outlineVariant()),
            scrim = argb(colors.scrim()),
            inverseSurface = argb(colors.inverseSurface()),
            inverseOnSurface = argb(colors.inverseOnSurface()),
            inversePrimary = argb(colors.inversePrimary()),
            surfaceDim = argb(colors.surfaceDim()),
            surfaceBright = argb(colors.surfaceBright()),
            surfaceContainerLowest = argb(colors.surfaceContainerLowest()),
            surfaceContainerLow = argb(colors.surfaceContainerLow()),
            surfaceContainer = argb(colors.surfaceContainer()),
            surfaceContainerHigh = argb(colors.surfaceContainerHigh()),
            surfaceContainerHighest = argb(colors.surfaceContainerHighest()),
            primaryFixed = argb(colors.primaryFixed()),
            primaryFixedDim = argb(colors.primaryFixedDim()),
            onPrimaryFixed = argb(colors.onPrimaryFixed()),
            onPrimaryFixedVariant = argb(colors.onPrimaryFixedVariant()),
            secondaryFixed = argb(colors.secondaryFixed()),
            secondaryFixedDim = argb(colors.secondaryFixedDim()),
            onSecondaryFixed = argb(colors.onSecondaryFixed()),
            onSecondaryFixedVariant = argb(colors.onSecondaryFixedVariant()),
            tertiaryFixed = argb(colors.tertiaryFixed()),
            tertiaryFixedDim = argb(colors.tertiaryFixedDim()),
            onTertiaryFixed = argb(colors.onTertiaryFixed()),
            onTertiaryFixedVariant = argb(colors.onTertiaryFixedVariant()),
            isDark = dark,
            contrast = contrast,
            seedArgb = seedArgb,
        )
        return if (amoled && dark) roles.asAmoled() else roles
    }

    fun schemeFor(
        variant: SchemeVariant,
        hct: Hct,
        dark: Boolean,
        contrast: Double,
    ): DynamicScheme = when (variant) {
        SchemeVariant.TONAL_SPOT -> SchemeTonalSpot(hct, dark, contrast)
        SchemeVariant.VIBRANT -> SchemeVibrant(hct, dark, contrast)
        SchemeVariant.EXPRESSIVE -> SchemeExpressive(hct, dark, contrast)
        SchemeVariant.CONTENT -> SchemeContent(hct, dark, contrast)
        SchemeVariant.FIDELITY -> SchemeFidelity(hct, dark, contrast)
        SchemeVariant.MONOCHROME -> SchemeMonochrome(hct, dark, contrast)
        SchemeVariant.NEUTRAL -> SchemeNeutral(hct, dark, contrast)
        SchemeVariant.RAINBOW -> SchemeRainbow(hct, dark, contrast)
    }

    private fun M3ColorRoles.asAmoled(): M3ColorRoles = copy(
        surface = 0xFF000000.toInt(),
        background = 0xFF000000.toInt(),
        surfaceDim = 0xFF000000.toInt(),
        surfaceContainerLowest = 0xFF000000.toInt(),
        surfaceContainerLow = 0xFF050505.toInt(),
        surfaceContainer = 0xFF0A0A0A.toInt(),
        surfaceContainerHigh = 0xFF121212.toInt(),
        surfaceContainerHighest = 0xFF1B1B1B.toInt(),
        surfaceBright = 0xFF262626.toInt(),
    )

    /** WCAG relative luminance of an ARGB colour, in 0..1. */
    fun luminance(argb: Int): Double {
        fun channel(value: Int): Double {
            val c = (value and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        val r = channel(argb shr 16)
        val g = channel(argb shr 8)
        val b = channel(argb)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(foreground: Int, background: Int): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
