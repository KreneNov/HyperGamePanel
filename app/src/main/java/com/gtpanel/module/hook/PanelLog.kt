package com.gtpanel.module.hook

import android.util.Log
import de.robv.android.xposed.XposedBridge

internal object PanelLog {
    private const val TAG = "GTPanel"

    fun i(message: String) {
        Log.i(TAG, message)
    }

    /** Goes to logcat and to the LSPosed log, with the full stack trace and causes. */
    fun e(message: String, error: Throwable? = null) {
        val full = if (error == null) message else "$message\n${Log.getStackTraceString(error)}"
        Log.e(TAG, full)
        XposedBridge.log("$TAG: $full")
    }
}
