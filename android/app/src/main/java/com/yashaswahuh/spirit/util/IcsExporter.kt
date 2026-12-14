package com.yashaswahuh.spirit.util

import com.yashaswahuh.spirit.data.model.CourseEntity
import com.yashaswahuh.spirit.data.model.TaskEntity
import com.yashaswahuh.spirit.data.model.TermEntity
import com.yashaswahuh.spirit.data.model.TimetableSlotEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object IcsExporter {
    private val basicDate = DateTimeFormatter.ofPattern("yyyyMMdd")

    private fun weekdayToIcsByDay(weekdayZeroSun: Int): String = when (weekdayZeroSun) {
        0 -> "SU"
        1 -> "MO"
        2 -> "TU"
        3 -> "WE"
        4 -> "TH"
        5 -> "FR"
        6 -> "SA"
        else -> "MO"
    }

    private fun nextDateForWeekday(start: LocalDate, targetWeekdayZeroSun: Int): LocalDate {
        var cur = start
        repeat(7) {
            val jsDay = cur.dayOfWeek.value % 7
            if (jsDay == targetWeekdayZeroSun) return cur
            cur = cur.plusDays(1)
        }
        return start
    }

    fun generateTimetableIcs(
        term: TermEntity?,
        slots: List<TimetableSlotEntity>,
        courses: List<CourseEntity>,
        alarmMinutesBefore: Int = 10
    ): String {
        val courseMap = courses.associateBy { it.id }
        val startDate = runCatching { LocalDate.parse(term?.startDate) }.getOrElse { LocalDate.now() }
        val endDate = runCatching { LocalDate.parse(term?.endDate) }.getOrElse { startDate.plusMonths(4) }
        val untilStr = endDate.format(basicDate) + "T235959"

        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Spirit//Academic Companion//EN")
        sb.appendLine("CALSCALE:GREGORIAN")

        for (slot in slots.filter { it.deletedAt == null }) {
            val course = courseMap[slot.courseId] ?: continue
            val firstOccurrence = nextDateForWeekday(startDate, slot.weekday)
            val dtStart = "${firstOccurrence.format(basicDate)}T${slot.startTime.replace(":", "")}00"
            val dtEnd = "${firstOccurrence.format(basicDate)}T${slot.endTime.replace(":", "")}00"
            val byDay = weekdayToIcsByDay(slot.weekday)

            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${slot.id}@spirit")
            sb.appendLine("SUMMARY:${course.code.ifBlank { course.name }} - ${course.name}")
            slot.room?.takeIf { it.isNotBlank() }?.let { sb.appendLine("LOCATION:$it") }
            sb.appendLine("DTSTART:$dtStart")
            sb.appendLine("DTEND:$dtEnd")
            sb.appendLine("RRULE:FREQ=WEEKLY;BYDAY=$byDay;UNTIL=$untilStr")
            if (alarmMinutesBefore > 0) {
                sb.appendLine("BEGIN:VALARM")
                sb.appendLine("ACTION:DISPLAY")
                sb.appendLine("DESCRIPTION:Upcoming class: ${course.name}")
                sb.appendLine("TRIGGER:-PT${alarmMinutesBefore}M")
                sb.appendLine("END:VALARM")
            }
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun generateTasksIcs(tasks: List<TaskEntity>, courses: List<CourseEntity>): String {
        val courseMap = courses.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Spirit//Tasks & Exams//EN")

        for (task in tasks.filter { it.deletedAt == null && !it.dueAt.isNullOrBlank() }) {
            val due = task.dueAt!!
            val datePart = due.take(10).replace("-", "")
            val timePart = if (due.contains("T")) due.substringAfter("T").take(5).replace(":", "") + "00" else "090000"
            val courseName = task.courseId?.let { courseMap[it]?.name } ?: "General"

            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${task.id}@spirit")
            sb.appendLine("SUMMARY:[${task.type.uppercase()}] ${task.title} ($courseName)")
            task.venue?.takeIf { it.isNotBlank() }?.let { sb.appendLine("LOCATION:$it") }
            sb.appendLine("DTSTART:${datePart}T$timePart")
            sb.appendLine("DTEND:${datePart}T$timePart")
            sb.appendLine("BEGIN:VALARM")
            sb.appendLine("ACTION:DISPLAY")
            sb.appendLine("DESCRIPTION:${task.title}")
            sb.appendLine("TRIGGER:-PT60M")
            sb.appendLine("END:VALARM")
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }
}
