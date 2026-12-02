package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mathoasis.DualOasisEdgeToEdgeBanner
import com.example.quranoasis.HudhudMascot3D
import com.example.quranoasis.HudhudMood
import com.example.quranoasis.QuranGoldenStar3DIcon
import com.example.quranoasis.QuranOasisProgressStore
import com.example.ui.theme.ArabicFontLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * كتلة الواحات البانورامية الموحّدة بعرض الشاشة الكامل (Edge-to-Edge):
 * - القسم العلوي (بعرض الشاشة الكامل): «واحة القرآن الكريم والآداب» بتدرّج زمردي ملكي وزخرفة إسلامية خفيفة
 *   وشخصية هُدهُد الـ 3D وشارة النجوم المتناسقة، وينتهي بتموّج أفقي انسيابي (Wave Divider) بخط لمعان ذهبي-لؤلؤي وظل 3D خفيف.
 * - القسم السفلي (مقسوم نصفين بتموّج S عمودي): «واحة القراءة الذكية» يميناً و«واحة الرياضيات الذكية» يساراً
 *   بالتحام بانورامي كامل دون أي فراغ أبيض بينهما ودون أي تداخل في مناطق اللمس.
 */
@Composable
fun TripleOasisPanoramicEdgeToEdgeBanner(
    schoolCode: String,
    studentId: String,
    isDarkMode: Boolean,
    onOpenQuranOasis: () -> Unit,
    onOpenReadingOasis: () -> Unit,
    onOpenMathOasis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveSchool = schoolCode.ifBlank { "default_school" }
    val effectiveStudent = studentId.ifBlank { "guest_student" }

    val quranRevision by QuranOasisProgressStore.progressRevision.collectAsState()
    LaunchedEffect(effectiveSchool, effectiveStudent) {
        QuranOasisProgressStore.refreshFromCloudIfAvailable(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }
    val quranStars = remember(effectiveSchool, effectiveStudent, quranRevision) {
        QuranOasisProgressStore.loadCachedTotalStars(
            context = context,
            schoolCode = effectiveSchool,
            studentId = effectiveStudent
        )
    }

    val quranInteraction = remember { MutableInteractionSource() }
    val isQuranPressed by quranInteraction.collectIsPressedAsState()
    val quranContentScale by animateFloatAsState(
        targetValue = if (isQuranPressed) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "panoramic_quran_scale"
    )

    val tajawal = ArabicFontLoader.cachedFontFamily

    // أبعاد التداخل الانسيابي: القسم العلوي يتداخل بموجة ناعمة فوق الحافة العليا للواحتين أسفله دون أي فراغ أو قصّ
    val bottomBannerTopOffset = 116.dp
    val quranWaveCanvasHeight = 132.dp
    val quranTouchHeight = 116.dp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProvideTextStyle(
            value = MaterialTheme.typography.bodyMedium.copy(fontFamily = tajawal)
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("triple_oasis_panoramic_banner")
            ) {
                // 1) القسم السفلي المتّصل: واحة القراءة الذكية يميناً + واحة الرياضيات الذكية يساراً
                DualOasisEdgeToEdgeBanner(
                    schoolCode = effectiveSchool,
                    studentId = effectiveStudent,
                    onOpenReadingOasis = onOpenReadingOasis,
                    onOpenMathOasis = onOpenMathOasis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = bottomBannerTopOffset)
                )

                // 2) الخلفية البانورامية الـ 3D للقسم العلوي «واحة القرآن الكريم والآداب» + التموّج الأفقي الانسيابي
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(quranWaveCanvasHeight)
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBaseY = h - 11.dp.toPx()
                    val waveAmp = 6.5.dp.toPx()

                    // منحنى التموّج الأفقي الناعم (cubicTo) الممتد من أقصى اليسار إلى أقصى اليمين
                    fun buildWaveLinePath(verticalShift: Float = 0f): Path = Path().apply {
                        val base = waveBaseY + verticalShift
                        moveTo(0f, base + waveAmp * 0.25f)
                        cubicTo(
                            w * 0.18f, base - waveAmp * 1.15f,
                            w * 0.34f, base + waveAmp * 1.10f,
                            w * 0.50f, base
                        )
                        cubicTo(
                            w * 0.66f, base - waveAmp * 1.10f,
                            w * 0.82f, base + waveAmp * 1.15f,
                            w, base - waveAmp * 0.20f
                        )
                    }

                    val quranFillPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, waveBaseY - waveAmp * 0.20f)
                        cubicTo(
                            w * 0.82f, waveBaseY + waveAmp * 1.15f,
                            w * 0.66f, waveBaseY - waveAmp * 1.10f,
                            w * 0.50f, waveBaseY
                        )
                        cubicTo(
                            w * 0.34f, waveBaseY + waveAmp * 1.10f,
                            w * 0.18f, waveBaseY - waveAmp * 1.15f,
                            0f, waveBaseY + waveAmp * 0.25f
                        )
                        close()
                    }

                    // ظل 3D خفيف جداً أسفل حافة التموّج لإبراز العمق الفخم فوق واحتي القراءة والرياضيات
                    val shadowWavePath = buildWaveLinePath(verticalShift = 2.8.dp.toPx())
                    drawPath(
                        path = shadowWavePath,
                        color = Color(0xFF022C22).copy(alpha = if (isDarkMode) 0.34f else 0.22f),
                        style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // خلفية زمردية ملكية عميقة تمتد بعرض الشاشة الكامل
                    drawPath(
                        path = quranFillPath,
                        brush = Brush.linearGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color(0xFF032C22),
                                    Color(0xFF064636),
                                    Color(0xFF0A5E4B),
                                    Color(0xFF0D6E5C)
                                )
                            } else {
                                listOf(
                                    Color(0xFF044635),
                                    Color(0xFF065F46),
                                    Color(0xFF0B6F5B),
                                    Color(0xFF0F766E)
                                )
                            },
                            start = Offset(w, 0f),
                            end = Offset(0f, h)
                        )
                    )

                    // لمعة ذهبية دافئة ناعمة على اليمين واليسار
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = if (isDarkMode) 0.15f else 0.19f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.30f),
                            radius = w * 0.30f
                        ),
                        radius = w * 0.30f,
                        center = Offset(w * 0.88f, h * 0.30f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2DD4BF).copy(alpha = if (isDarkMode) 0.14f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.25f),
                            radius = w * 0.28f
                        ),
                        radius = w * 0.28f,
                        center = Offset(w * 0.14f, h * 0.25f)
                    )

                    // زخرفة هندسية إسلامية شفافة جداً (نجوم ثمانية خفيفة على امتداد البانر)
                    val starTint = Color(0xFFFDE68A).copy(alpha = 0.065f)
                    val starStroke = 1.05.dp.toPx()
                    val starPositions = listOf(0.11f, 0.32f, 0.54f, 0.74f, 0.92f)
                    starPositions.forEachIndexed { idx, xFrac ->
                        drawPanoramicIslamicStar(
                            center = Offset(w * xFrac, h * (if (idx % 2 == 0) 0.34f else 0.62f)),
                            radius = (if (idx % 2 == 0) 28.dp else 22.dp).toPx(),
                            color = starTint,
                            strokeWidth = starStroke
                        )
                    }

                    // هالة لمعان لؤلؤي ناعمة على طول التموّج الأفقي
                    val waveBorderPath = buildWaveLinePath(verticalShift = 0f)
                    drawPath(
                        path = waveBorderPath,
                        color = Color(0xFFFEF08A).copy(alpha = 0.22f),
                        style = Stroke(width = 4.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // خط لمعان ذهبي-لؤلؤي فائق النعومة (1.8.dp) على حافة التموّج
                    drawPath(
                        path = waveBorderPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF5B731).copy(alpha = 0.62f),
                                Color(0xFFFFFDF6).copy(alpha = 0.82f),
                                Color(0xFFFDE68A).copy(alpha = 0.90f),
                                Color(0xFFFFFDF6).copy(alpha = 0.82f),
                                Color(0xFFF5B731).copy(alpha = 0.62f)
                            )
                        ),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // خط علوي لؤلؤي رقيق للغاية لدمج البانر بنعومة في الشاشة الرئيسية
                    drawLine(
                        color = Color(0xFFFDE68A).copy(alpha = 0.26f),
                        start = Offset(0f, 0.5f),
                        end = Offset(w, 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 3) طبقة التفاعل والمحتوى للقسم العلوي (مساحة لمس دقيقة 0..116dp لا تتداخل مع الواحتين أسفلها)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(quranTouchHeight)
                        .clickable(
                            interactionSource = quranInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenQuranOasis
                        )
                        .semantics {
                            contentDescription = "واحة القرآن الكريم والآداب، المصحف المعلّم والأدعية والأخلاق"
                        }
                        .testTag("student_home_quran_oasis_entry_card"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = quranContentScale
                                scaleY = quranContentScale
                            }
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // على اليمين (Start في RTL): شخصية «هُدهُد» الـ 3D داخل هالة دافئة ناعمة
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFDE68A).copy(alpha = 0.22f),
                                            Color.White.copy(alpha = 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFFFDE68A).copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(22.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            HudhudMascot3D(
                                mood = HudhudMood.IDLE,
                                isDarkMode = true,
                                size = 74.dp
                            )
                        }

                        // في الوسط: الكبسولة + شارة النجوم الموحّدة + العنوان + الوصف الكامل بلا قصّ
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF5B731).copy(alpha = 0.22f),
                                    border = BorderStroke(0.9.dp, Color(0xFFFDE68A).copy(alpha = 0.68f))
                                ) {
                                    Text(
                                        text = "واحة النور والآداب",
                                        fontFamily = tajawal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFEF08A),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                // شارة النجوم الذهبية بنفس هوية وتصميم شارة النجوم في واحتي القراءة والرياضيات
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFACC15),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        QuranGoldenStar3DIcon(size = 12.dp)
                                        Text(
                                            text = "$quranStars نجمة",
                                            fontFamily = tajawal,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            color = Color(0xFF1E293B),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "واحة القرآن الكريم والآداب",
                                fontFamily = tajawal,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFFDF6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "المصحف المعلّم • الأدعية • الأخلاق",
                                fontFamily = tajawal,
                                fontSize = 11.8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCCFBF1),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        // على اليسار (End في RTL): زر السهم الذهبي الصغير المرسوم بـ Canvas
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val cw = size.width
                                val ch = size.height
                                val chevron = Path().apply {
                                    moveTo(cw * 0.64f, ch * 0.22f)
                                    lineTo(cw * 0.30f, ch * 0.50f)
                                    lineTo(cw * 0.64f, ch * 0.78f)
                                }
                                drawPath(
                                    path = chevron,
                                    color = Color(0xFF451A03),
                                    style = Stroke(
                                        width = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPanoramicIslamicStar(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val sq1 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0 + 45.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    val sq2 = Path().apply {
        for (i in 0 until 4) {
            val a = (i * 90.0) * (PI / 180.0)
            val vx = center.x + cos(a).toFloat() * radius
            val vy = center.y + sin(a).toFloat() * radius
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(sq1, color = color, style = Stroke(width = strokeWidth))
    drawPath(sq2, color = color, style = Stroke(width = strokeWidth))
    drawCircle(
        color = color,
        radius = radius * 0.24f,
        center = center,
        style = Stroke(width = strokeWidth * 0.85f)
    )
}
