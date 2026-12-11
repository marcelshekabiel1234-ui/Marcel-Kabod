package com.example.engine

import com.example.model.BlowUpSlide
import com.example.model.TransitionStyle
import com.example.model.ZoomCurve
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

data class SlideWindow(
    val index: Int,
    val slide: BlowUpSlide,
    val startTimeSec: Float,
    val endTimeSec: Float,
)

data class SlideLayerRender(
    val slide: BlowUpSlide,
    val zoom: Float,
    val cameraX: Float,
    val cameraY: Float,
    val alpha: Float,
    val clipIrisProgress: Float? = null,
)

data class FrameRenderState(
    val globalTimeSec: Float,
    val totalDurationSec: Float,
    val activeSlideIndex: Int,
    val activeZoom: Float,
    val primaryLayer: SlideLayerRender,
    val secondaryLayer: SlideLayerRender? = null,
    val flashOverlayAlpha: Float = 0f,
    val shutterBlackoutAlpha: Float = 0f,
    val grainSeed: Int = 0,
)

object BlowUpEngine {

    fun buildTimeline(slides: List<BlowUpSlide>): Pair<List<SlideWindow>, Float> {
        if (slides.isEmpty()) return emptyList<SlideWindow>() to 0f
        val windows = ArrayList<SlideWindow>(slides.size)
        var cursor = 0f
        for (i in slides.indices) {
            val s = slides[i]
            val dur = s.durationSec.coerceAtLeast(1.0f)
            windows.add(
                SlideWindow(
                    index = i,
                    slide = s,
                    startTimeSec = cursor,
                    endTimeSec = cursor + dur,
                )
            )
            cursor += dur
        }
        return windows to cursor
    }

    fun evaluateFrame(
        slides: List<BlowUpSlide>,
        rawTimeSec: Float,
    ): FrameRenderState? {
        if (slides.isEmpty()) return null
        val (windows, totalDuration) = buildTimeline(slides)
        if (totalDuration <= 0f) return null

        val t = ((rawTimeSec % totalDuration) + totalDuration) % totalDuration
        val currentIdx = windows.indexOfFirst { t >= it.startTimeSec && t < it.endTimeSec }
            .takeIf { it >= 0 } ?: (windows.lastIndex)
        val currentWindow = windows[currentIdx]
        val localTime = (t - currentWindow.startTimeSec).coerceAtLeast(0f)
        val slideDur = (currentWindow.endTimeSec - currentWindow.startTimeSec).coerceAtLeast(0.1f)
        val localProgress = (localTime / slideDur).coerceIn(0f, 1f)

        val currentBase = computeSlideLayer(
            slide = currentWindow.slide,
            progress = localProgress,
            globalTimeSec = t,
            alpha = 1f,
        )

        // Check if we are in the outgoing transition window at the end of currentWindow (when > 1 slide)
        val nextIdx = (currentIdx + 1) % windows.size
        val transitionDur = if (windows.size > 1) {
            currentWindow.slide.transitionDurationSec.coerceIn(0.15f, slideDur * 0.45f)
        } else {
            0f
        }
        val timeRemaining = currentWindow.endTimeSec - t

        var primaryLayer = currentBase
        var secondaryLayer: SlideLayerRender? = null
        var flashAlpha = 0f
        var shutterAlpha = 0f

        if (windows.size > 1 && timeRemaining < transitionDur && transitionDur > 0f) {
            val tp = (1f - (timeRemaining / transitionDur)).coerceIn(0f, 1f)
            val nextWindow = windows[nextIdx]
            val incomingProgress = (tp * transitionDur / nextWindow.slide.durationSec.coerceAtLeast(1f))
                .coerceIn(0f, 0.25f)
            val nextBase = computeSlideLayer(
                slide = nextWindow.slide,
                progress = incomingProgress,
                globalTimeSec = t,
                alpha = 1f,
            )

            when (currentWindow.slide.transition) {
                TransitionStyle.WHIP_ZOOM -> {
                    val outBoost = 1f + tp.pow(2.2f) * 1.9f
                    val inZoomOffset = 1f + (1f - easeOutCubic(tp)) * 0.45f
                    primaryLayer = currentBase.copy(
                        zoom = currentBase.zoom * outBoost,
                        alpha = (1f - tp.pow(1.4f)).coerceIn(0f, 1f),
                    )
                    secondaryLayer = nextBase.copy(
                        zoom = nextBase.zoom * inZoomOffset,
                        alpha = easeOutCubic(tp).coerceIn(0f, 1f),
                    )
                }

                TransitionStyle.FILM_FLASH -> {
                    // Peak white-warm burn in the middle of the cut
                    val bell = sin(tp * PI).toFloat().coerceIn(0f, 1f).pow(1.3f)
                    flashAlpha = bell * 0.96f
                    if (tp < 0.5f) {
                        primaryLayer = currentBase.copy(zoom = currentBase.zoom * (1f + tp * 0.22f))
                    } else {
                        primaryLayer = nextBase.copy(zoom = nextBase.zoom * (1.08f - (tp - 0.5f) * 0.16f))
                    }
                }

                TransitionStyle.DISSOLVE -> {
                    val blend = smoothstep(tp)
                    primaryLayer = currentBase.copy(alpha = 1f - blend)
                    secondaryLayer = nextBase.copy(alpha = blend)
                }

                TransitionStyle.IRIS_APERTURE -> {
                    primaryLayer = currentBase.copy(alpha = 1f)
                    secondaryLayer = nextBase.copy(
                        alpha = 1f,
                        clipIrisProgress = easeInOutCubic(tp),
                    )
                }

                TransitionStyle.SHUTTER_CUT -> {
                    val blackout = sin(tp * PI).toFloat().coerceIn(0f, 1f)
                    shutterAlpha = (blackout * 1.25f).coerceIn(0f, 1f)
                    primaryLayer = if (tp < 0.5f) currentBase else nextBase
                }
            }
        }

        val frameIndex = (t * 24f).toInt()
        return FrameRenderState(
            globalTimeSec = t,
            totalDurationSec = totalDuration,
            activeSlideIndex = currentIdx,
            activeZoom = primaryLayer.zoom,
            primaryLayer = primaryLayer,
            secondaryLayer = secondaryLayer,
            flashOverlayAlpha = flashAlpha,
            shutterBlackoutAlpha = shutterAlpha,
            grainSeed = frameIndex,
        )
    }

