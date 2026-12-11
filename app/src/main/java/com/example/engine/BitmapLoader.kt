package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.example.model.MediaSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

class BitmapRepository(private val context: Context) {

    private val cache = LinkedHashMap<String, Bitmap>(16, 0.75f, true)

    fun getCached(source: MediaSource): Bitmap? = cache[cacheKey(source)]

    suspend fun loadBitmap(source: MediaSource, maxDimension: Int = 1600): Bitmap? =
        withContext(Dispatchers.IO) {
            val key = cacheKey(source)
            cache[key]?.takeIf { !it.isRecycled }?.let { return@withContext it }

            val decoded = when (source) {
                is MediaSource.BuiltIn -> decodeResourceSampled(source.resId, maxDimension)
                is MediaSource.Gallery -> decodeUriSampled(source.uri, maxDimension)
            } ?: return@withContext null

            synchronized(cache) {
                if (cache.size >= 12) {
                    val eldestKey = cache.keys.firstOrNull()
                    if (eldestKey != null) cache.remove(eldestKey)
                }
                cache[key] = decoded
            }
            decoded
        }

    private fun cacheKey(source: MediaSource): String = when (source) {
        is MediaSource.BuiltIn -> "res:${source.resId}"
        is MediaSource.Gallery -> "uri:${source.uri}"
    }

    private fun decodeResourceSampled(resId: Int, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, maxDim)
        opts.inJustDecodeBounds = false
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeUriSampled(uri: android.net.Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val sampleSize = computeSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = try {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        if (rotationDegrees == 0f) return raw
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated != raw) raw.recycle()
        return rotated
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }
}
