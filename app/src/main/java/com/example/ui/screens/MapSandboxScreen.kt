package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.bst.TraversalOrder
import com.example.ui.components.GameBevelButton
import com.example.ui.components.GameHudPanel
import com.example.ui.components.GamePillChip
import com.example.ui.components.TreasureMapCanvas
import com.example.ui.theme.GameAbyssDeep
import com.example.ui.theme.GameAbyssSurface
import com.example.ui.theme.GameAmberTop
import com.example.ui.theme.GameBorderSubtle
import com.example.ui.theme.GameEmeraldDepth
import com.example.ui.theme.GameEmeraldTop
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.GameSapphireDepth
import com.example.ui.theme.GameSapphireTop
import com.example.ui.theme.OnGameText
import com.example.ui.theme.TreasureGoldBright
import com.example.ui.viewmodel.SandboxUiState
import com.example.ui.viewmodel.TreePreset

@Composable
fun MapSandboxScreen(
    state: SandboxUiState,
    hapticsEnabled: Boolean,
    isAuthenticated: Boolean,
    onInputChanged: (String) -> Unit,
    onInsertClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTraversalClick: (TraversalOrder) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStepForward: () -> Unit,
    onStepBackward: () -> Unit,
    onIslandTapped: (Int) -> Unit,
    onDismissInspector: () -> Unit,
    onLoadPreset: (TreePreset) -> Unit,
    onRandomTree: (Int) -> Unit,
    onAddManyNodes: () -> Unit,
    onClearTree: () -> Unit,
    onSaveTree: (String) -> Unit,
    onClearSaveFeedback: () -> Unit,
    onOpenAiPage: () -> Unit,
    onNavigateProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("") }

    fun pulseHaptic() {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // FULL-BLEED 3D GAME ARENA BACKGROUND
        TreasureMapCanvas(
            layout = state.layout,
            highlightedNode = state.highlightedNode,
            visitedNodes = state.visitedNodes,
            visitedSequence = state.visitedSequence,
            foundNode = state.foundNode,
            errorNode = state.errorFlashNode,
            activeEdge = state.activeEdge,
            showGhostSlots = false,
            onNodeTapped = { value ->
                pulseHaptic()
                onIslandTapped(value)
            },
            worldTopInset = 178.dp,
            worldBottomInset = 104.dp,
            modifier = Modifier.fillMaxSize()
        )

        // TOP FLOATING GAME HUD (Presets + Large Tree Controls + Traversal + Narrator)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Quick Map Presets & Dense Tree Generators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TreePreset.entries.forEach { preset ->
                    GamePillChip(
                        selected = false,
                        onClick = {
                            pulseHaptic()
                            onLoadPreset(preset)
                        }
                    ) {
                        Text(preset.labelUz, style = MaterialTheme.typography.labelLarge)
                    }
                }
                GamePillChip(
                    selected = false,
                    onClick = {
                        pulseHaptic()
                        onAddManyNodes()
                    },
                    modifier = Modifier.testTag("add_many_nodes_button")
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = TreasureGoldBright, modifier = Modifier.size(18.dp))
                    Text("+5 Orol", style = MaterialTheme.typography.labelLarge)
                }
                GamePillChip(
                    selected = false,
                    onClick = {
                        pulseHaptic()
                        onRandomTree(18)
                    },
                    modifier = Modifier.testTag("random_dense_tree_button")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = TreasureGoldBright, modifier = Modifier.size(18.dp))
                    Text("Tasodifiy (18)", style = MaterialTheme.typography.labelLarge)
                }
                GamePillChip(
                    selected = false,
                    onClick = {
                        pulseHaptic()
                        onClearTree()
                    }
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Tozalash", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Traversal Spells + Save + Stage Lessons & Ustoz
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TraversalOrder.entries.forEach { order ->
                    val selected = state.activeTraversalOrder == order
                    val tag = when (order) {
                        TraversalOrder.INORDER -> "inorder_button"
                        TraversalOrder.PREORDER -> "preorder_button"
                        TraversalOrder.POSTORDER -> "postorder_button"
                    }
                    GamePillChip(
                        selected = selected,
                        activeColor = GameAmberTop,
                        onClick = {
                            pulseHaptic()
                            onTraversalClick(order)
                        },
                        modifier = Modifier.testTag(tag)
                    ) {
                        Text(
                            text = order.labelUz,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                GamePillChip(
                    selected = false,
                    onClick = {
                        if (isAuthenticated) {
                            saveTitle = "Mening Orollarim (${state.layout.nodeCount})"
                            showSaveDialog = true
                        } else {
                            onSaveTree("")
                        }
                    },
                    modifier = Modifier.testTag("save_map_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = TreasureGoldBright, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.btn_save_map), style = MaterialTheme.typography.labelLarge)
                }

                GamePillChip(
                    selected = false,
                    onClick = onOpenAiPage,
                    modifier = Modifier.testTag("open_ai_guardian_button")
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = TreasureGoldBright, modifier = Modifier.size(18.dp))
                    Text("Bosqichlar va Ustoz", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Live Narrator & Step-by-Step Playback HUD
            GameHudPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnGameText,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_message_text")
                    )
                    if (state.activeSteps.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                pulseHaptic()
                                onStepBackward()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.NavigateBefore,
                                contentDescription = "Oldingi bosqich",
                                tint = TreasureGoldBright
                            )
                        }
                        IconButton(
                            onClick = {
                                pulseHaptic()
                                onTogglePlayPause()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pauza" else "Ijro",
                                tint = TreasureGoldBright
                            )
                        }
                        IconButton(
                            onClick = {
                                pulseHaptic()
                                onStepForward()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = "Keyingi bosqich",
                                tint = TreasureGoldBright
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.saveFeedback != null) {
                GameHudPanel(
                    accentRim = MaterialTheme.colorScheme.primary,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.saveFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGameText,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isAuthenticated) {
                            TextButton(onClick = onNavigateProfile) {
                                Text("Kirish", color = TreasureGoldBright)
                            }
                        }
                        IconButton(onClick = onClearSaveFeedback, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = OnGameText)
                        }
                    }
                }
            }
        }

        // BOTTOM FLOATING 3D GAME COMMAND CONSOLE
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val selected = state.selectedNode
            if (selected != null) {
                GameHudPanel(
                    accentRim = TreasureGoldBright,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Orol #${selected.value} · Qavat ${selected.depth}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TreasureGoldBright
                            )
                            Text(
                                text = "Ota: ${selected.parentValue ?: "Ildiz"} · Chap: ${selected.leftValue ?: "bo‘sh"} · O‘ng: ${selected.rightValue ?: "bo‘sh"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismissInspector, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = OnGameText)
                        }
                    }
                }
            }

            if (state.visitedSequence.isNotEmpty()) {
                GameHudPanel(
                    accentRim = GameGoldRim,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("traversal_result_strip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${state.activeTraversalOrder?.labelUz ?: "Yo‘l"}:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TreasureGoldBright
                        )
                        Text(
                            text = state.visitedSequence.joinToString(" → "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            GameHudPanel(
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.inputText,
                            onValueChange = onInputChanged,
                            placeholder = { Text(stringResource(R.string.input_node_hint)) },
                            isError = state.inputError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    pulseHaptic()
                                    onInsertClick()
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = GameAbyssDeep.copy(alpha = 0.85f),
                                unfocusedContainerColor = GameAbyssDeep.copy(alpha = 0.7f),
                                focusedBorderColor = TreasureGoldBright,
                                unfocusedBorderColor = GameBorderSubtle,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("node_value_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        GameBevelButton(
                            onClick = {
                                pulseHaptic()
                                onInsertClick()
                            },
                            topColor = GameEmeraldTop,
                            depthColor = GameEmeraldDepth,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("insert_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_insert), style = MaterialTheme.typography.labelLarge)
                        }

                        GameBevelButton(
                            onClick = {
                                pulseHaptic()
                                onSearchClick()
                            },
                            topColor = GameSapphireTop,
                            depthColor = GameSapphireDepth,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_search), style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (state.inputError != null) {
                        Text(
                            text = state.inputError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = GameAbyssSurface,
            titleContentColor = TreasureGoldBright,
            title = { Text("Xaritani Xazinaga saqlash") },
            text = {
                OutlinedTextField(
                    value = saveTitle,
                    onValueChange = { saveTitle = it.take(60) },
                    label = { Text("Xarita nomi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (saveTitle.isNotBlank()) {
                            onSaveTree(saveTitle)
                            showSaveDialog = false
                        }
                    }
                ) {
                    Text("Saqlash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Bekor qilish")
                }
            }
        )
    }
}
