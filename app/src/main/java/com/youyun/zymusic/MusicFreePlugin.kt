package com.youyun.zymusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume

object MusicFreeEngine {
    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun checkPlugin(context: Context, plugin: LxPluginInfo): String {
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return "脚本为空"
        val session = MfSession(context, plugin, script)
        return try {
            val info = withTimeoutOrNull(12000) { session.start() }
                ?: return "初始化超时"
            val label = buildList {
                if (info.optBoolean("hasSearch")) add("搜索")
                if (info.optBoolean("hasMedia")) add("播放")
                if (info.optBoolean("hasLyric")) add("歌词")
            }.joinToString("、")
            withContext(Dispatchers.IO) {
                LxPluginStore.setSourcesLabel(context, plugin.id, "MusicFree · $label", info.toString())
            }
            if (label.isBlank()) "已初始化，但未声明 search/getMediaSource" else "已初始化，支持 $label"
        } catch (e: Exception) {
            "初始化失败：${e.message ?: "脚本错误"}"
        } finally {
            session.destroy()
        }
    }

    suspend fun searchAll(context: Context, keyword: String): List<NeteaseTrack> {
        val plugins = withContext(Dispatchers.IO) {
            LxPluginStore.list(context).filter { it.enabled && it.kind == "mf" }
        }
        val out = mutableListOf<NeteaseTrack>()
        for (plugin in plugins) {
            out += runCatching { search(context, plugin, keyword, 1) }.getOrDefault(emptyList())
        }
        return out
    }

    suspend fun search(context: Context, plugin: LxPluginInfo, keyword: String, page: Int): List<NeteaseTrack> {
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return emptyList()
        val session = MfSession(context, plugin, script)
        return try {
            withTimeoutOrNull(12000) { session.start() } ?: return emptyList()
            val result = withTimeoutOrNull(30000) {
                session.call("search", JSONArray().put(keyword).put(page).put("music"))
            } ?: return emptyList()
            val data = result.optJSONArray("data") ?: JSONArray()
            (0 until data.length()).mapNotNull { i ->
                val item = data.optJSONObject(i) ?: return@mapNotNull null
                val title = item.optString("title").ifBlank { item.optString("name") }
                if (title.isBlank()) return@mapNotNull null
                val durationSec = item.optDouble("duration", 0.0)
                NeteaseTrack(
                    id = (plugin.id + item.optString("id") + title).hashCode().toLong(),
                    name = title,
                    artists = item.optString("artist").ifBlank { item.optString("singer") },
                    album = item.optString("album"),
                    coverUrl = item.optString("artwork").ifBlank { item.optString("cover") },
                    durationMs = if (durationSec > 10000) durationSec.toLong() else (durationSec * 1000).toLong(),
                    source = "musicfree",
                    extraId = plugin.id + "\n" + item.toString()
                )
            }
        } catch (e: Exception) {
            emptyList()
        } finally {
            session.destroy()
        }
    }

