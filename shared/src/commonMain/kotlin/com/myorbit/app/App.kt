package com.myorbit.app

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.di.MyOrbitDependencies
import com.myorbit.app.ui.categories.CategoriesScreen
import com.myorbit.app.ui.home.HomeScreen
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.ui.navigation.MyOrbitNavigationShell
import com.myorbit.app.ui.screens.InsightsScreen
import com.myorbit.app.ui.screens.TasksScreen
import com.myorbit.app.ui.screens.TrackScreen
import com.myorbit.app.ui.settings.SettingsScreen
import com.myorbit.app.ui.theme.MyOrbitTheme
import com.myorbit.app.util.PlatformFileActions
import com.myorbit.app.util.currentTimeMillis
import com.myorbit.app.util.getCurrentDateTimeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
@Preview
fun App(
    dependencies: MyOrbitDependencies? = null,
    fileActions: PlatformFileActions? = null,
    onSyncReminders: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var selectedDestination by remember { mutableStateOf(MyOrbitDestination.Today) }
    var showSettings by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var dateTimeInfo by remember { mutableStateOf(getCurrentDateTimeInfo()) }

    val settingsFlow = remember(dependencies) { dependencies?.settingsRepository?.observeSettings() }
    val settings by (settingsFlow?.collectAsState(initial = MyOrbitSettings())
        ?: remember { mutableStateOf(MyOrbitSettings()) })

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            dateTimeInfo = getCurrentDateTimeInfo()
        }
    }

    MyOrbitTheme(accent = settings.accent) {
        Surface(modifier = Modifier.fillMaxSize()) {
            MyOrbitNavigationShell(
                selectedDestination = selectedDestination,
                onDestinationSelected = {
                    showSettings = false
                    selectedDestination = it
                },
            ) { isExpandedWidth ->
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        isExpandedWidth = isExpandedWidth,
                        onSelectAccent = { option ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch { repo.setAccent(option, currentTimeMillis()) }
                        },
                        onTaskSortChange = { rule ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch { repo.setTaskSort(rule, currentTimeMillis()) }
                        },
                        onHabitSortChange = { rule ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch { repo.setHabitSort(rule, currentTimeMillis()) }
                        },
                        onRecurringTaskSortChange = { rule ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch { repo.setRecurringTaskSort(rule, currentTimeMillis()) }
                        },
                        onCompletedBehaviorChange = { behavior ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch { repo.setCompletedBehavior(behavior, currentTimeMillis()) }
                        },
                        onDailySummaryChange = { enabled, time ->
                            val repo = dependencies?.settingsRepository ?: return@SettingsScreen
                            scope.launch {
                                repo.setDailySummary(enabled, time, currentTimeMillis())
                                onSyncReminders?.invoke()
                            }
                        },
                        backupStatusMessage = backupStatus,
                        onCreateBackup = {
                            val mgr = dependencies?.backupManager ?: return@SettingsScreen
                            scope.launch {
                                val data = mgr.createBackup(currentTimeMillis())
                                val name = "myorbit_backup_${dateTimeInfo.isoDate}.txt"
                                val picker = fileActions
                                if (picker != null) {
                                    picker.saveTextFile(name, "text/plain", data) { res ->
                                        backupStatus = res.fold(
                                            onSuccess = { path -> "Backup saved: $path" },
                                            onFailure = { e -> "Backup not saved: ${e.message}" },
                                        )
                                    }
                                } else {
                                    backupStatus = "Backup created (${data.length} bytes)."
                                }
                            }
                        },
                        onPickImportFile = fileActions?.let { picker ->
                            { onLoaded ->
                                picker.openTextFile("text/*") { res ->
                                    res.onSuccess(onLoaded)
                                        .onFailure { e -> backupStatus = "Import cancelled: ${e.message}" }
                                }
                            }
                        },
                        onValidateImport = { content ->
                            val mgr = dependencies?.backupManager
                            mgr?.validateBackup(content) ?: Result.failure(IllegalStateException("Database unavailable."))
                        },
                        onConfirmImport = { content ->
                            val mgr = dependencies?.backupManager ?: return@SettingsScreen
                            scope.launch {
                                mgr.importBackupAtomic(content)
                                    .onSuccess { s ->
                                        onSyncReminders?.invoke()
                                        backupStatus = "Imported ${s.habitCount} habits, ${s.taskCount} tasks, ${s.categoryCount} categories."
                                    }
                                    .onFailure { e ->
                                        backupStatus = "Import failed: ${e.message}. Existing data unchanged."
                                    }
                            }
                        },
                        onExportCsv = { kind ->
                            val mgr = dependencies?.backupManager ?: return@SettingsScreen
                            scope.launch {
                                val csv = when (kind) {
                                    "habits" -> mgr.exportHabitsCsv()
                                    "tasks" -> mgr.exportTasksCsv()
                                    else -> mgr.exportCompletionsCsv()
                                }
                                val name = "myorbit_${kind}_${dateTimeInfo.isoDate}.csv"
                                val picker = fileActions
                                if (picker != null) {
                                    picker.saveTextFile(name, "text/csv", csv) { res ->
                                        backupStatus = res.fold(
                                            onSuccess = { path -> "Exported $kind CSV: $path" },
                                            onFailure = { e -> "Export not saved: ${e.message}" },
                                        )
                                    }
                                } else {
                                    backupStatus = "Exported $kind CSV (${csv.lineSequence().count() - 1} rows)."
                                }
                            }
                        },
                        onBack = { showSettings = false },
                    )
                } else {
                    Crossfade(
                        targetState = selectedDestination,
                        animationSpec = tween(durationMillis = 180),
                        label = "DestinationCrossfade",
                    ) { destination ->
                        when (destination) {
                            MyOrbitDestination.Today -> HomeScreen(
                                dateTimeInfo = dateTimeInfo,
                                isExpandedWidth = isExpandedWidth,
                                onOpenSettings = { showSettings = true },
                                onNavigate = { target -> selectedDestination = target },
                                habitRepository = dependencies?.habitRepository,
                                taskRepository = dependencies?.taskRepository,
                                settings = settings,
                            )

                            MyOrbitDestination.Habits -> TrackScreen(
                                isExpandedWidth = isExpandedWidth,
                                habitRepository = dependencies?.habitRepository,
                            )

                            MyOrbitDestination.Tasks -> TasksScreen(
                                isExpandedWidth = isExpandedWidth,
                                taskRepository = dependencies?.taskRepository,
                            )

                            MyOrbitDestination.Categories -> CategoriesScreen(
                                isExpandedWidth = isExpandedWidth,
                                onBack = { selectedDestination = MyOrbitDestination.Today },
                                categoryRepository = dependencies?.categoryRepository,
                                habitRepository = dependencies?.habitRepository,
                                taskRepository = dependencies?.taskRepository,
                            )

                            MyOrbitDestination.Insights -> InsightsScreen(
                                isExpandedWidth = isExpandedWidth,
                                habitRepository = dependencies?.habitRepository,
                                taskRepository = dependencies?.taskRepository,
                            )
                        }
                    }
                }
            }
        }
    }
}
