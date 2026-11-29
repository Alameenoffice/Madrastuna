package com.example.reading

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Region
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// "مرسم الواحة الإبداعي" — صفحات تلوين حقيقية بمسارات بيزيه مغلقة
// مع ترتيب الطبقات المعتم (Opaque Painter's Order) وحساب Region/Path الدقيق للتعبئة باللمس
// ─────────────────────────────────────────────────────────────────────────────

enum class ColoringTemplate(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val badgeColor: Color
) {
    PALM("palm", "نَخْلَة", "نخيل العراق", Color(0xFF22C55E)),
    FRUITS("fruits", "سَلَّة فَوَاكِه", "فواكه لذيذة", Color(0xFFA855F7)),
    HOUSE("house", "مَنْزِل", "بيت ريفي", Color(0xFF38BDF8)),
    IRAQ_FLAG("iraq_flag", "عَلَم العِرَاق", "وطني الحبيب", Color(0xFFEF4444)),
    BEE("bee", "نَحْلَة", "حرف النون", Color(0xFFFACC15)),
    LION("lion", "أَسَد", "حرف الألف", Color(0xFFF97316))
}

private enum class ColoringTool(val titleAr: String) {
    FILL("تعبئة"),
    BRUSH("فرشاة"),
    ERASER("ممحاة")
}

private data class ColoringBrushStroke(
    val color: Color,
    val widthFraction: Float,
    val points: List<Offset>
)

private val coloringPaletteColors = listOf(
    Color(0xFFEF4444), // أحمر
    Color(0xFFF97316), // برتقالي
    Color(0xFFFACC15), // أصفر
    Color(0xFF22C55E), // أخضر
    Color(0xFF15803D), // أخضر غامق
    Color(0xFF38BDF8), // سماوي
    Color(0xFF2563EB), // أزرق
    Color(0xFF9333EA), // بنفسجي
    Color(0xFFEC4899), // وردي
    Color(0xFF92400E), // بني
    Color(0xFFFDE68A), // رملي
    Color(0xFF1E293B)  // أسود
)

private const val VIRTUAL_GRID = 1000f
private val VIRTUAL_CLIP_REGION = Region(0, 0, 1000, 1000)

/**
 * منطقة تلوين حقيقية مغلقة مبنية بمسار بيزيه (Android Path + Region) على شبكة 1000x1000:
 * - Region.contains(vx, vy) يعطي دقة بكسل كاملة للتعبئة باللمس على أي منحنى بيزيه.
 * - تُرسم بترتيب الطبقات المعتم (تعبئة معتمة أولاً ثم إطار أسود ناعم) فتنعدم أي خطوط متقاطعة داخلية.
 */
private class BezierColoringRegion(
    val id: String,
    val virtualPath: AndroidPath,
    val drawOutline: Boolean = true
) {
    private val hitRegion: Region = Region().apply {
        setPath(virtualPath, VIRTUAL_CLIP_REGION)
    }

    fun containsNormalized(nx: Float, ny: Float): Boolean {
        val ix = (nx * VIRTUAL_GRID).toInt().coerceIn(0, 999)
        val iy = (ny * VIRTUAL_GRID).toInt().coerceIn(0, 999)
        return hitRegion.contains(ix, iy)
    }

    fun buildScaledComposePath(width: Float, height: Float): Path {
        val scaled = AndroidPath(virtualPath)
        val matrix = Matrix().apply {
            setScale(width / VIRTUAL_GRID, height / VIRTUAL_GRID)
        }
        scaled.transform(matrix)
        return scaled.asComposePath()
    }

    fun buildScaledAndroidPath(width: Float, height: Float): AndroidPath {
        val scaled = AndroidPath(virtualPath)
        val matrix = Matrix().apply {
            setScale(width / VIRTUAL_GRID, height / VIRTUAL_GRID)
        }
        scaled.transform(matrix)
        return scaled
    }
}

private fun pathOf(block: AndroidPath.() -> Unit): AndroidPath = AndroidPath().apply(block)

private fun circlePath(cx: Float, cy: Float, r: Float): AndroidPath =
    AndroidPath().apply { addCircle(cx, cy, r, AndroidPath.Direction.CW) }

private fun ovalPath(left: Float, top: Float, right: Float, bottom: Float): AndroidPath =
    AndroidPath().apply { addOval(left, top, right, bottom, AndroidPath.Direction.CW) }

private fun roundRectPath(left: Float, top: Float, right: Float, bottom: Float, rx: Float): AndroidPath =
    AndroidPath().apply { addRoundRect(left, top, right, bottom, rx, rx, AndroidPath.Direction.CW) }

/**
 * ينشئ سعفة نخيل طبيعية مقوّسة ومسنّنة الأطراف تخرج من قمة واحدة (500, 320) بدون تقاطع عشوائي.
 */
private fun palmFrondPath(
    originX: Float,
    originY: Float,
    tipX: Float,
    tipY: Float,
    ctrlUpperX: Float,
    ctrlUpperY: Float,
    ctrlLowerX: Float,
    ctrlLowerY: Float,
    notchOffset: Float
): AndroidPath = pathOf {
    moveTo(originX, originY)
    // الحافة العلوية المقوّسة مع تدرّج لطيف حتى الطرف المدبب
    cubicTo(
        originX + (ctrlUpperX - originX) * 0.55f,
        originY + (ctrlUpperY - originY) * 0.55f,
        ctrlUpperX,
        ctrlUpperY,
        tipX,
        tipY
    )
    // الحافة السفلية المسنّنة بلطف على شكل 3 أسنان ناعمة عائدة للقمة
    val mid1X = tipX + (ctrlLowerX - tipX) * 0.34f
    val mid1Y = tipY + (ctrlLowerY - tipY) * 0.34f
    val mid2X = tipX + (ctrlLowerX - tipX) * 0.68f
    val mid2Y = tipY + (ctrlLowerY - tipY) * 0.68f
    quadTo(mid1X, mid1Y + notchOffset, mid1X - (tipX - originX) * 0.05f, mid1Y - notchOffset * 0.45f)
    quadTo(mid2X, mid2Y + notchOffset * 1.1f, mid2X - (tipX - originX) * 0.05f, mid2Y - notchOffset * 0.35f)
    quadTo(ctrlLowerX, ctrlLowerY + notchOffset * 0.5f, originX, originY)
    close()
}

