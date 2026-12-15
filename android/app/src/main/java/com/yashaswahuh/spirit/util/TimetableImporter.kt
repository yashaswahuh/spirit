package com.yashaswahuh.spirit.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.yashaswahuh.spirit.data.model.CourseEntity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

data class ParsedTimetableCourse(
    val key: String,
    val name: String,
    val code: String,
    val type: String,
    val color: String,
    val existingCourseId: String? = null
)

data class ParsedTimetableSlot(
    val weekday: Int,
    val startTime: String,
    val endTime: String,
    val courseKey: String,
    val courseDisplayName: String,
    val room: String? = null,
    val componentType: String = "theory",
    val weight: Double = 1.0
)

data class ParsedTimetable(
    val courses: List<ParsedTimetableCourse>,
    val slots: List<ParsedTimetableSlot>,
    val warnings: List<String> = emptyList()
)

object TimetableImporter {
    private val palette = listOf(
        "#4F46E5", "#059669", "#8B5CF6", "#E11D48", "#D97706", "#0891B2"
    )

    private val dayMap = mapOf(
        "monday" to 1, "mon" to 1,
        "tuesday" to 2, "tue" to 2, "tues" to 2,
        "wednesday" to 3, "wed" to 3,
        "thursday" to 4, "thu" to 4, "thur" to 4, "thurs" to 4,
        "friday" to 5, "fri" to 5,
        "saturday" to 6, "sat" to 6,
        "sunday" to 0, "sun" to 0
    )

    private val dayNames = mapOf(
        1 to "Monday", 2 to "Tuesday", 3 to "Wednesday",
        4 to "Thursday", 5 to "Friday", 6 to "Saturday", 0 to "Sunday"
    )

    private val ignoredWords = setOf(
        "free", "break", "lunch", "recess", "nil", "na", "n/a", "none", "-", "--", "---", "time", "day"
    )

