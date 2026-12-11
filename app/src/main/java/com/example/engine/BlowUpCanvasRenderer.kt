package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.FilmGrade
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Renders a BlowUp frame deterministically to any Android Canvas.
 * Used identically by both the 60fps Jetpack Compose preview and the MediaCodec MP4 exporter.
 */
class BlowUpCanvasRenderer {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    private val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val drawMatrix = Matrix()
    private val irisPath = Path()

    data class LayerPlacement(
        val left: Float,
        val top: Float,
        val drawnWidth: Float,
        val drawnHeight: Float,
    )

    fun computeLayerPlacement(
        bitmapWidth: Int,
        bitmapHeight: Int,
        canvasWidth: Float,
        canvasHeight: Float,
        layer: SlideLayerRender,
    ): LayerPlacement {
        val baseScale = max(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val totalScale = baseScale * layer.zoom
        val drawnW = bitmapWidth * totalScale
        val drawnH = bitmapHeight * totalScale
        val rawTx = canvasWidth * 0.5f - layer.cameraX * drawnW
        val rawTy = canvasHeight * 0.5f - layer.cameraY * drawnH
        val clampedTx = rawTx.coerceIn(canvasWidth - drawnW, 0f)
        val clampedTy = rawTy.coerceIn(canvasHeight - drawnH, 0f)
        return LayerPlacement(clampedTx, clampedTy, drawnW, drawnH)
    }

    fun renderFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        state: FrameRenderState,
        bitmapLookup: (com.example.model.MediaSource) -> Bitmap?,
        includeTargetLoupeForEditing: Boolean = false,
    ) {
        canvas.drawColor(Color.rgb(9, 9, 13))

        drawLayer(
            canvas = canvas,
            width = width,
            height = height,
            layer = state.primaryLayer,
            bitmap = bitmapLookup(state.primaryLayer.slide.source),
        )

        state.secondaryLayer?.let { sec ->
            drawLayer(
                canvas = canvas,
                width = width,
                height = height,
                layer = sec,
                bitmap = bitmapLookup(sec.slide.source),
            )
        }

        val activeSlide = state.primaryLayer.slide

        // Vignette
        if (activeSlide.vignetteIntensity > 0.01f) {
            drawVignette(canvas, width, height, activeSlide.vignetteIntensity)
        }

        // 35mm Film Grain
        if (activeSlide.grainIntensity > 0.01f) {
            drawFilmGrain(canvas, width, height, activeSlide.grainIntensity, state.grainSeed)
        }

        // Baked-in Blow Up Crosshair / Loupe HUD (if enabled on slide)
        if (activeSlide.showCrosshairHud) {
            val bmp = bitmapLookup(activeSlide.source)
            if (bmp != null) {
                val placement = computeLayerPlacement(bmp.width, bmp.height, width, height, state.primaryLayer)
                val targetScreenX = placement.left + activeSlide.focusX * placement.drawnWidth
                val targetScreenY = placement.top + activeSlide.focusY * placement.drawnHeight
                drawCrosshairHud(
                    canvas = canvas,
                    width = width,
                    height = height,
                    targetX = targetScreenX,
                    targetY = targetScreenY,
                    zoom = state.activeZoom,
                    isEditingAccent = includeTargetLoupeForEditing,
                )
            }
        } else if (includeTargetLoupeForEditing) {
            val bmp = bitmapLookup(activeSlide.source)
            if (bmp != null) {
                val placement = computeLayerPlacement(bmp.width, bmp.height, width, height, state.primaryLayer)
                val targetScreenX = placement.left + activeSlide.focusX * placement.drawnWidth
                val targetScreenY = placement.top + activeSlide.focusY * placement.drawnHeight
                drawEditReticleOnly(canvas, width, targetScreenX, targetScreenY)
            }
        }

        // Kinetic Caption Overlay
        if (activeSlide.captionText.isNotBlank()) {
            drawKineticCaption(canvas, width, height, activeSlide.captionText)
        }

        // Transition Film Flash
        if (state.flashOverlayAlpha > 0.005f) {
            overlayPaint.color = Color.argb(
                (state.flashOverlayAlpha.coerceIn(0f, 1f) * 255).toInt(),
                255,
                245,
                230,
            )
            overlayPaint.shader = null
            canvas.drawRect(0f, 0f, width, height, overlayPaint)
        }

        // Transition Shutter Blackout
        if (state.shutterBlackoutAlpha > 0.005f) {
            overlayPaint.color = Color.argb(
                (state.shutterBlackoutAlpha.coerceIn(0f, 1f) * 255).toInt(),
                6,
                6,
                9,
            )
            overlayPaint.shader = null
            canvas.drawRect(0f, 0f, width, height, overlayPaint)
        }
    }

