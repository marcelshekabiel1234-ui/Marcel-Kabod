package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BlowUpCanvasRenderer
import com.example.engine.FrameRenderState
import com.example.model.MediaSource
import com.example.ui.theme.CinemaVermilion
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SilverHalide
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import com.example.ui.theme.TungstenGold
import java.util.Locale

@Composable
fun BlowUpPreviewCanvas(
    frameState: FrameRenderState?,
    bitmapLookup: (MediaSource) -> Bitmap?,
    bitmapVersion: Int,
    isPlaying: Boolean,
    showTikTokSafeZone: Boolean,
    onTogglePlayPause: () -> Unit,
    onUpdateFocusTarget: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { BlowUpCanvasRenderer() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var isDraggingTarget by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(18.dp))
            .background(DarkroomSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .onSizeChanged { canvasSize = it },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("preview_canvas")
                .pointerInput(frameState?.primaryLayer?.slide?.id, canvasSize) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (frameState != null && canvasSize.width > 0 && canvasSize.height > 0) {
                                mapTapToFocus(
                                    offset = offset,
                                    canvasSize = canvasSize,
                                    frameState = frameState,
                                    renderer = renderer,
                                    bitmapLookup = bitmapLookup,
                                )?.let { (fx, fy) ->
                                    onUpdateFocusTarget(fx, fy)
                                }
                            }
                        },
                        onDoubleTap = {
                            onTogglePlayPause()
                        },
                    )
                }
                .pointerInput(frameState?.primaryLayer?.slide?.id, canvasSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDraggingTarget = true
                            if (frameState != null && canvasSize.width > 0 && canvasSize.height > 0) {
                                mapTapToFocus(
                                    offset = offset,
                                    canvasSize = canvasSize,
                                    frameState = frameState,
                                    renderer = renderer,
                                    bitmapLookup = bitmapLookup,
                                )?.let { (fx, fy) ->
                                    onUpdateFocusTarget(fx, fy)
                                }
                            }
                        },
                        onDragEnd = { isDraggingTarget = false },
                        onDragCancel = { isDraggingTarget = false },
                        onDrag = { change, _ ->
                            change.consume()
                            if (frameState != null && canvasSize.width > 0 && canvasSize.height > 0) {
                                mapTapToFocus(
                                    offset = change.position,
                                    canvasSize = canvasSize,
                                    frameState = frameState,
                                    renderer = renderer,
                                    bitmapLookup = bitmapLookup,
                                )?.let { (fx, fy) ->
                                    onUpdateFocusTarget(fx, fy)
                                }
                            }
                        },
                    )
                },
        ) {
            // Observe bitmapVersion so canvas redraws once async images finish decoding
            @Suppress("UNUSED_EXPRESSION")
            bitmapVersion

            if (frameState != null) {
                drawIntoCanvas { canvas ->
                    renderer.renderFrame(
                        canvas = canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        state = frameState,
                        bitmapLookup = bitmapLookup,
                        includeTargetLoupeForEditing = true,
                    )
                }
            }
        }

        // Optional TikTok Safe-Zone UI Overlay
        AnimatedVisibility(
            visible = showTikTokSafeZone,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            TikTokSafeZoneOverlay(modifier = Modifier.fillMaxSize())
        }

        // Top-right live zoom factor & BPM indicator
        if (frameState != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (frameState.primaryLayer.slide.bpmPulse > 0) {
                    Surface(
                        color = Color(0xB309090D),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "${frameState.primaryLayer.slide.bpmPulse} BPM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TikTokCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    color = Color(0xB309090D),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2fx", frameState.activeZoom),
                        style = MaterialTheme.typography.labelSmall,
                        color = TungstenGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
        }

        // Interactive targeting feedback pill while dragging or at bottom-left hint
        if (isDraggingTarget && frameState != null) {
            val s = frameState.primaryLayer.slide
            Surface(
                color = CinemaVermilion.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = null,
                        tint = SilverHalide,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "CIBLE %.0f%% • %.0f%%",
                            s.focusX * 100f,
                            s.focusY * 100f,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverHalide,
                    )
                }
            }
        }

        // Play / Pause floating pill at bottom-right (accessible 48dp target)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xB809090D))
                .border(1.dp, HairlineBorder, CircleShape)
                .clickable(onClick = onTogglePlayPause)
                .testTag("play_pause_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Mettre en pause" else "Lire",
                tint = SilverHalide,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

private fun mapTapToFocus(
    offset: Offset,
    canvasSize: IntSize,
    frameState: FrameRenderState,
    renderer: BlowUpCanvasRenderer,
    bitmapLookup: (MediaSource) -> Bitmap?,
): Pair<Float, Float>? {
    val bmp = bitmapLookup(frameState.primaryLayer.slide.source) ?: return null
    val placement = renderer.computeLayerPlacement(
        bitmapWidth = bmp.width,
        bitmapHeight = bmp.height,
        canvasWidth = canvasSize.width.toFloat(),
        canvasHeight = canvasSize.height.toFloat(),
        layer = frameState.primaryLayer,
    )
    if (placement.drawnWidth <= 0f || placement.drawnHeight <= 0f) return null
    val fx = ((offset.x - placement.left) / placement.drawnWidth).coerceIn(0.05f, 0.95f)
    val fy = ((offset.y - placement.top) / placement.drawnHeight).coerceIn(0.05f, 0.95f)
    return fx to fy
}

@Composable
private fun TikTokSafeZoneOverlay(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        // Dashed safe-area rectangle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            drawRoundRect(
                color = TikTokCyan.copy(alpha = 0.45f),
                topLeft = Offset(size.width * 0.04f, size.height * 0.11f),
                size = Size(size.width * 0.77f, size.height * 0.69f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2f, pathEffect = dash),
            )
        }

        // Mock TikTok Top Header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Suivis",
                color = SilverHalide.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Pour toi",
                color = SilverHalide.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // Mock TikTok Right Action Stack
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(TikTokPink.copy(alpha = 0.45f))
                    .border(1.dp, SilverHalide.copy(alpha = 0.6f), CircleShape),
            )
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = SilverHalide.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                tint = SilverHalide.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp),
            )
            Icon(
                imageVector = Icons.Default.Bookmark,
                contentDescription = null,
                tint = SilverHalide.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp),
            )
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = SilverHalide.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp),
            )
        }

        // Mock TikTok Bottom Caption Zone
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.75f)
                .padding(start = 12.dp, bottom = 14.dp),
        ) {
            Text(
                text = "@blowup_studio",
                color = SilverHalide.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "#blowup #zoom #cinema35mm",
                color = SilverMuted.copy(alpha = 0.65f),
                fontSize = 10.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = SilverHalide.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Son original - Zone sûre TikTok",
                    color = TikTokCyan.copy(alpha = 0.8f),
                    fontSize = 9.sp,
                )
            }
        }
    }
}
