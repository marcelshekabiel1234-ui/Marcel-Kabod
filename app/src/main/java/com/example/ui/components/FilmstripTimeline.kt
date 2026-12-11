package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LensBlur
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.BlowUpSlide
import com.example.model.MediaSource
import com.example.model.TransitionStyle
import com.example.ui.theme.CinemaVermilion
import com.example.ui.theme.DarkroomContainerHigh
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverHalide
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.TungstenGold
import java.util.Locale

@Composable
fun TimelineScrubberRow(
    currentTimeSec: Float,
    totalDurationSec: Float,
    onScrubTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = formatTimecode(currentTimeSec),
            style = MaterialTheme.typography.labelMedium,
            color = SilverHalide,
        )
        Slider(
            value = currentTimeSec.coerceIn(0f, totalDurationSec.coerceAtLeast(0.1f)),
            onValueChange = onScrubTo,
            valueRange = 0f..totalDurationSec.coerceAtLeast(0.1f),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .testTag("timeline_scrubber"),
            colors = SliderDefaults.colors(
                thumbColor = CinemaVermilion,
                activeTrackColor = CinemaVermilion,
                inactiveTrackColor = HairlineBorder,
            ),
        )
        Text(
            text = formatTimecode(totalDurationSec),
            style = MaterialTheme.typography.labelMedium,
            color = SilverMuted,
        )
    }
}

@Composable
fun FilmstripTimeline(
    slides: List<BlowUpSlide>,
    selectedIndex: Int,
    onSelectSlide: (Int) -> Unit,
    onCycleTransition: (Int) -> Unit,
    onDuplicateSlide: () -> Unit,
    onDeleteSlide: (Int) -> Unit,
    onAddMediaClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PELLICULE • ${slides.size} PLANS",
                style = MaterialTheme.typography.labelSmall,
                color = SilverMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = DarkroomElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDuplicateSlide)
                        .testTag("duplicate_slide_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Dupliquer le plan",
                            tint = SilverMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Dupliquer",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMuted,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(slides, key = { _, slide -> slide.id }) { index, slide ->
                val isSelected = index == selectedIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SlideThumbnailCard(
                        index = index,
                        slide = slide,
                        isSelected = isSelected,
                        canDelete = slides.size > 1,
                        onSelect = { onSelectSlide(index) },
                        onDelete = { onDeleteSlide(index) },
                    )

                    if (slides.size > 1) {
                        TransitionConnectorChip(
                            style = slide.transition,
                            onClick = { onCycleTransition(index) },
                            tag = "transition_connector_$index",
                        )
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DarkroomElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onAddMediaClick)
                        .testTag("add_slide_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Ajouter une photo",
                            tint = TungstenGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideThumbnailCard(
    index: Int,
    slide: BlowUpSlide,
    isSelected: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = if (isSelected) CinemaVermilion else HairlineBorder
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Box(
        modifier = Modifier
            .width(58.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onSelect)
            .testTag("slide_thumb_$index"),
    ) {
        when (val src = slide.source) {
            is MediaSource.BuiltIn -> {
                Image(
                    painter = painterResource(id = src.resId),
                    contentDescription = src.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            is MediaSource.Gallery -> {
                AsyncImage(
                    model = src.uri,
                    contentDescription = src.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Bottom gradient scrim for duration
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xAA09090D))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(
                text = String.format(Locale.US, "%.1fs", slide.durationSec),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = SilverHalide,
            )
        }

        // Top-left slide number
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(3.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (isSelected) CinemaVermilion else Color(0xB309090D))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
            Text(
                text = "${index + 1}",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = SilverHalide,
            )
        }

        if (isSelected && canDelete) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ObsidianBg.copy(alpha = 0.85f))
                    .clickable(onClick = onDelete)
                    .testTag("delete_slide_$index"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Supprimer le plan",
                    tint = SilverHalide,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
private fun TransitionConnectorChip(
    style: TransitionStyle,
    onClick: () -> Unit,
    tag: String,
) {
    val icon = when (style) {
        TransitionStyle.WHIP_ZOOM -> Icons.Default.Bolt
        TransitionStyle.FILM_FLASH -> Icons.Default.FlashOn
        TransitionStyle.DISSOLVE -> Icons.Default.LensBlur
        TransitionStyle.IRIS_APERTURE -> Icons.Default.AutoAwesomeMotion
        TransitionStyle.SHUTTER_CUT -> Icons.Default.ShutterSpeed
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkroomContainerHigh)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Transition ${style.label}",
            tint = TungstenGold,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = style.shortLabel,
            fontSize = 8.sp,
            color = SilverMuted,
        )
    }
}

fun formatTimecode(seconds: Float): String {
    val clamped = seconds.coerceAtLeast(0f)
    val mins = (clamped / 60f).toInt()
    val secs = clamped % 60f
    return String.format(Locale.US, "%02d:%04.1f", mins, secs)
}
