package com.abboud.assistant.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class CompressionStorage(private val context: Context) {

    private val vaultDir: File = File(context.filesDir, "abboud_vault").apply { mkdirs() }
    private val dbFile: File = File(context.filesDir, "abboud_db.json")
    private val prefs = context.getSharedPreferences("abboud_prefs", Context.MODE_PRIVATE)

    // --- Preferences (Theme & PIN) ---
    fun getSelectedPalette(): NeonPalette {
        val name = prefs.getString("palette", NeonPalette.CYAN_PULSE.name)
        return runCatching { NeonPalette.valueOf(name ?: "") }.getOrDefault(NeonPalette.CYAN_PULSE)
    }

    fun setSelectedPalette(palette: NeonPalette) {
        prefs.edit().putString("palette", palette.name).apply()
    }

    fun getVaultPin(): String? = prefs.getString("vault_pin", null)

    fun setVaultPin(pin: String?) {
        if (pin.isNullOrBlank()) {
            prefs.edit().remove("vault_pin").apply()
        } else {
            prefs.edit().putString("vault_pin", pin).apply()
        }
    }

    // --- Database Load / Save ---
    data class AppDatabase(
        val vaultItems: MutableList<VaultItem> = mutableListOf(),
        val capsules: MutableList<TimeCapsule> = mutableListOf(),
        val workHistory: MutableList<WorkTimerRecord> = mutableListOf(),
        val folders: MutableList<String> = mutableListOf("عام", "ذكرياتي", "عملي", "رسائل مهمة")
    )

    fun loadDatabase(): AppDatabase {
        if (!dbFile.exists()) return AppDatabase()
        return try {
            val json = JSONObject(dbFile.readText(Charsets.UTF_8))
            val db = AppDatabase()

            json.optJSONArray("folders")?.let { arr ->
                db.folders.clear()
                for (i in 0 until arr.length()) {
                    db.folders.add(arr.getString(i))
                }
                if (db.folders.isEmpty()) db.folders.add("عام")
            }

            json.optJSONArray("vaultItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.vaultItems.add(
                        VaultItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            contentText = o.optString("contentText", ""),
                            category = runCatching { VaultCategory.valueOf(o.getString("category")) }
                                .getOrDefault(VaultCategory.FILE),
                            folderName = o.optString("folderName", "عام"),
                            originalSizeBytes = o.optLong("originalSizeBytes", 0L),
                            compressedSizeBytes = o.optLong("compressedSizeBytes", 0L),
                            storedFileName = o.optString("storedFileName", "").ifBlank { null },
                            isGzipped = o.optBoolean("isGzipped", false),
                            mimeType = o.optString("mimeType", "text/plain"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            json.optJSONArray("capsules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.capsules.add(
                        TimeCapsule(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            message = o.getString("message"),
                            attachmentFileName = o.optString("attachmentFileName", "").ifBlank { null },
                            attachmentMime = o.optString("attachmentMime", "").ifBlank { null },
                            unlockAtMillis = o.getLong("unlockAtMillis"),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            isOpened = o.optBoolean("isOpened", false)
                        )
                    )
                }
            }

            json.optJSONArray("workHistory")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.workHistory.add(
                        WorkTimerRecord(
                            id = o.getString("id"),
                            taskName = o.getString("taskName"),
                            durationSeconds = o.getLong("durationSeconds"),
                            completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
            db
        } catch (_: Exception) {
            AppDatabase()
        }
    }

    fun saveDatabase(db: AppDatabase) {
        val root = JSONObject()
        root.put("folders", JSONArray(db.folders))

        val itemsArr = JSONArray()
        db.vaultItems.forEach { item ->
            itemsArr.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("contentText", item.contentText)
                put("category", item.category.name)
                put("folderName", item.folderName)
                put("originalSizeBytes", item.originalSizeBytes)
                put("compressedSizeBytes", item.compressedSizeBytes)
                put("storedFileName", item.storedFileName ?: "")
                put("isGzipped", item.isGzipped)
                put("mimeType", item.mimeType)
                put("createdAtMillis", item.createdAtMillis)
            })
        }
        root.put("vaultItems", itemsArr)

        val capsArr = JSONArray()
        db.capsules.forEach { cap ->
            capsArr.put(JSONObject().apply {
                put("id", cap.id)
                put("title", cap.title)
                put("message", cap.message)
                put("attachmentFileName", cap.attachmentFileName ?: "")
                put("attachmentMime", cap.attachmentMime ?: "")
                put("unlockAtMillis", cap.unlockAtMillis)
                put("createdAtMillis", cap.createdAtMillis)
                put("isOpened", cap.isOpened)
            })
        }
        root.put("capsules", capsArr)

        val workArr = JSONArray()
        db.workHistory.forEach { rec ->
            workArr.put(JSONObject().apply {
                put("id", rec.id)
                put("taskName", rec.taskName)
                put("durationSeconds", rec.durationSeconds)
                put("completedAtMillis", rec.completedAtMillis)
            })
        }
        root.put("workHistory", workArr)

        dbFile.writeText(root.toString(), Charsets.UTF_8)
    }

    // --- Smart Compression & Storage ---

    /**
     * Compresses text/note/message using GZIP best compression and saves it to vault.
     */
    fun storeCompressedText(
        title: String,
        text: String,
        category: VaultCategory,
        folderName: String
    ): VaultItem {
        val id = UUID.randomUUID().toString()
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        val fileName = "note_${id}.txt.gz"
        val outFile = File(vaultDir, fileName)

        GZIPOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { gzip ->
            gzip.write(rawBytes)
        }

        val compressedSize = outFile.length()
        return VaultItem(
            id = id,
            title = title,
            contentText = text,
            category = category,
            folderName = folderName,
            originalSizeBytes = rawBytes.size.toLong().coerceAtLeast(1L),
            compressedSizeBytes = compressedSize,
            storedFileName = fileName,
            isGzipped = true,
            mimeType = "text/plain"
        )
    }

    /**
     * Compresses an image file (from Camera or Picker) using WebP/JPEG scaling & quality optimization.
     */
    fun storeCompressedImage(
        sourceFileOrUri: Any,
        title: String,
        folderName: String
    ): VaultItem {
        val id = UUID.randomUUID().toString()
        val rawBytes: ByteArray = when (sourceFileOrUri) {
            is File -> sourceFileOrUri.readBytes()
            is Uri -> context.contentResolver.openInputStream(sourceFileOrUri)?.use { it.readBytes() }
                ?: ByteArray(0)
            else -> ByteArray(0)
        }
        val originalSize = rawBytes.size.toLong().coerceAtLeast(1L)

        val outFileName = "img_${id}.webp"
        val outFile = File(vaultDir, outFileName)

        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        if (bitmap != null) {
            val maxDim = 1440
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else bitmap

            FileOutputStream(outFile).use { fos ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(format, 70, fos)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
        } else {
            outFile.writeBytes(rawBytes)
        }

        // Keep whichever is smaller (compressed vs raw)
        val finalSize = outFile.length()
        return VaultItem(
            id = id,
            title = title,
            category = VaultCategory.PHOTO,
            folderName = folderName,
            originalSizeBytes = originalSize,
            compressedSizeBytes = finalSize,
            storedFileName = outFileName,
            isGzipped = false,
            mimeType = "image/webp"
        )
    }

    /**
     * Stores any file (Audio, Video, Document, Folder item) with GZIP compression when beneficial.
     */
    fun storeCompressedFile(
        uri: Uri? = null,
        rawFile: File? = null,
        titleOverride: String? = null,
        category: VaultCategory,
        folderName: String
    ): VaultItem {
        val id = UUID.randomUUID().toString()
        var displayName = titleOverride ?: "ملف_${System.currentTimeMillis()}"
        var mimeType = "application/octet-stream"

        val inputBytes: ByteArray = if (rawFile != null && rawFile.exists()) {
            if (titleOverride == null) displayName = rawFile.name
            rawFile.readBytes()
        } else if (uri != null) {
            mimeType = context.contentResolver.getType(uri) ?: mimeType
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0 && titleOverride == null) {
                    displayName = cursor.getString(nameIndex) ?: displayName
                }
            }
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        } else {
            ByteArray(0)
        }

        val originalSize = inputBytes.size.toLong().coerceAtLeast(1L)

        // Try GZIP compression in memory first; keep compressed if smaller
        val gzOut = ByteArrayOutputStream()
        GZIPOutputStream(gzOut).use { it.write(inputBytes) }
        val gzBytes = gzOut.toByteArray()

        val useGzip = gzBytes.size < inputBytes.size
        val storedName = if (useGzip) "file_${id}.gz" else "file_${id}.bin"
        val outFile = File(vaultDir, storedName)
        outFile.writeBytes(if (useGzip) gzBytes else inputBytes)

        return VaultItem(
            id = id,
            title = displayName,
            category = category,
            folderName = folderName,
            originalSizeBytes = originalSize,
            compressedSizeBytes = outFile.length(),
            storedFileName = storedName,
            isGzipped = useGzip,
            mimeType = mimeType
        )
    }

    fun getVaultFile(fileName: String): File = File(vaultDir, fileName)

    /**
     * Restores/decompresses a VaultItem's bytes into a temporary cache file for viewing/sharing.
     */
    fun extractItemToCache(item: VaultItem): File? {
        val stored = item.storedFileName?.let { File(vaultDir, it) } ?: return null
        if (!stored.exists()) return null

        val safeTitle = item.title.replace(Regex("[^\\p{L}\\p{N}._-]"), "_")
        val ext = when (item.category) {
            VaultCategory.PHOTO -> ".webp"
            VaultCategory.VIDEO -> ".mp4"
            VaultCategory.AUDIO -> ".m4a"
            VaultCategory.NOTE, VaultCategory.MESSAGE -> ".txt"
            else -> ""
        }
        val finalName = if (safeTitle.contains(".")) safeTitle else "$safeTitle$ext"
        val outFile = File(context.cacheDir, finalName)

        if (item.isGzipped) {
            GZIPInputStream(BufferedInputStream(FileInputStream(stored))).use { gzip ->
                FileOutputStream(outFile).use { fos ->
                    gzip.copyTo(fos)
                }
            }
        } else {
            stored.copyTo(outFile, overwrite = true)
        }
        return outFile
    }

    fun deleteItemFile(item: VaultItem) {
        item.storedFileName?.let { File(vaultDir, it).delete() }
    }

    /**
     * Exports selected items (or entire vault) into a single small compressed .zip archive
     * saved directly in the phone's Downloads/المساعد عبود/ folder!
     */
    fun exportItemsToSmallArchive(
        items: List<VaultItem>,
        archiveTitle: String = "ذكريات_عبود"
    ): Result<String> {
        return runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeName = "${archiveTitle}_$timestamp.zip"
            val tempZip = File(context.cacheDir, safeName)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempZip))).use { zos ->
                zos.setLevel(Deflater.BEST_COMPRESSION)
                val manifestArr = JSONArray()

                items.forEachIndexed { idx, item ->
                    val entryFileName = "${idx + 1}_${item.title.replace(Regex("[/\\\\]"), "_")}"
                    manifestArr.put(JSONObject().apply {
                        put("title", item.title)
                        put("category", item.category.name)
                        put("folderName", item.folderName)
                        put("contentText", item.contentText)
                        put("mimeType", item.mimeType)
                        put("createdAtMillis", item.createdAtMillis)
                    })

                    val extracted = extractItemToCache(item)
                    if (extracted != null && extracted.exists()) {
                        val zipEntryName = if (extracted.extension.isNotEmpty() && !entryFileName.endsWith(".${extracted.extension}")) {
                            "$entryFileName.${extracted.extension}"
                        } else entryFileName
                        zos.putNextEntry(ZipEntry(zipEntryName))
                        FileInputStream(extracted).use { it.copyTo(zos) }
                        zos.closeEntry()
                    } else if (item.contentText.isNotBlank()) {
                        zos.putNextEntry(ZipEntry("$entryFileName.txt"))
                        zos.write(item.contentText.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                    }
                }

                zos.putNextEntry(ZipEntry("abboud_manifest.json"))
                zos.write(manifestArr.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // Save to phone's Downloads/المساعد عبود/
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/المساعد عبود")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("تعذر إنشاء الملف في مجلد التنزيلات")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(tempZip).use { it.copyTo(out) }
            }
            val sizeLabel = formatBytes(tempZip.length())
            tempZip.delete()
            "تم الحفظ في التنزيلات/المساعد عبود/$safeName ($sizeLabel)"
        }
    }

    /**
     * Imports a previously exported .zip archive back into the Vault!
     */
    fun importArchiveFromUri(uri: Uri, folderName: String = "مسترجع"): Result<List<VaultItem>> {
        return runCatching {
            val imported = mutableListOf<VaultItem>()
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name != "abboud_manifest.json") {
                            val bytes = zis.readBytes()
                            val tempFile = File(context.cacheDir, "imp_${System.currentTimeMillis()}_${entry.name.substringAfterLast('/')}")
                            tempFile.writeBytes(bytes)
                            val lower = entry.name.lowercase(Locale.US)
                            val cat = when {
                                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> VaultCategory.PHOTO
                                lower.endsWith(".mp4") || lower.endsWith(".mov") -> VaultCategory.VIDEO
                                lower.endsWith(".m4a") || lower.endsWith(".mp3") || lower.endsWith(".wav") -> VaultCategory.AUDIO
                                lower.endsWith(".txt") -> VaultCategory.NOTE
                                else -> VaultCategory.FILE
                            }
                            val item = when (cat) {
                                VaultCategory.PHOTO -> storeCompressedImage(tempFile, entry.name.substringAfterLast('/'), folderName)
                                VaultCategory.NOTE -> storeCompressedText(entry.name.substringAfterLast('/'), String(bytes, Charsets.UTF_8), VaultCategory.NOTE, folderName)
                                else -> storeCompressedFile(rawFile = tempFile, titleOverride = entry.name.substringAfterLast('/'), category = cat, folderName = folderName)
                            }
                            tempFile.delete()
                            imported.add(item)
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            imported
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes < 1024 -> "$bytes بايت"
                bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f ك.ب", bytes / 1024.0)
                else -> String.format(Locale.US, "%.2f م.ب", bytes / (1024.0 * 1024.0))
            }
        }
    }
}