    private val timeRangeRegex = Regex(
        """(\d{1,2})[:.](\d{2})\s*(?:am|pm)?\s*(?:-|–|—|to)\s*(\d{1,2})[:.](\d{2})\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )
    private val roomBracketRegex = Regex("""\[([^\]]+)]""")
    private val labRoomRegex = Regex("""\b(Lab\s*\d+|Room\s*\w+|LH[-\s]?\d+|Classroom\s*\d+)\b""", RegexOption.IGNORE_CASE)

    /**
     * Runs 100% offline ML Kit OCR on a timetable screenshot/photo and reconstructs
     * structured lines using 2D bounding-box alignment when a day/time grid is detected.
     */
    suspend fun extractTextFromImage(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionText: Text = suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result) }
                .addOnFailureListener { ex -> cont.resumeWithException(ex) }
        }
        return reconstructGridOrLines(visionText)
    }

    private fun reconstructGridOrLines(visionText: Text): String {
        val lines = visionText.textBlocks.flatMap { it.lines }.filter { it.boundingBox != null }
        if (lines.isEmpty()) return visionText.text

        // Detect column headers (Monday..Saturday)
        val dayCols = mutableListOf<Pair<Int, Int>>() // weekday to centerX
        for (line in lines) {
            val wd = parseExactWeekday(line.text)
            val box = line.boundingBox ?: continue
            if (wd != null && dayCols.none { it.first == wd }) {
                dayCols.add(wd to box.centerX())
            }
        }

        // Detect time rows (e.g. 12:30 to 1:20)
        val timeRows = mutableListOf<Triple<String, Int, Int>>() // normalizedRange, top, bottom
        for (line in lines) {
            val range = extractTimeRange(line.text) ?: continue
            val box = line.boundingBox ?: continue
            timeRows.add(Triple("${range.first}-${range.second}", box.top, box.bottom))
        }

        // If we detected a 2D timetable grid (>= 3 day headers and >= 2 time rows), map cells spatially
        if (dayCols.size >= 3 && timeRows.size >= 2) {
            dayCols.sortBy { it.second }
            timeRows.sortBy { it.second }
            val headerBottom = lines
                .filter { parseExactWeekday(it.text) != null }
                .maxOfOrNull { it.boundingBox?.bottom ?: 0 } ?: 0
            val timeColRight = lines
                .filter { extractTimeRange(it.text) != null }
                .maxOfOrNull { it.boundingBox?.right ?: 0 } ?: 0

            val cellMap = linkedMapOf<Pair<Int, String>, MutableList<String>>()
            for (line in lines) {
                val box = line.boundingBox ?: continue
                if (box.centerY() <= headerBottom) continue
                if (box.centerX() <= timeColRight) continue
                if (parseExactWeekday(line.text) != null) continue
                if (extractTimeRange(line.text) != null) continue

                val nearestDay = dayCols.minByOrNull { abs(it.second - box.centerX()) }?.first ?: continue
                val nearestRow = timeRows.minByOrNull { abs(((it.second + it.third) / 2) - box.centerY()) }?.first ?: continue
                cellMap.getOrPut(nearestDay to nearestRow) { mutableListOf() }.add(line.text.trim())
            }

            if (cellMap.isNotEmpty()) {
                return buildString {
                    for ((wd, _) in dayCols) {
                        val dayName = dayNames[wd] ?: continue
                        for ((range, _, _) in timeRows) {
                            val cellText = cellMap[wd to range]?.joinToString(" ")?.trim().orEmpty()
                            if (cellText.isNotBlank() && !isIgnored(cellText)) {
                                appendLine("$dayName | $range | $cellText")
                            }
                        }
                    }
                }.trim()
            }
        }

        // Fallback: sort lines top-to-bottom, left-to-right
        return lines
            .sortedWith(compareBy({ (it.boundingBox?.top ?: 0) / 24 }, { it.boundingBox?.left ?: 0 }))
            .joinToString("\n") { it.text.trim() }
    }

    fun parseTimetableText(
        rawText: String,
        existingCourses: List<CourseEntity> = emptyList()
    ): ParsedTimetable {
        val text = rawText.trimStart('\uFEFF').trim()
        if (text.isBlank()) return ParsedTimetable(emptyList(), emptyList(), listOf("Empty input"))

        val warnings = mutableListOf<String>()
        val rawSlots = mutableListOf<ParsedTimetableSlot>()
        val courseBuckets = linkedMapOf<String, ParsedTimetableCourse>()

        fun registerCourse(rawCell: String): Triple<String, String?, String> {
            val room = roomBracketRegex.find(rawCell)?.groupValues?.getOrNull(1)?.trim()
                ?: labRoomRegex.find(rawCell)?.value?.trim()
            var cleaned = roomBracketRegex.replace(rawCell, " ")
            if (room != null) {
                cleaned = cleaned.replace(room, " ", ignoreCase = true)
            }
            val isLab = Regex("""\b(lab|mll|cnl|sel|practical)\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawCell)
            cleaned = cleaned.replace(Regex("""\s+"""), " ").trim().trim('-', '|', ',')
            if (cleaned.isBlank()) cleaned = rawCell.trim()

            // Strip batch/faculty parentheticals for cleaner subject grouping
            val baseName = cleaned
                .replace(Regex("""\([^)]*\)"""), " ")
                .replace(Regex("""\bB[12]\b""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .ifBlank { cleaned }

            val key = baseName.lowercase()
            if (!courseBuckets.containsKey(key)) {
                val existing = existingCourses.firstOrNull {
                    it.deletedAt == null && (
                        it.name.equals(baseName, ignoreCase = true) ||
                            (it.code.isNotBlank() && it.code.equals(baseName, ignoreCase = true)) ||
                            baseName.contains(it.code.ifBlank { "___" }, ignoreCase = true)
                        )
                }
                val codeGuess = baseName.split(" ").firstOrNull { it.length in 2..8 && it.all { ch -> ch.isLetterOrDigit() } }
                    ?.uppercase() ?: baseName.take(6).uppercase()
                courseBuckets[key] = ParsedTimetableCourse(
                    key = key,
                    name = existing?.name ?: baseName,
                    code = existing?.code?.ifBlank { codeGuess } ?: codeGuess,
                    type = existing?.type ?: if (isLab) "lab" else "theory",
                    color = existing?.color ?: palette[courseBuckets.size % palette.size],
                    existingCourseId = existing?.id
                )
            }
            val compType = if (isLab) "lab" else "theory"
            return Triple(key, room, compType)
        }

        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        // 1. Try CSV / TSV matrix format: Header row has time ranges, subsequent rows start with weekday
        val delimiter = if (lines.first().contains('\t')) '\t' else ','
        val headerParts = lines.first().split(delimiter).map { it.trim() }
        val headerTimes = headerParts.drop(1).map { extractTimeRange(it) }
        val isCsvMatrix = headerParts.size >= 3 && headerTimes.count { it != null } >= 2

        if (isCsvMatrix) {
            for (line in lines.drop(1)) {
                val cols = line.split(delimiter).map { it.trim() }
                val wd = parseExactWeekday(cols.firstOrNull().orEmpty()) ?: continue
                for (i in 1 until cols.size) {
                    val range = headerTimes.getOrNull(i - 1) ?: continue
                    val cell = cols[i]
                    if (cell.isBlank() || isIgnored(cell)) continue
                    val (courseKey, room, compType) = registerCourse(cell)
                    val displayName = courseBuckets[courseKey]?.name ?: cell
                    rawSlots.add(
                        ParsedTimetableSlot(
                            weekday = wd,
                            startTime = range.first,
                            endTime = range.second,
                            courseKey = courseKey,
                            courseDisplayName = displayName,
                            room = room,
                            componentType = compType,
                            weight = computeWeight(range.first, range.second)
                        )
                    )
                }
            }
        } else {
            // 2. Line / OCR / Pipe / List format: "Monday | 12:30-13:20 | DAA [Classroom 509]" or "Mon 09:00-09:55 OS"
            var activeDay: Int? = null
            for (line in lines) {
                val exactDay = parseExactWeekday(line)
                if (exactDay != null) {
                    activeDay = exactDay
                    continue
                }

                val parts = line.split("|", "\t").map { it.trim() }.filter { it.isNotBlank() }
                val lineDay = parts.firstOrNull()?.let { parseLeadingWeekday(it) } ?: parseLeadingWeekday(line) ?: activeDay
                val range = extractTimeRange(line)

                if (lineDay != null && range != null) {
                    activeDay = lineDay
                    val subjectRaw = if (parts.size >= 3) {
                        parts.drop(2).joinToString(" ")
                    } else {
                        var rem = timeRangeRegex.replace(line, " ")
                        rem = Regex("""^(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)\b[:,\-\s]*""", RegexOption.IGNORE_CASE)
                            .replace(rem, "")
                            .trim()
                        rem
                    }
                    if (subjectRaw.isNotBlank() && !isIgnored(subjectRaw)) {
                        val (courseKey, room, compType) = registerCourse(subjectRaw)
                        val displayName = courseBuckets[courseKey]?.name ?: subjectRaw
                        rawSlots.add(
                            ParsedTimetableSlot(
                                weekday = lineDay,
                                startTime = range.first,
                                endTime = range.second,
                                courseKey = courseKey,
                                courseDisplayName = displayName,
                                room = room,
                                componentType = compType,
                                weight = computeWeight(range.first, range.second)
                            )
                        )
                    }
                }
            }
        }

        if (rawSlots.isEmpty()) {
            warnings.add("No timetable slots detected. Try format: Monday | 09:00-09:55 | Subject Name [Room]")
        }

        return ParsedTimetable(
            courses = courseBuckets.values.toList(),
            slots = rawSlots.sortedWith(compareBy({ it.weekday }, { it.startTime })),
            warnings = warnings
        )
    }

    internal fun extractTimeRange(str: String): Pair<String, String>? {
        val m = timeRangeRegex.find(str) ?: return null
        var sh = m.groupValues[1].toIntOrNull() ?: return null
        val sm = m.groupValues[2].toIntOrNull() ?: return null
        var eh = m.groupValues[3].toIntOrNull() ?: return null
        val em = m.groupValues[4].toIntOrNull() ?: return null
        val suffix = m.groupValues[5].lowercase()

        // Smart 12h college afternoon conversion (e.g., 1:20 to 2:10 -> 13:20 to 14:10)
        if (suffix == "pm" && eh < 12) eh += 12
        if (suffix == "pm" && sh < 12 && sh <= eh - 12) sh += 12
        if (sh in 1..6) sh += 12
        if (eh in 1..7) eh += 12
        if (eh < sh && eh < 12) eh += 12

        val start = "%02d:%02d".format(sh.coerceIn(0, 23), sm.coerceIn(0, 59))
        val end = "%02d:%02d".format(eh.coerceIn(0, 23), em.coerceIn(0, 59))
        return start to end
    }

    private fun computeWeight(start: String, end: String): Double {
        val diff = com.yashaswahuh.spirit.engine.TimetableEngine.timeToMinutes(end) -
            com.yashaswahuh.spirit.engine.TimetableEngine.timeToMinutes(start)
        return when {
            diff >= 150 -> 3.0
            diff >= 95 -> 2.0
            else -> 1.0
        }
    }

    private fun parseExactWeekday(str: String): Int? {
        val clean = str.trim().lowercase().replace(Regex("[^a-z]"), "")
        return dayMap[clean]
    }

    private fun parseLeadingWeekday(str: String): Int? {
        val firstWord = str.trim().split(Regex("""[\s,:|\-]+""")).firstOrNull()?.lowercase() ?: return null
        return dayMap[firstWord]
    }

    private fun isIgnored(cell: String): Boolean {
        val clean = cell.trim().lowercase()
        return clean in ignoredWords || clean.contains("break") || clean.contains("lunch")
    }
}
