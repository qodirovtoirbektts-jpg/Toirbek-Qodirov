package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiExplanationState
import com.example.domain.bst.BstEngine
import com.example.domain.bst.BstLessonsCatalog
import com.example.domain.bst.BstNode
import com.example.domain.bst.LessonStage
import com.example.ui.components.GameBevelButton
import com.example.ui.components.GameHudPanel
import com.example.ui.components.GamePillChip
import com.example.ui.theme.GameAbyssDeep
import com.example.ui.theme.GameAbyssMid
import com.example.ui.theme.GameAmberDepth
import com.example.ui.theme.GameAmberTop
import com.example.ui.theme.GameBorderSubtle
import com.example.ui.theme.GameEmeraldDepth
import com.example.ui.theme.GameEmeraldTop
import com.example.ui.theme.GameSurfaceVariant
import com.example.ui.theme.OnGameText
import com.example.ui.theme.RubyError
import com.example.ui.theme.TreasureGoldBright

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiGuardianPage(
    currentRoot: BstNode?,
    aiState: AiExplanationState,
    onAskQuestion: (String) -> Unit,
    onRunLessonStage: (LessonStage) -> Unit,
    modifier: Modifier = Modifier
) {
    var questionText by remember { mutableStateOf("") }
    var selectedStageIndex by remember { mutableIntStateOf(0) }

    val stages = BstLessonsCatalog.stages
    val activeStage = stages[selectedStageIndex.coerceIn(0, stages.lastIndex)]
    val analytics = remember(currentRoot) { BstEngine.analyze(currentRoot) }

    val quickPrompts = listOf(
        "Joriy daraxtni bosqichma-bosqich tushuntir",
        "Inorder, Preorder, Postorder farqi",
        "Daraxtim muvozanatlimi?",
        "Qidirish tezligi qancha?"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GameAbyssMid, GameAbyssDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 880.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Bosqichma-bosqich Darslik (1-bosqich .. 6-bosqich)
            GameHudPanel(
                accentRim = TreasureGoldBright,
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = TreasureGoldBright,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Bosqichma-bosqich Qo‘llanma",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TreasureGoldBright
                            )
                            Text(
                                text = "1-bosqichdan 6-bosqichgacha chuqur misollar va jonli sinov",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Stage Chips Row: 1-bosqich, 2-bosqich, ...
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stages.forEachIndexed { idx, stage ->
                            GamePillChip(
                                selected = idx == selectedStageIndex,
                                activeColor = GameAmberTop,
                                onClick = { selectedStageIndex = idx },
                                modifier = Modifier.testTag("lesson_stage_${idx + 1}")
                            ) {
                                Text(
                                    text = stage.stageBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Active Stage Card Content
                    Surface(
                        color = GameSurfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeStage.stageBadge}: ${activeStage.title}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = activeStage.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TreasureGoldBright
                            )
                            Surface(
                                color = GameAbyssDeep,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = activeStage.formulaTag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            activeStage.steps.forEach { stepItem ->
                                Surface(
                                    color = GameAbyssDeep.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${stepItem.stageLabel} — ${stepItem.title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TreasureGoldBright
                                        )
                                        Text(
                                            text = stepItem.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OnGameText
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Muhim xulosa: ${activeStage.takeaway}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            GameBevelButton(
                                onClick = { onRunLessonStage(activeStage) },
                                topColor = GameEmeraldTop,
                                depthColor = GameEmeraldDepth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("run_lesson_demo_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${activeStage.stageBadge} misolini 3D Xaritada ko‘rish",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. Instant Real-Time BST Snapshot (0ms latency)
            GameHudPanel(
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = TreasureGoldBright)
                        Text(
                            text = "Joriy Xarita Tahlili (Tezkor)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Orollar: ${analytics.nodeCount} · Balandlik: ${analytics.height} · Barglar: ${analytics.leafCount} · Holat: ${if (analytics.isBalanced) "Muvozanatli" else "Muvozanatsiz"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TreasureGoldBright
                    )
                    if (analytics.nodeCount > 0) {
                        Text(
                            text = "Eng kichik: ${analytics.minValue} · Eng katta: ${analytics.maxValue}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGameText
                        )
                        Text(
                            text = "Inorder: ${analytics.inorder.joinToString(" → ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Preorder: ${analytics.preorder.joinToString(" → ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Postorder: ${analytics.postorder.joinToString(" → ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Tezkor Ustoz Savol-Javob Konsoli
            GameHudPanel(
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Donishmand Ustoz",
                                style = MaterialTheme.typography.titleLarge,
                                color = TreasureGoldBright
                            )
                            Text(
                                text = "O‘z xaritangiz bo‘yicha istalgan savolga tezkor javob oling",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            GamePillChip(
                                selected = false,
                                onClick = { onAskQuestion(prompt) }
                            ) {
                                Text(prompt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = questionText,
                            onValueChange = { questionText = it },
                            placeholder = { Text("Ustozga savol yozing...") },
                            singleLine = true,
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
                                .testTag("ai_question_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        GameBevelButton(
                            onClick = {
                                val trimmed = questionText.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAskQuestion(trimmed)
                                    questionText = ""
                                }
                            },
                            topColor = GameAmberTop,
                            depthColor = GameAmberDepth,
                            contentColor = Color(0xFF1F1202),
                            modifier = Modifier.testTag("ai_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Savol yuborish"
                            )
                        }
                    }

                    Surface(
                        color = GameAbyssDeep.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            when (aiState) {
                                AiExplanationState.Idle -> {
                                    Text(
                                        text = "Tayyor savollardan birini bosing yoki o‘z savolingizni yuboring — javob shu yerda darhol ko‘rinadi.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AiExplanationState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = TreasureGoldBright,
                                            strokeWidth = 2.5.dp
                                        )
                                        Text(
                                            "Ustoz javob tayyorlamoqda...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OnGameText
                                        )
                                    }
                                }
                                is AiExplanationState.Streaming -> {
                                    Text(
                                        text = aiState.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = OnGameText
                                    )
                                }
                                is AiExplanationState.Success -> {
                                    Text(
                                        text = aiState.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = OnGameText
                                    )
                                }
                                is AiExplanationState.Error -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = RubyError
                                        )
                                        Text(
                                            text = aiState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RubyError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
