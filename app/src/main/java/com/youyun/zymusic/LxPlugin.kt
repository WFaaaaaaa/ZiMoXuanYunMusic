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
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume

data class LxPluginInfo(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val enabled: Boolean,
    val sourcesLabel: String = "",
    val sourcesJson: String = "",
    val speedJson: String = "",
    val kind: String = "lx"
)

data class LxSpeedResult(
    val platform: String,
    val platformName: String,
    val quality: String,
    val state: String,
    val elapsedMs: Long = -1L,
    val error: String = ""
)

data class LxPlayResult(val url: String?, val error: String = "", val qualityLabel: String = "")

object LxPluginStore {
    private fun dir(context: Context): File = File(context.filesDir, "lx_plugins").apply { mkdirs() }
    private fun metaFile(context: Context): File = File(dir(context), "plugins.json")
    private fun scriptFile(context: Context, id: String): File = File(dir(context), "$id.js")

    fun list(context: Context): List<LxPluginInfo> {
        val file = metaFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                LxPluginInfo(
                    id = o.optString("id"),
                    name = o.optString("name").ifBlank { "未命名插件" },
                    version = o.optString("version"),
                    author = o.optString("author"),
                    description = o.optString("description"),
                    enabled = o.optBoolean("enabled", true),
                    sourcesLabel = o.optString("sourcesLabel"),
                    sourcesJson = o.optString("sourcesJson"),
                    speedJson = o.optString("speedJson"),
                    kind = o.optString("kind").ifBlank { "lx" }
                )
            }.filter { it.id.isNotBlank() && scriptFile(context, it.id).exists() }
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, plugins: List<LxPluginInfo>) {
        val arr = JSONArray()
        plugins.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id).put("name", p.name).put("version", p.version)
                    .put("author", p.author).put("description", p.description)
                    .put("enabled", p.enabled).put("sourcesLabel", p.sourcesLabel).put("sourcesJson", p.sourcesJson)
                    .put("speedJson", p.speedJson).put("kind", p.kind)
            )
        }
        metaFile(context).writeText(arr.toString())
    }

    fun script(context: Context, id: String): String =
        runCatching { scriptFile(context, id).readText() }.getOrDefault("")

    fun import(context: Context, script: String): LxPluginInfo {
        val clean = script.trim()
        require(clean.isNotBlank()) { "插件脚本为空" }
        require(clean.length <= 2 * 1024 * 1024) { "插件脚本过大（上限 2MB）" }
        require(!clean.trimStart().startsWith("<")) { "导入内容是网页不是脚本，请确认链接直达 .js 文件" }
        val isMusicFree = clean.contains("module.exports") || clean.contains("exports.default") ||
            (clean.contains("getMediaSource") && clean.contains("platform"))
        require(
            isMusicFree || clean.contains("@name") || clean.contains("EVENT_NAMES") || clean.contains("inited") ||
                clean.contains("globalThis") || clean.contains("lx")
        ) { "这不是洛雪或 MusicFree 插件脚本" }
        fun header(tag: String): String {
            val regex = Regex("""@""" + tag + """\s+([^\r\n*]+)""")
            return regex.find(clean.take(4000))?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }
        fun mfField(field: String): String =
            Regex(field + """\s*:\s*['"]([^'"]+)['"]""").find(clean.take(6000))?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val kind = if (isMusicFree) "mf" else "lx"
        val name = if (isMusicFree) {
            mfField("platform").ifBlank { header("name") }.ifBlank { "MusicFree 插件" }
        } else header("name").ifBlank { "洛雪音源插件" }
        val plugins = list(context).toMutableList()
        val existing = plugins.firstOrNull { it.name == name && it.kind == kind }
        val id = existing?.id ?: UUID.randomUUID().toString().replace("-", "")
        scriptFile(context, id).writeText(clean)
        val info = LxPluginInfo(
            id = id,
            name = name,
            version = header("version").ifBlank { mfField("version") },
            author = header("author").ifBlank { mfField("author") },
            description = header("description").ifBlank { mfField("description") },
            enabled = existing?.enabled ?: true,
            sourcesLabel = existing?.sourcesLabel.orEmpty(),
            kind = kind
        )
        if (existing != null) {
            plugins[plugins.indexOf(existing)] = info
        } else {
            plugins.add(info)
        }
        save(context, plugins)
        return info
    }

    fun setEnabled(context: Context, id: String, enabled: Boolean) {
        save(context, list(context).map { if (it.id == id) it.copy(enabled = enabled) else it })
    }

    fun setSourcesLabel(context: Context, id: String, label: String, sourcesJson: String = "") {
        save(
            context,
            list(context).map {
                if (it.id == id) it.copy(
                    sourcesLabel = label,
                    sourcesJson = sourcesJson.ifBlank { it.sourcesJson }
                ) else it
            }
        )
    }

    fun setSpeedResults(context: Context, id: String, results: List<LxSpeedResult>) {
        val arr = JSONArray()
        results.forEach { r ->
            arr.put(
                JSONObject()
                    .put("platform", r.platform).put("platformName", r.platformName)
                    .put("quality", r.quality).put("state", r.state)
                    .put("elapsedMs", r.elapsedMs).put("error", r.error)
            )
        }
        save(context, list(context).map { if (it.id == id) it.copy(speedJson = arr.toString()) else it })
    }

    fun delete(context: Context, id: String) {
        runCatching { scriptFile(context, id).delete() }
        save(context, list(context).filter { it.id != id })
    }
}

