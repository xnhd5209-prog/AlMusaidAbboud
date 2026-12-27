package com.abboud.assistant.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abboud.assistant.AbboudViewModel
import com.abboud.assistant.ui.components.FullText
import com.abboud.assistant.ui.components.NeonButton
import com.abboud.assistant.ui.components.NeonCard
import com.abboud.assistant.ui.theme.LocalNeonColors
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(vm: AbboudViewModel) {
    val neon = LocalNeonColors.current
    val scroll = rememberScrollState()
    var showCustomTimeDialog by remember { mutableStateOf(false) }

    val activeSeconds = if (vm.isCountdownMode) vm.remainingSeconds else vm.stopwatchSeconds
    val progressFraction = if (vm.isCountdownMode && vm.targetDurationSeconds > 0) {
        (vm.remainingSeconds.toFloat() / vm.targetDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        ((vm.stopwatchSeconds % 60L).toFloat() / 60f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(450),
        label = "timer_arc"
    )

    val glowTrans = rememberInfiniteTransition(label = "ring_glow")
    val ringPulse by glowTrans.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Switcher: Countdown (Work Timer) vs Count-up (Stopwatch)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(neon.surface)
                .border(1.dp, neon.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeTab(
                label = "مؤقت الأعمال (تنازلي)",
                selected = vm.isCountdownMode,
                color = neon.primary,
                onClick = { vm.switchTimerMode(true) },
                modifier = Modifier.weight(1f)
            )
            ModeTab(
                label = "ساعة إيقاف (تصاعدي)",
                selected = !vm.isCountdownMode,
                color = neon.secondary,
                onClick = { vm.switchTimerMode(false) },
                modifier = Modifier.weight(1f)
            )
        }

        // Work Task Name Input
        if (vm.isCountdownMode) {
            OutlinedTextField(
                value = vm.workTaskName,
                onValueChange = { vm.workTaskName = it },
                label = { FullText("اسم العمل الذي تقوم به (مثال: مذاكرة، برمجة، تمرين)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Animated Neon Circular Timer Ring
        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val strokeWidth = 14.dp.toPx()
                val diameter = size.minDimension
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Background track
                drawArc(
                    color = neon.surfaceElevated,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val sweep = animatedProgress * 360f
                val activeColor = if (vm.isCountdownMode) neon.primary else neon.secondary

                // Outer glow halo when running
                if (vm.isTimerRunning) {
                    drawArc(
                        color = activeColor.copy(alpha = 0.25f * ringPulse),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth * 1.9f, cap = StrokeCap.Round)
                    )
                }

                // Main Neon Progress Arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(neon.primary, neon.secondary, neon.accent, neon.primary)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Glowing tip dot
                val angleRad = Math.toRadians((-90f + sweep).toDouble())
                val radius = diameter / 2f
                val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
                val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FullText(
                    text = formatHms(activeSeconds),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                FullText(
                    text = if (vm.isCountdownMode) {
                        vm.workTaskName.ifBlank { "جاهز للعمل" }
                    } else {
                        "العد التصاعدي"
                    },
                    color = if (vm.isCountdownMode) neon.primary else neon.secondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Control Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeonButton(
                text = if (vm.isTimerRunning) "إيقاف مؤقت" else "ابدأ الآن",
                icon = if (vm.isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                primaryColor = if (vm.isTimerRunning) neon.warning else neon.accent,
                secondaryColor = neon.primary,
                onClick = { vm.toggleTimer() },
                modifier = Modifier.weight(1f)
            )
            NeonButton(
                text = "إعادة ضبط",
                icon = Icons.Rounded.Refresh,
                primaryColor = neon.danger,
                secondaryColor = neon.secondary,
                onClick = { vm.resetTimer() },
                modifier = Modifier.weight(1f)
            )
        }

        if (!vm.isCountdownMode) {
            NeonButton(
                text = "تسجيل لفة (Lap)",
                icon = Icons.Rounded.Flag,
                primaryColor = neon.secondary,
                secondaryColor = neon.primary,
                onClick = { vm.recordLap() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Presets & Custom Time (Countdown Mode)
        if (vm.isCountdownMode) {
            NeonCard(glowColor = neon.primary) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullText(
                            text = "أوقات سريعة ومميزات إضافية",
                            color = neon.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(neon.primary.copy(alpha = 0.16f))
                                .clickable { showCustomTimeDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = neon.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            FullText("وقت مخصص", color = neon.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    val presets = listOf(
                        "1 دقيقة" to 60L,
                        "5 دقائق" to 5 * 60L,
                        "15 دقيقة" to 15 * 60L,
                        "25 دقيقة بومودورو" to 25 * 60L,
                        "45 دقيقة تركيز" to 45 * 60L,
                        "60 دقيقة" to 60 * 60L
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, secs) ->
                            val selected = vm.targetDurationSeconds == secs
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) neon.primary.copy(alpha = 0.22f) else neon.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (selected) neon.primary else neon.textSecondary.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { vm.setCountdownPreset(secs) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                FullText(
                                    text = label,
                                    color = if (selected) neon.primary else neon.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stopwatch Laps
        if (!vm.isCountdownMode && vm.stopwatchLaps.isNotEmpty()) {
            NeonCard(glowColor = neon.secondary) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FullText("سجل اللفات", color = neon.secondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    vm.stopwatchLaps.forEachIndexed { idx, lapSec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FullText("لفة ${vm.stopwatchLaps.size - idx}", color = neon.textSecondary)
                            FullText(formatHms(lapSec), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Completed Work History
        if (vm.workHistory.isNotEmpty()) {
            NeonCard(glowColor = neon.accent) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FullText("سجل الأعمال المنجزة", color = neon.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    vm.workHistory.take(8).forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = neon.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                FullText(rec.taskName, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            FullText(formatHms(rec.durationSeconds), color = neon.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showCustomTimeDialog) {
        CustomTimeDialog(
            onDismiss = { showCustomTimeDialog = false },
            onConfirm = { totalSec ->
                vm.setCountdownPreset(totalSec)
                showCustomTimeDialog = false
            }
        )
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) color.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        FullText(
            text = label,
            color = if (selected) color else LocalNeonColors.current.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CustomTimeDialog(
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var hours by remember { mutableStateOf("0") }
    var minutes by remember { mutableStateOf("10") }
    var seconds by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { FullText("ضبط وقت مخصص للمؤقت", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it.filter { c -> c.isDigit() } },
                    label = { FullText("ساعات") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it.filter { c -> c.isDigit() } },
                    label = { FullText("دقائق") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = seconds,
                    onValueChange = { seconds = it.filter { c -> c.isDigit() } },
                    label = { FullText("ثواني") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = hours.toLongOrNull() ?: 0L
                val m = minutes.toLongOrNull() ?: 0L
                val s = seconds.toLongOrNull() ?: 0L
                val total = (h * 3600L) + (m * 60L) + s
                if (total > 0L) onConfirm(total)
            }) {
                FullText("تطبيق الوقت", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { FullText("إلغاء") }
        }
    )
}

fun formatHms(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
