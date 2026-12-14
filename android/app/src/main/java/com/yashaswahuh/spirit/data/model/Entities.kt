package com.yashaswahuh.spirit.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

const val LOCAL_USER_ID = "00000000-0000-0000-0000-000000000001"

@Serializable
data class GradeScaleEntry(
    val letter: String,
    val points: Double,
    @SerialName("min_percentage") val minPercentage: Double? = null,
    @SerialName("max_percentage") val maxPercentage: Double? = null,
    val description: String? = null
)

@Serializable
data class CgpaToPercentageRule(
    @SerialName("rule_type") val ruleType: String = "multiplier",
    val multiplier: Double? = 9.5,
    @SerialName("formula_expression") val formulaExpression: String? = null
)

@Serializable
data class RoundingRule(
    val precision: Int = 2,
    val mode: String = "round"
)

@Serializable
data class DivisionThreshold(
    val name: String,
    @SerialName("min_percentage") val minPercentage: Double
)

@Serializable
data class GradingSchemeData(
    val type: String = "point_scale",
    val scale: List<GradeScaleEntry> = emptyList(),
    @SerialName("pass_mark") val passMark: Double = 40.0,
    @SerialName("max_point") val maxPoint: Double = 10.0,
    @SerialName("cgpa_to_percentage") val cgpaToPercentage: CgpaToPercentageRule = CgpaToPercentageRule(),
    val rounding: RoundingRule = RoundingRule(),
    @SerialName("division_thresholds") val divisionThresholds: List<DivisionThreshold>? = null,
    @SerialName("repeat_handling") val repeatHandling: String? = "replace_old",
    val notes: String? = null
)

@Serializable
data class PeriodTiming(
    val id: String,
    val name: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("is_break") val isBreak: Boolean = false
)

@Serializable
data class AssessmentRuleParams(
    val n: Int? = null,
    val count: Int? = null
)

@Entity(tableName = "profile")
@Serializable
data class ProfileEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val name: String,
    val region: String = "IN",
    val theme: String = "system",
    val accent: String = "indigo",
    @SerialName("default_attendance_threshold") val defaultAttendanceThreshold: Double = 75.0
)

@Entity(tableName = "program")
@Serializable
data class ProgramEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("degree_type") val degreeType: String = "BTech",
    @SerialName("branch_department") val branchDepartment: String = "Computer Science & Engineering",
    @SerialName("start_year") val startYear: Int = 2024,
    @SerialName("duration_years") val durationYears: Int = 4,
    @SerialName("entry_type") val entryType: String = "regular",
    @SerialName("term_system") val termSystem: String = "semester",
    @SerialName("grading_scheme_id") val gradingSchemeId: String
)

@Entity(tableName = "grading_scheme")
@Serializable
data class GradingSchemeEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val name: String,
    @SerialName("is_preset") val isPreset: Boolean = true,
    @SerialName("scheme_data") val schemeData: GradingSchemeData
)

@Entity(tableName = "term")
@Serializable
data class TermEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("program_id") val programId: String,
    val number: Int = 1,
    val name: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    val sgpa: Double? = null,
    val status: String = "ongoing",
    @SerialName("attendance_threshold") val attendanceThreshold: Double? = 75.0,
    @SerialName("working_days") val workingDays: List<Int>? = listOf(1, 2, 3, 4, 5, 6),
    @SerialName("period_timings") val periodTimings: List<PeriodTiming>? = emptyList(),
    @SerialName("saturday_rule") val saturdayRule: String? = "second_saturday_off",
    @SerialName("lab_attendance_rule") val labAttendanceRule: String? = "per_hour"
)

