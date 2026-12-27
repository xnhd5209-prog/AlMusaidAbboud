package com.abboud.assistant.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.abboud.assistant.AbboudViewModel
import com.abboud.assistant.data.CompressionStorage
import com.abboud.assistant.data.VaultCategory
import com.abboud.assistant.data.VaultItem
import com.abboud.assistant.ui.components.FullText
import com.abboud.assistant.ui.components.NeonButton
import com.abboud.assistant.ui.components.NeonCard
import com.abboud.assistant.ui.components.QuickCaptureBar
import com.abboud.assistant.ui.theme.LocalNeonColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    vm: AbboudViewModel,
    onQuickPhoto: () -> Unit,
    onQuickVideo: () -> Unit,
    onQuickAudio: () -> Unit
) {
    val neon = LocalNeonColors.current
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf(VaultCategory.ALL) }
    var selectedFolder by remember { mutableStateOf("الكل") }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var viewingItem by remember { mutableStateOf<VaultItem?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val folder = if (selectedFolder == "الكل") "عام" else selectedFolder
            val cat = if (selectedCategory == VaultCategory.ALL) VaultCategory.FILE else selectedCategory
            vm.addFileFromUri(uri, cat, folder)
        }
    }

    val archiveImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importArchive(uri)
        }
    }

    val filteredItems = vm.vaultItems.filter { item ->
        val matchCat = selectedCategory == VaultCategory.ALL || item.category == selectedCategory
        val matchFolder = selectedFolder == "الكل" || item.folderName == selectedFolder
        matchCat && matchFolder
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FullText(
                text = "مخزن الذكريات والملفات اللانهائي",
                color = neon.primary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            FullText(
                text = "يحفظ الصور والمذكرات والملفات والرسائل والصوتيات بمساحة مضغوطة أقل من حجمها الأصلي",
                color = neon.textSecondary,
                fontSize = 12.sp
            )
        }

        // Quick Camera & Audio
        item {
            QuickCaptureBar(
                onQuickPhoto = onQuickPhoto,
                onQuickVideo = onQuickVideo,
                onQuickAudio = onQuickAudio,
                isRecordingAudio = vm.isRecordingAudio
            )
        }

        // Action Buttons: Add Note/Message, Add File, New Folder
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonButton(
                    text = "مذكرة / رسالة",
                    icon = Icons.Rounded.NoteAdd,
                    primaryColor = neon.accent,
                    secondaryColor = neon.primary,
                    onClick = { showAddNoteDialog = true },
                    modifier = Modifier.weight(1f)
                )
                NeonButton(
                    text = "إضافة ملف",
                    icon = Icons.Rounded.AttachFile,
                    primaryColor = neon.primary,
                    secondaryColor = neon.secondary,
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Export to Small Archive File + Import Archive
        item {
            NeonCard(glowColor = neon.accent) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FullText(
                        text = "تحويل الذكريات لملف صغير وحفظه في تخزين الهاتف",
                        color = neon.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonButton(
                            text = "حفظ كملف صغير",
                            icon = Icons.Rounded.Archive,
                            primaryColor = neon.accent,
                            secondaryColor = neon.primary,
                            onClick = {
                                val title = if (selectedFolder == "الكل") "كل_الذكريات" else selectedFolder
                                vm.exportVaultToSmallArchive(filteredItems, title)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NeonButton(
                            text = "استرجاع ملف",
                            icon = Icons.Rounded.Download,
                            primaryColor = neon.secondary,
                            secondaryColor = neon.primary,
                            onClick = { archiveImporter.launch(arrayOf("application/zip", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Folders Row (Wrapping FlowRow so no word is ever truncated!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FullText("المجلدات", color = neon.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(neon.secondary.copy(alpha = 0.2f))
                            .clickable { showAddFolderDialog = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, null, tint = neon.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        FullText("مجلد جديد", color = neon.secondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allFolders = listOf("الكل") + vm.folders
                    allFolders.forEach { folder ->
                        val active = selectedFolder == folder
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) neon.secondary.copy(alpha = 0.25f) else neon.surface)
                                .border(
                                    1.dp,
                                    if (active) neon.secondary else neon.textSecondary.copy(alpha = 0.28f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedFolder = folder }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            FullText(
                                text = folder,
                                color = if (active) Color.White else neon.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Chips (Full Arabic Words, FlowRow)
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultCategory.entries.forEach { cat ->
                    val active = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) neon.primary.copy(alpha = 0.22f) else neon.surface)
                            .border(
                                1.dp,
                                if (active) neon.primary else neon.textSecondary.copy(alpha = 0.25f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        FullText(
                            text = cat.arabicTitle,
                            color = if (active) neon.primary else neon.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                NeonCard(glowColor = neon.textSecondary.copy(alpha = 0.4f)) {
                    FullText(
                        text = "لا توجد عناصر هنا بعد. أضف صورة سريعة أو مذكرة أو ملفاً وسيتم ضغطه وحفظه تلقائياً!",
                        color = neon.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                VaultItemCard(
                    item = item,
                    onClick = { viewingItem = item },
                    onDelete = { vm.deleteVaultItem(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddNoteDialog) {
        AddNoteDialog(
            folders = vm.folders,
            defaultFolder = if (selectedFolder == "الكل") "عام" else selectedFolder,
            onDismiss = { showAddNoteDialog = false },
            onSave = { title, content, cat, folder ->
                vm.addCompressedTextMemory(title, content, cat, folder)
                showAddNoteDialog = false
            }
        )
    }

    if (showAddFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFolderDialog = false },
            title = { FullText("إنشاء مجلد جديد", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { FullText("اسم المجلد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.addFolder(folderName)
                    showAddFolderDialog = false
                }) { FullText("إنشاء", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddFolderDialog = false }) { FullText("إلغاء") }
            }
        )
    }

    viewingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { viewingItem = null },
            title = { FullText(item.title, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FullText("المجلد: ${item.folderName} • التصنيف: ${item.category.arabicTitle}", color = neon.primary, fontSize = 12.sp)
                    FullText(
                        "الحجم الأصلي: ${CompressionStorage.formatBytes(item.originalSizeBytes)} ← المضغوط: ${CompressionStorage.formatBytes(item.compressedSizeBytes)} (توفير ${item.savedPercent}%)",
                        color = neon.accent,
                        fontSize = 12.sp
                    )
                    if (item.contentText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(neon.background)
                                .padding(10.dp)
                        ) {
                            FullText(item.contentText, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                if (item.storedFileName != null) {
                    TextButton(onClick = {
                        val file = vm.storage.extractItemToCache(item)
                        if (file != null) {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, item.mimeType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(openIntent) }
                        }
                    }) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        FullText("فتح الملف", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingItem = null }) { FullText("إغلاق") }
            }
        )
    }
}

@Composable
private fun VaultItemCard(
    item: VaultItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val neon = LocalNeonColors.current
    val (icon, color) = when (item.category) {
        VaultCategory.PHOTO -> Icons.Rounded.Image to neon.primary
        VaultCategory.VIDEO -> Icons.Rounded.VideoFile to neon.secondary
        VaultCategory.AUDIO -> Icons.Rounded.AudioFile to neon.accent
        VaultCategory.MESSAGE -> Icons.Rounded.Mail to neon.warning
        VaultCategory.FOLDER -> Icons.Rounded.Folder to neon.secondary
        else -> Icons.Rounded.Description to neon.primary
    }
    val dateStr = remember(item.createdAtMillis) {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(item.createdAtMillis))
    }

    NeonCard(glowColor = color, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FullText(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                FullText(
                    "${item.folderName} • ${CompressionStorage.formatBytes(item.compressedSizeBytes)} (توفير ${item.savedPercent}%)",
                    color = neon.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FullText(dateStr, color = neon.textSecondary, fontSize = 11.sp)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = neon.danger)
            }
        }
    }
}

@Composable
private fun AddNoteDialog(
    folders: List<String>,
    defaultFolder: String,
    onDismiss: () -> Unit,
    onSave: (String, String, VaultCategory, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isMessage by remember { mutableStateOf(false) }
    var chosenFolder by remember { mutableStateOf(defaultFolder) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { FullText("إضافة مذكرة أو رسالة مضغوطة", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { isMessage = false }) {
                        FullText("مذكرة", fontWeight = if (!isMessage) FontWeight.ExtraBold else FontWeight.Normal)
                    }
                    TextButton(onClick = { isMessage = true }) {
                        FullText("رسالة", fontWeight = if (isMessage) FontWeight.ExtraBold else FontWeight.Normal)
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { FullText("العنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { FullText("اكتب الذكرى أو الرسالة هنا...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                FullText("المجلد: $chosenFolder", fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    folders.take(3).forEach { f ->
                        TextButton(onClick = { chosenFolder = f }) {
                            FullText(f, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (content.isNotBlank() || title.isNotBlank()) {
                    onSave(
                        title,
                        content,
                        if (isMessage) VaultCategory.MESSAGE else VaultCategory.NOTE,
                        chosenFolder
                    )
                }
            }) { FullText("حفظ وضغط", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { FullText("إلغاء") }
        }
    )
}
