package com.gtpanel.module.app

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import com.gtpanel.module.config.MediaCrop
import com.gtpanel.module.hook.BitmapLoader
import com.gtpanel.module.ui.CropRect

internal object CropImage {
    /** 1.5 times the real panel, which leaves room for other densities. */
    private const val WIDTH = 1200
    private const val HEIGHT = 600

    /** The tiles in the list are 104dp wide. */
    private const val THUMBNAIL_WIDTH = 400
    private const val THUMBNAIL_HEIGHT = 200

    /** Enough detail to zoom in, at no more than about 64 MB. */
    private const val MAX_SOURCE_SIDE = 4096

    /** [bitmap] is the first frame if the picture is animated. */
    class Picture(val bitmap: Bitmap, val isAnimated: Boolean)

    /** Applies the EXIF rotation. */
    fun load(resolver: ContentResolver, uri: Uri): Picture {
        var isAnimated = false
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            isAnimated = info.isAnimated
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            decoder.setTargetSampleSize(BitmapLoader.sampleSize(info.size.width, info.size.height, MAX_SOURCE_SIDE))
        }
        // An HDR gain map would be written into the JPEG as well.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) bitmap.gainmap = null
        return Picture(bitmap, isAnimated)
    }

    fun render(source: Bitmap, crop: CropRect): Bitmap {
        var image = Bitmap.createBitmap(source, crop.left, crop.top, crop.width, crop.height)
        // Bilinear filtering only reads 2x2 pixels: larger reductions need several steps to stay smooth.
        while (image.width >= WIDTH * 2 && image.height >= HEIGHT * 2) {
            image = Bitmap.createScaledBitmap(image, image.width / 2, image.height / 2, true)
        }
        return Bitmap.createScaledBitmap(image, WIDTH, HEIGHT, true)
    }

    fun thumbnail(still: Bitmap, crop: MediaCrop): Bitmap {
        val thumbnail = Bitmap.createBitmap(THUMBNAIL_WIDTH, THUMBNAIL_HEIGHT, Bitmap.Config.ARGB_8888)
        val rect = crop.placeIn(still.width, still.height, THUMBNAIL_WIDTH.toFloat(), THUMBNAIL_HEIGHT.toFloat())
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        Canvas(thumbnail).drawBitmap(still, null, RectF(rect.left, rect.top, rect.right, rect.bottom), paint)
        return thumbnail
    }
}
