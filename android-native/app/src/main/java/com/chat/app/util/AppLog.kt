package com.chat.app.util

import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内环形日志缓冲，支持从"我的"页导出为 txt。
 */
object AppLog {
    private const val MAX_LINES = 5000
    private val buffer = ArrayDeque<String>()
    private val lock = Any()

    @Volatile
    private var appVersion = "unknown"

    fun setAppVersion(version: String) {
        appVersion = version
    }

    private fun stamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())

    fun info(tag: String, msg: String) = add("I/$tag", msg)

    fun warn(tag: String, msg: String) = add("W/$tag", msg)

    fun error(tag: String, msg: String, t: Throwable? = null) {
        add("E/$tag", msg)
        if (t != null) add("E/$tag", format(t))
    }

    private fun add(levelTag: String, msg: String) {
        synchronized(lock) {
            buffer.addLast("${stamp()} ${levelTag} ${msg.replace("\n", "\n\t")}")
            while (buffer.size > MAX_LINES) buffer.removeFirst()
        }
    }

    private fun format(t: Throwable): String {
        val sw = StringWriter()
        t.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    fun buildText(): String {
        val sb = StringBuilder()
        sb.append("社交聊天 日志导出\n")
        sb.append("时间: ${stamp()}\n")
        sb.append("版本: ${appVersion}\n")
        sb.append("设备: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}\n")
        sb.append("─".repeat(40))
        sb.append("\n")
        synchronized(lock) {
            buffer.forEach { sb.append(it).append('\n') }
        }
        sb.append("─".repeat(40))
        sb.append("\n(共 ").append(buffer.size).append(" 条)\n")
        return sb.toString()
    }

    /** 捕获未处理异常记入日志，随后交回系统默认处理（不吞异常）。 */
    fun installCrashHandler() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            error("CRASH", "未处理异常 (${thread.name}): ${throwable}")
            original?.uncaughtException(thread, throwable)
                ?: throw throwable
        }
    }
}
