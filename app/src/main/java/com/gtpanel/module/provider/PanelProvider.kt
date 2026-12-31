package com.gtpanel.module.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.gtpanel.module.config.ConfigContract
import com.gtpanel.module.config.PanelStore
import java.io.FileNotFoundException

/**
 * Read-only bridge that hands the panel config and the active wallpaper file (image, animation or
 * silent video) to the hooked securitycenter process.
 */
class PanelProvider : ContentProvider() {

    private val store by lazy { PanelStore(requireContext()) }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? {
        enforceCaller()
        if (uri.lastPathSegment != ConfigContract.PATH_CONFIG) return null
        return MatrixCursor(ConfigContract.COLUMNS, 1).apply { addRow(store.config.toRow()) }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        enforceCaller()
        if (uri.lastPathSegment != ConfigContract.PATH_WALLPAPER || mode != "r") {
            throw FileNotFoundException("Unsupported request: $uri mode=$mode")
        }
        return ParcelFileDescriptor.open(store.activeFile(), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun enforceCaller() {
        val uid = Binder.getCallingUid()
        if (uid != Process.SYSTEM_UID && uid != Process.myUid()) {
            throw SecurityException("Caller uid $uid is not allowed")
        }
    }

    override fun getType(uri: Uri): String? = when (uri.lastPathSegment) {
        ConfigContract.PATH_CONFIG -> "vnd.android.cursor.item/vnd.gtpanel.config"
        ConfigContract.PATH_WALLPAPER -> store.config.mediaType.mimeType
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()
}
