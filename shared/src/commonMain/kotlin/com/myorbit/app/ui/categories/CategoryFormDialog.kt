package com.myorbit.app.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.data.model.CategoryVisuals
import com.myorbit.app.ui.theme.MyOrbitThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFormDialog(
    state: CategoryFormState,
    onNameChange: (String) -> Unit,
    onIconSelect: (String) -> Unit,
    onColorSelect: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return
    val colors = MyOrbitThemeTokens.colors
    val previewColor = CategoryVisuals.parseColor(state.colorHex)
    val previewIcon = CategoryVisuals.resolveIcon(state.iconKey)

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(previewColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = previewIcon,
                            contentDescription = "Preview",
                            tint = Color(0xFF141414),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isEditing) "Edit Category" else "New Category",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryText,
                        )
                        Text(
                            text = "Choose a name, icon, and color.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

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
                        value = state.name,
                        onValueChange = onNameChange,
                        label = { Text("Category name *") },
                        placeholder = { Text("e.g. Reading, Coding, Errands") },
                        singleLine = true,
                        isError = state.nameError != null,
                        supportingText = state.nameError?.let { err -> { Text(err) } },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Color",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CategoryVisuals.colorOptions.forEach { hex ->
                                val swatchColor = CategoryVisuals.parseColor(hex)
                                val selected = state.colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .then(
                                            if (selected) {
                                                Modifier.border(2.5.dp, colors.primaryText, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(enabled = !state.isSaving) { onColorSelect(hex) },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Icon",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondaryText,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryVisuals.iconOptions.forEach { (key, icon) ->
                                val selected = state.iconKey == key
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) previewColor.copy(alpha = 0.25f) else colors.elevatedSurface,
                                        )
                                        .then(
                                            if (selected) {
                                                Modifier.border(2.dp, previewColor, RoundedCornerShape(12.dp))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(enabled = !state.isSaving) { onIconSelect(key) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = key,
                                        tint = if (selected) previewColor else colors.secondaryText,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Text(if (state.isEditing) "Save" else "Create")
                        }
                    }
                }
            }
        }
    }
}
