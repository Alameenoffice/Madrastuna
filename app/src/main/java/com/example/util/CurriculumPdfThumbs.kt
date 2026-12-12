package com.example.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

internal object CurriculumPdfThumbs {
    private fun renderPage(rnd: PdfRenderer, idx: Int, targetW: Int): Bitmap = rnd.openPage(idx).use { pg ->
        val h = ((pg.height.toFloat() / pg.width.coerceAtLeast(1)) * targetW).toInt().coerceIn(220, 2100)
        Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888).also { bmp ->
            Canvas(bmp).drawColor(Color.WHITE)
            pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }

    suspend fun loadCandidateThumbs(ctx: Context, uri: Uri): Pair<Int, List<Pair<Int, Bitmap>>> = withContext(Dispatchers.IO) {
        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { rnd ->
                val n = rnd.pageCount
                val nums = ((1..minOf(12, n)).toList() + ((n - 5).coerceAtLeast(1)..n).toList()).distinct().sorted()
                n to nums.map { p -> p to renderPage(rnd, p - 1, 260) }
            }
        } ?: (0 to emptyList())
    }

    suspend fun renderPagesBase64(ctx: Context, uri: Uri, pages: List<Int>): List<String> = withContext(Dispatchers.IO) {
        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { rnd ->
                pages.filter { it in 1..rnd.pageCount }.take(5).map { p ->
                    val b = renderPage(rnd, p - 1, 1300)
                    ByteArrayOutputStream().use { out -> b.compress(Bitmap.CompressFormat.JPEG, 82, out); b.recycle(); Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) }
                }
            }
        }.orEmpty()
    }

    suspend fun encodeImageUrisBase64(ctx: Context, uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        uris.take(5).mapNotNull { u ->
            runCatching {
                val bmp = ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
                val scale = minOf(1f, 1350f / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
                val outBmp = if (scale < 0.99f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true).also { bmp.recycle() } else bmp
                ByteArrayOutputStream().use { o -> outBmp.compress(Bitmap.CompressFormat.JPEG, 82, o); outBmp.recycle(); Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP) }
            }.getOrNull()
        }
    }
}
