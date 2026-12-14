package ru.school.schedule.data

import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.time.BellCatalog

/**
 * Pure helpers that turn stored entities into the resolver inputs. Unit tested
 * without Android or Room.
 */
object CatalogAssembler {

    fun bellCatalog(schedules: List<BellSchedule>, activeId: Long?): BellCatalog {
        if (schedules.isEmpty()) return BellCatalog()
        val active = schedules.firstOrNull { it.id == activeId }
            ?: schedules.firstOrNull { it.isDefault }
            ?: schedules.first()
        val defaultTimes = active.times.associateBy { it.lessonNumber }
        val bySchedule = schedules.associate { schedule ->
            schedule.id to schedule.times.associateBy { it.lessonNumber }
        }
        return BellCatalog(defaultTimes = defaultTimes, bySchedule = bySchedule)
    }

    fun effectiveFilter(filter: DayFilter, settings: AppSettings): DayFilter {
        val schoolClass = filter.schoolClass
            ?: settings.schoolClass.trim().ifBlank { null }
        val subgroup = filter.subgroup ?: settings.subgroup
        val parity = filter.parityOverride
            ?: if (settings.parityAuto) null else settings.parityManual
        val scheduleId = filter.bellScheduleId ?: settings.activeBellScheduleId
        return DayFilter(
            schoolClass = schoolClass,
            subgroup = subgroup,
            parityOverride = parity,
            bellScheduleId = scheduleId,
        )
    }

    fun inverseParity(parity: WeekParity): WeekParity = when (parity) {
        WeekParity.ALL -> WeekParity.ALL
        WeekParity.EVEN -> WeekParity.ODD
        WeekParity.ODD -> WeekParity.EVEN
    }
}
