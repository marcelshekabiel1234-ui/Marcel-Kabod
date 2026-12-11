package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.BitmapRepository
import com.example.engine.BlowUpEngine
import com.example.engine.TikTokVideoExporter
import com.example.model.BlowUpPreset
import com.example.model.BlowUpSlide
import com.example.model.ExportState
import com.example.model.FilmGrade
import com.example.model.InspectorTab
import com.example.model.MediaSource
import com.example.model.TransitionStyle
import com.example.model.ZoomCurve
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudioUiState(
    val slides: List<BlowUpSlide> = emptyList(),
    val selectedSlideIndex: Int = 0,
    val isPlaying: Boolean = true,
    val currentTimeSec: Float = 0f,
    val totalDurationSec: Float = 0f,
    val showTikTokSafeZone: Boolean = false,
    val activeTab: InspectorTab = InspectorTab.PRESETS,
    val exportState: ExportState = ExportState.Idle,
    val bitmapVersion: Int = 0,
) {
    val selectedSlide: BlowUpSlide?
        get() = slides.getOrNull(selectedSlideIndex)
}

class BlowUpViewModel(application: Application) : AndroidViewModel(application) {

    private val bitmapRepository = BitmapRepository(application)
    private val videoExporter = TikTokVideoExporter(application, bitmapRepository)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var exportJob: Job? = null

    init {
        val initialSlides = listOf(
            BlowUpSlide(
                source = MediaSource.BuiltIn(R.drawable.img_blowup_park, "London Park 66"),
                preset = BlowUpPreset.ANTONIONI_DEEP,
                focusX = 0.54f,
                focusY = 0.57f,
                captionText = "REGARDEZ PLUS PRÈS",
            ).withPreset(BlowUpPreset.ANTONIONI_DEEP).copy(
                focusX = 0.54f,
                focusY = 0.57f,
                captionText = "REGARDEZ PLUS PRÈS",
            ),
            BlowUpSlide(
                source = MediaSource.BuiltIn(R.drawable.img_blowup_neon, "Nuit Pavés"),
                preset = BlowUpPreset.VERTIGO_SNAP,
            ).withPreset(BlowUpPreset.VERTIGO_SNAP).copy(
                focusX = 0.29f,
                focusY = 0.54f,
                captionText = "MINUIT SUR LES PAVÉS",
            ),
            BlowUpSlide(
                source = MediaSource.BuiltIn(R.drawable.img_blowup_studio, "Studio 35mm"),
                preset = BlowUpPreset.TIKTOK_PULSE,
            ).withPreset(BlowUpPreset.TIKTOK_PULSE).copy(
                focusX = 0.34f,
                focusY = 0.33f,
                captionText = "CHAMBRE NOIRE",
            ),
        )

        val (_, total) = BlowUpEngine.buildTimeline(initialSlides)
        _uiState.update {
            it.copy(
                slides = initialSlides,
                selectedSlideIndex = 0,
                totalDurationSec = total,
            )
        }
        preloadBitmaps(initialSlides)
    }

    fun getBitmap(source: MediaSource): Bitmap? = bitmapRepository.getCached(source)

    private fun preloadBitmaps(slides: List<BlowUpSlide>) {
        viewModelScope.launch {
            var changed = false
            for (slide in slides) {
                if (bitmapRepository.getCached(slide.source) == null) {
                    bitmapRepository.loadBitmap(slide.source)
                    changed = true
                }
            }
            if (changed) {
                _uiState.update { it.copy(bitmapVersion = it.bitmapVersion + 1) }
            }
        }
    }

