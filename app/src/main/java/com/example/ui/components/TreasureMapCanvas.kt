package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.bst.BstLayout
import com.example.domain.bst.GhostSlot
import com.example.ui.theme.GameAbyssSurface
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.IslandCliffLit
import com.example.ui.theme.IslandCliffShade
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LagoonWaterDeep
import com.example.ui.theme.LagoonWaterLight
import com.example.ui.theme.RopeBridgeBrown
import com.example.ui.theme.RopeBridgeShadow
import com.example.ui.theme.RubyError
import com.example.ui.theme.TreasureGold
import com.example.ui.theme.TreasureGoldBright
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    worldTopInset: androidx.compose.ui.unit.Dp = 0.dp,
    worldBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val pulseScale by animateFloatAsState(
        targetValue = if (highlightedNode != null) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 350f),
        label = "islandPulse"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "worldLoop")
    val worldPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "worldPhase"
    )

    val canvasBgBrush = Brush.radialGradient(
        colors = listOf(
            LagoonWaterLight,
            Color(0xFF08283B),
            LagoonWaterDeep
        )
    )

    val isDense = layout.nodeCount > 14
    val nodeLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (isDense) 12.sp else 15.sp,
        color = Color(0xFFFFFFFF)
    )
    val badgeLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 10.sp,
        color = Color(0xFF1E1002)
    )
    val ghostLabelStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = TreasureGoldBright
    )

    Box(
        modifier = modifier
            .background(canvasBgBrush)
            .testTag("treasure_map_canvas")
    ) {
        if (layout.nodes.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = TreasureGold.copy(alpha = 0.85f),
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "3D Xazina dengizi bo‘sh",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "Pastdagi panelga son kiriting va «Qo‘shish» tugmasini bosing — birinchi orol paydo bo‘ladi!",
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
                            scale = (scale * zoom).coerceIn(0.65f, 3.2f)
                            panOffset = Offset(
                                x = (panOffset.x + pan.x).coerceIn(-size.width * 0.85f, size.width * 0.85f),
                                y = (panOffset.y + pan.y).coerceIn(-size.height * 0.75f, size.height * 0.75f)
                            )
                        }
                    }
                    .pointerInput(layout, showGhostSlots, scale, panOffset, worldTopInset, worldBottomInset) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val topPad = worldTopInset.toPx()
                            val bottomPad = worldBottomInset.toPx()
                            val playHeight = (h - topPad - bottomPad).coerceAtLeast(h * 0.35f)
                            val center = Offset(w / 2f, topPad + playHeight / 2f)
                            val worldTap = (tapOffset - center - panOffset) / scale + center

                            val baseRadius = (minOf(w, playHeight) * 0.082f).coerceIn(32f, 58f)
                            val hitRadius = baseRadius * 1.55f

                            if (showGhostSlots && onGhostSlotTapped != null) {
                                val hitGhost = layout.ghostSlots.firstOrNull { slot ->
                                    val gx = slot.xNormalized * w
                                    val gy = topPad + slot.yNormalized * playHeight
                                    hypot(worldTap.x - gx, worldTap.y - gy) <= hitRadius
                                }
                                if (hitGhost != null) {
                                    onGhostSlotTapped(hitGhost)
                                    return@detectTapGestures
                                }
                            }

                            val hitNode = layout.nodes
                                .sortedByDescending { it.yNormalized }
                                .firstOrNull { node ->
                                    val nx = node.xNormalized * w
                                    val ny = topPad + node.yNormalized * playHeight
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
                val topPad = worldTopInset.toPx()
                val bottomPad = worldBottomInset.toPx()
                val playHeight = (h - topPad - bottomPad).coerceAtLeast(h * 0.35f)
                val center = Offset(w / 2f, topPad + playHeight / 2f)

                fun toScreen(xNorm: Float, yNorm: Float): Offset {
                    val raw = Offset(xNorm * w, topPad + yNorm * playHeight)
                    return (raw - center) * scale + center + panOffset
                }

                // 1. 3D Perspective Sea Floor / Constellation Depth Lines & Waves
                drawLagoonAtmosphere(w, h, worldPhase)

                val densityScale = when {
                    layout.nodeCount > 24 -> 0.62f
                    layout.nodeCount > 14 -> 0.76f
                    else -> 1f
                }
                val baseRx = ((minOf(w, playHeight) * 0.085f).coerceIn(22.dp.toPx(), 36.dp.toPx()) * densityScale) * scale
                val baseRy = baseRx * 0.58f

                // 2. 3D Wooden & Mana Rope Bridges between islands
                for (edge in layout.edges) {
                    val from = layout.findNode(edge.fromValue) ?: continue
                    val to = layout.findNode(edge.toValue) ?: continue
                    val p1 = toScreen(from.xNormalized, from.yNormalized)
                    val p2 = toScreen(to.xNormalized, to.yNormalized)

                    val isActiveEdge = activeEdge == (edge.fromValue to edge.toValue) ||
                        (visitedNodes.contains(edge.fromValue) && visitedNodes.contains(edge.toValue))

                    draw3DRopeBridge(
                        p1 = p1,
                        p2 = p2,
                        isLit = isActiveEdge,
                        scale = scale,
                        worldPhase = worldPhase
                    )
                }

                // 3. Holographic 3D Ghost Portals (for INSERT Quests)
                if (showGhostSlots) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), worldPhase * 15f)
                    for (slot in layout.ghostSlots) {
                        val parentNode = layout.findNode(slot.parentValue) ?: continue
                        val start = toScreen(parentNode.xNormalized, parentNode.yNormalized)
                        val end = toScreen(slot.xNormalized, slot.yNormalized)

                        drawLine(
                            color = TreasureGold.copy(alpha = 0.7f),
                            start = start,
                            end = end,
                            strokeWidth = 2.5.dp.toPx(),
                            pathEffect = dashEffect
                        )

                        val portalRx = baseRx * 0.88f
                        val portalRy = baseRy * 0.88f
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    TreasureGoldBright.copy(alpha = 0.36f),
                                    TreasureGold.copy(alpha = 0.08f)
                                ),
                                center = end,
                                radius = portalRx
                            ),
                            topLeft = Offset(end.x - portalRx, end.y - portalRy),
                            size = Size(portalRx * 2f, portalRy * 2f)
                        )
                        drawOval(
                            color = TreasureGoldBright,
                            topLeft = Offset(end.x - portalRx, end.y - portalRy),
                            size = Size(portalRx * 2f, portalRy * 2f),
                            style = Stroke(width = 2.2.dp.toPx(), pathEffect = dashEffect)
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

                // 4. 3D Floating Isometric Islands sorted back-to-front (Painter's algorithm)
                val sortedNodes = layout.nodes.sortedBy { it.yNormalized }
                for (node in sortedNodes) {
                    val bobY = sin(worldPhase + node.value * 0.45f) * 2.8.dp.toPx() * scale
                    val screenPos = toScreen(node.xNormalized, node.yNormalized) + Offset(0f, bobY)

                    val isHighlighted = node.value == highlightedNode
                    val isFound = node.value == foundNode
                    val isError = node.value == errorNode
                    val isVisited = node.value in visitedNodes
                    val islandScale = if (isHighlighted) pulseScale else 1f

                    draw3DIsometricIsland(
                        center = screenPos,
                        rx = baseRx * islandScale,
                        ry = baseRy * islandScale,
                        scale = scale * islandScale,
                        value = node.value,
                        orderIndex = visitedSequence.indexOf(node.value),
                        isHighlighted = isHighlighted,
                        isFound = isFound,
                        isError = isError,
                        isVisited = isVisited,
                        worldPhase = worldPhase,
                        textMeasurer = textMeasurer,
                        nodeLabelStyle = nodeLabelStyle,
                        badgeLabelStyle = badgeLabelStyle
                    )
                }
            }
        }

        // Top-right HUD badge: island count, height & reset camera button
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = worldTopInset + 6.dp, end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (layout.nodeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GameAbyssSurface.copy(alpha = 0.85f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GameGoldRim.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${layout.nodeCount} orol · H=${layout.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TreasureGoldBright,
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
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = GameAbyssSurface.copy(alpha = 0.9f),
                        contentColor = TreasureGoldBright
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Kamerani markazlashtirish"
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLagoonAtmosphere(w: Float, h: Float, worldPhase: Float) {
    // Subtle 3D perspective depth lines converging toward the top horizon
    val perspectiveColor = Color(0xFF38BDF8).copy(alpha = 0.08f)
    val horizonY = h * 0.05f
    val vanishX = w * 0.5f
    val rays = 8
    for (i in -rays..rays) {
        val bottomX = vanishX + i * (w * 0.14f)
        drawLine(
            color = perspectiveColor,
            start = Offset(vanishX + i * (w * 0.04f), horizonY),
            end = Offset(bottomX, h),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Horizontal water perspective bands
    for (row in 1..7) {
        val t = row / 8f
        val y = h * (t * t * 0.85f + 0.12f)
        drawLine(
            color = Color(0xFF38BDF8).copy(alpha = 0.05f + t * 0.05f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Soft ambient fireflies / magical sea spores
    for (i in 0 until 14) {
        val fx = ((sin(worldPhase * 0.5f + i * 1.7f) * 0.35f + 0.5f) * w + i * 37f) % w
        val fy = ((cos(worldPhase * 0.4f + i * 2.3f) * 0.35f + 0.5f) * h + i * 53f) % h
        val alpha = 0.25f + 0.25f * sin(worldPhase * 2f + i)
        drawCircle(
            color = TreasureGoldBright.copy(alpha = alpha.coerceIn(0.08f, 0.55f)),
            radius = (1.8f + (i % 3)).dp.toPx(),
            center = Offset(fx, fy)
        )
    }
}

private fun DrawScope.draw3DRopeBridge(
    p1: Offset,
    p2: Offset,
    isLit: Boolean,
    scale: Float,
    worldPhase: Float
) {
    val sag = 12f * scale
    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f + sag)
    val bridgePath = Path().apply {
        moveTo(p1.x, p1.y)
        quadraticTo(mid.x, mid.y, p2.x, p2.y)
    }

    // Drop shadow on water
    val shadowOffset = Offset(0f, 14.dp.toPx() * scale)
    val shadowPath = Path().apply {
        moveTo(p1.x + shadowOffset.x, p1.y + shadowOffset.y)
        quadraticTo(
            mid.x + shadowOffset.x,
            mid.y + shadowOffset.y,
            p2.x + shadowOffset.x,
            p2.y + shadowOffset.y
        )
    }
    drawPath(
        path = shadowPath,
        color = Color.Black.copy(alpha = 0.32f),
        style = Stroke(width = 5.dp.toPx() * scale, cap = StrokeCap.Round)
    )

    // Magical glow halo when traversed/active
    if (isLit) {
        drawPath(
            path = bridgePath,
            color = TreasureGold.copy(alpha = 0.35f + 0.15f * sin(worldPhase * 3f)),
            style = Stroke(width = 10.dp.toPx() * scale, cap = StrokeCap.Round)
        )
    }

    // Thick wooden plank base
    drawPath(
        path = bridgePath,
        color = if (isLit) GameGoldRim else RopeBridgeShadow,
        style = Stroke(width = 6.dp.toPx() * scale, cap = StrokeCap.Round)
    )
    drawPath(
        path = bridgePath,
        color = if (isLit) TreasureGoldBright else RopeBridgeBrown,
        style = Stroke(width = 3.2.dp.toPx() * scale, cap = StrokeCap.Round)
    )

    // Cross planks / glowing stepping stones along curve
    val steps = 5
    for (i in 1 until steps) {
        val t = i / steps.toFloat()
        val inv = 1f - t
        val pt = Offset(
            x = inv * inv * p1.x + 2f * inv * t * mid.x + t * t * p2.x,
            y = inv * inv * p1.y + 2f * inv * t * mid.y + t * t * p2.y
        )
        drawCircle(
            color = if (isLit) TreasureGoldBright else Color(0xFF472C12),
            radius = 2.6.dp.toPx() * scale,
            center = pt
        )
    }
}

private fun DrawScope.draw3DIsometricIsland(
    center: Offset,
    rx: Float,
    ry: Float,
    scale: Float,
    value: Int,
    orderIndex: Int,
    isHighlighted: Boolean,
    isFound: Boolean,
    isError: Boolean,
    isVisited: Boolean,
    worldPhase: Float,
    textMeasurer: TextMeasurer,
    nodeLabelStyle: TextStyle,
    badgeLabelStyle: TextStyle
) {
    val cliffDepth = rx * 0.62f

    // 1. Water caustic shadow & animated lagoon ripple beneath the floating island
    val waterCenter = center + Offset(0f, cliffDepth + ry * 0.45f)
    val rippleExpand = 1f + 0.08f * sin(worldPhase * 2f + value)
    drawOval(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(waterCenter.x - rx * 0.92f, waterCenter.y - ry * 0.72f),
        size = Size(rx * 1.84f, ry * 1.44f)
    )
    drawOval(
        color = when {
            isError -> RubyError.copy(alpha = 0.45f)
            isFound -> TreasureGoldBright.copy(alpha = 0.55f)
            isHighlighted -> Color(0xFF38BDF8).copy(alpha = 0.5f)
            isVisited -> Color(0xFF34D399).copy(alpha = 0.4f)
            else -> Color(0xFF38BDF8).copy(alpha = 0.22f)
        },
        topLeft = Offset(waterCenter.x - rx * 1.15f * rippleExpand, waterCenter.y - ry * 0.92f * rippleExpand),
        size = Size(rx * 2.3f * rippleExpand, ry * 1.84f * rippleExpand),
        style = Stroke(width = 1.6.dp.toPx() * scale)
    )

    // 2. 3D Tapered Rocky Cliff Prism (Left lit facet + Right shaded facet)
    val leftCliff = Path().apply {
        moveTo(center.x - rx, center.y)
        lineTo(center.x, center.y + ry)
        lineTo(center.x, center.y + ry + cliffDepth * 0.85f)
        lineTo(center.x - rx * 0.52f, center.y + cliffDepth)
        close()
    }
    val rightCliff = Path().apply {
        moveTo(center.x, center.y + ry)
        lineTo(center.x + rx, center.y)
        lineTo(center.x + rx * 0.52f, center.y + cliffDepth)
        lineTo(center.x, center.y + ry + cliffDepth * 0.85f)
        close()
    }
    drawPath(path = leftCliff, color = IslandCliffLit)
    drawPath(path = rightCliff, color = IslandCliffShade)

    // Crystal rune glow line on the cliff face
    drawLine(
        color = when {
            isError -> RubyError
            isFound || isHighlighted -> TreasureGoldBright
            isVisited -> Color(0xFF34D399)
            else -> Color(0xFF38BDF8).copy(alpha = 0.45f)
        },
        start = Offset(center.x - rx * 0.3f, center.y + ry * 0.7f),
        end = Offset(center.x - rx * 0.18f, center.y + cliffDepth * 0.9f),
        strokeWidth = 2.dp.toPx() * scale,
        cap = StrokeCap.Round
    )

    // 3. Beacon Halo for Highlighted / Found / Error states
    if (isFound || isHighlighted || isError) {
        val auraColor = when {
            isError -> RubyError
            isFound -> TreasureGoldBright
            else -> Color(0xFF38BDF8)
        }
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = 0.48f), Color.Transparent),
                center = center,
                radius = rx * 1.45f
            ),
            topLeft = Offset(center.x - rx * 1.45f, center.y - ry * 1.45f),
            size = Size(rx * 2.9f, ry * 2.9f)
        )
    }

    // 4. 3D Island Top Turf / Golden Altar Platform
    val topStartColor = when {
        isError -> Color(0xFFDC2626)
        isFound -> Color(0xFFFBBF24)
        isHighlighted -> Color(0xFF0EA5E9)
        isVisited -> Color(0xFF10B981)
        else -> Color(0xFF14B8A6)
    }
    val topEndColor = when {
        isError -> Color(0xFF7F1D1D)
        isFound -> Color(0xFFB45309)
        isHighlighted -> Color(0xFF0369A1)
        isVisited -> Color(0xFF047857)
        else -> Color(0xFF0F766E)
    }
    val rimColor = when {
        isError -> Color(0xFFFCA5A5)
        isFound || isHighlighted -> TreasureGoldBright
        isVisited -> Color(0xFF6EE7B7)
        else -> Color(0xFF5EEAD4)
    }

    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(topStartColor, topEndColor),
            startY = center.y - ry,
            endY = center.y + ry
        ),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = rimColor,
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = (2.2.dp.toPx() * scale).coerceAtLeast(2f))
    )

    // 5. Miniature 3D Isometric Treasure Chest sitting near top-back of platform
    val chestW = rx * 0.54f
    val chestH = ry * 0.56f
    val chestCenter = Offset(center.x, center.y - ry * 0.36f)
    // Chest body
    drawRoundRect(
        color = Color(0xFF78350F),
        topLeft = Offset(chestCenter.x - chestW / 2f, chestCenter.y - chestH / 2f),
        size = Size(chestW, chestH),
        cornerRadius = CornerRadius(3.dp.toPx() * scale)
    )
    // Golden brass chest lid/trim
    val lidOffset = if (isFound) -chestH * 0.32f else 0f
    drawRoundRect(
        color = if (isFound) TreasureGoldBright else TreasureGold,
        topLeft = Offset(chestCenter.x - chestW / 2f, chestCenter.y - chestH / 2f + lidOffset),
        size = Size(chestW, chestH * 0.42f),
        cornerRadius = CornerRadius(3.dp.toPx() * scale)
    )
    if (isFound) {
        // Golden victory beam from open chest
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TreasureGoldBright.copy(alpha = 0.85f), Color.Transparent),
                center = chestCenter,
                radius = rx * 0.75f
            ),
            radius = rx * 0.75f,
            center = chestCenter
        )
    }

    // 6. Crisp Stone Number Medallion in front of the chest
    val textResult = textMeasurer.measure(value.toString(), nodeLabelStyle)
    val pillW = maxOf(textResult.size.width + 16.dp.toPx() * scale, rx * 0.92f)
    val pillH = textResult.size.height + 6.dp.toPx() * scale
    val pillTopLeft = Offset(center.x - pillW / 2f, center.y + ry * 0.05f)

    drawRoundRect(
        color = Color(0xFF071622).copy(alpha = 0.92f),
        topLeft = pillTopLeft,
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f)
    )
    drawRoundRect(
        color = if (isFound || isHighlighted) TreasureGoldBright else GameGoldRim.copy(alpha = 0.85f),
        topLeft = pillTopLeft,
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f),
        style = Stroke(width = 1.4.dp.toPx() * scale)
    )
    drawText(
        textLayoutResult = textResult,
        topLeft = Offset(
            center.x - textResult.size.width / 2f,
            pillTopLeft.y + (pillH - textResult.size.height) / 2f
        )
    )

    // 7. Golden Traversal Sequence Crown Badge (#1, #2, ...)
    if (orderIndex >= 0) {
        val badgeCenter = Offset(center.x + rx * 0.76f, center.y - ry * 0.72f)
        val badgeRadius = (10.5.dp.toPx() * scale).coerceAtLeast(9.dp.toPx())
        drawCircle(
            color = GameGoldRim,
            radius = badgeRadius + 1.5.dp.toPx(),
            center = badgeCenter
        )
        drawCircle(
            color = TreasureGoldBright,
            radius = badgeRadius,
            center = badgeCenter
        )
        val badgeText = textMeasurer.measure("${orderIndex + 1}", badgeLabelStyle)
        drawText(
            textLayoutResult = badgeText,
            topLeft = Offset(
                badgeCenter.x - badgeText.size.width / 2f,
                badgeCenter.y - badgeText.size.height / 2f
            )
        )
    }
}
