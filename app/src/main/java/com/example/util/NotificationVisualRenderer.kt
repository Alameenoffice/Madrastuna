package com.example.util
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.util.Locale

enum class NotificationVisualCategory(val badgeHex: String) {
    URGENT("#F59E0B"), ANNOUNCEMENT("#0F3D5E"), ATTENDANCE("#10B981"),
    ABSENCE("#E11D48"), LIVE_BROADCAST("#14B8A6"), TRANSPORT("#F59E0B"),
    HOMEWORK("#0D9488"), GRADES("#D97706"), TUITION_CANTEEN("#059669"),
    MESSAGE("#0284C7"), HOLIDAY("#6366F1"), GENERAL("#047857")
}

object NotificationVisualRenderer {
    private const val LOGO_PREFS = "madrasati_notif_logo_cache_v1"
    private const val KEY_ACTIVE = "active_logo_base64"
    @Volatile private var cachedKey = ""
    @Volatile private var cachedBmp: Bitmap? = null

    fun resolveCategory(
        title: String, body: String, typeName: String = "",
        isUrgent: Boolean = false, isLiveBroadcast: Boolean = false
    ): NotificationVisualCategory {
        if (isLiveBroadcast) return NotificationVisualCategory.LIVE_BROADCAST
        val t = "$title $body".lowercase(Locale.ROOT)
        fun has(vararg k: String) = k.any { it in t }
        return when {
            has("بث مباشر", "بث صوتي", "غرفة البث", "انضمام للبث") -> NotificationVisualCategory.LIVE_BROADCAST
            has("باص", "حافلة", "مركبة", "السائق", "انطلاق", "رحلة العودة", "وصول المدرسة") -> NotificationVisualCategory.TRANSPORT
            has("غياب", "غائب", "متغيب", "منع دخول", "تأخر") -> NotificationVisualCategory.ABSENCE
            has("حضور", "دخول", "وصول الطالب", "مغادرة الطالب", "انصراف", "بطاقة دخول") -> NotificationVisualCategory.ATTENDANCE
            has("رسالة جديدة", "محادثة", "رد على رسال") -> NotificationVisualCategory.MESSAGE
            has("حانوت", "محفظة", "رصيد", "كاشير", "قسط", "أقساط", "وصل قبض", "دفعة") -> NotificationVisualCategory.TUITION_CANTEEN
            has("عطلة", "إجازة رسمية", "مناسبة") -> NotificationVisualCategory.HOLIDAY
            has("واجب", "تحضير", "درس جديد") -> NotificationVisualCategory.HOMEWORK
            has("درج", "امتحان", "اختبار", "نتيج", "شهاد") -> NotificationVisualCategory.GRADES
            isUrgent || has("تنبيه عاجل", "تبليغ عاجل", "عاجل") -> NotificationVisualCategory.URGENT
            typeName == "ATTENDANCE" -> NotificationVisualCategory.ATTENDANCE
            typeName == "HOMEWORK" -> NotificationVisualCategory.HOMEWORK
            typeName == "GRADES" -> NotificationVisualCategory.GRADES
            typeName == "TUITION" -> NotificationVisualCategory.TUITION_CANTEEN
            typeName == "REPORT" || has("تعميم", "تبليغ", "إدارة") -> NotificationVisualCategory.ANNOUNCEMENT
            else -> NotificationVisualCategory.GENERAL
        }
    }
    fun cacheSchoolLogoBase64(context: Context, schoolId: String, rawBase64: String) {
        val clean = rawBase64.trim(); if (clean.isEmpty()) return
        val sid = schoolId.trim().ifBlank { "default" }
        val prefs = context.applicationContext.getSharedPreferences(LOGO_PREFS, Context.MODE_PRIVATE)
        val sig = "${sid}_${clean.length}_${clean.hashCode()}"
        if (prefs.getString("hash_$sid", "") == sig && !prefs.getString("logo_$sid", "").isNullOrBlank()) return
        val bmp = decodeImageBitmapSafe(clean, 192) ?: return
        val sc = scaleDown(bmp, 192)
        val bos = ByteArrayOutputStream().apply { sc.compress(Bitmap.CompressFormat.PNG, 92, this) }
        val b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
        prefs.edit().putString("logo_$sid", b64).putString("hash_$sid", sig).putString(KEY_ACTIVE, b64).apply()
        cachedKey = sig; cachedBmp = sc; if (sc !== bmp) bmp.recycle()
    }
    fun loadSchoolLogoBitmap(context: Context, schoolId: String = "", explicitLogoBase64: String = ""): Bitmap? {
        val exp = explicitLogoBase64.trim()
        if (exp.isNotEmpty()) {
            if (schoolId.isNotBlank()) runCatching { cacheSchoolLogoBase64(context, schoolId, exp) }
            val k = "e_${exp.length}_${exp.hashCode()}"
            cachedBmp?.let { if (cachedKey == k && !it.isRecycled) return it }
            return decodeImageBitmapSafe(exp, 192)?.also { cachedKey = k; cachedBmp = it }
        }
        val prefs = context.applicationContext.getSharedPreferences(LOGO_PREFS, Context.MODE_PRIVATE)
        val sid = schoolId.trim()
        val stored = (if (sid.isNotBlank()) prefs.getString("logo_$sid", null) else null)
            ?: prefs.getString(KEY_ACTIVE, null) ?: return null
        val k = "c_${stored.length}_${stored.hashCode()}"
        cachedBmp?.let { if (cachedKey == k && !it.isRecycled) return it }
        return decodeImageBitmapSafe(stored, 192)?.also { cachedKey = k; cachedBmp = it }
    }
    fun decodeImageBitmapSafe(rawBase64: String, maxDim: Int = 960): Bitmap? = try {
        val clean = rawBase64.substringAfter("base64,", rawBase64).trim()
        val bytes = if (clean.isEmpty()) ByteArray(0) else Base64.decode(clean, Base64.DEFAULT)
        if (bytes.isEmpty()) null else {
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
            if (b.outWidth <= 0 || b.outHeight <= 0) null else {
                var smp = 1; while (maxOf(b.outWidth, b.outHeight) / smp > maxDim * 2) smp *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = smp })?.let { scaleDown(it, maxDim) }
            }
        }
    } catch (_: Exception) { null }
    fun compressUriToNotificationBase64(context: Context, uri: Uri, maxDim: Int = 900, quality: Int = 72): String? = try {
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b) }
        if (b.outWidth <= 0 || b.outHeight <= 0) null else {
            var smp = 1; while (maxOf(b.outWidth, b.outHeight) / smp > maxDim * 2) smp *= 2
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = smp })
            } ?: return null
            val sc = scaleDown(bmp, maxDim)
            val bos = ByteArrayOutputStream().apply { sc.compress(Bitmap.CompressFormat.JPEG, quality, this) }
            if (sc !== bmp) bmp.recycle(); sc.recycle()
            Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
        }
    } catch (_: Exception) { null }
    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val mx = maxOf(src.width, src.height)
        if (mx <= maxDim || src.width <= 0 || src.height <= 0) return src
        val r = maxDim.toFloat() / mx.toFloat()
        return Bitmap.createScaledBitmap(src, (src.width * r).toInt().coerceAtLeast(1), (src.height * r).toInt().coerceAtLeast(1), true)
    }
    fun renderLargeIcon(
        context: Context, category: NotificationVisualCategory,
        schoolId: String = "", explicitLogoBase64: String = ""
    ): Bitmap {
        val sz = 192; val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val m = sz / 2f
        val logo = loadSchoolLogoBitmap(context, schoolId, explicitLogoBase64)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (logo != null && !logo.isRecycled) {
            p.shader = LinearGradient(0f, 0f, sz.toFloat(), sz.toFloat(), Color.parseColor("#064E3B"), Color.parseColor("#0F3D5E"), Shader.TileMode.CLAMP)
            c.drawCircle(m, m, 90f, p); p.shader = null
            p.color = Color.parseColor("#FDE68A"); c.drawCircle(m, m, 82f, p)
            p.color = Color.WHITE; c.drawCircle(m, m, 76f, p)
            c.save(); c.clipPath(Path().apply { addCircle(m, m, 72f, Path.Direction.CW) })
            val r = logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat()
            val dw = if (r >= 1f) 132f else 132f * r; val dh = if (r >= 1f) 132f / r else 132f
            c.drawBitmap(logo, null, RectF(m - dw / 2f, m - dh / 2f, m + dw / 2f, m + dh / 2f), p); c.restore()
            if (category != NotificationVisualCategory.ANNOUNCEMENT && category != NotificationVisualCategory.GENERAL) {
                p.color = Color.WHITE; c.drawCircle(148f, 148f, 32f, p)
                p.color = Color.parseColor(category.badgeHex); c.drawCircle(148f, 148f, 26f, p)
                drawGlyph(c, category, 148f, 148f, 14f, Color.WHITE)
            }
            return bmp
        }
        val (c1, c2, ac) = paletteFor(category)
        p.shader = LinearGradient(0f, 0f, sz.toFloat(), sz.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        c.drawCircle(m, m, 88f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = ac; c.drawCircle(m, m, 84f, p)
        drawGlyph(c, category, m, m, 46f, ac); return bmp
    }
    fun renderCategoryBanner(category: NotificationVisualCategory): Bitmap {
        val w = 960; val h = 460; val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val (c1, c2, ac) = paletteFor(category); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
        c.drawCircle(w / 2f, h / 2f, 250f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w / 2f, h / 2f, 250f, Color.argb(95, Color.red(ac), Color.green(ac), Color.blue(ac)), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        })
        p.color = Color.argb(24, 255, 255, 255); c.drawCircle(110f, 95f, 120f, p); c.drawCircle(860f, 380f, 155f, p)
        p.color = Color.argb(46, 255, 255, 255); c.drawCircle(w / 2f, h / 2f, 118f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = ac; c.drawCircle(w / 2f, h / 2f, 118f, p)
        p.strokeWidth = 3f; p.color = Color.argb(50, Color.red(ac), Color.green(ac), Color.blue(ac)); c.drawCircle(w / 2f, h / 2f, 150f, p)
        drawSparkle(c, 275f, 130f, 15f, ac); drawSparkle(c, 690f, 145f, 12f, Color.argb(210, 255, 255, 255))
        drawSparkle(c, 315f, 345f, 10f, Color.argb(190, 255, 255, 255)); drawSparkle(c, 665f, 330f, 16f, ac)
        drawGlyph(c, category, w / 2f, h / 2f, 66f, ac); return bmp
    }
    private fun paletteFor(cat: NotificationVisualCategory) = when (cat) {
        NotificationVisualCategory.URGENT -> Triple(Color.parseColor("#064E3B"), Color.parseColor("#78350F"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.ANNOUNCEMENT -> Triple(Color.parseColor("#0F3D5E"), Color.parseColor("#064E3B"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.ATTENDANCE -> Triple(Color.parseColor("#042F24"), Color.parseColor("#059669"), Color.parseColor("#A7F3D0"))
        NotificationVisualCategory.ABSENCE -> Triple(Color.parseColor("#7F1D1D"), Color.parseColor("#4C1D3D"), Color.parseColor("#FECDD3"))
        NotificationVisualCategory.LIVE_BROADCAST -> Triple(Color.parseColor("#042F24"), Color.parseColor("#0F766E"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.TRANSPORT -> Triple(Color.parseColor("#0F3D5E"), Color.parseColor("#065F46"), Color.parseColor("#FBBF24"))
        NotificationVisualCategory.HOMEWORK -> Triple(Color.parseColor("#064E3B"), Color.parseColor("#0D9488"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.GRADES -> Triple(Color.parseColor("#064E3B"), Color.parseColor("#0F3D5E"), Color.parseColor("#FBBF24"))
        NotificationVisualCategory.TUITION_CANTEEN -> Triple(Color.parseColor("#065F46"), Color.parseColor("#047857"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.MESSAGE -> Triple(Color.parseColor("#0F3D5E"), Color.parseColor("#0284C7"), Color.parseColor("#A7F3D0"))
        NotificationVisualCategory.HOLIDAY -> Triple(Color.parseColor("#0F3D5E"), Color.parseColor("#312E81"), Color.parseColor("#FDE68A"))
        NotificationVisualCategory.GENERAL -> Triple(Color.parseColor("#064E3B"), Color.parseColor("#047857"), Color.parseColor("#FDE68A"))
    }
    private fun drawSparkle(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        c.drawPath(Path().apply {
            moveTo(cx, cy - r); quadTo(cx + r * 0.22f, cy - r * 0.22f, cx + r, cy)
            quadTo(cx + r * 0.22f, cy + r * 0.22f, cx, cy + r); quadTo(cx - r * 0.22f, cy + r * 0.22f, cx - r, cy)
            quadTo(cx - r * 0.22f, cy - r * 0.22f, cx, cy - r); close()
        }, p)
    }
    private fun drawGlyph(c: Canvas, cat: NotificationVisualCategory, cx: Float, cy: Float, s: Float, color: Int) {
        val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = (s * 0.14f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val dark = Color.parseColor("#064E3B")
        val dP = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = dark; style = Paint.Style.FILL }
        val nw = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.parseColor("#0F3D5E") }
        when (cat) {
            NotificationVisualCategory.URGENT, NotificationVisualCategory.GENERAL -> {
                c.drawPath(Path().apply { moveTo(cx, cy - s * 0.72f); cubicTo(cx - s * 0.56f, cy - s * 0.72f, cx - s * 0.62f, cy + s * 0.1f, cx - s * 0.74f, cy + s * 0.36f); lineTo(cx + s * 0.74f, cy + s * 0.36f); cubicTo(cx + s * 0.62f, cy + s * 0.1f, cx + s * 0.56f, cy - s * 0.72f, cx, cy - s * 0.72f); close() }, f)
                c.drawCircle(cx, cy - s * 0.76f, s * 0.11f, f); c.drawCircle(cx, cy + s * 0.56f, s * 0.18f, f)
                if (cat == NotificationVisualCategory.URGENT) {
                    val ip = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = dark; style = Paint.Style.STROKE; strokeWidth = (s * 0.16f).coerceAtLeast(2.5f); strokeCap = Paint.Cap.ROUND }
                    c.drawLine(cx, cy - s * 0.36f, cx, cy + s * 0.02f, ip); c.drawCircle(cx, cy + s * 0.2f, (s * 0.09f).coerceAtLeast(2f), dP)
                }
            }
            NotificationVisualCategory.ANNOUNCEMENT -> {
                c.drawPath(Path().apply { moveTo(cx - s * 0.62f, cy - s * 0.22f); lineTo(cx + s * 0.36f, cy - s * 0.58f); lineTo(cx + s * 0.36f, cy + s * 0.58f); lineTo(cx - s * 0.62f, cy + s * 0.22f); close() }, f)
                c.drawRoundRect(RectF(cx - s * 0.42f, cy + s * 0.22f, cx - s * 0.14f, cy + s * 0.72f), s * 0.1f, s * 0.1f, f)
                c.drawLine(cx + s * 0.56f, cy - s * 0.24f, cx + s * 0.76f, cy - s * 0.38f, st); c.drawLine(cx + s * 0.6f, cy, cx + s * 0.82f, cy, st); c.drawLine(cx + s * 0.56f, cy + s * 0.24f, cx + s * 0.76f, cy + s * 0.38f, st)
            }
            NotificationVisualCategory.ATTENDANCE -> {
                c.drawPath(Path().apply { moveTo(cx, cy - s * 0.78f); lineTo(cx + s * 0.66f, cy - s * 0.48f); lineTo(cx + s * 0.6f, cy + s * 0.14f); quadTo(cx + s * 0.42f, cy + s * 0.62f, cx, cy + s * 0.8f); quadTo(cx - s * 0.42f, cy + s * 0.62f, cx - s * 0.6f, cy + s * 0.14f); lineTo(cx - s * 0.66f, cy - s * 0.48f); close() }, f)
                c.drawPath(Path().apply { moveTo(cx - s * 0.3f, cy + s * 0.02f); lineTo(cx - s * 0.06f, cy + s * 0.28f); lineTo(cx + s * 0.34f, cy - s * 0.22f) }, Paint(st).apply { this.color = dark; strokeWidth = (s * 0.18f).coerceAtLeast(3f) })
            }
            NotificationVisualCategory.ABSENCE -> {
                c.drawRoundRect(RectF(cx - s * 0.66f, cy - s * 0.48f, cx + s * 0.66f, cy + s * 0.68f), s * 0.18f, s * 0.18f, st)
                c.drawLine(cx - s * 0.66f, cy - s * 0.14f, cx + s * 0.66f, cy - s * 0.14f, st)
                c.drawLine(cx - s * 0.34f, cy - s * 0.7f, cx - s * 0.34f, cy - s * 0.36f, st); c.drawLine(cx + s * 0.34f, cy - s * 0.7f, cx + s * 0.34f, cy - s * 0.36f, st)
                c.drawLine(cx - s * 0.24f, cy + s * 0.1f, cx + s * 0.24f, cy + s * 0.48f, st); c.drawLine(cx + s * 0.24f, cy + s * 0.1f, cx - s * 0.24f, cy + s * 0.48f, st)
            }
            NotificationVisualCategory.LIVE_BROADCAST -> {
                c.drawRoundRect(RectF(cx - s * 0.22f, cy - s * 0.68f, cx + s * 0.22f, cy + s * 0.14f), s * 0.22f, s * 0.22f, f)
                c.drawArc(RectF(cx - s * 0.44f, cy - s * 0.34f, cx + s * 0.44f, cy + s * 0.36f), 0f, 180f, false, st)
                c.drawLine(cx, cy + s * 0.36f, cx, cy + s * 0.68f, st); c.drawLine(cx - s * 0.28f, cy + s * 0.68f, cx + s * 0.28f, cy + s * 0.68f, st)
                c.drawArc(RectF(cx - s * 0.78f, cy - s * 0.54f, cx + s * 0.78f, cy + s * 0.34f), 145f, 70f, false, st)
                c.drawArc(RectF(cx - s * 0.78f, cy - s * 0.54f, cx + s * 0.78f, cy + s * 0.34f), -35f, 70f, false, st)
            }
            NotificationVisualCategory.TRANSPORT -> {
                c.drawRoundRect(RectF(cx - s * 0.66f, cy - s * 0.52f, cx + s * 0.66f, cy + s * 0.38f), s * 0.2f, s * 0.2f, f)
                c.drawRoundRect(RectF(cx - s * 0.48f, cy - s * 0.34f, cx - s * 0.05f, cy + s * 0.06f), s * 0.08f, s * 0.08f, nw)
                c.drawRoundRect(RectF(cx + s * 0.05f, cy - s * 0.34f, cx + s * 0.48f, cy + s * 0.06f), s * 0.08f, s * 0.08f, nw)
                c.drawCircle(cx - s * 0.38f, cy + s * 0.48f, s * 0.16f, f); c.drawCircle(cx + s * 0.38f, cy + s * 0.48f, s * 0.16f, f)
                c.drawCircle(cx - s * 0.38f, cy + s * 0.48f, s * 0.07f, nw); c.drawCircle(cx + s * 0.38f, cy + s * 0.48f, s * 0.07f, nw)
            }
            NotificationVisualCategory.HOMEWORK -> {
                c.drawPath(Path().apply { moveTo(cx, cy - s * 0.44f); quadTo(cx - s * 0.38f, cy - s * 0.6f, cx - s * 0.72f, cy - s * 0.42f); lineTo(cx - s * 0.72f, cy + s * 0.44f); quadTo(cx - s * 0.38f, cy + s * 0.28f, cx, cy + s * 0.48f); close() }, st)
                c.drawPath(Path().apply { moveTo(cx, cy - s * 0.44f); quadTo(cx + s * 0.38f, cy - s * 0.6f, cx + s * 0.72f, cy - s * 0.42f); lineTo(cx + s * 0.72f, cy + s * 0.44f); quadTo(cx + s * 0.38f, cy + s * 0.28f, cx, cy + s * 0.48f); close() }, st)
                c.drawLine(cx, cy - s * 0.44f, cx, cy + s * 0.48f, st)
            }
            NotificationVisualCategory.GRADES -> {
                c.drawRoundRect(RectF(cx - s * 0.44f, cy - s * 0.66f, cx + s * 0.44f, cy + s * 0.08f), s * 0.16f, s * 0.16f, f)
                c.drawArc(RectF(cx - s * 0.72f, cy - s * 0.52f, cx - s * 0.28f, cy - s * 0.08f), 90f, 180f, false, st)
                c.drawArc(RectF(cx + s * 0.28f, cy - s * 0.52f, cx + s * 0.72f, cy - s * 0.08f), -90f, 180f, false, st)
                c.drawRoundRect(RectF(cx - s * 0.12f, cy + s * 0.06f, cx + s * 0.12f, cy + s * 0.46f), s * 0.05f, s * 0.05f, f)
                c.drawRoundRect(RectF(cx - s * 0.42f, cy + s * 0.46f, cx + s * 0.42f, cy + s * 0.66f), s * 0.09f, s * 0.09f, f)
                drawSparkle(c, cx, cy - s * 0.3f, s * 0.24f, dark)
            }
            NotificationVisualCategory.TUITION_CANTEEN -> {
                c.drawRoundRect(RectF(cx - s * 0.7f, cy - s * 0.44f, cx + s * 0.7f, cy + s * 0.52f), s * 0.2f, s * 0.2f, f)
                c.drawRoundRect(RectF(cx + s * 0.14f, cy - s * 0.12f, cx + s * 0.72f, cy + s * 0.22f), s * 0.12f, s * 0.12f, dP)
                c.drawCircle(cx + s * 0.36f, cy + s * 0.05f, s * 0.09f, f)
            }
            NotificationVisualCategory.MESSAGE -> {
                c.drawRoundRect(RectF(cx - s * 0.72f, cy - s * 0.54f, cx + s * 0.72f, cy + s * 0.34f), s * 0.24f, s * 0.24f, f)
                c.drawPath(Path().apply { moveTo(cx - s * 0.26f, cy + s * 0.3f); lineTo(cx - s * 0.52f, cy + s * 0.68f); lineTo(cx + s * 0.06f, cy + s * 0.3f); close() }, f)
                c.drawCircle(cx - s * 0.3f, cy - s * 0.1f, s * 0.1f, nw); c.drawCircle(cx, cy - s * 0.1f, s * 0.1f, nw); c.drawCircle(cx + s * 0.3f, cy - s * 0.1f, s * 0.1f, nw)
            }
            NotificationVisualCategory.HOLIDAY -> {
                val l = c.saveLayer(cx - s, cy - s, cx + s, cy + s, null)
                c.drawCircle(cx - s * 0.08f, cy, s * 0.62f, f)
                c.drawCircle(cx + s * 0.24f, cy - s * 0.16f, s * 0.54f, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
                c.restoreToCount(l)
                drawSparkle(c, cx + s * 0.44f, cy - s * 0.32f, s * 0.24f, color); drawSparkle(c, cx + s * 0.24f, cy + s * 0.28f, s * 0.14f, color)
            }
        }
    }
}