    fun advancePlayback(deltaSec: Float) {
        _uiState.update { state ->
            if (!state.isPlaying || state.totalDurationSec <= 0f) return@update state
            val nextT = (state.currentTimeSec + deltaSec) % state.totalDurationSec
            val frame = BlowUpEngine.evaluateFrame(state.slides, nextT)
            val newSelected = frame?.activeSlideIndex ?: state.selectedSlideIndex
            state.copy(
                currentTimeSec = nextT,
                selectedSlideIndex = newSelected,
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun scrubTo(timeSec: Float) {
        _uiState.update { state ->
            val clamped = timeSec.coerceIn(0f, state.totalDurationSec.coerceAtLeast(0.1f))
            val frame = BlowUpEngine.evaluateFrame(state.slides, clamped)
            state.copy(
                isPlaying = false,
                currentTimeSec = clamped,
                selectedSlideIndex = frame?.activeSlideIndex ?: state.selectedSlideIndex,
            )
        }
    }

    fun selectSlide(index: Int) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val (windows, _) = BlowUpEngine.buildTimeline(state.slides)
            val startT = windows.getOrNull(index)?.startTimeSec ?: 0f
            state.copy(
                selectedSlideIndex = index,
                currentTimeSec = startT + 0.05f,
            )
        }
    }

    fun selectTab(tab: InspectorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleSafeZone() {
        _uiState.update { it.copy(showTikTokSafeZone = !it.showTikTokSafeZone) }
    }

    fun addGalleryImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newSlides = uris.mapIndexed { idx, uri ->
            val preset = BlowUpPreset.entries[(idx + _uiState.value.slides.size) % BlowUpPreset.entries.size]
            BlowUpSlide(
                source = MediaSource.Gallery(uri, "Photo ${idx + 1}"),
                preset = preset,
            ).withPreset(preset)
        }
        _uiState.update { state ->
            val updated = state.slides + newSlides
            val (_, total) = BlowUpEngine.buildTimeline(updated)
            val newIndex = state.slides.size
            val (windows, _) = BlowUpEngine.buildTimeline(updated)
            state.copy(
                slides = updated,
                selectedSlideIndex = newIndex,
                totalDurationSec = total,
                currentTimeSec = windows.getOrNull(newIndex)?.startTimeSec ?: 0f,
                isPlaying = true,
            )
        }
        preloadBitmaps(newSlides)
    }

    fun replaceAllWithGalleryImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newSlides = uris.mapIndexed { idx, uri ->
            val preset = BlowUpPreset.entries[idx % BlowUpPreset.entries.size]
            BlowUpSlide(
                source = MediaSource.Gallery(uri, "Plan ${idx + 1}"),
                preset = preset,
            ).withPreset(preset)
        }
        _uiState.update {
            val (_, total) = BlowUpEngine.buildTimeline(newSlides)
            it.copy(
                slides = newSlides,
                selectedSlideIndex = 0,
                currentTimeSec = 0f,
                totalDurationSec = total,
                isPlaying = true,
            )
        }
        preloadBitmaps(newSlides)
    }

    fun duplicateSelectedSlide() {
        _uiState.update { state ->
            val current = state.selectedSlide ?: return@update state
            val copy = current.copy(id = java.util.UUID.randomUUID().toString())
            val mutable = state.slides.toMutableList()
            val insertAt = (state.selectedSlideIndex + 1).coerceAtMost(mutable.size)
            mutable.add(insertAt, copy)
            val (_, total) = BlowUpEngine.buildTimeline(mutable)
            state.copy(
                slides = mutable,
                selectedSlideIndex = insertAt,
                totalDurationSec = total,
            )
        }
    }

    fun removeSlide(index: Int) {
        _uiState.update { state ->
            if (state.slides.size <= 1 || index !in state.slides.indices) return@update state
            val mutable = state.slides.toMutableList()
            mutable.removeAt(index)
            val newIdx = index.coerceAtMost(mutable.lastIndex)
            val (windows, total) = BlowUpEngine.buildTimeline(mutable)
            state.copy(
                slides = mutable,
                selectedSlideIndex = newIdx,
                totalDurationSec = total,
                currentTimeSec = windows.getOrNull(newIdx)?.startTimeSec ?: 0f,
            )
        }
    }

    fun updateFocusTarget(focusX: Float, focusY: Float) {
        updateSelectedSlide {
            it.copy(
                focusX = focusX.coerceIn(0.05f, 0.95f),
                focusY = focusY.coerceIn(0.05f, 0.95f),
            )
        }
    }

