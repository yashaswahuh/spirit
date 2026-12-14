package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

data class ComponentAttendanceStats(
    val attended: Int,
    val conducted: Int,
    val percentage: Double,
    val threshold: Double,
    val safeBunks: Int,
    val mustAttend: Int,
    val isInDanger: Boolean
)

data class AttendanceStats(
    val attended: Int,
    val conducted: Int,
    val percentage: Double,
    val threshold: Double,
    val safeBunks: Int,
    val mustAttend: Int,
    val isInDanger: Boolean,
    val theory: ComponentAttendanceStats? = null,
    val lab: ComponentAttendanceStats? = null,
    val splitAttendance: Boolean = false
)

object AttendanceEngine {

    fun computeSafeBunks(attended: Double, conducted: Double, thresholdPct: Double): Int {
        if (conducted <= 0.0) return 0
        val t = (thresholdPct / 100.0).coerceIn(0.01, 0.9999)
        val raw = floor(attended / t - conducted + 1e-9).toInt()
        return max(0, raw)
    }

    fun computeMustAttend(attended: Double, conducted: Double, thresholdPct: Double): Int {
        if (conducted <= 0.0) return 0
        val pct = (attended / conducted) * 100.0
        if (pct >= thresholdPct - 1e-9) return 0
        val t = (thresholdPct / 100.0).coerceIn(0.01, 0.999)
        val raw = ceil((t * conducted - attended) / (1.0 - t) - 1e-9).toInt()
        return max(0, raw)
    }

    fun computeCourseAttendanceStats(
        course: CourseEntity,
        records: List<AttendanceRecordEntity>,
        defaultThreshold: Double,
        slots: List<TimetableSlotEntity> = emptyList(),
        globalLabRule: String = "per_hour",
        saturdayRule: String? = "second_saturday_off"
    ): AttendanceStats {
        val threshold = course.attendanceThresholdOverride ?: defaultThreshold
        val labThreshold = course.labAttendanceThresholdOverride ?: threshold
        val effectiveLabRule = course.labAttendanceRule ?: globalLabRule
        val slotMap = slots.associateBy { it.id }

        val activeRecords = records.filter { rec ->
            rec.deletedAt == null &&
                rec.courseId == course.id &&
                (course.trackingStartDate == null || rec.date >= course.trackingStartDate) &&
                !TimetableEngine.isDateOffBySaturdayRule(rec.date, saturdayRule)
        }

        var theoryAtt = course.initialTheoryAttended
        var theoryCond = course.initialTheoryConducted
        var labAtt = course.initialLabAttended
        var labCond = course.initialLabConducted

        var totalAtt = course.initialAttended
        var totalCond = course.initialConducted

        // If split opening balances exist and combined initial is 0, sync combined
        if (course.splitAttendance && totalCond == 0.0 && (theoryCond > 0.0 || labCond > 0.0)) {
            totalAtt = theoryAtt + labAtt
            totalCond = theoryCond + labCond
        }

        for (rec in activeRecords) {
            if (rec.status == "cancelled" || rec.status == "holiday") continue

            val slot = rec.slotId?.let { slotMap[it] }
            val compType = rec.componentType ?: slot?.componentType ?: course.type
            val isLab = compType == "lab"
            val baseWeight = if (rec.weight > 0.0) rec.weight else (slot?.weight ?: 1.0)
            val effectiveWeight = if (isLab && effectiveLabRule == "single_session") 1.0 else baseWeight

            val countsPresent = when (rec.status) {
                "present" -> true
                "medical" -> course.medicalCountsAsPresent
                "duty_leave" -> course.dutyLeaveCountsAsPresent
                else -> false
            }

            totalCond += effectiveWeight
            if (countsPresent) totalAtt += effectiveWeight

            if (isLab) {
                labCond += effectiveWeight
                if (countsPresent) labAtt += effectiveWeight
            } else {
                theoryCond += effectiveWeight
                if (countsPresent) theoryAtt += effectiveWeight
            }
        }

        val pct = if (totalCond > 0.0) (totalAtt / totalCond) * 100.0 else 100.0
        val inDanger = totalCond > 0.0 && pct < threshold - 1e-9

        val theoryStats = if (course.splitAttendance || course.type == "theory_and_lab") {
            val tPct = if (theoryCond > 0.0) (theoryAtt / theoryCond) * 100.0 else 100.0
            ComponentAttendanceStats(
                attended = theoryAtt.roundToInt(),
                conducted = theoryCond.roundToInt(),
                percentage = tPct,
                threshold = threshold,
                safeBunks = computeSafeBunks(theoryAtt, theoryCond, threshold),
                mustAttend = computeMustAttend(theoryAtt, theoryCond, threshold),
                isInDanger = theoryCond > 0.0 && tPct < threshold - 1e-9
            )
        } else null

        val labStats = if (course.splitAttendance || course.type == "theory_and_lab") {
            val lPct = if (labCond > 0.0) (labAtt / labCond) * 100.0 else 100.0
            ComponentAttendanceStats(
                attended = labAtt.roundToInt(),
                conducted = labCond.roundToInt(),
                percentage = lPct,
                threshold = labThreshold,
                safeBunks = computeSafeBunks(labAtt, labCond, labThreshold),
                mustAttend = computeMustAttend(labAtt, labCond, labThreshold),
                isInDanger = labCond > 0.0 && lPct < labThreshold - 1e-9
            )
        } else null

        return AttendanceStats(
            attended = totalAtt.roundToInt(),
            conducted = totalCond.roundToInt(),
            percentage = pct,
            threshold = threshold,
            safeBunks = computeSafeBunks(totalAtt, totalCond, threshold),
            mustAttend = computeMustAttend(totalAtt, totalCond, threshold),
            isInDanger = inDanger,
            theory = theoryStats,
            lab = labStats,
            splitAttendance = course.splitAttendance
        )
    }

