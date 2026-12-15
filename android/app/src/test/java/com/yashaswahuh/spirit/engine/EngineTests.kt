package com.yashaswahuh.spirit.engine

import com.yashaswahuh.spirit.data.model.*
import org.junit.Assert.*
import org.junit.Test

class EngineTests {
    private val now = "2026-10-10T00:00:00Z"

    @Test
    fun `safe bunks and must attend follow exact 75 percent math`() {
        // 18 / 20 = 90%, at 75%: floor(18/0.75 - 20) = floor(24 - 20) = 4
        assertEquals(4, AttendanceEngine.computeSafeBunks(18.0, 20.0, 75.0))
        assertEquals(0, AttendanceEngine.computeMustAttend(18.0, 20.0, 75.0))

        // 12 / 20 = 60%, at 75%: ceil((0.75*20 - 12)/(1-0.75)) = ceil(3 / 0.25) = 12
        assertEquals(0, AttendanceEngine.computeSafeBunks(12.0, 20.0, 75.0))
        assertEquals(12, AttendanceEngine.computeMustAttend(12.0, 20.0, 75.0))
    }

    @Test
    fun `split theory and lab attendance computes independently and combined`() {
        val course = CourseEntity(
            id = "c1", createdAt = now, updatedAt = now, termId = "t1",
            name = "DSA", code = "CS301", type = "theory_and_lab",
            splitAttendance = true,
            initialTheoryAttended = 8.0, initialTheoryConducted = 10.0,
            initialLabAttended = 2.0, initialLabConducted = 4.0
        )
        val records = listOf(
            AttendanceRecordEntity(
                id = "r1", createdAt = now, updatedAt = now, courseId = "c1",
                date = "2026-10-05", status = "present", weight = 1.0, componentType = "theory"
            ),
            AttendanceRecordEntity(
                id = "r2", createdAt = now, updatedAt = now, courseId = "c1",
                date = "2026-10-06", status = "absent", weight = 2.0, componentType = "lab"
            )
        )

        val stats = AttendanceEngine.computeCourseAttendanceStats(course, records, 75.0)
        // Combined: (8+2+1)/(10+4+1+2) = 11 / 17
        assertEquals(11, stats.attended)
        assertEquals(17, stats.conducted)
        assertEquals(9, stats.theory?.attended)
        assertEquals(11, stats.theory?.conducted)
        assertFalse(stats.theory!!.isInDanger)
        assertEquals(2, stats.lab?.attended)
        assertEquals(6, stats.lab?.conducted)
        assertTrue(stats.lab!!.isInDanger)
    }

    @Test
    fun `saturday rule skips second saturday correctly`() {
        // 2026-10-10 is 2nd Saturday of October 2026
        assertTrue(TimetableEngine.isDateOffBySaturdayRule("2026-10-10", "second_saturday_off"))
        // 2026-10-03 is 1st Saturday
        assertFalse(TimetableEngine.isDateOffBySaturdayRule("2026-10-03", "second_saturday_off"))
        // 2026-10-24 is 4th Saturday
        assertTrue(TimetableEngine.isDateOffBySaturdayRule("2026-10-24", "second_fourth_saturday_off"))
    }

    @Test
    fun `what if skip tomorrow computes danger transition`() {
        val course = CourseEntity(
            id = "c1", createdAt = now, updatedAt = now, termId = "t1",
            name = "DBMS", initialAttended = 15.0, initialConducted = 20.0
        )
        val stats = AttendanceEngine.computeCourseAttendanceStats(course, emptyList(), 75.0)
        val slot = TimetableSlotEntity(
            id = "s1", createdAt = now, updatedAt = now, courseId = "c1",
            weekday = 1, startTime = "09:00", endTime = "10:00", weight = 1.0
        )
        // 2026-10-12 is a Monday
        val result = WhatIfEngine.canISkipTomorrow(
            tomorrowStr = "2026-10-12",
            courses = listOf(course),
            statsByCourse = mapOf("c1" to stats),
            versions = emptyList(),
            slots = listOf(slot),
            calendarEvents = emptyList(),
            overrides = emptyList(),
            workingDays = listOf(1, 2, 3, 4, 5),
            saturdayRule = "second_saturday_off"
        )
        assertFalse(result.isHolidayOrOff)
        assertFalse(result.canSkipAll)
        assertEquals(15.0 / 21.0 * 100.0, result.impacts.first().newPercentage, 0.01)
    }

