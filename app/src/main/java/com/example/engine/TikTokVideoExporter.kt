package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.BlowUpSlide
import com.example.model.MediaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.math.ceil

data class ExportResult(
    val shareUri: Uri,
    val savedToGallery: Boolean,
)

class TikTokVideoExporter(
    private val context: Context,
    private val bitmapRepository: BitmapRepository,
) {
    suspend fun exportMp4(
        slides: List<BlowUpSlide>,
        onProgress: (Float, String) -> Unit,
    ): ExportResult = withContext(Dispatchers.IO) {
        val width = 720
        val height = 1280
        val fps = 30
        val bitrate = 4_800_000

        onProgress(0.02f, "Préparation des images haute résolution…")
        val loadedBitmaps = HashMap<MediaSource, Bitmap>()
        for (slide in slides) {
            if (!loadedBitmaps.containsKey(slide.source)) {
                bitmapRepository.loadBitmap(slide.source, maxDimension = 1800)?.let {
                    loadedBitmaps[slide.source] = it
                }
            }
        }

        val (_, totalDurationSec) = BlowUpEngine.buildTimeline(slides)
        val totalFrames = ceil(totalDurationSec * fps).toInt().coerceAtLeast(30)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Keep cache tidy by removing older temporary exports
        exportsDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".mp4")) old.delete()
        }
        val outFile = File(exportsDir, "blowup_tiktok_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val renderer = BlowUpCanvasRenderer()
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false

        try {
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var outputFrameIndex = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    encoder.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Format changed twice")
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outIndex)
                                ?: error("Encoder output buffer $outIndex was null")

                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }

                            if (bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                bufferInfo.presentationTimeUs = (outputFrameIndex * 1_000_000L) / fps
                                outputFrameIndex++
                                muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }

                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            for (frame in 0 until totalFrames) {
                val timeSec = frame / fps.toFloat()
                val renderState = BlowUpEngine.evaluateFrame(slides, timeSec) ?: continue
                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        state = renderState,
                        bitmapLookup = { src -> loadedBitmaps[src] },
                        includeTargetLoupeForEditing = false,
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frame % 4 == 0 || frame == totalFrames - 1) {
                    val pct = (frame + 1) / totalFrames.toFloat()
                    onProgress(
                        0.05f + pct * 0.88f,
                        "Rendu 9:16 • ${(pct * 100).toInt()}% (${frame + 1}/$totalFrames img)",
                    )
                }
            }

            drainEncoder(endOfStream = true)
        } finally {
            try {
                encoder?.stop()
            } catch (_: Exception) {
            }
            try {
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                inputSurface?.release()
            } catch (_: Exception) {
            }
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }

        onProgress(0.95f, "Enregistrement dans la galerie…")
        val savedToGallery = saveToGalleryMediaStore(outFile)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )
        onProgress(1.0f, "Prêt pour TikTok !")
        ExportResult(shareUri = shareUri, savedToGallery = savedToGallery)
    }

    private fun saveToGalleryMediaStore(mp4File: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/BlowUp")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(itemUri)?.use { outStream ->
                FileInputStream(mp4File).use { inStream ->
                    inStream.copyTo(outStream)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
