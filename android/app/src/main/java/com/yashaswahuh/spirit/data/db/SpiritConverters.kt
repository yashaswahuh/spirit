package com.yashaswahuh.spirit.data.db

import androidx.room.TypeConverter
import com.yashaswahuh.spirit.data.model.AssessmentRuleParams
import com.yashaswahuh.spirit.data.model.GradeScaleEntry
import com.yashaswahuh.spirit.data.model.GradingSchemeData
import com.yashaswahuh.spirit.data.model.PeriodTiming
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SpiritConverters {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toIntList(value: String?): List<Int>? = value?.let { json.decodeFromString(it) }

    @TypeConverter
    fun fromPeriodTimingList(value: List<PeriodTiming>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toPeriodTimingList(value: String?): List<PeriodTiming>? = value?.let { json.decodeFromString(it) }

    @TypeConverter
    fun fromGradingSchemeData(value: GradingSchemeData?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toGradingSchemeData(value: String?): GradingSchemeData? = value?.let { json.decodeFromString(it) }

    @TypeConverter
    fun fromGradeScaleList(value: List<GradeScaleEntry>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toGradeScaleList(value: String?): List<GradeScaleEntry>? = value?.let { json.decodeFromString(it) }

    @TypeConverter
    fun fromAssessmentRuleParams(value: AssessmentRuleParams?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toAssessmentRuleParams(value: String?): AssessmentRuleParams? = value?.let { json.decodeFromString(it) }
}
