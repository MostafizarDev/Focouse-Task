package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.blocker.AppMonitorService
import com.example.model.RecurrenceType
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.ui.screens.AiHeadmasterScreen
import com.example.ui.screens.AppBlockerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProofRewardsScreen
import com.example.ui.screens.ReportsAndLogsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.FocusCommanderTheme
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MainViewModel

private enum class MainTab(val label: String, val icon: ImageVector, val testTag: String) {
    DASHBOARD("Home", Icons.Default.Dashboard, "nav_dashboard"),
    TASKS("Tasks", Icons.Default.Checklist, "nav_tasks"),
    FOCUS("Focus", Icons.Default.Timer, "nav_focus"),
    BLOCKER("Blocker", Icons.Default.Shield, "nav_blocker"),
    MORE("More", Icons.Default.Apps, "nav_more")
}

private enum class MoreDestination(val title: String) {
    HUB("Command Modules"),
    PROOF_REWARDS("Proof & Rewards"),
    AI_HEADMASTER("AI Headmaster"),
    REPORTS_LOGS("Progress Reports & Log"),
    SETTINGS("Settings & Cloud Sync")
}

class MainActivity : ComponentActivity() {

    private var returnToTasksTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra(AppMonitorService.EXTRA_RETURN_TO_TASKS, false) == true) {
            returnToTasksTrigger = true
        }

        setContent {
            FocusCommanderTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.factory(application))
                FocusCommanderAppRoot(
                    viewModel = vm,
                    openTasksRequested = returnToTasksTrigger,
                    onConsumeOpenTasksRequest = { returnToTasksTrigger = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppMonitorService.EXTRA_RETURN_TO_TASKS, false)) {
            returnToTasksTrigger = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusCommanderAppRoot(
    viewModel: MainViewModel,
    openTasksRequested: Boolean,
    onConsumeOpenTasksRequest: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val deviceOwnerEligibility by viewModel.deviceOwnerEligibility.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val coachUiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val modelProbeResult by viewModel.modelProbeResult.collectAsStateWithLifecycle()
    val syncUserEmail by viewModel.syncUserEmail.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val pendingProofTask by viewModel.pendingProofTask.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var moreDest by rememberSaveable { mutableStateOf(MoreDestination.HUB) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openTasksRequested) {
        if (openTasksRequested) {
            currentTab = MainTab.TASKS
            moreDest = MoreDestination.HUB
            onConsumeOpenTasksRequest()
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    if (!state.settings.onboardingConfirmed) {
        OnboardingScreen(
            healthReport = state.enforcementHealth,
            onRefreshPermissions = { viewModel.refreshSystemState() },
            onConfirmStrictActivation = { viewModel.confirmOnboardingStrict() }
        )
        return
    }

    val isInsideMoreSubscreen = currentTab == MainTab.MORE && moreDest != MoreDestination.HUB
    BackHandler(enabled = isInsideMoreSubscreen || currentTab != MainTab.DASHBOARD) {
        if (isInsideMoreSubscreen) {
            moreDest = MoreDestination.HUB
        } else {
            currentTab = MainTab.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isInsideMoreSubscreen) {
                    TopAppBar(
                        title = { Text(moreDest.title) },
                        navigationIcon = {
                            IconButton(
                                onClick = { moreDest = MoreDestination.HUB },
                                modifier = Modifier.testTag("more_subscreen_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to More menu")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = NavySurface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = NavySurface) {
                        MainTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.MORE) moreDest = MoreDestination.HUB
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TealPrimary,
                                    selectedTextColor = TealPrimary,
                                    indicatorColor = TealContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = NavySurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        MainTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.MORE) moreDest = MoreDestination.HUB
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TealPrimary,
                                    selectedTextColor = TealPrimary,
                                    indicatorColor = TealContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            state = state,
                            onStartFocusClick = { currentTab = MainTab.FOCUS },
                            onOpenTasksClick = { currentTab = MainTab.TASKS },
                            onOpenBlockerClick = { currentTab = MainTab.BLOCKER },
                            onOpenRewardsClick = {
                                currentTab = MainTab.MORE
                                moreDest = MoreDestination.PROOF_REWARDS
                            },
                            onOpenHeadmasterClick = {
                                currentTab = MainTab.MORE
                                moreDest = MoreDestination.AI_HEADMASTER
                            },
                            onOpenReportsClick = {
                                currentTab = MainTab.MORE
                                moreDest = MoreDestination.REPORTS_LOGS
                            }
                        )
                        MainTab.TASKS -> TasksScreen(
                            state = state,
                            pendingProofTask = pendingProofTask,
                            onDismissProofSheet = { viewModel.dismissProofSheet() },
                            onSaveTask = { existingId, title, desc, cat, prio, deadline, estMin, rec, mand, photo, shot, written, focusReq, confirmReq, remMin ->
                                viewModel.saveTask(
                                    existingId, title, desc, cat, prio, deadline, estMin, rec, mand,
                                    photo, shot, written, focusReq, confirmReq, remMin
                                )
                            },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onUpdateStatus = { task, status -> viewModel.updateTaskStatus(task, status) },
                            onAddSubtask = { taskId, title -> viewModel.addSubtask(taskId, title) },
                            onToggleSubtask = { viewModel.toggleSubtask(it) },
                            onDeleteSubtask = { viewModel.deleteSubtask(it) },
                            onSubmitProof = { task, report, photo, shot, confirmed, aiNote ->
                                viewModel.submitProofForTask(task, report, photo, shot, confirmed, aiNote)
                            },
                            onRequestAiAdvisory = { title, note, uri ->
                                viewModel.requestAiAdvisoryOnProofImage(title, note, uri)
                            },
                            onStartFocusForTask = { task ->
                                viewModel.startFocusSession(task, task.estimatedMinutes.coerceIn(15, 90))
                                currentTab = MainTab.FOCUS
                            }
                        )
                        MainTab.FOCUS -> FocusModeScreen(
                            state = state,
                            onStartFocus = { task, mins, brk -> viewModel.startFocusSession(task, mins, brk) },
                            onPause = { viewModel.pauseFocus() },
                            onResume = { viewModel.resumeFocus() },
                            onEnd = { viewModel.endFocus() },
                            onSkipBreak = { viewModel.skipBreak() }
                        )
                        MainTab.BLOCKER -> AppBlockerScreen(
                            state = state,
                            installedApps = installedApps,
                            deviceOwnerEligibility = deviceOwnerEligibility,
                            onRefreshHealth = { viewModel.refreshSystemState() },
                            onToggleMonitorService = { viewModel.toggleMonitorService(it) },
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onToggleBlockedApp = { pkg, label, blocked ->
                                viewModel.toggleBlockedApp(pkg, label, blocked)
                            },
                            onSafelyDeactivateDeviceOwner = { viewModel.safelyDeactivateDeviceOwner() }
                        )
                        MainTab.MORE -> when (moreDest) {
                            MoreDestination.HUB -> MoreHubScreen(
                                state = state,
                                onOpenProofRewards = { moreDest = MoreDestination.PROOF_REWARDS },
                                onOpenAiHeadmaster = { moreDest = MoreDestination.AI_HEADMASTER },
                                onOpenReports = { moreDest = MoreDestination.REPORTS_LOGS },
                                onOpenSettings = { moreDest = MoreDestination.SETTINGS }
                            )
                            MoreDestination.PROOF_REWARDS -> ProofRewardsScreen(
                                state = state,
                                onUseEntertainment = { mins, label -> viewModel.useEntertainmentTime(mins, label) },
                                onToggleRewardQualifying = { viewModel.toggleRewardQualifying(it) },
                                onUpdateSettings = { viewModel.updateSettings(it) }
                            )
                            MoreDestination.AI_HEADMASTER -> AiHeadmasterScreen(
                                state = state,
                                messages = coachMessages,
                                coachUiState = coachUiState,
                                onSendMessage = { prompt, speak -> viewModel.sendCoachMessage(prompt, speak) },
                                onSpeakText = { viewModel.speakText(it) },
                                onStopSpeaking = { viewModel.stopSpeaking() },
                                onUpdateSettings = { viewModel.updateSettings(it) }
                            )
                            MoreDestination.REPORTS_LOGS -> ReportsAndLogsScreen(
                                state = state,
                                onSaveDailyLog = { comp, fail, soc, foc, imp ->
                                    viewModel.saveDailyLog(comp, fail, soc, foc, imp)
                                },
                                onSaveScheduleBlock = { block, allowOverwrite ->
                                    viewModel.saveScheduleBlock(block, allowOverwrite)
                                },
                                onDeleteScheduleBlock = { viewModel.deleteScheduleBlock(it) },
                                onCreateFallbackTask = { title, cat ->
                                    viewModel.saveTask(
                                        existingId = null,
                                        title = title,
                                        description = "Freelancing fallback discipline sprint",
                                        category = cat,
                                        priority = TaskPriority.HIGH,
                                        deadlineMillis = System.currentTimeMillis() + 4 * 3_600_000L,
                                        estimatedMinutes = 60,
                                        recurrenceName = RecurrenceType.NONE.name,
                                        isMandatory = true,
                                        requirePhoto = false,
                                        requireScreenshot = true,
                                        requireWritten = true,
                                        requireFocusSession = false,
                                        requireManualConfirm = true,
                                        reminderIntervalMinutes = 30
                                    )
                                    currentTab = MainTab.TASKS
                                }
                            )
                            MoreDestination.SETTINGS -> SettingsScreen(
                                state = state,
                                modelProbeResult = modelProbeResult,
                                syncUserEmail = syncUserEmail,
                                syncMessage = syncMessage,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onTestTtsVoice = { viewModel.testTtsVoice(it) },
                                onTestGeminiModel = { viewModel.testGeminiModel(it) },
                                onRefreshPermissions = { viewModel.refreshSystemState() },
                                onSignInGoogle = { viewModel.signInForCloudSync(context) },
                                onSignOutGoogle = { viewModel.signOutCloudSync(context) },
                                onBackupToCloud = { viewModel.backupToCloud() },
                                onRestoreFromCloud = { viewModel.restoreFromCloud() },
                                onExportJsonBackup = { viewModel.exportLocalJsonBackup() }
                            )
                        }
                    }
                }
            }
        }
    }
}
