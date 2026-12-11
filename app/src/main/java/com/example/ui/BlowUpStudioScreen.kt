package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.BlowUpEngine
import com.example.ui.components.BlowUpPreviewCanvas
import com.example.ui.components.ExportProgressDialog
import com.example.ui.components.FilmstripTimeline
import com.example.ui.components.InspectorDock
import com.example.ui.components.TimelineScrubberRow
import com.example.ui.theme.CinemaVermilion
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverHalide
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.TikTokCyan

@Composable
fun BlowUpStudioScreen(
    viewModel: BlowUpViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 60fps playback ticker
    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                        viewModel.advancePlayback(deltaSec)
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    // Zero-permission Photo Picker for appending photos
    val appendPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.addGalleryImages(uris)
            }
        },
    )

    // Zero-permission Photo Picker for starting a new reel from selected photos
    val replacePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.replaceAllWithGalleryImages(uris)
            }
        },
    )

    val frameState = remember(state.slides, state.currentTimeSec) {
        BlowUpEngine.evaluateFrame(state.slides, state.currentTimeSec)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E0E15),
                        ObsidianBg,
                        Color(0xFF07070A),
                    )
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            StudioTopBar(
                showSafeZone = state.showTikTokSafeZone,
                onToggleSafeZone = viewModel::toggleSafeZone,
                onPickNewMedia = {
                    replacePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onExportClick = viewModel::startExport,
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val isWideLayout = maxWidth >= 700.dp
                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BlowUpPreviewCanvas(
                                frameState = frameState,
                                bitmapLookup = viewModel::getBitmap,
                                bitmapVersion = state.bitmapVersion,
                                isPlaying = state.isPlaying,
                                showTikTokSafeZone = state.showTikTokSafeZone,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onUpdateFocusTarget = viewModel::updateFocusTarget,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(vertical = 6.dp),
                            )
                            TimelineScrubberRow(
                                currentTimeSec = state.currentTimeSec,
                                totalDurationSec = state.totalDurationSec,
                                onScrubTo = viewModel::scrubTo,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            FilmstripTimeline(
                                slides = state.slides,
                                selectedIndex = state.selectedSlideIndex,
                                onSelectSlide = viewModel::selectSlide,
                                onCycleTransition = viewModel::cycleTransitionAt,
                                onDuplicateSlide = viewModel::duplicateSelectedSlide,
                                onDeleteSlide = viewModel::removeSlide,
                                onAddMediaClick = {
                                    appendPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            InspectorDock(
                                slide = state.selectedSlide,
                                activeTab = state.activeTab,
                                onSelectTab = viewModel::selectTab,
                                onApplyPreset = viewModel::applyPreset,
                                onStartZoomChange = viewModel::updateStartZoom,
                                onEndZoomChange = viewModel::updateEndZoom,
                                onDurationChange = viewModel::updateDuration,
                                onCurveChange = viewModel::updateCurve,
                                onBpmPulseChange = viewModel::updateBpmPulse,
                                onToggleCrosshairHud = viewModel::toggleCrosshairHud,
                                onGradeChange = viewModel::updateFilmGrade,
                                onGrainChange = viewModel::updateGrain,
                                onVignetteChange = viewModel::updateVignette,
                                onCaptionChange = viewModel::updateCaption,
                                onTransitionChange = viewModel::updateTransition,
                                onTransitionDurationChange = viewModel::updateTransitionDuration,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BlowUpPreviewCanvas(
                                frameState = frameState,
                                bitmapLookup = viewModel::getBitmap,
                                bitmapVersion = state.bitmapVersion,
                                isPlaying = state.isPlaying,
                                showTikTokSafeZone = state.showTikTokSafeZone,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onUpdateFocusTarget = viewModel::updateFocusTarget,
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }

                        TimelineScrubberRow(
                            currentTimeSec = state.currentTimeSec,
                            totalDurationSec = state.totalDurationSec,
                            onScrubTo = viewModel::scrubTo,
                            modifier = Modifier.widthIn(max = 600.dp),
                        )

                        FilmstripTimeline(
                            slides = state.slides,
                            selectedIndex = state.selectedSlideIndex,
                            onSelectSlide = viewModel::selectSlide,
                            onCycleTransition = viewModel::cycleTransitionAt,
                            onDuplicateSlide = viewModel::duplicateSelectedSlide,
                            onDeleteSlide = viewModel::removeSlide,
                            onAddMediaClick = {
                                appendPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.widthIn(max = 600.dp),
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        InspectorDock(
                            slide = state.selectedSlide,
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                            onApplyPreset = viewModel::applyPreset,
                            onStartZoomChange = viewModel::updateStartZoom,
                            onEndZoomChange = viewModel::updateEndZoom,
                            onDurationChange = viewModel::updateDuration,
                            onCurveChange = viewModel::updateCurve,
                            onBpmPulseChange = viewModel::updateBpmPulse,
                            onToggleCrosshairHud = viewModel::toggleCrosshairHud,
                            onGradeChange = viewModel::updateFilmGrade,
                            onGrainChange = viewModel::updateGrain,
                            onVignetteChange = viewModel::updateVignette,
                            onCaptionChange = viewModel::updateCaption,
                            onTransitionChange = viewModel::updateTransition,
                            onTransitionDurationChange = viewModel::updateTransitionDuration,
                            modifier = Modifier.widthIn(max = 600.dp),
                        )
                    }
                }
            }
        }

        ExportProgressDialog(
            exportState = state.exportState,
            onShareVideo = { uri -> shareMp4ToSocials(context, uri) },
            onDismiss = viewModel::dismissExport,
        )
    }
}

@Composable
private fun StudioTopBar(
    showSafeZone: Boolean,
    onToggleSafeZone: () -> Unit,
    onPickNewMedia: () -> Unit,
    onExportClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(CinemaVermilion),
            )
            Text(
                text = "BLOW•UP",
                style = MaterialTheme.typography.titleLarge,
                color = SilverHalide,
                letterSpacing = 1.sp,
            )
            Surface(
                color = DarkroomElevated,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.border(1.dp, HairlineBorder, RoundedCornerShape(6.dp)),
            ) {
                Text(
                    text = "9:16",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Action cluster
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onToggleSafeZone,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(
                        if (showSafeZone) TikTokCyan.copy(alpha = 0.18f) else DarkroomElevated
                    )
                    .testTag("safe_zone_toggle"),
            ) {
                Icon(
                    imageVector = Icons.Default.Smartphone,
                    contentDescription = "Afficher la zone sûre TikTok",
                    tint = if (showSafeZone) TikTokCyan else SilverMuted,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(DarkroomElevated)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                    .clickable(onClick = onPickNewMedia)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
                    .testTag("import_media_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Importer des photos",
                    tint = SilverHalide,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Médias",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = SilverHalide,
                )
            }

            Button(
                onClick = onExportClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CinemaVermilion,
                    contentColor = SilverHalide,
                ),
                shape = RoundedCornerShape(20.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 12.dp,
                    vertical = 8.dp,
                ),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("export_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.FileUpload,
                    contentDescription = "Exporter en MP4",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Exporter",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun shareMp4ToSocials(context: Context, videoUri: Uri) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, videoUri)
        putExtra(Intent.EXTRA_TEXT, "Créé avec BlowUp Studio #blowup #tiktok")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, "Partager votre vidéo 9:16")
    )
}