    @Test
    fun `gpa engine handles sgpa and repeat cgpa replacement`() {
        val sgpa = GpaEngine.calculateSgpa(
            listOf(
                CourseGradeInput("c1", 4.0, 9.0, true),
                CourseGradeInput("c2", 3.0, 8.0, true),
                CourseGradeInput("c3", 2.0, null, false)
            )
        )
        assertEquals(8.57, sgpa.sgpa, 0.01)
        assertEquals(7.0, sgpa.gpaCredits, 0.01)

        val cgpa = GpaEngine.calculateCgpa(
            attempts = listOf(
                CourseGradeInput("c1", 4.0, 4.0, true, termNumber = 1, attemptNumber = 1),
                CourseGradeInput("c1", 4.0, 9.0, true, termNumber = 3, attemptNumber = 2)
            ),
            schemeData = GradingSchemeData(repeatHandling = "replace_old")
        )
        assertEquals(9.0, cgpa.cgpa, 0.01)
    }

    @Test
    fun `marks engine evaluates best of N and required end sem marks`() {
        val comps = listOf(
            AssessmentComponentEntity(
                id = "q1", createdAt = now, updatedAt = now, courseId = "c1",
                name = "Quiz 1", maxMarks = 20.0, weightage = 10.0,
                rule = "best_of_N", ruleGroup = "q", ruleParams = AssessmentRuleParams(n = 1)
            ),
            AssessmentComponentEntity(
                id = "q2", createdAt = now, updatedAt = now, courseId = "c1",
                name = "Quiz 2", maxMarks = 20.0, weightage = 10.0,
                rule = "best_of_N", ruleGroup = "q", ruleParams = AssessmentRuleParams(n = 1)
            )
        )
        val marks = listOf(
            MarkEntity(id = "m1", createdAt = now, updatedAt = now, componentId = "q1", obtainedMarks = 10.0),
            MarkEntity(id = "m2", createdAt = now, updatedAt = now, componentId = "q2", obtainedMarks = 18.0)
        )
        val res = MarksEngine.calculateCourseMarks(comps, marks)
        // Best of 1 is q2 (18/20 = 90%)
        assertEquals(90.0, res.totalPercentage, 0.01)

        val req = MarksEngine.computeRequiredEndSemMarks(
            internalObtainedWeightPoints = 30.0,
            endSemMaxMarks = 100.0,
            endSemWeightage = 60.0,
            targetTotalPercentage = 60.0
        )
        assertTrue(req.isAchievable)
        assertEquals(50.0, req.requiredRawMarks, 0.01)
    }

    @Test
    fun `unmarked classes list and count match across ranges longer than 21 days`() {
        val course = CourseEntity(id = "c1", createdAt = now, updatedAt = now, termId = "t1", name = "DSA")
        val slot = TimetableSlotEntity(
            id = "s1", createdAt = now, updatedAt = now, courseId = "c1",
            weekday = 1, startTime = "09:00", endTime = "10:00", weight = 1.0
        )
        val recentMarked = listOf("2026-09-28", "2026-10-05", "2026-10-12").mapIndexed { i, d ->
            AttendanceRecordEntity(
                id = "r$i", createdAt = now, updatedAt = now, courseId = "c1",
                date = d, slotId = "s1", status = "present", weight = 1.0
            )
        }
        val list = AttendanceEngine.findUnmarkedClasses(
            startDate = "2026-09-01",
            endDate = "2026-10-12",
            slots = listOf(slot),
            versions = emptyList(),
            overrides = emptyList(),
            calendarEvents = emptyList(),
            records = recentMarked,
            courses = listOf(course),
            workingDays = listOf(1, 2, 3, 4, 5),
            saturdayRule = null
        )
        val count = AttendanceEngine.countUnmarkedClasses(
            startDate = "2026-09-01",
            endDate = "2026-10-12",
            slots = listOf(slot),
            versions = emptyList(),
            overrides = emptyList(),
            calendarEvents = emptyList(),
            records = recentMarked,
            courses = listOf(course),
            workingDays = listOf(1, 2, 3, 4, 5),
            saturdayRule = null
        )
        assertEquals(3, list.size)
        assertEquals(list.size, count)
        assertEquals(listOf("2026-09-21", "2026-09-14", "2026-09-07"), list.map { it.first })
    }

