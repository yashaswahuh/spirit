package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

data class CourseGradeInput(
    val courseId: String,
    val credits: Double,
    val gradePoints: Double?,
    val countsTowardGpa: Boolean,
    val letterGrade: String? = null,
    val termNumber: Int = 1,
    val attemptNumber: Int = 1
)

data class SgpaResult(
    val sgpa: Double,
    val totalCredits: Double,
    val gpaCredits: Double
)

data class CgpaResult(
    val cgpa: Double,
    val totalGpaCredits: Double,
    val percentage: Double
)

object GpaEngine {

    fun applyRounding(value: Double, rounding: RoundingRule?): Double {
        val precision = rounding?.precision ?: 2
        val factor = 10.0.pow(precision)
        return when (rounding?.mode) {
            "floor" -> floor(value * factor) / factor
            "ceil" -> ceil(value * factor) / factor
            else -> round(value * factor) / factor
        }
    }

    fun calculateSgpa(inputs: List<CourseGradeInput>, rounding: RoundingRule? = null): SgpaResult {
        var totalCredits = 0.0
        var gpaCredits = 0.0
        var weightedPoints = 0.0

        for (item in inputs) {
            totalCredits += item.credits
            if (!item.countsTowardGpa || item.gradePoints == null) continue
            gpaCredits += item.credits
            weightedPoints += item.credits * item.gradePoints
        }

        val rawSgpa = if (gpaCredits > 0.0) weightedPoints / gpaCredits else 0.0
        return SgpaResult(
            sgpa = applyRounding(rawSgpa, rounding),
            totalCredits = totalCredits,
            gpaCredits = gpaCredits
        )
    }

    fun calculateCgpa(
        attempts: List<CourseGradeInput>,
        schemeData: GradingSchemeData?,
        entryTerm: Int = 1
    ): CgpaResult {
        val repeatHandling = schemeData?.repeatHandling ?: "replace_old"
        val filtered = attempts.filter { it.termNumber >= entryTerm && it.countsTowardGpa && it.gradePoints != null }

        val grouped = filtered.groupBy { it.courseId }
        val resolved = grouped.values.mapNotNull { courseAttempts ->
            if (repeatHandling == "keep_best") {
                courseAttempts.maxByOrNull { it.gradePoints ?: 0.0 }
            } else {
                courseAttempts.maxByOrNull { it.attemptNumber }
            }
        }

        var gpaCredits = 0.0
        var weighted = 0.0
        for (item in resolved) {
            val pts = item.gradePoints ?: continue
            gpaCredits += item.credits
            weighted += item.credits * pts
        }

        val rawCgpa = if (gpaCredits > 0.0) weighted / gpaCredits else 0.0
        val cgpa = applyRounding(rawCgpa, schemeData?.rounding)
        val percentage = convertCgpaToPercentage(cgpa, schemeData?.cgpaToPercentage)
        return CgpaResult(cgpa = cgpa, totalGpaCredits = gpaCredits, percentage = percentage)
    }

    fun convertCgpaToPercentage(cgpa: Double, rule: CgpaToPercentageRule?): Double {
        if (cgpa <= 0.0) return 0.0
        if (rule == null) return applyRounding(cgpa * 9.5, null)
        val raw = if (rule.ruleType == "custom_formula" && !rule.formulaExpression.isNullOrBlank()) {
            // Simple safe evaluation for standard "(cgpa - offset) * factor" patterns
            val expr = rule.formulaExpression.lowercase().replace(" ", "")
            when {
                expr.contains("-0.75") && expr.contains("*10") -> (cgpa - 0.75) * 10.0
                expr.contains("-0.5") && expr.contains("*10") -> (cgpa - 0.5) * 10.0
                else -> cgpa * (rule.multiplier ?: 9.5)
            }
        } else {
            cgpa * (rule.multiplier ?: 9.5)
        }
        return applyRounding(raw.coerceIn(0.0, 100.0), null)
    }

    fun resolveGradeFromPercentage(percentage: Double, scale: List<GradeScaleEntry>): GradeScaleEntry? {
        return scale
            .filter { it.minPercentage != null }
            .sortedByDescending { it.minPercentage }
            .firstOrNull { percentage >= (it.minPercentage ?: 0.0) }
    }
}
