package com.myorbit.app.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.theme.MyOrbitThemeTokens

private val DEFAULT_TASK_CATEGORIES = listOf(
    "General",
    "Work",
    "Study",
    "Health",
    "Personal",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskFormDialog(
    state: TaskFormDialogState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onDueTimeChange: (String) -> Unit,
    onPriorityChange: (TaskPriority) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRecurrenceChange: (TaskRecurrence) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return
    val colors = MyOrbitThemeTokens.colors

    Dialog(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 500.dp)
                .heightIn(max = 680.dp),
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
                        text = if (state.isEditing) "Edit Task" else "Add Task",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = if (state.isEditing) {
                            "Update task details and schedule."
                        } else {
                            "Plan something for your day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }

                HorizontalDivider(color = colors.divider)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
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

                    OutlinedTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = { Text("Task title *") },
                        placeholder = { Text("e.g. Finish project proposal") },
                        singleLine = true,
                        isError = state.titleError != null,
                        supportingText = state.titleError?.let { err -> { Text(err) } },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        label = { Text("Description (optional)") },
                        placeholder = { Text("Add details or notes...") },
                        maxLines = 3,
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = state.scheduledDate,
                            onValueChange = onDateChange,
                            label = { Text("Date *") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            isError = state.dateError != null,
                            supportingText = state.dateError?.let { err -> { Text(err) } },
                            enabled = !state.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.dueTime,
                            onValueChange = onDueTimeChange,
                            label = { Text("Time") },
                            placeholder = { Text("HH:mm") },
                            singleLine = true,
                            isError = state.timeError != null,
                            supportingText = state.timeError?.let { err -> { Text(err) } },
                            enabled = !state.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.75f),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Priority",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { priority ->
                                val selected = state.priority == priority
                                FilterChip(
                                    selected = selected,
                                    onClick = { if (!state.isSaving) onPriorityChange(priority) },
                                    label = { Text(priority.label) },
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

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Repeat",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TaskRecurrence.entries.forEach { recurrence ->
                                val selected = state.recurrence == recurrence
                                FilterChip(
                                    selected = selected,
                                    onClick = { if (!state.isSaving) onRecurrenceChange(recurrence) },
                                    label = { Text(recurrence.label) },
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

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DEFAULT_TASK_CATEGORIES.forEach { cat ->
                                val selected = state.category.equals(cat, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { if (!state.isSaving) onCategoryChange(cat) },
                                    label = { Text(cat) },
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

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isEditing && onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            enabled = !state.isSaving,
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                        ) {
                            Text("Delete")
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !state.isSaving,
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                        ) {
                            Text("Cancel")
                        }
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
                            }
                            Text(if (state.isEditing) "Save" else "Add Task")
                        }
                    }
                }
            }
        }
    }
}