    fun applyPreset(preset: BlowUpPreset) {
        updateSelectedSlide { it.withPreset(preset) }
        // Jump slightly into the selected slide so user immediately sees the preset motion
        _uiState.update { state ->
            val (windows, _) = BlowUpEngine.buildTimeline(state.slides)
            val start = windows.getOrNull(state.selectedSlideIndex)?.startTimeSec ?: 0f
            state.copy(currentTimeSec = start, isPlaying = true)
        }
    }

    fun updateStartZoom(zoom: Float) = updateSelectedSlide {
        val clamped = zoom.coerceIn(1.0f, 2.5f)
        it.copy(startZoom = clamped, endZoom = maxOf(it.endZoom, clamped + 0.2f))
    }

    fun updateEndZoom(zoom: Float) = updateSelectedSlide {
        it.copy(endZoom = zoom.coerceIn(it.startZoom + 0.1f, 6.0f))
    }

    fun updateDuration(seconds: Float) = updateSelectedSlide {
        it.copy(durationSec = seconds.coerceIn(1.5f, 8.0f))
    }

    fun updateCurve(curve: ZoomCurve) = updateSelectedSlide {
        it.copy(curve = curve)
    }

    fun updateBpmPulse(bpm: Int) = updateSelectedSlide {
        it.copy(bpmPulse = bpm)
    }

    fun toggleCrosshairHud() = updateSelectedSlide {
        it.copy(showCrosshairHud = !it.showCrosshairHud)
    }

    fun updateFilmGrade(grade: FilmGrade) = updateSelectedSlide {
        it.copy(filmGrade = grade)
    }

    fun updateGrain(grain: Float) = updateSelectedSlide {
        it.copy(grainIntensity = grain.coerceIn(0f, 1f))
    }

    fun updateVignette(vignette: Float) = updateSelectedSlide {
        it.copy(vignetteIntensity = vignette.coerceIn(0f, 1f))
    }

    fun updateCaption(caption: String) = updateSelectedSlide {
        it.copy(captionText = caption.take(36))
    }

    fun updateTransition(style: TransitionStyle) = updateSelectedSlide {
        it.copy(transition = style)
    }

    fun cycleTransitionAt(index: Int) {
        _uiState.update { state ->
            if (index !in state.slides.indices) return@update state
            val mutable = state.slides.toMutableList()
            val cur = mutable[index]
            val entries = TransitionStyle.entries
            val nextStyle = entries[(entries.indexOf(cur.transition) + 1) % entries.size]
            mutable[index] = cur.copy(transition = nextStyle)
            state.copy(slides = mutable, selectedSlideIndex = index)
        }
    }

    fun updateTransitionDuration(seconds: Float) = updateSelectedSlide {
        it.copy(transitionDurationSec = seconds.coerceIn(0.2f, 1.0f))
    }

    private fun updateSelectedSlide(transform: (BlowUpSlide) -> BlowUpSlide) {
        _uiState.update { state ->
            val idx = state.selectedSlideIndex
            if (idx !in state.slides.indices) return@update state
            val mutable = state.slides.toMutableList()
            mutable[idx] = transform(mutable[idx])
            val (_, total) = BlowUpEngine.buildTimeline(mutable)
            state.copy(
                slides = mutable,
                totalDurationSec = total,
                currentTimeSec = state.currentTimeSec.coerceIn(0f, total.coerceAtLeast(0.1f)),
            )
        }
    }

    fun startExport() {
        val slides = _uiState.value.slides
        if (slides.isEmpty()) return
        exportJob?.cancel()
        _uiState.update {
            it.copy(
                isPlaying = false,
                exportState = ExportState.Exporting(0f, "Initialisation de l'encodeur 9:16…"),
            )
        }
        exportJob = viewModelScope.launch {
            try {
                val result = videoExporter.exportMp4(slides) { progress, msg ->
                    _uiState.update {
                        it.copy(exportState = ExportState.Exporting(progress, msg))
                    }
                }
                _uiState.update {
                    it.copy(exportState = ExportState.Success(result.shareUri, result.savedToGallery))
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        exportState = ExportState.Error(
                            e.localizedMessage ?: "Échec de l'exportation vidéo",
                        )
                    )
                }
            }
        }
    }

    fun dismissExport() {
        exportJob?.cancel()
        _uiState.update { it.copy(exportState = ExportState.Idle) }
    }
}
