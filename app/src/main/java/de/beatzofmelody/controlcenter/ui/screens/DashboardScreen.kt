package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.CcDestination
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    state: ControlCenterUiState,
    onNavigate: (CcDestination) -> Unit,
    onRefreshListeners: () -> Unit
) {
    val numberFmt = NumberFormat.getIntegerInstance(Locale.GERMANY)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcome Panel
        CcGlassCard(borderColor = BomColors.BorderGlow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BEATZ OF MELODY",
                        style = MaterialTheme.typography.labelSmall,
                        color = BomColors.NeonCyan,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Willkommen im Control Center",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BomColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Verwalte deinen Webradio-Auftritt zentral an einem Ort.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BomColors.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CcTag(text = "● System bereit", accent = BomColors.LiveMint)
            }
        }

        // Live Listener Count Card (15s auto-refresh)
        val listenerAccent = if (state.listenerCountAvailable == false) BomColors.CoralError else BomColors.NeonCyan
        CcGlassCard(
            borderColor = listenerAccent.copy(alpha = 0.45f),
            onClick = onRefreshListeners
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(listenerAccent.copy(alpha = 0.16f))
                        .border(1.dp, listenerAccent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Headphones, contentDescription = null, tint = listenerAccent, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aktuelle Zuhörer", style = MaterialTheme.typography.labelSmall, color = BomColors.TextSecondary)
                    Text(
                        text = when (state.listenerCountAvailable) {
                            true -> numberFmt.format(state.listenerCount)
                            false -> "–"
                            null -> "Wird geladen …"
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BomColors.TextPrimary
                    )
                    Text(state.listenerCountUpdated, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                }
                IconButton(onClick = onRefreshListeners) {
                    Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren", tint = listenerAccent)
                }
            }
        }

        if (!state.dashboardError.isNullOrBlank()) {
            CcNoticeBanner(text = state.dashboardError, isError = true)
        }

        if (state.user?.accountType != "admin" && !state.hasControlCenterModule) {
            CcGlassCard {
                Text(
                    "Für dein Teamkonto sind noch keine Control-Center-Bereiche freigegeben.",
                    style = MaterialTheme.typography.titleMedium,
                    color = BomColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Bitte wende dich an einen Administrator oder Radio-Inhaber, damit die passenden Rollenrechte gesetzt werden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BomColors.TextSecondary
                )
            }
        }

        // Application Stats Overview (exact 1:1 with public/admin/index.php)
        val appStats = state.applicationStats
        if (state.hasPermission("applications.manage") && appStats != null) {
            CcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PERSONAL", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                        Text("Bewerbungsübersicht", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                        Text("Aktueller Stand aller Moderatorbewerbungen", style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                    }
                    CcSecondaryButton(
                        text = "Öffnen",
                        onClick = { onNavigate(CcDestination.APPLICATIONS) }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                val kpis = buildList {
                    add(KpiItem("Gesamt", appStats.total, "Alle Bewerbungen", Icons.AutoMirrored.Filled.Assignment, BomColors.ElectricViolet))
                    add(KpiItem("Neu", appStats.newCount, "Neue Eingänge", Icons.Default.MarkEmailUnread, BomColors.InfoBlue))
                    add(KpiItem("In Prüfung", appStats.reviewing, "Werden bearbeitet", Icons.Default.HourglassTop, BomColors.NeonCyan))
                    add(KpiItem("Rückfragen", appStats.questions, "Rückmeldung offen", Icons.AutoMirrored.Filled.HelpOutline, BomColors.MagentaPink))
                    add(KpiItem("Angenommen", appStats.accepted, "Erfolgreich", Icons.Default.CheckCircle, BomColors.LiveMint))
                    add(KpiItem("Abgelehnt", appStats.rejected, "Abgeschlossen", Icons.Default.Cancel, BomColors.CoralError))
                    if (appStats.myAssigned != null) {
                        add(KpiItem("Mir zugewiesen", appStats.myAssigned, "Meine Bewerbungen", Icons.Default.Star, BomColors.InfoBlue))
                    }
                    add(KpiItem("Nicht zugewiesen", appStats.unassigned, "Ohne Bearbeiter", Icons.Default.PersonOff, BomColors.ElectricViolet))
                }

                kpis.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            CcKpiCard(
                                label = item.label,
                                value = numberFmt.format(item.count),
                                subtitle = item.subtitle,
                                icon = item.icon,
                                accent = item.accent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Quick Grid ("Dein Arbeitsbereich")
        val quickLinks = buildList {
            if (state.hasPermission("schedule.view")) add(QuickLink(CcDestination.SCHEDULE, "Sendeplan", "Programm verwalten", Icons.Default.CalendarMonth, BomColors.ElectricViolet))
            if (state.hasPermission("studio.access")) add(QuickLink(CcDestination.STUDIO, "Studio", "Moderator-Studio öffnen", Icons.Default.Radio, BomColors.NeonCyan))
            if (state.hasPermission("team.manage")) add(QuickLink(CcDestination.TEAM, "Team", "Mitglieder verwalten", Icons.Default.Stars, BomColors.LiveMint))
            if (state.hasPermission("applications.manage")) add(QuickLink(CcDestination.APPLICATIONS, "Bewerbungen", "Eingänge bearbeiten", Icons.AutoMirrored.Filled.Assignment, BomColors.MagentaPink))
            if (state.hasPermission("users.manage")) add(QuickLink(CcDestination.USERS, "Benutzer", "Teamkonten verwalten", Icons.Default.Group, BomColors.InfoBlue))
            if (state.hasPermission("permissions.manage")) add(QuickLink(CcDestination.PERMISSIONS, "Rechte", "Rollen konfigurieren", Icons.Default.Key, BomColors.ElectricViolet))
            if (state.hasPermission("settings.manage")) add(QuickLink(CcDestination.SETTINGS, "Einstellungen", "Control Center", Icons.Default.Settings, BomColors.InfoBlue))
            if (state.hasPermission("database.manage")) add(QuickLink(CcDestination.DATABASE, "Datenbank", "Tabellen & Backups", Icons.Default.Storage, BomColors.NeonCyan))
            if (state.isSuperAdmin) add(QuickLink(CcDestination.AUDIT_LOG, "Audit-Log", "Sicherheitsprotokoll", Icons.AutoMirrored.Filled.ListAlt, BomColors.MagentaPink))
            add(QuickLink(CcDestination.PASSWORD, "Passwort", "Konto schützen", Icons.Default.Lock, BomColors.AmberWarn))
        }

        CcGlassCard {
            Text("ÜBERSICHT", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
            Text("Dein Arbeitsbereich", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            quickLinks.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { link ->
                        QuickLinkTile(
                            link = link,
                            onClick = { onNavigate(link.destination) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

private data class KpiItem(
    val label: String,
    val count: Int,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private data class QuickLink(
    val destination: CcDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun QuickLinkTile(
    link: QuickLink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(BomColors.SurfacePanelLight.copy(alpha = 0.72f))
            .border(1.dp, BomColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(link.accent.copy(alpha = 0.16f))
                .border(1.dp, link.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(link.icon, contentDescription = null, tint = link.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(link.title, style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
        Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
    }
}
