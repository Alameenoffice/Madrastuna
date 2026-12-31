package com.example.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray

object KaTeXRenderer {
    const val BASE_URL = "file:///android_asset/katex/"

    fun hasMath(text: String): Boolean {
        if (text.isBlank()) return false
        return text.contains('$') || text.contains("\\(") || text.contains("\\[")
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    internal fun buildHtml(
        items: List<Pair<String, Boolean>>,
        widthCssPx: Int,
        fontSizePx: Float
    ): String {
        val body = buildString {
            items.forEachIndexed { idx, (txt, isBold) ->
                val cls = if (isBold) "blk bold" else "blk"
                append("<div id=\"b").append(idx).append("\" class=\"").append(cls).append("\">")
                append(esc(txt)).append("</div>")
            }
        }
        return TEMPLATE
            .replace("__W__", widthCssPx.coerceAtLeast(120).toString())
            .replace("__FS__", fontSizePx.toString())
            .replace("__BODY__", body)
    }
    private fun findActivity(ctx: Context): Activity? {
        var c: Context? = ctx
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    private const val TEMPLATE = """<!DOCTYPE html>
<html dir="rtl" lang="ar"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,user-scalable=no">
<link rel="stylesheet" href="katex.min.css">
<style>
*{box-sizing:border-box}
html,body{margin:0;padding:0;width:100%;background:#FFFFFF;color:#0F172A;direction:rtl;font-family:sans-serif;font-size:__FS__px;line-height:1.65}
.blk{width:100%;padding:3px 2px;text-align:right;white-space:pre-wrap;word-wrap:break-word}
.bold{font-weight:700}
.katex{direction:ltr;unicode-bidi:isolate;display:inline-block;font-size:1.05em;color:#0F172A;vertical-align:middle}
.katex-display{direction:ltr;unicode-bidi:isolate;display:block;text-align:center;margin:5px 0;overflow:visible}
</style>
<script src="katex.min.js"></script>
<script src="contrib/mhchem.min.js"></script>
<script src="contrib/auto-render.min.js"></script>
</head><body>__BODY__
<script>
window.__katexMeta="";
function runRender(){
  try{if(typeof renderMathInElement==="function"){renderMathInElement(document.body,{
    delimiters:[{left:"$$",right:"$$",display:true},{left:"$",right:"$",display:false},{left:"\\[",right:"\\]",display:true},{left:"\\(",right:"\\)",display:false}],
    throwOnError:false,strict:"ignore"
  });}}catch(e){}
  var report=function(){
    var els=document.querySelectorAll(".blk"),rs=[];
    for(var i=0;i<els.length;i++){var r=els[i].getBoundingClientRect();rs.push({t:r.top,b:r.bottom});}
    var h=Math.max(document.documentElement.scrollHeight,document.body.scrollHeight,20);
    window.__katexMeta=JSON.stringify({vw:window.innerWidth||__W__,dh:h,rects:rs});
  };
  var done=false;
  var once=function(){if(done)return;done=true;requestAnimationFrame(function(){requestAnimationFrame(function(){setTimeout(report,80);});});};
  if(document.fonts&&document.fonts.ready){document.fonts.ready.then(once,once);setTimeout(once,900);}else{setTimeout(once,220);}
}
if(document.readyState==="loading"){document.addEventListener("DOMContentLoaded",runRender);}else{runRender();}
</script></body></html>"""

    @SuppressLint("SetJavaScriptEnabled")
    fun renderBlocks(
        context: Context,
        items: List<Pair<String, Boolean>>,
        widthCssPx: Int = 520,
        fontSizePx: Float = 13.5f,
        onDone: (List<Bitmap?>) -> Unit
    ) {
        if (items.isEmpty()) { onDone(emptyList()); return }
        val main = Handler(Looper.getMainLooper())
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { renderBlocks(context, items, widthCssPx, fontSizePx, onDone) }
            return
        }
        val act = findActivity(context)
        if (act != null && (act.isFinishing || act.isDestroyed)) {
            onDone(List(items.size) { null }); return
        }
        val root = act?.findViewById<ViewGroup>(android.R.id.content) ?: (act?.window?.decorView as? ViewGroup)
        val scale = context.resources.displayMetrics.density.coerceIn(1f, 2f)
        val safeCssW = widthCssPx.coerceIn(220, 520)
        val viewW = (safeCssW * scale).toInt()
        val wv = runCatching { WebView(act ?: context) }.getOrElse {
            android.util.Log.e("KaTeXRenderer", "WebView init failed", it)
            onDone(List(items.size) { null }); return
        }
        var finished = false; var captured = false; var pollStarted = false; var tries = 0
        var timeoutRef: Runnable? = null
        val finish: (List<Bitmap?>) -> Unit = { res ->
            if (!finished) {
                finished = true; timeoutRef?.let { main.removeCallbacks(it) }
                runCatching { wv.stopLoading() }; runCatching { wv.webViewClient = WebViewClient() }
                runCatching { root?.removeView(wv) }
                main.postDelayed({ runCatching { wv.destroy() } }, 1500L)
                onDone(res)
            }
        }
        timeoutRef = Runnable { finish(List(items.size) { null }) }.also { main.postDelayed(it, 7000L) }
        wv.setBackgroundColor(Color.WHITE); wv.isVerticalScrollBarEnabled = false; wv.isHorizontalScrollBarEnabled = false
        wv.isClickable = false; wv.isFocusable = false; wv.alpha = 1f; wv.translationX = -(viewW + 1200).toFloat()
        wv.settings.apply {
            javaScriptEnabled = true; allowFileAccess = true; allowContentAccess = false
            useWideViewPort = false; loadWithOverviewMode = false; textZoom = 100
            cacheMode = WebSettings.LOAD_NO_CACHE; setSupportZoom(false)
        }
        fun captureFromMeta(meta: String) {
            if (finished || captured) return
            captured = true
            runCatching {
                val obj = org.json.JSONObject(meta)
                val vw = obj.optDouble("vw", safeCssW.toDouble()).toFloat().coerceAtLeast(1f)
                val dh = obj.optDouble("dh", 40.0).toFloat().coerceAtLeast(12f)
                val pxPerCss = viewW.toFloat() / vw
                val viewH = (dh * pxPerCss).toInt().coerceIn(24, 3600)
                val rects = obj.optJSONArray("rects") ?: JSONArray()
                wv.layoutParams = android.widget.FrameLayout.LayoutParams(viewW, viewH)
                wv.measure(View.MeasureSpec.makeMeasureSpec(viewW, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(viewH, View.MeasureSpec.EXACTLY))
                wv.layout(0, 0, viewW, viewH)
                main.postDelayed({
                    if (finished) return@postDelayed
                    val out = ArrayList<Bitmap?>(items.size)
                    for (i in items.indices) {
                        val r = rects.optJSONObject(i)
                        if (r == null) { out.add(null); continue }
                        val top = (r.optDouble("t", 0.0) * pxPerCss).toInt().coerceIn(0, viewH - 1)
                        val bot = (r.optDouble("b", 0.0) * pxPerCss).toInt().coerceIn(top + 1, viewH)
                        val y0 = (top - 2).coerceAtLeast(0)
                        val h = (bot - y0 + 4).coerceIn(1, (viewH - y0).coerceAtLeast(1))
                        val bmp = runCatching {
                            Bitmap.createBitmap(viewW, h, Bitmap.Config.ARGB_8888).also {
                                val c = Canvas(it); c.drawColor(Color.WHITE); c.translate(0f, -y0.toFloat()); wv.draw(c)
                            }
                        }.onFailure { android.util.Log.e("KaTeXRenderer", "Bitmap draw failed", it) }.getOrNull()
                        out.add(bmp)
                    }
                    finish(out)
                }, 220L)
            }.onFailure { android.util.Log.e("KaTeXRenderer", "Meta parse failed", it); finish(List(items.size) { null }) }
        }
        lateinit var poll: Runnable
        poll = Runnable {
            if (finished || captured) return@Runnable
            if (++tries > 25) { finish(List(items.size) { null }); return@Runnable }
            runCatching {
                wv.evaluateJavascript("window.__katexMeta || ''") { raw ->
                    val meta = runCatching {
                        if (raw.isNullOrBlank() || raw == "null") "" else (org.json.JSONTokener(raw).nextValue() as? String).orEmpty()
                    }.getOrDefault("")
                    if (meta.contains("rects")) captureFromMeta(meta)
                    else if (!finished && !captured) main.postDelayed(poll, 180L)
                }
            }.onFailure { finish(List(items.size) { null }) }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (!pollStarted) { pollStarted = true; main.postDelayed(poll, 160L) }
            }
        }
        runCatching { root?.addView(wv, android.widget.FrameLayout.LayoutParams(viewW, 120)) }
        wv.measure(View.MeasureSpec.makeMeasureSpec(viewW, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY))
        wv.layout(0, 0, viewW, 120)
        wv.loadDataWithBaseURL(BASE_URL, buildHtml(items, safeCssW, fontSizePx), "text/html", "UTF-8", null)
        main.postDelayed({ if (!pollStarted && !finished) { pollStarted = true; poll.run() } }, 700L)
    }

    fun hasAnyMath(texts: Iterable<String>): Boolean = texts.any { hasMath(it) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KaTeXPreview(
    text: String,
    modifier: Modifier = Modifier,
    isBold: Boolean = false,
    fontSizePx: Float = 14f,
    widthCssPx: Int = 340
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { webViewRef?.stopLoading() }
            runCatching { webViewRef?.destroy() }
            webViewRef = null
        }
    }
    val key = remember(text, isBold, fontSizePx, widthCssPx) {
        "$isBold|$fontSizePx|$widthCssPx|$text"
    }
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(Color.WHITE)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                isNestedScrollingEnabled = false
                settings.apply {
                    javaScriptEnabled = true
                    allowFileAccess = true
                    allowContentAccess = false
                    useWideViewPort = false
                    loadWithOverviewMode = false
                    textZoom = 100
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    setSupportZoom(false)
                }
                webViewClient = object : WebViewClient() {}
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                webViewRef = this
            }
        },
        update = { wv ->
            if (wv.tag != key) {
                wv.tag = key
                val html = KaTeXRenderer.buildHtml(listOf(text to isBold), widthCssPx, fontSizePx)
                wv.loadDataWithBaseURL(KaTeXRenderer.BASE_URL, html, "text/html", "UTF-8", null)
            }
        }
    )
}