/**
 * يبني مناطق صفحات التلوين الـ 6 بترتيب الطبقات المعتم (من الخلف إلى الأمام)
 * بحيث تكون كل منطقة قابلة للتلوين باللمس بدقة ومن دون أي خطوط متقاطعة.
 */
private fun buildColoringRegions(template: ColoringTemplate): List<BezierColoringRegion> = when (template) {
    // ─────────────────────────────────────────────────────────────────────────
    // 1. لوحة نخلة: شمس + تلة رملية + جذع منحنٍ + عذوق تمر + 6 سعف نخيل مقوّسة ومسنّنة + تاج القمة
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.PALM -> listOf(
        // الشمس في الزاوية العليا
        BezierColoringRegion("sun", circlePath(165f, 155f, 78f)),
        // تلة رملية ناعمة في الأسفل
        BezierColoringRegion(
            "sand_hill",
            pathOf {
                moveTo(0f, 835f)
                cubicTo(260f, 750f, 720f, 745f, 1000f, 840f)
                lineTo(1000f, 1000f)
                lineTo(0f, 1000f)
                close()
            }
        ),
        // جذع النخلة المنحني قليلاً والمتدرج عرضاً نحو القاعدة
        BezierColoringRegion(
            "trunk",
            pathOf {
                moveTo(466f, 345f)
                cubicTo(452f, 520f, 434f, 675f, 404f, 830f)
                quadTo(500f, 862f, 594f, 830f)
                cubicTo(558f, 670f, 540f, 520f, 534f, 345f)
                close()
            }
        ),
        // عذقا التمر المتدليان أسفل السعف
        BezierColoringRegion(
            "dates_left",
            pathOf {
                moveTo(458f, 368f)
                cubicTo(395f, 385f, 385f, 475f, 432f, 495f)
                cubicTo(465f, 505f, 488f, 455f, 480f, 382f)
                close()
            }
        ),
        BezierColoringRegion(
            "dates_right",
            pathOf {
                moveTo(542f, 368f)
                cubicTo(605f, 385f, 615f, 475f, 568f, 495f)
                cubicTo(535f, 505f, 512f, 455f, 520f, 382f)
                close()
            }
        ),
        // 6 سعف نخيل مقوّسة ومسنّنة الأطراف تخرج من قمة واحدة (500, 330)
        BezierColoringRegion("frond_1", palmFrondPath(500f, 330f, 115f, 495f, 250f, 290f, 285f, 415f, 18f)),
        BezierColoringRegion("frond_2", palmFrondPath(500f, 330f, 885f, 495f, 750f, 290f, 715f, 415f, 18f)),
        BezierColoringRegion("frond_3", palmFrondPath(500f, 330f, 145f, 255f, 315f, 175f, 315f, 295f, 16f)),
        BezierColoringRegion("frond_4", palmFrondPath(500f, 330f, 855f, 255f, 685f, 175f, 685f, 295f, 16f)),
        BezierColoringRegion("frond_5", palmFrondPath(500f, 330f, 350f, 95f, 410f, 145f, 465f, 215f, 14f)),
        BezierColoringRegion("frond_6", palmFrondPath(500f, 330f, 650f, 95f, 590f, 145f, 535f, 215f, 14f)),
        // قلب القمة المعتم لتوحيد مخرج السعف دون أي تقاطع
        BezierColoringRegion("crown_cap", ovalPath(454f, 300f, 546f, 368f))
    )

    // ─────────────────────────────────────────────────────────────────────────
    // 2. لوحة سلة فواكه: مقبض مقوّس + إجاصة + عنقود عنب مرتّب + موزة مقوّسة + تفاحة بإنحناءة وورقة + سلة أمامية معتمة
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.FRUITS -> listOf(
        // مقبض السلة المقوّس في الخلف
        BezierColoringRegion(
            "basket_handle",
            pathOf {
                moveTo(215f, 555f)
                cubicTo(205f, 155f, 795f, 155f, 785f, 555f)
                lineTo(725f, 555f)
                cubicTo(732f, 232f, 268f, 232f, 275f, 555f)
                close()
            }
        ),
        // إجاصة منحنية واضحة على اليمين
        BezierColoringRegion(
            "pear",
            pathOf {
                moveTo(680f, 310f)
                cubicTo(730f, 310f, 742f, 395f, 762f, 455f)
                cubicTo(785f, 525f, 745f, 610f, 665f, 610f)
                cubicTo(585f, 610f, 565f, 520f, 598f, 450f)
                cubicTo(622f, 398f, 635f, 310f, 680f, 310f)
                close()
            }
        ),
        // ورقة الإجاصة
        BezierColoringRegion(
            "pear_leaf",
            pathOf {
                moveTo(682f, 305f)
                cubicTo(710f, 250f, 785f, 255f, 770f, 308f)
                cubicTo(745f, 325f, 705f, 320f, 682f, 305f)
                close()
            }
        ),
        // عنقود عنب مرتّب كمسار منحني موحّد مموّج الحواف (بدون دوائر متقاطعة!)
        BezierColoringRegion(
            "grapes",
            pathOf {
                moveTo(495f, 295f)
                cubicTo(535f, 278f, 588f, 305f, 578f, 348f)
                cubicTo(618f, 372f, 614f, 430f, 578f, 452f)
                cubicTo(604f, 488f, 582f, 545f, 540f, 552f)
                cubicTo(525f, 590f, 470f, 590f, 455f, 552f)
                cubicTo(412f, 545f, 392f, 488f, 418f, 452f)
                cubicTo(382f, 430f, 378f, 372f, 418f, 348f)
                cubicTo(408f, 305f, 455f, 278f, 495f, 295f)
                close()
            }
        ),
        // موزة مقوّسة واضحة المعالم على اليسار
        BezierColoringRegion(
            "banana",
            pathOf {
                moveTo(228f, 338f)
                cubicTo(192f, 465f, 250f, 578f, 385f, 600f)
                cubicTo(308f, 535f, 285f, 448f, 278f, 345f)
                close()
            }
        ),
        // تفاحة بانحناءة علوية واضحة في المقدمة
        BezierColoringRegion(
            "apple",
            pathOf {
                moveTo(395f, 415f)
                cubicTo(335f, 375f, 265f, 430f, 282f, 520f)
                cubicTo(295f, 595f, 365f, 622f, 395f, 602f)
                cubicTo(425f, 622f, 495f, 595f, 508f, 520f)
                cubicTo(525f, 430f, 455f, 375f, 395f, 415f)
                close()
            }
        ),
        // ورقة التفاحة
        BezierColoringRegion(
            "apple_leaf",
            pathOf {
                moveTo(395f, 395f)
                cubicTo(415f, 338f, 488f, 335f, 478f, 388f)
                cubicTo(455f, 406f, 418f, 405f, 395f, 395f)
                close()
            }
        ),
        // جسم السلة المجدولة في المقدمة (معتم يُخفي أسافل الفواكه بنظافة تامة!)
        BezierColoringRegion(
            "basket_body",
            pathOf {
                moveTo(155f, 565f)
                quadTo(500f, 610f, 845f, 565f)
                cubicTo(815f, 755f, 735f, 875f, 650f, 885f)
                lineTo(350f, 885f)
                cubicTo(265f, 875f, 185f, 755f, 155f, 565f)
                close()
            }
        ),
        // حافة السلة العلوية المنحنية البارزة
        BezierColoringRegion(
            "basket_rim",
            pathOf {
                moveTo(135f, 530f)
                quadTo(500f, 576f, 865f, 530f)
                cubicTo(882f, 558f, 880f, 588f, 855f, 595f)
                quadTo(500f, 638f, 145f, 595f)
                cubicTo(120f, 588f, 118f, 558f, 135f, 530f)
                close()
            }
        )
    )

    // ─────────────────────────────────────────────────────────────────────────
    // 3. لوحة منزل ريفي لطيف: شمس + تل عشبي + مدخنة + جدار + سقف قرميدي + باب مقوّس + نوافذ + شجيرة وزهرة
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.HOUSE -> listOf(
        BezierColoringRegion("sun", circlePath(165f, 155f, 72f)),
        BezierColoringRegion(
            "meadow",
            pathOf {
                moveTo(0f, 815f)
                cubicTo(280f, 755f, 720f, 755f, 1000f, 815f)
                lineTo(1000f, 1000f)
                lineTo(0f, 1000f)
                close()
            }
        ),
        // مدخنة خلف السقف
        BezierColoringRegion("chimney", roundRectPath(645f, 200f, 730f, 380f, 12f)),
        // جدران البيت
        BezierColoringRegion("wall", roundRectPath(235f, 435f, 765f, 835f, 18f)),
        // سقف قرميدي مثلث متناسق بامتداد جانبي لطيف
        BezierColoringRegion(
            "roof",
            pathOf {
                moveTo(165f, 465f)
                lineTo(500f, 185f)
                lineTo(835f, 465f)
                quadTo(835f, 488f, 800f, 488f)
                lineTo(200f, 488f)
                quadTo(165f, 488f, 165f, 465f)
                close()
            }
        ),
        // باب خشبي مقوّس
        BezierColoringRegion(
            "door",
            pathOf {
                moveTo(430f, 835f)
                lineTo(430f, 650f)
                cubicTo(430f, 575f, 570f, 575f, 570f, 650f)
                lineTo(570f, 835f)
                close()
            }
        ),
        // نافذتان بإطار مرتب
        BezierColoringRegion("win_left", roundRectPath(275f, 535f, 390f, 655f, 16f)),
        BezierColoringRegion("win_right", roundRectPath(610f, 535f, 725f, 655f, 16f)),
        // شجيرة لطيفة بجانب المنزل
        BezierColoringRegion(
            "bush",
            pathOf {
                moveTo(65f, 845f)
                cubicTo(42f, 765f, 105f, 720f, 145f, 738f)
                cubicTo(168f, 690f, 232f, 695f, 248f, 745f)
                cubicTo(290f, 740f, 305f, 800f, 278f, 845f)
                close()
            }
        ),
        // زهرة جميلة في الجانب الأيمن
        BezierColoringRegion(
            "flower_petals",
            pathOf {
                val fx = 865f
                val fy = 745f
                for (i in 0 until 5) {
                    val a1 = i * 2.0 * PI / 5.0
                    val aMid = (i + 0.5) * 2.0 * PI / 5.0
                    val a2 = (i + 1) * 2.0 * PI / 5.0
                    val p1 = Offset(fx + (cos(a1) * 28f).toFloat(), fy + (sin(a1) * 28f).toFloat())
                    val ctrl = Offset(fx + (cos(aMid) * 82f).toFloat(), fy + (sin(aMid) * 82f).toFloat())
                    val p2 = Offset(fx + (cos(a2) * 28f).toFloat(), fy + (sin(a2) * 28f).toFloat())
                    if (i == 0) moveTo(p1.x, p1.y)
                    quadTo(ctrl.x, ctrl.y, p2.x, p2.y)
                }
                close()
            }
        ),
        BezierColoringRegion("flower_center", circlePath(865f, 745f, 24f))
    )

    // ─────────────────────────────────────────────────────────────────────────
    // 4. لوحة علم العراق المرفرف بموجة ناعمة وثلاثة أشرطة منفردة + سارية متقنة
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.IRAQ_FLAG -> listOf(
        // قاعدة السارية
        BezierColoringRegion("base", roundRectPath(735f, 855f, 925f, 925f, 20f)),
        // سارية العلم
        BezierColoringRegion("pole", roundRectPath(812f, 150f, 852f, 862f, 12f)),
        // قبة السارية الذهبية
        BezierColoringRegion("finial", circlePath(832f, 122f, 36f)),
        // الشريط العلوي المرفرف (الأحمر)
        BezierColoringRegion(
            "stripe_red",
            pathOf {
                moveTo(135f, 210f)
                cubicTo(340f, 145f, 580f, 265f, 812f, 195f)
                lineTo(812f, 365f)
                cubicTo(580f, 435f, 340f, 315f, 135f, 380f)
                close()
            }
        ),
        // الشريط الأوسط المرفرف (الأبيض مع عبارة الله أكبر)
        BezierColoringRegion(
            "stripe_white",
            pathOf {
                moveTo(135f, 380f)
                cubicTo(340f, 315f, 580f, 435f, 812f, 365f)
                lineTo(812f, 535f)
                cubicTo(580f, 605f, 340f, 485f, 135f, 550f)
                close()
            }
        ),
        // الشريط السفلي المرفرف (الأسود)
        BezierColoringRegion(
            "stripe_black",
            pathOf {
                moveTo(135f, 550f)
                cubicTo(340f, 485f, 580f, 605f, 812f, 535f)
                lineTo(812f, 705f)
                cubicTo(580f, 775f, 340f, 655f, 135f, 720f)
                close()
            }
        )
    )

    // ─────────────────────────────────────────────────────────────────────────
    // 5. لوحة نحلة طفولية جميلة: أجنحة مقوّسة + جسم مقسّم لأشرطة نظيفة + رأس مبتسم + وردة
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.BEE -> listOf(
        // الجناح الخلفي والأمامي المقوّسان
        BezierColoringRegion(
            "wing_back",
            pathOf {
                moveTo(465f, 435f)
                cubicTo(450f, 175f, 685f, 130f, 705f, 295f)
                cubicTo(718f, 395f, 590f, 455f, 465f, 435f)
                close()
            }
        ),
        BezierColoringRegion(
            "wing_front",
            pathOf {
                moveTo(435f, 435f)
                cubicTo(285f, 175f, 495f, 115f, 545f, 268f)
                cubicTo(575f, 360f, 520f, 440f, 435f, 435f)
                close()
            }
        ),
        // ذيل النحلة المدبب الصغير
        BezierColoringRegion(
            "stinger",
            pathOf {
                moveTo(765f, 545f)
                lineTo(862f, 575f)
                lineTo(765f, 608f)
                close()
            }
        ),
        // جسم النحلة البيضاوي مقسّم إلى 4 أشرطة متناسقة متجاورة بدون تقاطع خطوط!
        BezierColoringRegion(
            "body_band_1",
            pathOf {
                moveTo(340f, 435f)
                quadTo(415f, 405f, 465f, 402f)
                quadTo(445f, 575f, 465f, 748f)
                quadTo(415f, 745f, 340f, 715f)
                cubicTo(300f, 625f, 300f, 525f, 340f, 435f)
                close()
            }
        ),
        BezierColoringRegion(
            "body_band_2",
            pathOf {
                moveTo(465f, 402f)
                quadTo(525f, 398f, 575f, 408f)
                quadTo(555f, 575f, 575f, 742f)
                quadTo(525f, 752f, 465f, 748f)
                quadTo(445f, 575f, 465f, 402f)
                close()
            }
        ),
        BezierColoringRegion(
            "body_band_3",
            pathOf {
                moveTo(575f, 408f)
                quadTo(638f, 420f, 682f, 448f)
                quadTo(662f, 575f, 682f, 702f)
                quadTo(638f, 730f, 575f, 742f)
                quadTo(555f, 575f, 575f, 408f)
                close()
            }
        ),
        BezierColoringRegion(
            "body_band_4",
            pathOf {
                moveTo(682f, 448f)
                cubicTo(795f, 505f, 795f, 645f, 682f, 702f)
                quadTo(662f, 575f, 682f, 448f)
                close()
            }
        ),
        // رأس النحلة المبتسم في المقدمة
        BezierColoringRegion("head", circlePath(275f, 565f, 132f)),
        // وردة لطيفة في الزاوية السفلى
        BezierColoringRegion(
            "flower_petals",
            pathOf {
                val fx = 815f
                val fy = 835f
                for (i in 0 until 6) {
                    val a1 = i * 2.0 * PI / 6.0
                    val aMid = (i + 0.5) * 2.0 * PI / 6.0
                    val a2 = (i + 1) * 2.0 * PI / 6.0
                    val p1 = Offset(fx + (cos(a1) * 32f).toFloat(), fy + (sin(a1) * 32f).toFloat())
                    val ctrl = Offset(fx + (cos(aMid) * 95f).toFloat(), fy + (sin(aMid) * 95f).toFloat())
                    val p2 = Offset(fx + (cos(a2) * 32f).toFloat(), fy + (sin(a2) * 32f).toFloat())
                    if (i == 0) moveTo(p1.x, p1.y)
                    quadTo(ctrl.x, ctrl.y, p2.x, p2.y)
                }
                close()
            }
        ),
        BezierColoringRegion("flower_center", circlePath(815f, 835f, 30f))
    )

    // ─────────────────────────────────────────────────────────────────────────
    // 6. لوحة أسد لطيف: جسم وذيل + لبدة زهرية موحدة + أذنان + وجه وخطم + قدمان
    // ─────────────────────────────────────────────────────────────────────────
    ColoringTemplate.LION -> listOf(
        // خصلة ذيل الأسد
        BezierColoringRegion(
            "tail_tuft",
            pathOf {
                moveTo(760f, 680f)
                cubicTo(845f, 600f, 920f, 650f, 885f, 725f)
                cubicTo(855f, 775f, 775f, 750f, 760f, 680f)
                close()
            }
        ),
        // جسم الأسد الجالس
        BezierColoringRegion(
            "body",
            pathOf {
                moveTo(320f, 610f)
                cubicTo(255f, 735f, 285f, 885f, 385f, 895f)
                lineTo(615f, 895f)
                cubicTo(715f, 885f, 745f, 735f, 680f, 610f)
                close()
            }
        ),
        // لبدة الأسد المتصلة كزهرة ناعمة واحدة (بدون دوائر متقاطعة)
        BezierColoringRegion(
            "mane",
            pathOf {
                val mx = 500f
                val my = 410f
                val count = 12
                for (i in 0 until count) {
                    val a1 = i * 2.0 * PI / count
                    val aMid = (i + 0.5) * 2.0 * PI / count
                    val a2 = (i + 1) * 2.0 * PI / count
                    val p1 = Offset(mx + (cos(a1) * 220f).toFloat(), my + (sin(a1) * 220f).toFloat())
                    val ctrl = Offset(mx + (cos(aMid) * 320f).toFloat(), my + (sin(aMid) * 320f).toFloat())
                    val p2 = Offset(mx + (cos(a2) * 220f).toFloat(), my + (sin(a2) * 220f).toFloat())
                    if (i == 0) moveTo(p1.x, p1.y)
                    quadTo(ctrl.x, ctrl.y, p2.x, p2.y)
                }
                close()
            }
        ),
        BezierColoringRegion("ear_left", circlePath(322f, 240f, 66f)),
        BezierColoringRegion("ear_right", circlePath(678f, 240f, 66f)),
        BezierColoringRegion("face", circlePath(500f, 415f, 178f)),
        BezierColoringRegion("muzzle", ovalPath(402f, 445f, 598f, 558f)),
        BezierColoringRegion("paw_left", ovalPath(305f, 812f, 445f, 922f)),
        BezierColoringRegion("paw_right", ovalPath(555f, 812f, 695f, 922f))
    )
}

