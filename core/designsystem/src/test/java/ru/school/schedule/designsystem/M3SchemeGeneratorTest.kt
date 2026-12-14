package ru.school.schedule.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.school.schedule.designsystem.theme.M3SchemeGenerator
import ru.school.schedule.designsystem.theme.WidgetTheme
import ru.school.schedule.domain.model.ContrastLevel
import ru.school.schedule.domain.model.PalettePresets
import ru.school.schedule.domain.model.SchemeVariant
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSource
import ru.school.schedule.domain.model.ThemeSpec

class M3SchemeGeneratorTest {

    @Test
    fun `all presets and variants produce opaque roles`() {
        for (preset in PalettePresets.ALL) {
            for (variant in SchemeVariant.entries) {
                val roles = M3SchemeGenerator.generate(
                    seedArgb = preset.seedArgb,
                    dark = false,
                    variant = variant,
                    contrast = 0.0,
                )
                assertEquals(0xFF, roles.primary ushr 24)
                assertEquals(0xFF, roles.surface ushr 24)
                assertEquals(0xFF, roles.onSurface ushr 24)
            }
        }
    }

    @Test
    fun `presets are visually distinct`() {
        val primaries = PalettePresets.ALL.map { preset ->
            M3SchemeGenerator.generate(
                seedArgb = preset.seedArgb,
                dark = false,
                variant = SchemeVariant.TONAL_SPOT,
                contrast = 0.0,
            ).primary
        }
        assertEquals(12, primaries.distinct().size)
    }

    @Test
    fun `light and dark differ for every role group`() {
        val light = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = false,
            variant = SchemeVariant.TONAL_SPOT,
            contrast = 0.0,
        )
        val dark = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = true,
            variant = SchemeVariant.TONAL_SPOT,
            contrast = 0.0,
        )
        assertNotEquals(light.surface, dark.surface)
        assertNotEquals(light.primary, dark.primary)
        assertNotEquals(light.onSurface, dark.onSurface)
    }

    @Test
    fun `high contrast increases text contrast`() {
        val standard = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = false,
            variant = SchemeVariant.EXPRESSIVE,
            contrast = 0.0,
        )
        val high = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = false,
            variant = SchemeVariant.EXPRESSIVE,
            contrast = 1.0,
        )
        val standardRatio = M3SchemeGenerator.contrastRatio(standard.onSurface, standard.surface)
        val highRatio = M3SchemeGenerator.contrastRatio(high.onSurface, high.surface)
        assertTrue("high=$highRatio standard=$standardRatio", highRatio >= standardRatio)
    }

    @Test
    fun `amoled surfaces are pure black`() {
        val roles = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = true,
            variant = SchemeVariant.TONAL_SPOT,
            contrast = 0.0,
            amoled = true,
        )
        assertEquals(0xFF000000.toInt(), roles.surface)
        assertEquals(0xFF000000.toInt(), roles.background)
        assertEquals(0xFF000000.toInt(), roles.surfaceContainerLowest)
    }

    @Test
    fun `amoled flag is ignored in light mode`() {
        val roles = M3SchemeGenerator.generate(
            seedArgb = PalettePresets.ALL[0].seedArgb,
            dark = false,
            variant = SchemeVariant.TONAL_SPOT,
            contrast = 0.0,
            amoled = true,
        )
        assertNotEquals(0xFF000000.toInt(), roles.surface)
    }

    @Test
    fun `widget theme follows amoled and contrast settings`() {
        val spec = ThemeSpec(
            source = ThemeSource.PRESET,
            presetId = "graphite",
            mode = ThemeMode.DARK,
            amoled = true,
            contrast = ContrastLevel.HIGH,
            schemeVariant = SchemeVariant.NEUTRAL,
        )
        val colors = WidgetTheme.colors(spec, systemDark = false)
        assertEquals(0xFF000000.toInt(), colors.surface)
        assertTrue(colors.isDark)
        assertNotEquals(colors.surface, colors.onSurface)
    }

    @Test
    fun `all eight variants are handled`() {
        assertEquals(8, SchemeVariant.entries.size)
        val schemes = SchemeVariant.entries.map { variant ->
            M3SchemeGenerator.generate(
                seedArgb = 0xFF1B6C4A.toInt(),
                dark = true,
                variant = variant,
                contrast = 0.0,
            ).primary
        }
        assertTrue(schemes.distinct().size >= 6)
    }
}
