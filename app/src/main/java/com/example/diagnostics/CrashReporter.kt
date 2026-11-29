package com.example.diagnostics

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight, synchronous-flush Crash Reporter & Breadcrumb Tracer for X Launcher.
 *
 * Responsibilities:
 * 1. Installs a default [Thread.UncaughtExceptionHandler] that writes full stack traces to [Context.getFilesDir].
 * 2. On Android 11+ (API 30+), inspects [ActivityManager.getHistoricalProcessExitReasons] for the previous run
 *    and records reason, description, and importance while ignoring normal exits and background kills.
 * 3. Maintains a rolling file of the last 40 breadcrumb log lines (lifecycle, mode switches, wallpaper/shader init,
 *    and pre-3D/Sceneview/Filament init).
 * 4. Exposes a combined diagnostic report via [pendingReport] on the next launch until dismissed.
 */
object CrashReporter {

    const val MAX_BREADCRUMBS = 40

    private const val CRASH_TRACE_FILE = "xlauncher_uncaught_crash.txt"
    private const val BREADCRUMBS_FILE = "xlauncher_breadcrumbs.log"
    private const val PENDING_REPORT_FILE = "xlauncher_pending_report.txt"
    private const val LAST_EXIT_TS_FILE = "xlauncher_last_exit_ts.txt"

    private val lock = Any()
    private val breadcrumbs = ArrayDeque<String>(MAX_BREADCRUMBS)

    @Volatile
    private var storageDir: File? = null

    @Volatile
    private var isInstalled = false

    private val _pendingReport = MutableStateFlow<String?>(null)
    val pendingReport: StateFlow<String?> = _pendingReport.asStateFlow()

    data class HistoricalExitSummary(
        val timestamp: Long,
        val reasonCode: Int,
        val reasonName: String,
        val description: String,
        val importanceCode: Int,
        val importanceName: String,
        val processName: String
    )

    /**
     * Installs the crash reporter from [Application.onCreate].
     */
    fun install(application: Application) {
        synchronized(lock) {
            if (isInstalled) return
            val dir = application.filesDir
            storageDir = dir
            isInstalled = true

            // 1. Read any prior-run breadcrumbs BEFORE logging current-run events
            val previousBreadcrumbs = readBreadcrumbFile(dir)
            breadcrumbs.clear()
            previousBreadcrumbs.takeLast(MAX_BREADCRUMBS).forEach { breadcrumbs.addLast(it) }

            // 2. Collect any prior-run uncaught exception trace
            val traceFile = File(dir, CRASH_TRACE_FILE)
            val uncaughtTrace = if (traceFile.exists()) {
                runCatching { traceFile.readText(Charsets.UTF_8).trim() }.getOrNull()?.takeIf { it.isNotBlank() }
            } else {
                null
            }

            // 3. On Android 11+ (API 30+), inspect historical process exit reasons
            val historicalExits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                readAbnormalExitReasonsApi30(application, dir)
            } else {
                emptyList()
            }

            // 4. Build or restore combined pending report for the UI dialog
            val pendingFile = File(dir, PENDING_REPORT_FILE)
            if (uncaughtTrace != null || historicalExits.isNotEmpty()) {
                val combined = buildCombinedReport(
                    uncaughtTrace = uncaughtTrace,
                    historicalExits = historicalExits,
                    breadcrumbsSnapshot = previousBreadcrumbs
                )
                runCatching { pendingFile.writeText(combined, Charsets.UTF_8) }
                runCatching { if (traceFile.exists()) traceFile.delete() }
                _pendingReport.value = combined
            } else if (pendingFile.exists()) {
                val existing = runCatching { pendingFile.readText(Charsets.UTF_8).trim() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                _pendingReport.value = existing
            }

            // 5. Register default uncaught exception handler
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                handleUncaughtException(dir, thread, throwable)
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        // 6. Log startup & register Activity lifecycle breadcrumb callbacks
        logBreadcrumb("APP", "XLauncherApplication.onCreate (SDK=${Build.VERSION.SDK_INT}, v${BuildConfig.VERSION_NAME})")
        registerLifecycleBreadcrumbs(application)
    }

    /**
     * Records a timestamped breadcrumb line, keeping only the last [MAX_BREADCRUMBS] (40) lines
     * and flushing synchronously to [BREADCRUMBS_FILE] so native crashes still retain recent events.
     */
    fun logBreadcrumb(category: String, message: String) {
        val line = "${formatTimestamp(System.currentTimeMillis())} [$category] $message"
        synchronized(lock) {
            if (breadcrumbs.size >= MAX_BREADCRUMBS) {
                breadcrumbs.removeFirst()
            }
            breadcrumbs.addLast(line)
            val dir = storageDir ?: return
            writeBreadcrumbFileLocked(dir)
        }
    }

    /**
     * Returns an immutable snapshot of the current in-memory breadcrumb lines.
     */
    fun getBreadcrumbsSnapshot(): List<String> = synchronized(lock) {
        breadcrumbs.toList()
    }

    /**
     * Dismisses the active crash report dialog and clears the persisted pending report file.
     */
    fun dismissPendingReport() {
        synchronized(lock) {
            _pendingReport.value = null
            val dir = storageDir ?: return
            runCatching { File(dir, PENDING_REPORT_FILE).delete() }
            runCatching { File(dir, CRASH_TRACE_FILE).delete() }
        }
    }

    /**
     * Writes the full uncaught exception stack trace synchronously to [CRASH_TRACE_FILE].
     */
    internal fun handleUncaughtException(dir: File, thread: Thread, throwable: Throwable) {
        runCatching {
            val timestamp = formatTimestamp(System.currentTimeMillis())
            val sw = StringWriter()
            val pw = PrintWriter(sw)
            pw.println("Timestamp: $timestamp")
            pw.println("Thread: ${thread.name} (id=${thread.id})")
            pw.println("Exception: ${throwable.javaClass.name}: ${throwable.message ?: "No message"}")
            pw.println()
            throwable.printStackTrace(pw)
            pw.flush()

            // Record final breadcrumb before flushing crash trace
            synchronized(lock) {
                val crashLine = "$timestamp [CRASH] Uncaught ${throwable.javaClass.simpleName} on ${thread.name}: ${throwable.message ?: ""}"
                if (breadcrumbs.size >= MAX_BREADCRUMBS) {
                    breadcrumbs.removeFirst()
                }
                breadcrumbs.addLast(crashLine)
                writeBreadcrumbFileLocked(dir)
            }

            File(dir, CRASH_TRACE_FILE).writeText(sw.toString(), Charsets.UTF_8)
        }
    }

    private fun registerLifecycleBreadcrumbs(application: Application) {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onCreate (restored=${savedInstanceState != null})")
            }

            override fun onActivityStarted(activity: Activity) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onStart")
            }

