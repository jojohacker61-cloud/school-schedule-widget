package ru.school.schedule.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.glance.GlanceId
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.first
import ru.school.schedule.designsystem.theme.WidgetTheme
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.widget.WidgetModelFactory
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.widget.glance.WidgetContent
import java.time.ZonedDateTime

/**
 * Single Glance widget whose content is fully driven by the per-instance
 * [WidgetProfile] stored for its `appWidgetId`.
 */
class ScheduleWidget : GlanceAppWidget() {

    /**
     * Android 12+ launchers report the exact widget size, so composing once for
     * that size is enough. Older launchers need the responsive size table.
     * Compose the widget seven times on every update (the old behaviour) made
     * full refreshes slow enough to stall the UI on real devices.
     */
    override val sizeMode: SizeMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SizeMode.Exact
    } else {
        SizeMode.Responsive(WidgetSizes.ALL)
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = (id as? AppWidgetId)?.appWidgetId ?: 0
        val dependencies = WidgetGraph.from(context)
        val settings = dependencies.settings.observeSettings().first()

        dependencies.widgets.ensure(appWidgetId, settings.widgetTheme)
        val profile = dependencies.widgets.get(appWidgetId)
            ?: WidgetProfile.defaultFor(appWidgetId, settings.widgetTheme)

        val now = ZonedDateTime.now()
        val nowMinute = now.hour * 60 + now.minute
        val filter = DayFilter(
            schoolClass = profile.schoolClass,
            subgroup = profile.subgroup,
            parityOverride = profile.parityOverride,
            bellScheduleId = profile.scheduleId,
        )
        val day = dependencies.schedule.dayState(now.toLocalDate(), filter, now)
        val model = WidgetModelFactory.build(
            day = day,
            profile = profile,
            timeFormat = settings.timeFormat,
            className = profile.schoolClass ?: settings.schoolClass,
            nowMinute = nowMinute,
        )

        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val colors = WidgetTheme.colors(profile.theme, systemDark, nowMinute)

        provideContent {
            WidgetContent(
                model = model,
                profile = profile,
                colors = colors,
                timeFormat = settings.timeFormat,
            )
        }
    }
}
