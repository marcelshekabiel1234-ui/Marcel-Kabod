package com.example.model

import android.net.Uri
import androidx.annotation.DrawableRes
import java.util.UUID

sealed interface MediaSource {
    val label: String

    data class BuiltIn(
        @param:DrawableRes val resId: Int,
        override val label: String,
    ) : MediaSource

    data class Gallery(
        val uri: Uri,
        override val label: String,
    ) : MediaSource
}

enum class ZoomCurve(val label: String, val shortLabel: String) {
    BLOW_UP_DEEP("Accélération Blow Up", "Blow Up"),
    SMOOTH_EASE("Cinéma Fluide", "Fluide"),
    SNAP_PUNCH("Impact Rapide", "Impact"),
    ELASTIC_PULSE("Rebond TikTok", "Élastique"),
    LINEAR("Linéaire", "Linéaire"),
}

enum class TransitionStyle(val label: String, val shortLabel: String) {
    WHIP_ZOOM("Whip Zoom", "Whip"),
    FILM_FLASH("Flash 35mm", "Flash"),
    DISSOLVE("Fondu Ciné", "Fondu"),
    IRIS_APERTURE("Iris Diaphragme", "Iris"),
    SHUTTER_CUT("Clap Noir", "Clap"),
}

enum class FilmGrade(val label: String) {
    ORIGINAL("Naturel"),
    SILVER_66("Argentique 66"),
    KODAK_WARM("Kodak Chaud"),
    NEON_NOIR("Néon Noir"),
    DARKROOM_RED("Chambre Rouge"),
}

enum class BlowUpPreset(
    val title: String,
    val subtitle: String,
    val startZoom: Float,
    val endZoom: Float,
    val durationSec: Float,
    val curve: ZoomCurve,
    val transition: TransitionStyle,
    val grade: FilmGrade,
    val grain: Float,
    val vignette: Float,
    val bpmPulse: Int,
    val showCrosshair: Boolean,
) {
    ANTONIONI_DEEP(
        title = "Antonioni 66",
        subtitle = "Zoom infini + grain 35mm",
        startZoom = 1.0f,
        endZoom = 4.2f,
        durationSec = 4.2f,
        curve = ZoomCurve.BLOW_UP_DEEP,
        transition = TransitionStyle.FILM_FLASH,
        grade = FilmGrade.SILVER_66,
        grain = 0.45f,
        vignette = 0.55f,
        bpmPulse = 0,
        showCrosshair = true,
    ),
    VERTIGO_SNAP(
        title = "Vertigo Snap",
        subtitle = "Punch rapide + whip zoom",
        startZoom = 1.05f,
        endZoom = 3.5f,
        durationSec = 2.8f,
        curve = ZoomCurve.SNAP_PUNCH,
        transition = TransitionStyle.WHIP_ZOOM,
        grade = FilmGrade.NEON_NOIR,
        grain = 0.28f,
        vignette = 0.48f,
        bpmPulse = 0,
        showCrosshair = false,
    ),
    TIKTOK_PULSE(
        title = "Pulse 128 BPM",
        subtitle = "Cadence rythmée TikTok",
        startZoom = 1.08f,
        endZoom = 2.9f,
        durationSec = 3.2f,
        curve = ZoomCurve.ELASTIC_PULSE,
        transition = TransitionStyle.WHIP_ZOOM,
        grade = FilmGrade.KODAK_WARM,
        grain = 0.22f,
        vignette = 0.38f,
        bpmPulse = 128,
        showCrosshair = true,
    ),
    DARKROOM_LOUPE(
        title = "Loupe Rouge",
        subtitle = "Chambre noire + iris",
        startZoom = 1.0f,
        endZoom = 4.8f,
        durationSec = 4.5f,
        curve = ZoomCurve.BLOW_UP_DEEP,
        transition = TransitionStyle.IRIS_APERTURE,
        grade = FilmGrade.DARKROOM_RED,
        grain = 0.55f,
        vignette = 0.72f,
        bpmPulse = 0,
        showCrosshair = true,
    ),
    CINEMA_DRIFT(
        title = "Dérive 35mm",
        subtitle = "Mouvement doux + fondu",
        startZoom = 1.02f,
        endZoom = 2.0f,
        durationSec = 3.8f,
        curve = ZoomCurve.SMOOTH_EASE,
        transition = TransitionStyle.DISSOLVE,
        grade = FilmGrade.KODAK_WARM,
        grain = 0.30f,
        vignette = 0.42f,
        bpmPulse = 0,
        showCrosshair = false,
    ),
    SHUTTER_STROBE(
        title = "Clap Strobe",
        subtitle = "Coupure nette + macro",
        startZoom = 1.1f,
        endZoom = 3.8f,
        durationSec = 2.6f,
        curve = ZoomCurve.SNAP_PUNCH,
        transition = TransitionStyle.SHUTTER_CUT,
        grade = FilmGrade.ORIGINAL,
        grain = 0.35f,
        vignette = 0.50f,
        bpmPulse = 116,
        showCrosshair = true,
    ),
}

data class BlowUpSlide(
    val id: String = UUID.randomUUID().toString(),
    val source: MediaSource,
    val preset: BlowUpPreset = BlowUpPreset.ANTONIONI_DEEP,
    val focusX: Float = 0.5f,
    val focusY: Float = 0.48f,
    val startZoom: Float = preset.startZoom,
    val endZoom: Float = preset.endZoom,
    val durationSec: Float = preset.durationSec,
    val curve: ZoomCurve = preset.curve,
    val transition: TransitionStyle = preset.transition,
    val transitionDurationSec: Float = 0.45f,
    val filmGrade: FilmGrade = preset.grade,
    val grainIntensity: Float = preset.grain,
    val vignetteIntensity: Float = preset.vignette,
    val bpmPulse: Int = preset.bpmPulse,
    val showCrosshairHud: Boolean = preset.showCrosshair,
    val captionText: String = "",
) {
    fun withPreset(newPreset: BlowUpPreset): BlowUpSlide = copy(
        preset = newPreset,
        startZoom = newPreset.startZoom,
        endZoom = newPreset.endZoom,
        durationSec = newPreset.durationSec,
        curve = newPreset.curve,
        transition = newPreset.transition,
        filmGrade = newPreset.grade,
        grainIntensity = newPreset.grain,
        vignetteIntensity = newPreset.vignette,
        bpmPulse = newPreset.bpmPulse,
        showCrosshairHud = newPreset.showCrosshair,
    )
}

enum class InspectorTab {
    PRESETS,
    OPTICS,
    FILM,
    TRANSITIONS,
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(val progress: Float, val statusMessage: String) : ExportState
    data class Success(val shareUri: Uri, val savedToGallery: Boolean) : ExportState
    data class Error(val message: String) : ExportState
}
