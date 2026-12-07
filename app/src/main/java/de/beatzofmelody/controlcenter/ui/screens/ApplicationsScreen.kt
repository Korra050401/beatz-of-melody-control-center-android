package de.beatzofmelody.controlcenter.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.AdminAccountOption
import de.beatzofmelody.controlcenter.data.model.ApplicationItem
import de.beatzofmelody.controlcenter.data.model.ApplicationNoteItem
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun ApplicationsScreen(
    state: ControlCenterUiState,
    onFilter: (status: String, query: String) -> Unit,
    onUpdateStatus: (id: Int, newStatus: String) -> Unit,
    onAssign: (id: Int, adminId: Int?) -> Unit,
    onAddNote: (id: Int, note: String, onSuccess: () -> Unit) -> Unit,
    onEditNote: (id: Int, noteId: Int, note: String, onSuccess: () -> Unit) -> Unit,
    onDeleteNote: (id: Int, noteId: Int) -> Unit,
    onDeleteApplication: (id: Int) -> Unit
) {
    val data = state.applicationsData
    var searchText by remember(state.appSearchQuery) { mutableStateOf(state.appSearchQuery) }
    var pendingDeleteApp by remember { mutableStateOf<ApplicationItem?>(null) }
    var pendingDeleteNote by remember { mutableStateOf<Pair<Int, ApplicationNoteItem>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "PERSONAL",
            title = "Bewerbungen",
            subtitle = "Alle eingegangenen Moderatorbewerbungen filtern, prüfen und verwalten."
        )

        // Filter & Search Bar
        CcGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CcTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    label = "Suche (Name, E-Mail, Rolle, Text)",
                    modifier = Modifier.weight(1f)
                )
                CcPrimaryButton(
                    text = "",
                    icon = Icons.Default.Search,
                    onClick = { onFilter(state.appFilterStatus, searchText.trim()) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val statuses = data?.statuses ?: listOf("Neu", "In Prüfung", "Rückfrage", "Angenommen", "Abgelehnt")
            val total = data?.totalApplications ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.appFilterStatus.isBlank(),
                    onClick = { onFilter("", searchText.trim()) },
                    label = { Text("Alle ($total)") }
                )
                statuses.forEach { st ->
                    val count = data?.statusCounts?.get(st) ?: 0
                    FilterChip(
                        selected = state.appFilterStatus == st,
                        onClick = { onFilter(st, searchText.trim()) },
                        label = { Text("$st ($count)") }
                    )
                }
            }
        }

        if (!state.applicationsError.isNullOrBlank()) {
            CcNoticeBanner(text = state.applicationsError, isError = true)
        }

        if (state.applicationsLoading && data == null) {
            CcLoadingBox("Bewerbungen werden geladen …")
            return@Column
        }

        if (data != null) {
            if (data.applications.isEmpty()) {
                CcEmptyState(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "Keine passenden Bewerbungen",
                    subtitle = if (state.appFilterStatus.isNotBlank() || state.appSearchQuery.isNotBlank())
                        "Passe deine Suche oder den Statusfilter an."
                    else
                        "Neue Bewerbungen erscheinen hier automatisch."
                )
            } else {
                data.applications.forEach { app ->
                    ApplicationCard(
                        app = app,
                        statuses = data.statuses,
                        admins = data.admins,
                        busy = state.actionBusy,
                        onUpdateStatus = { newStatus -> onUpdateStatus(app.id, newStatus) },
                        onAssign = { adminId -> onAssign(app.id, adminId) },
                        onAddNote = { text, ok -> onAddNote(app.id, text, ok) },
                        onEditNote = { noteId, text, ok -> onEditNote(app.id, noteId, text, ok) },
                        onRequestDeleteNote = { note -> pendingDeleteNote = app.id to note },
                        onRequestDeleteApp = { pendingDeleteApp = app }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    pendingDeleteApp?.let { app ->
        CcConfirmDialog(
            title = "Bewerbung löschen?",
            text = "Die Bewerbung von „${app.fullName}“ wird inklusive aller Notizen und Statushistorie endgültig gelöscht.",
            onConfirm = {
                pendingDeleteApp = null
                onDeleteApplication(app.id)
            },
            onDismiss = { pendingDeleteApp = null }
        )
    }

    pendingDeleteNote?.let { (appId, note) ->
        CcConfirmDialog(
            title = "Interne Notiz löschen?",
            text = "Möchtest du diese interne Teamnotiz wirklich löschen?",
            onConfirm = {
                pendingDeleteNote = null
                onDeleteNote(appId, note.id)
            },
            onDismiss = { pendingDeleteNote = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApplicationCard(
    app: ApplicationItem,
    statuses: List<String>,
    admins: List<AdminAccountOption>,
    busy: Boolean,
    onUpdateStatus: (String) -> Unit,
    onAssign: (Int?) -> Unit,
    onAddNote: (String, () -> Unit) -> Unit,
    onEditNote: (Int, String, () -> Unit) -> Unit,
    onRequestDeleteNote: (ApplicationNoteItem) -> Unit,
    onRequestDeleteApp: () -> Unit
) {
    val context = LocalContext.current
    var expanded by remember(app.id) { mutableStateOf(false) }
    var selectedStatus by remember(app.id, app.status) { mutableStateOf(app.status) }
    var statusMenu by remember { mutableStateOf(false) }

    var selectedAdminId by remember(app.id, app.assignedAdminId) { mutableStateOf(app.assignedAdminId) }
    var adminMenu by remember { mutableStateOf(false) }

    var newNoteText by remember { mutableStateOf("") }
    var editingNoteId by remember { mutableStateOf<Int?>(null) }
    var editingNoteText by remember { mutableStateOf("") }

    val statusColor = statusAccentColor(app.status)

    CcGlassCard(borderColor = statusColor.copy(alpha = 0.4f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(app.fullName, style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                Text(
                    app.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.NeonCyan,
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${app.email}")))
                        }
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                val meta = buildList {
                    if (app.desiredRole.isNotBlank()) add(app.desiredRole)
                    if (!app.age.isNullOrBlank()) add("Alter: ${app.age}")
                    if (!app.experience.isNullOrBlank()) add("Erfahrung: ${app.experience}")
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                }
                Text(app.createdAt, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CcTag(text = app.status, accent = statusColor)
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = BomColors.TextSecondary
                )
            }
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BomColors.Border)
            Spacer(modifier = Modifier.height(10.dp))

            // Details
            DetailBlock("Sendungsidee", app.showIdea)
            DetailBlock("Musikrichtungen", app.musicGenres)
            DetailBlock("Verfügbarkeit", app.availability)
            DetailBlock("Technische Ausstattung", app.technicalSetup)
            if (app.guardianName.isNotBlank() || app.guardianEmail.isNotBlank()) {
                val consent = if (app.guardianConsent) "Bestätigt" else "Nicht bestätigt"
                DetailBlock(
                    "Erziehungsberechtigte Person",
                    "${app.guardianName}\n${app.guardianEmail}\nEinverständnis: $consent".trim()
                )
            }
            DetailBlock("Nachricht", app.message)

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BomColors.Border)
            Spacer(modifier = Modifier.height(10.dp))

            // Status Change
            Text("Status aktualisieren (sendet automatische Info-E-Mail)", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = statusMenu,
                    onExpandedChange = { statusMenu = it },
                    modifier = Modifier.weight(1f)
                ) {
                    CcTextField(
                        value = selectedStatus,
                        onValueChange = {},
                        readOnly = true,
                        label = "Status",
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = statusMenu,
                        onDismissRequest = { statusMenu = false },
                        containerColor = BomColors.SurfacePanelLight
                    ) {
                        statuses.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st, color = BomColors.TextPrimary) },
                                onClick = {
                                    selectedStatus = st
                                    statusMenu = false
                                }
                            )
                        }
                    }
                }
                CcPrimaryButton(
                    text = "Speichern",
                    enabled = !busy,
                    onClick = { onUpdateStatus(selectedStatus) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Assignee Change
            val selectedAdminName = admins.firstOrNull { it.id == selectedAdminId }?.displayName ?: "Nicht zugewiesen"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = adminMenu,
                    onExpandedChange = { adminMenu = it },
                    modifier = Modifier.weight(1f)
                ) {
                    CcTextField(
                        value = selectedAdminName,
                        onValueChange = {},
                        readOnly = true,
                        label = "Bearbeiter",
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = adminMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = adminMenu,
                        onDismissRequest = { adminMenu = false },
                        containerColor = BomColors.SurfacePanelLight
                    ) {
                        DropdownMenuItem(
                            text = { Text("Nicht zugewiesen", color = BomColors.TextSecondary) },
                            onClick = {
                                selectedAdminId = null
                                adminMenu = false
                            }
                        )
                        admins.forEach { admin ->
                            DropdownMenuItem(
                                text = { Text(admin.displayName, color = BomColors.TextPrimary) },
                                onClick = {
                                    selectedAdminId = admin.id
                                    adminMenu = false
                                }
                            )
                        }
                    }
                }
                CcSecondaryButton(
                    text = "Zuweisen",
                    enabled = !busy,
                    onClick = { onAssign(selectedAdminId) }
                )
            }

            // Status History
            Spacer(modifier = Modifier.height(12.dp))
            Text("Statushistorie", style = MaterialTheme.typography.labelMedium, color = BomColors.ElectricViolet)
            Spacer(modifier = Modifier.height(4.dp))
            if (app.history.isEmpty()) {
                Text("Noch keine Statusänderungen vorhanden.", style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
            } else {
                app.history.forEach { h ->
                    Text(
                        "${h.oldStatus} → ${h.newStatus} (${h.changedAt})",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextSecondary
                    )
                }
            }

            // Internal Notes
            Spacer(modifier = Modifier.height(12.dp))
            Text("Interne Teamnotizen (${app.notes.size})", style = MaterialTheme.typography.labelMedium, color = BomColors.ElectricViolet)
            Spacer(modifier = Modifier.height(6.dp))
            app.notes.forEach { note ->
                CcGlassCard(
                    containerColor = BomColors.BackgroundDeep.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    if (editingNoteId == note.id) {
                        CcTextField(
                            value = editingNoteText,
                            onValueChange = { editingNoteText = it },
                            label = "Notiz bearbeiten",
                            singleLine = false,
                            minLines = 2
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CcPrimaryButton(
                                text = "Speichern",
                                enabled = !busy && editingNoteText.isNotBlank(),
                                onClick = {
                                    onEditNote(note.id, editingNoteText.trim()) {
                                        editingNoteId = null
                                    }
                                }
                            )
                            CcSecondaryButton(
                                text = "Abbrechen",
                                onClick = { editingNoteId = null }
                            )
                        }
                    } else {
                        Text(note.note, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                        Text(note.createdAt, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CcSecondaryButton(
                                text = "Bearbeiten",
                                onClick = {
                                    editingNoteId = note.id
                                    editingNoteText = note.note
                                }
                            )
                            CcDangerButton(
                                text = "Löschen",
                                onClick = { onRequestDeleteNote(note) }
                            )
                        }
                    }
                }
            }

            // Add Note
            CcTextField(
                value = newNoteText,
                onValueChange = { if (it.length <= 5000) newNoteText = it },
                label = "Neue interne Notiz",
                singleLine = false,
                minLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CcSecondaryButton(
                    text = "Notiz speichern",
                    icon = Icons.Default.AddComment,
                    enabled = !busy && newNoteText.isNotBlank(),
                    onClick = {
                        onAddNote(newNoteText.trim()) { newNoteText = "" }
                    }
                )
                CcDangerButton(
                    text = "Löschen",
                    icon = Icons.Default.Delete,
                    enabled = !busy,
                    onClick = onRequestDeleteApp
                )
            }
        }
    }
}

@Composable
private fun DetailBlock(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
    }
}

private fun statusAccentColor(status: String): Color = when (status) {
    "Neu" -> BomColors.InfoBlue
    "In Prüfung" -> BomColors.NeonCyan
    "Rückfrage" -> BomColors.AmberWarn
    "Angenommen" -> BomColors.LiveMint
    "Abgelehnt" -> BomColors.CoralError
    else -> BomColors.ElectricViolet
}
