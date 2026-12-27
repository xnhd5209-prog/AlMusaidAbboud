package com.abboud.assistant

import android.app.Application
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abboud.assistant.alarm.ActiveRingtoneHolder
import com.abboud.assistant.alarm.AlarmScheduler
import com.abboud.assistant.data.CompressionStorage
import com.abboud.assistant.data.NeonPalette
import com.abboud.assistant.data.TimeCapsule
import com.abboud.assistant.data.VaultCategory
import com.abboud.assistant.data.VaultItem
import com.abboud.assistant.data.WorkTimerRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AbboudViewModel(application: Application) : AndroidViewModel(application) {

    val storage = CompressionStorage(application)

    // --- Theme & Security ---
    var selectedPalette by mutableStateOf(storage.getSelectedPalette())
        private set

    var vaultPin by mutableStateOf(storage.getVaultPin())
        private set

    var isVaultLocked by mutableStateOf(!storage.getVaultPin().isNullOrBlank())
        private set

    // --- Database Collections ---
    val vaultItems = mutableStateListOf<VaultItem>()
    val capsules = mutableStateListOf<TimeCapsule>()
    val workHistory = mutableStateListOf<WorkTimerRecord>()
    val folders = mutableStateListOf<String>()

    // --- Status Banner / Toast ---
    var statusMessage by mutableStateOf<String?>(null)

    // --- Active Ringing Alert ---
    var ringingTitle by mutableStateOf<String?>(null)
    var ringingBody by mutableStateOf<String?>(null)

    // --- Timer & Stopwatch State ---
    var isCountdownMode by mutableStateOf(true)
    var workTaskName by mutableStateOf("")
    var targetDurationSeconds by mutableLongStateOf(25 * 60L)
    var remainingSeconds by mutableLongStateOf(25 * 60L)
    var stopwatchSeconds by mutableLongStateOf(0L)
    var isTimerRunning by mutableStateOf(false)
    val stopwatchLaps = mutableStateListOf<Long>()
    private var timerJob: Job? = null

    // --- Quick Voice Recording ---
    var isRecordingAudio by mutableStateOf(false)
        private set
    private var mediaRecorder: MediaRecorder? = null
    private var audioTempFile: File? = null

    // --- Clock Tick for Time Capsules ---
    var currentTimeMillis by mutableLongStateOf(System.currentTimeMillis())
        private set

    init {
        loadAll()
        startGlobalTicker()
    }

    private fun loadAll() {
        val db = storage.loadDatabase()
        vaultItems.clear()
        vaultItems.addAll(db.vaultItems.sortedByDescending { it.createdAtMillis })
        capsules.clear()
        capsules.addAll(db.capsules.sortedBy { it.unlockAtMillis })
        workHistory.clear()
        workHistory.addAll(db.workHistory.sortedByDescending { it.completedAtMillis })
        folders.clear()
        folders.addAll(db.folders)
    }

    private fun persist() {
        val db = CompressionStorage.AppDatabase(
            vaultItems = vaultItems.toMutableList(),
            capsules = capsules.toMutableList(),
            workHistory = workHistory.toMutableList(),
            folders = folders.toMutableList()
        )
        storage.saveDatabase(db)
    }

    private fun startGlobalTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                currentTimeMillis = System.currentTimeMillis()
            }
        }
    }

    // --- Theme & PIN ---
    fun changePalette(palette: NeonPalette) {
        selectedPalette = palette
        storage.setSelectedPalette(palette)
    }

    fun setPin(pin: String?) {
        storage.setVaultPin(pin)
        vaultPin = pin?.takeIf { it.isNotBlank() }
        isVaultLocked = false
        statusMessage = if (vaultPin == null) "تم إلغاء قفل الخزنة" else "تم تفعيل قفل الخزنة بنجاح"
    }

    fun unlockVault(attempt: String): Boolean {
        return if (attempt == vaultPin) {
            isVaultLocked = false
            true
        } else false
    }

    fun lockVaultNow() {
        if (!vaultPin.isNullOrBlank()) {
            isVaultLocked = true
        }
    }

    // --- Timer & Stopwatch Controls ---
    fun setCountdownPreset(seconds: Long) {
        stopTimerLoop()
        isCountdownMode = true
        targetDurationSeconds = seconds.coerceAtLeast(1L)
        remainingSeconds = targetDurationSeconds
    }

    fun switchTimerMode(countdown: Boolean) {
        stopTimerLoop()
        isCountdownMode = countdown
        if (countdown) {
            remainingSeconds = targetDurationSeconds
        }
    }

    fun toggleTimer() {
        if (isTimerRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        if (isCountdownMode && remainingSeconds <= 0L) {
            remainingSeconds = targetDurationSeconds
        }
        isTimerRunning = true

        if (isCountdownMode) {
            val triggerAt = System.currentTimeMillis() + remainingSeconds * 1000L
            val label = workTaskName.ifBlank { "مؤقت الأعمال" }
            AlarmScheduler.scheduleAlarm(
                context = getApplication(),
                requestCode = 1001,
                triggerAtMillis = triggerAt,
                title = "انتهى وقت: $label",
                message = "أحسنت! انتهى المؤقت المحدد لعملك ($label).",
                type = "TIMER",
                id = "work_timer"
            )
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isTimerRunning) {
                delay(1000L)
                if (!isTimerRunning) break
                if (isCountdownMode) {
                    if (remainingSeconds > 0L) {
                        remainingSeconds -= 1L
                    }
                    if (remainingSeconds <= 0L) {
                        onCountdownCompleted()
                    }
                } else {
                    stopwatchSeconds += 1L
                }
            }
        }
    }

    private fun pauseTimer() {
        isTimerRunning = false
        timerJob?.cancel()
        if (isCountdownMode) {
            AlarmScheduler.cancelAlarm(getApplication(), 1001)
        }
    }

    fun resetTimer() {
        stopTimerLoop()
        if (isCountdownMode) {
            remainingSeconds = targetDurationSeconds
        } else {
            stopwatchSeconds = 0L
            stopwatchLaps.clear()
        }
    }

    fun recordLap() {
        if (!isCountdownMode && stopwatchSeconds > 0L) {
            stopwatchLaps.add(0, stopwatchSeconds)
        }
    }

    private fun stopTimerLoop() {
        isTimerRunning = false
        timerJob?.cancel()
        AlarmScheduler.cancelAlarm(getApplication(), 1001)
    }

    private fun onCountdownCompleted() {
        isTimerRunning = false
        timerJob?.cancel()
        val label = workTaskName.ifBlank { "مهمة سريعة" }
        workHistory.add(
            0,
            WorkTimerRecord(
                id = UUID.randomUUID().toString(),
                taskName = label,
                durationSeconds = targetDurationSeconds
            )
        )
        persist()
        ActiveRingtoneHolder.play(getApplication())
        ringingTitle = "انتهى وقت العمل!"
        ringingBody = "تم إنجاز: $label"
    }

    fun stopRinging() {
        ActiveRingtoneHolder.stop()
        ringingTitle = null
        ringingBody = null
    }

    // --- Vault Operations ---
    fun addFolder(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty() && !folders.contains(clean)) {
            folders.add(clean)
            persist()
            statusMessage = "تم إنشاء مجلد: $clean"
        }
    }

    fun addCompressedTextMemory(
        title: String,
        content: String,
        category: VaultCategory,
        folderName: String
    ) {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) {
                storage.storeCompressedText(
                    title = title.ifBlank { "مذكرة جديدة" },
                    text = content,
                    category = category,
                    folderName = folderName
                )
            }
            vaultItems.add(0, item)
            persist()
            statusMessage = "تم الحفظ والضغط بنسبة توفير ${item.savedPercent}%"
        }
    }

    fun addCompressedPhotoFromFile(file: File, title: String, folderName: String = "ذكرياتي") {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) {
                storage.storeCompressedImage(file, title, folderName).also {
                    file.delete()
                }
            }
            vaultItems.add(0, item)
            persist()
            statusMessage = "تم حفظ الصورة مضغوطة (توفير ${item.savedPercent}%)"
        }
    }

    fun addCompressedVideoFromFile(file: File, title: String, folderName: String = "ذكرياتي") {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) {
                storage.storeCompressedFile(
                    rawFile = file,
                    titleOverride = title,
                    category = VaultCategory.VIDEO,
                    folderName = folderName
                ).also {
                    file.delete()
                }
            }
            vaultItems.add(0, item)
            persist()
            statusMessage = "تم حفظ الفيديو السريع في الخزنة!"
        }
    }

    fun addFileFromUri(uri: Uri, category: VaultCategory, folderName: String) {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) {
                val mime = getApplication<Application>().contentResolver.getType(uri) ?: ""
                if (mime.startsWith("image/")) {
                    storage.storeCompressedImage(uri, "صورة_${System.currentTimeMillis()}", folderName)
                } else {
                    storage.storeCompressedFile(uri = uri, category = category, folderName = folderName)
                }
            }
            vaultItems.add(0, item)
            persist()
            statusMessage = "تمت إضافة وضغط الملف (${item.savedPercent}% توفير)"
        }
    }

    fun deleteVaultItem(item: VaultItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                storage.deleteItemFile(item)
            }
            vaultItems.remove(item)
            persist()
            statusMessage = "تم حذف العنصر"
        }
    }

    fun exportVaultToSmallArchive(itemsToExport: List<VaultItem>, name: String) {
        if (itemsToExport.isEmpty()) {
            statusMessage = "لا توجد عناصر للتصدير"
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                storage.exportItemsToSmallArchive(itemsToExport, name)
            }
            statusMessage = result.getOrElse { "خطأ: ${it.localizedMessage}" }
        }
    }

    fun importArchive(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                storage.importArchiveFromUri(uri, "مسترجع")
            }
            result.onSuccess { imported ->
                if (!folders.contains("مسترجع")) folders.add("مسترجع")
                vaultItems.addAll(0, imported)
                persist()
                statusMessage = "تم استرجاع ${imported.size} عنصر بنجاح!"
            }.onFailure {
                statusMessage = "تعذر فتح الملف: ${it.localizedMessage}"
            }
        }
    }

    // --- Quick Audio Recording ---
    fun toggleQuickAudioRecording() {
        if (isRecordingAudio) {
            stopAudioRecording()
        } else {
            startAudioRecording()
        }
    }

    private fun startAudioRecording() {
        runCatching {
            val app = getApplication<Application>()
            val outFile = File(app.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            audioTempFile = outFile
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(app)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setAudioSamplingRate(22050)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            mediaRecorder = recorder
            isRecordingAudio = true
            statusMessage = "جاري تسجيل الصوت السريع..."
        }.onFailure {
            statusMessage = "يرجى السماح بصلاحية الميكروفون للتسجيل"
            isRecordingAudio = false
        }
    }

    private fun stopAudioRecording() {
        runCatching {
            mediaRecorder?.stop()
            mediaRecorder?.release()
        }
        mediaRecorder = null
        isRecordingAudio = false
        val file = audioTempFile
        audioTempFile = null
        if (file != null && file.exists() && file.length() > 0L) {
            viewModelScope.launch {
                val item = withContext(Dispatchers.IO) {
                    storage.storeCompressedFile(
                        rawFile = file,
                        titleOverride = "تسجيل صوتي ${android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis())}",
                        category = VaultCategory.AUDIO,
                        folderName = "ذكرياتي"
                    ).also { file.delete() }
                }
                vaultItems.add(0, item)
                persist()
                statusMessage = "تم حفظ التسجيل الصوتي المضغوط!"
            }
        }
    }

    // --- Time Capsule Operations ---
    fun createTimeCapsule(
        title: String,
        message: String,
        durationMillis: Long,
        attachmentUri: Uri? = null
    ) {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            var attachedFileName: String? = null
            var attachedMime: String? = null

            if (attachmentUri != null) {
                withContext(Dispatchers.IO) {
                    val mime = getApplication<Application>().contentResolver.getType(attachmentUri)
                    attachedMime = mime
                    val bytes = getApplication<Application>().contentResolver.openInputStream(attachmentUri)?.use { it.readBytes() }
                    if (bytes != null) {
                        val fName = "cap_${id}.bin"
                        storage.getVaultFile(fName).writeBytes(bytes)
                        attachedFileName = fName
                    }
                }
            }

            val unlockAt = System.currentTimeMillis() + durationMillis.coerceAtLeast(10_000L)
            val capsule = TimeCapsule(
                id = id,
                title = title.ifBlank { "كبسولة زمنية" },
                message = message,
                attachmentFileName = attachedFileName,
                attachmentMime = attachedMime,
                unlockAtMillis = unlockAt
            )
            capsules.add(0, capsule)
            persist()

            AlarmScheduler.scheduleAlarm(
                context = getApplication(),
                requestCode = id.hashCode(),
                triggerAtMillis = unlockAt,
                title = "فُتحت كبسولة زمنية: ${capsule.title}",
                message = "انتهت المدة الزمنية! يمكنك الآن قراءة رسالتك وفتح الكبسولة.",
                type = "CAPSULE",
                id = id
            )
            statusMessage = "تم إغلاق الكبسولة الزمنية وتحديد موعد التنبيه!"
        }
    }

    fun markCapsuleOpened(capsule: TimeCapsule) {
        val idx = capsules.indexOfFirst { it.id == capsule.id }
        if (idx >= 0) {
            capsules[idx] = capsule.copy(isOpened = true)
            persist()
        }
    }

    fun deleteCapsule(capsule: TimeCapsule) {
        AlarmScheduler.cancelAlarm(getApplication(), capsule.id.hashCode())
        capsule.attachmentFileName?.let { storage.getVaultFile(it).delete() }
        capsules.remove(capsule)
        persist()
    }

    // --- Stats Helpers ---
    fun totalOriginalBytes(): Long = vaultItems.sumOf { it.originalSizeBytes }
    fun totalCompressedBytes(): Long = vaultItems.sumOf { it.compressedSizeBytes }
    fun totalSavedBytes(): Long = (totalOriginalBytes() - totalCompressedBytes()).coerceAtLeast(0L)
}