    @Test
    fun `backup payload decodes both web snake_case and legacy android camelCase formats`() {
        val webBackup = """
            {
              "app": "spirit",
              "version": 1,
              "exported_at": "2026-12-14T12:00:00.000Z",
              "settings": { "theme": "dark", "accent": "cyan", "uiStyle": "expressive" },
              "data": {
                "profile": [{
                  "id": "p1",
                  "created_at": "2026-10-01T00:00:00Z",
                  "updated_at": "2026-10-01T00:00:00Z",
                  "name": "Yashaswa"
                }],
                "course": [{
                  "id": "c1",
                  "created_at": "2026-10-01T00:00:00Z",
                  "updated_at": "2026-10-01T00:00:00Z",
                  "term_id": "t1",
                  "name": "DSA",
                  "code": null
                }]
              }
            }
        """.trimIndent()

        val decodedWeb = com.yashaswahuh.spirit.util.BackupManager.json.decodeFromString<BackupPayload>(webBackup)
        assertEquals("spirit", decodedWeb.app)
        assertEquals(1, decodedWeb.schemaVersion)
        assertEquals("2026-12-14T12:00:00.000Z", decodedWeb.exportedAt)
        assertEquals("cyan", decodedWeb.preferences?.accent)
        assertEquals("Yashaswa", decodedWeb.data.profile.first().name)
        assertEquals("", decodedWeb.data.course.first().code)

        val legacyAndroidBackup = """
            {
              "app": "spirit",
              "schemaVersion": 1,
              "exportedAt": "2026-12-14T12:00:00.000Z",
              "preferences": { "theme": "light", "accent": "indigo" },
              "data": { "profile": [] }
            }
        """.trimIndent()
        val decodedAndroid = com.yashaswahuh.spirit.util.BackupManager.json.decodeFromString<BackupPayload>(legacyAndroidBackup)
        assertEquals("2026-12-14T12:00:00.000Z", decodedAndroid.exportedAt)
        assertEquals("indigo", decodedAndroid.preferences?.accent)
    }

    @Test
    fun `timetable importer parses csv matrix and ocr pipe lines with afternoon times`() {
        val ocrLines = """
            Monday | 12:30 to 2:10 | B2 DAA (NG) Lab 2
            Monday | 4:05 to 4:55 | DAA MRC [Classroom 508]
            Wednesday | 1:20 to 2:10 | PS (PL) [Classroom 509]
        """.trimIndent()
        val parsed = com.yashaswahuh.spirit.util.TimetableImporter.parseTimetableText(ocrLines)
        assertEquals(3, parsed.slots.size)
        val first = parsed.slots.first()
        assertEquals(1, first.weekday)
        assertEquals("12:30", first.startTime)
        assertEquals("14:10", first.endTime)
        assertEquals("lab", first.componentType)
        assertEquals(2.0, first.weight, 0.01)

        val csv = """
            Day, 09:00-09:55, 10:00-10:55
            Monday, Operating Systems, Free
            Tuesday, DBMS, Operating Systems
        """.trimIndent()
        val parsedCsv = com.yashaswahuh.spirit.util.TimetableImporter.parseTimetableText(csv)
        assertEquals(3, parsedCsv.slots.size)
        assertEquals(2, parsedCsv.courses.size)
    }
}
