package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*

data class SubjectImpact(
    val courseId: String,
    val courseName: String,
    val currentPercentage: Double,
    val newPercentage: Double,
    val classesSkipped: Int,
    val remainsSafe: Boolean,
    val threshold: Double
)

data class SkipTomorrowResult(
    val date: String,
    val isHolidayOrOff: Boolean,
    val canSkipAll: Boolean,
    val impacts: List<SubjectImpact>
)

data class AttendanceProjection(
    val totalProjectedClasses: Int,
    val bestCasePercentage: Double,
    val worstCasePercentage: Double,
    val classesNeededToFinishAtThreshold: Int,
    val canMeetThreshold: Boolean
)

object WhatIfEngine {

    fun canISkipTomorrow(
        tomorrowStr: String,
        courses: List<CourseEntity>,
        statsByCourse: Map<String, AttendanceStats>,
        versions: List<TimetableVersionEntity>,
        slots: List<TimetableSlotEntity>,
        calendarEvents: List<CalendarEventEntity>,
        overrides: List<TimetableOverrideEntity>,
        workingDays: List<Int>,
        saturdayRule: String?,
        globalLabRule: String = "per_hour"
    ): SkipTomorrowResult {
        val schedule = TimetableEngine.resolveDaySchedule(
            dateStr = tomorrowStr,
            versions = versions,
            slots = slots,
            calendarEvents = calendarEvents,
            overrides = overrides,
            workingDays = workingDays,
            saturdayRule = saturdayRule
        )
        if (schedule.isHoliday || schedule.isNonWorkingDay || schedule.slots.isEmpty()) {
            return SkipTomorrowResult(tomorrowStr, isHolidayOrOff = true, canSkipAll = true, impacts = emptyList())
        }

        val courseMap = courses.associateBy { it.id }
        val skippedWeights = mutableMapOf<String, Int>()
        for (slot in schedule.slots) {
            if (slot.isCancelledForExam) continue
            val c = courseMap[slot.courseId] ?: continue
            val w = TimetableEngine.resolveSlotAttendanceWeight(slot, c, globalLabRule).toInt().coerceAtLeast(1)
            skippedWeights[c.id] = (skippedWeights[c.id] ?: 0) + w
        }

        val impacts = skippedWeights.mapNotNull { (courseId, skipCount) ->
            val course = courseMap[courseId] ?: return@mapNotNull null
            val stats = statsByCourse[courseId] ?: return@mapNotNull null
            val newConducted = stats.conducted + skipCount
            val newPct = if (newConducted > 0) (stats.attended.toDouble() / newConducted) * 100.0 else 100.0
            SubjectImpact(
                courseId = courseId,
                courseName = course.name,
                currentPercentage = stats.percentage,
                newPercentage = newPct,
                classesSkipped = skipCount,
                remainsSafe = newPct >= stats.threshold - 1e-9,
                threshold = stats.threshold
            )
        }

        return SkipTomorrowResult(
            date = tomorrowStr,
            isHolidayOrOff = false,
            canSkipAll = impacts.all { it.remainsSafe },
            impacts = impacts
        )
    }

    fun simulateCustomSkip(
        datesToSkip: Set<String>,
        courses: List<CourseEntity>,
        statsByCourse: Map<String, AttendanceStats>,
        versions: List<TimetableVersionEntity>,
        slots: List<TimetableSlotEntity>,
        calendarEvents: List<CalendarEventEntity>,
        overrides: List<TimetableOverrideEntity>,
        workingDays: List<Int>,
        saturdayRule: String?,
        globalLabRule: String = "per_hour"
    ): List<SubjectImpact> {
        val courseMap = courses.associateBy { it.id }
        val skippedWeights = mutableMapOf<String, Int>()

        for (date in datesToSkip) {
            val schedule = TimetableEngine.resolveDaySchedule(
                dateStr = date,
                versions = versions,
                slots = slots,
                calendarEvents = calendarEvents,
                overrides = overrides,
                workingDays = workingDays,
                saturdayRule = saturdayRule
            )
            if (schedule.isHoliday || schedule.isNonWorkingDay) continue
            for (slot in schedule.slots) {
                val c = courseMap[slot.courseId] ?: continue
                val w = TimetableEngine.resolveSlotAttendanceWeight(slot, c, globalLabRule).toInt().coerceAtLeast(1)
                skippedWeights[c.id] = (skippedWeights[c.id] ?: 0) + w
            }
        }

        return courses.mapNotNull { course ->
            val skipCount = skippedWeights[course.id] ?: 0
            if (skipCount == 0) return@mapNotNull null
            val stats = statsByCourse[course.id] ?: return@mapNotNull null
            val newConducted = stats.conducted + skipCount
            val newPct = if (newConducted > 0) (stats.attended.toDouble() / newConducted) * 100.0 else 100.0
            SubjectImpact(
                courseId = course.id,
                courseName = course.name,
                currentPercentage = stats.percentage,
                newPercentage = newPct,
                classesSkipped = skipCount,
                remainsSafe = newPct >= stats.threshold - 1e-9,
                threshold = stats.threshold
            )
        }
    }

    fun calculateProjection(
        stats: AttendanceStats,
        remainingScheduledClasses: Int
    ): AttendanceProjection {
        val rem = remainingScheduledClasses.coerceAtLeast(0)
        val totalProjected = stats.conducted + rem
        if (totalProjected == 0) {
            return AttendanceProjection(0, 100.0, 100.0, 0, true)
        }
        val bestCase = ((stats.attended + rem).toDouble() / totalProjected) * 100.0
        val worstCase = (stats.attended.toDouble() / totalProjected) * 100.0
        val t = stats.threshold / 100.0
        val targetTotalAttended = kotlin.math.ceil(t * totalProjected - 1e-9).toInt()
        val needed = (targetTotalAttended - stats.attended).coerceAtLeast(0)
        return AttendanceProjection(
            totalProjectedClasses = totalProjected,
            bestCasePercentage = bestCase,
            worstCasePercentage = worstCase,
            classesNeededToFinishAtThreshold = needed,
            canMeetThreshold = needed <= rem
        )
    }
}
