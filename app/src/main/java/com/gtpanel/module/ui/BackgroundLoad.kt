package com.gtpanel.module.ui

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Prepares one thing at a time off the main thread. A result that arrives after [cancel] goes to
 * [discard] instead of the caller. Use it from the main thread only.
 */
internal class BackgroundLoad<T : Any>(private val discard: (T) -> Unit = {}) {

    private var current: Any? = null

    val isRunning: Boolean
        get() = current != null

    fun start(load: () -> T, onDone: (Result<T>) -> Unit) {
        val token = Any()
        current = token
        executor.execute {
            val result = runCatching(load)
            mainHandler.post {
                if (current === token) {
                    current = null
                    onDone(result)
                } else {
                    result.onSuccess(discard)
                }
            }
        }
    }

    fun cancel() {
        current = null
    }

    private companion object {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "GTPanel-media") }
        val mainHandler = Handler(Looper.getMainLooper())
    }
}
