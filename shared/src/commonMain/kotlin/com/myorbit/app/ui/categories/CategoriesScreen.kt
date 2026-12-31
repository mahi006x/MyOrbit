package com.myorbit.app.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.CategoryVisuals
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.repository.CategoryRepository
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitPill

@Composable
fun CategoriesScreen(
    isExpandedWidth: Boolean,
    onBack: () -> Unit,
    categoryRepository: CategoryRepository? = null,
    habitRepository: HabitRepository? = null,
    taskRepository: TaskRepository? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    val viewModel = remember(categoryRepository, habitRepository, taskRepository) {
        if (categoryRepository != null && habitRepository != null && taskRepository != null) {
            CategoryViewModel(
                categoryRepository = categoryRepository,
                habitRepository = habitRepository,
                taskRepository = taskRepository,
            )
        } else {
            null
        }
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel?.clear() }
    }

    val fallbackState = remember { CategoriesUiState(isLoading = false) }
    val uiState by (viewModel?.uiState?.collectAsState()
        ?: remember(fallbackState) { mutableStateOf(fallbackState) })

    val selectedDetail = uiState.selectedCategory
    if (selectedDetail != null && viewModel != null) {
        CategoryDetailScreen(
            entry = selectedDetail,
            isExpandedWidth = isExpandedWidth,
            onBack = viewModel::closeCategoryDetail,
            onEdit = if (!selectedDetail.category.isDefault) {
                { viewModel.openEditCategoryDialog(selectedDetail.category) }
            } else null,
            onDelete = if (!selectedDetail.category.isDefault) {
                { viewModel.deleteCategory(selectedDetail.category) }
            } else null,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.primaryBackground),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // Top app bar matching reference layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.primaryBackground)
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
                        text = "Categories",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { viewModel?.openInfoDialog() }) {
                        Icon(
                            imageVector = MyOrbitIcons.Info,
                            contentDescription = "Category info",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.primaryAccent, strokeWidth = 3.dp)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1020.dp),
                        ) {
                            uiState.message?.let { msg ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    shape = MaterialTheme.shapes.small,
                                    color = when (msg.type) {
                                        HabitMessageType.SUCCESS -> colors.successContainer
                                        HabitMessageType.ERROR -> colors.errorContainer
                                        HabitMessageType.INFO -> colors.elevatedSurface
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = when (msg.type) {
                                                HabitMessageType.SUCCESS -> colors.success
                                                HabitMessageType.ERROR -> colors.error
                                                HabitMessageType.INFO -> colors.primaryText
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = { viewModel?.dismissMessage() }) {
                                            Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Custom categories section
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.secondaryBackground)
                                    .padding(vertical = 18.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Custom categories",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = if (uiState.customCategories.isEmpty()) {
                                            "None created yet"
                                        } else {
                                            "${uiState.customCategories.size} created"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedText,
                                    )
                                }

                                if (uiState.customCategories.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = MyOrbitIcons.More,
                                            contentDescription = null,
                                            tint = colors.mutedText,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Text(
                                            text = "There are no custom categories",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.mutedText,
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        uiState.customCategories.forEach { entry ->
                                            CategoryTile(
                                                entry = entry,
                                                onClick = { viewModel?.selectCategory(entry.id) },
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            // Default categories section
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.secondaryBackground)
                                    .padding(vertical = 18.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Default categories",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "${uiState.defaultCategories.size} built-in categories",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedText,
                                    )
                                }

                                Spacer(Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    uiState.defaultCategories.forEach { entry ->
                                        CategoryTile(
                                            entry = entry,
                                            onClick = { viewModel?.selectCategory(entry.id) },
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider)
                            Spacer(Modifier.height(96.dp))
                        }
                    }
                }
            }

            // Fixed bottom NEW CATEGORY button matching reference design
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(colors.primaryBackground)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = { viewModel?.openNewCategoryDialog() },
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = Color(0xFF141414),
                    ),
                ) {
                    Text(
                        text = "NEW CATEGORY",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }

    if (uiState.formState.isVisible && viewModel != null) {
        CategoryFormDialog(
            state = uiState.formState,
            onNameChange = viewModel::updateFormName,
            onIconSelect = viewModel::updateFormIcon,
            onColorSelect = viewModel::updateFormColor,
            onSave = viewModel::saveForm,
            onDelete = uiState.formState.editingCategoryId?.let { id ->
                val cat = (uiState.customCategories).firstOrNull { it.id == id }?.category
                cat?.let { { viewModel.deleteCategory(it) } }
            },
            onDismiss = viewModel::dismissFormDialog,
        )
    }

    if (uiState.showInfoDialog && viewModel != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissInfoDialog,
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = "About Categories",
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = "Categories group your habits and tasks together. Entry counts are calculated live from your local database. You can create, edit, and delete custom categories freely.",
                    color = colors.secondaryText,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::dismissInfoDialog,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
                ) {
                    Text("Got it")
                }
            },
        )
    }
}

