package com.gtpanel.module.hook

import android.content.ContentProviderClient
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import com.gtpanel.module.config.ConfigContract
import com.gtpanel.module.config.PanelConfig
import com.gtpanel.module.ui.Wallpaper
import java.io.IOException
import java.util.concurrent.Executors

/** Reads config and wallpaper from the module app. Any failure leaves the stock panel untouched. */
internal object ConfigClient {

    /** [wallpaper] is null when the panel is disabled, so there is nothing to draw. */
    class Skin(val config: PanelConfig, val wallpaper: Wallpaper?)

    private val executor = Executors.newSingleThreadExecutor { Thread(it, "GTPanel-config") }
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    var cached: Skin? = null
        private set

    /**
     * [onReady] runs on the main thread, and only when loading succeeded. An unchanged config
     * yields the same [Skin] instance as before.
     */
    fun refresh(context: Context, onReady: ((Skin) -> Unit)? = null) {
        val appContext = context.applicationContext ?: context
        executor.execute {
            val skin = try {
                load(appContext)
            } catch (t: Throwable) {
                PanelLog.e("Unexpected failure while loading the panel config", t)
                null
            } ?: return@execute
            cached = skin
            if (onReady != null) {
                mainHandler.post {
                    try {
                        onReady(skin)
                    } catch (t: Throwable) {
                        PanelLog.e("Cannot skin the panel", t)
                    }
                }
            }
        }
    }

    private fun load(context: Context): Skin? {
        val config = step("query config") { acquireClient(context).use(::queryConfig) } ?: return null
        cached?.let { skin -> if (skin.config.updatedAt == config.updatedAt) return skin }
        if (!config.enabled) return Skin(config, null)
        val wallpaper = step("load wallpaper (${config.mediaType})") {
            Wallpaper.load(config.mediaType, config.crop, PanelLog::e) { openWallpaper(context) }
        } ?: return null
        return Skin(config, wallpaper)
    }

    /** Unstable: a stable reference would let Android kill securitycenter if our app process dies. */
    private fun acquireClient(context: Context): ContentProviderClient =
        context.contentResolver.acquireUnstableContentProviderClient(ConfigContract.AUTHORITY)
            ?: throw IOException(
                "Provider unavailable: module app not installed, or HyperOS blocked its process start " +
                    "(check autostart, and logcat for AutoStartManagerService / ActivityManager)",
            )

    private inline fun <T : Any> step(name: String, block: () -> T): T? = try {
        block()
    } catch (t: Throwable) {
        PanelLog.e("Step '$name' failed: ${t.javaClass.name}: ${t.message}", t)
        null
    }

    private fun queryConfig(client: ContentProviderClient): PanelConfig {
        val cursor = client.query(uri(ConfigContract.PATH_CONFIG), null, null, null, null)
            ?: throw IOException("Provider returned a null cursor")
        return cursor.use {
            if (!it.moveToFirst()) throw IOException("Provider returned an empty cursor")
            PanelConfig.fromRow { column ->
                val index = it.getColumnIndex(column)
                if (index < 0) null else it.getString(index)
            }
        }
    }

    /** Also used later, whenever a panel starts to play a moving wallpaper. */
    private fun openWallpaper(context: Context): ParcelFileDescriptor = acquireClient(context).use {
        it.openFile(uri(ConfigContract.PATH_WALLPAPER), "r")
            ?: throw IOException("Provider returned a null file descriptor")
    }

    private fun uri(path: String): Uri = Uri.Builder()
        .scheme("content")
        .authority(ConfigContract.AUTHORITY)
        .appendPath(path)
        .build()
}