    suspend fun mediaSource(context: Context, extraId: String, preferQuality: String = "320k"): LxPlayResult {
        val pluginId = extraId.substringBefore("\n")
        val itemJson = extraId.substringAfter("\n", "")
        val plugin = withContext(Dispatchers.IO) {
            LxPluginStore.list(context).firstOrNull { it.id == pluginId && it.kind == "mf" }
        } ?: return LxPlayResult(null, "MusicFree 插件不存在或已被删除")
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return LxPlayResult(null, "插件脚本为空")
        val item = runCatching { JSONObject(itemJson) }.getOrNull()
            ?: return LxPlayResult(null, "歌曲数据损坏")
        val quality = when (preferQuality) {
            "128k" -> "low"; "flac" -> "high"; "flac24bit" -> "super"; else -> "standard"
        }
        val session = MfSession(context, plugin, script)
        return try {
            withTimeoutOrNull(12000) { session.start() }
                ?: return LxPlayResult(null, "插件初始化超时")
            var lastError = ""
            for (candidate in listOf(quality, "standard", "low").distinct()) {
                val result = runCatching {
                    withTimeoutOrNull(30000) {
                        session.call("getMediaSource", JSONArray().put(item).put(candidate))
                    }
                }.getOrElse { lastError = it.message.orEmpty(); null }
                val url = result?.optString("url").orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return LxPlayResult(url, qualityLabel = "MusicFree · ${plugin.name} $candidate")
                }
                if (result != null && url.isNotBlank()) lastError = "插件返回的不是有效播放地址"
            }
            LxPlayResult(null, lastError.ifBlank { "MusicFree 插件拿不到播放地址" })
        } catch (e: Exception) {
            LxPlayResult(null, e.message?.take(120)?.ifBlank { "插件错误" } ?: "插件错误")
        } finally {
            session.destroy()
        }
    }

    suspend fun lyric(context: Context, extraId: String): String {
        val pluginId = extraId.substringBefore("\n")
        val itemJson = extraId.substringAfter("\n", "")
        val plugin = withContext(Dispatchers.IO) {
            LxPluginStore.list(context).firstOrNull { it.id == pluginId && it.kind == "mf" }
        } ?: return ""
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return ""
        val item = runCatching { JSONObject(itemJson) }.getOrNull() ?: return ""
        val session = MfSession(context, plugin, script)
        return try {
            withTimeoutOrNull(12000) { session.start() } ?: return ""
            val result = withTimeoutOrNull(20000) {
                session.call("getLyric", JSONArray().put(item))
            } ?: return ""
            result.optString("rawLrc").ifBlank { result.optString("lrc") }
        } catch (e: Exception) {
            ""
        } finally {
            session.destroy()
        }
    }

    private class MfSession(
        private val context: Context,
        private val plugin: LxPluginInfo,
        private val script: String
    ) {
        private var webView: WebView? = null
        private var initedContinuation: kotlin.coroutines.Continuation<JSONObject>? = null
        private val pending = mutableMapOf<String, kotlin.coroutines.Continuation<JSONObject>>()
        private var seq = 0
        @Volatile private var destroyed = false

        suspend fun start(): JSONObject = suspendCancellableCoroutine { cont ->
            initedContinuation = cont
            mainHandler.post {
                if (destroyed) {
                    cont.resumeWith(Result.failure(IllegalStateException("插件已停止")))
                    return@post
                }
                runCatching { createAndLoad() }.onFailure {
                    cont.resumeWith(Result.failure(IllegalStateException("JS 引擎启动失败：${it.message}")))
                }
            }
        }

        suspend fun call(method: String, args: JSONArray): JSONObject =
            suspendCancellableCoroutine { cont ->
                val id = "c" + (++seq)
                pending[id] = cont
                mainHandler.post {
                    val js = "window.__mfCall(" + JSONObject.quote(id) + "," +
                        JSONObject.quote(method) + "," + JSONObject.quote(args.toString()) + ");"
                    webView?.evaluateJavascript(js, null)
                        ?: run {
                            pending.remove(id)
                            cont.resumeWith(Result.failure(IllegalStateException("JS 引擎未启动")))
                        }
                }
            }

        fun destroy() {
            destroyed = true
            mainHandler.post {
                runCatching {
                    webView?.stopLoading()
                    webView?.removeJavascriptInterface("__mfBridge")
                    webView?.destroy()
                }
                webView = null
            }
        }

        @SuppressLint("SetJavaScriptEnabled")
        private fun createAndLoad() {
            val wv = WebView(context)
            webView = wv
            wv.settings.apply {
                javaScriptEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                domStorageEnabled = false
                databaseEnabled = false
                blockNetworkLoads = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = WebSettings.LOAD_NO_CACHE
                mediaPlaybackRequiresUserGesture = true
            }
            wv.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (destroyed) return
                    val code = MF_PRELUDE +
                        "\n;try{\n(function(module,exports,require,env){\n" + script +
                        "\n})(window.__mfModule,window.__mfModule.exports,window.__mfRequire,window.__mfEnv);" +
                        "\nwindow.__mfInit();\n}catch(e){window.__mfBridge.scriptError(String((e&&e.stack)||e));}"
                    view?.evaluateJavascript(code, null)
                }
            }
            wv.addJavascriptInterface(Bridge(), "__mfBridge")
            wv.loadDataWithBaseURL(null, "<html><head><meta charset=\"utf-8\"></head><body></body></html>", "text/html", "utf-8", null)
        }

        private fun evalJs(js: String) {
            if (destroyed) return
            mainHandler.post { if (!destroyed) webView?.evaluateJavascript(js, null) }
        }

        inner class Bridge {
            @JavascriptInterface
            fun inited(infoJson: String) {
                val cont = initedContinuation
                initedContinuation = null
                cont?.resume(runCatching { JSONObject(infoJson) }.getOrDefault(JSONObject()))
            }

            @JavascriptInterface
            fun scriptError(message: String) {
                val cont = initedContinuation
                if (cont != null) {
                    initedContinuation = null
                    cont.resumeWith(Result.failure(IllegalStateException(message.take(200))))
                } else {
                    val all = pending.values.toList()
                    pending.clear()
                    all.forEach {
                        it.resumeWith(Result.failure(IllegalStateException(message.take(200))))
                    }
                }
            }

            @JavascriptInterface
            fun result(id: String, json: String) {
                val cont = pending.remove(id) ?: return
                cont.resume(runCatching { JSONObject(json) }.getOrDefault(JSONObject()))
            }

            @JavascriptInterface
            fun error(id: String, message: String) {
                val cont = pending.remove(id) ?: return
                cont.resumeWith(Result.failure(IllegalStateException(message.take(200).ifBlank { "插件返回失败" })))
            }

            @JavascriptInterface
            fun log(message: String) {
            }

            @JavascriptInterface
            fun request(id: String, url: String, optionsJson: String) {
                Thread {
                    val result = runCatching { doHttp(url, JSONObject(optionsJson)) }
                    result.onSuccess { resp ->
                        evalJs("window.__mfReqCb(" + JSONObject.quote(id) + ",null," + JSONObject.quote(resp.toString()) + ");")
                    }.onFailure { e ->
                        evalJs(
                            "window.__mfReqCb(" + JSONObject.quote(id) + "," +
                                JSONObject.quote(e.message ?: "网络请求失败") + ",null);"
                        )
                    }
                }.start()
            }

            @JavascriptInterface
            fun crypto(op: String, argsJson: String): String {
                return runCatching {
                    val args = JSONArray(argsJson)
                    fun b64(index: Int): ByteArray = Base64.decode(args.optString(index), Base64.DEFAULT)
                    fun enc(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    when (op) {
                        "hash" -> enc(MessageDigest.getInstance(args.optString(0)).digest(b64(1)))
                        "hmac" -> {
                            val mac = Mac.getInstance(args.optString(0))
                            mac.init(SecretKeySpec(b64(1), args.optString(0)))
                            enc(mac.doFinal(b64(2)))
                        }
                        "cipher" -> {
                            val alg = args.optString(0)
                            val mode = args.optString(1).ifBlank { "CBC" }
                            val encrypt = args.optBoolean(2)
                            val data = b64(3)
                            val key = b64(4)
                            val iv = b64(5)
                            val transformation = "$alg/$mode/PKCS5Padding"
                            val cipher = Cipher.getInstance(transformation)
                            val keySpec = SecretKeySpec(key, alg)
                            if (mode == "ECB" || iv.isEmpty()) {
                                cipher.init(if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE, keySpec)
                            } else {
                                cipher.init(
                                    if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE,
                                    keySpec, IvParameterSpec(iv)
                                )
                            }
                            enc(cipher.doFinal(data))
                        }
                        "pbkdf2" -> {
                            val spec = PBEKeySpec(
                                args.optString(0).toCharArray(), b64(1),
                                args.optInt(2).coerceIn(1, 100000), args.optInt(3).coerceIn(8, 512)
                            )
                            enc(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded)
                        }
                        "randomBytes" -> {
                            val bytes = ByteArray(args.optInt(0).coerceIn(0, 4096))
                            SecureRandom().nextBytes(bytes)
                            enc(bytes)
                        }
                        else -> ""
                    }
                }.getOrDefault("")
            }
        }

        private fun doHttp(urlText: String, options: JSONObject): JSONObject {
            val method = options.optString("method", "GET").uppercase().ifBlank { "GET" }
            val timeout = options.optInt("timeout", 20000).coerceIn(1000, 60000)
            val conn = URL(urlText).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = timeout
            conn.readTimeout = timeout
            conn.instanceFollowRedirects = true
            val headers = options.optJSONObject("headers")
            var hasUserAgent = false
            if (headers != null) {
                val keys = headers.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key.equals("User-Agent", true)) hasUserAgent = true
                    conn.setRequestProperty(key, headers.optString(key))
                }
            }
            if (!hasUserAgent) {
                conn.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                )
            }
            val form = options.optJSONObject("form")
            val bodyText: String? = when {
                form != null -> {
                    val pairs = mutableListOf<String>()
                    val keys = form.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        pairs.add(
                            URLEncoder.encode(key, "UTF-8") + "=" +
                                URLEncoder.encode(form.optString(key), "UTF-8")
                        )
                    }
                    if (headers?.has("Content-Type") != true) {
                        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    }
                    pairs.joinToString("&")
                }
                options.has("body") && !options.isNull("body") -> {
                    val body = options.opt("body")
                    if (body is String) body else body.toString()
                }
                else -> null
            }
            if (bodyText != null && method != "GET" && method != "HEAD") {
                conn.doOutput = true
                conn.outputStream.use { it.write(bodyText.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val bytes = stream?.readBytes() ?: ByteArray(0)
            val respHeaders = JSONObject()
            conn.headerFields.forEach { (key, values) ->
                if (key != null) respHeaders.put(key.lowercase(), values.joinToString(", "))
            }
            val statusMessage = conn.responseMessage ?: ""
            conn.disconnect()
            return JSONObject()
                .put("statusCode", code)
                .put("statusMessage", statusMessage)
                .put("headers", respHeaders)
                .put("body", String(bytes, Charsets.UTF_8))
                .put("bodyBase64", Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
    }
}

private const val MF_PRELUDE = """
(function(){
  var bridge = window.__mfBridge;
  var reqCallbacks = {};
  var reqSeq = 0;
  function bytesToBase64(bytes){
    var binary = ''; var chunk = 0x8000;
    for (var i = 0; i < bytes.length; i += chunk) binary += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
    return btoa(binary);
  }
  function base64ToBytes(text){
    var binary = atob(String(text || '').replace(/\s/g, ''));
    var bytes = new Uint8Array(binary.length);
    for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
    return bytes;
  }
  function hexToBytes(text){
    var clean = String(text || '').replace(/\s/g, '');
    if (clean.length % 2) clean = '0' + clean;
    var bytes = new Uint8Array(clean.length / 2);
    for (var i = 0; i < bytes.length; i++) bytes[i] = parseInt(clean.substr(i * 2, 2), 16);
    return bytes;
  }
  function bytesToHex(bytes){
    var out = '';
    for (var i = 0; i < bytes.length; i++) out += ('0' + bytes[i].toString(16)).slice(-2);
    return out;
  }
  function toBytes(data, encoding){
    if (data == null) return new Uint8Array(0);
    if (data && data._mfBytes) return data._mfBytes;
    if (typeof data === 'string') {
      var enc = String(encoding || 'utf-8').toLowerCase();
      if (enc === 'base64') return base64ToBytes(data);
      if (enc === 'hex') return hexToBytes(data);
      if (enc === 'binary' || enc === 'latin1') {
        var b = new Uint8Array(data.length);
        for (var i = 0; i < data.length; i++) b[i] = data.charCodeAt(i) & 0xff;
        return b;
      }
      return new TextEncoder().encode(data);
    }
    if (data instanceof ArrayBuffer) return new Uint8Array(data);
    if (ArrayBuffer.isView(data)) return new Uint8Array(data.buffer, data.byteOffset, data.byteLength);
    if (Array.isArray(data)) return new Uint8Array(data);
    return new TextEncoder().encode(String(data));
  }
  function bytesToString(bytes, encoding){
    var enc = String(encoding || 'utf-8').toLowerCase();
    if (enc === 'base64') return bytesToBase64(bytes);
    if (enc === 'hex') return bytesToHex(bytes);
    if (enc === 'binary' || enc === 'latin1') {
      var out = '';
      for (var i = 0; i < bytes.length; i++) out += String.fromCharCode(bytes[i]);
      return out;
    }
    return new TextDecoder('utf-8').decode(bytes);
  }
  function MfBuffer(bytes){ var b = new Uint8Array(bytes); Object.setPrototypeOf(b, MfBuffer.prototype); return b; }
  MfBuffer.prototype = Object.create(Uint8Array.prototype);
  MfBuffer.prototype.toString = function(encoding){ return bytesToString(this, encoding || 'utf-8'); };
  window.Buffer = {
    from: function(data, encoding){ return MfBuffer(toBytes(data, encoding)); },
    alloc: function(size){ return MfBuffer(new Uint8Array(size || 0)); },
    concat: function(list){
      var total = 0; list.forEach(function(b){ total += toBytes(b).length; });
      var out = new Uint8Array(total); var offset = 0;
      list.forEach(function(b){ var bytes = toBytes(b); out.set(bytes, offset); offset += bytes.length; });
      return MfBuffer(out);
    },
    isBuffer: function(v){ return v instanceof Uint8Array; }
  };
  function rawRequest(url, options){
    options = options || {};
    return new Promise(function(resolve, reject){
      var id = 'r' + (++reqSeq);
      reqCallbacks[id] = function(err, resp){ if (err) reject(err); else resolve(resp); };
      var opts = { method: options.method || 'GET', headers: options.headers || {}, timeout: options.timeout || 20000 };
      if (options.form) opts.form = options.form;
      if (options.body !== undefined && options.body !== null) opts.body = options.body;
      bridge.request(id, String(url), JSON.stringify(opts));
    });
  }
  window.__mfReqCb = function(id, err, respJson){
    var cb = reqCallbacks[id]; delete reqCallbacks[id];
    if (!cb) return;
    if (err) { cb(new Error(err)); return; }
    cb(null, JSON.parse(respJson));
  };
  window.fetch = function(url, options){
    options = options || {};
    return rawRequest(url, { method: options.method || 'GET', headers: options.headers || {}, body: options.body }).then(function(resp){
      return {
        ok: resp.statusCode >= 200 && resp.statusCode < 300,
        status: resp.statusCode,
        headers: { get: function(name){ return (resp.headers || {})[String(name).toLowerCase()] || null; } },
        text: function(){ return Promise.resolve(resp.body); },
        json: function(){ return Promise.resolve(JSON.parse(resp.body)); },
        arrayBuffer: function(){ return Promise.resolve(base64ToBytes(resp.bodyBase64).buffer); }
      };
    });
  };
  function bridgeCrypto(op, args){
    return base64ToBytes(bridge.crypto(op, JSON.stringify(args)));
  }
  function WordArray(bytes){
    this._mfBytes = toBytes(bytes);
    this.sigBytes = this._mfBytes.length;
    this.words = [];
    for (var i = 0; i < this._mfBytes.length; i += 4) {
      this.words.push(((this._mfBytes[i] || 0) << 24) | ((this._mfBytes[i + 1] || 0) << 16) |
        ((this._mfBytes[i + 2] || 0) << 8) | (this._mfBytes[i + 3] || 0));
    }
  }
  WordArray.prototype.toString = function(enc){
    if (!enc) return bytesToHex(this._mfBytes);
    return enc.stringify(this);
  };
  WordArray.prototype.concat = function(other){
    return new WordArray(window.Buffer.concat([this._mfBytes, toBytes(other)]));
  };
  WordArray.prototype.clone = function(){ return new WordArray(this._mfBytes); };
  var encoders = {
    Utf8: {
      parse: function(text){ return new WordArray(new TextEncoder().encode(String(text))); },
      stringify: function(wa){ return new TextDecoder('utf-8').decode(toBytes(wa)); }
    },
    Hex: {
      parse: function(text){ return new WordArray(hexToBytes(text)); },
      stringify: function(wa){ return bytesToHex(toBytes(wa)); }
    },
    Base64: {
      parse: function(text){ return new WordArray(base64ToBytes(text)); },
      stringify: function(wa){ return bytesToBase64(toBytes(wa)); }
    },
    Latin1: {
      parse: function(text){ return new WordArray(toBytes(text, 'latin1')); },
      stringify: function(wa){ return bytesToString(toBytes(wa), 'latin1'); }
    }
  };
  encoders.Utf16 = encoders.Utf8;
  function hashFn(algo){
    return function(data){ return new WordArray(bridgeCrypto('hash', [algo, bytesToBase64(toBytes(data))])); };
  }
  function hmacFn(algo){
    return function(data, key){
      return new WordArray(bridgeCrypto('hmac', [algo, bytesToBase64(toBytes(key)), bytesToBase64(toBytes(data))]));
    };
  }
  function cipherFn(alg){
    function run(encrypt, data, key, cfg){
      cfg = cfg || {};
      var mode = 'CBC';
      if (cfg.mode && cfg.mode._mfName) mode = cfg.mode._mfName;
      var keyBytes = toBytes(key);
      var ivBytes = cfg.iv ? toBytes(cfg.iv) : new Uint8Array(alg === 'AES' ? 16 : 8);
      var dataBytes;
      if (encrypt) dataBytes = toBytes(data);
      else if (data && data.ciphertext) dataBytes = toBytes(data.ciphertext);
      else if (typeof data === 'string') dataBytes = base64ToBytes(data);
      else dataBytes = toBytes(data);
      var out = bridgeCrypto('cipher', [alg, mode, encrypt, bytesToBase64(dataBytes),
        bytesToBase64(keyBytes), bytesToBase64(ivBytes)]);
      if (encrypt) {
        return { ciphertext: new WordArray(out), key: new WordArray(keyBytes), iv: new WordArray(ivBytes),
          toString: function(){ return bytesToBase64(out); } };
      }
      return new WordArray(out);
    }
    return {
      encrypt: function(data, key, cfg){ return run(true, data, key, cfg); },
      decrypt: function(data, key, cfg){ return run(false, data, key, cfg); }
    };
  }
  var CryptoJS = {
    enc: encoders,
    lib: { WordArray: { create: function(bytes){ return new WordArray(bytes); } } },
    MD5: hashFn('MD5'), SHA1: hashFn('SHA-1'), SHA256: hashFn('SHA-256'),
    SHA512: hashFn('SHA-512'), SHA224: hashFn('SHA-224'), SHA384: hashFn('SHA-384'),
    HmacMD5: hmacFn('HmacMD5'), HmacSHA1: hmacFn('HmacSHA1'),
    HmacSHA256: hmacFn('HmacSHA256'), HmacSHA512: hmacFn('HmacSHA512'),
    AES: cipherFn('AES'), DES: cipherFn('DES'), TripleDES: cipherFn('DESede'),
    mode: { ECB: { _mfName: 'ECB' }, CBC: { _mfName: 'CBC' }, CFB: { _mfName: 'CFB' },
      OFB: { _mfName: 'OFB' }, CTR: { _mfName: 'CTR' } },
    pad: { Pkcs7: {}, NoPadding: {}, ZeroPadding: {} },
    PBKDF2: function(password, salt, cfg){
      cfg = cfg || {};
      var keySize = (cfg.keySize || 4) * 32;
      return new WordArray(bridgeCrypto('pbkdf2',
        [String(password), bytesToBase64(toBytes(salt)), cfg.iterations || 1, keySize]));
    },
    algo: {}
  };
  CryptoJS.algo.MD5 = { create: function(){ return { update: function(){ return this; }, finalize: function(d){ return CryptoJS.MD5(d || ''); } }; } };
  function axiosRequest(config){
    config = config || {};
    var url = config.url || '';
    if (config.baseURL && !/^https?:\/\//.test(url)) url = config.baseURL.replace(/\/$/, '') + '/' + String(url).replace(/^\//, '');
    if (config.params) {
      var qsText = qsStringify(config.params);
      if (qsText) url += (url.indexOf('?') >= 0 ? '&' : '?') + qsText;
    }
    var headers = {};
    var srcHeaders = config.headers || {};
    Object.keys(srcHeaders).forEach(function(k){
      if (srcHeaders[k] && typeof srcHeaders[k] === 'object') {
        Object.keys(srcHeaders[k]).forEach(function(k2){ headers[k2] = srcHeaders[k][k2]; });
      } else headers[k] = srcHeaders[k];
    });
    var body = config.data;
    if (body !== undefined && body !== null && typeof body === 'object') {
      var ct = String(headers['Content-Type'] || headers['content-type'] || '');
      if (ct.indexOf('application/x-www-form-urlencoded') >= 0) body = qsStringify(body);
      else {
        body = JSON.stringify(body);
        if (!ct) headers['Content-Type'] = 'application/json';
      }
    }
    return rawRequest(url, { method: (config.method || 'get').toUpperCase(), headers: headers,
      body: body, timeout: config.timeout || 20000 }).then(function(resp){
      var data = resp.body;
      if (config.responseType === 'arraybuffer') data = base64ToBytes(resp.bodyBase64).buffer;
      else if (config.responseType !== 'text' && typeof data === 'string') {
        var t = data.trim();
        if ((t.startsWith('{') && t.endsWith('}')) || (t.startsWith('[') && t.endsWith(']'))) {
          try { data = JSON.parse(t); } catch (e) {}
        }
      }
      var response = { data: data, status: resp.statusCode, statusText: resp.statusMessage,
        headers: resp.headers || {}, config: config, request: {} };
      var validate = config.validateStatus || function(status){ return status >= 200 && status < 300; };
      if (!validate(resp.statusCode)) {
        var err = new Error('Request failed with status code ' + resp.statusCode);
        err.response = response; err.config = config;
        throw err;
      }
      return response;
    });
  }
  function axios(urlOrConfig, config){
    if (typeof urlOrConfig === 'string') { config = config || {}; config.url = urlOrConfig; return axiosRequest(config); }
    return axiosRequest(urlOrConfig);
  }
  ['get', 'delete', 'head', 'options'].forEach(function(method){
    axios[method] = function(url, config){ config = config || {}; config.url = url; config.method = method; return axiosRequest(config); };
  });
  ['post', 'put', 'patch'].forEach(function(method){
    axios[method] = function(url, data, config){
      config = config || {}; config.url = url; config.method = method; config.data = data; return axiosRequest(config);
    };
  });
  axios.create = function(defaults){
    defaults = defaults || {};
    var instance = function(urlOrConfig, config){
      var merged = Object.assign({}, defaults, typeof urlOrConfig === 'string' ? (config || {}) : urlOrConfig);
      if (typeof urlOrConfig === 'string') merged.url = urlOrConfig;
      merged.headers = Object.assign({}, defaults.headers || {}, merged.headers || {});
      return axiosRequest(merged);
    };
    ['get', 'delete', 'head', 'options'].forEach(function(method){
      instance[method] = function(url, config){ return instance(Object.assign({}, config || {}, { url: url, method: method })); };
    });
    ['post', 'put', 'patch'].forEach(function(method){
      instance[method] = function(url, data, config){ return instance(Object.assign({}, config || {}, { url: url, method: method, data: data })); };
    });
    instance.defaults = defaults;
    instance.interceptors = { request: { use: function(){} }, response: { use: function(){} } };
    return instance;
  };
  axios.defaults = { headers: { common: {} } };
  axios.interceptors = { request: { use: function(){} }, response: { use: function(){} } };
  axios.all = function(list){ return Promise.all(list); };
  axios.spread = function(fn){ return function(arr){ return fn.apply(null, arr); }; };
  function qsStringify(obj, prefix){
    if (!obj || typeof obj !== 'object') return '';
    var parts = [];
    Object.keys(obj).forEach(function(key){
      var value = obj[key];
      if (value === undefined || value === null) return;
      var name = prefix ? prefix + '[' + key + ']' : key;
      if (Array.isArray(value)) {
        value.forEach(function(v, i){
          if (v && typeof v === 'object') parts.push(qsStringify(v, name + '[' + i + ']'));
          else parts.push(encodeURIComponent(name) + '=' + encodeURIComponent(String(v)));
        });
      } else if (typeof value === 'object') parts.push(qsStringify(value, name));
      else parts.push(encodeURIComponent(name) + '=' + encodeURIComponent(String(value)));
    });
    return parts.filter(Boolean).join('&');
  }
  function qsParse(text){
    var out = {};
    String(text || '').replace(/^\?/, '').split('&').forEach(function(pair){
      if (!pair) return;
      var idx = pair.indexOf('=');
      var key = decodeURIComponent(idx >= 0 ? pair.slice(0, idx) : pair);
      var value = idx >= 0 ? decodeURIComponent(pair.slice(idx + 1).replace(/\+/g, ' ')) : '';
      var match = key.match(/^([^\[]+)((?:\[[^\]]*\])*)$/);
      if (!match) { out[key] = value; return; }
      var path = [match[1]];
      var rest = match[2].match(/\[([^\]]*)\]/g) || [];
      rest.forEach(function(seg){ path.push(seg.slice(1, -1)); });
      var target = out;
      for (var i = 0; i < path.length - 1; i++) {
        var nextIsArray = path[i + 1] === '' || /^\d+$/.test(path[i + 1]);
        if (target[path[i]] === undefined) target[path[i]] = nextIsArray ? [] : {};
        target = target[path[i]];
      }
      var last = path[path.length - 1];
      if (last === '') target.push(value);
      else if (target[last] === undefined) target[last] = value;
      else if (Array.isArray(target[last])) target[last].push(value);
      else target[last] = [target[last], value];
    });
    return out;
  }
  var he = {
    encode: function(text){
      return String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    },
    decode: function(text){
      var ta = document.createElement('textarea');
      ta.innerHTML = String(text);
      return ta.value;
    },
    escape: function(text){ return he.encode(text); },
    unescape: function(text){ return he.decode(text); }
  };
  function dayjs(input){
    var date;
    if (input === undefined || input === null) date = new Date();
    else if (input instanceof Date) date = new Date(input.getTime());
    else if (typeof input === 'number') date = new Date(input < 10000000000 ? input * 1000 : input);
    else if (input && input._mfDate) date = new Date(input._mfDate.getTime());
    else date = new Date(String(input).replace(/-/g, '/'));
    var obj = { _mfDate: date };
    function pad(n){ return ('0' + n).slice(-2); }
    obj.format = function(fmt){
      fmt = fmt || 'YYYY-MM-DD HH:mm:ss';
      return fmt.replace(/YYYY/g, date.getFullYear()).replace(/YY/g, String(date.getFullYear()).slice(-2))
        .replace(/MM/g, pad(date.getMonth() + 1)).replace(/M/g, date.getMonth() + 1)
        .replace(/DD/g, pad(date.getDate())).replace(/D/g, date.getDate())
        .replace(/HH/g, pad(date.getHours())).replace(/H/g, date.getHours())
        .replace(/mm/g, pad(date.getMinutes())).replace(/m/g, date.getMinutes())
        .replace(/ss/g, pad(date.getSeconds())).replace(/s/g, date.getSeconds())
        .replace(/SSS/g, ('00' + date.getMilliseconds()).slice(-3));
    };
    obj.unix = function(){ return Math.floor(date.getTime() / 1000); };
    obj.valueOf = function(){ return date.getTime(); };
    obj.toDate = function(){ return new Date(date.getTime()); };
    obj.toISOString = function(){ return date.toISOString(); };
    obj.year = function(){ return date.getFullYear(); };
    obj.month = function(){ return date.getMonth(); };
    obj.date = function(){ return date.getDate(); };
    obj.hour = function(){ return date.getHours(); };
    obj.minute = function(){ return date.getMinutes(); };
    obj.second = function(){ return date.getSeconds(); };
    obj.day = function(){ return date.getDay(); };
    function shift(amount, unit, sign){
      var d = new Date(date.getTime());
      var n = amount * sign;
      if (unit === 'year' || unit === 'years') d.setFullYear(d.getFullYear() + n);
      else if (unit === 'month' || unit === 'months') d.setMonth(d.getMonth() + n);
      else if (unit === 'day' || unit === 'days' || unit === 'date') d.setDate(d.getDate() + n);
      else if (unit === 'hour' || unit === 'hours') d.setHours(d.getHours() + n);
      else if (unit === 'minute' || unit === 'minutes') d.setMinutes(d.getMinutes() + n);
      else if (unit === 'second' || unit === 'seconds') d.setSeconds(d.getSeconds() + n);
      else d.setTime(d.getTime() + n);
      return dayjs(d);
    }
    obj.add = function(amount, unit){ return shift(amount, unit, 1); };
    obj.subtract = function(amount, unit){ return shift(amount, unit, -1); };
    obj.isBefore = function(other){ return date.getTime() < dayjs(other).valueOf(); };
    obj.isAfter = function(other){ return date.getTime() > dayjs(other).valueOf(); };
    obj.isSame = function(other){ return date.getTime() === dayjs(other).valueOf(); };
    obj.diff = function(other, unit){
      var ms = date.getTime() - dayjs(other).valueOf();
      if (unit === 'second' || unit === 'seconds') return Math.floor(ms / 1000);
      if (unit === 'minute' || unit === 'minutes') return Math.floor(ms / 60000);
      if (unit === 'hour' || unit === 'hours') return Math.floor(ms / 3600000);
      if (unit === 'day' || unit === 'days') return Math.floor(ms / 86400000);
      return ms;
    };
    obj.clone = function(){ return dayjs(date); };
    return obj;
  }
  dayjs.unix = function(sec){ return dayjs(sec * 1000); };
  dayjs.extend = function(){ return dayjs; };
  function bigInt(value){
    var v;
    if (value && value._mfBig !== undefined) v = value._mfBig;
    else if (typeof value === 'bigint') v = value;
    else if (typeof value === 'number') v = BigInt(Math.trunc(value));
    else v = BigInt(String(value === undefined ? 0 : value).trim() || '0');
    var obj = { _mfBig: v };
    function wrap(x){ return bigInt(x); }
    function other(x){ return x && x._mfBig !== undefined ? x._mfBig : bigInt(x)._mfBig; }
    obj.add = function(x){ return wrap(v + other(x)); };
    obj.plus = obj.add;
    obj.subtract = function(x){ return wrap(v - other(x)); };
    obj.minus = obj.subtract;
    obj.multiply = function(x){ return wrap(v * other(x)); };
    obj.times = obj.multiply;
    obj.divide = function(x){ return wrap(v / other(x)); };
    obj.div = obj.divide;
    obj.mod = function(x){ return wrap(v % other(x)); };
    obj.pow = function(x){ return wrap(v ** other(x)); };
    obj.modPow = function(exp, mod){
      var e = other(exp); var m = other(mod); var base = ((v % m) + m) % m; var result = 1n;
      while (e > 0n) { if (e & 1n) result = (result * base) % m; base = (base * base) % m; e >>= 1n; }
      return wrap(result);
    };
    obj.modInv = function(mod){
      var m = other(mod); var a = ((v % m) + m) % m;
      var t = 0n; var newT = 1n; var r = m; var newR = a;
      while (newR !== 0n) {
        var q = r / newR;
        var tmpT = t - q * newT; t = newT; newT = tmpT;
        var tmpR = r - q * newR; r = newR; newR = tmpR;
      }
      if (t < 0n) t += m;
      return wrap(t);
    };
    obj.compare = function(x){ var o = other(x); return v < o ? -1 : (v > o ? 1 : 0); };
    obj.compareTo = obj.compare;
    obj.eq = function(x){ return v === other(x); };
    obj.equals = obj.eq;
    obj.lt = function(x){ return v < other(x); };
    obj.lte = function(x){ return v <= other(x); };
    obj.gt = function(x){ return v > other(x); };
    obj.gte = function(x){ return v >= other(x); };
    obj.isZero = function(){ return v === 0n; };
    obj.isNegative = function(){ return v < 0n; };
    obj.isPositive = function(){ return v > 0n; };
    obj.abs = function(){ return wrap(v < 0n ? -v : v); };
    obj.negate = function(){ return wrap(-v); };
    obj.shiftLeft = function(n){ return wrap(v << BigInt(n)); };
    obj.shiftRight = function(n){ return wrap(v >> BigInt(n)); };
    obj.and = function(x){ return wrap(v & other(x)); };
    obj.or = function(x){ return wrap(v | other(x)); };
    obj.xor = function(x){ return wrap(v ^ other(x)); };
    obj.toString = function(radix){ return v.toString(radix || 10); };
    obj.toJSNumber = function(){ return Number(v); };
    obj.valueOf = function(){ return Number(v); };
    return obj;
  }
  bigInt.zero = bigInt(0); bigInt.one = bigInt(1); bigInt.minusOne = bigInt(-1);
  function cheerioLoad(html){
    var doc = new DOMParser().parseFromString(String(html || ''), 'text/html');
    function wrap(elements){
      var list = Array.prototype.slice.call(elements || []);
      var obj = { length: list.length };
      list.forEach(function(el, i){ obj[i] = el; });
      obj.toArray = function(){ return list.slice(); };
      obj.get = function(i){ return i === undefined ? list.slice() : list[i < 0 ? list.length + i : i]; };
      obj.eq = function(i){ return wrap(list[i < 0 ? list.length + i : i] ? [list[i < 0 ? list.length + i : i]] : []); };
      obj.first = function(){ return obj.eq(0); };
      obj.last = function(){ return obj.eq(-1); };
      obj.each = function(fn){ list.forEach(function(el, i){ fn.call(el, i, el); }); return obj; };
      obj.map = function(fn){
        var results = list.map(function(el, i){ return fn.call(el, i, el); });
        return { get: function(){ return results; }, toArray: function(){ return results; }, length: results.length };
      };
      obj.text = function(){
        if (arguments.length) { list.forEach(function(el){ el.textContent = arguments[0]; }); return obj; }
        return list.map(function(el){ return el.textContent || ''; }).join('');
      };
      obj.html = function(){
        if (arguments.length) { list.forEach(function(el){ el.innerHTML = arguments[0]; }); return obj; }
        return list.length ? list[0].innerHTML : null;
      };
      obj.attr = function(name, value){
        if (value === undefined) return list.length ? list[0].getAttribute(name) : undefined;
        list.forEach(function(el){ el.setAttribute(name, value); });
        return obj;
      };
      obj.prop = function(name){ return list.length ? list[0][name] : undefined; };
      obj.data = function(name){
        if (!list.length) return undefined;
        var v = list[0].getAttribute('data-' + name);
        return v === null ? undefined : v;
      };
      obj.val = function(){ return list.length ? list[0].value : undefined; };
      obj.find = function(selector){
        var found = [];
        list.forEach(function(el){
          if (el.querySelectorAll) Array.prototype.forEach.call(el.querySelectorAll(selector), function(x){ found.push(x); });
        });
        return wrap(found);
      };
      obj.children = function(selector){
        var found = [];
        list.forEach(function(el){
          Array.prototype.forEach.call(el.children || [], function(child){
            if (!selector || child.matches(selector)) found.push(child);
          });
        });
        return wrap(found);
      };
      obj.parent = function(){
        var found = [];
        list.forEach(function(el){ if (el.parentElement && found.indexOf(el.parentElement) < 0) found.push(el.parentElement); });
        return wrap(found);
      };
      obj.parents = function(selector){
        var found = [];
        list.forEach(function(el){
          var p = el.parentElement;
          while (p) { if (!selector || p.matches(selector)) found.push(p); p = p.parentElement; }
        });
        return wrap(found);
      };
      obj.next = function(){ return wrap(list.map(function(el){ return el.nextElementSibling; }).filter(Boolean)); };
      obj.prev = function(){ return wrap(list.map(function(el){ return el.previousElementSibling; }).filter(Boolean)); };
      obj.siblings = function(){
        var found = [];
        list.forEach(function(el){
          if (el.parentElement) Array.prototype.forEach.call(el.parentElement.children, function(c){ if (c !== el) found.push(c); });
        });
        return wrap(found);
      };
      obj.is = function(selector){ return list.length ? list[0].matches(selector) : false; };
      obj.hasClass = function(name){ return list.length ? list[0].classList.contains(name) : false; };
      obj.addClass = function(name){ list.forEach(function(el){ el.classList.add(name); }); return obj; };
      obj.removeClass = function(name){ list.forEach(function(el){ el.classList.remove(name); }); return obj; };
      obj.remove = function(){ list.forEach(function(el){ el.remove(); }); return obj; };
      obj.append = function(content){
        list.forEach(function(el){
          if (typeof content === 'string') el.insertAdjacentHTML('beforeend', content);
          else if (content && content.nodeType) el.appendChild(content);
        });
        return obj;
      };
      obj.filter = function(selectorOrFn){
        if (typeof selectorOrFn === 'function') return wrap(list.filter(function(el, i){ return selectorOrFn.call(el, i, el); }));
        return wrap(list.filter(function(el){ return el.matches(selectorOrFn); }));
      };
      obj.not = function(selector){ return wrap(list.filter(function(el){ return !el.matches(selector); })); };
      obj.slice = function(a, b){ return wrap(list.slice(a, b)); };
      return obj;
    }
    function dollar(input, context){
      if (typeof input === 'string') {
        var trimmed = input.trim();
        if (trimmed.startsWith('<')) {
          var holder = document.createElement('div');
          holder.innerHTML = trimmed;
          return wrap(holder.children);
        }
        var root = context ? (context[0] || context) : doc;
        try { return wrap(root.querySelectorAll(input)); } catch (e) { return wrap([]); }
      }
      if (input && input.nodeType) return wrap([input]);
      if (input && input.length !== undefined) return wrap(input.toArray ? input.toArray() : input);
      return wrap([]);
    }
    dollar.load = cheerioLoad;
    dollar.html = function(){ return doc.documentElement ? doc.documentElement.outerHTML : ''; };
    dollar.text = function(){ return doc.body ? doc.body.textContent : ''; };
    dollar.root = function(){ return wrap([doc.documentElement]); };
    return dollar;
  }
  var cheerio = { load: cheerioLoad, default: { load: cheerioLoad } };
  function webdavClient(baseUrl, options){
    options = options || {};
    var auth = '';
    if (options.username) auth = 'Basic ' + btoa(options.username + ':' + (options.password || ''));
    function fullUrl(path){
      if (/^https?:\/\//.test(path)) return path;
      return String(baseUrl).replace(/\/$/, '') + '/' + String(path || '').replace(/^\//, '');
    }
    function davRequest(method, path, body, extraHeaders){
      var headers = Object.assign({}, extraHeaders || {});
      if (auth) headers['Authorization'] = auth;
      return rawRequest(fullUrl(path), { method: method, headers: headers, body: body }).then(function(resp){
        if (resp.statusCode >= 400) {
          var err = new Error('WebDAV ' + resp.statusCode);
          err.status = resp.statusCode; err.response = resp;
          throw err;
        }
        return resp;
      });
    }
    return {
      getDirectoryContents: function(path){
        return davRequest('PROPFIND', path || '/', '<?xml version="1.0"?><propfind xmlns="DAV:"><prop><displayname/><getcontentlength/><getlastmodified/><resourcetype/></prop></propfind>',
          { 'Depth': '1', 'Content-Type': 'application/xml' }).then(function(resp){
          var xml = new DOMParser().parseFromString(resp.body, 'text/xml');
          var responses = xml.getElementsByTagNameNS('*', 'response');
          var items = [];
          for (var i = 0; i < responses.length; i++) {
            var node = responses[i];
            function tag(name){
              var els = node.getElementsByTagNameNS('*', name);
              return els.length ? els[0].textContent : '';
            }
            var href = decodeURIComponent(tag('href'));
            var isDir = node.getElementsByTagNameNS('*', 'collection').length > 0;
            items.push({ filename: href, basename: href.replace(/\/$/, '').split('/').pop(),
              type: isDir ? 'directory' : 'file', size: parseInt(tag('getcontentlength') || '0', 10),
              lastmod: tag('getlastmodified') });
          }
          return items.slice(1);
        });
      },
      getFileContents: function(path, opts){
        return davRequest('GET', path).then(function(resp){
          if (opts && opts.format === 'text') return resp.body;
          return base64ToBytes(resp.bodyBase64).buffer;
        });
      },
      putFileContents: function(path, data){
        return davRequest('PUT', path, typeof data === 'string' ? data : bytesToString(toBytes(data))).then(function(){ return true; });
      },
      exists: function(path){
        return davRequest('PROPFIND', path, null, { 'Depth': '0' }).then(function(){ return true; }, function(){ return false; });
      },
      stat: function(path){
        return davRequest('PROPFIND', path, null, { 'Depth': '0' }).then(function(resp){
          return { filename: path, type: 'file', size: 0, lastmod: '' };
        });
      },
      createDirectory: function(path){ return davRequest('MKCOL', path).then(function(){ return true; }); },
      deleteFile: function(path){ return davRequest('DELETE', path).then(function(){ return true; }); },
      moveFile: function(from, to){
        return davRequest('MOVE', from, null, { 'Destination': fullUrl(to) }).then(function(){ return true; });
      },
      copyFile: function(from, to){
        return davRequest('COPY', from, null, { 'Destination': fullUrl(to) }).then(function(){ return true; });
      }
    };
  }
  var nodeCrypto = {
    createHash: function(algo){
      var chunks = [];
      var algoMap = { md5: 'MD5', sha1: 'SHA-1', sha256: 'SHA-256', sha512: 'SHA-512' };
      return {
        update: function(data){ chunks.push(toBytes(data)); return this; },
        digest: function(encoding){
          var out = bridgeCrypto('hash', [algoMap[String(algo).toLowerCase()] || 'MD5',
            bytesToBase64(window.Buffer.concat(chunks))]);
          return encoding ? bytesToString(out, encoding) : MfBuffer(out);
        }
      };
    },
    createHmac: function(algo, key){
      var chunks = [];
      var algoMap = { md5: 'HmacMD5', sha1: 'HmacSHA1', sha256: 'HmacSHA256', sha512: 'HmacSHA512' };
      return {
        update: function(data){ chunks.push(toBytes(data)); return this; },
        digest: function(encoding){
          var out = bridgeCrypto('hmac', [algoMap[String(algo).toLowerCase()] || 'HmacSHA256',
            bytesToBase64(toBytes(key)), bytesToBase64(window.Buffer.concat(chunks))]);
          return encoding ? bytesToString(out, encoding) : MfBuffer(out);
        }
      };
    },
    randomBytes: function(size, callback){
      var out = MfBuffer(bridgeCrypto('randomBytes', [size || 0]));
      if (typeof callback === 'function') { callback(null, out); return undefined; }
      return out;
    }
  };
  var modules = {
    'axios': axios,
    'cheerio': cheerio,
    'crypto-js': CryptoJS,
    'dayjs': dayjs,
    'big-integer': bigInt,
    'qs': { stringify: qsStringify, parse: qsParse },
    'he': he,
    'webdav': { createClient: webdavClient },
    'crypto': nodeCrypto,
    'buffer': { Buffer: window.Buffer },
    'querystring': { stringify: qsStringify, parse: qsParse },
    'url': { URL: window.URL, URLSearchParams: window.URLSearchParams }
  };
  window.__mfRequire = function(name){
    var key = String(name);
    if (modules[key]) return modules[key];
    if (key.startsWith('node:') && modules[key.slice(5)]) return modules[key.slice(5)];
    throw new Error('MusicFree 插件依赖的模块暂不支持: ' + key);
  };
  window.__mfModule = { exports: {} };
  window.__mfEnv = {
    os: 'android',
    appVersion: '1.1.0',
    getUserVariables: function(){ return {}; }
  };
  window.env = window.__mfEnv;
  window.process = { env: {}, platform: 'android', version: 'v18.0.0' };
  var nativeConsole = window.console || {};
  window.console = {
    log: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    info: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    warn: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    error: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    group: function(){}, groupEnd: function(){}
  };
  function pluginObject(){
    var exported = window.__mfModule.exports || {};
    return exported.default || exported;
  }
  window.__mfInit = function(){
    var plugin = pluginObject();
    bridge.inited(JSON.stringify({
      platform: plugin.platform || '',
      version: plugin.version || '',
      supportedSearchType: plugin.supportedSearchType || [],
      hasSearch: typeof plugin.search === 'function',
      hasMedia: typeof plugin.getMediaSource === 'function',
      hasLyric: typeof plugin.getLyric === 'function'
    }));
  };
  window.__mfCall = function(id, method, argsJson){
    var plugin = pluginObject();
    var fn = plugin[method];
    if (typeof fn !== 'function') { bridge.error(id, '插件未实现 ' + method); return; }
    var args = [];
    try { args = JSON.parse(argsJson); } catch (e) {}
    var result;
    try { result = fn.apply(plugin, args); }
    catch (e) { bridge.error(id, String((e && e.message) || e)); return; }
    Promise.resolve(result).then(function(value){
      bridge.result(id, JSON.stringify(value === undefined ? {} : value));
    }, function(err){
      bridge.error(id, String((err && err.message) || err || '插件返回失败'));
    });
  };
})();
"""
