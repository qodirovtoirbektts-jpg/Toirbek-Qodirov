package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.QuestProgress
import com.example.domain.quest.QuestDefinition
import com.example.domain.quest.QuestMode
import com.example.ui.components.GameBevelButton
import com.example.ui.components.GameHudPanel
import com.example.ui.components.TreasureMapCanvas
import com.example.ui.theme.GameAbyssDeep
import com.example.ui.theme.GameAbyssMid
import com.example.ui.theme.GameAmberDepth
import com.example.ui.theme.GameAmberTop
import com.example.ui.theme.GameEmeraldDepth
import com.example.ui.theme.GameEmeraldTop
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.GameStoneDepth
import com.example.ui.theme.GameStoneTop
import com.example.ui.theme.GameSurfaceVariant
import com.example.ui.theme.OnGameText
import com.example.ui.theme.RubyError
import com.example.ui.theme.TreasureGoldBright
import com.example.ui.viewmodel.ActiveQuestState
import com.example.ui.viewmodel.DataState

@Composable
fun QuestsScreen(
    quests: List<QuestDefinition>,
    questProgressState: DataState<List<QuestProgress>>,
    activeQuest: ActiveQuestState?,
    isGeneratingAiQuest: Boolean,
    questGenError: String?,
    hapticsEnabled: Boolean,
    onStartQuest: (QuestDefinition) -> Unit,
    onExitQuest: () -> Unit,
    onToggleHint: () -> Unit,
    onQuestIslandTapped: (Int) -> Unit,
    onQuestGhostSlotTapped: (Int, Boolean) -> Unit,
    onGenerateAiQuest: () -> Unit,
    onClearQuestGenError: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeQuest != null) {
        BackHandler { onExitQuest() }
        ActiveQuestArena(
            state = activeQuest,
            hapticsEnabled = hapticsEnabled,
            onExit = onExitQuest,
            onRetry = { onStartQuest(activeQuest.quest) },
            onToggleHint = onToggleHint,
            onIslandTapped = onQuestIslandTapped,
            onGhostSlotTapped = onQuestGhostSlotTapped,
            modifier = modifier
        )
        return
    }

    val progressByQuestId = when (questProgressState) {
        is DataState.Success -> questProgressState.data.associateBy { it.questId }
        else -> emptyMap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GameAbyssMid, GameAbyssDeep)))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GameHudPanel(
                    accentRim = TreasureGoldBright,
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_treasure_hero_1797253783117),
                                contentDescription = "Xazina Labirinti sarguzashti",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, GameAbyssDeep.copy(alpha = 0.92f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "10 Bosqichli Sarguzashtlar",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TreasureGoldBright
                                )
                                Text(
                                    text = "1-bosqichdan 10-bosqichgacha xazina orollarini bosib o‘ting",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnGameText
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameBevelButton(
                                onClick = onGenerateAiQuest,
                                enabled = !isGeneratingAiQuest,
                                topColor = GameAmberTop,
                                depthColor = GameAmberDepth,
                                contentColor = Color(0xFF1F1202),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_ai_quest_button")
                            ) {
                                if (isGeneratingAiQuest) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color(0xFF1F1202),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Yangi topshiriq tayyorlanmoqda...", style = MaterialTheme.typography.titleMedium)
                                } else {
                                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Yangi Sarguzasht Tuzish", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (questGenError != null) {
                                GameHudPanel(
                                    accentRim = RubyError,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = questGenError,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GameBevelButton(
                                            onClick = onClearQuestGenError,
                                            topColor = GameStoneTop,
                                            depthColor = GameStoneDepth
                                        ) {
                                            Text("Yopish")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(quests, key = { it.id }) { quest ->
                val progress = progressByQuestId[quest.id]
                val stars = (progress?.stars ?: 0L).toInt()
                QuestMissionCard(
                    quest = quest,
                    earnedStars = stars,
                    onClick = { onStartQuest(quest) }
                )
            }
        }
    }
}

@Composable
private fun QuestMissionCard(
    quest: QuestDefinition,
    earnedStars: Int,
    onClick: () -> Unit
) {
    GameHudPanel(
        accentRim = if (quest.isAiGenerated) TreasureGoldBright else GameGoldRim.copy(alpha = 0.55f),
        cornerRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("quest_card_${quest.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (quest.isAiGenerated) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = quest.difficultyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (quest.isAiGenerated) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = GameSurfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = quest.mode.labelUz,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = if (idx < earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (idx < earnedStars) TreasureGoldBright else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Text(
                text = quest.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Text(
                text = quest.story,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+${quest.xpReward} XP · ${quest.initialValues.size} orol",
                    style = MaterialTheme.typography.titleMedium,
                    color = TreasureGoldBright,
                    fontWeight = FontWeight.Bold
                )
                GameBevelButton(
                    onClick = onClick,
                    topColor = GameEmeraldTop,
                    depthColor = GameEmeraldDepth
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("O‘ynash", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ActiveQuestArena(
    state: ActiveQuestState,
    hapticsEnabled: Boolean,
    onExit: () -> Unit,
    onRetry: () -> Unit,
    onToggleHint: () -> Unit,
    onIslandTapped: (Int) -> Unit,
    onGhostSlotTapped: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxSize()) {
        TreasureMapCanvas(
            layout = state.layout,
            highlightedNode = state.highlightedNode,
            visitedNodes = state.completedNodes.toSet(),
            visitedSequence = state.completedNodes,
            foundNode = if (state.isCompleted) state.highlightedNode else null,
            errorNode = state.wrongTapNode,
            activeEdge = null,
            showGhostSlots = state.quest.mode == QuestMode.INSERT && !state.isCompleted && !state.isFailed,
            onNodeTapped = { value ->
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onIslandTapped(value)
            },
            onGhostSlotTapped = { slot ->
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onGhostSlotTapped(slot.parentValue, slot.isLeft)
            },
            worldTopInset = 116.dp,
            worldBottomInset = 24.dp,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameHudPanel(
                accentRim = TreasureGoldBright,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onExit,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("quest_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga", tint = Color.White)
                            }
                            Column {
                                Text(
                                    text = state.quest.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TreasureGoldBright
                                )
                                Text(
                                    text = state.quest.mode.labelUz,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = if (idx < state.heartsRemaining) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (idx < state.heartsRemaining) RubyError else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onToggleHint,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = "Maslahat",
                                    tint = TreasureGoldBright
                                )
                            }
                        }
                    }

                    Text(
                        text = state.feedbackMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.isFailed) MaterialTheme.colorScheme.onErrorContainer else OnGameText,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    AnimatedVisibility(visible = state.showHint) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Maslahat: ${state.quest.hint}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.isCompleted || state.isFailed) {
            GameHudPanel(
                accentRim = if (state.isCompleted) TreasureGoldBright else RubyError,
                cornerRadius = 20.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.isCompleted) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = if (idx < state.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    tint = TreasureGoldBright,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Text(
                            text = "G‘alaba! +${state.quest.xpReward} XP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TreasureGoldBright
                        )
                    } else {
                        Text(
                            text = "Jonlar tugadi!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RubyError
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameBevelButton(
                            onClick = onExit,
                            topColor = GameStoneTop,
                            depthColor = GameStoneDepth,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Xaritaga qaytish", style = MaterialTheme.typography.labelLarge)
                        }
                        GameBevelButton(
                            onClick = onRetry,
                            topColor = GameEmeraldTop,
                            depthColor = GameEmeraldDepth,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Qayta o‘ynash", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
