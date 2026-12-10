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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun UpdateDialog() {
    val state by AppUpdater.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
                                text = "Eine neue Version der Control Center App steht zum Download bereit.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch { AppUpdater.downloadAndInstall(context, s.info) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BomColors.ElectricViolet,
                            contentColor = BomColors.BackgroundDeep
                        )
                    ) {
                        Text("Jetzt aktualisieren")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismiss(s.info.latestVersion) }) {
                        Text("Später", color = BomColors.TextSecondary)
                    }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = { Text("Lade v${s.info.latestVersion} …") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val pct = s.progress
                        if (pct != null) {
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier.fillMaxWidth(),
                                color = BomColors.NeonCyan
                            )
                            Text("${(pct * 100f).roundToInt()} %")
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = BomColors.NeonCyan
                            )
                            Text("Download läuft …")
                        }
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = { AppUpdater.dismiss() },
                containerColor = BomColors.SurfacePanel,
                titleContentColor = BomColors.TextPrimary,
                textContentColor = BomColors.TextSecondary,
                title = {
                    Text(
                        if (s.needsPermission) "Installations-Berechtigung erforderlich"
                        else "Update bereit"
                    )
                },
                text = {
                    Text(
                        if (s.needsPermission) {
                            "Bitte erlaube Android einmalig, App-Updates aus dem Control Center zu installieren. Tippe danach auf „Jetzt installieren“."
                        } else {
                            "Das Update v${s.info.latestVersion} wurde heruntergeladen."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (s.needsPermission && !context.packageManager.canRequestPackageInstalls()) {
                                AppUpdater.openInstallPermissionSettings(context)
                            } else {
                                AppUpdater.launchInstaller(context, s.info, s.apkFile)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BomColors.ElectricViolet,
                            contentColor = BomColors.BackgroundDeep
                        )
                    ) {
                        Text(
                            if (s.needsPermission && !context.packageManager.canRequestPackageInstalls()) {
                                "Berechtigung öffnen"
                            } else {
                                "Jetzt installieren"
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismiss() }) {
                        Text("Schließen", color = BomColors.TextSecondary)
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
                    if (s.info != null) {
                        Button(
                            onClick = {
                                scope.launch { AppUpdater.downloadAndInstall(context, s.info) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BomColors.ElectricViolet,
                                contentColor = BomColors.BackgroundDeep
                            )
                        ) {
                            Text("Erneut versuchen")
                        }
                    } else {
                        TextButton(onClick = { AppUpdater.dismiss() }) {
                            Text("OK", color = BomColors.NeonCyan)
                        }
                    }
                },
                dismissButton = {
                    if (s.info != null) {
                        TextButton(onClick = { AppUpdater.dismiss() }) {
                            Text("Abbrechen", color = BomColors.TextSecondary)
                        }
                    }
                }
            )
        }
    }
}
