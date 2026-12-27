package com.abboud.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abboud.assistant.ui.theme.LocalNeonColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-word Arabic text that NEVER truncates with "..."
 */
@Composable
fun FullText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalNeonColors.current.textPrimary,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        softWrap = true,
        overflow = TextOverflow.Visible
    )
}

/**
 * Animated futuristic neon background with moving glowing orbs and subtle cyber grid.
 */
@Composable
fun NeonAnimatedBackground(modifier: Modifier = Modifier) {
    val neon = LocalNeonColors.current
    val transition = rememberInfiniteTransition(label = "bg_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )

    Canvas(modifier = modifier.fillMaxSize().background(neon.background)) {
        val w = size.width
        val h = size.height

        // Subtle cyber grid lines
        val gridStep = 72f
        val gridColor = neon.primary.copy(alpha = 0.045f)
        var x = 0f
        while (x < w) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += gridStep
        }
        var y = 0f
        while (y < h) {
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += gridStep
        }

        // Floating glowing orb 1
        val orb1Center = Offset(
            x = w * 0.2f + cos(phase) * (w * 0.12f),
            y = h * 0.18f + sin(phase) * (h * 0.06f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(neon.primary.copy(alpha = 0.22f), Color.Transparent),
                center = orb1Center,
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = orb1Center
        )

        // Floating glowing orb 2
        val orb2Center = Offset(
            x = w * 0.82f + sin(phase * 0.8f) * (w * 0.1f),
            y = h * 0.72f + cos(phase * 0.8f) * (h * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(neon.secondary.copy(alpha = 0.20f), Color.Transparent),
                center = orb2Center,
                radius = w * 0.6f
            ),
            radius = w * 0.6f,
            center = orb2Center
        )
    }
}

/**
 * Glassmorphic card with animated pulsing neon border.
 */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    glowColor: Color = LocalNeonColors.current.primary,
    cornerRadius: Dp = 20.dp,
    pulse: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val neon = LocalNeonColors.current
    val transition = rememberInfiniteTransition(label = "card_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = if (pulse) 0.35f else 0.55f,
        targetValue = if (pulse) 0.95f else 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && onClick != null) 0.97f else 1f, label = "press_scale")

    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .scale(scale)
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    neon.surfaceElevated.copy(alpha = 0.88f),
                    neon.surface.copy(alpha = 0.92f)
                )
            )
        )
        .border(
            width = 1.4.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowColor.copy(alpha = pulseAlpha),
                    neon.secondary.copy(alpha = pulseAlpha * 0.7f),
                    glowColor.copy(alpha = pulseAlpha * 0.4f)
                )
            ),
            shape = shape
        )

    val clickableModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else baseModifier

    Box(
        modifier = clickableModifier.padding(14.dp),
        content = content
    )
}

/**
 * Glowing neon action button with press animation and full non-truncated Arabic text.
 */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primaryColor: Color = LocalNeonColors.current.primary,
    secondaryColor: Color = LocalNeonColors.current.secondary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "btn_scale")
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.25f),
                        secondaryColor.copy(alpha = 0.25f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            FullText(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Always-accessible Quick Capture Bar (Quick Photo, Quick Video, Quick Voice Memo)
 */
@Composable
fun QuickCaptureBar(
    onQuickPhoto: () -> Unit,
    onQuickVideo: () -> Unit,
    onQuickAudio: () -> Unit,
    isRecordingAudio: Boolean = false,
    modifier: Modifier = Modifier
) {
    val neon = LocalNeonColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionTile(
            label = "صورة سريعة",
            color = neon.primary,
            icon = androidx.compose.material.icons.Icons.Rounded.CameraAlt,
            onClick = onQuickPhoto,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = "فيديو سريع",
            color = neon.secondary,
            icon = androidx.compose.material.icons.Icons.Rounded.Videocam,
            onClick = onQuickVideo,
            modifier = Modifier.weight(1f)
        )
        QuickActionTile(
            label = if (isRecordingAudio) "إيقاف الصوت" else "صوت سريع",
            color = if (isRecordingAudio) neon.danger else neon.accent,
            icon = if (isRecordingAudio) androidx.compose.material.icons.Icons.Rounded.Stop else androidx.compose.material.icons.Icons.Rounded.Mic,
            onClick = onQuickAudio,
            pulse = isRecordingAudio,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    pulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    NeonCard(
        modifier = modifier,
        glowColor = color,
        cornerRadius = 16.dp,
        pulse = pulse,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(26.dp)
            )
            FullText(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}
