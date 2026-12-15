package com.yashaswahuh.spirit.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.data.model.CourseEntity
import com.yashaswahuh.spirit.engine.TimetableEngine
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.*
import com.yashaswahuh.spirit.ui.theme.SpiritSemantic
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(state: SpiritUiState, viewModel: SpiritViewModel) {
    val context = LocalContext.current
    val isDark = when (state.preferences.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Subjects, 1 = Day Log
    var filterMode by remember { mutableStateOf("all") } // all | danger | safe
    var searchQuery by remember { mutableStateOf("") }
    var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }
    var showAddCourse by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf(LocalDate.now().toString()) }

    val termCourses = remember(state.courses, state.activeTerm) {
        state.activeTerm?.let { t -> state.courses.filter { it.termId == t.id } } ?: state.courses
    }
    val courseMap = remember(state.courses) { state.courses.associateBy { it.id } }
    val pickedSchedule = remember(
        pickedDate, state.versions, state.slots, state.calendarEvents, state.overrides, state.activeTerm, state.tasks
    ) {
        TimetableEngine.resolveDaySchedule(
            dateStr = pickedDate,
            versions = state.versions,
            slots = state.slots,
            calendarEvents = state.calendarEvents,
            overrides = state.overrides,
            workingDays = state.activeTerm?.workingDays ?: listOf(1, 2, 3, 4, 5, 6),
            saturdayRule = state.activeTerm?.saturdayRule,
            examTasks = state.tasks
        )
    }
    val pickedRecords = remember(state.attendanceRecords, pickedDate) {
        state.attendanceRecords.filter { it.deletedAt == null && it.date == pickedDate }
    }

    val filtered = remember(termCourses, state.statsByCourse, filterMode, searchQuery) {
        termCourses.filter { c ->
            val st = state.statsByCourse[c.id]
            val matchesFilter = when (filterMode) {
                "danger" -> st?.isInDanger == true
                "safe" -> st?.isInDanger == false && (st.conducted > 0)
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                c.name.contains(searchQuery, ignoreCase = true) ||
                c.code.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Attendance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${termCourses.size} subjects • ${state.activeTerm?.name ?: "Term"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { editingCourse = null; showAddCourse = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Subject", maxLines = 1, softWrap = false)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { viewModel.exportPdfReport(context) }) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Report", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { showClearConfirm = true }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Logs", maxLines = 1, softWrap = false)
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Subjects", maxLines = 1, softWrap = false) }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Day Log", maxLines = 1, softWrap = false) }
                }
            }
        }

        if (selectedTab == 1) {
            item {
                SpiritCard {
                    Text("Date Picker (YYYY-MM-DD)", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = {
                            pickedDate = runCatching { LocalDate.parse(pickedDate).minusDays(1).toString() }.getOrDefault(pickedDate)
                        }) { Text("-1d", maxLines = 1, softWrap = false) }
                        OutlinedTextField(
                            value = pickedDate,
                            onValueChange = { pickedDate = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            pickedDate = runCatching { LocalDate.parse(pickedDate).plusDays(1).toString() }.getOrDefault(pickedDate)
                        }) { Text("+1d", maxLines = 1, softWrap = false) }
                    }
                }
            }

            if (pickedSchedule.isHoliday) {
                item {
                    SpiritEmptyState(
                        icon = Icons.Rounded.EventBusy,
                        title = "Holiday",
                        subtitle = pickedSchedule.holidayNote ?: "No classes scheduled on $pickedDate."
                    )
                }
            } else if (pickedSchedule.isNonWorkingDay || pickedSchedule.slots.isEmpty()) {
                item {
                    SpiritEmptyState(
                        icon = Icons.Rounded.EventAvailable,
                        title = "No Classes Scheduled",
                        subtitle = "No timetable slots scheduled for $pickedDate."
                    )
                }
            } else {
                items(pickedSchedule.slots, key = { "$pickedDate-${it.id}" }) { slot ->
                    val course = courseMap[slot.courseId]
                    val dayRec = pickedRecords.firstOrNull {
                        it.courseId == slot.courseId && (it.slotId == slot.id || it.slotId == null)
                    }
                    val weight = TimetableEngine.resolveSlotAttendanceWeight(slot, course, state.preferences.labAttendanceRule)
                    SpiritCard(
                        modifier = Modifier.animateItem(),
                        accentHex = course?.color ?: "#6366F1"
                    ) {
                        Text(course?.name ?: "Class", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${slot.startTime}–${slot.endTime} • ${formatCourseType(slot.componentType)}" +
                                (slot.room?.let { " • $it" } ?: "") +
                                " • " + (dayRec?.status?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "Not marked"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                Triple("present", "P", Color(0xFF10B981)),
                                Triple("absent", "A", Color(0xFFF43F5E)),
                                Triple("cancelled", "C", Color(0xFF64748B)),
                                Triple("medical", "M", Color(0xFFF59E0B)),
                                Triple("duty_leave", "DL", MaterialTheme.colorScheme.primary)
                            ).forEach { (st, lbl, col) ->
                                SpiritActionPill(
                                    label = lbl,
                                    selected = dayRec?.status == st,
                                    onClick = { viewModel.markAttendance(slot.courseId, pickedDate, slot.id, st, weight, slot.componentType) },
                                    selectedContainerColor = col,
                                    selectedContentColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search subject name or code...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "All", "danger" to "Danger", "safe" to "Safe").forEach { (key, label) ->
                            SpiritActionPill(
                                label = label,
                                selected = filterMode == key,
                                onClick = { filterMode = key },
                                modifier = Modifier.widthIn(min = 76.dp)
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SpiritEmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = if (termCourses.isEmpty()) "No Subjects Yet" else "No Matching Subjects",
                        subtitle = if (termCourses.isEmpty()) "Add your semester courses to start tracking attendance."
                        else "Try clearing your search or switching the status filter.",
                        actionLabel = if (termCourses.isEmpty()) "Add Subject" else "Show All",
                        onAction = {
                            if (termCourses.isEmpty()) {
                                editingCourse = null
                                showAddCourse = true
                            } else {
                                searchQuery = ""
                                filterMode = "all"
                            }
                        }
                    )
                }
            }

            items(filtered, key = { it.id }) { course ->
                val st = state.statsByCourse[course.id]
                val pct = st?.percentage ?: 100.0
                val inDanger = st?.isInDanger == true
                val todayStr = LocalDate.now().toString()
                val todayRec = state.attendanceRecords.firstOrNull {
                    it.deletedAt == null && it.date == todayStr && it.courseId == course.id
                }

                val safeBg = if (isDark) SpiritSemantic.SafeBgDark else SpiritSemantic.SafeBgLight
                val safeFg = if (isDark) SpiritSemantic.SafeFgDark else SpiritSemantic.SafeFgLight
                val dangerBg = if (isDark) SpiritSemantic.DangerBgDark else SpiritSemantic.DangerBgLight
                val dangerFg = if (isDark) SpiritSemantic.DangerFgDark else SpiritSemantic.DangerFgLight
                val statusFg by animateColorAsState(
                    targetValue = if (inDanger) dangerFg else safeFg,
                    label = "attStatusFg"
                )

                SpiritCard(
                    modifier = Modifier.animateItem(),
                    accentHex = course.color
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                course.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${course.code.ifBlank { "Course" }} • ${course.credits} cr • ${formatCourseType(course.type)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingCourse = course; showAddCourse = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Subject")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedNumericText(
                                value = pct.toFloat(),
                                format = { "${"%.1f".format(it)}%" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusFg
                            )
                            Text(
                                "${st?.attended ?: 0}/${st?.conducted ?: 0}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        StatusPill(
                            text = if ((st?.conducted ?: 0) == 0) "Fresh"
                            else if (inDanger) "Attend ${st?.mustAttend} more"
                            else "Safe (+${st?.safeBunks} bunks)",
                            containerColor = if (inDanger) dangerBg else safeBg,
                            contentColor = statusFg
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedProgressBar(
                        progress = (pct / 100.0).toFloat(),
                        color = statusFg,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                    )

                    if (course.splitAttendance && st?.theory != null && st.lab != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                text = "Theory ${st.theory.attended}/${st.theory.conducted} (${"%.0f".format(st.theory.percentage)}%)",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                text = "Lab ${st.lab.attended}/${st.lab.conducted} (${"%.0f".format(st.lab.percentage)}%)",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        val quickButtons = listOf(
                            Triple("present", "Present", if (isDark) Color(0xFF059669) else Color(0xFF10B981)),
                            Triple("absent", "Absent", if (isDark) Color(0xFFE11D48) else Color(0xFFF43F5E)),
                            Triple("medical", "Med", if (isDark) Color(0xFFD97706) else Color(0xFFF59E0B)),
                            Triple("duty_leave", "Duty", MaterialTheme.colorScheme.primary)
                        )
                        quickButtons.forEach { (status, lbl, activeCol) ->
                            SpiritActionPill(
                                label = lbl,
                                selected = todayRec?.status == status,
                                onClick = {
                                    viewModel.markAttendance(course.id, todayStr, null, status, 1.0, course.type)
                                },
                                selectedContainerColor = activeCol,
                                selectedContentColor = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCourse) {
        CourseEditorSheet(
            initial = editingCourse,
            termId = state.activeTerm?.id ?: state.terms.firstOrNull()?.id ?: "",
            defaultSplit = state.preferences.defaultSplitAttendance,
            onSave = {
                viewModel.saveCourse(it)
                showAddCourse = false
            },
            onDelete = editingCourse?.let { c ->
                {
                    viewModel.deleteCourse(c)
                    showAddCourse = false
                }
            },
            onDismiss = { showAddCourse = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Attendance Logs?") },
            text = { Text("This archives all logged attendance records while keeping your subjects and timetable.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearAttendanceLogs()
                    showClearConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CourseEditorSheet(
    initial: CourseEntity?,
    termId: String,
    defaultSplit: Boolean,
    onSave: (CourseEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var credits by remember { mutableStateOf((initial?.credits ?: 4.0).toString()) }
    var type by remember { mutableStateOf(initial?.type ?: "theory") }
    var faculty by remember { mutableStateOf(initial?.faculty ?: "") }
    var thresholdOverride by remember { mutableStateOf(initial?.attendanceThresholdOverride?.toInt()?.toString() ?: "") }
    var initAttended by remember { mutableStateOf((initial?.initialAttended ?: 0.0).toInt().toString()) }
    var initConducted by remember { mutableStateOf((initial?.initialConducted ?: 0.0).toInt().toString()) }
    var medicalPresent by remember { mutableStateOf(initial?.medicalCountsAsPresent ?: true) }
    var dutyPresent by remember { mutableStateOf(initial?.dutyLeaveCountsAsPresent ?: true) }
    var splitAttendance by remember { mutableStateOf(initial?.splitAttendance ?: defaultSplit) }
    var colorHex by remember { mutableStateOf(initial?.color ?: "#4F46E5") }

    val colorChoices = listOf("#6366F1", "#10B981", "#8B5CF6", "#F43F5E", "#F59E0B", "#06B6D4")
    val types = listOf("theory", "theory_and_lab", "lab", "tutorial")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial == null) "Add Subject" else "Edit Subject", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject Name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = credits, onValueChange = { credits = it }, label = { Text("Credits") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = faculty, onValueChange = { faculty = it }, label = { Text("Faculty (optional)") }, modifier = Modifier.fillMaxWidth())

            Text("Type", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                types.forEach { t ->
                    SpiritActionPill(
                        label = formatCourseType(t),
                        selected = type == t,
                        onClick = { type = t },
                        modifier = Modifier.widthIn(min = 76.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = initAttended,
                    onValueChange = { initAttended = it.filter(Char::isDigit) },
                    label = { Text("Opening Attended") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = initConducted,
                    onValueChange = { initConducted = it.filter(Char::isDigit) },
                    label = { Text("Opening Conducted") },
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = thresholdOverride,
                onValueChange = { thresholdOverride = it.filter(Char::isDigit) },
                label = { Text("Custom Threshold % (blank = default)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Medical leave counts as present", modifier = Modifier.weight(1f))
                Switch(checked = medicalPresent, onCheckedChange = { medicalPresent = it })
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Duty leave counts as present", modifier = Modifier.weight(1f))
                Switch(checked = dutyPresent, onCheckedChange = { dutyPresent = it })
            }
            if (type == "theory_and_lab") {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Split Theory & Lab tracking", modifier = Modifier.weight(1f))
                    Switch(checked = splitAttendance, onCheckedChange = { splitAttendance = it })
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                colorChoices.forEach { hex ->
                    FilterChip(
                        selected = colorHex == hex,
                        onClick = { colorHex = hex },
                        label = { CourseColorDot(hex) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val now = java.time.Instant.now().toString()
                        val base = initial ?: CourseEntity(
                            id = "",
                            createdAt = now,
                            updatedAt = now,
                            termId = termId,
                            name = name.trim()
                        )
                        onSave(
                            base.copy(
                                name = name.trim(),
                                code = code.trim(),
                                credits = credits.toDoubleOrNull() ?: 4.0,
                                type = type,
                                countsTowardGpa = type != "audit",
                                faculty = faculty.trim().ifBlank { null },
                                attendanceThresholdOverride = thresholdOverride.toDoubleOrNull(),
                                initialAttended = initAttended.toDoubleOrNull() ?: 0.0,
                                initialConducted = initConducted.toDoubleOrNull() ?: 0.0,
                                medicalCountsAsPresent = medicalPresent,
                                dutyLeaveCountsAsPresent = dutyPresent,
                                splitAttendance = splitAttendance,
                                color = colorHex
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save Subject") }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
