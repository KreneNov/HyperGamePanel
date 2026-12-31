package com.gtpanel.module.app

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import com.gtpanel.module.R
import java.io.File
import java.nio.ByteBuffer

/** Copies the picture of a video without re-encoding it. Audio never reaches the output file. */
internal object VideoTrack {
    private const val MAX_DURATION_US = 15_000_000L
    private const val DEFAULT_SAMPLE_BYTES = 1024 * 1024

    /** Writes the first seconds of [uri] as a silent MP4. Blocking. */
    fun copy(context: Context, uri: Uri, output: File) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val muxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try {
                val track = selectTrack(extractor, muxer)
                // Without the hint, videos recorded upright would play lying on their side.
                muxer.setOrientationHint(rotation(context, uri, extractor.getTrackFormat(track)))
                muxer.start()
                copySamples(extractor, muxer, extractor.getTrackFormat(track))
                muxer.stop() // Writes the index; throws if no sample was written.
            } finally {
                muxer.release()
            }
        } finally {
            extractor.release()
        }
    }

    /** Dolby Vision files list the same picture twice, so a refused track may be followed by a usable one. */
    private fun selectTrack(extractor: MediaExtractor, muxer: MediaMuxer): Int {
        val decoders = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        val rejected = mutableListOf<String>()
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (!mime.startsWith("video/")) continue
            if (decoders.findDecoderForFormat(format) == null) {
                rejected += "$mime: no decoder"
                continue
            }
            try {
                muxer.addTrack(format)
            } catch (e: RuntimeException) { // IllegalArgumentException or IllegalStateException, by codec.
                rejected += "$mime: $e"
                continue
            }
            extractor.selectTrack(index)
            return index
        }
        throw ImportException(R.string.error_video_unsupported, "No usable video track, rejected: $rejected")
    }

    private fun rotation(context: Context, uri: Uri, format: MediaFormat): Int {
        val fromFile = MediaMetadataRetriever().use {
            it.setDataSource(context, uri)
            it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
        }
        val degrees = fromFile ?: format.getInteger(MediaFormat.KEY_ROTATION, 0)
        return Math.floorMod(degrees, 360)
    }

    private fun copySamples(extractor: MediaExtractor, muxer: MediaMuxer, format: MediaFormat) {
        var buffer = ByteBuffer.allocateDirect(format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE, DEFAULT_SAMPLE_BYTES))
        val info = MediaCodec.BufferInfo()
        val start = extractor.sampleTime
        while (extractor.sampleTrackIndex >= 0) {
            // Edit lists can make the first timestamps negative, which the muxer refuses.
            val time = maxOf(0L, extractor.sampleTime - start)
            if (time >= MAX_DURATION_US) break
            if (extractor.sampleSize > buffer.capacity()) buffer = ByteBuffer.allocateDirect(extractor.sampleSize.toInt())
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val key = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
            info.set(0, size, time, if (key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            muxer.writeSampleData(0, buffer, info)
            extractor.advance()
        }
    }
}