    private fun computeSlideLayer(
        slide: BlowUpSlide,
        progress: Float,
        globalTimeSec: Float,
        alpha: Float,
    ): SlideLayerRender {
        val eased = evalCurve(slide.curve, progress)
        var zoom = slide.startZoom + (slide.endZoom - slide.startZoom) * eased

        // Rhythmic TikTok BPM pulse zoom
        if (slide.bpmPulse > 0) {
            val beatsPerSec = slide.bpmPulse / 60f
            val beatPhase = (globalTimeSec * beatsPerSec) % 1f
            val kick = exp(-beatPhase * 5.2f)
            zoom *= (1f + kick * 0.085f)
        }

        // Camera target glides smoothly from neutral center toward focus target as zoom engages
        val focusBlend = smoothstep((progress * 1.15f).coerceIn(0f, 1f))
        val camX = 0.5f + (slide.focusX - 0.5f) * focusBlend
        val camY = 0.5f + (slide.focusY - 0.5f) * focusBlend

        return SlideLayerRender(
            slide = slide,
            zoom = zoom.coerceAtLeast(1.0f),
            cameraX = camX.coerceIn(0f, 1f),
            cameraY = camY.coerceIn(0f, 1f),
            alpha = alpha,
        )
    }

    fun evalCurve(curve: ZoomCurve, t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return when (curve) {
            ZoomCurve.BLOW_UP_DEEP -> {
                // Iconic Blow-Up: slow contemplative start, accelerating deep optical dive
                0.22f * x + 0.78f * x.pow(2.4f)
            }
            ZoomCurve.SMOOTH_EASE -> easeInOutCubic(x)
            ZoomCurve.SNAP_PUNCH -> {
                // Fast exponential punch in, lingering hold at detail
                1f - (1f - x).pow(3.2f)
            }
            ZoomCurve.ELASTIC_PULSE -> {
                // Kinetic TikTok overshoot then settle
                if (x == 0f || x == 1f) x else {
                    val c4 = (2.0 * PI / 3.0).toFloat()
                    (2f.pow(-8f * x) * sin((x * 8f - 0.75f) * c4) + 1f).coerceIn(0f, 1.12f)
                }
            }
            ZoomCurve.LINEAR -> x
        }
    }

    private fun smoothstep(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun easeOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return 1f - (1f - c).pow(3f)
    }

    private fun easeInOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3f) / 2f
    }
}
