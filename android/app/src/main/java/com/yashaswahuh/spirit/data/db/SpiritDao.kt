package com.yashaswahuh.spirit.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.yashaswahuh.spirit.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SpiritDao {
    // Reactive Flows (active non-deleted rows)
    @Query("SELECT * FROM profile WHERE deletedAt IS NULL")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM program WHERE deletedAt IS NULL")
    fun observePrograms(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM grading_scheme WHERE deletedAt IS NULL")
    fun observeGradingSchemes(): Flow<List<GradingSchemeEntity>>

    @Query("SELECT * FROM term WHERE deletedAt IS NULL ORDER BY number ASC")
    fun observeTerms(): Flow<List<TermEntity>>

    @Query("SELECT * FROM course WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM timetable_version WHERE deletedAt IS NULL ORDER BY effectiveFrom DESC")
    fun observeTimetableVersions(): Flow<List<TimetableVersionEntity>>

    @Query("SELECT * FROM timetable_slot WHERE deletedAt IS NULL ORDER BY weekday ASC, startTime ASC")
    fun observeTimetableSlots(): Flow<List<TimetableSlotEntity>>

    @Query("SELECT * FROM timetable_override WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeTimetableOverrides(): Flow<List<TimetableOverrideEntity>>

    @Query("SELECT * FROM calendar_event WHERE deletedAt IS NULL ORDER BY date ASC")
    fun observeCalendarEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM attendance_record WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM assessment_component WHERE deletedAt IS NULL")
    fun observeAssessmentComponents(): Flow<List<AssessmentComponentEntity>>

    @Query("SELECT * FROM mark WHERE deletedAt IS NULL")
    fun observeMarks(): Flow<List<MarkEntity>>

    @Query("SELECT * FROM grade_result WHERE deletedAt IS NULL ORDER BY attemptNumber DESC")
    fun observeGradeResults(): Flow<List<GradeResultEntity>>

    @Query("SELECT * FROM task WHERE deletedAt IS NULL ORDER BY done ASC, dueAt ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    // One-shot full reads (including soft-deleted for backups)
    @Query("SELECT * FROM profile") suspend fun getAllProfiles(): List<ProfileEntity>
    @Query("SELECT * FROM program") suspend fun getAllPrograms(): List<ProgramEntity>
    @Query("SELECT * FROM grading_scheme") suspend fun getAllGradingSchemes(): List<GradingSchemeEntity>
    @Query("SELECT * FROM term") suspend fun getAllTerms(): List<TermEntity>
    @Query("SELECT * FROM course") suspend fun getAllCourses(): List<CourseEntity>
    @Query("SELECT * FROM timetable_version") suspend fun getAllTimetableVersions(): List<TimetableVersionEntity>
    @Query("SELECT * FROM timetable_slot") suspend fun getAllTimetableSlots(): List<TimetableSlotEntity>
    @Query("SELECT * FROM timetable_override") suspend fun getAllTimetableOverrides(): List<TimetableOverrideEntity>
    @Query("SELECT * FROM calendar_event") suspend fun getAllCalendarEvents(): List<CalendarEventEntity>
    @Query("SELECT * FROM attendance_record") suspend fun getAllAttendanceRecords(): List<AttendanceRecordEntity>
    @Query("SELECT * FROM assessment_component") suspend fun getAllAssessmentComponents(): List<AssessmentComponentEntity>
    @Query("SELECT * FROM mark") suspend fun getAllMarks(): List<MarkEntity>
    @Query("SELECT * FROM grade_result") suspend fun getAllGradeResults(): List<GradeResultEntity>
    @Query("SELECT * FROM task") suspend fun getAllTasks(): List<TaskEntity>

    // Upserts
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProfiles(items: List<ProfileEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertPrograms(items: List<ProgramEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGradingSchemes(items: List<GradingSchemeEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTerms(items: List<TermEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCourses(items: List<CourseEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableVersions(items: List<TimetableVersionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableSlots(items: List<TimetableSlotEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableOverrides(items: List<TimetableOverrideEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCalendarEvents(items: List<CalendarEventEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAttendanceRecords(items: List<AttendanceRecordEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAssessmentComponents(items: List<AssessmentComponentEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertMarks(items: List<MarkEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGradeResults(items: List<GradeResultEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTasks(items: List<TaskEntity>)

    // Single item convenience
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProfile(item: ProfileEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProgram(item: ProgramEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGradingScheme(item: GradingSchemeEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTerm(item: TermEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCourse(item: CourseEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableVersion(item: TimetableVersionEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableSlot(item: TimetableSlotEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTimetableOverride(item: TimetableOverrideEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCalendarEvent(item: CalendarEventEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAttendanceRecord(item: AttendanceRecordEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAssessmentComponent(item: AssessmentComponentEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertMark(item: MarkEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertGradeResult(item: GradeResultEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertTask(item: TaskEntity)

    // Hard deletes for demo cleanup or full reset
    @Query("DELETE FROM profile WHERE isDemo = 1") suspend fun deleteDemoProfiles()
    @Query("DELETE FROM program WHERE isDemo = 1") suspend fun deleteDemoPrograms()
    @Query("DELETE FROM grading_scheme WHERE isDemo = 1") suspend fun deleteDemoGradingSchemes()
    @Query("DELETE FROM term WHERE isDemo = 1") suspend fun deleteDemoTerms()
    @Query("DELETE FROM course WHERE isDemo = 1") suspend fun deleteDemoCourses()
    @Query("DELETE FROM timetable_version WHERE isDemo = 1") suspend fun deleteDemoTimetableVersions()
    @Query("DELETE FROM timetable_slot WHERE isDemo = 1") suspend fun deleteDemoTimetableSlots()
    @Query("DELETE FROM timetable_override WHERE isDemo = 1") suspend fun deleteDemoTimetableOverrides()
    @Query("DELETE FROM calendar_event WHERE isDemo = 1") suspend fun deleteDemoCalendarEvents()
    @Query("DELETE FROM attendance_record WHERE isDemo = 1") suspend fun deleteDemoAttendanceRecords()
    @Query("DELETE FROM assessment_component WHERE isDemo = 1") suspend fun deleteDemoAssessmentComponents()
    @Query("DELETE FROM mark WHERE isDemo = 1") suspend fun deleteDemoMarks()
    @Query("DELETE FROM grade_result WHERE isDemo = 1") suspend fun deleteDemoGradeResults()
    @Query("DELETE FROM task WHERE isDemo = 1") suspend fun deleteDemoTasks()

    @Transaction
    suspend fun clearAllDemoData() {
        deleteDemoTasks()
        deleteDemoGradeResults()
        deleteDemoMarks()
        deleteDemoAssessmentComponents()
        deleteDemoAttendanceRecords()
        deleteDemoCalendarEvents()
        deleteDemoTimetableOverrides()
        deleteDemoTimetableSlots()
        deleteDemoTimetableVersions()
        deleteDemoCourses()
        deleteDemoTerms()
        deleteDemoPrograms()
        deleteDemoGradingSchemes()
        deleteDemoProfiles()
    }

    @Query("DELETE FROM profile") suspend fun clearProfiles()
    @Query("DELETE FROM program") suspend fun clearPrograms()
    @Query("DELETE FROM grading_scheme") suspend fun clearGradingSchemes()
    @Query("DELETE FROM term") suspend fun clearTerms()
    @Query("DELETE FROM course") suspend fun clearCourses()
    @Query("DELETE FROM timetable_version") suspend fun clearTimetableVersions()
    @Query("DELETE FROM timetable_slot") suspend fun clearTimetableSlots()
    @Query("DELETE FROM timetable_override") suspend fun clearTimetableOverrides()
    @Query("DELETE FROM calendar_event") suspend fun clearCalendarEvents()
    @Query("DELETE FROM attendance_record") suspend fun clearAttendanceRecords()
    @Query("DELETE FROM assessment_component") suspend fun clearAssessmentComponents()
    @Query("DELETE FROM mark") suspend fun clearMarks()
    @Query("DELETE FROM grade_result") suspend fun clearGradeResults()
    @Query("DELETE FROM task") suspend fun clearTasks()

    @Transaction
    suspend fun clearAllData() {
        clearTasks()
        clearGradeResults()
        clearMarks()
        clearAssessmentComponents()
        clearAttendanceRecords()
        clearCalendarEvents()
        clearTimetableOverrides()
        clearTimetableSlots()
        clearTimetableVersions()
        clearCourses()
        clearTerms()
        clearPrograms()
        clearGradingSchemes()
        clearProfiles()
    }
}