object LxPluginEngine {
    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun fetchMusicUrl(
        context: Context,
        platform: String,
        musicInfo: JSONObject,
        preferQuality: String = "320k"
    ): LxPlayResult {
        val plugins = withContext(Dispatchers.IO) { LxPluginStore.list(context).filter { it.enabled && it.kind == "lx" } }
        if (plugins.isEmpty()) return LxPlayResult(null, "")
        val lxSource = mapOf(
            "netease" to "wy", "wy" to "wy", "qq" to "tx", "tx" to "tx",
            "kugou" to "kg", "kugou_concept" to "kg", "kg" to "kg",
            "kuwo" to "kw", "kw" to "kw", "migu" to "mg", "mg" to "mg"
        )[platform] ?: return LxPlayResult(null, "")
        val pluginId = musicInfo.optString("id").ifBlank { musicInfo.optString("songmid") }
        if (pluginId.isBlank()) return LxPlayResult(null, "")
        val errors = mutableListOf<String>()
        for (plugin in plugins) {
            val declared = runCatching { JSONObject(plugin.sourcesJson) }.getOrNull()
            if (declared != null && declared.length() > 0 && !declared.has(lxSource)) continue
            val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
            if (script.isBlank()) continue
            val result = runPlugin(context, plugin, script, lxSource, musicInfo, preferQuality)
            if (!result.url.isNullOrBlank()) return result
            val readableError = when {
                result.error.contains("<html", true) || result.error.contains("Unexpected token '<'") ->
                    "服务器返回了网页而不是数据，请稍后重试"
                result.error.contains("is not valid JSON") -> "服务器返回数据异常，请稍后重试"
                result.error.contains("id missing", true) -> ""
                else -> result.error
            }
            if (readableError.isNotBlank()) errors.add("${plugin.name}：$readableError")
        }
        if (errors.isEmpty()) return LxPlayResult(null, "")
        return LxPlayResult(null, if (errors.isEmpty()) "插件拿不到播放地址" else "插件失败（" + errors.joinToString("；") + "）")
    }

    suspend fun checkPlugin(context: Context, plugin: LxPluginInfo): String {
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return "脚本为空"
        val session = LxSession(context, plugin, script)
        return try {
            val sources = withTimeoutOrNull(12000) { session.start() }
                ?: return "初始化超时"
            val label = sourcesLabel(sources)
            withContext(Dispatchers.IO) { LxPluginStore.setSourcesLabel(context, plugin.id, label, sources?.toString().orEmpty()) }
            if (label.isBlank()) "已初始化，但未声明音源" else "已初始化，支持 $label"
        } catch (e: Exception) {
            "初始化失败：${e.message ?: "脚本错误"}"
        } finally {
            session.destroy()
        }
    }

