package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GameAbyssSurface
import com.example.ui.theme.GameBorderSubtle
import com.example.ui.theme.GameEmeraldDepth
import com.example.ui.theme.GameEmeraldTop
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.GameHudGlass
import com.example.ui.theme.OnGameText

/**
 * Translucent dark-obsidian 3D game HUD panel with golden/bronze rim lighting.
 */
@Composable
fun GameHudPanel(
    modifier: Modifier = Modifier,
    accentRim: Color = GameGoldRim.copy(alpha = 0.65f),
    cornerRadius: Dp = 18.dp,
    containerBrush: Brush = Brush.verticalGradient(
        listOf(
            GameHudGlass,
            GameAbyssSurface.copy(alpha = 0.94f)
        )
    ),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerBrush)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        accentRim,
                        GameBorderSubtle.copy(alpha = 0.8f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Tactile 3D beveled game action button with an extruded lower lip that depresses when tapped.
 */
@Composable
fun GameBevelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = GameEmeraldTop,
    depthColor: Color = GameEmeraldDepth,
    contentColor: Color = Color.White,
    cornerRadius: Dp = 14.dp,
    horizontalPadding: Dp = 14.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipHeight = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "bevelPress"
    )

    val actualTop = if (enabled) topColor else topColor.copy(alpha = 0.45f)
    val actualDepth = if (enabled) depthColor else depthColor.copy(alpha = 0.45f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val lipPx = lipHeight.toPx()
                drawRoundRect(
                    color = actualDepth,
                    topLeft = Offset(0f, lipPx),
                    size = Size(size.width, size.height - lipPx),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .padding(bottom = lipHeight)
            .offset(y = pressOffset)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        actualTop.copy(alpha = 1f),
                        actualTop.copy(red = (actualTop.red * 0.86f), green = (actualTop.green * 0.86f), blue = (actualTop.blue * 0.86f))
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (enabled) 0.28f else 0.1f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Compact 3D glowing game pill / chip for presets, traversal spells, and mode tabs.
 */
@Composable
fun GamePillChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = GameGoldRim,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) activeColor else GameAbyssSurface.copy(alpha = 0.88f),
        contentColor = if (selected) Color(0xFF1A0F02) else OnGameText,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (selected) Color(0xFFFDE047) else GameBorderSubtle
        ),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Decorative golden divider line for game HUD panels.
 */
@Composable
fun GameRuneDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        GameGoldRim.copy(alpha = 0.6f),
                        Color.Transparent
                    )
                )
            )
            .padding(top = 1.dp)
    )
}
