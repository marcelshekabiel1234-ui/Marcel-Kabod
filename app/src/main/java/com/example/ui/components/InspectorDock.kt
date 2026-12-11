package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlowUpPreset
import com.example.model.BlowUpSlide
import com.example.model.FilmGrade
import com.example.model.InspectorTab
import com.example.model.TransitionStyle
import com.example.model.ZoomCurve
import com.example.ui.theme.CinemaVermilion
import com.example.ui.theme.CinemaVermilionSoft
import com.example.ui.theme.DarkroomContainerHigh
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SilverHalide
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TungstenGold
import java.util.Locale

@Composable
fun InspectorDock(
    slide: BlowUpSlide?,
    activeTab: InspectorTab,
    onSelectTab: (InspectorTab) -> Unit,
    onApplyPreset: (BlowUpPreset) -> Unit,
    onStartZoomChange: (Float) -> Unit,
    onEndZoomChange: (Float) -> Unit,
    onDurationChange: (Float) -> Unit,
    onCurveChange: (ZoomCurve) -> Unit,
    onBpmPulseChange: (Int) -> Unit,
    onToggleCrosshairHud: () -> Unit,
    onGradeChange: (FilmGrade) -> Unit,
    onGrainChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onCaptionChange: (String) -> Unit,
    onTransitionChange: (TransitionStyle) -> Unit,
    onTransitionDurationChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = DarkroomSurface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = HairlineBorder,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            if (slide != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .padding(top = 10.dp),
                ) {
                    when (activeTab) {
                        InspectorTab.PRESETS -> PresetsPanel(
                            selectedPreset = slide.preset,
                            onApplyPreset = onApplyPreset,
                        )
                        InspectorTab.OPTICS -> OpticsPanel(
                            slide = slide,
                            onStartZoomChange = onStartZoomChange,
                            onEndZoomChange = onEndZoomChange,
                            onDurationChange = onDurationChange,
                            onCurveChange = onCurveChange,
                            onBpmPulseChange = onBpmPulseChange,
                            onToggleCrosshairHud = onToggleCrosshairHud,
                        )
                        InspectorTab.FILM -> FilmPanel(
                            slide = slide,
                            onGradeChange = onGradeChange,
                            onGrainChange = onGrainChange,
                            onVignetteChange = onVignetteChange,
                            onCaptionChange = onCaptionChange,
                        )
                        InspectorTab.TRANSITIONS -> TransitionsPanel(
                            slide = slide,
                            onTransitionChange = onTransitionChange,
                            onTransitionDurationChange = onTransitionDurationChange,
                        )
                    }
                }
            }

            // Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkroomElevated)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                InspectorTabItem(
                    label = "Effets",
                    icon = Icons.Default.AutoAwesome,
                    selected = activeTab == InspectorTab.PRESETS,
                    onClick = { onSelectTab(InspectorTab.PRESETS) },
                    tag = "tab_presets",
                )
                InspectorTabItem(
                    label = "Optique",
                    icon = Icons.Default.CenterFocusStrong,
                    selected = activeTab == InspectorTab.OPTICS,
                    onClick = { onSelectTab(InspectorTab.OPTICS) },
                    tag = "tab_optics",
                )
                InspectorTabItem(
                    label = "35mm",
                    icon = Icons.Default.MovieFilter,
                    selected = activeTab == InspectorTab.FILM,
                    onClick = { onSelectTab(InspectorTab.FILM) },
                    tag = "tab_film",
                )
                InspectorTabItem(
                    label = "Coupes",
                    icon = Icons.Default.SwapHoriz,
                    selected = activeTab == InspectorTab.TRANSITIONS,
                    onClick = { onSelectTab(InspectorTab.TRANSITIONS) },
                    tag = "tab_transitions",
                )
            }
        }
    }
}

@Composable
private fun InspectorTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val bg = if (selected) CinemaVermilionSoft else Color.Transparent
    val fg = if (selected) CinemaVermilion else SilverMuted

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (selected) SilverHalide else SilverMuted,
        )
    }
}

