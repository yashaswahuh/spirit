package com.yashaswahuh.spirit.data.db

import com.yashaswahuh.spirit.data.model.*
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

object PresetsAndDemo {
    const val PRESET_DISCLAIMER =
        "Preset approximation: Check your university's official regulations and adjust pass marks and grade scales as needed."

    fun builtInGradingSchemes(now: String = Instant.now().toString()): List<GradingSchemeEntity> = listOf(
        GradingSchemeEntity(
            id = "preset-ugc-10-point",
            name = "UGC 10-Point Scale (CBCS)",
            isPreset = true,
            createdAt = now,
            updatedAt = now,
            schemeData = GradingSchemeData(
                type = "point_scale",
                passMark = 40.0,
                maxPoint = 10.0,
                scale = listOf(
                    GradeScaleEntry("O", 10.0, 90.0, description = "Outstanding"),
                    GradeScaleEntry("A+", 9.0, 80.0, description = "Excellent"),
                    GradeScaleEntry("A", 8.0, 70.0, description = "Very Good"),
                    GradeScaleEntry("B+", 7.0, 60.0, description = "Good"),
                    GradeScaleEntry("B", 6.0, 55.0, description = "Above Average"),
                    GradeScaleEntry("C", 5.0, 50.0, description = "Average"),
                    GradeScaleEntry("P", 4.0, 40.0, description = "Pass"),
                    GradeScaleEntry("F", 0.0, 0.0, description = "Fail"),
                    GradeScaleEntry("Ab", 0.0, 0.0, description = "Absent")
                ),
                cgpaToPercentage = CgpaToPercentageRule("multiplier", 9.5),
                rounding = RoundingRule(2, "round"),
                notes = PRESET_DISCLAIMER
            )
        ),
        GradingSchemeEntity(
            id = "preset-aicte-10-point",
            name = "AICTE Recommended 10-Point Scale",
            isPreset = true,
            createdAt = now,
            updatedAt = now,
            schemeData = GradingSchemeData(
                type = "point_scale",
                passMark = 40.0,
                maxPoint = 10.0,
                scale = listOf(
                    GradeScaleEntry("A+", 10.0, 90.0, description = "Outstanding"),
                    GradeScaleEntry("A", 9.0, 80.0, description = "Excellent"),
                    GradeScaleEntry("B+", 8.0, 70.0, description = "Very Good"),
                    GradeScaleEntry("B", 7.0, 60.0, description = "Good"),
                    GradeScaleEntry("C+", 6.0, 50.0, description = "Fair"),
                    GradeScaleEntry("C", 5.0, 45.0, description = "Average"),
                    GradeScaleEntry("D", 4.0, 40.0, description = "Marginal Pass"),
                    GradeScaleEntry("F", 0.0, 0.0, description = "Fail / Arrear")
                ),
                cgpaToPercentage = CgpaToPercentageRule("multiplier", 9.5),
                rounding = RoundingRule(2, "round"),
                notes = PRESET_DISCLAIMER
            )
        ),
        GradingSchemeEntity(
            id = "preset-percentage-division",
            name = "Percentage / Division Scheme (Annual)",
            isPreset = true,
            createdAt = now,
            updatedAt = now,
            schemeData = GradingSchemeData(
                type = "division",
                passMark = 50.0,
                maxPoint = 100.0,
                scale = emptyList(),
                divisionThresholds = listOf(
                    DivisionThreshold("First Class with Distinction", 75.0),
                    DivisionThreshold("First Class", 60.0),
                    DivisionThreshold("Second Class", 50.0),
                    DivisionThreshold("Pass Class", 40.0)
                ),
                cgpaToPercentage = CgpaToPercentageRule("multiplier", 1.0),
                rounding = RoundingRule(2, "round"),
                notes = PRESET_DISCLAIMER
            )
        ),
        GradingSchemeEntity(
            id = "preset-us-4-point",
            name = "Standard 4.0 Point Scale",
            isPreset = true,
            createdAt = now,
            updatedAt = now,
            schemeData = GradingSchemeData(
                type = "point_scale",
                passMark = 60.0,
                maxPoint = 4.0,
                scale = listOf(
                    GradeScaleEntry("A", 4.0, 93.0, description = "Excellent"),
                    GradeScaleEntry("A-", 3.7, 90.0),
                    GradeScaleEntry("B+", 3.3, 87.0),
                    GradeScaleEntry("B", 3.0, 83.0),
                    GradeScaleEntry("B-", 2.7, 80.0),
                    GradeScaleEntry("C+", 2.3, 77.0),
                    GradeScaleEntry("C", 2.0, 73.0),
                    GradeScaleEntry("D", 1.0, 60.0),
                    GradeScaleEntry("F", 0.0, 0.0)
                ),
                cgpaToPercentage = CgpaToPercentageRule("multiplier", 25.0),
                rounding = RoundingRule(2, "round"),
                notes = PRESET_DISCLAIMER
            )
        )
    )

