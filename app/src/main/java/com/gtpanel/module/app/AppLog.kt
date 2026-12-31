package com.gtpanel.module.app

import android.util.Log

/** The hook side has its own log, which also writes to LSPosed. */
internal fun logError(message: String, error: Throwable?) {
    Log.e("GTPanel", message, error)
}
