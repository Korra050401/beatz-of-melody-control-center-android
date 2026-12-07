package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun AuditLogScreen(
    state: ControlCenterUiState,
    onSearch: (String) -> Unit
) {
    var query by remember(state.auditQuery) { mutableStateOf(state.auditQuery) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "SICHERHEIT & NACHVOLLZIEHBARKEIT",
            title = "Audit-Log",
            subtitle = "Protokoll der sicherheitsrelevanten Aktivitäten im Control Center (letzte 500 Einträge).",
            trailing = { CcTag("${state.auditEntries.size} Einträge", BomColors.MagentaPink) }
        )

        CcGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CcTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Suche (Benutzer, Ereignis, Beschreibung, IP)",
                    modifier = Modifier.weight(1f)
                )
                CcPrimaryButton(
                    text = "",
                    icon = Icons.Default.Search,
                    onClick = { onSearch(query.trim()) }
                )
            }
        }

        if (!state.auditError.isNullOrBlank()) {
            CcNoticeBanner(text = state.auditError, isError = true)
        }

        if (state.auditLoading && state.auditEntries.isEmpty()) {
            CcLoadingBox("Audit-Log wird geladen …")
            return@Column
        }

        if (state.auditEntries.isEmpty()) {
            CcEmptyState(
                icon = Icons.AutoMirrored.Filled.ListAlt,
                title = "Keine Einträge gefunden",
                subtitle = if (state.auditQuery.isNotBlank()) "Passe den Suchbegriff an." else "Noch keine Aktivitäten protokolliert."
            )
        } else {
            state.auditEntries.forEach { entry ->
                CcGlassCard(borderColor = BomColors.Border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.actorName, style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary)
                            Text(entry.createdAt, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CcTag(entry.eventKey, BomColors.ElectricViolet)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    val metaParts = buildList {
                        if (!entry.targetType.isNullOrBlank()) {
                            add(entry.targetType + (entry.targetId?.let { " #$it" } ?: ""))
                        }
                        if (!entry.ipAddress.isNullOrBlank()) {
                            add("IP: ${entry.ipAddress}")
                        }
                    }
                    if (metaParts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            metaParts.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = BomColors.TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
