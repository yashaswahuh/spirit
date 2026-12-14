package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*
import java.time.DayOfWeek
import java.time.LocalDate

data class ResolvedDaySchedule(
    val date: String,
    val isHoliday: Boolean = false,
    val holidayNote: String? = null,
    val isNonWorkingDay: Boolean = false,
    val isSwapDay: Boolean = false,
    val swapNote: String? = null,
    val isExamDay: Boolean = false,
    val examNote: String? = null,
    val slots: List<TimetableSlotEntity> = emptyList()
)

object TimetableEngine {

    /**
     * Converts LocalDate to JS-compatible weekday: 0 = Sunday, 1 = Monday .. 6 = Saturday.
     */
    fun getWeekdayZeroSun(date: LocalDate): Int {
        return when (date.dayOfWeek) {
            DayOfWeek.SUNDAY -> 0
            DayOfWeek.MONDAY -> 1
            DayOfWeek.TUESDAY -> 2
            DayOfWeek.WEDNESDAY -> 3
            DayOfWeek.THURSDAY -> 4
            DayOfWeek.FRIDAY -> 5
            DayOfWeek.SATURDAY -> 6
        }
    }

    fun isDateOffBySaturdayRule(dateStr: String, saturdayRule: String?): Boolean {
        val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return false
        if (date.dayOfWeek != DayOfWeek.SATURDAY) return false
        val dayOfMonth = date.dayOfMonth
        return when (saturdayRule) {
            "all_saturdays_off" -> true
            "second_saturday_off" -> dayOfMonth in 8..14
            "second_fourth_saturday_off" -> (dayOfMonth in 8..14) || (dayOfMonth in 22..28)
            else -> false
        }
    }

    fun datesBetween(startDate: String, endDate: String): List<String> {
        val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return emptyList()
        val end = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return emptyList()
        if (end.isBefore(start)) return emptyList()
        val out = mutableListOf<String>()
        var cur = start
        var safety = 0
        while (!cur.isAfter(end) && safety < 366) {
            out.add(cur.toString())
            cur = cur.plusDays(1)
            safety++
        }
        return out
    }

    fun resolveSlotAttendanceWeight(
        slot: TimetableSlotEntity,
        course: CourseEntity?,
        globalLabRule: String = "per_hour"
    ): Double {
        if (slot.attendanceWeight != null && slot.attendanceWeight > 0.0) {
            return slot.attendanceWeight
        }
        val effectiveLabRule = course?.labAttendanceRule ?: globalLabRule
        val isLab = slot.componentType == "lab" || course?.type == "lab"
        return if (isLab && effectiveLabRule == "single_session") 1.0 else (if (slot.weight > 0.0) slot.weight else 1.0)
    }

    fun resolveActiveVersionId(dateStr: String, versions: List<TimetableVersionEntity>): String? {
        val active = versions
            .filter { it.deletedAt == null && it.effectiveFrom <= dateStr }
            .maxByOrNull { it.effectiveFrom }
        return active?.id ?: versions.firstOrNull { it.deletedAt == null }?.id
    }

