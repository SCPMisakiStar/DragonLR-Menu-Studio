package com.scpmisakistar.dragonlrmenustudio

import android.app.Application
import android.os.Build
import android.os.Process
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

object CrashReportStore {
    private const val REPORT_NAME = "last-crash.txt"

    fun reportFile(application: Application) = java.io.File(application.filesDir, REPORT_NAME)

    fun write(application: Application, thread: Thread, error: Throwable) {
        val stack = StringWriter().also { writer ->
            PrintWriter(writer).use { error.printStackTrace(it) }
        }.toString()
        val version = runCatching {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                application.packageManager.getPackageInfo(application.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                application.packageManager.getPackageInfo(application.packageName, 0)
            }
            "${info.versionName} (${info.longVersionCode})"
        }.getOrDefault("unknown")
        val report = buildString {
            appendLine("DragonLR Menu Studio - CRASH REPORT")
            appendLine("Date: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())}")
            appendLine("App: $version")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Process: ${application.packageName} (PID ${Process.myPid()})")
            appendLine("Thread: ${thread.name}")
            appendLine()
            appendLine("EXCEPTION:")
            appendLine(stack)
        }
        val target = reportFile(application)
        val temporary = java.io.File(application.filesDir, "$REPORT_NAME.tmp")
        temporary.writeText(report, Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!temporary.renameTo(target)) {
            target.writeText(report, Charsets.UTF_8)
            temporary.delete()
        }
    }

    fun read(application: Application): String? =
        reportFile(application).takeIf { it.isFile }?.let {
            runCatching { it.readText(Charsets.UTF_8) }.getOrNull()
        }

    fun clear(application: Application) {
        reportFile(application).delete()
    }
}

class StudioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        // Persist the report before Android's default handler terminates the process.
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { CrashReportStore.write(this, thread, error) }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, error)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }
}
