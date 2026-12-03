package com.voltage.messenger.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltage.messenger.model.ChatRoom
import com.voltage.messenger.ui.theme.LocalThemeConfig
import kotlin.math.roundToInt

@Composable
fun FloatingChatWindow(
    chat: ChatRoom,
    allChats: List<ChatRoom>,
    isMinimized: Boolean,
    unreadCount: Int,
    onToggleMinimize: () -> Unit,
    onExpandToMain: () -> Unit,
    onSwitchChat: (String) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val cfg = LocalThemeConfig.current
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 8.dp.toPx() }
        val topSafePx = with(density) { 36.dp.toPx() }
        val minW = with(density) { 230.dp.toPx() }
        val minH = with(density) { 290.dp.toPx() }
        val maxW = (screenW - marginPx * 2f).coerceAtLeast(minW)
        val maxH = (screenH - topSafePx - marginPx * 2f).coerceAtLeast(minH)

        var widthPx by remember { mutableFloatStateOf((screenW * 0.78f).coerceIn(minW, with(density) { 330.dp.toPx() })) }
        var heightPx by remember { mutableFloatStateOf((screenH * 0.54f).coerceIn(minH, with(density) { 460.dp.toPx() })) }
        var offsetX by remember { mutableFloatStateOf(((screenW - widthPx) * 0.5f).coerceAtLeast(marginPx)) }
        var offsetY by remember { mutableFloatStateOf((topSafePx + with(density) { 24.dp.toPx() }).coerceAtMost((screenH - heightPx - marginPx).coerceAtLeast(topSafePx))) }

        val bubbleSizePx = with(density) { 58.dp.toPx() }
        var bubbleX by remember { mutableFloatStateOf((screenW - bubbleSizePx - marginPx).coerceAtLeast(marginPx)) }
        var bubbleY by remember { mutableFloatStateOf(screenH * 0.32f) }

        var isResizingLeft by remember { mutableStateOf(false) }
        var isResizingRight by remember { mutableStateOf(false) }
        var showChatPicker by remember { mutableStateOf(false) }

        // Удерживаем окно в пределах экрана при повороте или открытии клавиатуры
        LaunchedEffect(screenW, screenH) {
            widthPx = widthPx.coerceIn(minW, maxW)
            heightPx = heightPx.coerceIn(minH, maxH)
            offsetX = offsetX.coerceIn(marginPx, (screenW - widthPx - marginPx).coerceAtLeast(marginPx))
            offsetY = offsetY.coerceIn(topSafePx, (screenH - heightPx - marginPx).coerceAtLeast(topSafePx))
            bubbleX = bubbleX.coerceIn(marginPx, (screenW - bubbleSizePx - marginPx).coerceAtLeast(marginPx))
            bubbleY = bubbleY.coerceIn(topSafePx, (screenH - bubbleSizePx - marginPx).coerceAtLeast(topSafePx))
        }

        AnimatedContent(
            targetState = isMinimized,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.8f, stiffness = 360f), initialScale = 0.82f) + fadeIn(tween(180))) togetherWith
                    (scaleOut(tween(150), targetScale = 0.82f) + fadeOut(tween(140)))
            },
            label = "magicFloatingMode"
        ) { minimized ->
            if (minimized) {
                // Свёрнутый пузырь (как мини-окно MagicOS у края экрана)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt()) }
                        .size(58.dp)
                        .pointerInput(screenW, screenH) {
                            detectDragGestures(
                                onDragEnd = {
                                    // Прилипание к ближайшему краю экрана
                                    val centerX = bubbleX + bubbleSizePx * 0.5f
                                    bubbleX = if (centerX < screenW * 0.5f) marginPx else (screenW - bubbleSizePx - marginPx).coerceAtLeast(marginPx)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                bubbleX = (bubbleX + dragAmount.x).coerceIn(marginPx, (screenW - bubbleSizePx - marginPx).coerceAtLeast(marginPx))
                                bubbleY = (bubbleY + dragAmount.y).coerceIn(topSafePx, (screenH - bubbleSizePx - marginPx).coerceAtLeast(topSafePx))
                            }
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleMinimize()
                            },
                        shape = CircleShape,
                        color = scheme.primaryContainer,
                        shadowElevation = 14.dp,
                        border = BorderStroke(1.5.dp, scheme.primary.copy(alpha = 0.65f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = chat.title.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer
                            )
                        }
                    }

                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(scheme.error),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadCount > 9) "9+" else "$unreadCount",
                                color = scheme.onError,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // Полноценное плавающее окно MagicOS
                val widthDp = with(density) { widthPx.toDp() }
                val heightDp = with(density) { heightPx.toDp() }
                val isResizing = isResizingLeft || isResizingRight

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .size(widthDp, heightDp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(26.dp),
                        color = scheme.surface,
                        shadowElevation = 22.dp,
                        border = BorderStroke(
                            width = if (isResizing) 1.8.dp else 1.dp,
                            color = if (isResizing) scheme.primary else scheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Верхняя панель MagicOS (перетаскивание + смена чата + кнопки)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(scheme.surfaceContainerHigh.copy(alpha = if (cfg.blurEnabled) 0.92f else 1f))
                                    .pointerInput(screenW, screenH, widthPx, heightPx) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            offsetX = (offsetX + dragAmount.x).coerceIn(
                                                marginPx,
                                                (screenW - widthPx - marginPx).coerceAtLeast(marginPx)
                                            )
                                            offsetY = (offsetY + dragAmount.y).coerceIn(
                                                topSafePx,
                                                (screenH - heightPx - marginPx).coerceAtLeast(topSafePx)
                                            )
                                        }
                                    }
                                    .padding(top = 6.dp, bottom = 4.dp, start = 10.dp, end = 4.dp)
                            ) {
                                // Центральная пилюля-ручка MagicOS
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .width(38.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurfaceVariant.copy(alpha = 0.45f))
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { showChatPicker = true }
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = chat.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Сменить чат",
                                                modifier = Modifier.size(18.dp),
                                                tint = scheme.onSurfaceVariant
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showChatPicker,
                                            onDismissRequest = { showChatPicker = false }
                                        ) {
                                            allChats.take(14).forEach { item ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            item.title,
                                                            fontWeight = if (item.id == chat.id) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (item.id == chat.id) scheme.primary else scheme.onSurface
                                                        )
                                                    },
                                                    onClick = {
                                                        showChatPicker = false
                                                        onSwitchChat(item.id)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleMinimize()
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Свернуть", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = onExpandToMain,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInFull, contentDescription = "На весь экран", modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(
                                        onClick = onClose,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", modifier = Modifier.size(17.dp))
                                    }
                                }
                            }

                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.35f))

                            // Контент чата в компактном масштабе
                            val compactDensity = Density(
                                density = density.density * 0.86f,
                                fontScale = density.fontScale
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                CompositionLocalProvider(LocalDensity provides compactDensity) {
                                    content()
                                }
                            }
                        }
                    }

                    // Уголок ресайза снизу-слева (стиль MagicOS)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(34.dp)
                            .pointerInput(screenW, screenH) {
                                detectDragGestures(
                                    onDragStart = {
                                        isResizingLeft = true
                                        if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = { isResizingLeft = false },
                                    onDragCancel = { isResizingLeft = false }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val rightEdge = offsetX + widthPx
                                    val nextW = (widthPx - dragAmount.x).coerceIn(minW, (rightEdge - marginPx).coerceAtLeast(minW))
                                    offsetX = rightEdge - nextW
                                    widthPx = nextW
                                    heightPx = (heightPx + dragAmount.y).coerceIn(minH, (screenH - offsetY - marginPx).coerceAtLeast(minH))
                                }
                            }
                    ) {
                        val arcColor = if (isResizingLeft) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f)
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            drawArc(
                                color = arcColor,
                                startAngle = 90f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, size.height),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Уголок ресайза снизу-справа (стиль MagicOS)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(34.dp)
                            .pointerInput(screenW, screenH) {
                                detectDragGestures(
                                    onDragStart = {
                                        isResizingRight = true
                                        if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = { isResizingRight = false },
                                    onDragCancel = { isResizingRight = false }
                                ) { change, dragAmount ->
                                    change.consume()
                                    widthPx = (widthPx + dragAmount.x).coerceIn(minW, (screenW - offsetX - marginPx).coerceAtLeast(minW))
                                    heightPx = (heightPx + dragAmount.y).coerceIn(minH, (screenH - offsetY - marginPx).coerceAtLeast(minH))
                                }
                            }
                    ) {
                        val arcColor = if (isResizingRight) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f)
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            drawArc(
                                color = arcColor,
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, size.height),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
        }
    }
}
