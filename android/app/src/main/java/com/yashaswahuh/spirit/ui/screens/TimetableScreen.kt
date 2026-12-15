package com.yashaswahuh.spirit.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.data.model.TimetableOverrideEntity
import com.yashaswahuh.spirit.data.model.TimetableSlotEntity
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.*
import com.yashaswahuh.spirit.util.TimetableImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(state: SpiritUiState, viewModel: SpiritViewModel) {
    var activeSection by remember { mutableIntStateOf(0) } // 0=Schedule, 1=Overrides, 2=Holidays/Rules
    var selectedWeekday by remember { mutableIntStateOf(1) }
    var showAddSlot by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showAddVersion by remember { mutableStateOf(false) }
    var showAddOverride by remember { mutableStateOf(false) }
    var showAddHoliday by remember { mutableStateOf(false) }
    var showTermSettings by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val weekdays = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 0 to "Sun")
    val courseMap = remember(state.courses) { state.courses.associateBy { it.id } }
    val activeVersion = state.versions.firstOrNull()
    val daySlots = remember(state.slots, selectedWeekday, activeVersion) {
        state.slots.filter {
            it.weekday == selectedWeekday && (activeVersion == null || it.versionId == null || it.versionId == activeVersion.id)
        }.sortedBy { it.startTime }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Timetable", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            activeVersion?.name ?: "Default Schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showImportSheet = true }) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = "Scan or Upload Timetable")
                        }
                        IconButton(onClick = { viewModel.exportTimetableIcs(context) }) {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = "Export .ics")
                        }
                        IconButton(onClick = { showTermSettings = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Term Rules")
                        }
                        Button(onClick = { showAddSlot = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Slot", maxLines = 1, softWrap = false)
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = activeSection == 0, onClick = { activeSection = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 3)) {
                        Text("Weekly", maxLines = 1, softWrap = false)
                    }
                    SegmentedButton(selected = activeSection == 1, onClick = { activeSection = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 3)) {
                        Text("Changes", maxLines = 1, softWrap = false)
                    }
                    SegmentedButton(selected = activeSection == 2, onClick = { activeSection = 2 }, shape = SegmentedButtonDefaults.itemShape(2, 3)) {
                        Text("Holidays", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        when (activeSection) {
            0 -> {
                item {
                    SpiritCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    activeVersion?.name ?: "Primary Schedule",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Effective ${activeVersion?.effectiveFrom ?: state.activeTerm?.startDate ?: "Now"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { showAddVersion = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("New Version", maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(weekdays) { (wd, lbl) ->
                                SpiritActionPill(
                                    label = lbl,
                                    selected = selectedWeekday == wd,
                                    onClick = { selectedWeekday = wd },
                                    modifier = Modifier.widthIn(min = 54.dp)
                                )
                            }
                        }
                    }
                }

                if (daySlots.isEmpty()) {
                    item {
                        val dayName = weekdays.first { it.first == selectedWeekday }.second
                        SpiritEmptyState(
                            icon = Icons.Rounded.CalendarToday,
                            title = "No Classes on $dayName",
                            subtitle = "Add a class slot for $dayName or switch to another weekday above.",
                            actionLabel = if (state.courses.isNotEmpty()) "Add Slot" else null,
                            onAction = if (state.courses.isNotEmpty()) ({ showAddSlot = true }) else null
                        )
                    }
                } else {
                    items(daySlots, key = { it.id }) { slot ->
                        val course = courseMap[slot.courseId]
                        SpiritCard(
                            modifier = Modifier.animateItem(),
                            accentHex = course?.color ?: "#6366F1"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        course?.name ?: "Subject",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = "${slot.startTime}–${slot.endTime}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            formatCourseType(slot.componentType) + (slot.room?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteSlot(slot) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete slot")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Button(onClick = { showAddOverride = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add One-Off Change (Cancel / Extra / Substitute)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                items(state.overrides, key = { it.id }) { ov ->
                    val course = courseMap[ov.courseId]
                    SpiritCard(
                        modifier = Modifier.animateItem(),
                        accentHex = course?.color ?: "#6366F1"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ov.action.uppercase()}: ${course?.name ?: "Class"}", style = MaterialTheme.typography.titleSmall)
                                Text("${ov.date} • ${ov.startTime}–${ov.endTime}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { viewModel.deleteOverride(ov) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete override")
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Button(onClick = { showAddHoliday = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add Holiday / Swap Day")
                    }
                }
                items(state.calendarEvents, key = { it.id }) { ev ->
                    SpiritCard(modifier = Modifier.animateItem()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    text = ev.type.replace("_", " ").uppercase(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ev.note ?: ev.type, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (ev.endDate != null) "${ev.date} to ${ev.endDate}" else ev.date,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCalendarEvent(ev) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete event")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSlot && state.courses.isNotEmpty()) {
        var selectedCourseId by remember { mutableStateOf(state.courses.first().id) }
        var startTime by remember { mutableStateOf("09:00") }
        var endTime by remember { mutableStateOf("09:55") }
        var room by remember { mutableStateOf("") }
        var compType by remember { mutableStateOf("theory") }
        var weight by remember { mutableStateOf("1") }

        ModalBottomSheet(onDismissRequest = { showAddSlot = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Class Slot", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.courses) { c ->
                        SpiritActionPill(
                            label = c.code.ifBlank { c.name },
                            selected = selectedCourseId == c.id,
                            onClick = { selectedCourseId = c.id }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start (HH:mm)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End (HH:mm)") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Room") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Periods") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("theory", "lab", "tutorial").forEach { t ->
                        SpiritActionPill(
                            label = formatCourseType(t),
                            selected = compType == t,
                            onClick = { compType = t },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = {
                        val now = java.time.Instant.now().toString()
                        viewModel.saveSlot(
                            TimetableSlotEntity(
                                id = "",
                                createdAt = now,
                                updatedAt = now,
                                courseId = selectedCourseId,
                                versionId = activeVersion?.id,
                                weekday = selectedWeekday,
                                startTime = startTime,
                                endTime = endTime,
                                room = room.ifBlank { null },
                                componentType = compType,
                                weight = weight.toDoubleOrNull() ?: 1.0
                            )
                        )
                        showAddSlot = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Slot") }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showAddVersion) {
        var vName by remember { mutableStateOf("Revised Timetable") }
        var effDate by remember { mutableStateOf(LocalDate.now().toString()) }
        AlertDialog(
            onDismissRequest = { showAddVersion = false },
            title = { Text("New Timetable Version") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vName, onValueChange = { vName = it }, label = { Text("Version Name") })
                    OutlinedTextField(value = effDate, onValueChange = { effDate = it }, label = { Text("Effective From (YYYY-MM-DD)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveTimetableVersion(vName, effDate)
                    showAddVersion = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddVersion = false }) { Text("Cancel") } }
        )
    }

    if (showAddOverride && state.courses.isNotEmpty()) {
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var action by remember { mutableStateOf("extra") }
        var courseId by remember { mutableStateOf(state.courses.first().id) }
        var start by remember { mutableStateOf("14:00") }
        var end by remember { mutableStateOf("15:00") }
        AlertDialog(
            onDismissRequest = { showAddOverride = false },
            title = { Text("One-Off Timetable Change") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("extra", "cancel", "substitute").forEach { a ->
                            SpiritActionPill(
                                label = a.replaceFirstChar { it.uppercase() },
                                selected = action == a,
                                onClick = { action = a },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.courses) { c ->
                            SpiritActionPill(
                                label = c.code.ifBlank { c.name },
                                selected = courseId == c.id,
                                onClick = { courseId = c.id }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val now = java.time.Instant.now().toString()
                    viewModel.saveOverride(
                        TimetableOverrideEntity(
                            id = "", createdAt = now, updatedAt = now,
                            termId = state.activeTerm?.id ?: "",
                            date = date, action = action, courseId = courseId,
                            startTime = start, endTime = end
                        )
                    )
                    showAddOverride = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddOverride = false }) { Text("Cancel") } }
        )
    }

    if (showAddHoliday) {
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var endDate by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("holiday") }
        var note by remember { mutableStateOf("") }
        var swapWd by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showAddHoliday = false },
            title = { Text("Add Holiday or Swap Day") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpiritActionPill(label = "Holiday", selected = type == "holiday", onClick = { type = "holiday" }, modifier = Modifier.weight(1f))
                        SpiritActionPill(label = "Swap Day", selected = type == "swap_day", onClick = { type = "swap_day" }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Start Date (YYYY-MM-DD)") })
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date (optional)") })
                    if (type == "swap_day") {
                        OutlinedTextField(value = swapWd, onValueChange = { swapWd = it }, label = { Text("Follow Weekday (1=Mon..6=Sat)") })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCalendarEvent(date, endDate, type, if (type == "swap_day") swapWd.toIntOrNull() ?: 1 else null, note)
                    showAddHoliday = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddHoliday = false }) { Text("Cancel") } }
        )
    }

    if (showTermSettings && state.activeTerm != null) {
        val term = state.activeTerm
        var satRule by remember { mutableStateOf(term.saturdayRule ?: "second_saturday_off") }
        AlertDialog(
            onDismissRequest = { showTermSettings = false },
            title = { Text("Saturday & Term Rules") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "all_working" to "All Saturdays Working",
                        "second_saturday_off" to "2nd Saturday Off",
                        "second_fourth_saturday_off" to "2nd & 4th Saturdays Off",
                        "all_saturdays_off" to "All Saturdays Off"
                    ).forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = satRule == key, onClick = { satRule = key })
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateTermSettings(term.copy(saturdayRule = satRule))
                    showTermSettings = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTermSettings = false }) { Text("Cancel") } }
        )
    }

    if (showImportSheet) {
        TimetableImportSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showImportSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableImportSheet(
    state: SpiritUiState,
    viewModel: SpiritViewModel,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var rawText by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var replaceExisting by remember { mutableStateOf(false) }

    val parsed = remember(rawText, state.courses) {
        if (rawText.isBlank()) null else TimetableImporter.parseTimetableText(rawText, state.courses)
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            isScanning = true
            statusError = null
            scope.launch {
                runCatching {
                    withContext(Dispatchers.Default) {
                        TimetableImporter.extractTextFromImage(context, uri)
                    }
                }.onSuccess { extracted ->
                    rawText = extracted
                    if (extracted.isBlank()) {
                        statusError = "No text found in screenshot. Try a clearer crop."
                    }
                }.onFailure { err ->
                    statusError = "OCR failed: ${err.message}"
                }
                isScanning = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            statusError = null
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { content ->
                if (content.trimStart('\uFEFF').trimStart().startsWith("{") && content.contains("\"app\"") && content.contains("spirit")) {
                    viewModel.importJsonBackup(content, "merge")
                    onDismiss()
                } else {
                    rawText = content
                }
            }.onFailure { err ->
                statusError = "Could not read file: ${err.message}"
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Scan or Upload Timetable", style = MaterialTheme.typography.titleLarge)
            Text(
                "Pick a timetable screenshot (offline on-device OCR) or upload a CSV / TXT / Spirit JSON file.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isScanning) "Scanning..." else "Screenshot", maxLines = 1, softWrap = false)
                }
                FilledTonalButton(
                    onClick = { filePicker.launch(arrayOf("text/*", "application/json", "*/*")) },
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV / File", maxLines = 1, softWrap = false)
                }
            }

            if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            statusError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text("Extracted / Pasted Timetable (editable)") },
                placeholder = { Text("Monday | 12:30-14:10 | DAA Lab 2\nMonday | 16:05-16:55 | DAA [Classroom 508]") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            parsed?.let { result ->
                if (result.slots.isNotEmpty()) {
                    SpiritCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                        Text(
                            "Detected ${result.slots.size} slots across ${result.courses.size} subjects",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            result.courses.joinToString(" • ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Replace existing timetable slots", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
                    }

                    Button(
                        onClick = {
                            viewModel.importParsedTimetable(result, replaceExisting)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import ${result.slots.size} Slots")
                    }
                } else if (result.warnings.isNotEmpty()) {
                    Text(
                        result.warnings.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