    fun findUnmarkedClasses(
        startDate: String,
        endDate: String,
        slots: List<TimetableSlotEntity>,
        versions: List<TimetableVersionEntity>,
        overrides: List<TimetableOverrideEntity>,
        calendarEvents: List<CalendarEventEntity>,
        records: List<AttendanceRecordEntity>,
        courses: List<CourseEntity>,
        workingDays: List<Int>,
        saturdayRule: String?
    ): List<Pair<String, TimetableSlotEntity>> {
        val dates = TimetableEngine.datesBetween(startDate, endDate).reversed()
        val courseIds = courses.filter { it.deletedAt == null }.map { it.id }.toSet()
        val activeRecordsByDate = records.filter { it.deletedAt == null }.groupBy { it.date }
        val unmarked = mutableListOf<Pair<String, TimetableSlotEntity>>()
        for (date in dates) {
            val daySchedule = TimetableEngine.resolveDaySchedule(
                dateStr = date,
                versions = versions,
                slots = slots,
                calendarEvents = calendarEvents,
                overrides = overrides,
                workingDays = workingDays,
                saturdayRule = saturdayRule
            )
            if (daySchedule.isHoliday || daySchedule.isNonWorkingDay) continue
            val dayRecords = activeRecordsByDate[date].orEmpty()
            for (slot in daySchedule.slots) {
                if (slot.courseId !in courseIds) continue
                val matched = dayRecords.any { rec ->
                    rec.courseId == slot.courseId && (rec.slotId == slot.id || rec.slotId == null)
                }
                if (!matched) unmarked.add(date to slot)
            }
        }
        return unmarked
    }

    fun countUnmarkedClasses(
        startDate: String,
        endDate: String,
        slots: List<TimetableSlotEntity>,
        versions: List<TimetableVersionEntity>,
        overrides: List<TimetableOverrideEntity>,
        calendarEvents: List<CalendarEventEntity>,
        records: List<AttendanceRecordEntity>,
        courses: List<CourseEntity>,
        workingDays: List<Int>,
        saturdayRule: String?
    ): Int = findUnmarkedClasses(
        startDate = startDate,
        endDate = endDate,
        slots = slots,
        versions = versions,
        overrides = overrides,
        calendarEvents = calendarEvents,
        records = records,
        courses = courses,
        workingDays = workingDays,
        saturdayRule = saturdayRule
    ).size
}
