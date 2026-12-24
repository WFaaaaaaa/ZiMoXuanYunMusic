package com.youyun.zymusic

import java.net.URI

internal object SodaVerifyUrl {
    data class Candidate(val key: String, val url: String)

    private val staticExtensions = setOf(
        "js", "mjs", "css", "json", "map", "png", "jpg", "jpeg", "gif",
        "svg", "webp", "ico", "woff", "woff2", "ttf", "otf", "wasm", "txt", "xml"
    )

    fun isStaticResourceUrl(url: String): Boolean {
        val path = runCatching { URI(url.trim()).path.orEmpty() }
            .getOrDefault(url.substringBefore('?').substringBefore('#'))
            .lowercase()
        val ext = path.substringAfterLast('.', "")
        return ext in staticExtensions
    }

    fun isLoadableVerifyUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return false
        return !isStaticResourceUrl(trimmed)
    }

    fun hostPath(url: String): String {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return "invalid"
        val host = uri.host.orEmpty().ifBlank { "unknown-host" }
        val path = uri.path.orEmpty().ifBlank { "/" }
        return host + path
    }

    fun score(candidate: Candidate): Int? {
        val url = candidate.url.trim()
        if (!isLoadableVerifyUrl(url)) return null
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val key = candidate.key.lowercase()
        val host = uri.host.orEmpty().lowercase()
        val path = uri.path.orEmpty().lowercase()
        var score = 0
        score += when {
            key.contains("verify") && (key.contains("url") || key.contains("link")) -> 60
            key == "schema" || key == "scheme" -> 50
            key.contains("verify") -> 40
            (key.contains("auth") || key.contains("h5")) &&
                (key.contains("url") || key.contains("link")) -> 35
            key == "url" || key == "link" -> 10
            key.contains("redirect") -> 5
            else -> 0
        }
        if ("passport" in host) score += 40
        if ("verify" in host) score += 40
        if ("safe" in host) score += 30
        if ("sso" in host) score += 25
        if ("qishui" in host || "douyin" in host) score += 15
        if ("static" in host || host.startsWith("lf-") || "bytecdn" in host) score -= 80
        if ("/verify" in path) score += 40
        if ("/safe" in path) score += 30
        if ("/auth" in path) score += 25
        if ("captcha" in path || "identity" in path) score += 20
        if ("/obj/" in path) score -= 50
        if ("/static/" in path) score -= 50
        return score
    }

    fun pickSdkUrl(candidates: List<Candidate>): String {
        val scripts = candidates.filter {
            val url = it.url.trim()
            (url.startsWith("https://") || url.startsWith("http://")) &&
                runCatching { URI(url).path.orEmpty() }.getOrDefault("")
                    .lowercase().endsWith(".js")
        }
        if (scripts.isEmpty()) return ""
        return scripts.maxByOrNull {
            val key = it.key.lowercase()
            when {
                key == "schema" || key == "scheme" -> 50
                key.contains("verify") -> 40
                key == "url" || key == "link" -> 30
                key.contains("sdk") -> 20
                else -> 0
            }
        }?.url?.trim().orEmpty()
    }

    fun pick(candidates: List<Candidate>): String {
        val bestByUrl = linkedMapOf<String, Int>()
        for (candidate in candidates) {
            val url = candidate.url.trim()
            val value = score(candidate) ?: continue
            val old = bestByUrl[url]
            if (old == null || value > old) bestByUrl[url] = value
        }
        val best = bestByUrl.entries.maxByOrNull { it.value } ?: return ""
        return if (best.value > 0) best.key else ""
    }
}