private const val COLORING_PREFS_NAME = "reading_oasis_coloring_studio_v2"

private fun loadSavedRegionColors(context: Context, templateId: String): Map<String, Color> {
    val prefs = context.getSharedPreferences(COLORING_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString("fills_$templateId", null).orEmpty()
    if (raw.isBlank()) return emptyMap()
    val result = mutableMapOf<String, Color>()
    raw.split(";").forEach { entry ->
        val parts = entry.split("=")
        if (parts.size == 2) {
            parts[1].toIntOrNull()?.let { argb ->
                result[parts[0]] = Color(argb)
            }
        }
    }
    return result
}

private fun saveArtworkToDiskAndPrefs(
    context: Context,
    template: ColoringTemplate,
    regions: List<BezierColoringRegion>,
    regionColors: Map<String, Color>,
    strokes: List<ColoringBrushStroke>
) {
    val prefs = context.getSharedPreferences(COLORING_PREFS_NAME, Context.MODE_PRIVATE)
    val serialized = regionColors.entries.joinToString(";") { (k, v) -> "$k=${v.toArgb()}" }
    prefs.edit()
        .putString("fills_${template.id}", serialized)
        .putBoolean("saved_${template.id}", true)
        .apply()

    runCatching {
        val dir = File(context.filesDir, "reading_artworks").apply { mkdirs() }
        val file = File(dir, "artwork_${template.id}.png")
        val sizePx = 640
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.WHITE)

        val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.FILL }
        val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = 6f
            color = android.graphics.Color.parseColor("#1E293B")
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }

        // حفظ بترتيب الطبقات المعتم
        regions.forEach { reg ->
            val scaled = reg.buildScaledAndroidPath(sizePx.toFloat(), sizePx.toFloat())
            fillPaint.color = (regionColors[reg.id] ?: Color.White).toArgb()
            c.drawPath(scaled, fillPaint)
            if (reg.drawOutline) {
                c.drawPath(scaled, strokePaint)
            }
        }

        strokes.forEach { st ->
            if (st.points.size >= 2) {
                val bp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    color = st.color.toArgb()
                    strokeWidth = st.widthFraction * sizePx
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                val p = AndroidPath()
                st.points.forEachIndexed { i, pt ->
                    if (i == 0) p.moveTo(pt.x * sizePx, pt.y * sizePx) else p.lineTo(pt.x * sizePx, pt.y * sizePx)
                }
                c.drawPath(p, bp)
            }
        }

        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bmp.recycle()
    }
}

