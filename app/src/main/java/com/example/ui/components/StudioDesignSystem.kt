package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.studioColors
import kotlin.math.abs
import kotlin.math.sin

/**
 * Crisp editorial studio surface card with clean elevation in light mode and refined hairline border.
 */
@Composable
fun StudioGlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = MaterialTheme.studioColors
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (highlighted) {
        accentColor.copy(alpha = 0.7f)
    } else {
        studio.hairline
    }

    val shadowMod = if (!studio.isDark) {
        Modifier.shadow(
            elevation = if (highlighted) 4.dp else 1.5.dp,
            shape = shape,
            ambientColor = Color(0x140F172A),
            spotColor = Color(0x1A0F172A)
        )
    } else {
        Modifier
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(containerColor)
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .then(clickableModifier)
    ) {
        Column(content = content)
    }
}

/**
 * Refined studio gradient CTA button with crisp white typography, ripple, and accessible 52dp target.
 */
@Composable
fun StudioGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingLabel: String? = null,
    gradientColors: List<Color> = listOf(
        MaterialTheme.studioColors.buttonGradientStart,
        MaterialTheme.studioColors.buttonGradientEnd
    )
) {
    val activeBrush = if (enabled) {
        Brush.horizontalGradient(gradientColors)
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(activeBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = loadingLabel ?: text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Clean editorial section header with mono step badge and optional trailing control.
 */
@Composable
fun StudioSectionHeader(
    stepCode: String,
    title: String,
    subtitle: String? = null,
    accent: Color = MaterialTheme.studioColors.accentPrimary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.11f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(
                    width = 1.dp,
                    color = accent.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(8.dp)
                )
            ) {
                Text(
                    text = stepCode,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Crisp pill badge with optional subtle pulsing live dot.
 */
@Composable
fun StudioStatusBadge(
    text: String,
    color: Color,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val alpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "pulse")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        value
    } else {
        1f
    }

    Surface(
        color = color.copy(alpha = 0.11f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = color.copy(alpha = 0.24f),
            shape = RoundedCornerShape(999.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 5-stage visual production pipeline indicator used on project cards and dashboards.
 */
@Composable
fun PipelineProgressSegments(
    completedSteps: Int,
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    val labels = listOf("Idea", "Hook", "Film", "Cut", "Post")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            labels.forEachIndexed { idx, _ ->
                val done = idx < completedSteps
                val isCurrent = idx == completedSteps
                val barColor = when {
                    done && completedSteps == 5 -> studio.success
                    done -> studio.accentPrimary
                    isCurrent -> studio.accentSecondary.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, label ->
                val done = idx < completedSteps
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    }
                )
            }
        }
    }
}

/**
 * Timeline waveform & trim window visualizer for Montage Lab.
 */
@Composable
fun StudioTimelineWaveform(
    seedKey: String,
    startFraction: Float,
    endFraction: Float,
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    val seedOffset = (seedKey.hashCode() and 0xFF) * 0.13f
    val activeColor = Color(0xFF2DD4BF)
    val trimHighlight = Color(0xFF818CF8)
    val mutedBar = Color(0xFF475569).copy(alpha = 0.55f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(studio.cinemaBackdrop)
            .border(1.dp, studio.hairline, RoundedCornerShape(12.dp))
    ) {
        val barCount = 48
        val step = size.width / barCount
        val barWidth = (step * 0.52f).coerceAtLeast(2f)
        val centerY = size.height / 2f

        val safeStart = startFraction.coerceIn(0f, 1f)
        val safeEnd = endFraction.coerceIn(safeStart, 1f)

        val trimX = safeStart * size.width
        val trimW = ((safeEnd - safeStart) * size.width).coerceAtLeast(2f)
        drawRect(
            color = trimHighlight.copy(alpha = 0.15f),
            topLeft = Offset(trimX, 0f),
            size = Size(trimW, size.height)
        )

        for (i in 0 until barCount) {
            val norm = i / barCount.toFloat()
            val inside = norm in safeStart..safeEnd
            val wave = abs(sin((i * 0.47f) + seedOffset) * 0.65f + sin((i * 1.13f) + seedOffset) * 0.35f)
            val barH = (size.height * (0.18f + 0.68f * wave)).coerceIn(6f, size.height - 10f)
            val x = i * step + (step - barWidth) / 2f
            drawRoundRect(
                color = if (inside) activeColor else mutedBar,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }

        drawRect(
            color = trimHighlight,
            topLeft = Offset((trimX - 1.5f).coerceAtLeast(0f), 0f),
            size = Size(3f, size.height)
        )
        drawRect(
            color = trimHighlight,
            topLeft = Offset((trimX + trimW - 1.5f).coerceAtMost(size.width - 3f), 0f),
            size = Size(3f, size.height)
        )
    }
}

/**
 * Custom drawn refined ClipAgent aperture emblem for top bars and branding.
 */
@Composable
fun ClipAgentBrandMark(
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(studio.buttonGradientStart, studio.secondaryGradientEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawCircle(
                color = Color.White,
                radius = size.minDimension * 0.44f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4f)
            )
            drawCircle(
                color = Color(0xFF99F6E4),
                radius = size.minDimension * 0.17f
            )
        }
    }
}
