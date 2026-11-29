package com.example

import android.app.Application
import com.example.diagnostics.CrashReporter

/**
 * Custom Application subclass for X Launcher.
 * Initializes the crash reporter, uncaught exception handler, Android 11+ exit-reason collector,
 * and Activity lifecycle breadcrumb tracker before any UI or renderer starts.
 */
class XLauncherApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
