package com.abboud.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.abboud.assistant.ui.components.FullText
import com.abboud.assistant.ui.components.NeonAnimatedBackground
import com.abboud.assistant.ui.components.NeonButton
import com.abboud.assistant.ui.components.NeonCard
import com.abboud.assistant.ui.screens.HomeScreen
import com.abboud.assistant.ui.screens.TimeCapsuleScreen
import com.abboud.assistant.ui.screens.TimerScreen
import com.abboud.assistant.ui.screens.VaultScreen
import com.abboud.assistant.ui.theme.AbboudNeonTheme
import com.abboud.assistant.ui.theme.LocalNeonColors
import kotlinx.coroutines.delay
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: AbboudViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AbboudNeonTheme(palette = viewModel.selectedPalette) {
                AbboudRootApp(vm = viewModel)
            }
        }
    }
}

@Composable
fun AbboudRootApp(vm: AbboudViewModel) {
    val context = LocalContext.current
    val neon = LocalNeonColors.current

    var currentTab by remember { mutableIntStateOf(0) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Camera & Audio & Notification Permissions
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            pendingAction?.invoke()
        } else {
            vm.statusMessage = "يرجى منح الصلاحيات المطلوبة لتشغيل الميزة"
        }
        pendingAction = null
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        }
    }

    // Quick Photo Launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingPhotoFile
        pendingPhotoFile = null
        if (success && file != null && file.exists()) {
            val title = "صورة_سريعة_${android.text.format.DateFormat.format("HHmmss", System.currentTimeMillis())}"
            vm.addCompressedPhotoFromFile(file, title, "ذكرياتي")
        }
    }

    // Quick Video Launcher
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingVideoFile
        pendingVideoFile = null
        if (success && file != null && file.exists()) {
            val title = "فيديو_سريع_${android.text.format.DateFormat.format("HHmmss", System.currentTimeMillis())}"
            vm.addCompressedVideoFromFile(file, title, "ذكرياتي")
        }
    }

    fun launchQuickPhoto() {
        val action = {
            val file = File(context.cacheDir, "quick_photo_${System.currentTimeMillis()}.jpg")
            pendingPhotoFile = file
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            takePictureLauncher.launch(uri)
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pendingAction = action
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
        }
    }

    fun launchQuickVideo() {
        val action = {
            val file = File(context.cacheDir, "quick_video_${System.currentTimeMillis()}.mp4")
            pendingVideoFile = file
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            captureVideoLauncher.launch(uri)
        }
        val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (camOk && micOk) {
            action()
        } else {
            pendingAction = action
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    fun launchQuickAudio() {
        val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            vm.toggleQuickAudioRecording()
        } else {
            pendingAction = { vm.toggleQuickAudioRecording() }
            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        }
    }

    // Auto-clear status message
    LaunchedEffect(vm.statusMessage) {
        if (vm.statusMessage != null) {
            delay(3500L)
            vm.statusMessage = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NeonAnimatedBackground()

        if (vm.isVaultLocked) {
            PinLockOverlay(
                onUnlockAttempt = { attempt -> vm.unlockVault(attempt) }
            )
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    NeonBottomNavigation(
                        selectedIndex = currentTab,
                        onSelect = { currentTab = it }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)
                ) {
                    Crossfade(targetState = currentTab, label = "tab_switch") { tab ->
                        when (tab) {
                            0 -> HomeScreen(
                                vm = vm,
                                onNavigateToTab = { currentTab = it },
                                onQuickPhoto = ::launchQuickPhoto,
                                onQuickVideo = ::launchQuickVideo,
                                onQuickAudio = ::launchQuickAudio
                            )
                            1 -> TimerScreen(vm = vm)
                            2 -> VaultScreen(
                                vm = vm,
                                onQuickPhoto = ::launchQuickPhoto,
                                onQuickVideo = ::launchQuickVideo,
                                onQuickAudio = ::launchQuickAudio
                            )
                            3 -> TimeCapsuleScreen(vm = vm)
                        }
                    }

                    // Floating Neon Status Banner
                    AnimatedVisibility(
                        visible = vm.statusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                    ) {
                        NeonCard(glowColor = neon.accent, cornerRadius = 14.dp) {
                            FullText(
                                text = vm.statusMessage ?: "",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Active Ringing Alert Dialog
        if (vm.ringingTitle != null) {
            AlertDialog(
                onDismissRequest = { vm.stopRinging() },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = neon.danger, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        FullText(vm.ringingTitle ?: "", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = neon.primary)
                    }
                },
                text = {
                    FullText(vm.ringingBody ?: "انتهى الوقت!", fontSize = 15.sp, color = Color.White)
                },
                confirmButton = {
                    NeonButton(
                        text = "إيقاف الرنين",
                        primaryColor = neon.danger,
                        secondaryColor = neon.warning,
                        onClick = { vm.stopRinging() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun NeonBottomNavigation(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val neon = LocalNeonColors.current
    val tabs = listOf(
        NavTab("الرئيسية", Icons.Rounded.Home),
        NavTab("المؤقت", Icons.Rounded.Timer),
        NavTab("الذكريات", Icons.Rounded.FolderZip),
        NavTab("كبسولة زمنية", Icons.Rounded.HourglassTop)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(neon.surface.copy(alpha = 0.95f))
            .border(1.2.dp, neon.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, tab ->
            val selected = selectedIndex == idx
            val activeColor = if (idx == 3) neon.secondary else neon.primary
            Column(
                modifier = Modifier
                    .weight(if (idx == 3) 1.25f else 1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) activeColor.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) activeColor else neon.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                FullText(
                    text = tab.label,
                    color = if (selected) Color.White else neon.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PinLockOverlay(onUnlockAttempt: (String) -> Boolean) {
    val neon = LocalNeonColors.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NeonCard(glowColor = neon.primary, pulse = true) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.Lock, null, tint = neon.primary, modifier = Modifier.size(44.dp))
                FullText("المساعد عبود محمي برمز سري", fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        error = false
                    },
                    label = { FullText("أدخل الرمز السري") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    FullText("الرمز غير صحيح، حاول مرة أخرى", color = neon.danger, fontSize = 12.sp)
                }
                NeonButton(
                    text = "فتح التطبيق",
                    onClick = {
                        if (!onUnlockAttempt(pin.trim())) {
                            error = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
