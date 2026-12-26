package com.miniten.launcher.core

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import org.json.JSONObject

data class CrashReportRecord(
    val timestampMs: Long,
    val threadName: String,
    val exceptionClass: String,
    val message: String,
    val classification: String,
    val recommendation: String,
    val stackTrace: String,
    val recentLogs: String
)

/**
 * Installs a chained global UncaughtExceptionHandler that persists real crash logs
 * and classifies common Minecraft/Android runtime failures for safe recovery on relaunch.
 */
object CrashRecoveryManager {
    private const val CRASH_FILE_NAME = "last_crash.json"
    private var installed = false

    fun crashFile(context: Context): File = File(File(context.filesDir, "logs").apply { mkdirs() }, CRASH_FILE_NAME)

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                saveCrashReport(appContext, thread.name, throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun saveCrashReport(context: Context, threadName: String, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val trace = sw.toString().take(8000)
        val (classification, recommendation) = classify(throwable, trace)
        val recent = DiagnosticLogBuffer.exportText().lines().takeLast(40).joinToString("\n")

        val json = JSONObject().apply {
            put("timestampMs", System.currentTimeMillis())
            put("threadName", threadName)
            put("exceptionClass", throwable::class.java.name)
            put("message", throwable.message.orEmpty())
            put("classification", classification)
            put("recommendation", recommendation)
            put("stackTrace", trace)
            put("recentLogs", recent)
        }
        crashFile(context).writeText(json.toString(2))
    }

    fun readLastCrash(context: Context): CrashReportRecord? {
        val file = crashFile(context)
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            val json = JSONObject(file.readText())
            CrashReportRecord(
                timestampMs = json.optLong("timestampMs", 0L),
                threadName = json.optString("threadName", "unknown"),
                exceptionClass = json.optString("exceptionClass", "Throwable"),
                message = json.optString("message", ""),
                classification = json.optString("classification", "Runtime Crash"),
                recommendation = json.optString("recommendation", "Inspect launcher_latest.log."),
                stackTrace = json.optString("stackTrace", ""),
                recentLogs = json.optString("recentLogs", "")
            )
        }.getOrNull()
    }

    fun clearLastCrash(context: Context) {
        runCatching { crashFile(context).delete() }
    }

    private fun classify(throwable: Throwable, trace: String): Pair<String, String> {
        val combined = "${throwable::class.java.name} ${throwable.message.orEmpty()} $trace".lowercase()
        return when {
            "outofmemoryerror" in combined || "oom" in combined ->
                "Out of Memory" to "Lower RAM allocation (stay under 65% of device RAM) or reduce Render Distance to 4-6 chunks."
            "unsatisfiedlinkerror" in combined || "dlopen" in combined ->
                "Missing Native Library" to "Verify ARM64 native binaries (libpojavexec.so and renderer .so) are staged in jniLibs/arm64-v8a/."
            "egl" in combined || "opengl" in combined || "gl4es" in combined || "vulkan" in combined ->
                "Graphics / Renderer Error" to "Switch renderer backend (e.g., GL4ES for vanilla, Zink/MobileGlues for Vulkan 1.1+)."
            "accesstoken" in combined || "authentication" in combined || "oauth" in combined ->
                "Account / Session Error" to "Re-authenticate your Microsoft account or switch to a Local Player profile for offline single-player."
            else ->
                "Unexpected Crash" to "Review the saved stack trace and logs/launcher_latest.log before relaunching."
        }
    }
}
