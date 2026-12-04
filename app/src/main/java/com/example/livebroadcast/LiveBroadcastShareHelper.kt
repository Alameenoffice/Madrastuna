package com.example.livebroadcast

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.example.util.InputSanitizer
import com.example.util.LiveBroadcastBannerBitmapRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates an official PNG invitation card for an active Live Audio Broadcast
 * using LiveBroadcastBannerBitmapRenderer, saves it privately inside cacheDir,
 * and opens Android's native Share Sheet via FileProvider (ZERO web URLs).
 */
object LiveBroadcastShareHelper {

    suspend fun shareLiveBroadcastInviteCard(
        context: Context,
        room: LiveAudioRoom,
        schoolName: String
    ): Boolean {
        val cleanTitle = InputSanitizer.stripEmojis(room.title).ifBlank { "جلسة بث صوتي مباشر" }
        val cleanHost = InputSanitizer.stripEmojis(room.hostName).ifBlank { "إدارة المدرسة" }
        val cleanSchool = InputSanitizer.stripEmojis(schoolName).ifBlank { "المدرسة" }

        val imageFile: File? = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = LiveBroadcastBannerBitmapRenderer.renderLiveBroadcastBanner(
                    title = cleanTitle,
                    hostName = cleanHost,
                    isUrgentInvite = false,
                    schoolName = cleanSchool
                )
                val dir = File(context.cacheDir, "shared_cards").apply {
                    if (!exists()) mkdirs()
                }
                // Keep cache folder tidy by cleaning older cards if needed
                dir.listFiles()?.let { files ->
                    if (files.size > 12) {
                        files.sortedBy { it.lastModified() }.take(files.size - 8).forEach { it.delete() }
                    }
                }
                val safeId = room.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40)
                    .ifBlank { "live_card" }
                val outFile = File(dir, "broadcast_invite_${safeId}.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    fos.flush()
                }
                bitmap.recycle()
                outFile
            }.getOrNull()
        }

        val shareMessage = buildString {
            appendLine("دعوة لحضور بث صوتي مباشر")
            appendLine("العنوان: $cleanTitle")
            appendLine("المدرسة: $cleanSchool")
            appendLine("بإشراف: $cleanHost")
            append("افتح تطبيق مدرستي الذكية ← مركز البث الصوتي للانضمام الفوري")
        }

        return withContext(Dispatchers.Main) {
            runCatching {
                val sendIntent = if (imageFile != null && imageFile.exists()) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        imageFile
                    )
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "بث صوتي مباشر: $cleanTitle")
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                        clipData = ClipData.newRawUri("بطاقة دعوة البث الصوتي", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "بث صوتي مباشر: $cleanTitle")
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                    }
                }

                val chooser = Intent.createChooser(sendIntent, "مشاركة دعوة البث الصوتي").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (imageFile != null && imageFile.exists()) {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                context.startActivity(chooser)
                true
            }.getOrDefault(false)
        }
    }
}
