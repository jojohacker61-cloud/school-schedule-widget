package ru.school.schedule.data.seed

import ru.school.schedule.data.db.SubjectEntity
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.BellTime

data class SeededBellSchedule(
    val schedule: BellSchedule,
    val times: List<BellTime>,
)

/**
 * First-run content: a subject catalogue and two bell schedules. Lesson rows are
 * intentionally not seeded so the empty state is reachable.
 */
object SeedData {

    val subjects: List<SubjectEntity> = listOf(
        SubjectEntity(name = "Русский язык", shortName = "Рус. яз.", colorArgb = 0xFFE53935.toInt(), icon = "📕", teacher = ""),
        SubjectEntity(name = "Литература", shortName = "Лит-ра", colorArgb = 0xFFAD1457.toInt(), icon = "📚", teacher = ""),
        SubjectEntity(name = "Математика", shortName = "Матем.", colorArgb = 0xFF1E88E5.toInt(), icon = "➗", teacher = ""),
        SubjectEntity(name = "Алгебра", shortName = "Алгебра", colorArgb = 0xFF1565C0.toInt(), icon = "🔢", teacher = ""),
        SubjectEntity(name = "Геометрия", shortName = "Геом.", colorArgb = 0xFF00838F.toInt(), icon = "📐", teacher = ""),
        SubjectEntity(name = "История", shortName = "Истор.", colorArgb = 0xFF8D6E63.toInt(), icon = "🏛", teacher = ""),
        SubjectEntity(name = "Обществознание", shortName = "Общ.", colorArgb = 0xFF6D4C41.toInt(), icon = "⚖", teacher = ""),
        SubjectEntity(name = "Физика", shortName = "Физика", colorArgb = 0xFF4527A0.toInt(), icon = "🧪", teacher = ""),
        SubjectEntity(name = "Химия", shortName = "Химия", colorArgb = 0xFF2E7D32.toInt(), icon = "⚗", teacher = ""),
        SubjectEntity(name = "Биология", shortName = "Биол.", colorArgb = 0xFF558B2F.toInt(), icon = "🌿", teacher = ""),
        SubjectEntity(name = "География", shortName = "Геогр.", colorArgb = 0xFF00695C.toInt(), icon = "🌍", teacher = ""),
        SubjectEntity(name = "Английский язык", shortName = "Англ.", colorArgb = 0xFF7B1FA2.toInt(), icon = "🇬🇧", teacher = ""),
        SubjectEntity(name = "Немецкий язык", shortName = "Нем.", colorArgb = 0xFF4A148C.toInt(), icon = "🇩🇪", teacher = ""),
        SubjectEntity(name = "Информатика", shortName = "Информ.", colorArgb = 0xFF0277BD.toInt(), icon = "💻", teacher = ""),
        SubjectEntity(name = "Физическая культура", shortName = "Физ-ра", colorArgb = 0xFFEF6C00.toInt(), icon = "🏃", teacher = ""),
        SubjectEntity(name = "Технология", shortName = "Техн.", colorArgb = 0xFFF9A825.toInt(), icon = "🛠", teacher = ""),
        SubjectEntity(name = "Музыка", shortName = "Музыка", colorArgb = 0xFFD81B60.toInt(), icon = "🎵", teacher = ""),
        SubjectEntity(name = "Изобразительное искусство", shortName = "ИЗО", colorArgb = 0xFF8E24AA.toInt(), icon = "🎨", teacher = ""),
        SubjectEntity(name = "ОБЖ", shortName = "ОБЖ", colorArgb = 0xFFC62828.toInt(), icon = "🛟", teacher = ""),
        SubjectEntity(name = "Астрономия", shortName = "Астро.", colorArgb = 0xFF283593.toInt(), icon = "🔭", teacher = ""),
    )

    val bellSchedules: List<SeededBellSchedule> = listOf(
        SeededBellSchedule(
            schedule = BellSchedule(id = 0L, name = "Обычный день", isDefault = true),
            times = times(
                8 to 0 to (8 to 45),
                8 to 55 to (9 to 40),
                9 to 50 to (10 to 35),
                10 to 45 to (11 to 30),
                11 to 40 to (12 to 25),
                12 to 35 to (13 to 20),
                13 to 30 to (14 to 15),
            ),
        ),
        SeededBellSchedule(
            schedule = BellSchedule(id = 0L, name = "Сокращённый день", isDefault = false),
            times = times(
                8 to 30 to (9 to 10),
                9 to 20 to (10 to 0),
                10 to 10 to (10 to 50),
                11 to 0 to (11 to 40),
                11 to 50 to (12 to 30),
            ),
        ),
    )

    private fun times(vararg pairs: Pair<Pair<Int, Int>, Pair<Int, Int>>): List<BellTime> =
        pairs.mapIndexed { index, (start, end) ->
            BellTime(
                scheduleId = 0L,
                lessonNumber = index + 1,
                startMinutes = start.first * 60 + start.second,
                endMinutes = end.first * 60 + end.second,
            )
        }
}
