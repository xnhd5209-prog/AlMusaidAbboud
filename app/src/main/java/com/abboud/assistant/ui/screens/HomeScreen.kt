package com.abboud.assistant.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abboud.assistant.AbboudViewModel
import com.abboud.assistant.R
import com.abboud.assistant.data.CompressionStorage
import com.abboud.assistant.data.NeonPalette
import com.abboud.assistant.ui.components.FullText
import com.abboud.assistant.ui.components.NeonButton
import com.abboud.assistant.ui.components.NeonCard
import com.abboud.assistant.ui.components.QuickCaptureBar
import com.abboud.assistant.ui.theme.LocalNeonColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    vm: AbboudViewModel,
    onNavigateToTab: (Int) -> Unit,
    onQuickPhoto: () -> Unit,
    onQuickVideo: () -> Unit,
    onQuickAudio: () -> Unit
) {
    val neon = LocalNeonColors.current
    val scroll = rememberScrollState()
    var showPinDialog by remember { mutableStateOf(false) }

    val pulseTrans = rememberInfiniteTransition(label = "logo_pulse")
    val logoScale by pulseTrans.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Emblem & App Name
        NeonCard(glowColor = neon.primary, pulse = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher),
                    contentDescription = "المساعد عبود",
                    modifier = Modifier
                        .size(64.dp)
                        .scale(logoScale)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, neon.primary, RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    FullText(
                        text = "المساعد عبود",
                        color = neon.primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FullText(
                        text = "إدارة وقتك، حفظ ذكرياتك بضغط ذكي، وكبسولة زمنية للمستقبل",
                        color = neon.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(neon.surfaceElevated)
                        .border(1.dp, neon.secondary, CircleShape)
                        .clickable { showPinDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (vm.vaultPin.isNullOrBlank()) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = "قفل الخزنة",
                        tint = if (vm.vaultPin.isNullOrBlank()) neon.textSecondary else neon.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Quick Camera & Audio Section (Always ready when in a hurry)
        FullText(
            text = "التصوير والتسجيل السريع",
            color = neon.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        QuickCaptureBar(
            onQuickPhoto = onQuickPhoto,
            onQuickVideo = onQuickVideo,
            onQuickAudio = onQuickAudio,
            isRecordingAudio = vm.isRecordingAudio
        )

        // Smart Stats Dashboard
        FullText(
            text = "لوحة الإحصائيات والضغط الذكي",
            color = neon.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatBox(
                title = "المساحة الموفرة",
                value = CompressionStorage.formatBytes(vm.totalSavedBytes()),
                color = neon.accent,
                modifier = Modifier.weight(1f)
            )
            StatBox(
                title = "الذكريات والملفات",
                value = "${vm.vaultItems.size} عنصر",
                color = neon.primary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatBox(
                title = "كبسولة زمنية",
                value = "${vm.capsules.size} كبسولة",
                color = neon.secondary,
                modifier = Modifier.weight(1f)
            )
            StatBox(
                title = "أعمال منجزة",
                value = "${vm.workHistory.size} عمل",
                color = neon.warning,
                modifier = Modifier.weight(1f)
            )
        }

        // Main Feature Launchers
        FullText(
            text = "الأقسام الرئيسية",
            color = neon.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        NeonButton(
            text = "مؤقت الأعمال والساعة المتطورة",
            icon = Icons.Rounded.Timer,
            primaryColor = neon.primary,
            secondaryColor = neon.secondary,
            onClick = { onNavigateToTab(1) },
            modifier = Modifier.fillMaxWidth()
        )
        NeonButton(
            text = "مخزن الذكريات والملفات المضغوط",
            icon = Icons.Rounded.FolderZip,
            primaryColor = neon.accent,
            secondaryColor = neon.primary,
            onClick = { onNavigateToTab(2) },
            modifier = Modifier.fillMaxWidth()
        )
        NeonButton(
            text = "كبسولة زمنية للمستقبل",
            icon = Icons.Rounded.HourglassTop,
            primaryColor = neon.secondary,
            secondaryColor = neon.danger,
            onClick = { onNavigateToTab(3) },
            modifier = Modifier.fillMaxWidth()
        )

        // Neon Theme Accent Switcher (Extra Idea)
        NeonCard(glowColor = neon.secondary) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = neon.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FullText(
                        text = "تغيير ألوان النيون",
                        color = neon.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonPalette.entries.forEach { palette ->
                        val isSelected = vm.selectedPalette == palette
                        val c = Color(palette.primaryHex)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) c.copy(alpha = 0.22f) else neon.surfaceElevated
                                )
                                .border(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) c else neon.textSecondary.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { vm.changePalette(palette) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            FullText(
                                text = palette.arabicName,
                                color = if (isSelected) c else neon.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Motivational Neon Tip
        NeonCard(glowColor = neon.accent) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = neon.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                FullText(
                    text = "تلميح: يمكنك تحويل جميع ذكرياتك إلى ملف صغير وحفظه في مجلد التنزيلات في الهاتف والرجوع إليه في أي وقت!",
                    color = neon.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showPinDialog) {
        PinSetupDialog(
            hasPin = !vm.vaultPin.isNullOrBlank(),
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                vm.setPin(pin)
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun StatBox(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    NeonCard(modifier = modifier, glowColor = color, cornerRadius = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FullText(
                text = value,
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            FullText(
                text = title,
                color = LocalNeonColors.current.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PinSetupDialog(
    hasPin: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String?) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { FullText("قفل الخزنة السري", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FullText("أدخل رمزاً سرياً (4 أرقام أو أكثر) لحماية ذكرياتك وكبسولاتك الزمنية:")
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { FullText("الرمز السري الجديد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (pinInput.isNotBlank()) onSavePin(pinInput.trim()) }) {
                FullText("حفظ القفل", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (hasPin) {
                    TextButton(onClick = { onSavePin(null) }) {
                        FullText("إلغاء القفل", color = LocalNeonColors.current.danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    FullText("إغلاق")
                }
            }
        }
    )
}
