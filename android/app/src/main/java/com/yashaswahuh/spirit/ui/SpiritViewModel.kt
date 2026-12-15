package com.yashaswahuh.spirit.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yashaswahuh.spirit.data.db.PresetsAndDemo
import com.yashaswahuh.spirit.data.db.SpiritDatabase
import com.yashaswahuh.spirit.data.model.*
import com.yashaswahuh.spirit.data.prefs.PreferencesRepository
import com.yashaswahuh.spirit.data.prefs.UserPreferences
import com.yashaswahuh.spirit.engine.*
import com.yashaswahuh.spirit.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SpiritUiState(
    val isLoading: Boolean = true,
    val profile: ProfileEntity? = null,
    val program: ProgramEntity? = null,
    val gradingSchemes: List<GradingSchemeEntity> = emptyList(),
    val activeScheme: GradingSchemeEntity? = null,
    val terms: List<TermEntity> = emptyList(),
    val activeTerm: TermEntity? = null,
    val courses: List<CourseEntity> = emptyList(),
    val versions: List<TimetableVersionEntity> = emptyList(),
    val slots: List<TimetableSlotEntity> = emptyList(),
    val overrides: List<TimetableOverrideEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val assessmentComponents: List<AssessmentComponentEntity> = emptyList(),
    val marks: List<MarkEntity> = emptyList(),
    val gradeResults: List<GradeResultEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val statsByCourse: Map<String, AttendanceStats> = emptyMap(),
    val todaySchedule: ResolvedDaySchedule = ResolvedDaySchedule(LocalDate.now().toString()),
    val skipTomorrowResult: SkipTomorrowResult? = null,
    val unmarkedClasses: List<Pair<String, TimetableSlotEntity>> = emptyList(),
    val isDemoMode: Boolean = false,
    val message: String? = null,
    val isCheckingUpdate: Boolean = false,
    val updateOutcome: UpdateCheckOutcome? = null,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle
) {
    val unmarkedCount: Int get() = unmarkedClasses.size
}

class SpiritViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = SpiritDatabase.getInstance(application).spiritDao()
    val prefsRepo = PreferencesRepository(application)

    private val _message = MutableStateFlow<String?>(null)
    private val _isCheckingUpdate = MutableStateFlow(false)
    private val _updateOutcome = MutableStateFlow<UpdateCheckOutcome?>(null)
    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)

    private data class CoreBundle(
        val profiles: List<ProfileEntity>,
        val programs: List<ProgramEntity>,
        val schemes: List<GradingSchemeEntity>,
        val terms: List<TermEntity>,
        val courses: List<CourseEntity>,
        val versions: List<TimetableVersionEntity>,
        val slots: List<TimetableSlotEntity>,
        val overrides: List<TimetableOverrideEntity>,
        val events: List<CalendarEventEntity>,
        val records: List<AttendanceRecordEntity>,
        val components: List<AssessmentComponentEntity>,
        val marks: List<MarkEntity>,
        val gradeResults: List<GradeResultEntity>,
        val tasks: List<TaskEntity>,
        val prefs: UserPreferences
    )

    private val dbFlow: Flow<CoreBundle> = combine(
        combine(
            dao.observeProfiles(),
            dao.observePrograms(),
            dao.observeGradingSchemes(),
            dao.observeTerms(),
            dao.observeCourses()
        ) { p, pr, sc, t, c -> listOf(p, pr, sc, t, c) },
        combine(
            dao.observeTimetableVersions(),
            dao.observeTimetableSlots(),
            dao.observeTimetableOverrides(),
            dao.observeCalendarEvents(),
            dao.observeAttendanceRecords()
        ) { v, s, o, e, r -> listOf(v, s, o, e, r) },
        combine(
            dao.observeAssessmentComponents(),
            dao.observeMarks(),
            dao.observeGradeResults(),
            dao.observeTasks(),
            prefsRepo.preferences
        ) { ac, m, gr, tk, pf -> listOf(ac, m, gr, tk, pf) }
    ) { a, b, c ->
        @Suppress("UNCHECKED_CAST")
        CoreBundle(
            profiles = a[0] as List<ProfileEntity>,
            programs = a[1] as List<ProgramEntity>,
            schemes = a[2] as List<GradingSchemeEntity>,
            terms = a[3] as List<TermEntity>,
            courses = a[4] as List<CourseEntity>,
            versions = b[0] as List<TimetableVersionEntity>,
            slots = b[1] as List<TimetableSlotEntity>,
            overrides = b[2] as List<TimetableOverrideEntity>,
            events = b[3] as List<CalendarEventEntity>,
            records = b[4] as List<AttendanceRecordEntity>,
            components = c[0] as List<AssessmentComponentEntity>,
            marks = c[1] as List<MarkEntity>,
            gradeResults = c[2] as List<GradeResultEntity>,
            tasks = c[3] as List<TaskEntity>,
            prefs = c[4] as UserPreferences
        )
    }

    private val derivedCoreFlow: Flow<SpiritUiState> = dbFlow.map { core ->
        val profile = core.profiles.firstOrNull()
        val program = core.programs.firstOrNull()
        val activeTerm = core.terms.firstOrNull { it.status == "ongoing" } ?: core.terms.firstOrNull()
        val schemes = core.schemes.ifEmpty { PresetsAndDemo.builtInGradingSchemes() }
        val activeScheme = schemes.firstOrNull { it.id == program?.gradingSchemeId } ?: schemes.firstOrNull()
        val termCourses = if (activeTerm != null) core.courses.filter { it.termId == activeTerm.id } else core.courses

        val threshold = activeTerm?.attendanceThreshold ?: profile?.defaultAttendanceThreshold ?: 75.0
        val statsMap = core.courses.associate { c ->
            c.id to AttendanceEngine.computeCourseAttendanceStats(
                course = c,
                records = core.records,
                defaultThreshold = threshold,
                slots = core.slots,
                globalLabRule = core.prefs.labAttendanceRule,
                saturdayRule = activeTerm?.saturdayRule
            )
        }

        val todayStr = LocalDate.now().toString()
        val tomorrowStr = LocalDate.now().plusDays(1).toString()
        val workingDays = activeTerm?.workingDays ?: listOf(1, 2, 3, 4, 5, 6)

        val todaySchedule = TimetableEngine.resolveDaySchedule(
            dateStr = todayStr,
            versions = core.versions,
            slots = core.slots,
            calendarEvents = core.events,
            overrides = core.overrides,
            workingDays = workingDays,
            saturdayRule = activeTerm?.saturdayRule,
            examTasks = core.tasks
        )

        val skipTomorrow = if (termCourses.isNotEmpty()) {
            WhatIfEngine.canISkipTomorrow(
                tomorrowStr = tomorrowStr,
                courses = termCourses,
                statsByCourse = statsMap,
                versions = core.versions,
                slots = core.slots,
                calendarEvents = core.events,
                overrides = core.overrides,
                workingDays = workingDays,
                saturdayRule = activeTerm?.saturdayRule,
                globalLabRule = core.prefs.labAttendanceRule
            )
        } else null

        val unmarkedList = if (activeTerm != null && termCourses.isNotEmpty()) {
            AttendanceEngine.findUnmarkedClasses(
                startDate = activeTerm.startDate,
                endDate = todayStr,
                slots = core.slots,
                versions = core.versions,
                overrides = core.overrides,
                calendarEvents = core.events,
                records = core.records,
                courses = termCourses,
                workingDays = workingDays,
                saturdayRule = activeTerm.saturdayRule
            )
        } else emptyList()

        val isDemo = core.courses.any { it.isDemo } || core.profiles.any { it.isDemo }

        SpiritUiState(
            isLoading = false,
            profile = profile,
            program = program,
            gradingSchemes = schemes,
            activeScheme = activeScheme,
            terms = core.terms,
            activeTerm = activeTerm,
            courses = core.courses,
            versions = core.versions,
            slots = core.slots,
            overrides = core.overrides,
            calendarEvents = core.events,
            attendanceRecords = core.records,
            assessmentComponents = core.components,
            marks = core.marks,
            gradeResults = core.gradeResults,
            tasks = core.tasks,
            preferences = core.prefs,
            statsByCourse = statsMap,
            todaySchedule = todaySchedule,
            skipTomorrowResult = skipTomorrow,
            unmarkedClasses = unmarkedList,
            isDemoMode = isDemo
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SpiritUiState> = combine(
        derivedCoreFlow,
        _message,
        _isCheckingUpdate,
        _updateOutcome,
        _downloadState
    ) { base, msg, checkingUpd, updOutcome, dlState ->
        base.copy(
            message = msg,
            isCheckingUpdate = checkingUpd,
            updateOutcome = updOutcome,
            downloadState = dlState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SpiritUiState())

    fun clearMessage() { _message.value = null }
    private fun notify(msg: String) { _message.value = msg }

    private fun nowIso() = Instant.now().toString()
    private fun uuid() = UUID.randomUUID().toString()

    // Onboarding
    fun completeOnboarding(
        name: String,
        degreeType: String,
        branch: String,
        termName: String,
        schemeId: String,
        threshold: Double
    ) = viewModelScope.launch {
        val now = nowIso()
        val schemes = PresetsAndDemo.builtInGradingSchemes(now)
        dao.upsertGradingSchemes(schemes)
        val progId = uuid()
        val today = LocalDate.now()
        dao.upsertProfile(
            ProfileEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                name = name.ifBlank { "Student" }, defaultAttendanceThreshold = threshold
            )
        )
        dao.upsertProgram(
            ProgramEntity(
                id = progId, createdAt = now, updatedAt = now,
                degreeType = degreeType, branchDepartment = branch,
                startYear = today.year, gradingSchemeId = schemeId
            )
        )
        dao.upsertTerm(
            TermEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                programId = progId, number = 1,
                name = termName.ifBlank { "Semester 1" },
                startDate = today.minusDays(14).toString(),
                endDate = today.plusMonths(4).toString(),
                status = "ongoing",
                attendanceThreshold = threshold,
                periodTimings = PresetsAndDemo.defaultPeriodTimings()
            )
        )
    }

    fun loadDemoData() = viewModelScope.launch {
        PresetsAndDemo.seedDemoSemester(dao)
        notify("Demo semester loaded!")
    }

    fun clearDemoData() = viewModelScope.launch {
        dao.clearAllDemoData()
        notify("Demo data cleared.")
    }

    // Attendance actions
    fun markAttendance(
        courseId: String,
        dateStr: String,
        slotId: String?,
        status: String,
        weight: Double = 1.0,
        componentType: String? = null
    ) = viewModelScope.launch {
        val existing = uiState.value.attendanceRecords.firstOrNull {
            it.deletedAt == null && it.courseId == courseId && it.date == dateStr &&
                (slotId == null || it.slotId == slotId)
        }
        val now = nowIso()
        if (existing != null && existing.status == status) {
            dao.upsertAttendanceRecord(existing.copy(deletedAt = now, updatedAt = now))
        } else if (existing != null) {
            dao.upsertAttendanceRecord(existing.copy(status = status, weight = weight, updatedAt = now))
        } else {
            dao.upsertAttendanceRecord(
                AttendanceRecordEntity(
                    id = uuid(), createdAt = now, updatedAt = now,
                    courseId = courseId, date = dateStr, slotId = slotId,
                    status = status, weight = weight, componentType = componentType
                )
            )
        }
        prefsRepo.incrementChanges()
    }

    fun clearAttendanceLogs(courseId: String? = null) = viewModelScope.launch {
        val now = nowIso()
        val targets = uiState.value.attendanceRecords.filter {
            it.deletedAt == null && (courseId == null || it.courseId == courseId)
        }
        dao.upsertAttendanceRecords(targets.map { it.copy(deletedAt = now, updatedAt = now) })
        notify("Attendance logs cleared.")
    }

    // Course CRUD
    fun saveCourse(course: CourseEntity) = viewModelScope.launch {
        val now = nowIso()
        val item = if (course.id.isBlank()) {
            course.copy(id = uuid(), createdAt = now, updatedAt = now)
        } else {
            course.copy(updatedAt = now)
        }
        dao.upsertCourse(item)
        prefsRepo.incrementChanges()
        notify("Saved ${item.name}")
    }

    fun deleteCourse(course: CourseEntity) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertCourse(course.copy(deletedAt = now, updatedAt = now))
        notify("Removed ${course.name}")
    }

    // Timetable CRUD
    fun saveSlot(slot: TimetableSlotEntity) = viewModelScope.launch {
        val now = nowIso()
        val item = if (slot.id.isBlank()) slot.copy(id = uuid(), createdAt = now, updatedAt = now) else slot.copy(updatedAt = now)
        dao.upsertTimetableSlot(item)
        prefsRepo.incrementChanges()
    }

    fun deleteSlot(slot: TimetableSlotEntity) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertTimetableSlot(slot.copy(deletedAt = now, updatedAt = now))
    }

    fun importParsedTimetable(parsed: ParsedTimetable, replaceExisting: Boolean) = viewModelScope.launch {
        if (parsed.slots.isEmpty()) {
            notify("No timetable slots to import")
            return@launch
        }
        val state = uiState.value
        val termId = state.activeTerm?.id ?: state.terms.firstOrNull()?.id ?: return@launch
        val now = nowIso()

        val versionId = state.versions.firstOrNull()?.id ?: uuid().also { newVerId ->
            dao.upsertTimetableVersion(
                TimetableVersionEntity(
                    id = newVerId,
                    createdAt = now,
                    updatedAt = now,
                    termId = termId,
                    name = "Imported Schedule",
                    effectiveFrom = state.activeTerm?.startDate ?: LocalDate.now().toString()
                )
            )
        }

        val keyToCourseId = mutableMapOf<String, String>()
        val newCourses = mutableListOf<CourseEntity>()
        for (c in parsed.courses) {
            if (c.existingCourseId != null) {
                keyToCourseId[c.key] = c.existingCourseId
            } else {
                val cid = uuid()
                keyToCourseId[c.key] = cid
                newCourses.add(
                    CourseEntity(
                        id = cid,
                        createdAt = now,
                        updatedAt = now,
                        termId = termId,
                        name = c.name,
                        code = c.code,
                        credits = if (c.type == "lab") 2.0 else 3.0,
                        type = c.type,
                        color = c.color
                    )
                )
            }
        }
        if (newCourses.isNotEmpty()) dao.upsertCourses(newCourses)

        if (replaceExisting) {
            val toDelete = state.slots.filter { it.deletedAt == null && (it.versionId == null || it.versionId == versionId) }
            if (toDelete.isNotEmpty()) {
                dao.upsertTimetableSlots(toDelete.map { it.copy(deletedAt = now, updatedAt = now) })
            }
        }

        val newSlots = parsed.slots.mapNotNull { s ->
            val cid = keyToCourseId[s.courseKey] ?: return@mapNotNull null
            TimetableSlotEntity(
                id = uuid(),
                createdAt = now,
                updatedAt = now,
                courseId = cid,
                versionId = versionId,
                weekday = s.weekday,
                startTime = s.startTime,
                endTime = s.endTime,
                room = s.room,
                componentType = s.componentType,
                weight = s.weight
            )
        }
        dao.upsertTimetableSlots(newSlots)
        prefsRepo.incrementChanges()
        notify("Imported ${newSlots.size} slots (${newCourses.size} new subjects)")
    }

    fun saveTimetableVersion(name: String, effectiveFrom: String) = viewModelScope.launch {
        val termId = uiState.value.activeTerm?.id ?: return@launch
        val now = nowIso()
        dao.upsertTimetableVersion(
            TimetableVersionEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                termId = termId, name = name, effectiveFrom = effectiveFrom
            )
        )
        notify("Created timetable version: $name")
    }

    fun saveOverride(override: TimetableOverrideEntity) = viewModelScope.launch {
        val now = nowIso()
        val item = if (override.id.isBlank()) override.copy(id = uuid(), createdAt = now, updatedAt = now) else override.copy(updatedAt = now)
        dao.upsertTimetableOverride(item)
        notify("Saved one-off timetable change")
    }

    fun deleteOverride(override: TimetableOverrideEntity) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertTimetableOverride(override.copy(deletedAt = now, updatedAt = now))
    }

    fun saveCalendarEvent(date: String, endDate: String?, type: String, swapWeekday: Int?, note: String?) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertCalendarEvent(
            CalendarEventEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                date = date, endDate = endDate?.ifBlank { null }, type = type,
                swapTargetWeekday = swapWeekday, note = note?.ifBlank { null }
            )
        )
        notify("Saved calendar event")
    }

    fun deleteCalendarEvent(event: CalendarEventEntity) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertCalendarEvent(event.copy(deletedAt = now, updatedAt = now))
    }

    // Task CRUD
    fun saveTask(task: TaskEntity) = viewModelScope.launch {
        val now = nowIso()
        val item = if (task.id.isBlank()) task.copy(id = uuid(), createdAt = now, updatedAt = now) else task.copy(updatedAt = now)
        dao.upsertTask(item)
        prefsRepo.incrementChanges()
        notify("Saved task: ${item.title}")
    }

    fun toggleTaskDone(task: TaskEntity) = viewModelScope.launch {
        dao.upsertTask(task.copy(done = !task.done, updatedAt = nowIso()))
    }

    fun deleteTask(task: TaskEntity) = viewModelScope.launch {
        val now = nowIso()
        dao.upsertTask(task.copy(deletedAt = now, updatedAt = now))
    }

    // Grades & Assessments
    fun saveAssessmentWithMark(
        courseId: String,
        name: String,
        maxMarks: Double,
        weightage: Double,
        obtainedMarks: Double?,
        isEndSem: Boolean,
        rule: String = "normal",
        ruleGroup: String? = null,
        ruleN: Int? = null
    ) = viewModelScope.launch {
        val now = nowIso()
        val compId = uuid()
        dao.upsertAssessmentComponent(
            AssessmentComponentEntity(
                id = compId, createdAt = now, updatedAt = now,
                courseId = courseId, name = name, maxMarks = maxMarks,
                weightage = weightage, isEndSem = isEndSem,
                rule = rule, ruleGroup = ruleGroup?.ifBlank { null },
                ruleParams = if (rule == "best_of_N" && ruleN != null) AssessmentRuleParams(n = ruleN) else null
            )
        )
        if (obtainedMarks != null) {
            dao.upsertMark(
                MarkEntity(
                    id = uuid(), createdAt = now, updatedAt = now,
                    componentId = compId, obtainedMarks = obtainedMarks, status = "entered"
                )
            )
        }
        prefsRepo.incrementChanges()
    }

    fun saveFinalGrade(courseId: String, termId: String?, letter: String, points: Double, isPassing: Boolean) = viewModelScope.launch {
        val now = nowIso()
        val existingAttempts = uiState.value.gradeResults.filter { it.courseId == courseId }
        val nextAttempt = (existingAttempts.maxOfOrNull { it.attemptNumber } ?: 0) + 1
        dao.upsertGradeResult(
            GradeResultEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                courseId = courseId, termId = termId,
                letterGrade = letter, gradePoints = points,
                attemptNumber = nextAttempt, isPassing = isPassing
            )
        )
        notify("Saved grade $letter ($points)")
    }

    fun switchActiveTerm(term: TermEntity) = viewModelScope.launch {
        val now = nowIso()
        val updated = uiState.value.terms.map { t ->
            if (t.id == term.id) t.copy(status = "ongoing", updatedAt = now)
            else if (t.status == "ongoing") t.copy(status = "completed", updatedAt = now)
            else t
        }
        dao.upsertTerms(updated)
    }

    fun createNewTerm(name: String, startDate: String, endDate: String, makeActive: Boolean) = viewModelScope.launch {
        val progId = uiState.value.program?.id ?: return@launch
        val now = nowIso()
        val nextNum = (uiState.value.terms.maxOfOrNull { it.number } ?: 0) + 1
        if (makeActive) {
            val prev = uiState.value.terms.filter { it.status == "ongoing" }
                .map { it.copy(status = "completed", updatedAt = now) }
            if (prev.isNotEmpty()) dao.upsertTerms(prev)
        }
        dao.upsertTerm(
            TermEntity(
                id = uuid(), createdAt = now, updatedAt = now,
                programId = progId, number = nextNum, name = name,
                startDate = startDate, endDate = endDate,
                status = if (makeActive) "ongoing" else "upcoming",
                attendanceThreshold = uiState.value.profile?.defaultAttendanceThreshold ?: 75.0,
                periodTimings = PresetsAndDemo.defaultPeriodTimings()
            )
        )
        notify("Created $name")
    }

    fun updateTermSettings(term: TermEntity) = viewModelScope.launch {
        dao.upsertTerm(term.copy(updatedAt = nowIso()))
        notify("Updated term settings")
    }

    fun updateGradingSchemeSelection(schemeId: String) = viewModelScope.launch {
        val prog = uiState.value.program ?: return@launch
        dao.upsertProgram(prog.copy(gradingSchemeId = schemeId, updatedAt = nowIso()))
        notify("Updated grading scheme")
    }

    // Profile & Preferences
    fun updateProfile(name: String, threshold: Double, degreeType: String, branch: String) = viewModelScope.launch {
        val now = nowIso()
        uiState.value.profile?.let {
            dao.upsertProfile(it.copy(name = name, defaultAttendanceThreshold = threshold, updatedAt = now))
        }
        uiState.value.program?.let {
            dao.upsertProgram(it.copy(degreeType = degreeType, branchDepartment = branch, updatedAt = now))
        }
        notify("Profile updated")
    }

    fun setThemeMode(mode: String) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccent(accent: String) = viewModelScope.launch { prefsRepo.setAccent(accent) }
    fun setUiStyle(style: String) = viewModelScope.launch { prefsRepo.setUiStyle(style) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    fun setWeekStart(day: Int) = viewModelScope.launch { prefsRepo.setWeekStart(day) }
    fun setTimeFormat(fmt: String) = viewModelScope.launch { prefsRepo.setTimeFormat(fmt) }
    fun setDateFormat(fmt: String) = viewModelScope.launch { prefsRepo.setDateFormat(fmt) }
    fun setLabRule(rule: String) = viewModelScope.launch { prefsRepo.setLabAttendanceRule(rule) }
    fun setDefaultSplit(split: Boolean) = viewModelScope.launch { prefsRepo.setDefaultSplitAttendance(split) }

    fun syncSplitToAllIntegratedCourses(split: Boolean) = viewModelScope.launch {
        val now = nowIso()
        val targets = uiState.value.courses.filter { it.type == "theory_and_lab" && it.splitAttendance != split }
        dao.upsertCourses(targets.map { it.copy(splitAttendance = split, updatedAt = now) })
        notify("Updated ${targets.size} Theory + Lab subjects")
    }

    fun deleteAllDataAndReset() = viewModelScope.launch {
        dao.clearAllData()
        notify("All local data wiped.")
    }

    // Export / Import / Reports
    fun exportJsonBackup(context: Context) = viewModelScope.launch {
        val jsonStr = BackupManager.exportBackupJson(dao, prefsRepo)
        BackupManager.shareTextFile(
            context,
            "spirit-backup-${LocalDate.now()}.json",
            "application/json",
            jsonStr,
            "Export Spirit Backup (JSON)"
        )
    }

    fun importJsonBackup(rawJson: String, mode: String) = viewModelScope.launch {
        runCatching {
            val count = BackupManager.importBackupJson(rawJson, mode, dao, prefsRepo)
            notify("Imported $count records ($mode)")
        }.onFailure {
            notify("Import failed: ${it.message}")
        }
    }

    fun exportCsvAttendance(context: Context) = viewModelScope.launch {
        val csv = BackupManager.exportAttendanceCsv(dao)
        BackupManager.shareTextFile(
            context,
            "spirit-attendance-${LocalDate.now()}.csv",
            "text/csv",
            csv,
            "Export Attendance CSV"
        )
    }

    fun exportPdfReport(context: Context) {
        val st = uiState.value
        val termCourses = st.activeTerm?.let { t -> st.courses.filter { it.termId == t.id } } ?: st.courses
        PdfReportGenerator.generateAndShareAttendanceReport(
            context = context,
            profile = st.profile,
            term = st.activeTerm,
            courses = termCourses,
            statsByCourse = st.statsByCourse
        )
    }

    fun exportTimetableIcs(context: Context) {
        val st = uiState.value
        val ics = IcsExporter.generateTimetableIcs(st.activeTerm, st.slots, st.courses)
        BackupManager.shareTextFile(context, "spirit-timetable.ics", "text/calendar", ics, "Export Timetable (.ics)")
    }

    fun exportTasksIcs(context: Context) {
        val st = uiState.value
        val ics = IcsExporter.generateTasksIcs(st.tasks, st.courses)
        BackupManager.shareTextFile(context, "spirit-tasks.ics", "text/calendar", ics, "Export Tasks & Exams (.ics)")
    }

    fun sendTestNotification(context: Context) {
        val sent = ReminderScheduler.sendNotification(
            context,
            999,
            "Spirit Notifications Active",
            "You'll receive alerts for unmarked classes and upcoming exam deadlines."
        )
        notify(if (sent) "Test notification sent!" else "Please allow notifications in Android Settings.")
    }

    // Native APK Self-Updater
    fun checkForApkUpdate() = viewModelScope.launch {
        _isCheckingUpdate.value = true
        _updateOutcome.value = AppUpdater.checkForUpdate()
        _isCheckingUpdate.value = false
    }

    fun downloadAndInstallApk(context: Context) {
        val outcome = _updateOutcome.value ?: return
        val url = outcome.apkDownloadUrl ?: return
        viewModelScope.launch {
            AppUpdater.downloadApk(context, url, outcome.expectedSha256).collect { state ->
                _downloadState.value = state
                if (state is UpdateDownloadState.ReadyToInstall) {
                    AppUpdater.launchApkInstaller(context, state.apkFile)
                }
            }
        }
    }

    fun installDownloadedApk(context: Context, file: File) {
        AppUpdater.launchApkInstaller(context, file)
    }
}
