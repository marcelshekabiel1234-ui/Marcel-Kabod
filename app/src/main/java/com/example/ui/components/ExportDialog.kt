package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.ExportState
import com.example.ui.theme.CinemaVermilion
import com.example.ui.theme.CinemaVermilionSoft
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SilverHalide
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.TungstenGold

@Composable
fun ExportProgressDialog(
    exportState: ExportState,
    onShareVideo: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    if (exportState is ExportState.Idle) return

    Dialog(onDismissRequest = {
        if (exportState !is ExportState.Exporting) onDismiss()
    }) {
        Surface(
            color = DarkroomSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (exportState) {
                    is ExportState.Exporting -> {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(CinemaVermilionSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieCreation,
                                contentDescription = null,
                                tint = CinemaVermilion,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "Exportation 9:16 TikTok",
                            style = MaterialTheme.typography.titleLarge,
                            color = SilverHalide,
                        )
                        Text(
                            text = exportState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMuted,
                        )
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CinemaVermilion,
                            trackColor = DarkroomElevated,
                        )
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Annuler", color = SilverMuted)
                        }
                    }

                    is ExportState.Success -> {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(EmeraldSuccess.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Vidéo 9:16 prête !",
                            style = MaterialTheme.typography.titleLarge,
                            color = SilverHalide,
                        )
                        Text(
                            text = if (exportState.savedToGallery) {
                                "MP4 HD (720×1280 • 30 fps) enregistré dans Movies/BlowUp."
                            } else {
                                "MP4 HD (720×1280 • 30 fps) généré et prêt à partager."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMuted,
                        )
                        Button(
                            onClick = { onShareVideo(exportState.shareUri) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CinemaVermilion,
                                contentColor = SilverHalide,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_tiktok_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Partager sur TikTok / Réseaux")
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("Continuer le montage", color = TungstenGold)
                        }
                    }

                    is ExportState.Error -> {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(CinemaVermilionSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = CinemaVermilion,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "Erreur d'exportation",
                            style = MaterialTheme.typography.titleMedium,
                            color = SilverHalide,
                        )
                        Text(
                            text = exportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Fermer", color = SilverHalide)
                            }
                        }
                    }

                    ExportState.Idle -> Unit
                }
            }
        }
    }
}
