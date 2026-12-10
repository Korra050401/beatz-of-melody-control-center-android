package de.beatzofmelody.controlcenter.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.ui.theme.BomColors

@Composable
fun UpdateDialog() {
    val state by AppUpdater.state.collectAsState()
    val context = LocalContext.current

    when (val s = state) {
        UpdateUiState.Idle -> Unit

        UpdateUiState.Checking -> {
            AlertDialog(
                onDismissRequest = { AppUpdater.dismiss() },
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = { Text("Suche nach Updates …") },
                text = {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = BomColors.NeonCyan
                    )
                },
                confirmButton = {
                    TextButton(onClick = { AppUpdater.dismiss() }) {
                        Text("Abbrechen", color = BomColors.TextSecondary)
                    }
                }
            )
        }

        is UpdateUiState.UpToDate -> {
            AlertDialog(
                onDismissRequest = { AppUpdater.dismiss() },
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = { Text("App ist aktuell") },
                text = { Text("Du nutzt bereits die neueste Version (v${s.currentVersion}).") },
                confirmButton = {
                    TextButton(onClick = { AppUpdater.dismiss() }) {
                        Text("OK", color = BomColors.NeonCyan)
                    }
                }
            )
        }

        is UpdateUiState.Available -> {
            AlertDialog(
                onDismissRequest = { AppUpdater.dismiss(s.info.latestVersion) },
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = {
                    Text(
                        text = "Update verfügbar: v${s.info.latestVersion}",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Installierte Version: v${s.info.currentVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BomColors.NeonCyan
                        )
                        if (s.info.releaseNotes.isNotBlank()) {
                            Text(
                                text = s.info.releaseNotes,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "Eine neue Version der Control Center App steht auf GitHub zum Download bereit.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { AppUpdater.openDownloadInBrowser(context, s.info) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BomColors.ElectricViolet,
                            contentColor = BomColors.BackgroundDeep
                        )
                    ) {
                        Text("Herunterladen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismiss(s.info.latestVersion) }) {
                        Text("Später", color = BomColors.TextSecondary)
                    }
                }
            )
        }

        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = { AppUpdater.dismiss() },
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = { Text("Update-Fehler") },
                text = { Text(s.message) },
                confirmButton = {
                    TextButton(onClick = { AppUpdater.dismiss() }) {
                        Text("OK", color = BomColors.NeonCyan)
                    }
                }
            )
        }
    }
}
