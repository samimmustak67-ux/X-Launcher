package com.example

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import com.example.diagnostics.CrashReporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashReporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var testFilesDir: File

    @Before
    fun setUp() {
        testFilesDir = tempFolder.newFolder("filesDir")
        CrashReporter.resetForTesting(testFilesDir)
    }

    @Test
    fun `breadcrumbs keep only last 40 lines and persist to file`() {
        for (i in 1..55) {
            CrashReporter.logBreadcrumb("TEST", "Event #$i")
        }

        val snapshot = CrashReporter.getBreadcrumbsSnapshot()
        assertEquals(CrashReporter.MAX_BREADCRUMBS, snapshot.size)
        assertTrue(snapshot.first().contains("Event #16"))
        assertTrue(snapshot.last().contains("Event #55"))

        val file = File(testFilesDir, "xlauncher_breadcrumbs.log")
        assertTrue(file.exists())
        val persistedLines = file.readLines(Charsets.UTF_8)
        assertEquals(40, persistedLines.size)
        assertTrue(persistedLines.first().contains("Event #16"))
        assertTrue(persistedLines.last().contains("Event #55"))
    }

    @Test
    fun `uncaught exception writes full stack trace to filesDir`() {
        val fakeException = IllegalStateException("Test shader failure")
        CrashReporter.handleUncaughtException(testFilesDir, Thread.currentThread(), fakeException)

        val traceFile = File(testFilesDir, "xlauncher_uncaught_crash.txt")
        assertTrue(traceFile.exists())
        val content = traceFile.readText(Charsets.UTF_8)
        assertTrue(content.contains("IllegalStateException"))
        assertTrue(content.contains("Test shader failure"))
        assertTrue(content.contains("CrashReporterTest"))
    }

    @Test
    fun `exit reason filter records crashes and ignores normal exits and background kills`() {
        // Real crashes / ANRs / init failures: always recorded
        assertTrue(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_CRASH,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )
        assertTrue(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_CRASH_NATIVE,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED
            )
        )
        assertTrue(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_ANR,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )
        assertTrue(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )

        // Foreground fatal signal: recorded
        assertTrue(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_SIGNALED,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )

        // Normal exits: ignored
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_EXIT_SELF,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_USER_REQUESTED,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_USER_STOPPED,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_PACKAGE_UPDATED,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
            )
        )

        // Background kills: ignored
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_LOW_MEMORY,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED
            )
        )
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_SIGNALED,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED
            )
        )
        assertFalse(
            CrashReporter.shouldRecordExitReason(
                ApplicationExitInfo.REASON_OTHER,
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_GONE
            )
        )
    }

    @Test
    fun `combined report includes exit reason stack trace and breadcrumbs and clears on dismiss`() {
        val exits = listOf(
            CrashReporter.HistoricalExitSummary(
                timestamp = 1700000000000L,
                reasonCode = ApplicationExitInfo.REASON_CRASH_NATIVE,
                reasonName = "REASON_CRASH_NATIVE",
                description = "SIGSEGV in libfilament.so",
                importanceCode = ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND,
                importanceName = "IMPORTANCE_FOREGROUND",
                processName = "com.aistudio.xlauncher.pzqk"
            )
        )
        val combined = CrashReporter.buildCombinedReport(
            uncaughtTrace = "java.lang.RuntimeException: Boom",
            historicalExits = exits,
            breadcrumbsSnapshot = listOf(
                "2026-11-21 06:00:00.000 [MODE] Mode switch: PS5 -> MACOS",
                "2026-11-21 06:00:01.000 [3D_INIT] Pre-init 3D/Sceneview/Filament companion"
            )
        )

        assertTrue(combined.contains("REASON_CRASH_NATIVE"))
        assertTrue(combined.contains("SIGSEGV in libfilament.so"))
        assertTrue(combined.contains("IMPORTANCE_FOREGROUND"))
        assertTrue(combined.contains("java.lang.RuntimeException: Boom"))
        assertTrue(combined.contains("Mode switch: PS5 -> MACOS"))
        assertTrue(combined.contains("Pre-init 3D/Sceneview/Filament companion"))

        // Verify dismissPendingReport clears state and files
        File(testFilesDir, "xlauncher_pending_report.txt").writeText(combined)
        CrashReporter.dismissPendingReport()
        assertNull(CrashReporter.pendingReport.value)
        assertFalse(File(testFilesDir, "xlauncher_pending_report.txt").exists())
    }
}
