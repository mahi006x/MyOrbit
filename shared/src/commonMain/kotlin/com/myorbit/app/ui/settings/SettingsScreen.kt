package com.myorbit.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.myorbit.app.data.backup.BackupSummary
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.CompletedBehavior
import com.myorbit.app.data.model.ListSortRule
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.data.model.OrbitAccentOption
import com.myorbit.app.data.model.SortCriterion
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.myorbit.app.ui.theme.MyOrbitLogo
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard

/**
 * MyOrbit Settings screen opened from Today.
 * Keeps the black obsidian dark theme locked and applies changes immediately.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: MyOrbitSettings,
    isExpandedWidth: Boolean,
    onSelectAccent: (OrbitAccentOption) -> Unit,
    onTaskSortChange: (ListSortRule) -> Unit = {},
    onHabitSortChange: (ListSortRule) -> Unit = {},
    onRecurringTaskSortChange: (ListSortRule) -> Unit = {},
    onCompletedBehaviorChange: (CompletedBehavior) -> Unit = {},
    onDailySummaryChange: (Boolean, String) -> Unit = { _, _ -> },
    backupStatusMessage: String? = null,
    onCreateBackup: () -> Unit = {},
    onPickImportFile: (((String) -> Unit) -> Unit)? = null,
    onValidateImport: (String) -> Result<BackupSummary> = { Result.failure(IllegalStateException("Unavailable")) },
    onConfirmImport: (String) -> Unit = {},
    onExportCsv: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.primaryBackground),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Text(
                    text = "‹",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.primaryAccent,
                )
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
        }

        HorizontalDivider(color = colors.divider)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Phase 1: Accent Color
                OrbitCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accent Color",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Applied across all highlights, buttons, and active indicators.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                        }
                        MyOrbitLogo(
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(40.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OrbitAccentOption.entries.forEach { option ->
                            val selected = settings.accent == option
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) option.subtleColor else colors.elevatedSurface)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.dp, option.primaryColor, RoundedCornerShape(12.dp))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { onSelectAccent(option) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(option.primaryColor),
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) option.primaryColor else colors.secondaryText,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = {},
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onAccent,
                        ),
                    ) {
                        Text(
                            text = "Active: ${settings.accent.label}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                // Phase 2: List Settings
                OrbitCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "List Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(12.dp))

                    SortRuleEditor(
                        title = "Tasks sorting",
                        rule = settings.taskSort,
                        onChange = onTaskSortChange,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(Modifier.height(12.dp))

                    SortRuleEditor(
                        title = "Habits sorting",
                        rule = settings.habitSort,
                        onChange = onHabitSortChange,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(Modifier.height(12.dp))

                    SortRuleEditor(
                        title = "Recurring tasks sorting",
                        rule = settings.recurringTaskSort,
                        onChange = onRecurringTaskSortChange,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.divider)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Completed items",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CompletedBehavior.entries.forEach { behavior ->
                            val selected = settings.completedBehavior == behavior
                            FilterChip(
                                selected = selected,
                                onClick = { onCompletedBehaviorChange(behavior) },
                                label = { Text(behavior.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accentSubtle,
                                    selectedLabelColor = colors.primaryAccent,
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.secondaryText,
                                ),
                                border = null,
                            )
                        }
                    }
                    Text(
                        text = "Hidden items still count in daily progress.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                    )
                }

                // Phase 3: Notifications
                OrbitCard(contentPadding = PaddingValues(18.dp)) {
                    var summaryTimeInput by remember(settings.dailySummaryTime) { mutableStateOf(settings.dailySummaryTime) }
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily program summary",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.primaryText,
                            )
                            Text(
                                text = "Default 08:00 AM. Tasks and habits also support individual reminder times.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                            )
                        }
                        Switch(
                            checked = settings.dailySummaryEnabled,
                            onCheckedChange = { enabled -> onDailySummaryChange(enabled, summaryTimeInput) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.primaryAccent,
                            ),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = summaryTimeInput,
                            onValueChange = { summaryTimeInput = it },
                            label = { Text("Summary time (HH:mm)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { onDailySummaryChange(settings.dailySummaryEnabled, summaryTimeInput.trim().ifEmpty { "08:00" }) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = colors.onAccent,
                            ),
                        ) {
                            Text("Save")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Android restores reminders after reboot. On Windows Desktop, background reminders cannot fire while the app is closed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                    )
                }

                // Phase 4: Local Backups & CSV Export
                OrbitCard(contentPadding = PaddingValues(18.dp)) {
                    var showImportDialog by remember { mutableStateOf(false) }
                    var importText by remember { mutableStateOf("") }
                    var importError by remember { mutableStateOf<String?>(null) }
                    var pendingSummary by remember { mutableStateOf<BackupSummary?>(null) }

                    Text(
                        text = "Backups & Export",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "100% local backup and CSV export. No cloud or sign-in required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onCreateBackup,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = colors.onAccent,
                            ),
                        ) {
                            Text("Create Backup")
                        }
                        Button(
                            onClick = {
                                importText = ""
                                importError = null
                                pendingSummary = null
                                showImportDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.elevatedSurface,
                                contentColor = colors.primaryText,
                            ),
                        ) {
                            Text("Import Backup")
                        }
                        FilterChip(
                            selected = false,
                            onClick = { onExportCsv("habits") },
                            label = { Text("Habits CSV") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.elevatedSurface,
                                labelColor = colors.secondaryText,
                            ),
                            border = null,
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onExportCsv("tasks") },
                            label = { Text("Tasks CSV") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.elevatedSurface,
                                labelColor = colors.secondaryText,
                            ),
                            border = null,
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onExportCsv("completions") },
                            label = { Text("History CSV") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.elevatedSurface,
                                labelColor = colors.secondaryText,
                            ),
                            border = null,
                        )
                    }
                    if (!backupStatusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = backupStatusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryAccent,
                        )
                    }

                    if (showImportDialog) {
                        AlertDialog(
                            onDismissRequest = { showImportDialog = false },
                            containerColor = colors.cardBackground,
                            title = { Text(if (pendingSummary == null) "Import Backup" else "Confirm Replace", color = colors.primaryText) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val summary = pendingSummary
                                    if (summary == null) {
                                        if (onPickImportFile != null) {
                                            Button(
                                                onClick = {
                                                    onPickImportFile { loaded ->
                                                        importText = loaded
                                                        val result = onValidateImport(loaded)
                                                        result.onSuccess { pendingSummary = it }
                                                            .onFailure { importError = it.message ?: "Invalid backup file." }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.elevatedSurface,
                                                    contentColor = colors.primaryText,
                                                ),
                                            ) {
                                                Text("Pick Backup File")
                                            }
                                        }
                                        OutlinedTextField(
                                            value = importText,
                                            onValueChange = { importText = it; importError = null },
                                            label = { Text("Or paste MYORBIT_BACKUP_V1 data") },
                                            maxLines = 6,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        importError?.let { err ->
                                            Text(err, style = MaterialTheme.typography.bodySmall, color = colors.error)
                                        }
                                    } else {
                                        Text(
                                            text = "This will replace all existing data with:\n• ${summary.categoryCount} categories\n• ${summary.habitCount} habits (${summary.habitCompletionCount} logs)\n• ${summary.taskCount} tasks (${summary.taskCompletionCount} logs)\n• ${summary.settingCount} settings",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText,
                                        )
                                    }
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
                            },
                            confirmButton = {
                                if (pendingSummary == null) {
                                    Button(
                                        onClick = {
                                            val result = onValidateImport(importText)
                                            result.onSuccess { pendingSummary = it }
                                                .onFailure { importError = it.message ?: "Invalid backup file." }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primaryAccent,
                                            contentColor = colors.onAccent,
                                        ),
                                    ) { Text("Validate") }
                                } else {
                                    Button(
                                        onClick = {
                                            onConfirmImport(importText)
                                            showImportDialog = false
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.error,
                                            contentColor = androidx.compose.ui.graphics.Color.White,
                                        ),
                                    ) { Text("Replace Data") }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortRuleEditor(
    title: String,
    rule: ListSortRule,
    onChange: (ListSortRule) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
        Text(text = "First", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SortCriterion.entries.forEach { c ->
                val selected = rule.first == c
                FilterChip(
                    selected = selected,
                    onClick = { onChange(rule.copy(first = c)) },
                    label = { Text(c.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSubtle,
                        selectedLabelColor = colors.primaryAccent,
                        containerColor = colors.elevatedSurface,
                        labelColor = colors.secondaryText,
                    ),
                    border = null,
                )
            }
        }
        Text(text = "Second", style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SortCriterion.entries.forEach { c ->
                val selected = rule.second == c
                FilterChip(
                    selected = selected,
                    onClick = { onChange(rule.copy(second = c)) },
                    label = { Text(c.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.accentSubtle,
                        selectedLabelColor = colors.primaryAccent,
                        containerColor = colors.elevatedSurface,
                        labelColor = colors.secondaryText,
                    ),
                    border = null,
                )
            }
        }
    }
}
