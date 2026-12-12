package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.model.SmartCurriculumPlan
import com.example.util.*
import kotlinx.coroutines.launch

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
        items.isEmpty() -> Text("المكتبة الرسمية فارغة حالياً. اضغط «حفظ بالمكتبة الرسمية» على أي خطة جاهزة ليصبح المنهج متاحاً للجميع بضغطة زر.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
internal fun PublishToOfficialLibraryChip(plan: SmartCurriculumPlan) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }; var saved by remember { mutableStateOf(false) }
    OutlinedButton(enabled = !busy && plan.units.isNotEmpty(), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), onClick = {
        scope.launch {
            busy = true; val ok = CurriculumGoldenEngine.publishToOfficialLibrary(plan); busy = false; saved = ok
            Toast.makeText(ctx, if (ok) "تم حفظ المنهج في المكتبة الرسمية" else "تعذر الحفظ، تحقق من الإنترنت", Toast.LENGTH_SHORT).show()
        }
    }) {
        Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp), tint = Color(0xFF059669)); Spacer(Modifier.width(4.dp))
        Text(when { busy -> "جاري الحفظ..."; saved -> "محفوظ بالمكتبة"; else -> "حفظ بالمكتبة الرسمية" }, color = Color(0xFF059669))
    }
}

@Composable
internal fun GoldenRescheduleDialog(plan: SmartCurriculumPlan, onDismiss: () -> Unit, onApply: (Int, String, String, Set<String>) -> Unit) {
    val ctx = LocalContext.current
    val (defStart, defEnd) = remember(plan.academicYear) { IraqiAcademicCalendar.defaultTermDates(plan.academicYear) }
    var periods by remember { mutableStateOf(plan.weeklyPeriods.toString()) }
    var start by remember { mutableStateOf(plan.termStartDate.ifBlank { defStart }) }
    var end by remember { mutableStateOf(plan.termEndDate.ifBlank { defEnd }) }
    var useIraq by remember { mutableStateOf(true) }; var extra by remember { mutableStateOf<Set<String>>(emptySet()) }
    val iqList = remember(start, end) { IraqiAcademicCalendar.officialHolidays(start, end) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("توزيع الخطة السنوية تلقائياً", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("يتم تخطي العطلة الأسبوعية والعطل الرسمية في العراق والامتحانات تلقائياً.", fontSize = 11.5.sp, color = Color(0xFF047857))
                OutlinedTextField(periods, { periods = it.filter(Char::isDigit) }, label = { Text("الحصص الأسبوعية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(start, {}, readOnly = true, singleLine = true, label = { Text("تاريخ بدء الدوام الرسمي") }, trailingIcon = { Icon(Icons.Filled.DateRange, null) }, modifier = Modifier.fillMaxWidth())
                    Box(Modifier.matchParentSize().clickable { IraqiAcademicCalendar.pickDate(ctx, start) { start = it } })
                }
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(end, {}, readOnly = true, singleLine = true, label = { Text("تاريخ نهاية العام الدراسي") }, trailingIcon = { Icon(Icons.Filled.DateRange, null) }, modifier = Modifier.fillMaxWidth())
                    Box(Modifier.matchParentSize().clickable { IraqiAcademicCalendar.pickDate(ctx, end) { end = it } })
                }
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF059669).copy(0.08f)) {
                    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("العطل الرسمية في العراق (${iqList.size} عطلة)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857))
                            Switch(checked = useIraq, onCheckedChange = { useIraq = it })
                        }
                        if (useIraq && iqList.isNotEmpty()) Text(iqList.joinToString(" • ") { "${it.second} (${it.first.substring(5)})" }, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = { IraqiAcademicCalendar.pickDate(ctx, start) { extra = extra + it } }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text("إضافة عطلة إضافية", fontSize = 11.sp)
                    }
                    if (extra.isNotEmpty()) TextButton(onClick = { extra = emptySet() }) { Text("مسح (${extra.size})", fontSize = 11.sp, color = Color(0xFFDC2626)) }
                }
                if (extra.isNotEmpty()) Text("عطل إضافية: ${extra.sorted().joinToString(" ، ")}", fontSize = 10.5.sp)
            }
        },
        confirmButton = {
            Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)), onClick = {
                val allH = extra + if (useIraq) iqList.map { it.first } else emptyList()
                onApply(periods.toIntOrNull()?.coerceIn(1, 12) ?: plan.weeklyPeriods, start, end, allH)
            }) { Text("توزيع الخطة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
