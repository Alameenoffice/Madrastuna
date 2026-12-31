package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.util.KaTeXPreview
import com.example.util.KaTeXRenderer

internal data class MathTemplateItem(val label: String, val snippet: String)

internal object MathFormulaCatalog {
    val tabs = listOf("رياضيات", "فيزياء", "كيمياء", "رموز")

    private val mathItems = listOf(
        MathTemplateItem("كسر a/b", "\$\\frac{a}{b}\$"),
        MathTemplateItem("جذر √", "\$\\sqrt{x}\$"),
        MathTemplateItem("جذر نوني", "\$\\sqrt[n]{x}\$"),
        MathTemplateItem("أس x²", "\$x^{2}\$"),
        MathTemplateItem("دليل x₁", "\$x_{1}\$"),
        MathTemplateItem("معادلة سطر", "\$\$x = \\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}\$\$"),
        MathTemplateItem("تكامل ∫", "\$\\int_{a}^{b} f(x)\\,dx\$"),
        MathTemplateItem("نهاية lim", "\$\\lim_{x \\to 0} f(x)\$"),
        MathTemplateItem("مجموع ∑", "\$\\sum_{i=1}^{n} x_i\$"),
        MathTemplateItem("مصفوفة 2×2", "\$\\begin{pmatrix} a & b \\\\ c & d \\end{pmatrix}\$"),
        MathTemplateItem("دالة متقطعة", "\$\$f(x) = \\begin{cases} x^2 & x \\ge 0 \\\\ -x & x < 0 \\end{cases}\$\$"),
        MathTemplateItem("لوغاريتم", "\$\\log_{10}(x)\$"),
        MathTemplateItem("دوال مثلثية", "\$\\sin(\\theta) + \\cos(\\theta)\$"),
        MathTemplateItem("متجه F⃗", "\$\\vec{F}\$")
    )

    private val physicsItems = listOf(
        MathTemplateItem("حركة خطية", "\$\$v^2 = u^2 + 2as\$\$"),
        MathTemplateItem("قانون أوم", "\$I = \\frac{V}{R}\$"),
        MathTemplateItem("الكثافة ρ", "\$\\rho = \\frac{m}{V}\$"),
        MathTemplateItem("الطاقة E", "\$E = mc^2\$"),
        MathTemplateItem("أوم Ω", "\$\\Omega\$"),
        MathTemplateItem("مايكرو μ", "\$\\mu\$"),
        MathTemplateItem("طول موجي λ", "\$\\lambda\$"),
        MathTemplateItem("دلتا Δ", "\$\\Delta\$"),
        MathTemplateItem("زاوية θ", "\$\\theta\$"),
        MathTemplateItem("تناسب ∝", "\$\\propto\$"),
        MathTemplateItem("m/s²", "\$\\text{m/s}^2\$"),
        MathTemplateItem("نيوتن N", "\$\\text{N}\$"),
        MathTemplateItem("حرارة °C", "\$^\\circ\\text{C}\$")
    )

    private val chemItems = listOf(
        MathTemplateItem("تفاعل ماء", "\$\$\\ce{2H2 + O2 -> 2H2O}\$\$"),
        MathTemplateItem("حرارة Δ", "\$\$\\ce{CaCO3 ->[\\Delta] CaO + CO2 ^}\$\$"),
        MathTemplateItem("اتزان ⇌", "\$\$\\ce{N2 + 3H2 <=> 2NH3}\$\$"),
        MathTemplateItem("حمض H₂SO₄", "\$\\ce{H2SO4}\$"),
        MathTemplateItem("أيون سالب", "\$\\ce{SO4^{2-}}\$"),
        MathTemplateItem("راسب ↓", "\$\\ce{AgCl v}\$"),
        MathTemplateItem("غاز ↑", "\$\\ce{H2 ^}\$"),
        MathTemplateItem("تركيز mol/L", "\$\\text{mol/L}\$")
    )

    private val symbolItems = listOf(
        MathTemplateItem("π", "\$\\pi\$"), MathTemplateItem("±", "\$\\pm\$"),
        MathTemplateItem("×", "\$\\times\$"), MathTemplateItem("÷", "\$\\div\$"),
        MathTemplateItem("≤", "\$\\le\$"), MathTemplateItem("≥", "\$\\ge\$"),
        MathTemplateItem("≠", "\$\\neq\$"), MathTemplateItem("≈", "\$\\approx\$"),
        MathTemplateItem("∞", "\$\\infty\$"), MathTemplateItem("°", "\$^\\circ\$"),
        MathTemplateItem("∠", "\$\\angle\$"), MathTemplateItem("△", "\$\\triangle\$"),
        MathTemplateItem("⊥", "\$\\perp\$"), MathTemplateItem("∥", "\$\\parallel\$"),
        MathTemplateItem("∈", "\$\\in\$"), MathTemplateItem("∉", "\$\\notin\$"),
        MathTemplateItem("∪", "\$\\cup\$"), MathTemplateItem("∩", "\$\\cap\$"),
        MathTemplateItem("∅", "\$\\emptyset\$"), MathTemplateItem("⇒", "\$\\Rightarrow\$"),
        MathTemplateItem("⇔", "\$\\Leftrightarrow\$"), MathTemplateItem("∴", "\$\\therefore\$"),
        MathTemplateItem("∵", "\$\\because\$")
    )

    fun itemsFor(tabIndex: Int): List<MathTemplateItem> = when (tabIndex) {
        0 -> mathItems
        1 -> physicsItems
        2 -> chemItems
        else -> symbolItems
    }
}