@Entity(tableName = "course")
@Serializable
data class CourseEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("term_id") val termId: String,
    val name: String,
    val code: String = "",
    val credits: Double = 4.0,
    val type: String = "theory",
    @SerialName("counts_toward_gpa") val countsTowardGpa: Boolean = true,
    @SerialName("attendance_threshold_override") val attendanceThresholdOverride: Double? = null,
    val color: String = "#4F46E5",
    @SerialName("medical_counts_as_present") val medicalCountsAsPresent: Boolean = true,
    @SerialName("duty_leave_counts_as_present") val dutyLeaveCountsAsPresent: Boolean = true,
    @SerialName("initial_attended") val initialAttended: Double = 0.0,
    @SerialName("initial_conducted") val initialConducted: Double = 0.0,
    @SerialName("tracking_start_date") val trackingStartDate: String? = null,
    @SerialName("min_internal_marks") val minInternalMarks: Double? = null,
    @SerialName("min_end_sem_marks") val minEndSemMarks: Double? = null,
    @SerialName("pass_marks") val passMarks: Double? = null,
    @SerialName("grade_band_override") val gradeBandOverride: List<GradeScaleEntry>? = null,
    val faculty: String? = null,
    @SerialName("lab_attendance_rule") val labAttendanceRule: String? = null,
    @SerialName("split_attendance") val splitAttendance: Boolean = false,
    @SerialName("lab_attendance_threshold_override") val labAttendanceThresholdOverride: Double? = null,
    @SerialName("initial_theory_attended") val initialTheoryAttended: Double = 0.0,
    @SerialName("initial_theory_conducted") val initialTheoryConducted: Double = 0.0,
    @SerialName("initial_lab_attended") val initialLabAttended: Double = 0.0,
    @SerialName("initial_lab_conducted") val initialLabConducted: Double = 0.0,
    @SerialName("min_theory_internal_marks") val minTheoryInternalMarks: Double? = null,
    @SerialName("min_theory_end_sem_marks") val minTheoryEndSemMarks: Double? = null,
    @SerialName("theory_pass_marks") val theoryPassMarks: Double? = null,
    @SerialName("min_lab_internal_marks") val minLabInternalMarks: Double? = null,
    @SerialName("min_lab_end_sem_marks") val minLabEndSemMarks: Double? = null,
    @SerialName("lab_pass_marks") val labPassMarks: Double? = null
)

@Entity(tableName = "timetable_version")
@Serializable
data class TimetableVersionEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("term_id") val termId: String,
    val name: String,
    @SerialName("effective_from") val effectiveFrom: String
)

@Entity(tableName = "timetable_slot")
@Serializable
data class TimetableSlotEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("course_id") val courseId: String,
    @SerialName("version_id") val versionId: String? = null,
    val weekday: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    val faculty: String? = null,
    @SerialName("component_type") val componentType: String = "theory",
    val weight: Double = 1.0,
    @SerialName("attendance_weight") val attendanceWeight: Double? = null,
    @SerialName("period_name") val periodName: String? = null,
    @SerialName("is_exam_slot") val isExamSlot: Boolean = false,
    @SerialName("exam_id") val examId: String? = null,
    @SerialName("exam_title") val examTitle: String? = null,
    @SerialName("is_cancelled_for_exam") val isCancelledForExam: Boolean = false,
    @SerialName("cancel_reason") val cancelReason: String? = null
)

@Entity(tableName = "timetable_override")
@Serializable
data class TimetableOverrideEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("term_id") val termId: String,
    val date: String,
    val action: String,
    @SerialName("original_slot_id") val originalSlotId: String? = null,
    @SerialName("course_id") val courseId: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val room: String? = null,
    val faculty: String? = null,
    @SerialName("component_type") val componentType: String = "theory",
    val weight: Double = 1.0,
    val note: String? = null
)

@Entity(tableName = "calendar_event")
@Serializable
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val date: String,
    @SerialName("end_date") val endDate: String? = null,
    val type: String,
    @SerialName("swap_target_weekday") val swapTargetWeekday: Int? = null,
    val note: String? = null
)

@Entity(tableName = "attendance_record")
@Serializable
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("course_id") val courseId: String,
    val date: String,
    @SerialName("slot_id") val slotId: String? = null,
    val status: String,
    val weight: Double = 1.0,
    @SerialName("override_id") val overrideId: String? = null,
    val note: String? = null,
    @SerialName("component_type") val componentType: String? = null
)

