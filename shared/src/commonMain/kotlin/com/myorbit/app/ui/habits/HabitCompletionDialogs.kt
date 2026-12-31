package com.myorbit.app.ui.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.model.HabitHistoryDialogState
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitPill

@Composable
fun HabitLogDialog(
    state: HabitLogDialogState,
    onBooleanSelectionChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val habit = state.habit ?: return
    if (!state.isVisible) return

    Dialog(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.cardBackground,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (habit.hasTodayLog) "Update Today's Log" else "Log Today",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "${habit.title} · ${state.date}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                    Text(
                        text = formatHabitTargetSummary(habit),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryAccent,
                    )
                }

                HorizontalDivider(color = colors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    state.submitError?.let { error ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = colors.errorContainer,
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (habit.type == HabitType.BOOLEAN) {
                        val successLabel = if (habit.isAvoidance) "Avoided (Success)" else "Completed"
                        val otherLabel = if (habit.isAvoidance) "Slip logged" else "Not completed"

                        Text(
                            text = if (habit.isAvoidance) "How did today go?" else "Today's status",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.booleanSuccessSelected,
                                onClick = { onBooleanSelectionChange(true) },
                                shape = RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.secondaryText,
                                    selectedContainerColor = colors.successContainer,
                                    selectedLabelColor = colors.success,
                                ),
                                label = { Text(successLabel) },
                            )
                            FilterChip(
                                selected = !state.booleanSuccessSelected,
                                onClick = { onBooleanSelectionChange(false) },
                                shape = RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.secondaryText,
                                    selectedContainerColor = if (habit.isAvoidance) colors.errorContainer else colors.accentSubtle,
                                    selectedLabelColor = if (habit.isAvoidance) colors.error else colors.primaryAccent,
                                ),
                                label = { Text(otherLabel) },
                            )
                        }
                    } else {
                        val unitSuffix = habit.unit?.trim()?.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
                        OutlinedTextField(
                            value = state.valueInput,
                            onValueChange = onValueChange,
                            label = {
                                Text(
                                    if (habit.isAvoidance) {
                                        "Recorded amount$unitSuffix"
                                    } else {
                                        "Value$unitSuffix *"
                                    },
                                )
                            },
                            supportingText = state.valueError?.let { msg -> { Text(msg) } }
                                ?: if (habit.isAvoidance) {
                                    { Text("Enter 0 for a clean day, or the amount logged.") }
                                } else {
                                    null
                                },
                            isError = state.valueError != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (habit.type == HabitType.COUNT) {
                                    KeyboardType.Number
                                } else {
                                    KeyboardType.Decimal
                                },
                            ),
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    OutlinedTextField(
                        value = state.note,
                        onValueChange = onNoteChange,
                        label = { Text("Note (optional)") },
                        placeholder = { Text("Add a quick reflection...") },
                        supportingText = if (!habit.todayNote.isNullOrBlank()) {
                            { Text("Clearing this field removes the saved note.") }
                        } else {
                            null
                        },
                        maxLines = 3,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !state.isSaving,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onAccent,
                        ),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.onAccent,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...")
                        } else {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitHistoryDialog(
    state: HabitHistoryDialogState,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    if (!state.isVisible) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.cardBackground,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = "Completion History",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = state.habitTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }

                HorizontalDivider(color = colors.divider)

                when {
                    state.isLoading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.primaryAccent,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Loading history...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText,
                            )
                        }
                    }

                    state.errorMessage != null -> {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error,
                            modifier = Modifier.padding(20.dp),
                        )
                    }

                    state.entries.isEmpty() -> {
                        Text(
                            text = "No completion records yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(20.dp),
                        )
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.entries.forEach { entry ->
                                HistoryEntryRow(
                                    entry = entry,
                                    type = state.habitType,
                                    isAvoidance = state.isAvoidance,
                                    unit = state.unit,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(
    entry: HabitCompletion,
    type: HabitType,
    isAvoidance: Boolean,
    unit: String?,
) {
    val colors = MyOrbitThemeTokens.colors
    val cleanUnit = unit?.trim()?.takeIf { it.isNotEmpty() }
    val valueText = entry.value.let { v ->
        val asLong = v.toLong()
        val num = if (v == asLong.toDouble()) asLong.toString() else v.toString()
        if (cleanUnit != null) "$num $cleanUnit" else num
    }

    val (badgeLabel, containerColor, contentColor) = if (isAvoidance) {
        if (entry.isCompleted) {
            Triple("Avoided", colors.successContainer, colors.success)
        } else {
            Triple(
                if (type == HabitType.BOOLEAN) "Slip logged" else "Slip ($valueText)",
                colors.errorContainer,
                colors.error,
            )
        }
    } else {
        if (entry.isCompleted) {
            Triple(
                if (type == HabitType.BOOLEAN) "Completed" else "Done ($valueText)",
                colors.successContainer,
                colors.success,
            )
        } else {
            Triple(
                if (type == HabitType.BOOLEAN) "Not completed" else "Logged ($valueText)",
                colors.warningContainer,
                colors.warning,
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = colors.elevatedSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.date,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                )
                OrbitPill(
                    text = badgeLabel,
                    containerColor = containerColor,
                    contentColor = contentColor,
                )
            }
            if (!entry.note.isNullOrBlank()) {
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}
