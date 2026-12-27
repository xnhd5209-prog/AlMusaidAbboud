package com.abboud.assistant.data

enum class VaultCategory(val arabicTitle: String) {
    ALL("الكل"),
    PHOTO("صور"),
    NOTE("مذكرات"),
    MESSAGE("رسائل"),
    AUDIO("صوتيات"),
    VIDEO("فيديو"),
    FOLDER("مجلدات"),
    FILE("ملفات")
}

enum class NeonPalette(
    val arabicName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long
) {
    CYAN_PULSE("نيون سماوي", 0xFF00F0FF, 0xFF9D4EDD, 0xFF00FF9D),
    ELECTRIC_VIOLET("بنفسجي كهربائي", 0xFFB54CFF, 0xFF00F0FF, 0xFFFF2A85),
    EMERALD_CYBER("أخضر سيبراني", 0xFF00FF9D, 0xFF00B4D8, 0xFFFFBE0B),
    CRIMSON_FIRE("أحمر ناري", 0xFFFF2A85, 0xFFFF9E00, 0xFF00F0FF)
}

data class VaultItem(
    val id: String,
    val title: String,
    val contentText: String = "",
    val category: VaultCategory,
    val folderName: String = "عام",
    val originalSizeBytes: Long,
    val compressedSizeBytes: Long,
    val storedFileName: String? = null,
    val isGzipped: Boolean = false,
    val mimeType: String = "text/plain",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val savedPercent: Int
        get() = if (originalSizeBytes <= 0L) 0
        else (((originalSizeBytes - compressedSizeBytes).coerceAtLeast(0L) * 100.0) / originalSizeBytes).toInt()
}

data class TimeCapsule(
    val id: String,
    val title: String,
    val message: String,
    val attachmentFileName: String? = null,
    val attachmentMime: String? = null,
    val unlockAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isOpened: Boolean = false
) {
    fun isUnlocked(nowMillis: Long = System.currentTimeMillis()): Boolean = nowMillis >= unlockAtMillis
}

data class WorkTimerRecord(
    val id: String,
    val taskName: String,
    val durationSeconds: Long,
    val completedAtMillis: Long = System.currentTimeMillis()
)
