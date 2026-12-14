package com.yashaswahuh.spirit

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.screens.*
import com.yashaswahuh.spirit.ui.theme.LocalIsExpressiveUi
import com.yashaswahuh.spirit.ui.theme.SpiritTheme
import com.yashaswahuh.spirit.util.ReminderScheduler

private enum class SpiritTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    ATTENDANCE("Attend", Icons.Rounded.CheckCircle),
    TIMETABLE("Schedule", Icons.Rounded.CalendarMonth),
    TASKS("Tasks", Icons.Rounded.Checklist),
    GRADES("Grades", Icons.Rounded.School),
    MORE("More", Icons.Rounded.MoreHoriz)
}

class MainActivity : ComponentActivity() {
    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best-effort permission prompt */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)
        ReminderScheduler.scheduleDailyReminderWorker(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val viewModel: SpiritViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            SpiritTheme(
                themeMode = state.preferences.themeMode,
                accentKey = state.preferences.accent,
                uiStyle = state.preferences.uiStyle,
                useDynamicColor = state.preferences.dynamicColor
            ) {
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(state.message) {
                    state.message?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearMessage()
                    }
                }

                val appStage = when {
                    state.isLoading -> "loading"
                    state.profile == null -> "onboarding"
                    else -> "main"
                }

                Crossfade(
                    targetState = appStage,
                    animationSpec = tween(260),
                    label = "appStageCrossfade"
                ) { stage ->
                    when (stage) {
                        "loading" -> Surface(modifier = Modifier.fillMaxSize()) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        "onboarding" -> OnboardingScreen(viewModel = viewModel)
                        else -> {
                            var currentTab by remember { mutableStateOf(SpiritTab.HOME) }
                            val pendingTasksCount = remember(state.tasks) { state.tasks.count { !it.done } }
                            val isExpressive = LocalIsExpressiveUi.current

                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                containerColor = MaterialTheme.colorScheme.surface,
                                bottomBar = {
                                    if (isExpressive) {
                                        ExpressiveFloatingBottomBar(
                                            currentTab = currentTab,
                                            pendingTasksCount = pendingTasksCount,
                                            onSelect = { currentTab = it }
                                        )
                                    } else {
                                        ClassicBottomBar(
                                            currentTab = currentTab,
                                            pendingTasksCount = pendingTasksCount,
                                            onSelect = { currentTab = it }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = innerPadding.calculateTopPadding())
                                ) {
                                    AnimatedContent(
                                        targetState = currentTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal > initialState.ordinal
                                            val slideIn = slideInHorizontally(animationSpec = tween(160)) { fullWidth ->
                                                val offset = (fullWidth * 0.05f).toInt()
                                                if (forward) offset else -offset
                                            }
                                            (slideIn + fadeIn(tween(150))).togetherWith(fadeOut(tween(100)))
                                        },
                                        label = "tabTransition"
                                    ) { tab ->
                                        when (tab) {
                                            SpiritTab.HOME -> HomeScreen(
                                                state = state,
                                                viewModel = viewModel,
                                                onNavigateToAttendance = { currentTab = SpiritTab.ATTENDANCE },
                                                onNavigateToTasks = { currentTab = SpiritTab.TASKS }
                                            )
                                            SpiritTab.ATTENDANCE -> AttendanceScreen(state = state, viewModel = viewModel)
                                            SpiritTab.TIMETABLE -> TimetableScreen(state = state, viewModel = viewModel)
                                            SpiritTab.TASKS -> TasksScreen(state = state, viewModel = viewModel)
                                            SpiritTab.GRADES -> GradesScreen(state = state, viewModel = viewModel)
                                            SpiritTab.MORE -> MoreScreen(state = state, viewModel = viewModel)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveFloatingBottomBar(
    currentTab: SpiritTab,
    pendingTasksCount: Int,
    onSelect: (SpiritTab) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpiritTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 52.dp else 38.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "navPillWidth"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        label = "navPillColor"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navIconTint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navLabelColor"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "navIconScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(tab)
                            },
                            shape = CircleShape,
                            color = pillColor,
                            contentColor = iconTint,
                            modifier = Modifier
                                .width(pillWidth)
                                .height(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = tab == SpiritTab.TASKS && pendingTasksCount > 0,
                                            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                                            exit = scaleOut() + fadeOut()
                                        ) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ) {
                                                Text(if (pendingTasksCount > 99) "99+" else "$pendingTasksCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicBottomBar(
    currentTab: SpiritTab,
    pendingTasksCount: Int,
    onSelect: (SpiritTab) -> Unit
) {
    NavigationBar {
        SpiritTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onSelect(tab) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (tab == SpiritTab.TASKS && pendingTasksCount > 0) {
                                Badge { Text(if (pendingTasksCount > 99) "99+" else "$pendingTasksCount") }
                            }
                        }
                    ) {
                        Icon(tab.icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
    }
}
