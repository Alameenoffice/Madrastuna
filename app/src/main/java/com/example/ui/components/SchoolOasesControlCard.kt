package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EducationalOasisType
import com.example.model.SchoolOasesConfig
import com.example.ui.theme.ArabicFontLoader

/**
 * بطاقة «إدارة الواحات التعليمية» لمدير المدرسة:
 * تعرض الواحات الأربع بأيقونات Canvas مخصّصة، وصف موجز، شارة حالة ملوّنة (مفعّلة للطلاب / موقوفة حالياً)،
 * ومفتاح تبديل سلس يحفظ التغيير فوراً لمدرسته فقط دون حذف تقدّم أو نجوم أي طالب.
 */
@Composable
fun SchoolOasesControlCard(
    oasesConfig: SchoolOasesConfig,
    isDarkMode: Boolean,
    onToggleOasis: (EducationalOasisType, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val cardBg = if (isDarkMode) Color(0xFF0F172A) else Color(0xFFFFFFFF)
    val cardBorder = if (isDarkMode) Color(0xFF1E3A5F) else Color(0xFFCBD5E1)
    val headerGradient = if (isDarkMode) {
        listOf(Color(0xFF0B3B35), Color(0xFF0F2942))
    } else {
        listOf(Color(0xFFECFDF5), Color(0xFFE0F2FE))
    }
    val titleColor = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val subtitleColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    val dividerColor = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFF1F5F9)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("principal_oases_control_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.2.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkMode) 2.dp else 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // رأس البطاقة الترحيبي مع شارة ملخّص الواحات المفعّلة (بدون تقطّع للعنوان)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(headerGradient))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OasisControlHeaderEmblem(modifier = Modifier.size(46.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "إدارة الواحات التعليمية",
                            fontFamily = tajawal,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.5.sp,
                            color = titleColor,
                            maxLines = 2
                        )
                        Text(
                            text = "تحكّم بالواحات الظاهرة لطلاب مدرستك مع الحفاظ الكامل على نجومهم وتقدّمهم",
                            fontFamily = tajawal,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = subtitleColor
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (oasesConfig.anyEnabled) {
                                if (isDarkMode) Color(0xFF065F46) else Color(0xFF059669)
                            } else {
                                if (isDarkMode) Color(0xFF7C2D12) else Color(0xFFD97706)
                            }
                        ) {
                            Text(
                                text = "${oasesConfig.enabledCount} / 4 واحات مفعّلة للطلاب",
                                fontFamily = tajawal,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // قائمة الواحات التعليمية الأربع
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                EducationalOasisType.entries.forEachIndexed { idx, oasisType ->
                    val isEnabled = oasesConfig.isEnabled(oasisType)
                    OasisControlToggleRow(
                        oasisType = oasisType,
                        isEnabled = isEnabled,
                        isDarkMode = isDarkMode,
                        onCheckedChange = { checked -> onToggleOasis(oasisType, checked) }
                    )
                    if (idx < EducationalOasisType.entries.lastIndex) {
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OasisControlToggleRow(
    oasisType: EducationalOasisType,
    isEnabled: Boolean,
    isDarkMode: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val titleColor = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val descColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)

    val statusBg by animateColorAsState(
        targetValue = if (isEnabled) {
            if (isDarkMode) Color(0xFF064E3B) else Color(0xFFDCFCE7)
        } else {
            if (isDarkMode) Color(0xFF451A03) else Color(0xFFFFEDD5)
        },
        animationSpec = tween(220),
        label = "oasis_status_bg_${oasisType.key}"
    )
    val statusTextColor by animateColorAsState(
        targetValue = if (isEnabled) {
            if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF047857)
        } else {
            if (isDarkMode) Color(0xFFFDBA74) else Color(0xFFC2410C)
        },
        animationSpec = tween(220),
        label = "oasis_status_text_${oasisType.key}"
    )
    val statusDotColor = if (isEnabled) Color(0xFF10B981) else Color(0xFFF97316)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OasisTypeCanvasEmblem(
            oasisType = oasisType,
            isEnabled = isEnabled,
            modifier = Modifier.size(46.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = oasisType.arabicTitle,
                    fontFamily = tajawal,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = if (isEnabled) titleColor else titleColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Text(
                text = oasisType.shortDescription,
                fontFamily = tajawal,
                fontWeight = FontWeight.Normal,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
                color = descColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(1.dp))

            // شارة الحالة الملوّنة
            Surface(
                shape = RoundedCornerShape(50),
                color = statusBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = if (isEnabled) "مفعّلة للطلاب" else "موقوفة حالياً",
                        fontFamily = tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = statusTextColor,
                        maxLines = 1
                    )
                }
            }
        }

        Switch(
            checked = isEnabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .testTag("principal_oasis_switch_${oasisType.key}")
                .semantics {
                    contentDescription = if (isEnabled) {
                        "إيقاف ${oasisType.arabicTitle}"
                    } else {
                        "تفعيل ${oasisType.arabicTitle}"
                    }
                },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF059669),
                uncheckedThumbColor = if (isDarkMode) Color(0xFFCBD5E1) else Color.White,
                uncheckedTrackColor = if (isDarkMode) Color(0xFF334155) else Color(0xFFCBD5E1),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun OasisControlHeaderEmblem(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF047857), Color(0xFF0EA5E9))
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height
            val gap = w * 0.14f
            val tile = (w - gap) / 2f
            val r = CornerRadius(tile * 0.28f, tile * 0.28f)
            // 4 مربعات ملوّنة تمثل الواحات التعليمية الأربع
            drawRoundRect(
                color = Color(0xFFFDE68A),
                topLeft = Offset(0f, 0f),
                size = Size(tile, tile),
                cornerRadius = r
            )
            drawRoundRect(
                color = Color(0xFFBAE6FD),
                topLeft = Offset(tile + gap, 0f),
                size = Size(tile, tile),
                cornerRadius = r
            )
            drawRoundRect(
                color = Color(0xFFA7F3D0),
                topLeft = Offset(0f, tile + gap),
                size = Size(tile, tile),
                cornerRadius = r
            )
            drawRoundRect(
                color = Color(0xFFDDD6FE),
                topLeft = Offset(tile + gap, tile + gap),
                size = Size(tile, tile),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun OasisTypeCanvasEmblem(
    oasisType: EducationalOasisType,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColors = when (oasisType) {
        EducationalOasisType.QURAN -> listOf(Color(0xFF0D7A5F), Color(0xFF064E3B))
        EducationalOasisType.READING -> listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
        EducationalOasisType.MATH -> listOf(Color(0xFF2DD4BF), Color(0xFF0D9488))
        EducationalOasisType.ENGLISH -> listOf(Color(0xFF7C5CE6), Color(0xFF4338CA))
    }.map { if (isEnabled) it else it.copy(alpha = 0.42f) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(bgColors))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (isEnabled) 0.45f else 0.2f),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = size.width
            val h = size.height
            when (oasisType) {
                EducationalOasisType.QURAN -> {
                    // مصحف مفتوح على رَحل خشبي مرسوم بـ Canvas
                    val standPath = Path().apply {
                        moveTo(w * 0.26f, h * 0.88f)
                        lineTo(w * 0.74f, h * 0.56f)
                        moveTo(w * 0.74f, h * 0.88f)
                        lineTo(w * 0.26f, h * 0.56f)
                    }
                    drawPath(
                        path = standPath,
                        color = Color(0xFFF59E0B),
                        style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                    )
                    val leftPage = Path().apply {
                        moveTo(w * 0.5f, h * 0.60f)
                        lineTo(w * 0.14f, h * 0.46f)
                        lineTo(w * 0.16f, h * 0.18f)
                        lineTo(w * 0.5f, h * 0.30f)
                        close()
                    }
                    val rightPage = Path().apply {
                        moveTo(w * 0.5f, h * 0.60f)
                        lineTo(w * 0.86f, h * 0.46f)
                        lineTo(w * 0.84f, h * 0.18f)
                        lineTo(w * 0.5f, h * 0.30f)
                        close()
                    }
                    drawPath(leftPage, color = Color(0xFFFFFBEB))
                    drawPath(rightPage, color = Color(0xFFFEF3C7))
                    drawPath(
                        leftPage,
                        color = Color(0xFFD97706),
                        style = Stroke(width = w * 0.05f, join = StrokeJoin.Round)
                    )
                    drawPath(
                        rightPage,
                        color = Color(0xFFD97706),
                        style = Stroke(width = w * 0.05f, join = StrokeJoin.Round)
                    )
                }

                EducationalOasisType.READING -> {
                    // كتاب مفتوح مع أسطر قراءة مشرقة
                    val leftLeaf = Path().apply {
                        moveTo(w * 0.5f, h * 0.78f)
                        quadraticTo(w * 0.28f, h * 0.68f, w * 0.10f, h * 0.74f)
                        lineTo(w * 0.10f, h * 0.24f)
                        quadraticTo(w * 0.28f, h * 0.18f, w * 0.5f, h * 0.30f)
                        close()
                    }
                    val rightLeaf = Path().apply {
                        moveTo(w * 0.5f, h * 0.78f)
                        quadraticTo(w * 0.72f, h * 0.68f, w * 0.90f, h * 0.74f)
                        lineTo(w * 0.90f, h * 0.24f)
                        quadraticTo(w * 0.72f, h * 0.18f, w * 0.5f, h * 0.30f)
                        close()
                    }
                    drawPath(leftLeaf, color = Color.White)
                    drawPath(rightLeaf, color = Color(0xFFE0F2FE))
                    drawLine(
                        color = Color(0xFF0284C7),
                        start = Offset(w * 0.5f, h * 0.30f),
                        end = Offset(w * 0.5f, h * 0.78f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                    // أسطر داخل الصفحتين
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(w * 0.20f, h * 0.42f),
                        end = Offset(w * 0.41f, h * 0.45f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(w * 0.20f, h * 0.56f),
                        end = Offset(w * 0.39f, h * 0.58f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFF59E0B),
                        start = Offset(w * 0.59f, h * 0.45f),
                        end = Offset(w * 0.80f, h * 0.42f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                }

                EducationalOasisType.MATH -> {
                    // رموز العمليات الحسابية (+ - × =) داخل لوحة ذكية
                    val strokeW = w * 0.10f
                    // علامة + في الأعلى يسار
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(w * 0.26f, h * 0.16f),
                        end = Offset(w * 0.26f, h * 0.42f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(w * 0.13f, h * 0.29f),
                        end = Offset(w * 0.39f, h * 0.29f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    // علامة × في الأعلى يمين
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.62f, h * 0.18f),
                        end = Offset(w * 0.84f, h * 0.40f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.84f, h * 0.18f),
                        end = Offset(w * 0.62f, h * 0.40f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    // علامة - في الأسفل يسار
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.14f, h * 0.72f),
                        end = Offset(w * 0.40f, h * 0.72f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    // علامة = في الأسفل يمين
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(w * 0.60f, h * 0.64f),
                        end = Offset(w * 0.86f, h * 0.64f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(w * 0.60f, h * 0.80f),
                        end = Offset(w * 0.86f, h * 0.80f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                EducationalOasisType.ENGLISH -> {
                    // مكعب حرف A مضيء مع قوس نطق
                    drawRoundRect(
                        color = Color(0xFFFEF08A),
                        topLeft = Offset(w * 0.14f, h * 0.16f),
                        size = Size(w * 0.72f, h * 0.72f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    // حرف A بخط هندسي واضح
                    val letterAPath = Path().apply {
                        moveTo(w * 0.34f, h * 0.72f)
                        lineTo(w * 0.50f, h * 0.28f)
                        lineTo(w * 0.66f, h * 0.72f)
                    }
                    drawPath(
                        path = letterAPath,
                        color = Color(0xFF3F2A9E),
                        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawLine(
                        color = Color(0xFF3F2A9E),
                        start = Offset(w * 0.40f, h * 0.58f),
                        end = Offset(w * 0.60f, h * 0.58f),
                        strokeWidth = w * 0.085f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
