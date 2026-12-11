package com.example

import com.example.engine.BlowUpEngine
import com.example.model.BlowUpPreset
import com.example.model.BlowUpSlide
import com.example.model.MediaSource
import com.example.model.TransitionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlowUpEngineTest {

    private fun sampleSlides(): List<BlowUpSlide> = listOf(
        BlowUpSlide(
            source = MediaSource.BuiltIn(R.drawable.img_blowup_park, "Park"),
        ).withPreset(BlowUpPreset.ANTONIONI_DEEP).copy(
            durationSec = 4.0f,
            transition = TransitionStyle.FILM_FLASH,
            transitionDurationSec = 0.5f,
        ),
        BlowUpSlide(
            source = MediaSource.BuiltIn(R.drawable.img_blowup_neon, "Neon"),
        ).withPreset(BlowUpPreset.TIKTOK_PULSE).copy(
            durationSec = 3.0f,
            transition = TransitionStyle.IRIS_APERTURE,
            transitionDurationSec = 0.5f,
        ),
    )

    @Test
    fun timelineSumsSlideDurations() {
        val slides = sampleSlides()
        val (windows, total) = BlowUpEngine.buildTimeline(slides)
        assertEquals(2, windows.size)
        assertEquals(7.0f, total, 0.001f)
        assertEquals(0.0f, windows[0].startTimeSec, 0.001f)
        assertEquals(4.0f, windows[0].endTimeSec, 0.001f)
        assertEquals(4.0f, windows[1].startTimeSec, 0.001f)
        assertEquals(7.0f, windows[1].endTimeSec, 0.001f)
    }

    @Test
    fun zoomIncreasesMonotonicallyInAntonioniDeep() {
        val slides = sampleSlides()
        val start = BlowUpEngine.evaluateFrame(slides, 0.05f)!!
        val mid = BlowUpEngine.evaluateFrame(slides, 1.8f)!!
        val nearEnd = BlowUpEngine.evaluateFrame(slides, 3.4f)!!
        assertTrue(mid.activeZoom > start.activeZoom)
        assertTrue(nearEnd.activeZoom > mid.activeZoom)
    }

    @Test
    fun filmFlashPeaksDuringTransitionWindow() {
        val slides = sampleSlides()
        val atCutCenter = BlowUpEngine.evaluateFrame(slides, 3.75f)
        assertNotNull(atCutCenter)
        assertTrue(atCutCenter!!.flashOverlayAlpha > 0.7f)
    }

    @Test
    fun irisApertureProvidesClipProgressDuringTransition() {
        val slides = sampleSlides()
        val atIris = BlowUpEngine.evaluateFrame(slides, 6.75f)
        assertNotNull(atIris)
        assertNotNull(atIris!!.secondaryLayer?.clipIrisProgress)
    }
}
