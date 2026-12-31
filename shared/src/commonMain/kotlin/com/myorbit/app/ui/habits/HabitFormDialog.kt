package com.myorbit.app.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.model.AVAILABLE_HABIT_COLORS
import com.myorbit.app.ui.habits.model.AVAILABLE_HABIT_ICONS
import com.myorbit.app.ui.habits.model.HabitFormState
import com.myorbit.app.ui.theme.MyOrbitThemeTokens

private val WEEKDAY_OPTIONS = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
    7 to "Sun",
)

@Composable
fun HabitFormDialog(
    state: HabitFormState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onPriorityChange: (String) -> Unit = {},
    onTypeChange: (HabitType) -> Unit,
    onAvoidanceChange: (Boolean) -> Unit,
    onTargetValueChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onColorKeyChange: (String) -> Unit,
    onIconKeyChange: (String) -> Unit,
    onFrequencyChange: (HabitFrequency) -> Unit,
    onToggleDayOfWeek: (Int) -> Unit,
    onTimesPerWeekChange: (String) -> Unit,
    onReminderTimeChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onSave: () -> Unit,
    onRequestClose: () -> Unit,
    onDismissDiscardConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
) {
    if (!state.isVisible) return

    val colors = MyOrbitThemeTokens.colors

    if (state.showDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissDiscardConfirmation,
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes. Discard them and close the form?") },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDiscard,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDiscardConfirmation,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                ) {
                    Text("Keep editing")
                }
            },
        )
    }

    Dialog(
        onDismissRequest = onRequestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.cardBackground,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = if (state.isEditing) "Edit Habit" else "New Habit",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (state.isEditing) {
                            "Updating targets or direction keeps past completion history intact."
                        } else {
                            "Saved locally to your offline MyOrbit database."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (state.isLoadingInitial) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Loading habit...", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    // Scrollable body
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        state.submitError?.let { error ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            label = { Text("Habit name *") },
                            placeholder = { Text("e.g. Read daily") },
                            singleLine = true,
                            isError = state.fieldErrors.title != null,
                            supportingText = state.fieldErrors.title?.let { msg -> { Text(msg) } },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            label = { Text("Description (optional)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = state.category,
                            onValueChange = onCategoryChange,
                            label = { Text("Category") },
                            placeholder = { Text("General") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        FormSectionLabel("Priority")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LOW" to "Low", "MEDIUM" to "Medium", "HIGH" to "High").forEach { (key, label) ->
                                FilterChip(
                                    selected = state.priority.equals(key, ignoreCase = true),
                                    onClick = { onPriorityChange(key) },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.elevatedSurface,
                                        labelColor = colors.secondaryText,
                                        selectedContainerColor = colors.accentSubtle,
                                        selectedLabelColor = colors.primaryAccent,
                                    ),
                                    label = { Text(label) },
                                )
                            }
                        }

                        FormSectionLabel("Direction")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !state.isAvoidance,
                                onClick = { onAvoidanceChange(false) },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.secondaryText,
                                    selectedContainerColor = colors.accentSubtle,
                                    selectedLabelColor = colors.primaryAccent,
                                ),
                                label = { Text("Positive (Build)") },
                            )
                            FilterChip(
                                selected = state.isAvoidance,
                                onClick = { onAvoidanceChange(true) },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.elevatedSurface,
                                    labelColor = colors.secondaryText,
                                    selectedContainerColor = colors.warningContainer,
                                    selectedLabelColor = colors.warning,
                                ),
                                label = { Text("Avoidance (Quit/Limit)") },
                            )
                        }

                        FormSectionLabel("Tracking type")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HabitType.entries.forEach { habitType ->
                                FilterChip(
                                    selected = state.type == habitType,
                                    onClick = { onTypeChange(habitType) },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.elevatedSurface,
                                        labelColor = colors.secondaryText,
                                        selectedContainerColor = colors.accentSubtle,
                                        selectedLabelColor = colors.primaryAccent,
                                    ),
                                    label = { Text(habitType.displayLabel()) },
                                )
                            }
                        }

                        if (state.type != HabitType.BOOLEAN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedTextField(
                                    value = state.targetValueInput,
                                    onValueChange = onTargetValueChange,
                                    label = {
                                        Text(if (state.isAvoidance) "Limit *" else "Target *")
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    isError = state.fieldErrors.targetValue != null,
                                    supportingText = state.fieldErrors.targetValue?.let { msg -> { Text(msg) } },
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = state.unit,
                                    onValueChange = onUnitChange,
                                    label = { Text("Unit") },
                                    placeholder = { Text("min, L, pages") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        FormSectionLabel("Color")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AVAILABLE_HABIT_COLORS.forEach { key ->
                                FilterChip(
                                    selected = state.colorKey == key,
                                    onClick = { onColorKeyChange(key) },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.elevatedSurface,
                                        labelColor = colors.secondaryText,
                                        selectedContainerColor = colors.accentSubtle,
                                        selectedLabelColor = colors.primaryAccent,
                                    ),
                                    label = { Text(key.replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }

                        FormSectionLabel("Icon")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AVAILABLE_HABIT_ICONS.forEach { key ->
                                FilterChip(
                                    selected = state.iconKey == key,
                                    onClick = { onIconKeyChange(key) },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.elevatedSurface,
                                        labelColor = colors.secondaryText,
                                        selectedContainerColor = colors.accentSubtle,
                                        selectedLabelColor = colors.primaryAccent,
                                    ),
                                    label = { Text(key.replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Text(
                            text = "Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HabitFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = state.frequency == freq,
                                    onClick = { onFrequencyChange(freq) },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    border = null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.elevatedSurface,
                                        labelColor = colors.secondaryText,
                                        selectedContainerColor = colors.accentSubtle,
                                        selectedLabelColor = colors.primaryAccent,
                                    ),
                                    label = { Text(freq.displayLabel()) },
                                )
                            }
                        }

                        if (state.frequency == HabitFrequency.CUSTOM_DAYS) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    WEEKDAY_OPTIONS.forEach { (dayNum, dayLabel) ->
                                        FilterChip(
                                            selected = dayNum in state.daysOfWeek,
                                            onClick = { onToggleDayOfWeek(dayNum) },
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                            border = null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = colors.elevatedSurface,
                                                labelColor = colors.secondaryText,
                                                selectedContainerColor = colors.accentSubtle,
                                                selectedLabelColor = colors.primaryAccent,
                                            ),
                                            label = { Text(dayLabel) },
                                        )
                                    }
                                }
                                state.fieldErrors.daysOfWeek?.let { error ->
                                    Text(
                                        text = error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }

                        if (state.frequency == HabitFrequency.TIMES_PER_WEEK) {
                            OutlinedTextField(
                                value = state.timesPerWeekInput,
                                onValueChange = onTimesPerWeekChange,
                                label = { Text("Times per week (1–7) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = state.fieldErrors.timesPerWeek != null,
                                supportingText = state.fieldErrors.timesPerWeek?.let { msg -> { Text(msg) } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        OutlinedTextField(
                            value = state.reminderTime,
                            onValueChange = onReminderTimeChange,
                            label = { Text("Reminder time (optional, HH:mm)") },
                            placeholder = { Text("07:30") },
                            singleLine = true,
                            isError = state.fieldErrors.reminderTime != null,
                            supportingText = state.fieldErrors.reminderTime?.let { msg -> { Text(msg) } },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = state.startDate,
                                onValueChange = onStartDateChange,
                                label = { Text("Start date *") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                isError = state.fieldErrors.startDate != null,
                                supportingText = state.fieldErrors.startDate?.let { msg -> { Text(msg) } },
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.endDate,
                                onValueChange = onEndDateChange,
                                label = { Text("End date") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                isError = state.fieldErrors.endDate != null,
                                supportingText = state.fieldErrors.endDate?.let { msg -> { Text(msg) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onRequestClose,
                        enabled = !state.isSaving,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        enabled = !state.isSaving && !state.isLoadingInitial,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onAccent,
                        ),
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saving...")
                        } else {
                            Text(if (state.isEditing) "Save changes" else "Create habit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun HabitType.displayLabel(): String = when (this) {
    HabitType.BOOLEAN -> "Yes / No"
    HabitType.NUMERIC -> "Numeric"
    HabitType.COUNT -> "Count"
    HabitType.DURATION -> "Duration"
}

private fun HabitFrequency.displayLabel(): String = when (this) {
    HabitFrequency.DAILY -> "Daily"
    HabitFrequency.WEEKDAYS -> "Weekdays"
    HabitFrequency.CUSTOM_DAYS -> "Custom days"
    HabitFrequency.TIMES_PER_WEEK -> "Times / week"
}
