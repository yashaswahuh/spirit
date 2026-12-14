package com.yashaswahuh.spirit.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.yashaswahuh.spirit.data.db.SpiritDao
import com.yashaswahuh.spirit.data.model.*
import com.yashaswahuh.spirit.data.prefs.PreferencesRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant

object BackupManager {
    internal val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        isLenient = true
        prettyPrint = true
    }

    suspend fun exportBackupJson(dao: SpiritDao, prefsRepo: PreferencesRepository): String {
        val payload = BackupPayload(
            app = "spirit",
            schemaVersion = 1,
            exportedAt = Instant.now().toString(),
            data = BackupDataTables(
                profile = dao.getAllProfiles(),
                gradingScheme = dao.getAllGradingSchemes(),
                program = dao.getAllPrograms(),
                term = dao.getAllTerms(),
                course = dao.getAllCourses(),
                timetableVersion = dao.getAllTimetableVersions(),
                timetableSlot = dao.getAllTimetableSlots(),
                timetableOverride = dao.getAllTimetableOverrides(),
                calendarEvent = dao.getAllCalendarEvents(),
                attendanceRecord = dao.getAllAttendanceRecords(),
                assessmentComponent = dao.getAllAssessmentComponents(),
                mark = dao.getAllMarks(),
                gradeResult = dao.getAllGradeResults(),
                task = dao.getAllTasks()
            ),
            preferences = prefsRepo.exportSnapshot()
        )
        prefsRepo.recordBackupExported(payload.exportedAt)
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(
        rawJson: String,
        mode: String, // "merge" | "replace"
        dao: SpiritDao,
        prefsRepo: PreferencesRepository
    ): Int {
        val payload = json.decodeFromString<BackupPayload>(rawJson.trimStart('\uFEFF'))
        require(payload.app.equals("spirit", ignoreCase = true)) { "Invalid backup file: not a Spirit backup." }

        if (mode == "replace") {
            dao.clearAllData()
        }

        fun <T> mergeByUpdatedAt(
            existing: List<T>,
            incoming: List<T>,
            idOf: (T) -> String,
            updatedOf: (T) -> String
        ): List<T> {
            if (mode == "replace") return incoming
            val map = existing.associateBy(idOf).toMutableMap()
            for (item in incoming) {
                val id = idOf(item)
                val cur = map[id]
                if (cur == null || updatedOf(item) >= updatedOf(cur)) {
                    map[id] = item
                }
            }
            return map.values.toList()
        }

        val d = payload.data
        dao.upsertProfiles(mergeByUpdatedAt(dao.getAllProfiles(), d.profile, { it.id }, { it.updatedAt }))
        dao.upsertGradingSchemes(mergeByUpdatedAt(dao.getAllGradingSchemes(), d.gradingScheme, { it.id }, { it.updatedAt }))
        dao.upsertPrograms(mergeByUpdatedAt(dao.getAllPrograms(), d.program, { it.id }, { it.updatedAt }))
        dao.upsertTerms(mergeByUpdatedAt(dao.getAllTerms(), d.term, { it.id }, { it.updatedAt }))
        dao.upsertCourses(mergeByUpdatedAt(dao.getAllCourses(), d.course, { it.id }, { it.updatedAt }))
        dao.upsertTimetableVersions(mergeByUpdatedAt(dao.getAllTimetableVersions(), d.timetableVersion, { it.id }, { it.updatedAt }))
        dao.upsertTimetableSlots(mergeByUpdatedAt(dao.getAllTimetableSlots(), d.timetableSlot, { it.id }, { it.updatedAt }))
        dao.upsertTimetableOverrides(mergeByUpdatedAt(dao.getAllTimetableOverrides(), d.timetableOverride, { it.id }, { it.updatedAt }))
        dao.upsertCalendarEvents(mergeByUpdatedAt(dao.getAllCalendarEvents(), d.calendarEvent, { it.id }, { it.updatedAt }))
        dao.upsertAttendanceRecords(mergeByUpdatedAt(dao.getAllAttendanceRecords(), d.attendanceRecord, { it.id }, { it.updatedAt }))
        dao.upsertAssessmentComponents(mergeByUpdatedAt(dao.getAllAssessmentComponents(), d.assessmentComponent, { it.id }, { it.updatedAt }))
        dao.upsertMarks(mergeByUpdatedAt(dao.getAllMarks(), d.mark, { it.id }, { it.updatedAt }))
        dao.upsertGradeResults(mergeByUpdatedAt(dao.getAllGradeResults(), d.gradeResult, { it.id }, { it.updatedAt }))
        dao.upsertTasks(mergeByUpdatedAt(dao.getAllTasks(), d.task, { it.id }, { it.updatedAt }))

        prefsRepo.restoreSnapshot(payload.preferences)

        return d.profile.size + d.program.size + d.term.size + d.course.size +
            d.timetableSlot.size + d.attendanceRecord.size + d.task.size +
            d.assessmentComponent.size + d.mark.size + d.gradeResult.size
    }

    suspend fun exportAttendanceCsv(dao: SpiritDao): String {
        val courses = dao.getAllCourses().filter { it.deletedAt == null }.associateBy { it.id }
        val records = dao.getAllAttendanceRecords().filter { it.deletedAt == null }
        val sb = StringBuilder("Date,Course Code,Course Name,Component,Status,Weight,Note\n")
        for (rec in records.sortedByDescending { it.date }) {
            val c = courses[rec.courseId]
            val code = escapeCsv(c?.code ?: "")
            val name = escapeCsv(c?.name ?: rec.courseId)
            val comp = escapeCsv(rec.componentType ?: c?.type ?: "theory")
            val note = escapeCsv(rec.note ?: "")
            sb.append("${rec.date},$code,$name,$comp,${rec.status},${rec.weight},$note\n")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value
    }

    fun shareTextFile(context: Context, filename: String, mimeType: String, content: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