@Composable
private fun PresetsPanel(
    selectedPreset: BlowUpPreset,
    onApplyPreset: (BlowUpPreset) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "CHORÉGRAPHIES BLOW UP • TOUCHEZ LA VIDÉO POUR CIBLER",
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(BlowUpPreset.entries) { preset ->
                val isSelected = preset == selectedPreset
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .height(126.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) DarkroomContainerHigh else DarkroomElevated)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) CinemaVermilion else HairlineBorder,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onApplyPreset(preset) }
                        .padding(12.dp)
                        .testTag("preset_${preset.name.lowercase()}"),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when (preset.grade) {
                                        FilmGrade.SILVER_66 -> SilverHalide
                                        FilmGrade.NEON_NOIR -> TikTokCyan
                                        FilmGrade.DARKROOM_RED -> CinemaVermilion
                                        FilmGrade.KODAK_WARM -> TungstenGold
                                        FilmGrade.ORIGINAL -> SilverMuted
                                    }
                                ),
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1fx→%.1fx",
                                preset.startZoom,
                                preset.endZoom,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenGold,
                        )
                    }

                    Column {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = SilverHalide,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = SilverMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = preset.transition.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) CinemaVermilion else SilverMuted,
                        )
                        if (preset.bpmPulse > 0) {
                            Text(
                                text = "• ${preset.bpmPulse} BPM",
                                style = MaterialTheme.typography.labelSmall,
                                color = TikTokCyan,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpticsPanel(
    slide: BlowUpSlide,
    onStartZoomChange: (Float) -> Unit,
    onEndZoomChange: (Float) -> Unit,
    onDurationChange: (Float) -> Unit,
    onCurveChange: (ZoomCurve) -> Unit,
    onBpmPulseChange: (Int) -> Unit,
    onToggleCrosshairHud: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LabeledSlider(
            label = "Zoom final",
            valueText = String.format(Locale.US, "%.2fx", slide.endZoom),
            value = slide.endZoom,
            range = 1.2f..6.0f,
            onValueChange = onEndZoomChange,
            tag = "slider_end_zoom",
        )
        LabeledSlider(
            label = "Zoom départ",
            valueText = String.format(Locale.US, "%.2fx", slide.startZoom),
            value = slide.startZoom,
            range = 1.0f..2.2f,
            onValueChange = onStartZoomChange,
            tag = "slider_start_zoom",
        )
        LabeledSlider(
            label = "Durée du plan",
            valueText = String.format(Locale.US, "%.1fs", slide.durationSec),
            value = slide.durationSec,
            range = 1.5f..8.0f,
            onValueChange = onDurationChange,
            tag = "slider_duration",
        )

        Text(
            text = "COURBE D'ACCÉLÉRATION",
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ZoomCurve.entries) { curve ->
                val selected = slide.curve == curve
                FilterChip(
                    selected = selected,
                    onClick = { onCurveChange(curve) },
                    label = { Text(curve.shortLabel, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaVermilionSoft,
                        selectedLabelColor = SilverHalide,
                        containerColor = DarkroomElevated,
                        labelColor = SilverMuted,
                    ),
                )
            }
        }

        Text(
            text = "PULSE RYTHMIQUE (BPM TIKTOK)",
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(0, 96, 116, 128, 140)) { bpm ->
                val selected = slide.bpmPulse == bpm
                FilterChip(
                    selected = selected,
                    onClick = { onBpmPulseChange(bpm) },
                    label = {
                        Text(
                            text = if (bpm == 0) "Off" else "$bpm BPM",
                            fontSize = 12.sp,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TikTokCyan.copy(alpha = 0.22f),
                        selectedLabelColor = TikTokCyan,
                        containerColor = DarkroomElevated,
                        labelColor = SilverMuted,
                    ),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = null,
                    tint = TungstenGold,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Incruster le viseur Blow Up",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverHalide,
                )
            }
            Switch(
                checked = slide.showCrosshairHud,
                onCheckedChange = { onToggleCrosshairHud() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SilverHalide,
                    checkedTrackColor = CinemaVermilion,
                ),
            )
        }
    }
}

@Composable
private fun FilmPanel(
    slide: BlowUpSlide,
    onGradeChange: (FilmGrade) -> Unit,
    onGrainChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onCaptionChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "ÉMULSION & COLORIMÉTRIE",
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(FilmGrade.entries) { grade ->
                FilterChip(
                    selected = slide.filmGrade == grade,
                    onClick = { onGradeChange(grade) },
                    label = { Text(grade.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaVermilionSoft,
                        selectedLabelColor = SilverHalide,
                        containerColor = DarkroomElevated,
                        labelColor = SilverMuted,
                    ),
                )
            }
        }

        LabeledSlider(
            label = "Grain 35mm",
            valueText = "${(slide.grainIntensity * 100).toInt()}%",
            value = slide.grainIntensity,
            range = 0f..1f,
            onValueChange = onGrainChange,
            tag = "slider_grain",
        )
        LabeledSlider(
            label = "Vignettage optique",
            valueText = "${(slide.vignetteIntensity * 100).toInt()}%",
            value = slide.vignetteIntensity,
            range = 0f..1f,
            onValueChange = onVignetteChange,
            tag = "slider_vignette",
        )

        OutlinedTextField(
            value = slide.captionText,
            onValueChange = onCaptionChange,
            label = { Text("Sous-titre ciné TikTok (optionnel)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag("caption_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CinemaVermilion,
                unfocusedBorderColor = HairlineBorder,
                focusedTextColor = SilverHalide,
                unfocusedTextColor = SilverHalide,
                focusedLabelColor = TungstenGold,
                unfocusedLabelColor = SilverMuted,
            ),
        )
    }
}

@Composable
private fun TransitionsPanel(
    slide: BlowUpSlide,
    onTransitionChange: (TransitionStyle) -> Unit,
    onTransitionDurationChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "TRANSITION VERS LE PLAN SUIVANT",
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TransitionStyle.entries) { style ->
                val selected = slide.transition == style
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CinemaVermilionSoft else DarkroomElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) CinemaVermilion else HairlineBorder,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onTransitionChange(style) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) SilverHalide else SilverMuted,
                    )
                }
            }
        }

        LabeledSlider(
            label = "Durée de coupe",
            valueText = String.format(Locale.US, "%.2fs", slide.transitionDurationSec),
            value = slide.transitionDurationSec,
            range = 0.2f..0.9f,
            onValueChange = onTransitionDurationChange,
            tag = "slider_transition_duration",
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = SilverHalide,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = TungstenGold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag(tag),
            colors = SliderDefaults.colors(
                thumbColor = CinemaVermilion,
                activeTrackColor = CinemaVermilion,
                inactiveTrackColor = HairlineBorder,
            ),
        )
    }
}