@Entity(tableName = "assessment_component")
@Serializable
data class AssessmentComponentEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("course_id") val courseId: String,
    val name: String,
    @SerialName("max_marks") val maxMarks: Double,
    val weightage: Double,
    val rule: String = "normal",
    @SerialName("rule_group") val ruleGroup: String? = null,
    @SerialName("rule_params") val ruleParams: AssessmentRuleParams? = null,
    @SerialName("is_end_sem") val isEndSem: Boolean = false,
    @SerialName("min_pass_marks") val minPassMarks: Double? = null,
    @SerialName("component_type") val componentType: String? = null
)

@Entity(tableName = "mark")
@Serializable
data class MarkEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("component_id") val componentId: String,
    @SerialName("obtained_marks") val obtainedMarks: Double? = null,
    val status: String = "entered"
)

@Entity(tableName = "grade_result")
@Serializable
data class GradeResultEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("course_id") val courseId: String,
    @SerialName("term_id") val termId: String? = null,
    @SerialName("letter_grade") val letterGrade: String? = null,
    @SerialName("grade_points") val gradePoints: Double? = null,
    @SerialName("attempt_number") val attemptNumber: Int = 1,
    @SerialName("is_passing") val isPassing: Boolean = true
)

@Entity(tableName = "task")
@Serializable
data class TaskEntity(
    @PrimaryKey val id: String,
    @SerialName("user_id") val userId: String = LOCAL_USER_ID,
    @SerialName("is_demo") val isDemo: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val title: String,
    val type: String = "assignment",
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    @SerialName("course_id") val courseId: String? = null,
    val done: Boolean = false,
    val syllabus: String? = null,
    val notes: String? = null,
    val venue: String? = null,
    val priority: String? = "medium",
    val weightage: Double? = null,
    @SerialName("max_marks") val maxMarks: Double? = null,
    @SerialName("obtained_marks") val obtainedMarks: Double? = null,
    @SerialName("seat_number") val seatNumber: String? = null,
    @SerialName("calendar_event_id") val calendarEventId: String? = null,
    @SerialName("reminder_offset") val reminderOffset: Int? = null,
    @SerialName("exam_class_mode") val examClassMode: String? = null
)

@Serializable
data class BackupDataTables(
    val profile: List<ProfileEntity> = emptyList(),
    @SerialName("grading_scheme") val gradingScheme: List<GradingSchemeEntity> = emptyList(),
    val program: List<ProgramEntity> = emptyList(),
    val term: List<TermEntity> = emptyList(),
    val course: List<CourseEntity> = emptyList(),
    @SerialName("timetable_version") val timetableVersion: List<TimetableVersionEntity> = emptyList(),
    @SerialName("timetable_slot") val timetableSlot: List<TimetableSlotEntity> = emptyList(),
    @SerialName("timetable_override") val timetableOverride: List<TimetableOverrideEntity> = emptyList(),
    @SerialName("calendar_event") val calendarEvent: List<CalendarEventEntity> = emptyList(),
    @SerialName("attendance_record") val attendanceRecord: List<AttendanceRecordEntity> = emptyList(),
    @SerialName("assessment_component") val assessmentComponent: List<AssessmentComponentEntity> = emptyList(),
    val mark: List<MarkEntity> = emptyList(),
    @SerialName("grade_result") val gradeResult: List<GradeResultEntity> = emptyList(),
    val task: List<TaskEntity> = emptyList()
)

@Serializable
data class BackupPreferencesPayload(
    val theme: String? = null,
    val accent: String? = null,
    val uiStyle: String? = null,
    val weekStart: Int? = null,
    val timeFormat: String? = null,
    val dateFormat: String? = null,
    val labAttendanceRule: String? = null,
    val defaultSplitAttendance: Boolean? = null
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BackupPayload(
    val app: String = "spirit",
    @SerialName("version")
    @JsonNames("schemaVersion", "schema_version")
    val schemaVersion: Int = 1,
    @SerialName("exported_at")
    @JsonNames("exportedAt")
    val exportedAt: String = "",
    val data: BackupDataTables = BackupDataTables(),
    @SerialName("settings")
    @JsonNames("preferences")
    val preferences: BackupPreferencesPayload? = null
)