@Composable
fun ReadingColoringStudioScreen(
    progress: ReadingProgressState,
    engine: ReadingAudioAndProgressEngine,
    soundSettings: ReadingSoundSettings,
    onOpenSoundSettings: () -> Unit,
    onBackToMap: () -> Unit
) {
    val context = LocalContext.current
    val coloringScreenToken = remember(engine) { engine.registerActiveScreen() }
    var activeTemplate by remember { mutableStateOf(ColoringTemplate.PALM) }

    DisposableEffect(coloringScreenToken) {
        onDispose { engine.stopAllOasisAudioOnDispose(coloringScreenToken) }
    }
    var activeTool by remember { mutableStateOf(ColoringTool.FILL) }
    var selectedColor by remember { mutableStateOf(coloringPaletteColors[3]) }

    val regions = remember(activeTemplate) { buildColoringRegions(activeTemplate) }
    val regionColors = remember(activeTemplate) {
        mutableStateMapOf<String, Color>().apply {
            putAll(loadSavedRegionColors(context, activeTemplate.id))
        }
    }
    val brushStrokes = remember(activeTemplate) { mutableStateListOf<ColoringBrushStroke>() }
    val activeDragPoints = remember(activeTemplate) { mutableStateListOf<Offset>() }

    var showCelebration by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf("") }

    LaunchedEffect(showCelebration) {
        if (showCelebration) {
            delay(2500L)
            showCelebration = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF7ED),
                        Color(0xFFFEFCE8),
                        Color(0xFFF0F9FF)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            OasisStatusBarSafeShield(
                backgroundColor = Color(0xFFFFF7ED),
                extraBuffer = 4.dp
            )

            // الشريط العلوي للمرسم
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayfulBouncyButton(
                    onClick = {
                        engine.stopAllOasisAudio()
                        engine.playTapPop()
                        onBackToMap()
                    },
                    backgroundColor = ReadingColors.CoralOrange,
                    shadowColor = ReadingColors.CoralShadow,
                    cornerRadius = 18.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    testTagValue = "coloring_back_to_map_btn"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayfulBackArrowIcon(tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = "الخريطة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "مرسم الواحة الإبداعي",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = ReadingColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "لوّن واحفظ إبداعك واربح نجوماً",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = ReadingColors.InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayfulBouncyButton(
                        onClick = onOpenSoundSettings,
                        backgroundColor = if (soundSettings.bgMusicEnabled) ReadingColors.SkyBlue else Color.White,
                        shadowColor = if (soundSettings.bgMusicEnabled) ReadingColors.SkyBlueShadow else Color(0xFFCBD5E1),
                        cornerRadius = 16.dp,
                        lipDepth = 3.dp,
                        contentPadding = PaddingValues(6.dp),
                        modifier = Modifier.size(48.dp),
                        testTagValue = "coloring_sound_settings_btn"
                    ) {
                        PlayfulSoundSettingsIcon(
                            musicActive = soundSettings.bgMusicEnabled,
                            tint = if (soundSettings.bgMusicEnabled) Color.White else ReadingColors.SkyBlueShadow,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    ReadingStarCountBadge(
                        stars = progress.totalStars,
                        testTagValue = "coloring_stars_badge"
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // شريط اختيار صفحات التلوين الـ 6
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColoringTemplate.entries.forEach { tpl ->
                        val isSelected = activeTemplate == tpl
                        PlayfulBouncyButton(
                            onClick = {
                                engine.playTapPop()
                                activeTemplate = tpl
                                engine.speak(tpl.titleAr)
                            },
                            backgroundColor = if (isSelected) tpl.badgeColor else Color.White,
                            shadowColor = if (isSelected) ReadingColors.InkDark.copy(alpha = 0.25f) else Color(0xFFCBD5E1),
                            cornerRadius = 18.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            testTagValue = "coloring_tpl_${tpl.id}"
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = tpl.titleAr,
                                    fontFamily = ReadingTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (isSelected && tpl != ColoringTemplate.BEE) Color.White else ReadingColors.InkDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = tpl.subtitleAr,
                                    fontFamily = ReadingTajawalFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = if (isSelected && tpl != ColoringTemplate.BEE) Color.White.copy(alpha = 0.9f) else ReadingColors.InkSoft,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // لوحة صفحة التلوين (مقصوصة بدقة داخل الإطار مع ترتيب الطبقات المعتم)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(3.dp, activeTemplate.badgeColor.copy(alpha = 0.65f)),
                    shadowElevation = 7.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.04f)
                        .clip(RoundedCornerShape(28.dp))
                        .testTag("coloring_canvas_surface")
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(26.dp))
                            .clipToBounds()
                            .background(Color.White)
                            .pointerInput(activeTemplate, activeTool, selectedColor) {
                                detectTapGestures { pos ->
                                    val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    // البحث من الطبقة الأمامية إلى الخلفية بحساب Region الحقيقي
                                    val hit = regions.lastOrNull { it.containsNormalized(nx, ny) }
                                    if (hit != null) {
                                        if (activeTool == ColoringTool.ERASER) {
                                            regionColors.remove(hit.id)
                                            engine.playTapPop()
                                        } else if (activeTool == ColoringTool.FILL) {
                                            regionColors[hit.id] = selectedColor
                                            engine.playTapPop()
                                        }
                                    }
                                }
                            }
                            .pointerInput(activeTemplate, activeTool, selectedColor) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        if (activeTool == ColoringTool.BRUSH || activeTool == ColoringTool.ERASER) {
                                            activeDragPoints.clear()
                                            activeDragPoints.add(
                                                Offset(
                                                    (start.x / size.width.toFloat()).coerceIn(0f, 1f),
                                                    (start.y / size.height.toFloat()).coerceIn(0f, 1f)
                                                )
                                            )
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (activeTool == ColoringTool.BRUSH || activeTool == ColoringTool.ERASER) {
                                            change.consume()
                                            activeDragPoints.add(
                                                Offset(
                                                    (change.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                                    (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                                )
                                            )
                                        }
                                    },
                                    onDragEnd = {
                                        if (activeDragPoints.size >= 2) {
                                            val strokeColor = if (activeTool == ColoringTool.ERASER) Color.White else selectedColor
                                            val widthFrac = if (activeTool == ColoringTool.ERASER) 0.055f else 0.036f
                                            brushStrokes.add(
                                                ColoringBrushStroke(
                                                    color = strokeColor,
                                                    widthFraction = widthFrac,
                                                    points = activeDragPoints.toList()
                                                )
                                            )
                                        }
                                        activeDragPoints.clear()
                                    },
                                    onDragCancel = { activeDragPoints.clear() }
                                )
                            }
                    ) {
                        clipRect {
                            val outlineColor = Color(0xFF1E293B)
                            val outlineStyle = Stroke(
                                width = (size.minDimension * 0.0085f).coerceIn(4.5f, 7.5f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )

                            // 1. رسم كل منطقة بترتيب الطبقات المعتم (Opaque Painter's Order):
                            // تعبئة معتمة أولاً (أبيض أو لون الطفل) ثم الإطار الأسود الدائري الناعم فوقها مباشرة
                            regions.forEach { reg ->
                                val composePath = reg.buildScaledComposePath(size.width, size.height)
                                val fillColor = regionColors[reg.id] ?: Color.White
                                drawPath(path = composePath, color = fillColor)
                                if (reg.drawOutline) {
                                    drawPath(path = composePath, color = outlineColor, style = outlineStyle)
                                }
                            }

                            // 2. خطوط الفرشاة الحرة (مقصوصة داخل حدود اللوحة فقط)
                            brushStrokes.forEach { stroke ->
                                drawNormalizedBrushStroke(stroke.points, stroke.color, stroke.widthFraction)
                            }
                            if (activeDragPoints.size >= 2) {
                                val liveCol = if (activeTool == ColoringTool.ERASER) Color.White else selectedColor
                                val liveWidth = if (activeTool == ColoringTool.ERASER) 0.055f else 0.036f
                                drawNormalizedBrushStroke(activeDragPoints, liveCol, liveWidth)
                            }

                            // 3. تفاصيل الخطوط الداخلية الزخرفية (قشور النخلة، جدائل السلة، أشعة الشمس، "الله أكبر"، وجه النحلة/الأسد)
                            drawColoringBookLineDetails(activeTemplate)
                        }
                    }
                }

                // شريط الألوان الزاهية
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        coloringPaletteColors.forEachIndexed { idx, col ->
                            val isSelected = selectedColor == col && activeTool != ColoringTool.ERASER
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 48.dp else 42.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .testTag("coloring_swatch_$idx")
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        engine.playTapPop()
                                        selectedColor = col
                                        if (activeTool == ColoringTool.ERASER) {
                                            activeTool = ColoringTool.FILL
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.88f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // شريط أدوات المرسم (تعبئة باللمس / فرشاة / ممحاة / مسح)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val toolItems = listOf(
                        Triple(ColoringTool.FILL, ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
                        Triple(ColoringTool.BRUSH, ReadingColors.BerryPurple, ReadingColors.BerryShadow),
                        Triple(ColoringTool.ERASER, ReadingColors.CoralOrange, ReadingColors.CoralShadow)
                    )
                    toolItems.forEach { (tool, bg, shadow) ->
                        val isSelected = activeTool == tool
                        PlayfulBouncyButton(
                            onClick = {
                                engine.playTapPop()
                                activeTool = tool
                            },
                            backgroundColor = if (isSelected) bg else Color.White,
                            shadowColor = if (isSelected) shadow else Color(0xFFCBD5E1),
                            cornerRadius = 18.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f),
                            testTagValue = "coloring_tool_${tool.name.lowercase()}"
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ColoringToolVectorIcon(
                                    tool = tool,
                                    tint = if (isSelected) Color.White else shadow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tool.titleAr,
                                    fontFamily = ReadingTajawalFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) Color.White else ReadingColors.InkDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    PlayfulBouncyButton(
                        onClick = {
                            engine.playTapPop()
                            regionColors.clear()
                            brushStrokes.clear()
                        },
                        backgroundColor = Color.White,
                        shadowColor = Color(0xFFCBD5E1),
                        cornerRadius = 18.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        testTagValue = "coloring_clear_all_btn"
                    ) {
                        Text(
                            text = "مسح",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = ReadingColors.CoralShadow,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // زر حفظ الإبداع وربح نجمة
                PlayfulBouncyButton(
                    onClick = {
                        val hasColored = regionColors.isNotEmpty() || brushStrokes.isNotEmpty()
                        if (!hasColored) {
                            engine.playGentleTryAgain()
                            feedbackBanner = "لوّن الرسم بألوانك الجميلة أولاً قبل الحفظ!"
                            showCelebration = true
                        } else {
                            saveArtworkToDiskAndPrefs(
                                context = context,
                                template = activeTemplate,
                                regions = regions,
                                regionColors = regionColors.toMap(),
                                strokes = brushStrokes.toList()
                            )
                            val awarded = engine.awardStarsOnce("coloring_studio_${activeTemplate.id}", 1)
                            if (awarded) {
                                engine.playVictoryFanfare()
                                feedbackBanner = "إبداع مذهل! حُفظت لوحة (${activeTemplate.titleAr}) وربحت نجمة ذهبية"
                            } else {
                                engine.playSuccessChime()
                                feedbackBanner = "رائع يا فنان! تم تحديث وحفظ لوحة (${activeTemplate.titleAr})"
                            }
                            engine.speakSequence("رائع جداً!", activeTemplate.titleAr)
                            showCelebration = true
                        }
                    },
                    backgroundColor = ReadingColors.MeadowGreen,
                    shadowColor = ReadingColors.MeadowShadow,
                    cornerRadius = 22.dp,
                    lipDepth = 5.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
                    modifier = Modifier.fillMaxWidth(),
                    testTagValue = "coloring_save_artwork_btn"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayfulStarIcon(filled = true, modifier = Modifier.size(22.dp))
                        Text(
                            text = "حفظ إبداعي وربح نجمة",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (showCelebration) {
            if (regionColors.isNotEmpty() || brushStrokes.isNotEmpty()) {
                KidsCelebrationCanvas(
                    visible = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (feedbackBanner.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ReadingColors.SunYellow,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                ) {
                    Text(
                        text = feedbackBanner,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = ReadingColors.InkDark,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawNormalizedBrushStroke(
    points: List<Offset>,
    color: Color,
    widthFraction: Float
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x * size.width, points.first().y * size.height)
        for (i in 1 until points.size) {
            val prev = Offset(points[i - 1].x * size.width, points[i - 1].y * size.height)
            val curr = Offset(points[i].x * size.width, points[i].y * size.height)
            val mid = Offset((prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
            quadraticTo(prev.x, prev.y, mid.x, mid.y)
        }
        lineTo(points.last().x * size.width, points.last().y * size.height)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = widthFraction * size.minDimension,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * تفاصيل فنية خفيفة من صفحات التلوين (أشعة شمس مرتبة، قشور جذع النخلة، جدائل السلة، عبارة الله أكبر، ملامح الوجه)
 * مرسومة بنظافة دون أي خطوط متقاطعة مزعجة.
 */
private fun DrawScope.drawColoringBookLineDetails(template: ColoringTemplate) {
    val w = size.width
    val h = size.height
    val ink = Color(0xFF1E293B)
    val fineStroke = Stroke(width = (size.minDimension * 0.0055f).coerceIn(3f, 5f), cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun p(nx: Float, ny: Float) = Offset(nx * w, ny * h)

    when (template) {
        ColoringTemplate.PALM -> {
            // أشعة الشمس المرتّبة حول دائرة الشمس
            val sc = p(0.165f, 0.155f)
            val rIn = size.minDimension * 0.102f
            val rOut = size.minDimension * 0.140f
            for (i in 0 until 8) {
                val a = i * (PI / 4.0)
                drawLine(
                    color = ink,
                    start = Offset(sc.x + (cos(a) * rIn).toFloat(), sc.y + (sin(a) * rIn).toFloat()),
                    end = Offset(sc.x + (cos(a) * rOut).toFloat(), sc.y + (sin(a) * rOut).toFloat()),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
            }
            // قشور متدرجة ناعمة داخل جذع النخلة
            val barkYs = listOf(0.45f, 0.53f, 0.61f, 0.69f, 0.77f)
            barkYs.forEachIndexed { idx, y ->
                val halfSpan = 0.036f + idx * 0.009f
                val barkArc = Path().apply {
                    moveTo((0.50f - halfSpan) * w, y * h)
                    quadraticTo(0.50f * w, (y + 0.025f) * h, (0.50f + halfSpan) * w, y * h)
                }
                drawPath(barkArc, ink, style = fineStroke)
            }
        }

        ColoringTemplate.FRUITS -> {
            // خطوط جدائل السلة المنسوجة داخل جسم السلة فقط
            for (y in listOf(0.66f, 0.74f, 0.81f)) {
                val inset = if (y > 0.78f) 0.27f else if (y > 0.70f) 0.22f else 0.19f
                val weave = Path().apply {
                    moveTo(inset * w, y * h)
                    quadraticTo(0.50f * w, (y + 0.03f) * h, (1f - inset) * w, y * h)
                }
                drawPath(weave, ink, style = fineStroke)
            }
            for (x in listOf(0.34f, 0.50f, 0.66f)) {
                drawLine(ink, p(x, 0.61f), p(x, 0.875f), 3.6f, StrokeCap.Round)
            }
            // ساق التفاحة والإجاصة
            drawLine(ink, p(0.395f, 0.415f), p(0.395f, 0.365f), 4.5f, StrokeCap.Round)
            drawLine(ink, p(0.680f, 0.310f), p(0.680f, 0.265f), 4.5f, StrokeCap.Round)
        }

        ColoringTemplate.HOUSE -> {
            // أشعة الشمس
            val sc = p(0.165f, 0.155f)
            val rIn = size.minDimension * 0.095f
            val rOut = size.minDimension * 0.130f
            for (i in 0 until 8) {
                val a = i * (PI / 4.0)
                drawLine(
                    color = ink,
                    start = Offset(sc.x + (cos(a) * rIn).toFloat(), sc.y + (sin(a) * rIn).toFloat()),
                    end = Offset(sc.x + (cos(a) * rOut).toFloat(), sc.y + (sin(a) * rOut).toFloat()),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            // تقاطع زجاج النافذتين ومقبض الباب وساق الزهرة
            drawLine(ink, p(0.332f, 0.535f), p(0.332f, 0.655f), 3.6f)
            drawLine(ink, p(0.275f, 0.595f), p(0.390f, 0.595f), 3.6f)
            drawLine(ink, p(0.668f, 0.535f), p(0.668f, 0.655f), 3.6f)
            drawLine(ink, p(0.610f, 0.595f), p(0.725f, 0.595f), 3.6f)
            drawCircle(ink, size.minDimension * 0.011f, p(0.462f, 0.725f))
            drawLine(ink, p(0.865f, 0.785f), p(0.865f, 0.880f), 4.5f, StrokeCap.Round)
        }

        ColoringTemplate.IRAQ_FLAG -> {
            // عبارة "الله أكبر" بالخط العربي الواضح وسط الشريط الأوسط المرفرف
            drawIntoCanvas { canvas ->
                val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#15803D")
                    textAlign = AndroidPaint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = size.minDimension * 0.088f
                }
                val fm = textPaint.fontMetrics
                val cy = h * 0.468f - (fm.ascent + fm.descent) / 2f
                canvas.nativeCanvas.drawText("الله أكبر", w * 0.475f, cy, textPaint)
            }
        }

        ColoringTemplate.BEE -> {
            // قرنا استشعار ووجه النحلة المبتسم اللطيف
            val antL = Path().apply {
                moveTo(0.22f * w, 0.44f * h)
                quadraticTo(0.16f * w, 0.34f * h, 0.11f * w, 0.36f * h)
            }
            val antR = Path().apply {
                moveTo(0.29f * w, 0.43f * h)
                quadraticTo(0.27f * w, 0.32f * h, 0.23f * w, 0.32f * h)
            }
            drawPath(antL, ink, style = fineStroke)
            drawPath(antR, ink, style = fineStroke)
            drawCircle(ink, size.minDimension * 0.014f, p(0.11f, 0.36f))
            drawCircle(ink, size.minDimension * 0.014f, p(0.23f, 0.32f))
            // عينان وابتسامة
            drawCircle(ink, size.minDimension * 0.018f, p(0.225f, 0.545f))
            drawCircle(Color.White, size.minDimension * 0.006f, p(0.220f, 0.538f))
            val smile = Path().apply {
                moveTo(0.195f * w, 0.605f * h)
                quadraticTo(0.245f * w, 0.655f * h, 0.295f * w, 0.605f * h)
            }
            drawPath(smile, ink, style = fineStroke)
        }

        ColoringTemplate.LION -> {
            // ذيل الأسد المنحني وملامح الوجه
            val tail = Path().apply {
                moveTo(0.71f * w, 0.78f * h)
                quadraticTo(0.81f * w, 0.79f * h, 0.80f * w, 0.72f * h)
            }
            drawPath(tail, ink, style = fineStroke)
            drawCircle(ink, size.minDimension * 0.020f, p(0.43f, 0.39f))
            drawCircle(ink, size.minDimension * 0.020f, p(0.57f, 0.39f))
            val nose = Path().apply {
                moveTo(0.47f * w, 0.47f * h)
                lineTo(0.53f * w, 0.47f * h)
                lineTo(0.50f * w, 0.505f * h)
                close()
            }
            drawPath(nose, ink)
            val smile = Path().apply {
                moveTo(0.45f * w, 0.52f * h)
                quadraticTo(0.50f * w, 0.555f * h, 0.55f * w, 0.52f * h)
            }
            drawPath(smile, ink, style = fineStroke)
        }
    }
}

@Composable
private fun ColoringToolVectorIcon(
    tool: ColoringTool,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (tool) {
            ColoringTool.FILL -> {
                val bucket = Path().apply {
                    moveTo(w * 0.26f, h * 0.36f)
                    lineTo(w * 0.66f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.74f)
                    close()
                }
                drawPath(bucket, tint)
                val drop = Path().apply {
                    moveTo(w * 0.22f, h * 0.52f)
                    quadraticTo(w * 0.34f, h * 0.78f, w * 0.22f, h * 0.88f)
                    quadraticTo(w * 0.10f, h * 0.78f, w * 0.22f, h * 0.52f)
                    close()
                }
                drawPath(drop, tint)
            }
            ColoringTool.BRUSH -> {
                drawLine(tint, Offset(w * 0.82f, h * 0.16f), Offset(w * 0.38f, h * 0.60f), w * 0.18f, StrokeCap.Round)
                val tip = Path().apply {
                    moveTo(w * 0.38f, h * 0.60f)
                    quadraticTo(w * 0.14f, h * 0.68f, w * 0.14f, h * 0.88f)
                    quadraticTo(w * 0.38f, h * 0.88f, w * 0.46f, h * 0.68f)
                    close()
                }
                drawPath(tip, tint)
            }
            ColoringTool.ERASER -> {
                val eraser = Path().apply {
                    moveTo(w * 0.28f, h * 0.64f)
                    lineTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.88f, h * 0.44f)
                    lineTo(w * 0.54f, h * 0.84f)
                    close()
                }
                drawPath(eraser, tint)
                drawLine(tint, Offset(w * 0.16f, h * 0.86f), Offset(w * 0.86f, h * 0.86f), 4f, StrokeCap.Round)
            }
        }
    }
}
