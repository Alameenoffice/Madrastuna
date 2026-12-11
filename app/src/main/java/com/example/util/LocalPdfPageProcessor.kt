package com.example.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

internal object LocalPdfPageProcessor {
    fun prepareWorkPdf(ctx: Context, uri: Uri?, resumeFp: String?, cancelled: AtomicBoolean): Triple<String, String, File> {
        if (!resumeFp.isNullOrBlank() && LocalCurriculumCheckpointStore.localPdfCopy(ctx, resumeFp).exists()) {
            val f = LocalCurriculumCheckpointStore.localPdfCopy(ctx, resumeFp)
            val fn = runCatching { JSONObject(LocalCurriculumCheckpointStore.checkpointFile(ctx, resumeFp).readText()).optString("fileName") }.getOrDefault("").ifBlank { "book.pdf" }
            return Triple(resumeFp, fn, f)
        }
        val u = uri ?: throw IllegalStateException("لم يتم اختيار ملف PDF صالح")
        val fn = SmartCurriculumEngine.resolveDisplayFileName(ctx, u)
        val tmp = File(LocalCurriculumCheckpointStore.cacheRoot(ctx), "tmp_${System.currentTimeMillis()}.pdf")
        val md = MessageDigest.getInstance("SHA-256"); var total = 0L
        ctx.contentResolver.openInputStream(u)?.use { inp ->
            FileOutputStream(tmp).use { out ->
                val buf = ByteArray(16384); var n: Int
                while (inp.read(buf).also { n = it } != -1) {
                    if (cancelled.get()) { tmp.delete(); throw CancellationException("Cancelled") }
                    out.write(buf, 0, n); if (total < 262144) md.update(buf, 0, n); total += n
                }
            }
        } ?: throw IllegalStateException("تعذر فتح ملف PDF من الجهاز")
        if (total == 0L) { tmp.delete(); throw IllegalStateException("ملف PDF فارغ") }
        md.update(total.toString().toByteArray())
        val fp = md.digest().take(8).joinToString("") { "%02x".format(it) }
        val dest = LocalCurriculumCheckpointStore.localPdfCopy(ctx, fp)
        if (!dest.exists()) tmp.renameTo(dest) else tmp.delete()
        return Triple(fp, fn, dest)
    }
}
