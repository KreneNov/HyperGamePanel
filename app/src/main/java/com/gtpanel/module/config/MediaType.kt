package com.gtpanel.module.config

/** Kind of wallpaper. The [extension] of a saved file is what tells the kinds apart later. */
enum class MediaType(val extension: String, val mimeType: String) {
    IMAGE(".jpg", "image/jpeg"),

    /** Any animated image, GIF or WebP, kept exactly as it was picked. */
    GIF(".anim", "image/*"),
    VIDEO(".mp4", "video/mp4"),
    ;

    companion object {
        /** A WebP or GIF may hold a single frame, so [isAnimated] has to ask the decoder. */
        fun classify(mimeType: String?, isAnimated: () -> Boolean): MediaType = when {
            mimeType != null && mimeType.startsWith("video/", ignoreCase = true) -> VIDEO
            isAnimated() -> GIF
            else -> IMAGE
        }

        fun ofFile(name: String): MediaType? = entries.firstOrNull { name.endsWith(it.extension) }
    }
}
