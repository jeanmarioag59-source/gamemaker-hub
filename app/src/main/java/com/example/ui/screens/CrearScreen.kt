package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditorTool
import com.example.model.WorldConstants
import com.example.ui.components.LevelEditorCanvas
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeEmerald
import com.example.ui.theme.ArcadeGold
import com.example.viewmodel.EditorState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrearScreen(
    editorState: EditorState,
    onNameChange: (String) -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onCellInteract: (Int, Int) -> Unit,
    onClearEditor: () -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editorState.editingLevelId == null) {
                        stringResource(R.string.create_title)
                    } else {
                        stringResource(R.string.create_edit_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${editorState.tiles.size}/${WorldConstants.MAX_TILES}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = editorState.levelName,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.create_name_label)) },
                placeholder = { Text(stringResource(R.string.create_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("level_name_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolChip(
                    label = stringResource(R.string.tool_block),
                    icon = Icons.Filled.CheckBoxOutlineBlank,
                    accentColor = ArcadeEmerald,
                    selected = editorState.selectedTool == EditorTool.BLOQUE,
                    onClick = { onSelectTool(EditorTool.BLOQUE) },
                    tag = "tool_bloque_button"
                )
                ToolChip(
                    label = stringResource(R.string.tool_lava),
                    icon = Icons.Filled.LocalFireDepartment,
                    accentColor = ArcadeCrimson,
                    selected = editorState.selectedTool == EditorTool.LAVA,
                    onClick = { onSelectTool(EditorTool.LAVA) },
                    tag = "tool_lava_button"
                )
                ToolChip(
                    label = stringResource(R.string.tool_goal),
                    icon = Icons.Filled.Star,
                    accentColor = ArcadeGold,
                    selected = editorState.selectedTool == EditorTool.META,
                    onClick = { onSelectTool(EditorTool.META) },
                    tag = "tool_meta_button"
                )
                ToolChip(
                    label = stringResource(R.string.tool_erase),
                    icon = Icons.Filled.AutoFixHigh,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    selected = editorState.selectedTool == EditorTool.ERASE,
                    onClick = { onSelectTool(EditorTool.ERASE) },
                    tag = "tool_erase_button"
                )
                OutlinedButton(
                    onClick = onClearEditor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tool_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.tool_clear))
                }
            }

            LevelEditorCanvas(
                tiles = editorState.tiles,
                onCellInteract = onCellInteract,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("level_editor_canvas")
            )

            Button(
                onClick = onPublish,
                enabled = !editorState.isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_level_button")
            ) {
                if (editorState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (editorState.editingLevelId == null) {
                            stringResource(R.string.create_publish_button)
                        } else {
                            stringResource(R.string.create_update_button)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else accentColor,
                modifier = Modifier.size(18.dp)
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accentColor,
            selectedLabelColor = Color.Black,
            selectedLeadingIconColor = Color.Black
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
    )
}
