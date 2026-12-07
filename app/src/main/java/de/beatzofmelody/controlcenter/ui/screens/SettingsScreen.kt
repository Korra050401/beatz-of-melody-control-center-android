package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun SettingsScreen(
    state: ControlCenterUiState,
    onSaveMaintenance: (enabled: Boolean, message: String) -> Unit
) {
    val data = state.settingsData
    var maintenanceEnabled by remember(data?.maintenance?.enabled) {
        mutableStateOf(data?.maintenance?.enabled ?: false)
    }
    var maintenanceMessage by remember(data?.maintenance?.message) {
        mutableStateOf(data?.maintenance?.message ?: "Wir sind gleich wieder für dich da.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CcPageIntro(
            eyebrow = "SYSTEM",
            title = "Einstellungen",
            subtitle = "Grundlegende Einstellungen für das Control Center und den Wartungsmodus."
        )

        if (!state.settingsError.isNullOrBlank()) {
            CcNoticeBanner(text = state.settingsError, isError = true)
        }

        if (state.settingsLoading && data == null) {
            CcLoadingBox("Einstellungen werden geladen …")
            return@Column
        }

        if (data != null) {
            if (data.isSuperAdmin) {
                CcGlassCard(
                    borderColor = if (maintenanceEnabled) BomColors.AmberWarn.copy(alpha = 0.6f) else BomColors.BorderGlow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ÖFFENTLICHE WEBSITE", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                            Text("Wartungsmodus", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                            Text(
                                "Steuere, ob Besucher die Homepage oder die Wartungsseite sehen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BomColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CcTag(
                            text = if (data.maintenance.enabled) "Aktiv" else "Deaktiviert",
                            accent = if (data.maintenance.enabled) BomColors.AmberWarn else BomColors.LiveMint
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wartungsmodus aktivieren", style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary)
                            Text(
                                "Besucher sehen die Wartungsseite statt Homepage, Bewerbung und Chat. Impressum & Datenschutz bleiben erreichbar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BomColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = maintenanceEnabled,
                            onCheckedChange = { maintenanceEnabled = it },
                            enabled = !state.actionBusy
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    CcTextField(
                        value = maintenanceMessage,
                        onValueChange = { if (it.length <= 500) maintenanceMessage = it },
                        label = "Nachricht für Besucher",
                        singleLine = false,
                        minLines = 3,
                        supportingText = "${maintenanceMessage.length} / 500 Zeichen"
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Der Super-Administrator kann die Website trotz aktivem Wartungsmodus normal aufrufen. Der Radio-Livestream läuft unabhängig weiter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextMuted
                    )

                    if (!data.maintenance.updatedAt.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Zuletzt geändert: ${data.maintenance.updatedAt}" +
                                (data.maintenance.updatedBy?.let { " von $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = BomColors.TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    CcPrimaryButton(
                        text = if (state.actionBusy) "Speichert …" else "Wartungseinstellungen speichern",
                        icon = Icons.Default.Save,
                        enabled = !state.actionBusy,
                        onClick = { onSaveMaintenance(maintenanceEnabled, maintenanceMessage.trim()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Security Overview Card
            CcGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = BomColors.NeonCyan, modifier = Modifier.size(20.dp))
                    Text("Kontosicherheit", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Das Control Center verwendet einen eigenen, geschützten Login mit Rate-Limiting und CSRF-Prüfung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                data.securityInfo.forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = BomColors.Border, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.label, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                        CcTag(item.value, BomColors.LiveMint)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
