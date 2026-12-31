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
function runRender(){
  try{if(typeof renderMathInElement==="function"){renderMathInElement(document.body,{
    delimiters:[{left:"$$",right:"$$",display:true},{left:"$",right:"$",display:false},{left:"\\[",right:"\\]",display:true},{left:"\\(",right:"\\)",display:false}],
    throwOnError:false,strict:"ignore"
  });}}catch(e){}
  var report=function(){
    if(!window.KaTeXBridge||!window.KaTeXBridge.onReady)return;
    var els=document.querySelectorAll(".blk"),rs=[];
    for(var i=0;i<els.length;i++){var r=els[i].getBoundingClientRect();rs.push({t:r.top,b:r.bottom});}
    var h=Math.max(document.documentElement.scrollHeight,document.body.scrollHeight,20);
    window.KaTeXBridge.onReady(JSON.stringify({vw:window.innerWidth||__W__,dh:h,rects:rs}));
  };
  var done=false;
  var once=function(){if(done)return;done=true;requestAnimationFrame(function(){requestAnimationFrame(function(){setTimeout(report,60);});});};
  if(document.fonts&&document.fonts.ready){document.fonts.ready.then(once,once);setTimeout(once,900);}else{setTimeout(once,200);}
}
if(document.readyState==="loading"){document.addEventListener("DOMContentLoaded",runRender);}else{runRender();}
</script></body></html>"""

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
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
        val root = act?.window?.decorView as? ViewGroup
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val viewW = (widthCssPx.coerceAtLeast(120) * density).toInt().coerceAtLeast(240)
        val wv = runCatching { WebView(act ?: context) }.getOrNull()
        if (wv == null) { onDone(List(items.size) { null }); return }
        var finished = false
        var timeoutRef: Runnable? = null
        val finish: (List<Bitmap?>) -> Unit = { res ->
            if (!finished) {
                finished = true
                timeoutRef?.let { main.removeCallbacks(it) }
                runCatching { root?.removeView(wv) }
                runCatching { wv.destroy() }
                onDone(res)
            }
        }
        timeoutRef = Runnable { finish(List(items.size) { null }) }.also { main.postDelayed(it, 6500L) }
        wv.setBackgroundColor(Color.WHITE)
        wv.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        wv.isVerticalScrollBarEnabled = false
        wv.isHorizontalScrollBarEnabled = false
        wv.isClickable = false
        wv.isFocusable = false
        wv.alpha = 0f
        wv.translationX = -(viewW + 1200).toFloat()
        wv.settings.apply {
            javaScriptEnabled = true
            allowFileAccess = true
            allowContentAccess = false
            useWideViewPort = false
            loadWithOverviewMode = false
            textZoom = 100
            cacheMode = WebSettings.LOAD_NO_CACHE
            setSupportZoom(false)
        }
        wv.addJavascriptInterface(object {
            @JavascriptInterface
            fun onReady(payload: String) {
                main.post {
                    if (finished) return@post
                    runCatching {
                        val obj = org.json.JSONObject(payload)
                        val vw = obj.optDouble("vw", widthCssPx.toDouble()).toFloat().coerceAtLeast(1f)
                        val dh = obj.optDouble("dh", 40.0).toFloat().coerceAtLeast(12f)
                        val pxPerCss = viewW.toFloat() / vw
                        val viewH = (dh * pxPerCss).toInt().coerceIn(24, 14000)
                        val rects = obj.optJSONArray("rects") ?: JSONArray()
                        wv.layoutParams = ViewGroup.LayoutParams(viewW, viewH)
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
                                val padTop = top.coerceAtMost(2)
                                val y0 = top - padTop
                                val h = (bot - y0 + 4).coerceIn(1, (viewH - y0).coerceAtLeast(1))
                                val bmp = runCatching {
                                    Bitmap.createBitmap(viewW, h, Bitmap.Config.ARGB_8888).also {
                                        val c = Canvas(it)
                                        c.drawColor(Color.WHITE)
                                        c.translate(0f, -y0.toFloat())
                                        wv.draw(c)
                                    }
                                }.getOrNull()
                                out.add(bmp)
                            }
                            finish(out)
                        }, 110L)
                    }.onFailure { finish(List(items.size) { null }) }
                }
            }
        }, "KaTeXBridge")
        wv.webViewClient = object : WebViewClient() {}
        val lp = ViewGroup.LayoutParams(viewW, 120)
        runCatching { root?.addView(wv, lp) }
        wv.measure(View.MeasureSpec.makeMeasureSpec(viewW, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY))
        wv.layout(0, 0, viewW, 120)
        wv.loadDataWithBaseURL(BASE_URL, buildHtml(items, widthCssPx, fontSizePx), "text/html", "UTF-8", null)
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
