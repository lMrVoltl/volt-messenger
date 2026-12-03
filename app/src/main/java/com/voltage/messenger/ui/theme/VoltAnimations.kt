package com.voltage.messenger.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Каскадное появление снизу вверх: нижний блок (indexFromBottom = 0) выезжает первым,
 * за ним блок чуть выше (1), затем (2) и т.д.
 */
@Composable
fun BottomUpCascadeItem(
    indexFromBottom: Int,
    modifier: Modifier = Modifier,
    stepDelayMs: Long = 48L,
    travelPx: Float = 64f,
    animKey: Any = Unit,
    content: @Composable () -> Unit
) {
    val cfg = LocalThemeConfig.current
    val progress = remember(animKey) { Animatable(0f) }

    LaunchedEffect(animKey) {
        val cappedIdx = indexFromBottom.coerceIn(0, 10)
        val waitMs = (cappedIdx * stepDelayMs * cfg.animationSpeed).toLong().coerceIn(0L, 650L)
        if (waitMs > 0L) delay(waitMs)
        val stiffness = (260f / cfg.animationSpeed).coerceIn(130f, 460f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = stiffness)
        )
    }

    val p = progress.value
    Box(
        modifier = modifier.graphicsLayer {
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * travelPx
            val sc = 0.94f + 0.06f * p
            scaleX = sc
            scaleY = sc
        }
    ) {
        content()
    }
}

/**
 * Волна в стиле AirDrop сверху вниз при входящем звонке или приглашении на стрим.
 */
@Composable
fun TopDownIncomingWaveOverlay(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val cfg = LocalThemeConfig.current
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val wave = remember { Animatable(1f) }

    LaunchedEffect(triggerKey) {
        if (triggerKey != null && cfg.airdropEffectEnabled) {
            if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            wave.snapTo(0f)
            launch {
                delay((180 * cfg.animationSpeed).toLong().coerceIn(110L, 300L))
                if (cfg.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            wave.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (1150 * cfg.animationSpeed).toInt().coerceIn(720, 1700),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    if (wave.value < 0.999f && cfg.airdropEffectEnabled) {
        val p = wave.value
        val primary = scheme.primary
        val tertiary = scheme.tertiary

        Canvas(modifier = modifier.fillMaxSize()) {
            val origin = Offset(size.width * 0.5f, 0f)
            val maxR = size.height * 1.42f
            val r1 = maxR * p
            val r2 = maxR * (p - 0.12f).coerceAtLeast(0f)
            val r3 = maxR * (p - 0.24f).coerceAtLeast(0f)
            val fade = (1f - p).coerceIn(0f, 1f)
            val rise = (p / 0.12f).coerceIn(0f, 1f)
            val alpha = fade * rise

            // Верхнее световое ядро, растекающееся вниз
            val coreR = (size.width * (0.42f + 0.85f * p)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.70f * alpha),
                        primary.copy(alpha = 0.54f * alpha),
                        tertiary.copy(alpha = 0.24f * alpha),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = coreR
                ),
                radius = coreR,
                center = origin
            )

            // Мягкая верхняя шторка-свечение
            val topAura = (sin(p * PI).toFloat() * 0.36f).coerceIn(0f, 0.36f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = topAura),
                        tertiary.copy(alpha = topAura * 0.4f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f
                )
            )

            // 3 концентрические световые волны сверху вниз
            if (r1 > 1f) {
                drawCircle(
                    color = primary.copy(alpha = 0.34f * alpha),
                    radius = r1,
                    center = origin,
                    style = Stroke(width = (34f * fade + 6f).dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f * alpha),
                    radius = r1,
                    center = origin,
                    style = Stroke(width = (4.5f * fade + 1.2f).dp.toPx())
                )
            }
            if (r2 > 1f) {
                drawCircle(
                    color = tertiary.copy(alpha = 0.52f * alpha),
                    radius = r2,
                    center = origin,
                    style = Stroke(width = (12f * fade + 2f).dp.toPx())
                )
            }
            if (r3 > 1f) {
                drawCircle(
                    color = primary.copy(alpha = 0.36f * alpha),
                    radius = r3,
                    center = origin,
                    style = Stroke(width = (6f * fade + 1f).dp.toPx())
                )
            }
        }
    }
}

/**
 * Анимированная эмблема экрана обновлений с орбитальными кольцами и пульсацией.
 */
@Composable
fun PulsingUpdateEmblem(
    isChecking: Boolean,
    isDownloading: Boolean,
    isUpToDate: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val inf = rememberInfiniteTransition(label = "updateEmblem")
    val orbitAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isDownloading) 1400 else 2800, easing = LinearEasing)),
        label = "orbit"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val active = isChecking || isDownloading
    Box(
        modifier = modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.44f
            if (active) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = 0.30f), Color.Transparent),
                        center = center,
                        radius = baseR * 1.18f * pulse
                    ),
                    radius = baseR * 1.18f * pulse,
                    center = center
                )
                drawArc(
                    color = scheme.primary,
                    startAngle = orbitAngle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseR, center.y - baseR),
                    size = Size(baseR * 2f, baseR * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = scheme.tertiary.copy(alpha = 0.75f),
                    startAngle = orbitAngle + 180f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseR * 0.84f, center.y - baseR * 0.84f),
                    size = Size(baseR * 1.68f, baseR * 1.68f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawCircle(
                    color = scheme.primary.copy(alpha = 0.16f),
                    radius = baseR,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Box(
            modifier = Modifier
                .size(66.dp)
                .graphicsLayer {
                    val s = if (active) pulse else 1f
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primary, scheme.tertiary)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val icon = when {
                isDownloading -> Icons.Rounded.CloudDownload
                isUpToDate -> Icons.Rounded.CheckCircle
                else -> Icons.Rounded.SystemUpdate
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

/**
 * Красивый градиентный прогресс-бар скачивания с бегущим бликом и светящимся ядром.
 */
@Composable
fun AnimatedDownloadProgressBar(
    progress: Float,
    isIndeterminate: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 220f),
        label = "dlProgress"
    )
    val inf = rememberInfiniteTransition(label = "dlShimmer")
    val shimmer by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(1250, easing = LinearEasing)),
        label = "shimmerPos"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = scheme.surfaceContainerHighest,
            cornerRadius = radius
        )

        if (isIndeterminate) {
            val segW = size.width * 0.36f
            val startX = (shimmer * (size.width + segW) - segW).coerceIn(0f, size.width)
            val endX = (startX + segW).coerceAtMost(size.width)
            if (endX > startX) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(scheme.primary, scheme.tertiary),
                        startX = startX,
                        endX = endX
                    ),
                    topLeft = Offset(startX, 0f),
                    size = Size(endX - startX, size.height),
                    cornerRadius = radius
                )
            }
        } else {
            val fillW = (size.width * smoothProgress).coerceAtLeast(if (smoothProgress > 0f) size.height else 0f)
            if (fillW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(scheme.primary, scheme.tertiary),
                        startX = 0f,
                        endX = fillW
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = radius
                )

                // Световой блик, бегущий по заполненной полосе
                val glowCenter = shimmer * fillW
                val glowW = (fillW * 0.35f).coerceAtLeast(24.dp.toPx())
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                        startX = glowCenter - glowW / 2f,
                        endX = glowCenter + glowW / 2f
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = radius
                )

                // Светящаяся точка на кончике прогресса
                val tipX = (fillW - size.height * 0.45f).coerceIn(size.height * 0.5f, size.width - size.height * 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = size.height * 0.34f,
                    center = Offset(tipX, size.height * 0.5f)
                )
            }
        }
    }
}
