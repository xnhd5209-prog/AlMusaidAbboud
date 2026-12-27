package com.abboud.assistant.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.abboud.assistant.AbboudViewModel
import com.abboud.assistant.data.TimeCapsule
import com.abboud.assistant.ui.components.FullText
import com.abboud.assistant.ui.components.NeonButton
import com.abboud.assistant.ui.components.NeonCard
import com.abboud.assistant.ui.theme.LocalNeonColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeCapsuleScreen(vm: AbboudViewModel) {
    val neon = LocalNeonColors.current
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedDurationMillis by remember { mutableLongStateOf(60_000L) }
    var customDays by remember { mutableStateOf("") }
    var customMinutes by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var openedCapsule by remember { mutableStateOf<TimeCapsule?>(null) }

    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> attachedUri = uri }

    val presets = listOf(
        "1 دقيقة" to 60_000L,
        "10 دقائق" to 10 * 60_000L,
        "ساعة واحدة" to 3600_000L,
        "يوم واحد" to 24 * 3600_000L,
        "أسبوع" to 7 * 24 * 3600_000L,
        "شهر" to 30L * 24 * 3600_000L,
        "سنة كاملة" to 365L * 24 * 3600_000L
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FullText(
                text = "كبسولة زمنية",
                color = neon.secondary,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            FullText(
                text = "اكتب رسالة أو أرفق صورة أو ملفاً، وحدد مدة قصيرة أو طويلة، وسيرن الهاتف فور انتهاء الوقت لتفتحها!",
                color = neon.textSecondary,
                fontSize = 12.sp
            )
        }

        // Create New Time Capsule Card
        item {
            NeonCard(glowColor = neon.secondary, pulse = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FullText(
                        text = "إنشاء كبسولة زمنية جديدة",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { FullText("عنوان الكبسولة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { FullText("اكتب رسالتك للمستقبل هنا...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FullText("اختر المدة الزمنية:", color = neon.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, ms) ->
                            val selected = selectedDurationMillis == ms && customDays.isBlank() && customMinutes.isBlank()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) neon.secondary.copy(alpha = 0.25f) else neon.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (selected) neon.secondary else neon.textSecondary.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedDurationMillis = ms
                                        customDays = ""
                                        customMinutes = ""
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                FullText(
                                    text = label,
                                    color = if (selected) Color.White else neon.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Custom Days / Minutes
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customDays,
                            onValueChange = { customDays = it.filter { c -> c.isDigit() } },
                            label = { FullText("أيام مخصصة") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it.filter { c -> c.isDigit() } },
                            label = { FullText("دقائق مخصصة") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonButton(
                            text = if (attachedUri != null) "تم إرفاق ملف" else "إرفاق صورة أو ملف",
                            icon = Icons.Rounded.AttachFile,
                            primaryColor = neon.primary,
                            secondaryColor = neon.secondary,
                            onClick = { attachmentPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        NeonButton(
                            text = "إغلاق الكبسولة",
                            icon = Icons.Rounded.Send,
                            primaryColor = neon.accent,
                            secondaryColor = neon.secondary,
                            onClick = {
                                val d = customDays.toLongOrNull() ?: 0L
                                val m = customMinutes.toLongOrNull() ?: 0L
                                val finalDuration = if (d > 0L || m > 0L) {
                                    (d * 24 * 3600_000L) + (m * 60_000L)
                                } else {
                                    selectedDurationMillis
                                }
                                if (message.isNotBlank() || title.isNotBlank() || attachedUri != null) {
                                    vm.createTimeCapsule(title, message, finalDuration, attachedUri)
                                    title = ""
                                    message = ""
                                    attachedUri = null
                                    customDays = ""
                                    customMinutes = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            FullText(
                text = "الكبسولات المحفوظة (${vm.capsules.size})",
                color = neon.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (vm.capsules.isEmpty()) {
            item {
                NeonCard(glowColor = neon.textSecondary.copy(alpha = 0.4f)) {
                    FullText(
                        text = "لا توجد كبسولات زمنية بعد. أرسل أول رسالة لنفسك في المستقبل!",
                        color = neon.textSecondary
                    )
                }
            }
        } else {
            items(vm.capsules, key = { it.id }) { cap ->
                val unlocked = cap.isUnlocked(vm.currentTimeMillis)
                val remainingMs = (cap.unlockAtMillis - vm.currentTimeMillis).coerceAtLeast(0L)
                NeonCard(
                    glowColor = if (unlocked) neon.accent else neon.secondary,
                    pulse = unlocked,
                    onClick = {
                        if (unlocked) {
                            vm.markCapsuleOpened(cap)
                            openedCapsule = cap
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) neon.accent else neon.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FullText(cap.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            if (unlocked) {
                                FullText(
                                    text = "جاهزة للفتح الآن! اضغط لقراءة الكبسولة",
                                    color = neon.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                FullText(
                                    text = "مغلقة • متبقي: ${formatRemainingDuration(remainingMs)}",
                                    color = neon.warning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(onClick = { vm.deleteCapsule(cap) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = neon.danger)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    openedCapsule?.let { cap ->
        AlertDialog(
            onDismissRequest = { openedCapsule = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HourglassEmpty, null, tint = neon.accent)
                    Spacer(modifier = Modifier.width(8.dp))
                    FullText(cap.title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(neon.background)
                            .padding(12.dp)
                    ) {
                        FullText(cap.message.ifBlank { "(بدون نص)" }, color = Color.White, fontSize = 15.sp)
                    }
                    if (cap.attachmentFileName != null) {
                        NeonButton(
                            text = "عرض المرفق المحفوظ",
                            primaryColor = neon.primary,
                            secondaryColor = neon.accent,
                            onClick = {
                                val f = vm.storage.getVaultFile(cap.attachmentFileName)
                                if (f.exists()) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        f
                                    )
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, cap.attachmentMime ?: "*/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openedCapsule = null }) {
                    FullText("إغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun formatRemainingDuration(ms: Long): String {
    val totalSec = ms / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return buildString {
        if (days > 0) append("$days يوم ")
        if (hours > 0 || days > 0) append("$hours ساعة ")
        if (mins > 0 || hours > 0 || days > 0) append("$mins دقيقة ")
        append("$secs ثانية")
    }.trim()
}
