package com.youyun.zymusic

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLog {
    const val LOGIN = "login"
    const val PLAY = "play"
    const val CRASH = "crash"
    const val SYSTEM = "system"

    @Volatile private var enabled = false
    @Volatile private var appContext: Context? = null
    private var crashInstalled = false
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "zymusic-log-writer").apply { isDaemon = true }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        enabled = prefs(context).getBoolean("log_enabled", false)
        if (!crashInstalled) {
            crashInstalled = true
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                runCatching {
                    error(CRASH, "uncaught_exception", error, "thread" to thread.name)
                }
                previous?.uncaughtException(thread, error)
            }
        }
    }

    fun isEnabled(context: Context): Boolean {
        enabled = prefs(context).getBoolean("log_enabled", false)
        return enabled
    }

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        prefs(context).edit().putBoolean("log_enabled", value).commit()
        if (value) event(SYSTEM, "log_enabled", "version" to android.os.Build.VERSION.SDK_INT, "device" to android.os.Build.MODEL)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)

    private fun file(context: Context): File {
        val dir = File(context.filesDir, "logs")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "app.log")
    }

    fun log(category: String, message: String) {
        val context = appContext ?: runCatching { AppContextHolder.context }.getOrNull() ?: return
        appContext = context.applicationContext
        if (!enabled) return
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.CHINA).format(Date())
        val line = time + "|" + category + "|" + message.replace("\n", " / ") + "\n"
        writer.execute {
            runCatching {
                val f = file(context)
                f.appendText(line)
                if (f.length() > 512 * 1024) {
                    val lines = f.readLines()
                    f.writeText(lines.takeLast(800).joinToString("\n") + "\n")
                }
            }
        }
    }

    fun event(category: String, event: String, vararg fields: Pair<String, Any?>) {
        val body = buildString {
            append(event)
            fields.forEach { (key, value) ->
                append(' ').append(key).append('=')
                val raw = when {
                    value == null -> "null"
                    key.contains("cookie", true) || key.contains("token", true) ||
                        key.contains("password", true) || key.contains("secret", true) ||
                        key.contains("auth", true) -> "***"
                    else -> value.toString()
                }.replace("\n", " ").replace("|", "/")
                if (raw.any { it.isWhitespace() }) append('"').append(raw.replace("\"", "'")).append('"')
                else append(raw)
            }
        }
        log(category, body)
    }

    fun error(category: String, event: String, error: Throwable, vararg fields: Pair<String, Any?>) {
        event(category, event, *fields,
            "error" to (error.javaClass.simpleName + ": " + error.message.orEmpty()),
            "stack" to error.stackTraceToString().take(3000))
    }

    fun read(context: Context, category: String): List<String> {
        val f = file(context)
        if (!f.exists()) return emptyList()
        val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
        return lines.filter { category == "all" || it.split("|").getOrNull(1) == category }
            .reversed()
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