@Composable
internal fun MathFormulaEditorDialog(
    title: String,
    initialText: String,
    emerald: Color = Color(0xFF064E3B),
    teal: Color = Color(0xFF0F766E),
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var tabIdx by remember { mutableStateOf(0) }
    var ltrInput by remember { mutableStateOf(true) }
    var tfv by remember(initialText) {
        mutableStateOf(
            androidx.compose.ui.text.input.TextFieldValue(
                text = initialText,
                selection = androidx.compose.ui.text.TextRange(initialText.length)
            )
        )
    }
    var previewText by remember { mutableStateOf(tfv.text) }
    LaunchedEffect(tfv.text) {
        kotlinx.coroutines.delay(250L)
        previewText = tfv.text
    }
    val insertSnippet: (String) -> Unit = { snippet ->
        val t = tfv.text
        val start = tfv.selection.min.coerceIn(0, t.length)
        val end = tfv.selection.max.coerceIn(0, t.length)
        val before = t.substring(0, start)
        val after = t.substring(end)
        val isBlock = snippet.startsWith("\$\$")
        val pre = if (before.isEmpty() || before.last().isWhitespace()) "" else if (isBlock) "\n" else " "
        val post = if (after.isEmpty() || after.first().isWhitespace()) "" else if (isBlock) "\n" else " "
        val next = before + pre + snippet + post + after
        val off = when (snippet) { "\$  \$" -> 2; "\$\$  \$\$" -> 3; else -> snippet.length }
        val cur = (before.length + pre.length + off).coerceIn(0, next.length)
        tfv = androidx.compose.ui.text.input.TextFieldValue(next, androidx.compose.ui.text.TextRange(cur))
    }
    val items = remember(tabIdx) { MathFormulaCatalog.itemsFor(tabIdx) }
    val splitAt = (items.size + 1) / 2
    val row1 = items.take(splitAt)
    val row2 = items.drop(splitAt)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 650.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = emerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Close, "إغلاق")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MathFormulaCatalog.tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = tabIdx == idx,
                            onClick = { tabIdx = idx },
                            label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(row1, row2).filter { it.isNotEmpty() }.forEach { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            r.forEach { tpl ->
                                Surface(
                                    onClick = { insertSnippet(tpl.snippet) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = teal.copy(alpha = 0.09f),
                                    border = BorderStroke(1.dp, teal.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = tpl.label,
                                        color = emerald,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = tfv,
                    onValueChange = { tfv = it },
                    label = { Text("النص والمعادلة", fontSize = 12.sp) },
                    placeholder = { Text("مثال: حل المعادلة \$x^2 = 9\$", fontSize = 11.5.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 13.5.sp, lineHeight = 20.sp,
                        textDirection = if (ltrInput) androidx.compose.ui.text.style.TextDirection.Ltr else androidx.compose.ui.text.style.TextDirection.Rtl,
                        fontFamily = if (ltrInput) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default
                    ),
                    minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { insertSnippet("\$  \$") },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) { Text("\$...\$", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { insertSnippet("\$\$  \$\$") },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) { Text("\$\$...\$\$", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { ltrInput = !ltrInput },
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) { Text(if (ltrInput) "LTR كود" else "RTL عربي", fontSize = 10.5.sp, maxLines = 1, softWrap = false) }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { tfv = androidx.compose.ui.text.input.TextFieldValue("") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) { Text("مسح", color = Color(0xFFDC2626), fontSize = 11.5.sp) }
                }
                Text("معاينة حيّة (بنفس شكل طباعة الورقة البيضاء):", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                Surface(
                    modifier = Modifier.fillMaxWidth().height(135.dp),
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF0F172A))
                ) {
                    if (previewText.isBlank()) {
                        Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                            Text("اضغط على أي قالب أعلاه أو اكتب سؤالك هنا للمعاينة", color = Color(0xFF64748B), fontSize = 12.sp)
                        }
                    } else {
                        KaTeXPreview(
                            text = previewText,
                            fontSizePx = 13.5f,
                            widthCssPx = 320,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء", color = Color(0xFF475569), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onApply(tfv.text) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = emerald, contentColor = Color.White),
                        modifier = Modifier.weight(2f).height(44.dp)
                    ) {
                        Text("اعتماد النص والمعادلة", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun KaTeXPaperPreview(
    items: List<Pair<String, Boolean>>,
    modifier: Modifier = Modifier,
    fontSizePx: Float = 12.5f,
    widthCssPx: Int = 320
) {
    var wvRef by remember { mutableStateOf<android.webkit.WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { wvRef?.stopLoading() }
            runCatching { wvRef?.destroy() }
            wvRef = null
        }
    }
    val key = remember(items, fontSizePx, widthCssPx) {
        items.joinToString("\n") { "${it.second}:${it.first}" } + "|$fontSizePx|$widthCssPx"
    }
    androidx.compose.ui.viewinterop.AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.WHITE)
                isVerticalScrollBarEnabled = true
                isHorizontalScrollBarEnabled = false
                isNestedScrollingEnabled = true
                settings.apply {
                    javaScriptEnabled = true
                    allowFileAccess = true
                    allowContentAccess = false
                    useWideViewPort = false
                    loadWithOverviewMode = false
                    textZoom = 100
                    cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                    setSupportZoom(false)
                }
                webViewClient = object : android.webkit.WebViewClient() {}
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                wvRef = this
            }
        },
        update = { wv ->
            if (wv.tag != key) {
                wv.tag = key
                val html = KaTeXRenderer.buildHtml(items, widthCssPx, fontSizePx)
                wv.loadDataWithBaseURL(KaTeXRenderer.BASE_URL, html, "text/html", "UTF-8", null)
            }
        }
    )
}
