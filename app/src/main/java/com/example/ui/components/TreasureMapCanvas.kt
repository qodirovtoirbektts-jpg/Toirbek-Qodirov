package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.bst.BstLayout
import com.example.domain.bst.GhostSlot
import com.example.ui.theme.IslandStoneRim
import com.example.ui.theme.IslandStoneTop
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LagoonNightDeep
import com.example.ui.theme.LagoonNightLight
import com.example.ui.theme.LagoonWaterDeep
import com.example.ui.theme.LagoonWaterLight
import com.example.ui.theme.RopeBridgeBrown
import com.example.ui.theme.RubyError
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldBright
import kotlin.math.hypot

@Composable
fun TreasureMapCanvas(
    layout: BstLayout,
    highlightedNode: Int?,
    visitedNodes: Set<Int>,
    visitedSequence: List<Int>,
    foundNode: Int?,
    errorNode: Int?,
    activeEdge: Pair<Int, Int>?,
    showGhostSlots: Boolean,
    onNodeTapped: (Int) -> Unit,
    onGhostSlotTapped: ((GhostSlot) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val textMeasurer = rememberTextMeasurer()

    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val pulseScale by animateFloatAsState(
        targetValue = if (highlightedNode != null) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 350f),
        label = "nodePulse"
    )

    val waterBrush = if (darkTheme) {
        Brush.verticalGradient(listOf(LagoonNightLight, LagoonNightDeep))
    } else {
        Brush.verticalGradient(listOf(LagoonWaterLight, LagoonWaterDeep))
    }

    val nodeLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = Color.White
    )
    val badgeLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        color = Color(0xFF1C1917)
    )
    val ghostLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        color = if (darkTheme) TreasureGoldBright else Color(0xFF78350F)
    )

    Box(
        modifier = modifier
            .background(waterBrush)
            .testTag("treasure_map_canvas")
    ) {
        if (layout.nodes.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountTree,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Xarita hozircha bo‘sh",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pastdan son kiriting va «Qo‘shish» tugmasini bosing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(layout) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.7f, 2.4f)
                            panOffset = Offset(
                                x = (panOffset.x + pan.x).coerceIn(-size.width * 0.6f, size.width * 0.6f),
                                y = (panOffset.y + pan.y).coerceIn(-size.height * 0.5f, size.height * 0.5f)
                            )
                        }
                    }
                    .pointerInput(layout, showGhostSlots, scale, panOffset) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val center = Offset(w / 2f, h / 2f)
                            val worldTap = (tapOffset - center - panOffset) / scale + center

                            val baseRadius = (minOf(w, h) * 0.062f).coerceIn(32f, 54f)
                            val hitRadius = baseRadius * 1.45f

                            if (showGhostSlots && onGhostSlotTapped != null) {
                                val hitGhost = layout.ghostSlots.firstOrNull { slot ->
                                    val gx = slot.xNormalized * w
                                    val gy = slot.yNormalized * h
                                    hypot(worldTap.x - gx, worldTap.y - gy) <= hitRadius
                                }
                                if (hitGhost != null) {
                                    onGhostSlotTapped(hitGhost)
                                    return@detectTapGestures
                                }
                            }

                            val hitNode = layout.nodes.firstOrNull { node ->
                                val nx = node.xNormalized * w
                                val ny = node.yNormalized * h
                                hypot(worldTap.x - nx, worldTap.y - ny) <= hitRadius
                            }
                            if (hitNode != null) {
                                onNodeTapped(hitNode.value)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                fun toScreen(xNorm: Float, yNorm: Float): Offset {
                    val raw = Offset(xNorm * w, yNorm * h)
                    return (raw - center) * scale + center + panOffset
                }

                // Subtle map wave rings
                val ringColor = if (darkTheme) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.30f)
                for (r in 1..4) {
                    drawCircle(
                        color = ringColor,
                        radius = minOf(w, h) * (0.18f * r),
                        center = center + panOffset * 0.35f,
                        style = Stroke(width = 2f)
                    )
                }

                val baseRadius = (minOf(w, h) * 0.056f).coerceIn(22.dp.toPx(), 34.dp.toPx()) * scale

                // Draw Ghost Slots for INSERT quest
                if (showGhostSlots) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    for (slot in layout.ghostSlots) {
                        val parentNode = layout.findNode(slot.parentValue) ?: continue
                        val start = toScreen(parentNode.xNormalized, parentNode.yNormalized)
                        val end = toScreen(slot.xNormalized, slot.yNormalized)

                        drawLine(
                            color = TreasureGold.copy(alpha = 0.55f),
                            start = start,
                            end = end,
                            strokeWidth = 3.dp.toPx(),
                            pathEffect = dashEffect
                        )

                        val slotRadius = baseRadius * 0.82f
                        drawCircle(
                            color = TreasureGold.copy(alpha = 0.22f),
                            radius = slotRadius,
                            center = end
                        )
                        drawCircle(
                            color = TreasureGold,
                            radius = slotRadius,
                            center = end,
                            style = Stroke(width = 2.5.dp.toPx(), pathEffect = dashEffect)
                        )
                        val plusLayout = textMeasurer.measure("+", ghostLabelStyle)
                        drawText(
                            textLayoutResult = plusLayout,
                            topLeft = Offset(
                                end.x - plusLayout.size.width / 2f,
                                end.y - plusLayout.size.height / 2f
                            )
                        )
                    }
                }

                // Draw Rope Bridges (edges)
                for (edge in layout.edges) {
                    val from = layout.findNode(edge.fromValue) ?: continue
                    val to = layout.findNode(edge.toValue) ?: continue
                    val p1 = toScreen(from.xNormalized, from.yNormalized)
                    val p2 = toScreen(to.xNormalized, to.yNormalized)

                    val isActiveEdge = activeEdge == (edge.fromValue to edge.toValue) ||
                        (visitedNodes.contains(edge.fromValue) && visitedNodes.contains(edge.toValue))

                    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f + 12f * scale)
                    val path = Path().apply {
                        moveTo(p1.x, p1.y)
                        quadraticTo(mid.x, mid.y, p2.x, p2.y)
                    }

                    // Bridge shadow
                    drawPath(
                        path = path,
                        color = Color.Black.copy(alpha = 0.14f),
                        style = Stroke(width = (7.dp.toPx() * scale), cap = StrokeCap.Round)
                    )
                    // Bridge wood / golden trail
                    drawPath(
                        path = path,
                        color = if (isActiveEdge) TreasureGold else RopeBridgeBrown,
                        style = Stroke(width = (4.5.dp.toPx() * scale), cap = StrokeCap.Round)
                    )
                    if (isActiveEdge) {
                        drawPath(
                            path = path,
                            color = TreasureGoldBright.copy(alpha = 0.7f),
                            style = Stroke(
                                width = (2.dp.toPx() * scale),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                }

                // Draw Stone Islands & Golden Medallions (nodes)
                for (node in layout.nodes) {
                    val centerPos = toScreen(node.xNormalized, node.yNormalized)
                    val isHighlighted = node.value == highlightedNode
                    val isFound = node.value == foundNode
                    val isError = node.value == errorNode
                    val isVisited = node.value in visitedNodes
                    val radius = if (isHighlighted) baseRadius * pulseScale else baseRadius

                    // Outer halo for active / found / error
                    when {
                        isError -> drawCircle(
                            color = RubyError.copy(alpha = 0.35f),
                            radius = radius * 1.35f,
                            center = centerPos
                        )
                        isFound -> drawCircle(
                            color = TreasureGoldBright.copy(alpha = 0.45f),
                            radius = radius * 1.4f,
                            center = centerPos
                        )
                        isHighlighted -> drawCircle(
                            color = TreasureGold.copy(alpha = 0.35f),
                            radius = radius * 1.3f,
                            center = centerPos
                        )
                    }

                    // Water shadow under island
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.22f),
                        radius = radius * 1.03f,
                        center = centerPos + Offset(0f, 4.dp.toPx())
                    )

                    val fillColor = when {
                        isError -> RubyError
                        isFound -> Color(0xFFD97706)
                        isHighlighted -> Color(0xFF0F766E)
                        isVisited -> Color(0xFF15803D)
                        else -> IslandStoneTop
                    }

                    val rimColor = when {
                        isFound || isHighlighted -> TreasureGoldBright
                        isVisited -> TreasureGold
                        else -> IslandStoneRim
                    }

                    // Stone island body
                    drawCircle(
                        color = fillColor,
                        radius = radius,
                        center = centerPos
                    )
                    // Golden / stone rim
                    drawCircle(
                        color = rimColor,
                        radius = radius,
                        center = centerPos,
                        style = Stroke(width = (3.dp.toPx() * scale).coerceAtLeast(2f))
                    )

                    val textResult = textMeasurer.measure(node.value.toString(), nodeLabelStyle)
                    drawText(
                        textLayoutResult = textResult,
                        topLeft = Offset(
                            centerPos.x - textResult.size.width / 2f,
                            centerPos.y - textResult.size.height / 2f
                        )
                    )

                    // Order badge (#1, #2...) during traversal or quest sequence
                    val orderIdx = visitedSequence.indexOf(node.value)
                    if (orderIdx >= 0) {
                        val badgeCenter = Offset(centerPos.x + radius * 0.72f, centerPos.y - radius * 0.72f)
                        val badgeRadius = (11.dp.toPx() * scale).coerceAtLeast(10.dp.toPx())
                        drawCircle(
                            color = TreasureGoldBright,
                            radius = badgeRadius,
                            center = badgeCenter
                        )
                        val badgeText = textMeasurer.measure("${orderIdx + 1}", badgeLabelStyle)
                        drawText(
                            textLayoutResult = badgeText,
                            topLeft = Offset(
                                badgeCenter.x - badgeText.size.width / 2f,
                                badgeCenter.y - badgeText.size.height / 2f
                            )
                        )
                    }
                }
            }
        }

        // Top-right reset zoom button + node count badge
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (layout.nodeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    tonalElevation = 2.dp
                ) {
                    Text(
                        text = "${layout.nodeCount} orol · H=${layout.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (scale != 1f || panOffset != Offset.Zero) {
                FilledTonalIconButton(
                    onClick = {
                        scale = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Xaritani markazlashtirish"
                    )
                }
            }
        }
    }
}
