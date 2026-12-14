package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*
import kotlin.math.max

data class CourseMarksResult(
    val totalPercentage: Double,
    val totalWeightageEvaluated: Double,
    val internalObtainedPct: Double,
    val internalMaxWeightage: Double,
    val endSemObtainedPct: Double?,
    val endSemWeightage: Double
)

data class EligibilityCheckResult(
    val isEligible: Boolean,
    val reasons: List<String>
)

data class RequiredEndSemResult(
    val requiredRawMarks: Double,
    val requiredPercentage: Double,
    val isAchievable: Boolean,
    val limitingReason: String? = null
)

object MarksEngine {

    fun calculateCourseMarks(
        components: List<AssessmentComponentEntity>,
        marks: List<MarkEntity>
    ): CourseMarksResult {
        val markByComp = marks.filter { it.deletedAt == null }.associateBy { it.componentId }
        val activeComps = components.filter { it.deletedAt == null }

        val grouped = activeComps.groupBy { it.ruleGroup ?: "__single_${it.id}" }

        var totalWeightedScore = 0.0
        var totalWeightEvaluated = 0.0
        var internalWeighted = 0.0
        var internalWeight = 0.0
        var endSemScore: Double? = null
        var endSemWeight = 0.0

        for ((_, groupComps) in grouped) {
            val first = groupComps.first()
            if (groupComps.size == 1 || first.rule == "normal") {
                for (comp in groupComps) {
                    val m = markByComp[comp.id]
                    if (m == null || m.status == "not_held" || m.obtainedMarks == null) continue
                    val obtained = if (m.status == "absent") 0.0 else m.obtainedMarks
                    val pct = if (comp.maxMarks > 0.0) (obtained / comp.maxMarks) else 0.0
                    val contrib = pct * comp.weightage

                    totalWeightedScore += contrib
                    totalWeightEvaluated += comp.weightage
                    if (comp.isEndSem) {
                        endSemScore = (endSemScore ?: 0.0) + contrib
                        endSemWeight += comp.weightage
                    } else {
                        internalWeighted += contrib
                        internalWeight += comp.weightage
                    }
                }
            } else {
                // best_of_N or drop_lowest
                val scored = groupComps.mapNotNull { comp ->
                    val m = markByComp[comp.id]
                    if (m == null || m.status == "not_held" || m.obtainedMarks == null) return@mapNotNull null
                    val obtained = if (m.status == "absent") 0.0 else m.obtainedMarks
                    val ratio = if (comp.maxMarks > 0.0) (obtained / comp.maxMarks) else 0.0
                    comp to ratio
                }.sortedByDescending { it.second }

                val keepCount = when (first.rule) {
                    "best_of_N" -> (first.ruleParams?.n ?: scored.size).coerceAtLeast(1)
                    "drop_lowest" -> (scored.size - 1).coerceAtLeast(1)
                    else -> scored.size
                }

                val kept = scored.take(keepCount)
                val targetGroupWeight = groupComps.sumOf { it.weightage }
                if (kept.isNotEmpty()) {
                    val avgRatio = kept.map { it.second }.average()
                    val contrib = avgRatio * targetGroupWeight
                    totalWeightedScore += contrib
                    totalWeightEvaluated += targetGroupWeight
                    internalWeighted += contrib
                    internalWeight += targetGroupWeight
                }
            }
        }

        val normalizedPct = if (totalWeightEvaluated > 0.0) {
            (totalWeightedScore / totalWeightEvaluated) * 100.0
        } else 0.0

        val internalPct = if (internalWeight > 0.0) {
            (internalWeighted / internalWeight) * 100.0
        } else 0.0

        return CourseMarksResult(
            totalPercentage = normalizedPct,
            totalWeightageEvaluated = totalWeightEvaluated,
            internalObtainedPct = internalPct,
            internalMaxWeightage = internalWeight,
            endSemObtainedPct = endSemScore,
            endSemWeightage = endSemWeight
        )
    }

    fun checkCourseEligibility(
        course: CourseEntity,
        attendanceStats: AttendanceStats,
        marksResult: CourseMarksResult,
        schemePassMark: Double = 40.0
    ): EligibilityCheckResult {
        val reasons = mutableListOf<String>()
        if (attendanceStats.isInDanger) {
            reasons.add("Attendance ${"%.1f".format(attendanceStats.percentage)}% is below ${attendanceStats.threshold.toInt()}%")
        }
        course.minInternalMarks?.let { minInt ->
            if (marksResult.internalMaxWeightage > 0.0 && marksResult.internalObtainedPct < minInt) {
                reasons.add("Internal score below minimum $minInt%")
            }
        }
        val effectivePass = course.passMarks ?: schemePassMark
        if (marksResult.totalWeightageEvaluated >= 99.0 && marksResult.totalPercentage < effectivePass) {
            reasons.add("Total ${"%.1f".format(marksResult.totalPercentage)}% below pass mark ${effectivePass.toInt()}%")
        }
        return EligibilityCheckResult(isEligible = reasons.isEmpty(), reasons = reasons)
    }

    fun computeRequiredEndSemMarks(
        internalObtainedWeightPoints: Double,
        endSemMaxMarks: Double,
        endSemWeightage: Double,
        targetTotalPercentage: Double,
        endSemMinPassMarks: Double? = null
    ): RequiredEndSemResult {
        if (endSemMaxMarks <= 0.0 || endSemWeightage <= 0.0) {
            return RequiredEndSemResult(0.0, 0.0, false, "invalid_end_sem_config")
        }
        val neededWeightPoints = max(0.0, targetTotalPercentage - internalObtainedWeightPoints)
        val requiredPct = (neededWeightPoints / endSemWeightage) * 100.0
        var requiredRaw = (requiredPct / 100.0) * endSemMaxMarks

        var reason: String? = null
        if (endSemMinPassMarks != null && requiredRaw < endSemMinPassMarks) {
            requiredRaw = endSemMinPassMarks
            reason = "below_min_end_sem_requirement"
        }
        val achievable = requiredRaw <= endSemMaxMarks + 1e-6
        if (!achievable) {
            reason = "exceeds_max_marks"
        }

        return RequiredEndSemResult(
            requiredRawMarks = requiredRaw,
            requiredPercentage = (requiredRaw / endSemMaxMarks) * 100.0,
            isAchievable = achievable,
            limitingReason = reason
        )
    }
}
