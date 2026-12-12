package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.SmartCurriculumPlan

@Composable
internal fun PdfTocThumbStrip(thumbs: List<Pair<Int, Bitmap>>, selected: Set<Int>, onToggle: (Int) -> Unit) {
    Text("اضغط على صفحة أو صفحتي الفهرس فقط (${selected.size} مختارة):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(thumbs, key = { it.first }) { (pg, bmp) ->
            val on = pg in selected
            Box(Modifier.width(84.dp).height(116.dp).clip(RoundedCornerShape(8.dp)).border(if (on) 2.5.dp else 1.dp, if (on) Color(0xFF059669) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp)).clickable { onToggle(pg) }) {
                Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Surface(color = if (on) Color(0xFF059669) else Color(0xAA0F172A), shape = RoundedCornerShape(bottomEnd = 6.dp), modifier = Modifier.align(Alignment.TopStart)) {
                    Text("ص $pg", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                }
                if (on) Icon(Icons.Filled.CheckCircle, null, tint = Color(0xFF059669), modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).size(18.dp).background(Color.White, RoundedCornerShape(50)))
            }
        }
    }
}

@Composable
internal fun OfficialLibraryPickerList(loading: Boolean, items: List<SmartCurriculumPlan>, onPick: (SmartCurriculumPlan) -> Unit) {
    when {
        loading -> Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
        items.isEmpty() -> Text("المكتبة الرسمية فارغة حالياً. بعد استخراج أول منهج ومراجعته اضغط «حفظ في المكتبة الرسمية» ليصبح جاهزاً للجميع بضغطة زر.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { p ->
                Surface(Modifier.fillMaxWidth().clickable { onPick(p) }, shape = RoundedCornerShape(10.dp), color = Color(0xFF059669).copy(0.08f), border = BorderStroke(1.dp, Color(0xFF059669).copy(0.3f))) {
                    Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("${p.subjectName} — ${p.gradeClass}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text("${p.units.size} وحدة • ${p.allLessons.size} درس • ${p.editionLabel}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("استيراد", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    }
                }
            }
        }
    }
}