            override fun onActivityResumed(activity: Activity) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onResume")
            }

            override fun onActivityPaused(activity: Activity) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onPause")
            }

            override fun onActivityStopped(activity: Activity) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onStop")
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onSaveInstanceState")
            }

            override fun onActivityDestroyed(activity: Activity) {
                logBreadcrumb("LIFECYCLE", "${activity.javaClass.simpleName}.onDestroy (finishing=${activity.isFinishing})")
            }
        })
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun readAbnormalExitReasonsApi30(context: Context, dir: File): List<HistoricalExitSummary> {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return emptyList()
            val reasons = am.getHistoricalProcessExitReasons(context.packageName, 0, 10)
            if (reasons.isEmpty()) return emptyList()

            val tsFile = File(dir, LAST_EXIT_TS_FILE)
            val lastProcessedTs = if (tsFile.exists()) {
                tsFile.readText(Charsets.UTF_8).trim().toLongOrNull() ?: 0L
            } else {
                0L
            }

            val newestTs = reasons.maxOf { it.timestamp }
            if (newestTs > lastProcessedTs) {
                tsFile.writeText(newestTs.toString(), Charsets.UTF_8)
            }

            reasons
                .filter { it.timestamp > lastProcessedTs }
                .filter { shouldRecordExitReason(it.reason, it.importance) }
                .map { info ->
                    HistoricalExitSummary(
                        timestamp = info.timestamp,
                        reasonCode = info.reason,
                        reasonName = exitReasonToName(info.reason),
                        description = info.description?.takeIf { it.isNotBlank() } ?: "No description provided",
                        importanceCode = info.importance,
                        importanceName = importanceToName(info.importance),
                        processName = info.processName
                    )
                }
        }.getOrElse { emptyList() }
    }

    /**
     * Filters [ApplicationExitInfo] reasons to retain genuine crashes, native crashes, ANRs,
     * initialization failures, and foreground fatal signals, while ignoring normal exits and
     * background / cached memory kills.
     */
    internal fun shouldRecordExitReason(reason: Int, importance: Int): Boolean {
        val isForegroundOrVisible = importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE

        return when (reason) {
            // Always ignore normal / user / package update / background memory / freezer exits
            ApplicationExitInfo.REASON_EXIT_SELF,
            ApplicationExitInfo.REASON_USER_REQUESTED,
            ApplicationExitInfo.REASON_USER_STOPPED,
            ApplicationExitInfo.REASON_LOW_MEMORY,
            ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE,
            ApplicationExitInfo.REASON_PACKAGE_UPDATED,
            ApplicationExitInfo.REASON_PERMISSION_CHANGE,
            ApplicationExitInfo.REASON_DEPENDENCY_DIED,
            14 /* REASON_FREEZER (API 34+) */ -> false

            // Always record Java crashes, native crashes, ANRs, and startup init failures
            ApplicationExitInfo.REASON_CRASH,
            ApplicationExitInfo.REASON_CRASH_NATIVE,
            ApplicationExitInfo.REASON_ANR,
            ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> true

            // Fatal OS signals / excessive resource kills: only record if the app was foreground/visible
            ApplicationExitInfo.REASON_SIGNALED,
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
            ApplicationExitInfo.REASON_OTHER -> isForegroundOrVisible

            else -> false
        }
    }

    internal fun exitReasonToName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_UNKNOWN -> "REASON_UNKNOWN"
        ApplicationExitInfo.REASON_EXIT_SELF -> "REASON_EXIT_SELF"
        ApplicationExitInfo.REASON_SIGNALED -> "REASON_SIGNALED"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "REASON_LOW_MEMORY"
        ApplicationExitInfo.REASON_CRASH -> "REASON_CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "REASON_CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "REASON_ANR"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "REASON_INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "REASON_PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "REASON_EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "REASON_USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "REASON_USER_STOPPED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "REASON_DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_OTHER -> "REASON_OTHER"
        14 -> "REASON_FREEZER"
        15 -> "REASON_PACKAGE_STATE_CHANGE"
        16 -> "REASON_PACKAGE_UPDATED"
        else -> "REASON_CODE_$reason"
    }

    internal fun importanceToName(importance: Int): String = when (importance) {
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "IMPORTANCE_FOREGROUND"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "IMPORTANCE_FOREGROUND_SERVICE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_TOP_SLEEPING -> "IMPORTANCE_TOP_SLEEPING"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "IMPORTANCE_VISIBLE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE -> "IMPORTANCE_PERCEPTIBLE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_CANT_SAVE_STATE -> "IMPORTANCE_CANT_SAVE_STATE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE -> "IMPORTANCE_SERVICE"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "IMPORTANCE_CACHED"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_GONE -> "IMPORTANCE_GONE"
        else -> "IMPORTANCE_$importance"
    }

    internal fun buildCombinedReport(
        uncaughtTrace: String?,
        historicalExits: List<HistoricalExitSummary>,
        breadcrumbsSnapshot: List<String>
    ): String = buildString {
        appendLine("================ X LAUNCHER CRASH REPORT ================")
        appendLine("App Version : ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Android API : ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        appendLine("Device      : ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Generated   : ${formatTimestamp(System.currentTimeMillis())}")
        appendLine()

        if (historicalExits.isNotEmpty()) {
            appendLine("--- HISTORICAL PROCESS EXIT REASONS (Android 11+) ---")
            historicalExits.forEachIndexed { idx, exit ->
                appendLine("[#${idx + 1}] Time       : ${formatTimestamp(exit.timestamp)}")
                appendLine("      Process    : ${exit.processName}")
                appendLine("      Reason     : ${exit.reasonName} (${exit.reasonCode})")
                appendLine("      Importance : ${exit.importanceName} (${exit.importanceCode})")
                appendLine("      Description: ${exit.description}")
            }
            appendLine()
        }

        if (!uncaughtTrace.isNullOrBlank()) {
            appendLine("--- UNCAUGHT EXCEPTION STACK TRACE ---")
            appendLine(uncaughtTrace)
            appendLine()
        }

        appendLine("--- LAST ${breadcrumbsSnapshot.size} BREADCRUMBS (MAX $MAX_BREADCRUMBS) ---")
        if (breadcrumbsSnapshot.isEmpty()) {
            appendLine("(No breadcrumbs recorded)")
        } else {
            breadcrumbsSnapshot.takeLast(MAX_BREADCRUMBS).forEach { line ->
                appendLine(line)
            }
        }
        appendLine("=========================================================")
    }

    private fun readBreadcrumbFile(dir: File): List<String> {
        val file = File(dir, BREADCRUMBS_FILE)
        if (!file.exists()) return emptyList()
        return runCatching {
            file.readLines(Charsets.UTF_8)
                .filter { it.isNotBlank() }
                .takeLast(MAX_BREADCRUMBS)
        }.getOrElse { emptyList() }
    }

    private fun writeBreadcrumbFileLocked(dir: File) {
        runCatching {
            File(dir, BREADCRUMBS_FILE).writeText(
                breadcrumbs.joinToString(separator = "\n"),
                Charsets.UTF_8
            )
        }
    }

    private fun formatTimestamp(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(millis))
    }

    /**
     * Test-only helper to reset singleton state and bind a temporary storage directory.
     */
    internal fun resetForTesting(testDir: File) {
        synchronized(lock) {
            isInstalled = false
            storageDir = testDir
            breadcrumbs.clear()
            _pendingReport.value = null
        }
    }
}
