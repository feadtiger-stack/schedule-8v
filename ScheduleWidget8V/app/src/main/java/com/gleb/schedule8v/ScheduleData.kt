package com.gleb.schedule8v

import java.util.Calendar

data class LessonSlot(
    val number: Int,
    val subject: String,
    val startMin: Int, // minutes from 00:00
    val endMin: Int
) {
    fun startFormatted(): String = formatMinutes(startMin)
    fun endFormatted(): String = formatMinutes(endMin)
}

data class WidgetState(
    val dayTitle: String,
    val statusPill: String,
    val currentLesson: LessonSlot?,
    val currentRemainingMin: Int,
    val currentProgressPct: Int,
    val nextLabel: String,
    val nextSubject: String,
    val nextTime: String
)

fun formatMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return String.format("%02d:%02d", h, m)
}

object ScheduleData {

    private val dayNames = mapOf(
        Calendar.MONDAY to "Понедельник",
        Calendar.TUESDAY to "Вторник",
        Calendar.WEDNESDAY to "Среда",
        Calendar.THURSDAY to "Четверг",
        Calendar.FRIDAY to "Пятница",
        Calendar.SATURDAY to "Суббота",
        Calendar.SUNDAY to "Воскресенье"
    )

    // Exact bell schedule rules:
    // - Вт, Пт, Сб: все уроки 40 мин; большие перемены (20 мин) после 2 и 3, остальные 10 мин.
    // - Пн, Чт: 1 урок 30 мин, остальные 40 мин; большие перемены (20 мин) после 3 и 4, остальные 10 мин.
    // - Ср: 1 урок 20 мин, остальные 40 мин; большие перемены (20 мин) после 3 и 4, остальные 10 мин.
    private fun buildBells(dayOfWeek: Int, maxLesson: Int = 9): Map<Int, Pair<Int, Int>> {
        val result = mutableMapOf<Int, Pair<Int, Int>>()
        var cursor = 8 * 60 // 08:00

        for (num in 1..maxLesson) {
            val duration = when {
                num == 1 && (dayOfWeek == Calendar.MONDAY || dayOfWeek == Calendar.THURSDAY) -> 30
                num == 1 && dayOfWeek == Calendar.WEDNESDAY -> 20
                else -> 40
            }
            val start = cursor
            val end = start + duration
            result[num] = start to end

            val breakMin = when (dayOfWeek) {
                Calendar.MONDAY, Calendar.THURSDAY, Calendar.WEDNESDAY ->
                    if (num == 3 || num == 4) 20 else 10
                else ->
                    if (num == 2 || num == 3) 20 else 10
            }
            cursor = end + breakMin
        }
        return result
    }

    // Exact 8В subjects extracted from the user's school timetable & Dnevnik.ru
    private val rawSubjects: Map<Int, List<Pair<Int, String>>> = mapOf(
        Calendar.MONDAY to listOf(
            1 to "Классный час",
            2 to "Алгебра угл.",
            3 to "Алгебра угл.",
            4 to "Русский язык",
            5 to "Русский язык",
            6 to "Английский язык",
            7 to "Культура и речь",
            8 to "Физика"
        ),
        Calendar.TUESDAY to listOf(
            4 to "История",
            5 to "Биология",
            6 to "Физкультура",
            7 to "Литература",
            8 to "Геометрия угл.",
            9 to "Геометрия угл."
        ),
        Calendar.WEDNESDAY to listOf(
            1 to "Классный час",
            2 to "ОБЗР",
            3 to "Английский язык",
            4 to "Информатика",
            5 to "Алгебра угл.",
            6 to "Химия"
        ),
        Calendar.THURSDAY to listOf(
            1 to "Россия — мои горизонты",
            2 to "Труд",
            3 to "География",
            4 to "Алгебра",
            5 to "Проектная деятельность",
            6 to "Английский язык",
            7 to "История",
            8 to "Вероятность и статистика"
        ),
        Calendar.FRIDAY to listOf(
            1 to "Физика",
            2 to "Литература",
            3 to "Физкультура",
            4 to "История",
            5 to "География",
            6 to "Биология",
            7 to "Геометрия"
        ),
        Calendar.SATURDAY to listOf(
            1 to "Музыка",
            2 to "Химия",
            3 to "Алгебра",
            4 to "Русский язык"
        ),
        Calendar.SUNDAY to emptyList()
    )