    fun defaultPeriodTimings(): List<PeriodTiming> = listOf(
        PeriodTiming("p1", "Period 1", "09:00", "09:55", false),
        PeriodTiming("p2", "Period 2", "10:00", "10:55", false),
        PeriodTiming("p3", "Period 3", "11:15", "12:10", false),
        PeriodTiming("p4", "Period 4", "12:15", "13:10", false),
        PeriodTiming("p5", "Period 5", "14:00", "14:55", false),
        PeriodTiming("p6", "Period 6", "15:00", "15:55", false),
        PeriodTiming("p7", "Period 7", "16:00", "16:55", false)
    )

    suspend fun seedDemoSemester(dao: SpiritDao) {
        val now = Instant.now().toString()
        val today = LocalDate.now()
        val termStart = today.minusDays(45).toString()
        val termEnd = today.plusDays(60).toString()

        val existingProfiles = dao.getAllProfiles().filter { it.deletedAt == null }
        val existingPrograms = dao.getAllPrograms().filter { it.deletedAt == null }

        val schemeId = "preset-ugc-10-point"
        dao.upsertGradingSchemes(builtInGradingSchemes(now))

        val programId = existingPrograms.firstOrNull()?.id ?: UUID.randomUUID().toString()
        if (existingProfiles.isEmpty()) {
            dao.upsertProfile(
                ProfileEntity(
                    id = UUID.randomUUID().toString(),
                    isDemo = true,
                    createdAt = now,
                    updatedAt = now,
                    name = "Alex (Demo)",
                    region = "IN",
                    theme = "system",
                    accent = "indigo",
                    defaultAttendanceThreshold = 75.0
                )
            )
        }
        if (existingPrograms.isEmpty()) {
            dao.upsertProgram(
                ProgramEntity(
                    id = programId,
                    isDemo = true,
                    createdAt = now,
                    updatedAt = now,
                    degreeType = "BTech",
                    branchDepartment = "Computer Science & Engineering",
                    startYear = today.year - 1,
                    durationYears = 4,
                    entryType = "regular",
                    termSystem = "semester",
                    gradingSchemeId = schemeId
                )
            )
        }

        val termId = UUID.randomUUID().toString()
        val prevTermId = UUID.randomUUID().toString()
        val demoStart = today.minusDays(21).toString()
        dao.upsertTerms(
            listOf(
                TermEntity(
                    id = prevTermId,
                    isDemo = true,
                    createdAt = now,
                    updatedAt = now,
                    programId = programId,
                    number = 2,
                    name = "Semester 2 (Demo)",
                    startDate = today.minusDays(180).toString(),
                    endDate = today.minusDays(60).toString(),
                    status = "completed",
                    attendanceThreshold = 75.0,
                    workingDays = listOf(1, 2, 3, 4, 5, 6),
                    periodTimings = defaultPeriodTimings(),
                    saturdayRule = "second_saturday_off",
                    labAttendanceRule = "per_hour"
                ),
                TermEntity(
                    id = termId,
                    isDemo = true,
                    createdAt = now,
                    updatedAt = now,
                    programId = programId,
                    number = 3,
                    name = "Semester 3 (Demo)",
                    startDate = demoStart,
                    endDate = termEnd,
                    status = "ongoing",
                    attendanceThreshold = 75.0,
                    workingDays = listOf(1, 2, 3, 4, 5, 6),
                    periodTimings = defaultPeriodTimings(),
                    saturdayRule = "second_saturday_off",
                    labAttendanceRule = "per_hour"
                )
            )
        )

        val dsaId = UUID.randomUUID().toString()
        val osId = UUID.randomUUID().toString()
        val dbmsId = UUID.randomUUID().toString()
        val mathId = UUID.randomUUID().toString()
        val webId = UUID.randomUUID().toString()
        val prevCourse1Id = UUID.randomUUID().toString()
        val prevCourse2Id = UUID.randomUUID().toString()

        val courses = listOf(
            CourseEntity(
                id = dsaId, isDemo = true, createdAt = now, updatedAt = now, termId = termId,
                name = "Data Structures & Algorithms", code = "CS301", credits = 4.0,
                type = "theory_and_lab", color = "#4F46E5", faculty = "Dr. Sharma",
                splitAttendance = true,
                initialTheoryAttended = 11.0, initialTheoryConducted = 14.0,
                initialLabAttended = 4.0, initialLabConducted = 6.0,
                initialAttended = 15.0, initialConducted = 20.0
            ),
            CourseEntity(
                id = osId, isDemo = true, createdAt = now, updatedAt = now, termId = termId,
                name = "Operating Systems", code = "CS302", credits = 4.0,
                type = "theory", color = "#059669", faculty = "Prof. Rao",
                initialAttended = 13.0, initialConducted = 15.0
            ),
            CourseEntity(
                id = dbmsId, isDemo = true, createdAt = now, updatedAt = now, termId = termId,
                name = "Database Management Systems", code = "CS303", credits = 3.0,
                type = "theory", color = "#E11D48", faculty = "Dr. Nair",
                initialAttended = 8.0, initialConducted = 14.0
            ),
            CourseEntity(
                id = mathId, isDemo = true, createdAt = now, updatedAt = now, termId = termId,
                name = "Discrete Mathematics", code = "MA301", credits = 3.0,
                type = "theory", color = "#D97706", faculty = "Prof. Iyer",
                initialAttended = 15.0, initialConducted = 17.0
            ),
            CourseEntity(
                id = webId, isDemo = true, createdAt = now, updatedAt = now, termId = termId,
                name = "Computer Networks", code = "CS304", credits = 3.0,
                type = "theory", color = "#0891B2", faculty = "Dr. Verma",
                initialAttended = 11.0, initialConducted = 14.0
            ),
            CourseEntity(
                id = prevCourse1Id, isDemo = true, createdAt = now, updatedAt = now, termId = prevTermId,
                name = "Object-Oriented Programming", code = "CS201", credits = 4.0,
                type = "theory", color = "#7C3AED", faculty = "Prof. Menon"
            ),
            CourseEntity(
                id = prevCourse2Id, isDemo = true, createdAt = now, updatedAt = now, termId = prevTermId,
                name = "Digital Logic Design", code = "EC202", credits = 3.0,
                type = "theory", color = "#0D9488", faculty = "Dr. Kulkarni"
            )
        )
        dao.upsertCourses(courses)

        val versionId = UUID.randomUUID().toString()
        dao.upsertTimetableVersion(
            TimetableVersionEntity(
                id = versionId, isDemo = true, createdAt = now, updatedAt = now,
                termId = termId, name = "Regular Semester Timetable", effectiveFrom = demoStart
            )
        )

        val slots = mutableListOf<TimetableSlotEntity>()
        for (wd in 1..6) {
            slots.add(
                TimetableSlotEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = dsaId, versionId = versionId, weekday = wd,
                    startTime = "09:00", endTime = "09:55", room = "LH-101", componentType = "theory", weight = 1.0
                )
            )
            slots.add(
                TimetableSlotEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = if (wd % 2 == 1) osId else dbmsId, versionId = versionId, weekday = wd,
                    startTime = "10:00", endTime = "10:55", room = "LH-102", componentType = "theory", weight = 1.0
                )
            )
            if (wd <= 5) {
                slots.add(
                    TimetableSlotEntity(
                        id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                        courseId = if (wd % 2 == 0) webId else mathId, versionId = versionId, weekday = wd,
                        startTime = "11:15", endTime = "12:10", room = "LH-204", componentType = "theory", weight = 1.0
                    )
                )
            }
        }
        slots.add(
            TimetableSlotEntity(
                id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                courseId = dsaId, versionId = versionId, weekday = 3,
                startTime = "14:00", endTime = "15:55", room = "CS Lab 2", componentType = "lab", weight = 2.0
            )
        )
        dao.upsertTimetableSlots(slots)

        // Seed realistic attendance logs for days -21..-4 so Catch-Up has ~6-9 recent unmarked periods (not 50+)
        val demoRecords = mutableListOf<AttendanceRecordEntity>()
        var dayCursor = today.minusDays(21)
        val cutoff = today.minusDays(3)
        var dayIdx = 0
        while (!dayCursor.isAfter(cutoff)) {
            val dStr = dayCursor.toString()
            val wd = com.yashaswahuh.spirit.engine.TimetableEngine.getWeekdayZeroSun(dayCursor)
            val isSatOff = com.yashaswahuh.spirit.engine.TimetableEngine.isDateOffBySaturdayRule(dStr, "second_saturday_off")
            if (wd in 1..6 && !isSatOff) {
                for (slot in slots.filter { it.weekday == wd }) {
                    val status = when {
                        slot.courseId == dbmsId && dayIdx % 2 == 0 -> "absent"
                        slot.courseId == dsaId && dayIdx % 4 == 1 -> "absent"
                        slot.courseId == webId && dayIdx % 5 == 2 -> "medical"
                        else -> "present"
                    }
                    demoRecords.add(
                        AttendanceRecordEntity(
                            id = UUID.randomUUID().toString(),
                            isDemo = true,
                            createdAt = now,
                            updatedAt = now,
                            courseId = slot.courseId,
                            date = dStr,
                            slotId = slot.id,
                            status = status,
                            weight = slot.weight,
                            componentType = slot.componentType
                        )
                    )
                }
            }
            dayCursor = dayCursor.plusDays(1)
            dayIdx++
        }
        dao.upsertAttendanceRecords(demoRecords)

        // Add an upcoming sample holiday so Calendar/Holidays section isn't empty
        dao.upsertCalendarEvents(
            listOf(
                CalendarEventEntity(
                    id = UUID.randomUUID().toString(),
                    isDemo = true,
                    createdAt = now,
                    updatedAt = now,
                    date = today.plusDays(10).toString(),
                    type = "holiday",
                    note = "Campus Tech Fest Holiday"
                )
            )
        )

        // Seed final grades for completed Semester 2 + 2 graded subjects in Semester 3 so SGPA & CGPA show real values
        dao.upsertGradeResults(
            listOf(
                GradeResultEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = prevCourse1Id, termId = prevTermId, letterGrade = "A+", gradePoints = 9.0, isPassing = true
                ),
                GradeResultEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = prevCourse2Id, termId = prevTermId, letterGrade = "A", gradePoints = 8.0, isPassing = true
                ),
                GradeResultEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = osId, termId = termId, letterGrade = "A+", gradePoints = 9.0, isPassing = true
                ),
                GradeResultEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    courseId = mathId, termId = termId, letterGrade = "O", gradePoints = 10.0, isPassing = true
                )
            )
        )

        // Assessments + Marks
        val c1 = UUID.randomUUID().toString()
        val c2 = UUID.randomUUID().toString()
        val c3 = UUID.randomUUID().toString()
        dao.upsertAssessmentComponents(
            listOf(
                AssessmentComponentEntity(
                    id = c1, isDemo = true, createdAt = now, updatedAt = now,
                    courseId = dsaId, name = "Mid-Sem", maxMarks = 50.0, weightage = 30.0
                ),
                AssessmentComponentEntity(
                    id = c2, isDemo = true, createdAt = now, updatedAt = now,
                    courseId = dsaId, name = "Quiz 1", maxMarks = 20.0, weightage = 10.0,
                    rule = "best_of_N", ruleGroup = "quizzes", ruleParams = AssessmentRuleParams(n = 1)
                ),
                AssessmentComponentEntity(
                    id = c3, isDemo = true, createdAt = now, updatedAt = now,
                    courseId = dsaId, name = "End-Sem", maxMarks = 100.0, weightage = 60.0, isEndSem = true
                )
            )
        )
        dao.upsertMarks(
            listOf(
                MarkEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    componentId = c1, obtainedMarks = 41.0, status = "entered"
                ),
                MarkEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    componentId = c2, obtainedMarks = 17.0, status = "entered"
                )
            )
        )

        // Sample tasks & exams
        dao.upsertTasks(
            listOf(
                TaskEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    title = "DSA Trees & Graphs Assignment", type = "assignment",
                    dueAt = today.plusDays(2).toString() + "T23:59:00",
                    courseId = dsaId, priority = "high", notes = "Submit PDF + GitHub link"
                ),
                TaskEntity(
                    id = UUID.randomUUID().toString(), isDemo = true, createdAt = now, updatedAt = now,
                    title = "DBMS Mid-Sem Exam", type = "mid_sem",
                    dueAt = today.plusDays(6).toString() + "T09:30:00", endTime = "11:30",
                    courseId = dbmsId, priority = "urgent", venue = "Main Exam Hall B", seatNumber = "B-42",
                    syllabus = "ER Model, Normalization, SQL, Indexing", examClassMode = "cancel_overlapping"
                )
            )
        )
    }
}