    suspend fun testPlugin(context: Context, plugin: LxPluginInfo): String {
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) return "测速失败：脚本为空"
        val declared = runCatching { JSONObject(plugin.sourcesJson) }.getOrNull()
        val useQq = declared != null && declared.length() > 0 && !declared.has("wy") && declared.has("tx")
        val info = if (useQq) {
            JSONObject().put("name", "晴天").put("singer", "周杰伦").put("source", "tx")
                .put("songmid", "0039MnYb0qxYhV").put("id", "0039MnYb0qxYhV")
                .put("albumName", "叶惠美").put("album", "叶惠美").put("interval", 0)
        } else {
            JSONObject().put("name", "海阔天空").put("singer", "Beyond").put("source", "wy")
                .put("songmid", "347230").put("id", "347230")
                .put("albumName", "海阔天空").put("album", "海阔天空").put("interval", 0)
        }
        val startedAt = System.currentTimeMillis()
        val result = runPlugin(context, plugin, script, if (useQq) "tx" else "wy", info, "320k")
        val elapsed = System.currentTimeMillis() - startedAt
        return if (!result.url.isNullOrBlank()) {
            "可用 · ${elapsed}ms"
        } else {
            "不可用 · ${elapsed}ms" + if (result.error.isNotBlank()) "（${result.error}）" else ""
        }
    }


    suspend fun testPluginDetailed(
        context: Context,
        plugin: LxPluginInfo,
        onMessage: (String) -> Unit = {},
        onResult: (LxSpeedResult) -> Unit
    ) {
        val script = withContext(Dispatchers.IO) { LxPluginStore.script(context, plugin.id) }
        if (script.isBlank()) { onMessage("脚本为空"); return }
        var declared = runCatching { JSONObject(plugin.sourcesJson) }.getOrNull()
        if (declared == null || declared.length() == 0) {
            onMessage("正在初始化获取支持平台…")
            checkPlugin(context, plugin)
            val refreshed = withContext(Dispatchers.IO) {
                LxPluginStore.list(context).firstOrNull { it.id == plugin.id }
            }
            declared = runCatching { JSONObject(refreshed?.sourcesJson.orEmpty()) }.getOrNull()
        }
        if (declared == null || declared.length() == 0) { onMessage("未获取到支持平台，无法测速"); return }
        onMessage("")
        val names = mapOf("wy" to "网易云", "tx" to "QQ音乐", "kw" to "酷我", "kg" to "酷狗", "mg" to "咪咕", "local" to "本地")
        val keys = mutableListOf<String>()
        val iter = declared.keys()
        while (iter.hasNext()) keys.add(iter.next())
        val finals = mutableListOf<LxSpeedResult>()
        for (key in keys) {
            val platformName = names[key] ?: key
            if (key == "local") {
                val skipped = LxSpeedResult(key, platformName, "", "skip")
                finals.add(skipped)
                onResult(skipped)
                continue
            }
            val qualitys = declared.optJSONObject(key)?.optJSONArray("qualitys")
            val qualityList = if (qualitys != null && qualitys.length() > 0) {
                (0 until qualitys.length()).map { qualitys.optString(it) }.filter { it.isNotBlank() }
            } else listOf("320k")
            for (quality in qualityList) {
                onResult(LxSpeedResult(key, platformName, quality, "testing"))
                val info = testMusicInfo(key)
                val startedAt = System.currentTimeMillis()
                val result = runPlugin(context, plugin, script, key, info, quality)
                val elapsed = System.currentTimeMillis() - startedAt
                val final = if (!result.url.isNullOrBlank()) {
                    LxSpeedResult(key, platformName, quality, "ok", elapsed)
                } else {
                    LxSpeedResult(key, platformName, quality, "fail", elapsed, result.error)
                }
                finals.add(final)
                onResult(final)
            }
        }
        withContext(Dispatchers.IO) { LxPluginStore.setSpeedResults(context, plugin.id, finals) }
    }

    private fun testMusicInfo(source: String): JSONObject {
        if (source == "wy") {
            return JSONObject().put("name", "海阔天空").put("singer", "Beyond").put("source", source)
                .put("songmid", "347230").put("id", "347230")
                .put("albumName", "海阔天空").put("album", "海阔天空").put("interval", 0)
        }
        val base = JSONObject().put("name", "晴天").put("singer", "周杰伦").put("source", source)
            .put("albumName", "叶惠美").put("album", "叶惠美").put("interval", 0)
        when (source) {
            "tx" -> base.put("songmid", "0039MnYb0qxYhV").put("id", "0039MnYb0qxYhV").put("strMediaMid", "0039MnYb0qxYhV")
            else -> base.put("songmid", "186016").put("id", "186016")
        }
        return base
    }

    private fun sourcesLabel(sources: JSONObject?): String {
        if (sources == null) return ""
        val names = mapOf(
            "wy" to "网易云", "tx" to "QQ音乐", "kw" to "酷我", "kg" to "酷狗",
            "mg" to "咪咕", "local" to "本地"
        )
        val keys = mutableListOf<String>()
        val iter = sources.keys()
        while (iter.hasNext()) keys.add(iter.next())
        return keys.joinToString("、") { names[it] ?: it }
    }

    private suspend fun runPlugin(
        context: Context,
        plugin: LxPluginInfo,
        script: String,
        lxSource: String,
        musicInfo: JSONObject,
        preferQuality: String
    ): LxPlayResult {
        val session = LxSession(context, plugin, script)
        return try {
            val sources = withTimeoutOrNull(12000) { session.start() }
                ?: return LxPlayResult(null, "初始化超时")
            val sourceInfo = sources?.optJSONObject(lxSource)
            if (sources != null && sources.length() > 0 && sourceInfo == null) {
                return LxPlayResult(null, "不支持该平台")
            }
            val qualitys = sourceInfo?.optJSONArray("qualitys")
            val declared = mutableListOf<String>()
            if (qualitys != null) {
                for (i in 0 until qualitys.length()) declared.add(qualitys.optString(i))
            }
            val qualityRank = listOf("128k", "320k", "flac", "flac24bit")
            val preferRank = qualityRank.indexOf(preferQuality).takeIf { it >= 0 } ?: 1
            val quality = when {
                declared.contains(preferQuality) -> preferQuality
                declared.isNotEmpty() -> declared
                    .filter { qualityRank.indexOf(it) in 0..preferRank }
                    .maxByOrNull { qualityRank.indexOf(it) }
                    ?: declared.minByOrNull { qualityRank.indexOf(it).takeIf { r -> r >= 0 } ?: Int.MAX_VALUE }
                    ?: declared.first()
                else -> preferQuality
            }
            val cleanInfo = JSONObject(musicInfo.toString())
            if (cleanInfo.optString("hash").isBlank()) cleanInfo.remove("hash")
            val url = withTimeoutOrNull(25000) { session.musicUrl(lxSource, cleanInfo, quality) }
                ?: return LxPlayResult(null, "获取播放地址超时")
            if (url.isBlank() || !(url.startsWith("http://") || url.startsWith("https://"))) {
                LxPlayResult(null, "插件返回的不是有效播放地址")
            } else {
                LxPlayResult(url, qualityLabel = "插件 · ${plugin.name} $quality")
            }
        } catch (e: Exception) {
            LxPlayResult(null, e.message?.take(120)?.ifBlank { "插件错误" } ?: "插件错误")
        } finally {
            session.destroy()
        }
    }

    private class LxSession(
        private val context: Context,
        private val plugin: LxPluginInfo,
        private val script: String
    ) {
        private var webView: WebView? = null
        private var initedContinuation: kotlin.coroutines.Continuation<JSONObject?>? = null
        private var musicContinuation: kotlin.coroutines.Continuation<String>? = null
        @Volatile private var destroyed = false

        suspend fun start(): JSONObject? = suspendCancellableCoroutine { cont ->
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

        suspend fun musicUrl(source: String, musicInfo: JSONObject, quality: String): String =
            suspendCancellableCoroutine { cont ->
                musicContinuation = cont
                mainHandler.post {
                    val js = "window.__lxCallMusicUrl(" +
                        JSONObject.quote(source) + "," +
                        JSONObject.quote(musicInfo.toString()) + "," +
                        JSONObject.quote(quality) + ");"
                    webView?.evaluateJavascript(js, null)
                        ?: cont.resumeWith(Result.failure(IllegalStateException("JS 引擎未启动")))
                }
            }

        fun destroy() {
            destroyed = true
            mainHandler.post {
                runCatching {
                    webView?.stopLoading()
                    webView?.removeJavascriptInterface("__lxBridge")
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
                    val info = JSONObject()
                        .put("name", plugin.name).put("version", plugin.version)
                        .put("author", plugin.author).put("description", plugin.description)
                        .put("rawScript", script)
                    val prelude = LX_PRELUDE.replace("__LX_SCRIPT_INFO_JSON__", JSONObject.quote(info.toString()))
                    val code = prelude + "\n;try{\n" + script +
                        "\n}catch(e){window.__lxBridge.scriptError(String((e&&e.stack)||e));}"
                    view?.evaluateJavascript(code, null)
                }
            }
            wv.addJavascriptInterface(Bridge(), "__lxBridge")
            wv.loadDataWithBaseURL(null, "<html><head><meta charset=\"utf-8\"></head><body></body></html>", "text/html", "utf-8", null)
        }

        private fun evalJs(js: String) {
            if (destroyed) return
            mainHandler.post { if (!destroyed) webView?.evaluateJavascript(js, null) }
        }

        inner class Bridge {
            @JavascriptInterface
            fun inited(dataJson: String) {
                val sources = runCatching { JSONObject(dataJson).optJSONObject("sources") }.getOrNull()
                val cont = initedContinuation
                initedContinuation = null
                cont?.resume(sources)
            }

            @JavascriptInterface
            fun scriptError(message: String) {
                val cont = initedContinuation
                if (cont != null) {
                    initedContinuation = null
                    cont.resumeWith(Result.failure(IllegalStateException(message.take(200))))
                } else {
                    val music = musicContinuation
                    musicContinuation = null
                    music?.resumeWith(Result.failure(IllegalStateException(message.take(200))))
                }
            }

            @JavascriptInterface
            fun resolveMusicUrl(url: String) {
                val cont = musicContinuation
                musicContinuation = null
                cont?.resume(url)
            }

            @JavascriptInterface
            fun rejectMusicUrl(message: String) {
                val cont = musicContinuation
                musicContinuation = null
                cont?.resumeWith(Result.failure(IllegalStateException(message.take(200).ifBlank { "插件返回失败" })))
            }

            @JavascriptInterface
            fun updateAlert(message: String) {
            }

            @JavascriptInterface
            fun log(message: String) {
            }

            @JavascriptInterface
            fun request(id: String, url: String, optionsJson: String) {
                Thread {
                    val result = runCatching { doHttp(url, JSONObject(optionsJson)) }
                    result.onSuccess { resp ->
                        evalJs("window.__lxReqCb(" + JSONObject.quote(id) + ",null," + JSONObject.quote(resp.toString()) + ");")
                    }.onFailure { e ->
                        evalJs(
                            "window.__lxReqCb(" + JSONObject.quote(id) + "," +
                                JSONObject.quote(e.message ?: "网络请求失败") + ",null);"
                        )
                    }
                }.start()
            }

            @JavascriptInterface
            fun crypto(op: String, argsJson: String): String {
                return runCatching {
                    val args = JSONArray(argsJson)
                    when (op) {
                        "md5" -> {
                            val text = args.optString(0)
                            MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
                                .joinToString("") { "%02x".format(it) }
                        }
                        "aesEncrypt" -> {
                            val data = Base64.decode(args.optString(0), Base64.DEFAULT)
                            val key = Base64.decode(args.optString(1), Base64.DEFAULT)
                            val iv = Base64.decode(args.optString(2), Base64.DEFAULT)
                            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
                            Base64.encodeToString(cipher.doFinal(data), Base64.NO_WRAP)
                        }
                        "rsaEncrypt" -> {
                            val data = Base64.decode(args.optString(0), Base64.DEFAULT)
                            val keyText = args.optString(1)
                                .replace("-----BEGIN PUBLIC KEY-----", "")
                                .replace("-----END PUBLIC KEY-----", "")
                                .replace("\\s".toRegex(), "")
                            val keyBytes = Base64.decode(keyText, Base64.DEFAULT)
                            val publicKey = KeyFactory.getInstance("RSA")
                                .generatePublic(X509EncodedKeySpec(keyBytes))
                            val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
                            cipher.init(Cipher.ENCRYPT_MODE, publicKey)
                            Base64.encodeToString(cipher.doFinal(data), Base64.NO_WRAP)
                        }
                        "randomBytes" -> {
                            val size = args.optInt(0).coerceIn(0, 4096)
                            val bytes = ByteArray(size)
                            SecureRandom().nextBytes(bytes)
                            Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                        else -> ""
                    }
                }.getOrDefault("")
            }

            @JavascriptInterface
            fun zlib(id: String, op: String, base64Data: String) {
                Thread {
                    val result = runCatching {
                        val data = Base64.decode(base64Data, Base64.DEFAULT)
                        val out = if (op == "deflate") {
                            val deflater = Deflater()
                            deflater.setInput(data)
                            deflater.finish()
                            val buffer = ByteArray(data.size + 1024)
                            val count = deflater.deflate(buffer)
                            deflater.end()
                            buffer.copyOf(count)
                        } else {
                            val inflater = Inflater()
                            inflater.setInput(data)
                            val chunks = mutableListOf<ByteArray>()
                            val buffer = ByteArray(8192)
                            while (!inflater.finished()) {
                                val count = inflater.inflate(buffer)
                                if (count <= 0) break
                                chunks.add(buffer.copyOf(count))
                            }
                            inflater.end()
                            chunks.fold(ByteArray(0)) { acc, chunk -> acc + chunk }
                        }
                        Base64.encodeToString(out, Base64.NO_WRAP)
                    }
                    result.onSuccess { encoded ->
                        evalJs("window.__lxZlibCb(" + JSONObject.quote(id) + ",null," + JSONObject.quote(encoded) + ");")
                    }.onFailure { e ->
                        evalJs(
                            "window.__lxZlibCb(" + JSONObject.quote(id) + "," +
                                JSONObject.quote(e.message ?: "zlib 失败") + ",null);"
                        )
                    }
                }.start()
            }
        }

        private fun doHttp(urlText: String, options: JSONObject): JSONObject {
            val method = options.optString("method", "GET").uppercase().ifBlank { "GET" }
            val timeout = options.optInt("timeout", 15000).coerceIn(1000, 60000)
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
            conn.disconnect()
            return JSONObject()
                .put("statusCode", code)
                .put("statusMessage", conn.responseMessage ?: "")
                .put("headers", respHeaders)
                .put("body", String(bytes, Charsets.UTF_8))
        }
    }
}

private const val LX_PRELUDE = """
(function(){
  var bridge = window.__lxBridge;
  var handlers = {};
  var reqCallbacks = {};
  var zlibCallbacks = {};
  var reqSeq = 0;
  function bytesToBase64(bytes){
    var binary = '';
    var chunk = 0x8000;
    for (var i = 0; i < bytes.length; i += chunk) {
      binary += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
    }
    return btoa(binary);
  }
  function base64ToBytes(text){
    var binary = atob(text || '');
    var bytes = new Uint8Array(binary.length);
    for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
    return bytes;
  }
  function hexToBytes(text){
    var clean = String(text || '').replace(/\s/g, '');
    var bytes = new Uint8Array(Math.floor(clean.length / 2));
    for (var i = 0; i < bytes.length; i++) bytes[i] = parseInt(clean.substr(i * 2, 2), 16);
    return bytes;
  }
  function bytesToHex(bytes){
    var out = '';
    for (var i = 0; i < bytes.length; i++) out += ('0' + bytes[i].toString(16)).slice(-2);
    return out;
  }
  function LxBuffer(bytes){ var b = new Uint8Array(bytes); Object.setPrototypeOf(b, LxBuffer.prototype); return b; }
  LxBuffer.prototype = Object.create(Uint8Array.prototype);
  LxBuffer.prototype.toString = function(encoding){ return bufToString(this, encoding || 'utf-8'); };
  function toBytes(data, encoding){
    if (data == null) return new Uint8Array(0);
    if (typeof data === 'string') {
      var enc = String(encoding || 'utf-8').toLowerCase();
      if (enc === 'base64') return base64ToBytes(data);
      if (enc === 'hex') return hexToBytes(data);
      if (enc === 'binary' || enc === 'latin1') {
        var bytes = new Uint8Array(data.length);
        for (var i = 0; i < data.length; i++) bytes[i] = data.charCodeAt(i) & 0xff;
        return bytes;
      }
      return new TextEncoder().encode(data);
    }
    if (data instanceof ArrayBuffer) return new Uint8Array(data);
    if (ArrayBuffer.isView(data)) return new Uint8Array(data.buffer, data.byteOffset, data.byteLength);
    if (Array.isArray(data)) return new Uint8Array(data);
    return new TextEncoder().encode(String(data));
  }
  function bufToString(buf, encoding){
    var bytes = toBytes(buf);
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
  var bufferUtil = {
    from: function(data, encoding){ return LxBuffer(toBytes(data, encoding)); },
    bufToString: bufToString
  };
  window.Buffer = {
    from: bufferUtil.from,
    alloc: function(size){ return LxBuffer(new Uint8Array(size || 0)); },
    concat: function(list){
      var total = 0; list.forEach(function(b){ total += toBytes(b).length; });
      var out = new Uint8Array(total); var offset = 0;
      list.forEach(function(b){ var bytes = toBytes(b); out.set(bytes, offset); offset += bytes.length; });
      return LxBuffer(out);
    },
    isBuffer: function(value){ return value instanceof Uint8Array; }
  };
  function request(url, options, callback){
    if (typeof options === 'function') { callback = options; options = {}; }
    options = options || {};
    var id = 'r' + (++reqSeq);
    reqCallbacks[id] = callback;
    var opts = { method: options.method || 'GET', headers: options.headers || {}, timeout: options.timeout || 15000 };
    if (options.form) opts.form = options.form;
    if (options.body !== undefined && options.body !== null) opts.body = options.body;
    bridge.request(id, String(url), JSON.stringify(opts));
  }
  window.__lxReqCb = function(id, err, respJson){
    var cb = reqCallbacks[id];
    delete reqCallbacks[id];
    if (!cb) return;
    if (err) { cb(new Error(err), null); return; }
    var resp = JSON.parse(respJson);
    var body = resp.body;
    if (typeof body === 'string') {
      var trimmed = body.trim();
      if ((trimmed.startsWith('{') && trimmed.endsWith('}')) || (trimmed.startsWith('[') && trimmed.endsWith(']'))) {
        try { body = JSON.parse(trimmed); } catch (e) {}
      }
    }
    cb(null, { statusCode: resp.statusCode, statusMessage: resp.statusMessage, headers: resp.headers || {}, body: body });
  };
  window.__lxZlibCb = function(id, err, base64){
    var cb = zlibCallbacks[id];
    delete zlibCallbacks[id];
    if (!cb) return;
    if (err) cb(new Error(err), null);
    else cb(null, LxBuffer(base64ToBytes(base64)));
  };
  function zlibCall(op, data, callback){
    var promise = new Promise(function(resolve, reject){
      var id = 'z' + (++reqSeq);
      zlibCallbacks[id] = function(err, buf){ if (err) reject(err); else resolve(buf); };
      bridge.zlib(id, op, bytesToBase64(toBytes(data)));
    });
    if (typeof callback === 'function') {
      promise.then(function(buf){ callback(null, buf); }, function(err){ callback(err, null); });
      return undefined;
    }
    return promise;
  }
  var scriptInfo = {};
  try { scriptInfo = JSON.parse(__LX_SCRIPT_INFO_JSON__); } catch (e) {}
  var lx = {
    EVENT_NAMES: { inited: 'inited', request: 'request', updateAlert: 'updateAlert' },
    env: 'mobile',
    version: '1.0.0',
    currentScriptInfo: scriptInfo,
    request: request,
    on: function(eventName, handler){ handlers[eventName] = handler; },
    send: function(eventName, data){
      if (eventName === 'inited') bridge.inited(JSON.stringify(data || {}));
      else if (eventName === 'updateAlert') bridge.updateAlert(JSON.stringify(data || {}));
    },
    utils: {
      buffer: bufferUtil,
      crypto: {
        md5: function(text){ return bridge.crypto('md5', JSON.stringify([String(text)])); },
        aesEncrypt: function(data, key, iv){
          var encoded = bridge.crypto('aesEncrypt', JSON.stringify([
            bytesToBase64(toBytes(data)), bytesToBase64(toBytes(key)), bytesToBase64(toBytes(iv))
          ]));
          return LxBuffer(base64ToBytes(encoded));
        },
        rsaEncrypt: function(data, key){
          var encoded = bridge.crypto('rsaEncrypt', JSON.stringify([
            bytesToBase64(toBytes(data)), String(key)
          ]));
          return LxBuffer(base64ToBytes(encoded));
        },
        randomBytes: function(size){
          return LxBuffer(base64ToBytes(bridge.crypto('randomBytes', JSON.stringify([size || 0]))));
        }
      },
      zlib: {
        inflate: function(data, callback){ return zlibCall('inflate', data, callback); },
        deflate: function(data, callback){ return zlibCall('deflate', data, callback); }
      }
    }
  };
  window.lx = lx;
  globalThis.lx = lx;
  var nativeConsole = window.console || {};
  window.console = {
    log: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    info: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    warn: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    error: function(){ bridge.log(Array.prototype.map.call(arguments, String).join(' ')); },
    group: function(){},
    groupEnd: function(){}
  };
  window.fetch = function(url, options){
    options = options || {};
    return new Promise(function(resolve, reject){
      request(url, { method: options.method || 'GET', headers: options.headers || {}, body: options.body, timeout: 20000 }, function(err, resp){
        if (err) { reject(err); return; }
        var text = typeof resp.body === 'string' ? resp.body : JSON.stringify(resp.body);
        resolve({
          ok: resp.statusCode >= 200 && resp.statusCode < 300,
          status: resp.statusCode,
          headers: { get: function(name){ return (resp.headers || {})[String(name).toLowerCase()] || null; } },
          text: function(){ return Promise.resolve(text); },
          json: function(){ return Promise.resolve(typeof resp.body === 'string' ? JSON.parse(resp.body) : resp.body); },
          arrayBuffer: function(){ return Promise.resolve(new TextEncoder().encode(text).buffer); }
        });
      });
    });
  };
  window.__lxCallMusicUrl = function(source, musicInfoJson, quality){
    var handler = handlers['request'];
    if (!handler) { bridge.rejectMusicUrl('插件未注册 request 处理器'); return; }
    var musicInfo = {};
    try { musicInfo = JSON.parse(musicInfoJson); } catch (e) {}
    var result;
    try {
      result = handler({ source: source, action: 'musicUrl', info: { type: quality, musicInfo: musicInfo } });
    } catch (e) {
      bridge.rejectMusicUrl(String((e && e.message) || e));
      return;
    }
    Promise.resolve(result).then(function(url){
      if (typeof url === 'string') bridge.resolveMusicUrl(url);
      else if (url && typeof url.url === 'string') bridge.resolveMusicUrl(url.url);
      else bridge.rejectMusicUrl('插件未返回播放地址');
    }, function(err){
      bridge.rejectMusicUrl(String((err && err.message) || err || '插件返回失败'));
    });
  };
})();
"""