    fun resolveDaySchedule(
        dateStr: String,
        versions: List<TimetableVersionEntity>,
        slots: List<TimetableSlotEntity>,
        calendarEvents: List<CalendarEventEntity>,
        overrides: List<TimetableOverrideEntity>,
        workingDays: List<Int> = listOf(1, 2, 3, 4, 5, 6),
        saturdayRule: String? = "second_saturday_off",
        examTasks: List<TaskEntity> = emptyList()
    ): ResolvedDaySchedule {
        val parsedDate = runCatching { LocalDate.parse(dateStr) }.getOrNull()
            ?: return ResolvedDaySchedule(dateStr, isNonWorkingDay = true)

        val dayEvents = calendarEvents.filter { ev ->
            ev.deletedAt == null && (
                ev.date == dateStr ||
                    (ev.endDate != null && dateStr >= ev.date && dateStr <= ev.endDate)
                )
        }

        val holiday = dayEvents.firstOrNull { it.type == "holiday" }
        if (holiday != null) {
            return ResolvedDaySchedule(
                date = dateStr,
                isHoliday = true,
                holidayNote = holiday.note ?: "Holiday"
            )
        }

        val swapEvent = dayEvents.firstOrNull { it.type == "swap_day" && it.swapTargetWeekday != null }
        val targetWeekday = swapEvent?.swapTargetWeekday ?: getWeekdayZeroSun(parsedDate)

        if (swapEvent == null) {
            if (targetWeekday !in workingDays) {
                return ResolvedDaySchedule(date = dateStr, isNonWorkingDay = true)
            }
            if (isDateOffBySaturdayRule(dateStr, saturdayRule)) {
                return ResolvedDaySchedule(
                    date = dateStr,
                    isHoliday = true,
                    holidayNote = "Saturday Off"
                )
            }
        }

        val activeVersionId = resolveActiveVersionId(dateStr, versions)
        val baseSlots = slots
            .filter {
                it.deletedAt == null &&
                    it.weekday == targetWeekday &&
                    (activeVersionId == null || it.versionId == null || it.versionId == activeVersionId)
            }
            .toMutableList()

        // Apply one-off overrides for dateStr
        val dayOverrides = overrides.filter { it.deletedAt == null && it.date == dateStr }
        for (ov in dayOverrides) {
            when (ov.action) {
                "cancel" -> baseSlots.removeAll { it.id == ov.originalSlotId }
                "substitute", "reschedule" -> {
                    baseSlots.removeAll { it.id == ov.originalSlotId }
                    baseSlots.add(
                        TimetableSlotEntity(
                            id = ov.id,
                            createdAt = ov.createdAt,
                            updatedAt = ov.updatedAt,
                            courseId = ov.courseId,
                            versionId = activeVersionId,
                            weekday = targetWeekday,
                            startTime = ov.startTime,
                            endTime = ov.endTime,
                            room = ov.room,
                            faculty = ov.faculty,
                            componentType = ov.componentType,
                            weight = ov.weight
                        )
                    )
                }
                "extra" -> {
                    baseSlots.add(
                        TimetableSlotEntity(
                            id = ov.id,
                            createdAt = ov.createdAt,
                            updatedAt = ov.updatedAt,
                            courseId = ov.courseId,
                            versionId = activeVersionId,
                            weekday = targetWeekday,
                            startTime = ov.startTime,
                            endTime = ov.endTime,
                            room = ov.room,
                            faculty = ov.faculty,
                            componentType = ov.componentType,
                            weight = ov.weight
                        )
                    )
                }
            }
        }

        // Exam-day slot policy handling
        val dayExams = examTasks.filter { task ->
            task.deletedAt == null &&
                task.dueAt != null &&
                task.dueAt.startsWith(dateStr) &&
                task.type in setOf("mid_sem", "end_sem", "exam", "lab_exam", "quiz")
        }

        val suspendAll = dayExams.any { it.examClassMode == "suspend_all" }
        val finalSlots = if (suspendAll) {
            mutableListOf()
        } else {
            baseSlots.map { slot ->
                val overlappingExam = dayExams.firstOrNull { ex ->
                    val exStart = ex.dueAt?.substringAfter("T", "09:00")?.take(5) ?: "09:00"
                    val exEnd = ex.endTime ?: "12:00"
                    slot.startTime < exEnd && slot.endTime > exStart
                }
                if (overlappingExam != null && overlappingExam.examClassMode == "cancel_overlapping") {
                    slot.copy(isCancelledForExam = true, cancelReason = overlappingExam.title)
                } else {
                    slot
                }
            }.toMutableList()
        }

        val examEvent = dayEvents.firstOrNull { it.type == "exam" }
        return ResolvedDaySchedule(
            date = dateStr,
            isSwapDay = swapEvent != null,
            swapNote = swapEvent?.note,
            isExamDay = dayExams.isNotEmpty() || examEvent != null,
            examNote = dayExams.firstOrNull()?.title ?: examEvent?.note,
            slots = finalSlots.sortedBy { it.startTime }
        )
    }

    fun timeToMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
