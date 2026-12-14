package com.yashaswahuh.spirit.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.data.model.CourseEntity
import com.yashaswahuh.spirit.engine.TimetableEngine
import com.yashaswahuh.spirit.engine.WhatIfEngine
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.*
import com.yashaswahuh.spirit.ui.theme.SpiritSemantic
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: SpiritUiState,
    viewModel: SpiritViewModel,
    onNavigateToAttendance: () -> Unit,
    onNavigateToTasks: () -> Unit
) {
    var showWhatIfSheet by remember { mutableStateOf(false) }
    var showCatchUpSheet by remember { mutableStateOf(false) }
    val isDark = when (state.preferences.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val termCourses = remember(state.courses, state.activeTerm) {
        state.activeTerm?.let { t -> state.courses.filter { it.termId == t.id } } ?: state.courses
    }
    val courseMap = remember(state.courses) { state.courses.associateBy { it.id } }
    val todayStr = remember { LocalDate.now().toString() }
    val todayRecords = remember(state.attendanceRecords, todayStr) {
        state.attendanceRecords.filter { it.deletedAt == null && it.date == todayStr }
    }

    val totalAttended = termCourses.sumOf { state.statsByCourse[it.id]?.attended ?: 0 }
    val totalConducted = termCourses.sumOf { state.statsByCourse[it.id]?.conducted ?: 0 }
    val overallPct = if (totalConducted > 0) (totalAttended.toDouble() / totalConducted) * 100.0 else 100.0
    val threshold = state.activeTerm?.attendanceThreshold ?: state.profile?.defaultAttendanceThreshold ?: 75.0
    val isOverallSafe = totalConducted == 0 || overallPct >= threshold
    val inDangerCount = termCourses.count { state.statsByCourse[it.id]?.isInDanger == true }

    val pendingTasks = remember(state.tasks) { state.tasks.filter { !it.done } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hello, ${state.profile?.name ?: "Student"}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${state.activeTerm?.name ?: "Current Term"} • ${state.todaySchedule.slots.size} classes today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pendingTasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onNavigateToTasks,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text(
                                "${pendingTasks.size} Due",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Demo banner
        if (state.isDemoMode) {
            item {
                SpiritCard(
                    modifier = Modifier.animateItem(),
                    containerColor = if (isDark) SpiritSemantic.InfoBgDark else SpiritSemantic.InfoBgLight,
                    contentColor = if (isDark) SpiritSemantic.InfoFgDark else SpiritSemantic.InfoFgLight
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Demo Mode Active", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Sample semester data loaded.", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SpiritActionPill(
                            label = "Clear Demo",
                            selected = true,
                            onClick = { viewModel.clearDemoData() },
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        // Unmarked Catch-Up Banner
        if (state.unmarkedCount > 0) {
            item {
                SpiritCard(
                    modifier = Modifier.animateItem(),
                    containerColor = if (isDark) SpiritSemantic.WarningBgDark else SpiritSemantic.WarningBgLight,
                    contentColor = if (isDark) SpiritSemantic.WarningFgDark else SpiritSemantic.WarningFgLight
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${state.unmarkedCount} Unmarked Past Periods",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Review and log missed dates.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SpiritActionPill(
                            label = "Catch Up",
                            selected = true,
                            onClick = { showCatchUpSheet = true },
                            selectedContainerColor = if (isDark) SpiritSemantic.WarningFgDark else SpiritSemantic.WarningFgLight,
                            selectedContentColor = if (isDark) Color(0xFF1A1200) else Color.White
                        )
                    }
                }
            }
        }

        // Vibrant Gradient Hero Attendance Card
        item {
            SpiritGradientHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "OVERALL ATTENDANCE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedNumericText(
                                value = overallPct.toFloat(),
                                format = { "${"%.1f".format(it)}%" },
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            StatusPill(
                                text = "Goal ${threshold.toInt()}%",
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "$totalAttended / $totalConducted classes conducted",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    AttendanceRing(
                        percentage = overallPct,
                        isSafe = isOverallSafe,
                        size = 84.dp
                    ) {
                        AnimatedContent(
                            targetState = isOverallSafe,
                            transitionSpec = {
                                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(180)))
                                    .togetherWith(scaleOut() + fadeOut(tween(120)))
                            },
                            label = "heroRingIcon"
                        ) { safe ->
                            Icon(
                                if (safe) Icons.Rounded.Verified else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (safe) Color(0xFF6EE7B7) else Color(0xFFFDA4AF),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    if (inDangerCount == 0) "All ${termCourses.size} subjects safely above goal"
                    else "$inDangerCount ${if (inDangerCount == 1) "subject" else "subjects"} below ${threshold.toInt()}% goal",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (inDangerCount == 0) Color(0xFFA7F3D0) else Color(0xFFFECDD3)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpiritActionPill(
                        label = "What-If Planner",
                        selected = true,
                        onClick = { showWhatIfSheet = true },
                        selectedContainerColor = Color.White.copy(alpha = 0.2f),
                        selectedContentColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    SpiritActionPill(
                        label = "All Subjects",
                        selected = true,
                        onClick = onNavigateToAttendance,
                        selectedContainerColor = Color.White,
                        selectedContentColor = Color(0xFF312E81),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Can I Skip Tomorrow?
        state.skipTomorrowResult?.let { skip ->
            item {
                val safeBg = if (isDark) SpiritSemantic.SafeBgDark else SpiritSemantic.SafeBgLight
                val safeFg = if (isDark) SpiritSemantic.SafeFgDark else SpiritSemantic.SafeFgLight
                val warnBg = if (isDark) SpiritSemantic.DangerBgDark else SpiritSemantic.DangerBgLight
                val warnFg = if (isDark) SpiritSemantic.DangerFgDark else SpiritSemantic.DangerFgLight
                val infoBg = if (isDark) SpiritSemantic.InfoBgDark else SpiritSemantic.InfoBgLight
                val infoFg = if (isDark) SpiritSemantic.InfoFgDark else SpiritSemantic.InfoFgLight
                val (pillText, pillBg, pillFg) = when {
                    skip.isHolidayOrOff && inDangerCount > 0 -> Triple("Day Off", infoBg, infoFg)
                    skip.isHolidayOrOff -> Triple("Day Off", safeBg, safeFg)
                    skip.canSkipAll -> Triple("Yes", safeBg, safeFg)
                    else -> Triple("Risky", warnBg, warnFg)
                }
                SpiritCard(onClick = { showWhatIfSheet = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Can I Skip Tomorrow?", style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = pillText,
                                    containerColor = pillBg,
                                    contentColor = pillFg
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                when {
                                    skip.isHolidayOrOff && inDangerCount > 0 ->
                                        "No classes tomorrow • $inDangerCount ${if (inDangerCount == 1) "subject" else "subjects"} below goal — tap to plan."
                                    skip.isHolidayOrOff -> "Tomorrow is off / no classes scheduled."
                                    skip.canSkipAll -> "Skipping all ${skip.impacts.size} subjects keeps you safe."
                                    else -> {
                                        val risky = skip.impacts.filter { !it.remainsSafe }.joinToString { it.courseName }
                                        "Skipping drops $risky below threshold."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open What-If Planner", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Today's Classes Section
        item {
            Text("Today's Classes", style = MaterialTheme.typography.titleLarge)
        }

        if (state.todaySchedule.isHoliday) {
            item {
                SpiritCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text("Holiday: ${state.todaySchedule.holidayNote ?: "Day Off"}", style = MaterialTheme.typography.titleSmall)
                }
            }
        } else if (state.todaySchedule.slots.isEmpty()) {
            item {
                SpiritEmptyState(
                    icon = Icons.Rounded.EventAvailable,
                    title = "No Classes Today",
                    subtitle = "Free day on your timetable. Use What-If Planner to check upcoming skips.",
                    actionLabel = "What-If Planner",
                    onAction = { showWhatIfSheet = true }
                )
            }
        } else {
            items(state.todaySchedule.slots, key = { it.id }) { slot ->
                val course = courseMap[slot.courseId]
                val rec = todayRecords.firstOrNull { it.courseId == slot.courseId && (it.slotId == slot.id || it.slotId == null) }
                val weight = TimetableEngine.resolveSlotAttendanceWeight(slot, course, state.preferences.labAttendanceRule)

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
                                course?.name ?: "Class",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${slot.startTime}–${slot.endTime} • ${formatCourseType(slot.componentType)}" +
                                    (slot.room?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedContent(
                            targetState = rec?.status,
                            transitionSpec = {
                                (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(160)))
                                    .togetherWith(scaleOut() + fadeOut(tween(100)))
                            },
                            label = "todayStatusPill"
                        ) { status ->
                            if (status != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                val (bg, fg) = when (status) {
                                    "present" -> (if (isDark) SpiritSemantic.SafeBgDark else SpiritSemantic.SafeBgLight) to (if (isDark) SpiritSemantic.SafeFgDark else SpiritSemantic.SafeFgLight)
                                    "absent" -> (if (isDark) SpiritSemantic.DangerBgDark else SpiritSemantic.DangerBgLight) to (if (isDark) SpiritSemantic.DangerFgDark else SpiritSemantic.DangerFgLight)
                                    "medical" -> (if (isDark) SpiritSemantic.WarningBgDark else SpiritSemantic.WarningBgLight) to (if (isDark) SpiritSemantic.WarningFgDark else SpiritSemantic.WarningFgLight)
                                    "duty_leave" -> (if (isDark) SpiritSemantic.InfoBgDark else SpiritSemantic.InfoBgLight) to (if (isDark) SpiritSemantic.InfoFgDark else SpiritSemantic.InfoFgLight)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                StatusPill(
                                    text = status.replace("_", " ").replaceFirstChar { ch -> ch.uppercase() },
                                    containerColor = bg,
                                    contentColor = fg
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val statuses = listOf(
                            Triple("present", "P", if (isDark) Color(0xFF059669) else Color(0xFF10B981)),
                            Triple("absent", "A", if (isDark) Color(0xFFE11D48) else Color(0xFFF43F5E)),
                            Triple("cancelled", "C", Color(0xFF64748B)),
                            Triple("medical", "M", if (isDark) Color(0xFFD97706) else Color(0xFFF59E0B)),
                            Triple("duty_leave", "DL", MaterialTheme.colorScheme.primary)
                        )
                        statuses.forEach { (statusKey, label, activeColor) ->
                            SpiritActionPill(
                                label = label,
                                selected = rec?.status == statusKey,
                                onClick = {
                                    viewModel.markAttendance(
                                        courseId = slot.courseId,
                                        dateStr = todayStr,
                                        slotId = slot.id,
                                        status = statusKey,
                                        weight = weight,
                                        componentType = slot.componentType
                                    )
                                },
                                selectedContainerColor = activeColor,
                                selectedContentColor = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Subject Health Snapshot
        if (termCourses.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subject Health", style = MaterialTheme.typography.titleLarge)
                    FilledTonalButton(
                        onClick = onNavigateToAttendance,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("View All", maxLines = 1, softWrap = false)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            items(termCourses, key = { it.id }) { course ->
                val st = state.statsByCourse[course.id]
                val inDanger = st?.isInDanger == true
                val pctColor = if (inDanger) {
                    if (isDark) SpiritSemantic.DangerFgDark else SpiritSemantic.DangerFgLight
                } else {
                    if (isDark) SpiritSemantic.SafeFgDark else SpiritSemantic.SafeFgLight
                }
                SpiritCard(
                    modifier = Modifier.animateItem(),
                    accentHex = course.color,
                    onClick = onNavigateToAttendance
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(course.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${st?.attended ?: 0}/${st?.conducted ?: 0} • " +
                                    if (inDanger) "Attend ${st?.mustAttend ?: 0} more" else "Can skip ${st?.safeBunks ?: 0}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "${"%.1f".format(st?.percentage ?: 100.0)}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = pctColor
                        )
                    }
                }
            }
        }
    }

    if (showWhatIfSheet) {
        WhatIfBottomSheet(
            state = state,
            termCourses = termCourses,
            onDismiss = { showWhatIfSheet = false }
        )
    }

    if (showCatchUpSheet) {
        CatchUpBottomSheet(
            state = state,
            courseMap = courseMap,
            viewModel = viewModel,
            onDismiss = { showCatchUpSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatIfBottomSheet(
    state: SpiritUiState,
    termCourses: List<CourseEntity>,
    onDismiss: () -> Unit
) {
    val isDark = when (state.preferences.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val safeBg = if (isDark) SpiritSemantic.SafeBgDark else SpiritSemantic.SafeBgLight
    val safeFg = if (isDark) SpiritSemantic.SafeFgDark else SpiritSemantic.SafeFgLight
    val dangerBg = if (isDark) SpiritSemantic.DangerBgDark else SpiritSemantic.DangerBgLight
    val dangerFg = if (isDark) SpiritSemantic.DangerFgDark else SpiritSemantic.DangerFgLight

    val workingDays = state.activeTerm?.workingDays ?: listOf(1, 2, 3, 4, 5, 6)
    val dateOptions = remember(state.versions, state.slots, state.calendarEvents, state.overrides, workingDays, state.activeTerm?.saturdayRule) {
        (1..7).map { offset ->
            val d = LocalDate.now().plusDays(offset.toLong())
            val ds = d.toString()
            val sched = TimetableEngine.resolveDaySchedule(
                dateStr = ds,
                versions = state.versions,
                slots = state.slots,
                calendarEvents = state.calendarEvents,
                overrides = state.overrides,
                workingDays = workingDays,
                saturdayRule = state.activeTerm?.saturdayRule
            )
            val shortDay = d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            Triple(ds, "$shortDay ${d.dayOfMonth}", !sched.isHoliday && !sched.isNonWorkingDay && sched.slots.isNotEmpty())
        }
    }
    val firstClassDate = remember(dateOptions) {
        dateOptions.firstOrNull { it.third }?.first ?: LocalDate.now().plusDays(1).toString()
    }
    val selectedDates = remember(firstClassDate) {
        mutableStateListOf(firstClassDate)
    }
    val impacts = remember(selectedDates.toList(), state.statsByCourse, state.slots, state.calendarEvents, state.overrides) {
        WhatIfEngine.simulateCustomSkip(
            datesToSkip = selectedDates.toSet(),
            courses = termCourses,
            statsByCourse = state.statsByCourse,
            versions = state.versions,
            slots = state.slots,
            calendarEvents = state.calendarEvents,
            overrides = state.overrides,
            workingDays = workingDays,
            saturdayRule = state.activeTerm?.saturdayRule,
            globalLabRule = state.preferences.labAttendanceRule
        )
    }
    val alreadyInDanger = remember(termCourses, state.statsByCourse) {
        termCourses.filter { state.statsByCourse[it.id]?.isInDanger == true }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("What-If Bunk Simulator", style = MaterialTheme.typography.titleLarge)
            Text(
                "Tap upcoming dates to simulate skipping classes (auto-selects next class day):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (alreadyInDanger.isNotEmpty()) {
                SpiritCard(containerColor = dangerBg, contentColor = dangerFg) {
                    Text(
                        "${alreadyInDanger.size} ${if (alreadyInDanger.size == 1) "subject is" else "subjects are"} already below target threshold",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Skipping more classes will increase your required recovery count.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dateOptions) { (ds, label, hasClasses) ->
                    val active = ds in selectedDates
                    SpiritActionPill(
                        label = if (hasClasses) label else "$label (Off)",
                        selected = active,
                        onClick = { if (active) selectedDates.remove(ds) else selectedDates.add(ds) },
                        modifier = Modifier.widthIn(min = 78.dp)
                    )
                }
            }

            if (impacts.isEmpty()) {
                Text(
                    "No scheduled classes on selected dates. Current subject standing:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                termCourses.forEach { course ->
                    val st = state.statsByCourse[course.id]
                    val inDanger = st?.isInDanger == true
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(course.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${"%.1f".format(st?.percentage ?: 100.0)}% (${st?.attended ?: 0}/${st?.conducted ?: 0})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = if (inDanger) "Attend ${st?.mustAttend ?: 0} more" else "Safe (+${st?.safeBunks ?: 0})",
                            containerColor = if (inDanger) dangerBg else safeBg,
                            contentColor = if (inDanger) dangerFg else safeFg
                        )
                    }
                }
            } else {
                impacts.forEach { imp ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(imp.courseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${"%.1f".format(imp.currentPercentage)}% -> ${"%.1f".format(imp.newPercentage)}% (-${imp.classesSkipped} ${if (imp.classesSkipped == 1) "class" else "classes"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = if (imp.remainsSafe) "Safe" else "Risky",
                            containerColor = if (imp.remainsSafe) safeBg else dangerBg,
                            contentColor = if (imp.remainsSafe) safeFg else dangerFg
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatchUpBottomSheet(
    state: SpiritUiState,
    courseMap: Map<String, CourseEntity>,
    viewModel: SpiritViewModel,
    onDismiss: () -> Unit
) {
    val unmarkedItems = state.unmarkedClasses

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Catch Up (${unmarkedItems.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (unmarkedItems.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            unmarkedItems.forEach { (dateStr, slot) ->
                                val course = courseMap[slot.courseId]
                                val weight = TimetableEngine.resolveSlotAttendanceWeight(slot, course, state.preferences.labAttendanceRule)
                                viewModel.markAttendance(slot.courseId, dateStr, slot.id, "present", weight, slot.componentType)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("All Present", maxLines = 1, softWrap = false)
                    }
                }
            }
            if (unmarkedItems.isEmpty()) {
                SpiritEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "All Caught Up!",
                    subtitle = "Every past scheduled class has been marked."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(unmarkedItems, key = { (dateStr, slot) -> "$dateStr-${slot.id}" }) { (dateStr, slot) ->
                        val course = courseMap[slot.courseId]
                        val weight = TimetableEngine.resolveSlotAttendanceWeight(slot, course, state.preferences.labAttendanceRule)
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
                                    Text(course?.name ?: "Class", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$dateStr • ${slot.startTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SpiritActionPill(
                                        label = "P",
                                        selected = true,
                                        onClick = { viewModel.markAttendance(slot.courseId, dateStr, slot.id, "present", weight, slot.componentType) },
                                        selectedContainerColor = Color(0xFF10B981),
                                        selectedContentColor = Color.White,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    SpiritActionPill(
                                        label = "A",
                                        selected = true,
                                        onClick = { viewModel.markAttendance(slot.courseId, dateStr, slot.id, "absent", weight, slot.componentType) },
                                        selectedContainerColor = Color(0xFFF43F5E),
                                        selectedContentColor = Color.White,
                                        modifier = Modifier.width(46.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