    fun getLessonsForDay(dayOfWeek: Int): List<LessonSlot> {
        val subjects = rawSubjects[dayOfWeek] ?: emptyList()
        if (subjects.isEmpty()) return emptyList()
        val bells = buildBells(dayOfWeek, maxLesson = 9)
        return subjects.mapNotNull { (num, name) ->
            val time = bells[num] ?: return@mapNotNull null
            LessonSlot(num, name, time.first, time.second)
        }
    }

    fun getDayName(dayOfWeek: Int): String = dayNames[dayOfWeek] ?: ""

    private fun nextSchoolDayFirstLesson(fromDayOfWeek: Int): Pair<String, LessonSlot>? {
        val order = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        )
        val idx = order.indexOf(fromDayOfWeek).coerceAtLeast(0)
        for (offset in 1..7) {
            val d = order[(idx + offset) % 7]
            val lessons = getLessonsForDay(d)
            if (lessons.isNotEmpty()) {
                val label = if (offset == 1) "ЗАВТРА (${getDayName(d)})" else "ДАЛЕЕ (${getDayName(d)})"
                return label to lessons.first()
            }
        }
        return null
    }

    fun computeState(now: Calendar = Calendar.getInstance()): WidgetState {
        val dow = now.get(Calendar.DAY_OF_WEEK)
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val todayName = getDayName(dow)
        val lessons = getLessonsForDay(dow)

        // 1. Check if a lesson is currently running
        val active = lessons.firstOrNull { nowMin in it.startMin until it.endMin }
        if (active != null) {
            val total = (active.endMin - active.startMin).coerceAtLeast(1)
            val elapsed = (nowMin - active.startMin).coerceIn(0, total)
            val remaining = (active.endMin - nowMin).coerceAtLeast(1)
            val pct = (elapsed * 100) / total
            val nextToday = lessons.firstOrNull { it.startMin >= active.endMin }

            return if (nextToday != null) {
                WidgetState(
                    dayTitle = "8В • $todayName",
                    statusPill = "Идёт ${active.number} урок",
                    currentLesson = active,
                    currentRemainingMin = remaining,
                    currentProgressPct = pct,
                    nextLabel = "СЛЕДУЮЩИЙ (${nextToday.number} УРОК)",
                    nextSubject = nextToday.subject,
                    nextTime = nextToday.startFormatted()
                )
            } else {
                WidgetState(
                    dayTitle = "8В • $todayName",
                    statusPill = "Последний урок",
                    currentLesson = active,
                    currentRemainingMin = remaining,
                    currentProgressPct = pct,
                    nextLabel = "ПОСЛЕ ЭТОГО",
                    nextSubject = "Уроки на сегодня закончатся",
                    nextTime = active.endFormatted()
                )
            }
        }

        // 2. Before or between lessons today
        val upcoming = lessons.firstOrNull { it.startMin > nowMin }
        if (upcoming != null) {
            val waitMin = upcoming.startMin - nowMin
            val isBreak = lessons.any { it.endMin <= nowMin }
            val status = if (isBreak) "Перемена • $waitMin мин" else "До начала • $waitMin мин"
            return WidgetState(
                dayTitle = "8В • $todayName",
                statusPill = status,
                currentLesson = null,
                currentRemainingMin = 0,
                currentProgressPct = 0,
                nextLabel = "СЛЕДУЮЩИЙ (${upcoming.number} УРОК)",
                nextSubject = upcoming.subject,
                nextTime = "${upcoming.startFormatted()}–${upcoming.endFormatted()}"
            )
        }

        // 3. After all lessons today or Sunday
        val nextDay = nextSchoolDayFirstLesson(dow)
        return if (nextDay != null) {
            WidgetState(
                dayTitle = "8В • $todayName",
                statusPill = if (dow == Calendar.SUNDAY) "Выходной" else "Уроки закончились",
                currentLesson = null,
                currentRemainingMin = 0,
                currentProgressPct = 0,
                nextLabel = nextDay.first,
                nextSubject = "${nextDay.second.number}. ${nextDay.second.subject}",
                nextTime = nextDay.second.startFormatted()
            )
        } else {
            WidgetState(
                dayTitle = "8В • $todayName",
                statusPill = "Выходной",
                currentLesson = null,
                currentRemainingMin = 0,
                currentProgressPct = 0,
                nextLabel = "РАСПИСАНИЕ",
                nextSubject = "Нет уроков",
                nextTime = ""
            )
        }
    }
}
