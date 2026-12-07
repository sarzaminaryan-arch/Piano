package com.mohamadrezalak.pianoacademy

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.webkit.WebViewAssetLoader
import android.graphics.Typeface
import java.io.IOException

/**
 * پوستهٔ اندروید اپ «Piano Academy».
 *
 * کل اپ یک سایت ایستا است که داخل خود APK (پوشهٔ assets/www) قرار دارد و با
 * WebViewAssetLoader روی دامنهٔ امن `https://appassets.androidplatform.net`
 * سرو می‌شود؛ بنابراین:
 *  - هیچ سروری لازم نیست و هیچ درخواستی به اینترنت نمی‌رود،
 *  - origin امن است، پس localStorage / WebAudio / clipboard درست کار می‌کنند،
 *  - آدرس‌های مطلق مثل `/_next/static/...` بدون تغییر به فایل‌های assets نگاشت می‌شوند.
 */
class MainActivity : android.app.Activity() {

    private lateinit var webView: WebView
    private lateinit var loader: WebViewAssetLoader
    private lateinit var diag: TextView
    private var diagShown = false

    private val homeUrl = "https://appassets.androidplatform.net/index.html"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loader = WebViewAssetLoader.Builder()
            .addPathHandler("/", AssetsPathHandler())
            .build()

        diag = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#B3261E"))
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setPadding(24, 16, 24, 16)
            visibility = View.GONE
        }

        webView = WebView(this).apply {
            addJavascriptInterface(DiagBridge(), "AppDiag")
            setBackgroundColor(Color.parseColor("#0b1530"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                builtInZoomControls = false
                displayZoomControls = false
                textZoom = 100
                useWideViewPort = true
                loadWithOverviewMode = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
            }
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(HOOK, null)
                }

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse? {
                    val url = request.url
                    // جابه‌جایی بین صفحه‌ها در Next.js از فایل‌های RSC (`...?_rsc=...`) استفاده می‌کند؛
                    // آن درخواست‌ها را به فایل `index.txt` همان پوشه هدایت می‌کنیم تا ناوبری نرم بماند.
                    val query = url.query ?: ""
                    var path = url.path ?: "/"
                    if (query.contains("_rsc") && !path.substringAfterLast('/').contains('.')) {
                        if (!path.endsWith("/")) path += "/"
                        val rewritten = url.buildUpon().path(path + "index.txt").query(null).build()
                        return loader.shouldInterceptRequest(rewritten)
                    }
                    return loader.shouldInterceptRequest(url)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val url: Uri = request.url
                    if (url.host == "appassets.androidplatform.net") return false
                    // هر لینک بیرونی با مرورگر خود گوشی باز شود
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, url))
                        true
                    } catch (e: Throwable) {
                        true
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                    if (msg.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                        reportDiag("console: ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})")
                    }
                    return true
                }

                // میکروفون (حالت «گوش دادن با میکروفون» در تنظیمات اپ)
                override fun onPermissionRequest(request: PermissionRequest) {
                    val wantsAudio = request.resources.any { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }
                    if (wantsAudio) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                    } else {
                        request.deny()
                    }
                }
            }
        }

        val root = FrameLayout(this)
        root.addView(
            webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        root.addView(
            diag,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = android.view.Gravity.BOTTOM
            },
        )
        setContentView(root)

        if (savedInstanceState == null) {
            webView.loadUrl(homeUrl)
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    private fun reportDiag(message: String) {
        if (diagShown) return
        // خطاهای «بازیابی» React (#418، #419، #423، #425) یعنی React درخت را دوباره
        // ساخته و اپ سالم است؛ این‌ها را نشان نمی‌دهیم تا فقط خطاهای واقعی دیده شوند.
        if (BENIGN.any { message.contains(it) }) return
        diagShown = true
        runOnUiThread {
            diag.text = message.take(400)
            diag.visibility = View.VISIBLE
            diag.postDelayed({ diag.visibility = View.GONE }, 12_000)
            diag.setOnClickListener { diag.visibility = View.GONE }
        }
    }

    private inner class DiagBridge {
        @JavascriptInterface
        fun report(message: String?) {
            if (!message.isNullOrBlank()) reportDiag(message)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    @Deprecated("Back navigation inside the web app")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onDestroy() {
        webView.loadUrl("about:blank")
        webView.destroy()
        super.onDestroy()
    }

    /**
     * فایل‌های assets/www را سرو می‌کند؛ برای مسیرهای پوشه‌ای هم index.html را برمی‌گرداند
     * (چون خروجی Next در حالت `trailingSlash` است: /courses/ ← courses/index.html).
     */
    private inner class AssetsPathHandler : WebViewAssetLoader.PathHandler {
        override fun handle(path: String): WebResourceResponse? {
            val clean = path.trimStart('/').substringBefore('?').substringBefore('#')
            val candidates = mutableListOf<String>()
            when {
                clean.isEmpty() -> candidates += "index.html"
                clean.endsWith("/") -> candidates += clean + "index.html"
                else -> {
                    candidates += clean
                    if (!clean.substringAfterLast('/').contains('.')) candidates += "$clean/index.html"
                }
            }
            for (candidate in candidates) {
                val res = open("www/$candidate", 200, "OK")
                if (res != null) return res
            }
            return open("www/404.html", 404, "Not Found") ?: open("www/index.html", 200, "OK")
        }

        private fun open(assetPath: String, status: Int, reason: String): WebResourceResponse? = try {
            val stream = assets.open(assetPath)
            val headers = HashMap<String, String>()
            headers["Cache-Control"] = "no-cache"
            WebResourceResponse(mimeOf(assetPath), "utf-8", status, reason, headers, stream)
        } catch (e: IOException) {
            null
        }

        private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> "text/html"
            "js", "mjs" -> "text/javascript"
            "css" -> "text/css"
            "json", "map" -> "application/json"
            "txt" -> "text/x-component"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "ico" -> "image/x-icon"
            "woff2" -> "font/woff2"
            "woff" -> "font/woff"
            "ttf" -> "font/ttf"
            "webmanifest" -> "application/manifest+json"
            else -> "application/octet-stream"
        }
    }

    companion object {
        /**
         * هر خطای جاوااسکریپت را روی صفحه نشان می‌دهد (نوار قرمز پایین).
         * فقط برای عیب‌یابی است؛ در حالت عادی چیزی دیده نمی‌شود.
         */
        /** پیام‌هایی که خطای واقعی نیستند (بازیابی خودکار React / هیدریشن). */
        private val BENIGN = listOf(
            "Minified React error #418",
            "Minified React error #419",
            "Minified React error #421",
            "Minified React error #422",
            "Minified React error #423",
            "Minified React error #425",
            "Hydration failed",
            "ResizeObserver loop",
            "Script error.",
        )

        private const val HOOK = "(function(){if(window.__pianoDiag)return;window.__pianoDiag=1;" +
            "window.addEventListener('error',function(e){try{AppDiag.report('JS: '+e.message+' @ '+(e.filename||'').split('/').pop()+':'+(e.lineno||''));}catch(_){}});" +
            "window.addEventListener('unhandledrejection',function(e){try{var r=e.reason;AppDiag.report('Promise: '+String(r&&(r.stack||r.message||r)).slice(0,300));}catch(_){}});" +
            "})()"
    }
}
