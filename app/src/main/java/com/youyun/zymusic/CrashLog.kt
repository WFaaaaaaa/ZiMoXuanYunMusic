package com.youyun.zymusic

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object CrashLog {
    private const val FILE_NAME = "crash_log.txt"
    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val version = runCatching {
                    val pi = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
                    pi.versionName + " (" + pi.longVersionCode + ")"
                }.getOrDefault("unknown")
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val text = buildString {
                    append("time: ").append(time).append('\n')
                    append("app: ").append(version).append('\n')
                    append("android: ").append(Build.VERSION.RELEASE)
                    append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                    append("device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
                    append("thread: ").append(thread.name).append('\n')
                    append(sw.toString())
                }
                File(appContext.filesDir, FILE_NAME).writeText(text)
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    fun read(context: Context): String? = runCatching {
        val file = File(context.filesDir, FILE_NAME)
        if (file.exists() && file.length() > 0) file.readText().take(30000) else null
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }
}
