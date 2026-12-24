package com.youyun.zymusic

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object SodaPassport {
    private const val API_BASE = "https://api.qishui.com"
    private const val AUTH_PATH = "/.__zymusic_qishui_auth__/"
    private const val SEED_URL = API_BASE + AUTH_PATH + "seed.html"
    private const val HOST_URL = API_BASE + AUTH_PATH + "host.html"
    private const val GLUE_PATH = API_BASE + AUTH_PATH + "sdk-glue.js"
    private const val GLUE_URL =
        "https://lf-headquarters-speed.yhgfb-cn-static.com/obj/rc-client-security/web/glue/1.0.0.36/sdk-glue.js"
    private const val BDMS_URL =
        "https://lf-headquarters-speed.yhgfb-cn-static.com/obj/rc-client-security/web/stable/1.0.0.41/bdms.js"
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) SodaMusic/3.5.2 Chrome/136.0.7103.59 " +
        "Electron/36.4.0-rs.22.release.main.1 TTElectron/36.4.0-rs.22.release.main.1 Safari/537.36"
    private val cookieOrigins = listOf(
        API_BASE, "https://qishui.com", "https://www.qishui.com",
        "https://bff-pc.qishui.com", "https://music.douyin.com",
        "https://luna-web.douyin.com", "https://douyin.com",
        "https://sso.douyin.com", "https://passport.douyin.com"
    )
    private val sessionNames = listOf(
        "sessionid", "sessionid_ss", "sid_guard", "sid_tt", "uid_tt", "uid_tt_ss"
    )

    private val initMutex = Mutex()
    private val requestMutex = Mutex()
    private val callbacks = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val secureRandom = SecureRandom()

    @Volatile private var webView: WebView? = null
    @Volatile private var scripts: Map<String, ByteArray> = emptyMap()
    @Volatile private var ready = false
    @Volatile private var browserInfo = ""
    @Volatile private var pageWaiter: Pair<String, CompletableDeferred<Unit>>? = null

    private data class Identity(
        val deviceId: String, val installId: String,
        val portrait: String, val msToken: String
    )

    private lateinit var identity: Identity

    private val bridge = object {
        @JavascriptInterface
        fun onResult(requestId: String, payload: String) {
            callbacks.remove(requestId)?.complete(payload)
        }

        @JavascriptInterface
        fun onError(requestId: String, message: String) {
            callbacks.remove(requestId)?.completeExceptionally(
                IllegalStateException(message.ifBlank { "汽水登录安全请求失败" })
            )
        }
    }

    data class QrTicket(
        val token: String,
        val scanUrl: String,
        val frontier: Boolean,
        val trace: String,
        val douyinScanUrl: String = "",
        val seedCookies: Map<String, String> = emptyMap()
    ) {
        var confirmMisses: Int = 0
        var verifyTicket: String = ""
        var verifyUrl: String = ""
        var verifySdkUrl: String = ""
        var verifyCandidatesLog: String = ""
    }

    sealed class QrState {
        object Waiting : QrState()
        object Scanned : QrState()
        object Expired : QrState()
        data class Success(val cookie: String) : QrState()
        data class Failed(val message: String) : QrState()
        data class Retrying(val message: String) : QrState()
        data class VerifyRequired(
            val url: String,
            val message: String,
            val ticket: String = "",
            val sdkUrl: String = ""
        ) : QrState()
    }

    private fun loadIdentity(context: Context): Identity {
        val prefs = context.getSharedPreferences("qishui_passport", Context.MODE_PRIVATE)
        fun value(key: String, create: () -> String): String =
            prefs.getString(key, null)?.takeIf { it.isNotBlank() }
                ?: create().also { prefs.edit().putString(key, it).apply() }
        fun digits(length: Int): String = buildString {
            append(secureRandom.nextInt(8) + 1)
            repeat(length - 1) { append(secureRandom.nextInt(10)) }
        }
        val storedToken = prefs.getString("ms_token", null).orEmpty()
        val msToken = storedToken.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{118}==$")) }
            ?: (Base64.getUrlEncoder().withoutPadding()
                .encodeToString(ByteArray(88).also(secureRandom::nextBytes)) + "==")
                .also { prefs.edit().putString("ms_token", it).apply() }
        return Identity(
            deviceId = value("device_id") { digits(16) },
            installId = value("install_id") { digits(15) },
            portrait = value("portrait") { "${UUID.randomUUID()}.login" },
            msToken = msToken
        )
    }

    private fun fetchScript(context: Context, url: String, size: Int, sha256: String): ByteArray {
        val cacheFile = java.io.File(context.filesDir, "qishui-" + sha256.take(16) + ".js")
        runCatching {
            if (cacheFile.isFile) {
                val bytes = cacheFile.readBytes()
                val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString("") { "%02x".format(it) }
                if (bytes.size == size && digest == sha256) return bytes
            }
        }
        var last: Exception? = null
        repeat(2) {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("Accept-Encoding", "identity")
                check(conn.responseCode == 200) { "汽水登录组件暂时不可用，请稍后重试" }
                val bytes = conn.inputStream.use { it.readBytes() }
                val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString("") { "%02x".format(it) }
                check(bytes.size == size && digest == sha256) { "汽水登录组件校验失败，请重试" }
                runCatching { cacheFile.writeBytes(bytes) }
                return bytes
            } catch (e: Exception) { last = e }
        }
        throw last ?: IllegalStateException("汽水登录组件暂时不可用，请稍后重试")
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    private suspend fun ensureReady(context: Context, onStage: (String) -> Unit = {}) = initMutex.withLock {
        if (ready && browserInfo.isNotBlank() && webView != null) return@withLock
        if (!::identity.isInitialized) identity = loadIdentity(context.applicationContext)
        if (scripts.isEmpty()) {
            onStage("正在下载汽水登录组件…")
            scripts = withContext(Dispatchers.IO) {
                kotlinx.coroutines.coroutineScope {
                    val glue = async { GLUE_PATH to fetchScript(context.applicationContext, GLUE_URL, 94515, "42f03c3d8f25c3b4f8c499b456999377b1a9d7c5238a0a95d252d6a64ae91b13") }
                    val bdms = async { BDMS_URL to fetchScript(context.applicationContext, BDMS_URL, 238184, "dd918a8d2028d68b47407e205eae01d9d674daa51013bc6c5efc0573e4b0a8e0") }
                    mapOf(glue.await(), bdms.await())
                }
            }
        }
        withContext(Dispatchers.Main.immediate) {
            if (webView == null) {
                val cookies = CookieManager.getInstance().apply { setAcceptCookie(true) }
                webView = WebView(context.applicationContext).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.userAgentString = UA
                    cookies.setAcceptThirdPartyCookies(this, true)
                    addJavascriptInterface(bridge, "ZyQishuiBridge")
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?, request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            return target != SEED_URL && target != HOST_URL
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?, request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString().orEmpty()
                            val path = url.substringBefore('?').replace(Regex("(?<!:)//+"), "/")
                            if (path == GLUE_PATH || path == BDMS_URL) {
                                val bytes = scripts[path]
                                    ?: return WebResourceResponse("application/javascript", "UTF-8", null)
                                return WebResourceResponse("application/javascript", "UTF-8", bytes.inputStream())
                            }
                            val html = when (url) {
                                SEED_URL -> "<!doctype html><html><head><meta charset=\"utf-8\"></head><body></body></html>"
                                HOST_URL -> hostHtml()
                                else -> return super.shouldInterceptRequest(view, request)
                            }
                            return WebResourceResponse("text/html", "UTF-8", html.byteInputStream())
                        }

                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                val waiter = pageWaiter
                                if (waiter != null && request.url?.toString() == waiter.first) {
                                    pageWaiter = null
                                    waiter.second.completeExceptionally(IllegalStateException("汽水安全页面加载失败，请重试"))
                                }
                            }
                        }

                        override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?) {
                            super.onReceivedHttpError(view, request, errorResponse)
                            if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                val waiter = pageWaiter
                                if (waiter != null && request.url?.toString() == waiter.first) {
                                    pageWaiter = null
                                    waiter.second.completeExceptionally(IllegalStateException("汽水安全页面加载失败，请重试"))
                                }
                            }
                        }

                        override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                            pageWaiter?.second?.completeExceptionally(IllegalStateException("汽水安全页面已崩溃，请重试"))
                            pageWaiter = null
                            ready = false
                            webView = null
                            return true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val waiter = pageWaiter
                            if (waiter != null && url == waiter.first) {
                                pageWaiter = null
                                waiter.second.complete(Unit)
                            }
                        }
                    }
                    val w = View.MeasureSpec.makeMeasureSpec(980, View.MeasureSpec.EXACTLY)
                    val h = View.MeasureSpec.makeMeasureSpec(760, View.MeasureSpec.EXACTLY)
                    measure(w, h)
                    layout(0, 0, 980, 760)
                }
            }
        }
        onStage("正在初始化汽水安全环境…")
        loadPage(SEED_URL)
        evaluate(
            "localStorage.setItem('xmst', ${JSONObject.quote(identity.msToken)});" +
                "localStorage.setItem('xmsty', ${JSONObject.quote(identity.msToken)});true;"
        )
        onStage("正在加载汽水安全运行时…")
        try {
            loadPage(HOST_URL)
            val deadline = System.currentTimeMillis() + 20000
            var state = ""
            while (System.currentTimeMillis() < deadline) {
                state = runCatching {
                    evaluate("JSON.stringify({ready:Boolean(window.__zySecurityReady&&window.__zySecurityReady()),glue:typeof window._SdkGlueInit,bdms:typeof window.bdms,map:window._sdkGlueVersionMap?String(window._sdkGlueVersionMap.bdmsVersion||''):''})")
                }.getOrDefault("")
                if (state.replace("\\\"", "\"").contains("\"ready\":true")) break
                delay(100)
            }
            check(state.replace("\\\"", "\"").contains("\"ready\":true")) {
                "汽水安全运行时未就绪（$state），请刷新二维码重试"
            }
        } catch (e: Exception) {
            destroyWebView()
            throw e
        }
        onStage("正在生成设备指纹…")
        val info = JSONObject(invokeBridge("__zyGetBrowserInfo"))
        browserInfo = info.optString("encrypted")
        check(browserInfo.isNotBlank()) { "汽水登录浏览器安全信息生成失败" }
        ready = true
    }

    private fun hostHtml(): String = """
<!doctype html>
<html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<script src="${AUTH_PATH}sdk-glue.js"></script>
<script>
window._SdkGlueInit({ self: { aid: 386088, pageId: 24554 }, bdms: { aid: 386088, paths: ['/passport'] } });
function xor5Hex(value) {
  const bytes = new TextEncoder().encode(String(value));
  let result = '';
  for (const byte of bytes) result += (byte ^ 5).toString(16);
  return result;
}
async function storageStatus() {
  let usage, quota;
  try { const e = await navigator.storage.estimate(); usage = e.usage; quota = e.quota; } catch (_) {}
  let size = 0;
  try { for (const k in localStorage) { if (Object.prototype.hasOwnProperty.call(localStorage, k)) size += localStorage[k].length; } } catch (_) { size = -1; }
  return {
    indexedDB: { idb: typeof indexedDB, open: indexedDB && typeof indexedDB.open, indexedDB: typeof indexedDB, IDBKeyRange: typeof IDBKeyRange, openDatabase: typeof window.openDatabase, isSafari: false, hasFetch: typeof fetch === 'function' && fetch.toString().includes('[native code') },
    localStorage: { isSupportLStorage: true, size, write: true },
    storageQuotaStatus: { usage, quota, isPrivate: Boolean(quota && quota < 120000000) }
  };
}
function webglInfo() {
  try {
    const canvas = document.createElement('canvas');
    const gl = canvas.getContext('webgl') || canvas.getContext('experimental-webgl');
    const debug = gl && gl.getExtension('WEBGL_debug_renderer_info');
    return { vendor: gl && gl.getParameter(debug && debug.UNMASKED_VENDOR_WEBGL), renderer: gl && gl.getParameter(debug && debug.UNMASKED_RENDERER_WEBGL) };
  } catch (_) { return {}; }
}
window.__zyBrowserInfo = async function () {
  let permissions = [];
  try { const p = await navigator.permissions.query({ name: 'notifications' }); permissions = [{ name: 'notifications', state: p.state }]; } catch (_) {}
  const navigation = performance.getEntries()[0] || {};
  const info = {
    hardwareConcurrency: navigator.hardwareConcurrency,
    webdriver: Boolean(navigator.webdriver || /headless/i.test(navigator.userAgent)),
    chromedriver: false, shelldriver: false,
    plugins: navigator.plugins ? navigator.plugins.length : 0,
    permissions,
    innerHeight: window.innerHeight, innerWidth: window.innerWidth,
    outerHeight: window.outerHeight, outerWidth: window.outerWidth,
    stoargeStatus: await storageStatus(),
    webgl: webglInfo(),
    notificationPermission: window.Notification ? Notification.permission : 'none',
    request_host: 'resources',
    request_pathname: '/main.asar/main.html',
    performance: {
      timeOrigin: performance.timeOrigin,
      usedJSHeapSize: performance.memory ? performance.memory.usedJSHeapSize : 'unsupport',
      navigationTiming: {
        decodedBodySize: navigation.decodedBodySize,
        entryType: navigation.entryType,
        initiatorType: navigation.initiatorType,
        name: navigation.name,
        renderBlockingStatus: navigation.renderBlockingStatus,
        serverTiming: (navigation.serverTiming || []).map(item => item.name).join(','),
        guleStart: 'none',
        guleDuration: 'none'
      }
    },
    browser: {
      t: String(Date.now()).split('').reverse().join(''),
      bit_protocol: 'false',
      bit_helper: false
    }
  };
  return { encrypted: xor5Hex(JSON.stringify(info)) };
};
window.__zyGetBrowserInfo = async function (requestId) {
  try {
    const result = await window.__zyBrowserInfo();
    window.ZyQishuiBridge.onResult(requestId, JSON.stringify(result));
  } catch (error) {
    window.ZyQishuiBridge.onError(requestId, String(error && error.message || error));
  }
};
window.__zyPassportRequest = function (requestId, request) {
  try {
    const xhr = new XMLHttpRequest();
    xhr.open(request.method || 'GET', request.url, true);
    for (const [name, value] of Object.entries(request.headers || {})) {
      if (/^(user-agent|referer|origin)$/i.test(name)) continue;
      try { xhr.setRequestHeader(name, String(value)); } catch (_) {}
    }
    xhr.timeout = request.timeout || 30000;
    xhr.onload = () => window.ZyQishuiBridge.onResult(requestId, JSON.stringify({
      status: xhr.status, body: xhr.responseText, responseURL: xhr.responseURL
    }));
    xhr.onerror = () => window.ZyQishuiBridge.onError(requestId, '汽水登录网络请求失败');
    xhr.ontimeout = () => window.ZyQishuiBridge.onError(requestId, '汽水登录网络请求超时');
    xhr.send(request.body == null ? null : request.body);
  } catch (error) {
    window.ZyQishuiBridge.onError(requestId, String(error && error.message || error));
  }
};
window.__zySecurityReady = function () {
  return Boolean(window.bdms && window._sdkGlueVersionMap && window._sdkGlueVersionMap.bdmsVersion);
};
</script></head><body></body></html>
""".trimIndent()

    private suspend fun loadPage(url: String) {
        val waiter = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main.immediate) {
            pageWaiter?.second?.cancel()
            pageWaiter = url to waiter
            webView?.loadUrl(url) ?: error("汽水登录安全页面未初始化")
        }
        withTimeout(20000) { waiter.await() }
    }

    private suspend fun evaluate(script: String): String {
        val result = CompletableDeferred<String>()
        withContext(Dispatchers.Main.immediate) {
            webView?.evaluateJavascript(script) { value -> result.complete(value ?: "null") }
                ?: error("汽水登录安全页面未初始化")
        }
        return withTimeout(8000) { result.await() }
    }

    private suspend fun destroyWebView() = withContext(Dispatchers.Main.immediate) {
        val current = webView ?: return@withContext
        webView = null
        ready = false
        browserInfo = ""
        pageWaiter?.second?.cancel()
        pageWaiter = null
        runCatching {
            current.stopLoading()
            current.removeJavascriptInterface("ZyQishuiBridge")
            current.onPause()
            current.destroy()
        }
    }

    private suspend fun invokeBridge(functionName: String, payload: JSONObject? = null): String {
        val requestId = UUID.randomUUID().toString()
        val result = CompletableDeferred<String>()
        callbacks[requestId] = result
        val args = buildString {
            append(JSONObject.quote(requestId))
            if (payload != null) append(',').append(payload.toString())
        }
        withContext(Dispatchers.Main.immediate) {
            webView?.evaluateJavascript("window.$functionName && window.$functionName($args);", null)
                ?: error("汽水登录安全页面未初始化")
        }
        return try {
            withTimeout(35000) { result.await() }
        } finally {
            callbacks.remove(requestId)
        }
    }

    private suspend fun collectCookies(): String = withContext(Dispatchers.Main.immediate) {
        val manager = CookieManager.getInstance()
        val merged = linkedMapOf<String, String>()
        cookieOrigins.forEach { origin ->
            manager.getCookie(origin).orEmpty().split(';').forEach { part ->
                val i = part.indexOf('=')
                if (i > 0) {
                    val name = part.substring(0, i).trim()
                    val value = part.substring(i + 1).trim()
                    if (name.isNotBlank() && value.isNotBlank()) merged[name] = value
                }
            }
        }
        manager.flush()
        merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private data class Response(
        val status: Int,
        val body: String,
        val cookie: String,
        val responseUrl: String = ""
    )

    private suspend fun request(
        context: Context,
        method: String,
        pathname: String,
        trace: String,
        params: Map<String, String> = emptyMap(),
        form: Map<String, String>? = null,
        onStage: (String) -> Unit = {},
        extraHeaders: Map<String, String> = emptyMap()
    ): Response = requestMutex.withLock {
        ensureReady(context, onStage)
        val query = linkedMapOf(
            "passport_jssdk_version" to "2.4.13",
            "passport_jssdk_type" to "normal",
            "is_from_ttaccountsdk" to "1",
            "aid" to "386088",
            "language" to "zh",
            "account_sdk_source" to "web",
            "p_js_v" to "2.4.13",
            "p_js_t" to "pro",
            "p_zt" to "3.3.5",
            "p_ver" to "1.0.29",
            "request_host" to "app%3A%2F%2Fresources",
            "p_bd" to "1.0.0.41",
            "biz_trace_id" to trace,
            "is_new_login" to "1",
            "is_from_iesaccountsaas" to "1",
            "device_id" to identity.deviceId,
            "install_id" to identity.installId,
            "did" to identity.deviceId,
            "iid" to identity.installId,
            "device_platform" to "PC",
            "version_code" to "3.5.2",
            "account_sdk_source_info" to browserInfo,
            "msToken" to identity.msToken
        ).apply { putAll(params) }
        val target = API_BASE + pathname + "?" +
            query.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
        val traceId = ByteArray(16).also(secureRandom::nextBytes)
            .joinToString("") { "%02x".format(it) }
        val headers = linkedMapOf(
            "Accept" to "application/json, text/javascript",
            "x-tt-passport-verify-portrait" to identity.portrait,
            "x-tt-passport-trace-id" to trace,
            "x-tt-trace-id" to "00-$traceId-${traceId.take(16)}-01"
        )
        val body = form?.entries?.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        if (body != null) {
            headers["Content-Type"] = "application/x-www-form-urlencoded"
            headers["x-ss-stub"] = md5Hex(body).uppercase()
        }
        headers.putAll(extraHeaders)
        val payload = JSONObject().apply {
            put("method", method.uppercase())
            put("url", target)
            put("headers", JSONObject(headers as Map<*, *>))
            put("body", body ?: JSONObject.NULL)
            put("timeout", 30000)
        }
        val result = JSONObject(invokeBridge("__zyPassportRequest", payload))
        val status = result.optInt("status", 0)
        val responseUrl = result.optString("responseURL")
        check(responseUrl.contains("a_bogus=") && responseUrl.contains("msToken=")) {
            "汽水登录安全参数注入失败，请更新 Android System WebView 后重试"
        }
        check(status in 200..399) { "汽水登录服务 HTTP $status" }
        Response(status, result.optString("body"), collectCookies(), responseUrl)
    }

    private suspend fun clearSessionCookies() = withContext(Dispatchers.Main.immediate) {
        val manager = CookieManager.getInstance()
        cookieOrigins.forEach { origin ->
            sessionNames.forEach { name ->
                manager.setCookie(origin, "$name=; Max-Age=0; Path=/; Secure")
                manager.setCookie(origin, "$name=; Max-Age=0; Path=/; Domain=.qishui.com; Secure")
            }
        }
        manager.flush()
    }

    private fun douyinScanUrl(indexUrl: String, token: String): String {
        if (token.isBlank()) return indexUrl
        val base = indexUrl.ifBlank {
            "https://bff-pc.qishui.com/ucenter_web/app/sdk-next?device_platform=PC" +
                "&next_url=https%3A%2F%2Fbff-pc.qishui.com%2Fucenter_web%2Fapp%2Fsdk-next"
        }
        if (base.contains("uc_sdk=scan-auth")) return base
        val fixed = base.replace(
            "next_url=https%3A%2F%2Fbff-pc.qishui.com%2Fucenter&",
            "next_url=https%3A%2F%2Fbff-pc.qishui.com%2Fucenter_web%2Fapp%2Fsdk-next&"
        )
        val sep = if (fixed.contains("?")) "&" else "?"
        return fixed + sep + "qr_source_aid=386088&token=" + enc(token) + "&uc_sdk=scan-auth"
    }

    suspend fun createQr(context: Context, onStage: (String) -> Unit = {}): QrTicket {
        onStage("正在准备汽水登录…")
        val trace = UUID.randomUUID().toString().take(8)
        onStage("正在生成二维码…")
        ensureReady(context, onStage)
        clearSessionCookies()
        withContext(Dispatchers.Main.immediate) {
            CookieManager.getInstance().setCookie(
                API_BASE, "biz_trace_id=$trace; Path=/; Domain=qishui.com; Secure; SameSite=Lax"
            )
            CookieManager.getInstance().flush()
        }
        val response = request(
            context, "GET", "/passport/web/get_qrcode/", trace,
            params = linkedMapOf(
                "next" to API_BASE, "need_logo" to "false", "need_short_url" to "false"
            ),
            onStage = onStage
        )
        val root = JSONObject(response.body)
        val data = root.optJSONObject("data") ?: root
        val errorCode = data.optInt("error_code", root.optInt("error_code", 0))
        if (errorCode == 2046) {
            val parsed = parseVerifyInfo(root, data)
            AppLog.event(AppLog.LOGIN, "soda_qr_create_2046", "keys" to parsed.keys, "hasTicket" to parsed.ticket.isNotBlank(), "hasUrl" to parsed.url.isNotBlank(), "candidates" to parsed.candidatesLog, "sdk" to SodaVerifyUrl.hostPath(parsed.sdkUrl))
            throw IllegalStateException("汽水登录触发安全验证，请稍后重试")
        }
        check(errorCode == 0) { "汽水二维码创建失败（$errorCode）" }
        val token = data.optString("token")
        check(token.isNotBlank()) { "汽水二维码缺少确认凭据" }
        val indexUrl = data.optString("qrcode_index_url")
        val scanToken = Regex("""[?&]token=([^&]+)""").find(indexUrl)?.groupValues?.get(1)
            ?.let { java.net.URLDecoder.decode(it, "UTF-8") }?.takeIf { it.isNotBlank() } ?: token
        val scanUrl = "https://bff-pc.qishui.com/light/invoke/scan_login?token=${enc(scanToken)}" +
            "&os=Windows&computer_name=ZYMusic"
        val frontier = data.optString("is_frontier").lowercase() in listOf("true", "1")
        return QrTicket(token, scanUrl, frontier, trace, douyinScanUrl = douyinScanUrl(indexUrl, scanToken))
    }

    private fun pickSessionCookie(raw: String): String? {
        val jar = linkedMapOf<String, String>()
        raw.split(';').forEach { part ->
            val i = part.indexOf('=')
            if (i > 0) {
                val name = part.substring(0, i).trim()
                val value = part.substring(i + 1).trim()
                if (name.isNotBlank() && value.isNotBlank()) jar[name] = value
            }
        }
        if (jar["sessionid"].isNullOrBlank() && !jar["sessionid_ss"].isNullOrBlank()) {
            jar["sessionid"] = jar["sessionid_ss"]!!
        }
        if (jar["sessionid"].isNullOrBlank()) return null
        val names = listOf(
            "sessionid", "sessionid_ss", "sid_guard", "sid_tt", "uid_tt", "uid_tt_ss",
            "ssid_ucp_v1", "sid_ucp_v1", "passport_csrf_token", "ttwid", "odin_tt", "n_mh",
            "passport_assist_user", "session_tlb_tag", "uid"
        )
        return names.mapNotNull { name -> jar[name]?.let { "$name=$it" } }
            .joinToString("; ").takeIf { it.isNotBlank() }
    }

    private fun followRedirects(redirectUrl: String, seed: String): String? = runCatching {
        val jar = linkedMapOf<String, String>()
        seed.split(';').forEach { part ->
            val i = part.indexOf('=')
            if (i > 0) jar[part.substring(0, i).trim()] = part.substring(i + 1).trim()
        }
        var current: URL? = if (redirectUrl.startsWith("http", true)) URL(redirectUrl)
        else URL(API_BASE + "/" + redirectUrl.trimStart('/'))
        var hops = 0
        while (current != null && hops < 8) {
            val conn = current.openConnection() as HttpURLConnection
            conn.connectTimeout = 12000
            conn.readTimeout = 12000
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
            val cookieStr = jar.entries.joinToString("; ") { "${it.key}=${it.value}" }
            if (cookieStr.isNotBlank()) conn.setRequestProperty("Cookie", cookieStr)
            val code = conn.responseCode
            conn.headerFields["Set-Cookie"].orEmpty().forEach { header ->
                val pair = header.substringBefore(';').trim()
                val i = pair.indexOf('=')
                if (i > 0) {
                    val name = pair.substring(0, i).trim()
                    val value = pair.substring(i + 1).trim()
                    if (name.isNotBlank() && value.isNotBlank()) jar[name] = value
                }
            }
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            current = if (code in 300..399 && !location.isNullOrBlank()) {
                URL(current, location)
            } else null
            hops++
        }
        pickSessionCookie(jar.entries.joinToString("; ") { "${it.key}=${it.value}" })
    }.getOrNull()


    private data class VerifyInfo(
        val ticket: String,
        val url: String,
        val sdkUrl: String,
        val keys: String,
        val candidatesLog: String
    )

    private fun parseVerifyInfo(root: JSONObject, data: JSONObject): VerifyInfo {
        var ticket = ""
        val candidates = mutableListOf<SodaVerifyUrl.Candidate>()
        val keys = linkedSetOf<String>()
        fun walk(obj: Any?, depth: Int) {
            if (depth > 6 || obj == null) return
            when (obj) {
                is JSONObject -> {
                    val it = obj.keys()
                    while (it.hasNext()) {
                        val key = it.next()
                        keys.add(key)
                        val value = obj.opt(key)
                        if (value is String && value.isNotBlank()) {
                            val lower = key.lowercase()
                            if (ticket.isBlank() && lower in listOf(
                                    "verify_auth_ticket", "auth_ticket", "verify_ticket", "verifyauth_ticket", "std_verify_token"
                                )) ticket = value
                            if (value.startsWith("http") &&
                                (lower == "url" || lower == "schema" || lower == "scheme" ||
                                    ((lower.contains("verify") || lower.contains("auth") || lower.contains("h5")) &&
                                        (lower.contains("url") || lower.contains("link"))) ||
                                    SodaVerifyUrl.isStaticResourceUrl(value))) {
                                candidates.add(SodaVerifyUrl.Candidate(key, value))
                            }
                            if (value.trimStart().startsWith("{")) {
                                runCatching { walk(JSONObject(value), depth + 1) }
                            }
                        } else walk(value, depth + 1)
                    }
                }
                is org.json.JSONArray -> for (i in 0 until obj.length()) walk(obj.opt(i), depth + 1)
            }
        }
        walk(root, 0); walk(data, 0)
        val url = SodaVerifyUrl.pick(candidates)
        val sdkUrl = SodaVerifyUrl.pickSdkUrl(candidates)
        val candidatesLog = candidates
            .distinctBy { it.url }
            .joinToString("|") { it.key + "=" + SodaVerifyUrl.hostPath(it.url) }
            .take(800)
        return VerifyInfo(ticket, url, sdkUrl, keys.joinToString(",").take(500), candidatesLog)
    }

    private suspend fun pollVerifyAuthTicket(context: Context, ticket: QrTicket): Boolean {
        if (ticket.verifyTicket.isBlank()) return false
        val response = request(
            context, "GET", "/passport/safe/verify_auth_ticket/", ticket.trace,
            params = linkedMapOf(
                "verify_auth_ticket" to ticket.verifyTicket,
                "auth_ticket" to ticket.verifyTicket,
                "verify_ticket" to ticket.verifyTicket,
                "std_verify_token" to ticket.verifyTicket,
                "token" to ticket.token,
                "is_new_login" to "1",
                "next" to API_BASE
            )
        )
        val root = JSONObject(response.body)
        val data = root.optJSONObject("data") ?: root
        val errorCode = data.optInt("error_code", root.optInt("error_code", -1))
        val status = data.optString("status").lowercase()
        val passed = errorCode == 0 && (status in listOf("", "1", "3", "success", "confirmed", "passed", "verified") ||
            data.optString("verified").lowercase() in listOf("true", "1") ||
            data.optString("passed").lowercase() in listOf("true", "1"))
        AppLog.event(AppLog.LOGIN, "soda_verify_auth_ticket", "errorCode" to errorCode, "status" to status, "passed" to passed)
        return passed
    }

    suspend fun checkQr(context: Context, ticket: QrTicket): QrState = runCatching {
        if (requestMutex.isLocked) return@runCatching QrState.Waiting
        if (ticket.verifyTicket.isNotBlank()) {
            val passed = runCatching { pollVerifyAuthTicket(context, ticket) }.getOrDefault(false)
            if (passed) {
                ticket.verifyTicket = ""
                ticket.verifyUrl = ""
                ticket.verifySdkUrl = ""
            }
        }
        val csrf = ticket.seedCookies["passport_csrf_token"].orEmpty()
        val response = request(
            context, "POST", "/passport/web/check_qrconnect/", ticket.trace,
            form = linkedMapOf(
                "need_logo" to "false",
                "need_short_url" to "false",
                "is_frontier" to ticket.frontier.toString(),
                "token" to ticket.token,
                "is_new_login" to "1",
                "next" to API_BASE
            ),
            extraHeaders = if (csrf.isNotBlank()) {
                mapOf("x-tt-passport-csrf-token" to csrf)
            } else emptyMap()
        )
        val root = JSONObject(response.body)
        val data = root.optJSONObject("data") ?: root
        val seed = buildString {
            append(ticket.seedCookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
            append("; ").append(response.cookie)
            append("; ").append(data.optString("session_cookie"))
        }
        val errorCode = data.optInt("error_code", root.optInt("error_code", 0))
        val status = data.optString("status").lowercase()
        val confirmed = data.optString("logged_in").lowercase() in listOf("true", "1") ||
            status in listOf("3", "confirmed", "success")
        when {
            errorCode == 2046 -> {
                val parsed = parseVerifyInfo(root, data)
                if (parsed.ticket.isNotBlank()) ticket.verifyTicket = parsed.ticket
                if (parsed.sdkUrl.isNotBlank()) ticket.verifySdkUrl = parsed.sdkUrl
                val officialPage = parsed.url.ifBlank { ticket.douyinScanUrl }
                if (officialPage.isNotBlank() && officialPage != ticket.verifyUrl) {
                    AppLog.event(
                        AppLog.LOGIN, "soda_verify_url_pick",
                        "candidates" to parsed.candidatesLog,
                        "chosen" to SodaVerifyUrl.hostPath(officialPage),
                        "sdk" to SodaVerifyUrl.hostPath(ticket.verifySdkUrl),
                        "source" to if (parsed.url.isNotBlank()) "response" else "official-login-page"
                    )
                    ticket.verifyUrl = officialPage
                } else if (parsed.candidatesLog != ticket.verifyCandidatesLog) {
                    AppLog.event(
                        AppLog.LOGIN, "soda_verify_url_pick",
                        "candidates" to parsed.candidatesLog,
                        "chosen" to SodaVerifyUrl.hostPath(ticket.verifyUrl),
                        "sdk" to SodaVerifyUrl.hostPath(ticket.verifySdkUrl),
                        "source" to if (parsed.url.isNotBlank()) "response" else "official-login-page"
                    )
                }
                ticket.verifyCandidatesLog = parsed.candidatesLog
                AppLog.event(AppLog.LOGIN, "soda_qr_check_2046", "keys" to parsed.keys, "hasTicket" to ticket.verifyTicket.isNotBlank(), "hasUrl" to ticket.verifyUrl.isNotBlank(), "hasSdk" to ticket.verifySdkUrl.isNotBlank())
                QrState.VerifyRequired(
                    url = ticket.verifyUrl,
                    message = "官方要求身份验证，请在官方页面完成刷脸/短信/密码验证，完成后会自动继续登录",
                    ticket = ticket.verifyTicket,
                    sdkUrl = ticket.verifySdkUrl
                )
            }
            errorCode == 2 || status in listOf("expired", "timeout", "2", "5") -> QrState.Expired
            errorCode == 7 && !confirmed -> QrState.Waiting
            confirmed -> {
                var cookie = pickSessionCookie(seed)
                if (cookie == null) {
                    val redirect = data.optString("redirect_url")
                        .ifBlank { data.optString("redirectUrl") }
                    if (redirect.isNotBlank()) {
                        cookie = withContext(Dispatchers.IO) { followRedirects(redirect, seed) }
                    }
                }
                if (cookie == null) {
                    ticket.confirmMisses++
                    if (ticket.confirmMisses < 4) {
                        QrState.Retrying("已确认登录，正在获取账号会话…")
                    } else {
                        QrState.Failed("汽水授权完成，但未返回账号会话，请刷新二维码重试")
                    }
                } else {
                    val sessionCookie = cookie
                    var verified = false
                    repeat(3) {
                        if (!verified) {
                            verified = withContext(Dispatchers.IO) { verifyCookie(sessionCookie) }
                            if (!verified) delay(1200)
                        }
                    }
                    if (verified) {
                        QrState.Success(cookie)
                    } else {
                        ticket.confirmMisses++
                        if (ticket.confirmMisses < 3) {
                            QrState.Retrying("已确认登录，正在验证账号会话…")
                        } else {
                            QrState.Failed("汽水登录会话验证失败，请刷新二维码重试")
                        }
                    }
                }
            }
            errorCode != 0 -> QrState.Failed("汽水扫码确认失败（$errorCode），请刷新二维码")
            status in listOf("1", "scanned") -> QrState.Scanned
            else -> QrState.Waiting
        }
    }.getOrElse { e ->
        if (e is kotlinx.coroutines.CancellationException) throw e
        runCatching { destroyWebView() }
        QrState.Retrying("网络或安全组件波动，正在自动重试…")
    }

    suspend fun webViewSessionCookie(): String? = pickSessionCookie(collectCookies())

    fun normalizeManualCookie(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return null
        if (!cleaned.contains('=')) return "sessionid=$cleaned"
        return pickSessionCookie(cleaned) ?: cleaned
    }

    fun verifyCookie(cookie: String): Boolean = runCatching {
        val conn = URL("$API_BASE/luna/pc/me?aid=386088").openConnection() as HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 12000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Cookie", cookie)
        if (conn.responseCode !in 200..299) return false
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(body)
        fun findId(obj: JSONObject?): String {
            if (obj == null) return ""
            for (key in listOf("user_id", "userId", "uid", "id")) {
                val v = obj.optString(key)
                if (v.isNotBlank() && v != "0") return v
            }
            for (key in listOf("my_info", "user", "user_info", "data")) {
                val found = findId(obj.optJSONObject(key))
                if (found.isNotBlank()) return found
            }
            return ""
        }
        findId(root).isNotBlank()
    }.getOrDefault(false)
}
