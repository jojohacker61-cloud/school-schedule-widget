package ru.school.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.school.schedule.domain.model.ContrastLevel
import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.PalettePresets
import ru.school.schedule.domain.model.SchemeVariant
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSource
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.widget.ProgressStyle
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetProfileCodec
import ru.school.schedule.domain.widget.WidgetProgressSpec
import ru.school.schedule.domain.widget.WidgetState
import ru.school.schedule.domain.widget.WidgetContentFlags
import ru.school.schedule.domain.widget.WidgetModelFactory
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ThemeAndWidgetModelTest {

    @Test
    fun `all twelve presets are present and unique`() {
        assertEquals(12, PalettePresets.ALL.size)
        assertEquals(12, PalettePresets.ALL.map { it.id }.distinct().size)
        assertEquals("raspberry", PalettePresets.ALL.first().id)
    }

    @Test
    fun `amoled is always dark`() {
        val spec = ThemeSpec(mode = ThemeMode.LIGHT, amoled = true)
        assertTrue(spec.isDark(systemDark = false, nowMinute = 12 * 60))
    }

    @Test
    fun `auto switch uses light and dark windows`() {
        val spec = ThemeSpec(
            mode = ThemeMode.SYSTEM,
            autoSwitchEnabled = true,
            lightStartMinute = 7 * 60,
            darkStartMinute = 19 * 60,
        )
        assertFalse(spec.isDark(systemDark = true, nowMinute = 8 * 60))
        assertTrue(spec.isDark(systemDark = false, nowMinute = 21 * 60))
    }

    @Test
    fun `resolved seed respects preset and explicit seed`() {
        val preset = ThemeSpec(source = ThemeSource.PRESET, presetId = "ocean", seedArgb = 0)
        assertEquals(PalettePresets.byId("ocean")!!.seedArgb, preset.resolvedSeed())
        val explicit = ThemeSpec(source = ThemeSource.SEED, seedArgb = 0xFF112233.toInt())
        assertEquals(0xFF112233.toInt(), explicit.resolvedSeed())
    }

    @Test
    fun `theme spec serializes and deserializes`() {
        val spec = ThemeSpec(
            source = ThemeSource.SEED,
            seedArgb = 0xFF00AA55.toInt(),
            schemeVariant = SchemeVariant.EXPRESSIVE,
            contrast = ContrastLevel.HIGH,
            amoled = true,
            fontScale = 1.2f,
            cornerRadiusDp = 30f,
        )
        val profile = WidgetProfile(appWidgetId = 42, theme = spec)
        val decoded = WidgetProfileCodec.decode(WidgetProfileCodec.encode(profile))
        assertNotNull(decoded)
        assertEquals(42, decoded!!.appWidgetId)
        assertEquals(SchemeVariant.EXPRESSIVE, decoded.theme.schemeVariant)
        assertEquals(ContrastLevel.HIGH, decoded.theme.contrast)
        assertTrue(decoded.theme.amoled)
        assertEquals(1.2f, decoded.theme.fontScale, 0.001f)
    }

    @Test
    fun `progress size serializes and defaults`() {
        val profile = WidgetProfile(
            appWidgetId = 7,
            progress = WidgetProgressSpec(
                style = ProgressStyle.RING,
                sizeDp = 50f,
            ),
        )
        val decoded = WidgetProfileCodec.decode(WidgetProfileCodec.encode(profile))
        assertNotNull(decoded)
        assertEquals(50f, decoded!!.progress.sizeDp, 0.001f)

        // Profiles saved with the removed showElapsed / size fields still decode.
        val legacy = WidgetProfileCodec.decode(
            """{"appWidgetId":8,"progress":{"style":"BAR","thicknessDp":4.0,"showElapsed":true,"size":"LARGE"}}""",
        )
        assertNotNull(legacy)
        assertEquals(4f, legacy!!.progress.thicknessDp, 0.001f)
        assertEquals(26f, legacy.progress.sizeDp, 0.001f)
        assertEquals(ProgressStyle.BAR, legacy.progress.style)
    }

    @Test
    fun `widget model mirrors the lesson state`() {
        val resolver = ru.school.schedule.domain.time.TimeResolver(ZoneId.of("UTC"))
        val date = LocalDate.of(2026, 1, 5)
        val lessons = listOf(
            ru.school.schedule.domain.model.Lesson(1, 1, 1, 1, "4"),
            ru.school.schedule.domain.model.Lesson(2, 1, 2, 2, "8"),
        )
        val subjects = mapOf(
            1L to ru.school.schedule.domain.model.Subject(1, "Литература", "Лит-ра", icon = "📚"),
            2L to ru.school.schedule.domain.model.Subject(2, "История", "Истор.", icon = "🏛"),
        )
        val bells = ru.school.schedule.domain.time.BellCatalog.of(
            listOf(
                ru.school.schedule.domain.model.BellTime(1, 1, 8 * 60, 8 * 60 + 45),
                ru.school.schedule.domain.model.BellTime(1, 2, 8 * 60 + 55, 9 * 60 + 40),
            ),
        )
        val day = resolver.resolve(
            now = date.atTime(8, 15).atZone(ZoneId.of("UTC")),
            lessons = lessons,
            subjects = subjects,
            bells = bells,
            hasAnySchedule = true,
        )
        val model = WidgetModelFactory.build(
            day = day,
            profile = WidgetProfile(
                text = ru.school.schedule.domain.widget.WidgetTextSpec(uppercaseLabels = true),
            ),
        )
        assertEquals(WidgetState.LESSON, model.state)
        assertEquals("УРОК 1", model.headerAccent)
        assertEquals("Лит-ра", model.subjectTitle)
        assertEquals("Истор. (8)", model.nextTitle)
        assertEquals(2, model.rows.size)
        assertTrue(model.rows.first().isCurrent)
        assertTrue(model.rows[1].isNext)
        assertEquals(1, model.activeRowNumber)
        assertEquals("каб. 4", model.headerTop)
    }

    @Test
    fun `finished and weekend widgets stay stable`() {
        val day = ru.school.schedule.domain.model.DayState(
            date = LocalDate.of(2026, 1, 10),
            dayOfWeek = 6,
            parity = WeekParity.ODD,
            phase = DayPhase.WEEKEND,
            current = null,
            next = null,
            lessons = emptyList(),
            secondsLeft = 0,
            phaseDurationSeconds = 0,
            firstStartMinute = null,
            lastEndMinute = null,
            hasAnySchedule = true,
        )
        val model = WidgetModelFactory.build(day, WidgetProfile())
        assertEquals(WidgetState.WEEKEND, model.state)
        assertTrue(model.rows.isEmpty())
    }
}
