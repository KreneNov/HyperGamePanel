package com.gtpanel.module.config

import android.content.Context
import android.graphics.Bitmap
import com.gtpanel.module.R
import java.io.File
import java.io.IOException

/**
 * Saved config and wallpapers. The settings UI writes it, PanelProvider reads it; both run in the app
 * process, so they share the same in-memory preferences.
 */
class PanelStore(context: Context) {

    private val context = context.applicationContext ?: context
    private val prefs = this.context.getSharedPreferences("panel", Context.MODE_PRIVATE)
    private val directory = File(this.context.filesDir, "wallpapers")
    private val thumbnails = File(this.context.filesDir, "thumbnails")
    private val drafts = File(this.context.filesDir, "drafts")

    val config: PanelConfig
        get() = PanelConfig.fromRow { prefs.getString(it, null) }.withMediaOf(activeWallpaper)

    /** Wallpaper ids, newest first. The bundled sample is not part of the list. */
    val wallpapers: List<String>
        get() = directory.list().orEmpty().filter { MediaType.ofFile(it) != null }.sortedDescending()

    /** Null stands for the bundled sample. */
    val activeWallpaper: String?
        get() = prefs.getString(ACTIVE, null)?.takeIf { File(directory, it).exists() }

    fun update(transform: (PanelConfig) -> PanelConfig) {
        val current = config
        val next = transform(current)
        if (next != current) save(next, activeWallpaper)
    }

    fun select(id: String?) {
        if (id != activeWallpaper) save(config, id)
    }

    /** Saves an image that is already cut to its final shape and makes it the active wallpaper. */
    fun addImage(image: Bitmap, thumbnail: Bitmap) =
        add(MediaType.IMAGE, MediaCrop(), thumbnail) { writeJpeg(image, it) }

    /** Moves [draft] into the collection unchanged and makes it the active wallpaper. */
    fun addMoving(type: MediaType, draft: File, crop: MediaCrop, thumbnail: Bitmap) =
        add(type, crop, thumbnail) { draft.moveTo(it) }

    private fun add(type: MediaType, crop: MediaCrop, thumbnail: Bitmap, write: (File) -> Unit) {
        check(wallpapers.size < MAX_WALLPAPERS) { "Already $MAX_WALLPAPERS wallpapers" }
        directory.mkdirs()
        thumbnails.mkdirs()
        val id = "${System.currentTimeMillis()}${type.extension}"
        try {
            writeAtomically(File(thumbnails, id)) { writeJpeg(thumbnail, it) }
            prefs.edit().putString(cropKey(id), crop.encode()).apply()
            // Last, because the file itself is what makes the wallpaper show up in the list.
            writeAtomically(File(directory, id), write)
        } catch (e: Exception) {
            removeFiles(id)
            throw e
        }
        save(config, id)
    }

    /** Without the active wallpaper, the newest remaining one takes over, or the sample. */
    fun delete(id: String) {
        // Switch first: the provider must never find the active file missing.
        if (id == activeWallpaper) save(config, wallpapers.firstOrNull { it != id })
        removeFiles(id)
    }

    private fun removeFiles(id: String) {
        File(directory, id).delete()
        File(thumbnails, id).delete()
        prefs.edit().remove(cropKey(id)).apply()
    }

    fun activeFile(): File = file(activeWallpaper)

    fun file(id: String?): File = if (id == null) sampleFile() else File(directory, id)

    /** Small still picture. The sample and images saved by 0.2.0 have none and stand for themselves. */
    fun thumbnail(id: String?): File =
        id?.let { File(thumbnails, it) }?.takeIf { it.exists() } ?: file(id)

    fun mediaType(id: String?): MediaType = id?.let(MediaType::ofFile) ?: MediaType.IMAGE

    fun crop(id: String?): MediaCrop = MediaCrop.decode(id?.let { prefs.getString(cropKey(it), null) })

    /** Work file for an import. Next to the wallpapers, not in the cache, so it can be moved instead of copied. */
    fun newDraft(): File {
        drafts.mkdirs()
        return File(drafts, System.nanoTime().toString())
    }

    /** Removes what an import left behind when the app was closed halfway. */
    fun clearDrafts() {
        drafts.listFiles().orEmpty().forEach { it.delete() }
    }

    /** Type and crop always come from the file in use, so they cannot disagree with it. */
    private fun PanelConfig.withMediaOf(id: String?) = copy(mediaType = mediaType(id), crop = crop(id))

    private fun save(config: PanelConfig, active: String?) {
        val row = config.withMediaOf(active).touched(System.currentTimeMillis()).toRow()
        prefs.edit().apply {
            ConfigContract.COLUMNS.forEachIndexed { i, column -> putString(column, row[i].toString()) }
            putString(ACTIVE, active)
        }.apply()
    }

    /** Copied out of the APK because a provider's openFile cannot express an offset into it. */
    private fun sampleFile(): File = synchronized(LOCK) {
        val file = File(context.filesDir, "wallpaper.jpg")
        if (!file.exists()) {
            writeAtomically(file) { partial ->
                context.resources.openRawResource(R.raw.sample_wallpaper).use { input ->
                    partial.outputStream().use { input.copyTo(it) }
                }
            }
        }
        file
    }

    private fun writeJpeg(bitmap: Bitmap, file: File) = file.outputStream().use {
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)) throw IOException("Cannot encode $file")
    }

    private inline fun writeAtomically(file: File, write: (File) -> Unit) {
        val partial = File(file.path + ".tmp")
        try {
            write(partial)
            partial.moveTo(file)
        } finally {
            partial.delete() // Only still there after a failure.
        }
    }

    private fun File.moveTo(target: File) {
        if (!renameTo(target)) throw IOException("Cannot create $target")
    }

    companion object {
        const val MAX_WALLPAPERS = 5
        private const val JPEG_QUALITY = 95
        private const val ACTIVE = "active_wallpaper"
        private val LOCK = Any()

        private fun cropKey(id: String) = "crop:$id"
    }
}
