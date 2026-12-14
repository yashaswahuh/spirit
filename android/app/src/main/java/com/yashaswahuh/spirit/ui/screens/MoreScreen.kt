package com.yashaswahuh.spirit.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.BuildConfig
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.SpiritCard
import com.yashaswahuh.spirit.ui.components.StatusPill
import com.yashaswahuh.spirit.ui.theme.ChangelogData
import com.yashaswahuh.spirit.ui.theme.SpiritAccents
import com.yashaswahuh.spirit.util.ReminderScheduler
import com.yashaswahuh.spirit.util.UpdateDownloadState

@Composable
fun MoreScreen(state: SpiritUiState, viewModel: SpiritViewModel) {
    val context = LocalContext.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                pendingImportJson = content
                showImportDialog = true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Settings & Data", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text("Appearance, updates, backups & academic rules", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Profile Card
        item {
            SpiritCard(onClick = { showProfileDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Column {
                            Text(state.profile?.name ?: "Student", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${state.program?.degreeType ?: "Degree"} • ${state.activeTerm?.name ?: "Term"} • Goal ${(state.profile?.defaultAttendanceThreshold ?: 75.0).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Profile")
                }
            }
        }

        // Appearance + Material 3 Expressive Toggle
        item {
            SpiritCard {
                Text("Appearance & UI Style", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                // Material 3 Expressive UI Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Material 3 Expressive UI", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tonal containers, organic shapes, floating pill dock & springs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.preferences.uiStyle != "classic",
                        onCheckedChange = { enabled ->
                            viewModel.setUiStyle(if (enabled) "expressive" else "classic")
                        }
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Material You Wallpaper Colors", style = MaterialTheme.typography.titleSmall)
                            Text("Match system wallpaper palette (Android 12+)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.preferences.dynamicColor,
                            onCheckedChange = { viewModel.setDynamicColor(it) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (key, lbl) ->
                        FilterChip(
                            selected = state.preferences.themeMode == key,
                            onClick = { viewModel.setThemeMode(key) },
                            label = { Text(lbl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Seed Accent Color", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                val haptic = LocalHapticFeedback.current
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpiritAccents.forEach { acc ->
                        val selected = state.preferences.accent == acc.key && !state.preferences.dynamicColor
                        val swatchScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "accentScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .graphicsLayer {
                                    scaleX = swatchScale
                                    scaleY = swatchScale
                                }
                                .clip(CircleShape)
                                .background(Color(acc.seedHex))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setDynamicColor(false)
                                    viewModel.setAccent(acc.key)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = selected,
                                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                                exit = scaleOut() + fadeOut()
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = acc.label, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Academic Rules
        item {
            SpiritCard {
                Text("Academic Rules & Formats", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Multi-hour Lab Counting", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.preferences.labAttendanceRule == "per_hour",
                        onClick = { viewModel.setLabRule("per_hour") },
                        label = { Text("Per Hour") }
                    )
                    FilterChip(
                        selected = state.preferences.labAttendanceRule == "single_session",
                        onClick = { viewModel.setLabRule("single_session") },
                        label = { Text("Single Session") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Split Theory & Lab Tracking", style = MaterialTheme.typography.titleSmall)
                        Text("Track Theory & Lab separately for integrated subjects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.preferences.defaultSplitAttendance,
                        onCheckedChange = { viewModel.setDefaultSplit(it) }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { viewModel.syncSplitToAllIntegratedCourses(state.preferences.defaultSplitAttendance) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply to All Theory + Lab Subjects", maxLines = 1, softWrap = false)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.preferences.timeFormat == "12h",
                        onClick = { viewModel.setTimeFormat("12h") },
                        label = { Text("12-Hour") }
                    )
                    FilterChip(
                        selected = state.preferences.timeFormat == "24h",
                        onClick = { viewModel.setTimeFormat("24h") },
                        label = { Text("24-Hour") }
                    )
                }
            }
        }

        // Notifications & Calendar
        item {
            SpiritCard {
                Text("Reminders & Calendar", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val hasNotif = ReminderScheduler.hasNotificationPermission(context)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (hasNotif) "Notifications enabled" else "Notification permission needed", style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = { viewModel.sendTestNotification(context) }) {
                        Text("Test Alert")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { viewModel.exportTimetableIcs(context) }, modifier = Modifier.weight(1f)) {
                        Text("Timetable .ics")
                    }
                    OutlinedButton(onClick = { viewModel.exportTasksIcs(context) }, modifier = Modifier.weight(1f)) {
                        Text("Exams .ics")
                    }
                }
            }
        }

        // Backup & Transfer
        item {
            SpiritCard {
                Text("Backup & Cross-Device Transfer", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Compatible with Spirit Web JSON backups.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { viewModel.exportJsonBackup(context) }, modifier = Modifier.weight(1f)) {
                        Text("Export JSON")
                    }
                    FilledTonalButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                        Text("Import JSON")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.exportCsvAttendance(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Export Attendance CSV")
                }
            }
        }

        // Native APK Self-Updater
        item {
            SpiritCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Native App Updates", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { viewModel.checkForApkUpdate() },
                        enabled = !state.isCheckingUpdate
                    ) {
                        Text(if (state.isCheckingUpdate) "Checking..." else "Check")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Native Kotlin builds update via verified GitHub Release APKs instead of Capacitor JS hot-swaps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.updateOutcome?.let { out ->
                    Spacer(modifier = Modifier.height(10.dp))
                    if (out.error != null) {
                        Text(out.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else if (out.hasUpdate) {
                        Text("Update available: v${out.latestVersion}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        when (val dl = state.downloadState) {
                            is UpdateDownloadState.Downloading -> {
                                LinearProgressIndicator(progress = { dl.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                                Text("Downloading ${dl.progressPercent}%...", style = MaterialTheme.typography.bodySmall)
                            }
                            is UpdateDownloadState.ReadyToInstall -> {
                                Button(onClick = { viewModel.installDownloadedApk(context, dl.apkFile) }) {
                                    Text("Install APK Now")
                                }
                            }
                            is UpdateDownloadState.Error -> {
                                Text(dl.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            UpdateDownloadState.Idle -> {
                                Button(onClick = { viewModel.downloadAndInstallApk(context) }) {
                                    Text("Download & Install v${out.latestVersion}")
                                }
                            }
                        }
                    } else {
                        Text("You're on the latest native release (v${out.currentVersion}).", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Data Tools & Privacy
        item {
            SpiritCard {
                Text("Data Tools & Privacy", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (state.isDemoMode) {
                        OutlinedButton(onClick = { viewModel.clearDemoData() }, modifier = Modifier.weight(1f)) {
                            Text("Clear Demo")
                        }
                    } else {
                        OutlinedButton(onClick = { viewModel.loadDemoData() }, modifier = Modifier.weight(1f)) {
                            Text("Load Demo")
                        }
                    }
                    OutlinedButton(onClick = { showPrivacyDialog = true }, modifier = Modifier.weight(1f)) {
                        Text("Privacy Policy")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showDeleteAllDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All Data & Reset")
                }
            }
        }

        // Open-Source Design & Library Credits
        item {
            SpiritCard {
                Text("Design & Open-Source Credits", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChangelogData.credits.forEach { credit ->
                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(credit.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(credit.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        text = credit.license,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(credit.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Changelog at Bottom of Settings
        item {
            SpiritCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Changelog", style = MaterialTheme.typography.titleMedium)
                    Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChangelogData.entries.forEachIndexed { idx, entry ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        "${entry.version} • ${entry.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(
                                        text = entry.date,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                entry.highlights.forEach { hl ->
                                    Text("• $hl", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(state.profile?.name ?: "") }
        var threshold by remember { mutableStateOf((state.profile?.defaultAttendanceThreshold ?: 75.0).toInt().toString()) }
        var degree by remember { mutableStateOf(state.program?.degreeType ?: "BTech") }
        var branch by remember { mutableStateOf(state.program?.branchDepartment ?: "") }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                    OutlinedTextField(value = threshold, onValueChange = { threshold = it.filter(Char::isDigit) }, label = { Text("Target %") })
                    OutlinedTextField(value = degree, onValueChange = { degree = it }, label = { Text("Degree") })
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(name, threshold.toDoubleOrNull() ?: 75.0, degree, branch)
                    showProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") } }
        )
    }

    if (showImportDialog && pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Restore Backup") },
            text = { Text("Choose whether to merge with existing data (newer timestamp wins) or replace everything.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.importJsonBackup(pendingImportJson!!, "merge")
                    showImportDialog = false
                }) { Text("Merge") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.importJsonBackup(pendingImportJson!!, "replace")
                    showImportDialog = false
                }) { Text("Replace All") }
            }
        )
    }

    if (showDeleteAllDialog) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete All Data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Type DELETE to wipe all local Room database tables and restart onboarding.")
                    OutlinedTextField(value = confirmText, onValueChange = { confirmText = it }, label = { Text("Confirm") })
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmText == "DELETE",
                    onClick = {
                        viewModel.deleteAllDataAndReset()
                        showDeleteAllDialog = false
                    }
                ) { Text("Wipe Everything") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("100% Local-First & Private") },
            text = { Text("Spirit stores all data locally in Android Room SQLite. Zero accounts, zero analytics, and zero external data collection. Network calls happen only when you check for app updates on GitHub.") },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") } }
        )
    }
}
