package com.yashaswahuh.spirit.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.data.model.TaskEntity
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.SpiritActionPill
import com.yashaswahuh.spirit.ui.components.SpiritCard
import com.yashaswahuh.spirit.ui.components.SpiritEmptyState
import com.yashaswahuh.spirit.ui.components.StatusPill
import com.yashaswahuh.spirit.ui.theme.SpiritSemantic
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(state: SpiritUiState, viewModel: SpiritViewModel) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("pending") } // pending | exams | done | all
    var showEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val courseMap = remember(state.courses) { state.courses.associateBy { it.id } }
    val examTypes = setOf("mid_sem", "end_sem", "exam", "lab_exam", "quiz")

    val filtered = remember(state.tasks, filter) {
        state.tasks.filter { t ->
            when (filter) {
                "pending" -> !t.done
                "exams" -> !t.done && t.type in examTypes
                "done" -> t.done
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Tasks & Exams", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("${state.tasks.count { !it.done }} pending", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { viewModel.exportTasksIcs(context) }) {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = "Export Exams .ics")
                        }
                        Button(onClick = { editingTask = null; showEditor = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("pending" to "Pending", "exams" to "Exams", "done" to "Done", "all" to "All").forEach { (key, label) ->
                        SpiritActionPill(
                            label = label,
                            selected = filter == key,
                            onClick = { filter = key },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SpiritEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = if (filter == "done") "Nothing Completed Yet" else "All Caught Up",
                    subtitle = "No tasks or exams in this view. Add assignments, quizzes, or exams to stay ahead.",
                    actionLabel = "Add Task",
                    onAction = { editingTask = null; showEditor = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val course = task.courseId?.let { courseMap[it] }
                val courseName = course?.name
                val cardAlpha by animateFloatAsState(
                    targetValue = if (task.done) 0.62f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "taskDoneAlpha"
                )
                SpiritCard(
                    modifier = Modifier
                        .animateItem()
                        .graphicsLayer { alpha = cardAlpha },
                    accentHex = course?.color ?: "#6366F1",
                    onClick = { editingTask = task; showEditor = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(checked = task.done, onCheckedChange = { viewModel.toggleTaskDone(task) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                task.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                buildString {
                                    append(task.type.replace("_", " ").uppercase())
                                    courseName?.let { append(" • $it") }
                                    task.dueAt?.let { append(" • ${it.take(16).replace("T", " ")}") }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!task.venue.isNullOrBlank() || !task.seatNumber.isNullOrBlank()) {
                                Text(
                                    listOfNotNull(task.venue, task.seatNumber?.let { "Seat $it" }).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        task.priority?.let { pr ->
                            StatusPill(
                                text = pr.uppercase(),
                                containerColor = if (pr == "urgent" || pr == "high") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        var title by remember { mutableStateOf(editingTask?.title ?: "") }
        var type by remember { mutableStateOf(editingTask?.type ?: "assignment") }
        var dueAt by remember { mutableStateOf(editingTask?.dueAt ?: LocalDate.now().plusDays(2).toString() + "T23:59:00") }
        var courseId by remember { mutableStateOf(editingTask?.courseId ?: state.courses.firstOrNull()?.id) }
        var priority by remember { mutableStateOf(editingTask?.priority ?: "medium") }
        var venue by remember { mutableStateOf(editingTask?.venue ?: "") }
        var seat by remember { mutableStateOf(editingTask?.seatNumber ?: "") }
        var syllabus by remember { mutableStateOf(editingTask?.syllabus ?: "") }
        var examMode by remember { mutableStateOf(editingTask?.examClassMode ?: "cancel_overlapping") }

        ModalBottomSheet(onDismissRequest = { showEditor = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (editingTask == null) "Add Task / Exam" else "Edit Task / Exam", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("assignment", "quiz", "mid_sem", "end_sem", "project").forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.replace("_", " "), maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(value = dueAt, onValueChange = { dueAt = it }, label = { Text("Due ISO (YYYY-MM-DDTHH:mm:ss)") }, modifier = Modifier.fillMaxWidth())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("low", "medium", "high", "urgent").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                if (state.courses.isNotEmpty()) {
                    Text("Subject", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.courses, key = { it.id }) { c ->
                            FilterChip(
                                selected = courseId == c.id,
                                onClick = { courseId = c.id },
                                label = { Text(c.code.ifBlank { c.name }, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Venue") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = seat, onValueChange = { seat = it }, label = { Text("Seat") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = syllabus, onValueChange = { syllabus = it }, label = { Text("Syllabus / Notes") }, modifier = Modifier.fillMaxWidth())

                if (type in examTypes) {
                    Text("Exam Day Class Policy", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("cancel_overlapping" to "Cancel Overlap", "suspend_all" to "Suspend All", "keep_all" to "Keep").forEach { (k, l) ->
                            FilterChip(
                                selected = examMode == k,
                                onClick = { examMode = k },
                                label = { Text(l, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (editingTask != null) {
                        OutlinedButton(onClick = {
                            viewModel.deleteTask(editingTask!!)
                            showEditor = false
                        }, modifier = Modifier.weight(1f)) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(onClick = {
                        if (title.isBlank()) return@Button
                        val now = java.time.Instant.now().toString()
                        val base = editingTask ?: TaskEntity(id = "", createdAt = now, updatedAt = now, title = title.trim())
                        viewModel.saveTask(
                            base.copy(
                                title = title.trim(),
                                type = type,
                                dueAt = dueAt.ifBlank { null },
                                courseId = courseId,
                                priority = priority,
                                venue = venue.ifBlank { null },
                                seatNumber = seat.ifBlank { null },
                                syllabus = syllabus.ifBlank { null },
                                examClassMode = if (type in examTypes) examMode else null
                            )
                        )
                        showEditor = false
                    }, modifier = Modifier.weight(1f)) { Text("Save") }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