    private fun drawLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        layer: SlideLayerRender,
        bitmap: Bitmap?,
    ) {
        if (bitmap == null || bitmap.isRecycled) return
        val placement = computeLayerPlacement(bitmap.width, bitmap.height, width, height, layer)
        val scaleX = placement.drawnWidth / bitmap.width.toFloat()
        val scaleY = placement.drawnHeight / bitmap.height.toFloat()

        drawMatrix.reset()
        drawMatrix.postScale(scaleX, scaleY)
        drawMatrix.postTranslate(placement.left, placement.top)

        bitmapPaint.alpha = (layer.alpha.coerceIn(0f, 1f) * 255).toInt()
        bitmapPaint.colorFilter = colorFilterForGrade(layer.slide.filmGrade)

        val iris = layer.clipIrisProgress
        if (iris != null) {
            canvas.save()
            val cx = placement.left + layer.slide.focusX * placement.drawnWidth
            val cy = placement.top + layer.slide.focusY * placement.drawnHeight
            val maxR = hypot(max(cx, width - cx), max(cy, height - cy))
            irisPath.reset()
            irisPath.addCircle(cx, cy, maxR * iris.coerceIn(0.01f, 1.05f), Path.Direction.CW)
            canvas.clipPath(irisPath)
            canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint)
            canvas.restore()
        } else {
            canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint)
        }

        // Subtle warm/crimson tint for DARKROOM_RED grade
        if (layer.slide.filmGrade == FilmGrade.DARKROOM_RED && layer.alpha > 0.05f) {
            overlayPaint.shader = null
            overlayPaint.color = Color.argb((42 * layer.alpha).toInt(), 210, 22, 24)
            canvas.drawRect(0f, 0f, width, height, overlayPaint)
        }
    }

    private fun drawVignette(canvas: Canvas, width: Float, height: Float, intensity: Float) {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val radius = hypot(cx, cy) * 1.05f
        val edgeAlpha = (intensity.coerceIn(0f, 1f) * 215).toInt()
        overlayPaint.shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb((edgeAlpha * 0.28f).toInt(), 0, 0, 0),
                Color.argb(edgeAlpha, 5, 5, 8),
            ),
            floatArrayOf(0.42f, 0.74f, 1.0f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, overlayPaint)
        overlayPaint.shader = null
    }

    private fun drawFilmGrain(
        canvas: Canvas,
        width: Float,
        height: Float,
        intensity: Float,
        seed: Int,
    ) {
        val rng = Random(seed * 7919 + 17)
        val count = (95 + intensity * 260).toInt()
        val particleSize = max(1.2f, width / 380f)
        for (i in 0 until count) {
            val x = rng.nextFloat() * width
            val y = rng.nextFloat() * height
            val bright = rng.nextBoolean()
            val alpha = ((0.12f + rng.nextFloat() * 0.25f) * intensity * 255).toInt().coerceIn(0, 120)
            grainPaint.color = if (bright) {
                Color.argb(alpha, 245, 240, 230)
            } else {
                Color.argb(alpha, 12, 12, 16)
            }
            canvas.drawRect(x, y, x + particleSize, y + particleSize, grainPaint)
        }
    }

    private fun drawCrosshairHud(
        canvas: Canvas,
        width: Float,
        height: Float,
        targetX: Float,
        targetY: Float,
        zoom: Float,
        isEditingAccent: Boolean,
    ) {
        val unit = width / 360f
        val ringR = 24f * unit
        val crossLen = 14f * unit

        val clampedX = targetX.coerceIn(ringR, width - ringR)
        val clampedY = targetY.coerceIn(ringR, height - ringR)

        // Outer optical ring
        linePaint.strokeWidth = 1.6f * unit
        linePaint.color = Color.argb(215, 245, 242, 235)
        canvas.drawCircle(clampedX, clampedY, ringR, linePaint)

        // Inner vermilion reticle
        linePaint.strokeWidth = 1.8f * unit
        linePaint.color = Color.rgb(255, 59, 48)
        canvas.drawLine(clampedX - crossLen, clampedY, clampedX - 5f * unit, clampedY, linePaint)
        canvas.drawLine(clampedX + 5f * unit, clampedY, clampedX + crossLen, clampedY, linePaint)
        canvas.drawLine(clampedX, clampedY - crossLen, clampedX, clampedY - 5f * unit, linePaint)
        canvas.drawLine(clampedX, clampedY + 5f * unit, clampedX, clampedY + crossLen, linePaint)

        // Center dot
        overlayPaint.shader = null
        overlayPaint.color = Color.rgb(255, 59, 48)
        canvas.drawCircle(clampedX, clampedY, 2.5f * unit, overlayPaint)

        // Frame corner viewfinder brackets
        val pad = 18f * unit
        val bracket = 18f * unit
        linePaint.strokeWidth = 1.5f * unit
        linePaint.color = if (isEditingAccent) {
            Color.argb(200, 255, 59, 48)
        } else {
            Color.argb(145, 245, 242, 235)
        }
        // Top-left
        canvas.drawLine(pad, pad, pad + bracket, pad, linePaint)
        canvas.drawLine(pad, pad, pad, pad + bracket, linePaint)
        // Top-right
        canvas.drawLine(width - pad - bracket, pad, width - pad, pad, linePaint)
        canvas.drawLine(width - pad, pad, width - pad, pad + bracket, linePaint)
        // Bottom-left
        canvas.drawLine(pad, height - pad - bracket, pad, height - pad, linePaint)
        canvas.drawLine(pad, height - pad, pad + bracket, height - pad, linePaint)
        // Bottom-right
        canvas.drawLine(width - pad - bracket, height - pad, width - pad, height - pad, linePaint)
        canvas.drawLine(width - pad, height - pad - bracket, width - pad, height - pad, linePaint)

        // Zoom badge top-left inside frame
        textPaint.textSize = 11f * unit
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = Color.argb(230, 245, 242, 235)
        val zoomLabel = String.format(Locale.US, "BLOW UP • %.2fx", zoom)
        canvas.drawText(zoomLabel, pad + 6f * unit, pad + 18f * unit, textPaint)
    }

    private fun drawEditReticleOnly(
        canvas: Canvas,
        width: Float,
        targetX: Float,
        targetY: Float,
    ) {
        val unit = width / 360f
        val ringR = 18f * unit
        linePaint.strokeWidth = 1.6f * unit
        linePaint.color = Color.argb(210, 255, 59, 48)
        canvas.drawCircle(targetX, targetY, ringR, linePaint)
        overlayPaint.shader = null
        overlayPaint.color = Color.argb(230, 255, 59, 48)
        canvas.drawCircle(targetX, targetY, 3f * unit, overlayPaint)
    }

    private fun drawKineticCaption(
        canvas: Canvas,
        width: Float,
        height: Float,
        caption: String,
    ) {
        val unit = width / 360f
        val textY = height * 0.78f
        captionPaint.textSize = 20f * unit
        captionPaint.color = Color.rgb(245, 242, 235)

        val textWidth = captionPaint.measureText(caption)
        val padH = 14f * unit
        val padV = 8f * unit
        val bgRect = RectF(
            width * 0.5f - textWidth * 0.5f - padH,
            textY - 19f * unit - padV,
            width * 0.5f + textWidth * 0.5f + padH,
            textY + 7f * unit + padV * 0.6f,
        )
        overlayPaint.shader = null
        overlayPaint.color = Color.argb(170, 9, 9, 13)
        canvas.drawRoundRect(bgRect, 8f * unit, 8f * unit, overlayPaint)
        canvas.drawText(caption.uppercase(Locale.getDefault()), width * 0.5f, textY, captionPaint)
    }

    private fun colorFilterForGrade(grade: FilmGrade): ColorMatrixColorFilter? {
        val cm = ColorMatrix()
        when (grade) {
            FilmGrade.ORIGINAL -> return null
            FilmGrade.SILVER_66 -> {
                val bw = ColorMatrix().apply { setSaturation(0.12f) }
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, -14f,
                        0f, 1.18f, 0f, 0f, -14f,
                        0f, 0f, 1.15f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                cm.postConcat(bw)
                cm.postConcat(contrast)
            }
            FilmGrade.KODAK_WARM -> {
                cm.set(
                    floatArrayOf(
                        1.10f, 0.04f, 0f, 0f, 6f,
                        0f, 1.03f, 0f, 0f, 2f,
                        0f, 0f, 0.88f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            }
            FilmGrade.NEON_NOIR -> {
                val sat = ColorMatrix().apply { setSaturation(1.28f) }
                val contrast = ColorMatrix(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, -18f,
                        0f, 1.16f, 0f, 0f, -16f,
                        0f, 0f, 1.28f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                cm.postConcat(sat)
                cm.postConcat(contrast)
            }
            FilmGrade.DARKROOM_RED -> {
                val bw = ColorMatrix().apply { setSaturation(0f) }
                val red = ColorMatrix(
                    floatArrayOf(
                        1.25f, 0f, 0f, 0f, 10f,
                        0f, 0.55f, 0f, 0f, -10f,
                        0f, 0f, 0.55f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                cm.postConcat(bw)
                cm.postConcat(red)
            }
        }
        return ColorMatrixColorFilter(cm)
    }
}
