package com.youyun.zymusic

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

class SpotifyLoginActivity : ComponentActivity() {
    private var root: FrameLayout? = null
    private var web: WebView? = null
    private var popup: WebView? = null
    private var done = false

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(view: WebView) {
        view.setBackgroundColor(Color.WHITE)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            useWideViewPort = true
            loadWithOverviewMode = true
            loadsImagesAutomatically = true
            blockNetworkImage = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            textZoom = 100
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = false
            userAgentString =
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        runCatching {
            if (androidx.webkit.WebViewFeature.isFeatureSupported(
                    androidx.webkit.WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST
                )
            ) {
                androidx.webkit.WebSettingsCompat.setRequestedWithHeaderOriginAllowList(
                    view.settings, emptySet()
                )
            }
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, true)
        }
        view.webViewClient = client()
        view.webChromeClient = chromeClient()
    }

    private fun client(): WebViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            if (request.isForMainFrame && Spotify.isRedirect(url)) {
                deliver(url)
                return true
            }
            return false
        }

        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
            if (Spotify.isRedirect(url)) {
                view.stopLoading()
                deliver(url)
            }
        }

        override fun onPageFinished(view: WebView, url: String) {
            CookieManager.getInstance().flush()
            if (done || !url.contains("accounts.spotify.com")) return
            view.evaluateJavascript(
                "(function(){return document.body?document.body.innerText:''})()"
            ) { text ->
                if (!done && text != null &&
                    (text.contains("client_id: Invalid", ignoreCase = true) ||
                        text.contains("INVALID_CLIENT", ignoreCase = true))
                ) {
                    done = true
                    AppLog.event(AppLog.LOGIN, "spotify_invalid_client")
                    setResult(RESULT_INVALID_CLIENT)
                    finish()
                }
            }
        }

        override fun onReceivedError(
            view: WebView, request: WebResourceRequest, error: WebResourceError
        ) {
            if (request.isForMainFrame) {
                AppLog.event(
                    AppLog.LOGIN, "spotify_webview_error",
                    "host" to request.url.host.orEmpty(),
                    "code" to error.errorCode
                )
            }
        }

        override fun onReceivedHttpError(
            view: WebView, request: WebResourceRequest, response: WebResourceResponse
        ) {
            if (request.isForMainFrame) {
                AppLog.event(
                    AppLog.LOGIN, "spotify_webview_http_error",
                    "host" to request.url.host.orEmpty(),
                    "code" to response.statusCode
                )
            }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            if (view === popup) {
                closePopup()
                return true
            }
            if (!done) {
                done = true
                setResult(RESULT_RENDERER_GONE)
                finish()
            }
            web = null
            return true
        }
    }

    private fun chromeClient(): WebChromeClient = object : WebChromeClient() {
        override fun onCreateWindow(
            view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message
        ): Boolean {
            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
            closePopup()
            val child = WebView(this@SpotifyLoginActivity)
            configure(child)
            popup = child
            root?.addView(
                child,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            transport.webView = child
            resultMsg.sendToTarget()
            return true
        }

        override fun onCloseWindow(window: WebView) {
            if (window === popup) closePopup()
        }
    }

    private fun closePopup() {
        popup?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        popup = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val authUrl = intent.getStringExtra(EXTRA_AUTH_URL)
        if (authUrl == null) {
            finish()
            return
        }
        val container = FrameLayout(this).apply { setBackgroundColor(Color.WHITE) }
        container.setOnApplyWindowInsetsListener { v, insets ->
            val bars = androidx.core.view.WindowInsetsCompat.toWindowInsetsCompat(insets, v).getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                    androidx.core.view.WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        root = container
        val view = WebView(this)
        configure(view)
        container.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(container)
        web = view
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val child = popup
                val main = web
                when {
                    child != null && child.canGoBack() -> child.goBack()
                    child != null -> closePopup()
                    main != null && main.canGoBack() -> main.goBack()
                    else -> finish()
                }
            }
        })
        if (savedInstanceState == null) view.loadUrl(authUrl) else view.restoreState(savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web?.saveState(outState)
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        super.onPause()
    }

    private fun deliver(url: String) {
        if (done) return
        done = true
        CookieManager.getInstance().flush()
        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_RESULT_URL, url))
        finish()
    }

    override fun onDestroy() {
        closePopup()
        web?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        web = null
        root = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_AUTH_URL = "auth_url"
        const val EXTRA_RESULT_URL = "result_url"
        const val RESULT_RENDERER_GONE = Activity.RESULT_FIRST_USER + 1
        const val RESULT_INVALID_CLIENT = Activity.RESULT_FIRST_USER + 2
    }
}
