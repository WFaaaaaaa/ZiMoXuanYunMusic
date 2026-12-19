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

    fun init(context: Context) {
        appContext = context.applicationContext
        enabled = prefs(context).getBoolean("log_enabled", false)
        if (!crashInstalled) {
            crashInstalled = true
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                runCatching {
                    log(CRASH, thread.name + ": " + error.stackTraceToString().take(3000))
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
        if (value) log(SYSTEM, "日志已开启")
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)

    private fun file(context: Context): File {
        val dir = File(context.filesDir, "logs")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "app.log")
    }

    @Synchronized
    fun log(category: String, message: String) {
        val context = appContext ?: runCatching { AppContextHolder.context }.getOrNull() ?: return
        appContext = context.applicationContext
        enabled = prefs(context).getBoolean("log_enabled", false)
        if (!enabled) return
        runCatching {
            val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.CHINA).format(Date())
            val line = time + "|" + category + "|" + message.replace("\n", " / ") + "\n"
            val f = file(context)
            f.appendText(line)
            if (f.length() > 512 * 1024) {
                val lines = f.readLines()
                f.writeText(lines.takeLast(800).joinToString("\n") + "\n")
            }
        }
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