@Composable
private fun CategoryTile(
    entry: CategoryWithEntries,
    onClick: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val tileColor = CategoryVisuals.parseColor(entry.category.colorHex)
    val tileIcon = CategoryVisuals.resolveIcon(entry.category.iconKey)
    val countLabel = if (entry.entryCount == 1) "1 entry" else "${entry.entryCount} entries"

    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tileColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tileIcon,
                contentDescription = entry.name,
                tint = Color(0xFF1A1A1A),
                modifier = Modifier.size(34.dp),
            )
        }
        Text(
            text = entry.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedText,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CategoryDetailScreen(
    entry: CategoryWithEntries,
    isExpandedWidth: Boolean,
    onBack: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val tileColor = CategoryVisuals.parseColor(entry.category.colorHex)
    val tileIcon = CategoryVisuals.resolveIcon(entry.category.iconKey)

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
                text = entry.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onEdit != null) {
                TextButton(
                    onClick = onEdit,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
                ) {
                    Text("Edit")
                }
            }
            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) {
                    Text("Delete")
                }
            }
        }

        HorizontalDivider(color = colors.divider)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OrbitCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(tileColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tileIcon,
                                contentDescription = entry.name,
                                tint = Color(0xFF1A1A1A),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.primaryText,
                            )
                            Text(
                                text = "${entry.habits.size} habit${if (entry.habits.size == 1) "" else "s"} · ${entry.tasks.size} task${if (entry.tasks.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                            OrbitPill(
                                text = if (entry.category.isDefault) "Default category" else "Custom category",
                                containerColor = colors.elevatedSurface,
                                contentColor = colors.secondaryText,
                            )
                        }
                    }
                }

                // Habits in this category
                OrbitCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Habits",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (entry.habits.isEmpty()) {
                        Text(
                            text = "No habits in this category yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                        )
                    } else {
                        entry.habits.forEachIndexed { index, habit ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.primaryText,
                                )
                                Text(
                                    text = habit.status.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                )
                            }
                            if (index < entry.habits.lastIndex) {
                                HorizontalDivider(color = colors.divider)
                            }
                        }
                    }
                }

                // Tasks in this category
                OrbitCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Tasks",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (entry.tasks.isEmpty()) {
                        Text(
                            text = "No tasks in this category yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                        )
                    } else {
                        entry.tasks.forEachIndexed { index, task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = listOfNotNull(task.scheduledDate, task.dueTime).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText,
                                    )
                                }
                                val priColor = when (task.priority) {
                                    TaskPriority.HIGH -> colors.error
                                    TaskPriority.MEDIUM -> colors.warning
                                    TaskPriority.LOW -> colors.success
                                }
                                OrbitPill(
                                    text = task.priority.label,
                                    containerColor = priColor.copy(alpha = 0.16f),
                                    contentColor = priColor,
                                )
                            }
                            if (index < entry.tasks.lastIndex) {
                                HorizontalDivider(color = colors.divider)
                            }
                        }
                    }
                }
            }
        }
    }
}
