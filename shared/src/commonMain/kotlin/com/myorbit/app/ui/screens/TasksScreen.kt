package com.myorbit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitPill
import com.myorbit.app.ui.today.TaskFormDialog
import com.myorbit.app.ui.today.TaskFormDialogState
import com.myorbit.app.util.currentTimeMillis
import com.myorbit.app.util.generateId
import com.myorbit.app.util.getCurrentDateTimeInfo
import kotlinx.coroutines.launch

/**
 * Primary Tasks tab showing all locally persisted tasks with create, edit, delete, and toggle.
 */
@Composable
fun TasksScreen(
    isExpandedWidth: Boolean,
    taskRepository: TaskRepository? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val scope = rememberCoroutineScope()
    val todayIso = remember { getCurrentDateTimeInfo().isoDate }

    val tasksFlow = remember(taskRepository) { taskRepository?.observeAllTasks() }
    val tasks by (tasksFlow?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    var formState by remember { mutableStateOf(TaskFormDialogState()) }

    DisposableEffect(Unit) {
        onDispose { formState = TaskFormDialogState() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.primaryBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1020.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                val openCount = tasks.count { !it.isCompleted }
                Text(
                    text = if (tasks.isEmpty()) "No tasks saved yet" else "$openCount active · ${tasks.size} total",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }

            if (tasks.isEmpty()) {
                OrbitCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = MyOrbitIcons.CheckSquare,
                            contentDescription = null,
                            tint = colors.mutedText,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "No tasks yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryText,
                        )
                        Text(
                            text = "Tap + to add your first task.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                OrbitCard(contentPadding = PaddingValues(vertical = 8.dp)) {
                    tasks.forEachIndexed { index, task ->
                        TasksListRow(
                            task = task,
                            onToggle = {
                                val repo = taskRepository ?: return@TasksListRow
                                scope.launch {
                                    repo.setTaskCompleted(
                                        taskId = task.id,
                                        date = todayIso,
                                        isCompleted = !task.isCompleted,
                                        completionId = generateId(),
                                        timestamp = currentTimeMillis(),
                                    )
                                }
                            },
                            onEdit = { formState = TaskFormDialogState.forEdit(task) },
                        )
                        if (index < tasks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colors.divider,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }

        FloatingActionButton(
            onClick = { formState = TaskFormDialogState.forNew(todayIso) },
            shape = RoundedCornerShape(16.dp),
            containerColor = colors.primaryAccent,
            contentColor = colors.onAccent,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Icon(
                imageVector = MyOrbitIcons.Plus,
                contentDescription = "Add task",
                modifier = Modifier.size(24.dp),
            )
        }
    }

    if (formState.isVisible && taskRepository != null) {
        TaskFormDialog(
            state = formState,
            onTitleChange = { formState = formState.copy(title = it, titleError = null, submitError = null) },
            onDescriptionChange = { formState = formState.copy(description = it) },
            onDateChange = { formState = formState.copy(scheduledDate = it, dateError = null) },
            onDueTimeChange = { formState = formState.copy(dueTime = it, timeError = null) },
            onPriorityChange = { formState = formState.copy(priority = it) },
            onCategoryChange = { formState = formState.copy(category = it) },
            onRecurrenceChange = { formState = formState.copy(recurrence = it) },
            onSave = {
                val cleanTitle = formState.title.trim()
                if (cleanTitle.isEmpty()) {
                    formState = formState.copy(titleError = "Task title is required.")
                    return@TaskFormDialog
                }
                formState = formState.copy(isSaving = true, submitError = null)
                scope.launch {
                    try {
                        val now = currentTimeMillis()
                        val editingId = formState.editingTaskId
                        if (editingId == null) {
                            taskRepository.createTask(
                                TaskItem(
                                    id = generateId(),
                                    title = cleanTitle,
                                    description = formState.description.trim(),
                                    scheduledDate = formState.scheduledDate.trim(),
                                    dueTime = formState.dueTime.trim().takeIf { it.isNotEmpty() },
                                    priority = formState.priority,
                                    category = formState.category.trim().ifEmpty { "General" },
                                    recurrence = formState.recurrence,
                                    createdAt = now,
                                    updatedAt = now,
                                ),
                            )
                        } else {
                            val existing = taskRepository.getTaskById(editingId)
                                ?: throw IllegalStateException("Task no longer exists.")
                            taskRepository.updateTask(
                                existing.copy(
                                    title = cleanTitle,
                                    description = formState.description.trim(),
                                    scheduledDate = formState.scheduledDate.trim(),
                                    dueTime = formState.dueTime.trim().takeIf { it.isNotEmpty() },
                                    priority = formState.priority,
                                    category = formState.category.trim().ifEmpty { "General" },
                                    recurrence = formState.recurrence,
                                    updatedAt = now,
                                ),
                            )
                        }
                        formState = TaskFormDialogState()
                    } catch (e: Throwable) {
                        formState = formState.copy(
                            isSaving = false,
                            submitError = e.message ?: "Failed to save task.",
                        )
                    }
                }
            },
            onDelete = formState.editingTaskId?.let { id ->
                {
                    scope.launch {
                        taskRepository.deleteTask(id)
                        formState = TaskFormDialogState()
                    }
                }
            },
            onDismiss = { if (!formState.isSaving) formState = TaskFormDialogState() },
        )
    }
}

@Composable
private fun TasksListRow(
    task: TaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val priorityColor = when (task.priority) {
        TaskPriority.HIGH -> colors.error
        TaskPriority.MEDIUM -> colors.warning
        TaskPriority.LOW -> colors.success
    }
    val meta = buildList {
        add(task.scheduledDate)
        task.dueTime?.takeIf { it.isNotBlank() }?.let { add(it) }
        add(task.category)
        if (task.recurrence != TaskRecurrence.NONE) add(task.recurrence.label)
    }.joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.isCompleted,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primaryAccent,
                uncheckedColor = colors.mutedText,
                checkmarkColor = colors.onAccent,
            ),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (task.isCompleted) colors.mutedText else colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(priorityColor),
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OrbitPill(
            text = task.priority.label,
            containerColor = priorityColor.copy(alpha = 0.14f),
            contentColor = priorityColor,
        )
        TextButton(onClick = onEdit) {
            Text("Edit", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
    }
}
