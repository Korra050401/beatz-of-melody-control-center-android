package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.StudioListenerChatItem
import de.beatzofmelody.controlcenter.data.model.StudioMusicRequest
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun StudioScreen(
    state: ControlCenterUiState,
    onToggleOwnMusicRequests: (showId: Int, enabled: Boolean) -> Unit,
    onAcceptMusicRequest: (Int) -> Unit,
    onDeleteMusicRequest: (Int) -> Unit,
    onModerateChat: (chatId: Int, action: String) -> Unit,
    onKickModerator: (reason: String, banDj: Boolean, onSuccess: () -> Unit) -> Unit
) {
    val studio = state.studioData
    var pendingDeleteRequest by remember { mutableStateOf<StudioMusicRequest?>(null) }
    var pendingDeleteChat by remember { mutableStateOf<StudioListenerChatItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CcPageIntro(
            eyebrow = "MODERATOR-STUDIO",
            title = "Willkommen im Studio",
            subtitle = "Dein zentraler Live-Arbeitsbereich bei Beatz of Melody."
        )

        if (!state.studioError.isNullOrBlank()) {
            CcNoticeBanner(text = state.studioError, isError = true)
        }

        if (state.studioLoading && studio == null) {
            CcLoadingBox("Studio wird geladen …")
            return@Column
        }

        if (studio != null) {
            if (studio.scheduleError) {
                CcNoticeBanner(
                    text = "Der Sendeplan konnte gerade nicht geladen werden. Bitte später erneut versuchen.",
                    isError = true
                )
            } else {
                // Automatic Show Detection Card
                CcGlassCard(borderColor = BomColors.BorderGlow) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (studio.currentShow != null) BomColors.LiveMint else BomColors.TextMuted)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "AUTOMATISCHE SENDUNGSERKENNUNG",
                            style = MaterialTheme.typography.labelSmall,
                            color = BomColors.ElectricViolet
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val current = studio.currentShow
                    if (current != null) {
                        Text(current.title, style = MaterialTheme.typography.headlineSmall, color = BomColors.TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            if (studio.isAssignedNow)
                                "Du bist laut Sendeplan gerade für diese Sendung eingeteilt."
                            else
                                "Diese Sendung ist laut Sendeplan aktuell vorgesehen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BomColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CcTag("${formatGermanDate(current.showDate)} · ${current.startTime}–${current.endTime} Uhr", BomColors.NeonCyan)
                            CcTag("Mod: ${current.moderatorName.ifBlank { "Offen" }}", BomColors.ElectricViolet)
                        }
                    } else {
                        Text("Aktuell keine Sendung geplant", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Im Sendeplan ist für diesen Zeitpunkt keine aktive Sendung eingetragen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BomColors.TextSecondary
                        )
                    }

                    val next = studio.nextShow
                    if (next != null && !studio.nextStart.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = BomColors.Border)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Als Nächstes: ${next.title}", style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary)
                        Text(
                            "${studio.nextStart} Uhr · ${next.moderatorName.ifBlank { "Moderator offen" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BomColors.TextSecondary
                        )
                    }
                }
            }

            // Live Status Card
            CcGlassCard(
                borderColor = if (studio.isLive) BomColors.LiveMint.copy(alpha = 0.55f) else BomColors.Border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Beatz of Melody Live-Status", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Der Status wird automatisch anhand der aktiven Sendungen im Sendeplan gesetzt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BomColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    CcTag(
                        text = if (studio.isLive) "● LIVE" else "● OFF AIR",
                        accent = if (studio.isLive) BomColors.LiveMint else BomColors.TextMuted
                    )
                }
                if (!studio.liveStatusAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Live-Status konnte nicht geladen werden.", style = MaterialTheme.typography.bodySmall, color = BomColors.CoralError)
                }
            }

            // Stream-Kick Card (exact 1:1 with public/studio/index.php)
            if (studio.canKickStream || state.hasPermission("stream.kick")) {
                CcStreamKickCard(
                    streamKickConfigured = studio.streamKickConfigured || state.streamKickConfigured,
                    isSuperAdmin = state.isSuperAdmin,
                    busy = state.streamKickBusy,
                    feedback = state.streamKickFeedback,
                    feedbackIsError = state.streamKickFeedbackIsError,
                    onKick = onKickModerator
                )
            }

            // Music Request Toggle for own current show
            val currentShow = studio.currentShow
            if (currentShow != null && studio.isAssignedNow) {
                CcGlassCard(borderColor = BomColors.NeonCyan.copy(alpha = 0.45f)) {
                    Text("Musikwünsche für diese Sendung", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Du kannst Musikwünsche für deine aktuell zugewiesene Sendung freigeben oder pausieren.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (currentShow.acceptMusicRequests) {
                        CcDangerButton(
                            text = "Musikwünsche pausieren",
                            icon = Icons.Default.PauseCircle,
                            enabled = !state.actionBusy,
                            onClick = { onToggleOwnMusicRequests(currentShow.id, false) }
                        )
                    } else {
                        CcPrimaryButton(
                            text = "Musikwünsche freigeben",
                            icon = Icons.Default.PlayCircle,
                            enabled = !state.actionBusy,
                            onClick = { onToggleOwnMusicRequests(currentShow.id, true) }
                        )
                    }
                }
            }

            // Musikwunsch-Zentrale
            CcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Musikwunsch-Zentrale", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                        Text(
                            if (state.studioLastUpdated.isNotBlank())
                                "Auto-Refresh alle 12s · Zuletzt: ${state.studioLastUpdated}"
                            else
                                "Wünsche aus der öffentlichen Radio-Webseite (Auto-Refresh alle 12s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = BomColors.TextMuted
                        )
                    }
                    CcTag("${studio.musicRequests.size}", BomColors.NeonCyan)
                }

                Spacer(modifier = Modifier.height(12.dp))
                when {
                    !studio.canSeeOwnRequests -> {
                        Text("Für dein Konto ist die Musikwunsch-Berechtigung nicht aktiviert.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    studio.currentShow == null && !studio.canManageAllRequests -> {
                        Text("Musikwünsche deiner Sendung erscheinen hier, sobald du laut Sendeplan eingeteilt bist.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    !studio.isAssignedNow && !studio.canManageAllRequests -> {
                        Text("Musikwünsche deiner Sendung erscheinen hier, sobald du laut Sendeplan eingeteilt bist.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    !studio.musicRequestsError.isNullOrBlank() -> {
                        CcNoticeBanner(text = studio.musicRequestsError, isError = true)
                    }
                    studio.musicRequests.isEmpty() -> {
                        Text("Noch keine Musikwünsche vorhanden.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            studio.musicRequests.forEach { req ->
                                val isAccepted = req.status == "accepted"
                                CcGlassCard(
                                    containerColor = BomColors.BackgroundDeep.copy(alpha = 0.72f),
                                    borderColor = if (isAccepted) BomColors.LiveMint.copy(alpha = 0.35f) else BomColors.AmberWarn.copy(alpha = 0.35f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            "${req.artist} – ${req.songTitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BomColors.TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CcTag(
                                            text = if (isAccepted) "Angenommen" else "Offen",
                                            accent = if (isAccepted) BomColors.LiveMint else BomColors.AmberWarn
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val meta = buildString {
                                        append(req.listenerName.ifBlank { "Anonym" })
                                        if (req.createdAt.isNotBlank()) append(" · ${req.createdAt}")
                                        if (studio.canManageAllRequests && !req.showTitle.isNullOrBlank()) {
                                            append(" · ${req.showTitle}")
                                        }
                                    }
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                                    if (req.message.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(req.message, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!isAccepted) {
                                            CcSecondaryButton(
                                                text = "Annehmen",
                                                icon = Icons.Default.Check,
                                                enabled = !state.actionBusy,
                                                onClick = { onAcceptMusicRequest(req.id) }
                                            )
                                        }
                                        CcDangerButton(
                                            text = "Löschen",
                                            icon = Icons.Default.Delete,
                                            enabled = !state.actionBusy,
                                            onClick = { pendingDeleteRequest = req }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hörer-Chat Moderation
            CcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hörer-Chat Moderation", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                        Text("Prüfe öffentliche Nachrichten und blende bei Bedarf Beiträge aus.", style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                    }
                    CcTag("${studio.listenerChat.size}", BomColors.ElectricViolet)
                }

                Spacer(modifier = Modifier.height(12.dp))
                when {
                    !studio.canManageListenerChat -> {
                        Text("Für dein Konto ist die Chat-Moderation nicht freigeschaltet.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    !studio.listenerChatError.isNullOrBlank() -> {
                        CcNoticeBanner(text = studio.listenerChatError, isError = true)
                    }
                    studio.listenerChat.isEmpty() -> {
                        Text("Noch keine Chat-Nachrichten vorhanden.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            studio.listenerChat.forEach { msg ->
                                val visible = msg.status == "visible"
                                CcGlassCard(
                                    containerColor = BomColors.BackgroundDeep.copy(alpha = 0.72f),
                                    borderColor = if (visible) BomColors.Border else BomColors.AmberWarn.copy(alpha = 0.35f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(msg.nickname, style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary)
                                        CcTag(
                                            text = if (visible) "Sichtbar" else "Ausgeblendet",
                                            accent = if (visible) BomColors.LiveMint else BomColors.AmberWarn
                                        )
                                    }
                                    Text(msg.createdAt, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(msg.message, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (visible) {
                                            CcSecondaryButton(
                                                text = "Ausblenden",
                                                icon = Icons.Default.VisibilityOff,
                                                enabled = !state.actionBusy,
                                                onClick = { onModerateChat(msg.id, "chat_hide") }
                                            )
                                        } else {
                                            CcSecondaryButton(
                                                text = "Einblenden",
                                                icon = Icons.Default.Visibility,
                                                enabled = !state.actionBusy,
                                                onClick = { onModerateChat(msg.id, "chat_restore") }
                                            )
                                        }
                                        CcDangerButton(
                                            text = "Löschen",
                                            icon = Icons.Default.Delete,
                                            enabled = !state.actionBusy,
                                            onClick = { pendingDeleteChat = msg }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    pendingDeleteRequest?.let { req ->
        CcConfirmDialog(
            title = "Musikwunsch löschen?",
            text = "Möchtest du „${req.artist} – ${req.songTitle}“ wirklich löschen?",
            onConfirm = {
                pendingDeleteRequest = null
                onDeleteMusicRequest(req.id)
            },
            onDismiss = { pendingDeleteRequest = null }
        )
    }

    pendingDeleteChat?.let { msg ->
        CcConfirmDialog(
            title = "Chat-Nachricht löschen?",
            text = "Die Nachricht von „${msg.nickname}“ wird endgültig gelöscht.",
            onConfirm = {
                pendingDeleteChat = null
                onModerateChat(msg.id, "chat_delete")
            },
            onDismiss = { pendingDeleteChat = null }
        )
    }
}
