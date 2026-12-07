package de.beatzofmelody.controlcenter.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.ScheduleResponse
import de.beatzofmelody.controlcenter.data.model.ScheduleShow
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ScheduleScreen(
    state: ControlCenterUiState,
    onSaveShow: (
        id: Int?,
        title: String,
        moderatorName: String,
        showDates: List<String>,
        startTime: String,
        endTime: String,
        description: String,
        sortOrder: Int,
        acceptMusicRequests: Boolean,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleShow: (Int) -> Unit,
    onToggleMusicRequests: (Int, Boolean) -> Unit,
    onDeleteShow: (Int) -> Unit
) {
    val data = state.scheduleData
    var editorOpen by remember { mutableStateOf(false) }
    var editingShow by remember { mutableStateOf<ScheduleShow?>(null) }
    var pendingDeleteShow by remember { mutableStateOf<ScheduleShow?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "PROGRAMMVERWALTUNG",
            title = "Sendeplan verwalten",
            subtitle = "Erstelle und verwalte die Sendungen von Beatz of Melody.",
            trailing = if (data?.permissions?.create == true) {
                {
                    CcPrimaryButton(
                        text = "Neu",
                        icon = Icons.Default.Add,
                        onClick = {
                            editingShow = null
                            editorOpen = true
                        }
                    )
                }
            } else null
        )

        if (!state.scheduleError.isNullOrBlank()) {
            CcNoticeBanner(text = state.scheduleError, isError = true)
        }

        if (state.scheduleLoading && data == null) {
            CcLoadingBox("Sendeplan wird geladen …")
            return@Column
        }

        if (data != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (data.permissions.manageAll) "Alle Sendungen" else "Meine Sendungen",
                    style = MaterialTheme.typography.titleMedium,
                    color = BomColors.TextPrimary
                )
                CcTag(text = "${data.shows.size} Sendungen", accent = BomColors.ElectricViolet)
            }

            if (data.shows.isEmpty()) {
                CcEmptyState(
                    icon = Icons.Default.CalendarMonth,
                    title = "Noch keine Sendungen",
                    subtitle = "Tippe oben auf „Neu“, um deine erste Sendung anzulegen."
                )
            } else {
                data.shows.forEach { show ->
                    ShowCard(
                        show = show,
                        data = data,
                        busy = state.actionBusy,
                        onEdit = {
                            editingShow = show
                            editorOpen = true
                        },
                        onToggleActive = { onToggleShow(show.id) },
                        onToggleMusicRequests = { onToggleMusicRequests(show.id, !show.acceptMusicRequests) },
                        onDelete = { pendingDeleteShow = show }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (editorOpen && data != null) {
        ShowEditorDialog(
            data = data,
            editShow = editingShow,
            busy = state.actionBusy,
            onDismiss = { editorOpen = false },
            onSave = { title, mod, dates, start, end, desc, sort, musicReq, active ->
                onSaveShow(editingShow?.id, title, mod, dates, start, end, desc, sort, musicReq, active) {
                    editorOpen = false
                }
            }
        )
    }

    pendingDeleteShow?.let { show ->
        CcConfirmDialog(
            title = "Sendung löschen?",
            text = "Möchtest du „${show.title}“ (${formatGermanDate(show.showDate)}, ${show.startTime}–${show.endTime} Uhr) wirklich dauerhaft löschen?",
            confirmLabel = "Löschen",
            onConfirm = {
                pendingDeleteShow = null
                onDeleteShow(show.id)
            },
            onDismiss = { pendingDeleteShow = null }
        )
    }
}

@Composable
private fun ShowCard(
    show: ScheduleShow,
    data: ScheduleResponse,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onToggleMusicRequests: () -> Unit,
    onDelete: () -> Unit
) {
    CcGlassCard(
        borderColor = if (show.isActive) BomColors.ElectricViolet.copy(alpha = 0.4f) else BomColors.Border
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(show.title, style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${formatGermanDate(show.showDate)} · ${show.startTime}–${show.endTime} Uhr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BomColors.NeonCyan
                )
                if (show.moderatorName.isNotBlank()) {
                    Text(
                        "Moderator: ${show.moderatorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextSecondary
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CcTag(
                    text = if (show.isActive) "Aktiv" else "Inaktiv",
                    accent = if (show.isActive) BomColors.LiveMint else BomColors.TextMuted
                )
                CcTag(
                    text = if (show.acceptMusicRequests) "♫ Wünsche an" else "Wünsche aus",
                    accent = if (show.acceptMusicRequests) BomColors.NeonCyan else BomColors.TextMuted
                )
            }
        }

        if (show.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(show.description, style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (data.permissions.edit) {
                CcSecondaryButton(
                    text = "Bearbeiten",
                    icon = Icons.Default.Edit,
                    enabled = !busy,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
            }
            val canToggleThis = data.permissions.status && (data.permissions.manageAll || !show.isActive)
            if (canToggleThis) {
                CcSecondaryButton(
                    text = if (show.isActive) "Deaktivieren" else "Aktivieren",
                    enabled = !busy,
                    onClick = onToggleActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (data.permissions.musicRequests || data.permissions.delete) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (data.permissions.musicRequests) {
                    CcSecondaryButton(
                        text = if (show.acceptMusicRequests) "Wünsche pausieren" else "Wünsche erlauben",
                        enabled = !busy,
                        onClick = onToggleMusicRequests,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (data.permissions.delete) {
                    CcDangerButton(
                        text = "Löschen",
                        icon = Icons.Default.Delete,
                        enabled = !busy,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowEditorDialog(
    data: ScheduleResponse,
    editShow: ScheduleShow?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        moderator: String,
        dates: List<String>,
        start: String,
        end: String,
        description: String,
        sortOrder: Int,
        acceptMusicRequests: Boolean,
        isActive: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var title by remember { mutableStateOf(editShow?.title ?: "") }
    var moderator by remember {
        mutableStateOf(
            if (data.canSelectModerator) editShow?.moderatorName ?: "" else data.ownerDisplayName
        )
    }
    var moderatorExpanded by remember { mutableStateOf(false) }
    val dates = remember {
        mutableStateListOf<String>().apply {
            add(editShow?.showDate?.ifBlank { today } ?: today)
        }
    }
    var startTime by remember { mutableStateOf(editShow?.startTime?.ifBlank { "18:00" } ?: "18:00") }
    var endTime by remember { mutableStateOf(editShow?.endTime?.ifBlank { "20:00" } ?: "20:00") }
    var description by remember { mutableStateOf(editShow?.description ?: "") }
    var sortOrder by remember { mutableStateOf((editShow?.sortOrder ?: 0).toString()) }
    var acceptMusicRequests by remember { mutableStateOf(editShow?.acceptMusicRequests ?: data.permissions.musicRequests) }
    var isActive by remember { mutableStateOf(editShow?.isActive ?: data.permissions.status) }

    val lockedActive = editShow != null && !data.permissions.manageAll && editShow.isActive

    fun openDatePicker(index: Int?) {
        val cal = Calendar.getInstance()
        val existing = index?.let { dates.getOrNull(it) }
        if (existing != null && existing.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            val parts = existing.split("-")
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                if (index != null) {
                    dates[index] = formatted
                } else if (dates.size < 31 && !dates.contains(formatted)) {
                    dates.add(formatted)
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 18
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hour, minute ->
                onPicked(String.format(Locale.US, "%02d:%02d", hour, minute))
            },
            h,
            m,
            true
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BomColors.SurfacePanel,
        title = {
            Text(
                if (editShow != null) "Sendung bearbeiten" else "Neue Sendung erstellen",
                style = MaterialTheme.typography.titleLarge,
                color = BomColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CcTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = "Sendungstitel *",
                    placeholder = "z. B. Morning Vibes"
                )

                if (data.canSelectModerator) {
                    ExposedDropdownMenuBox(
                        expanded = moderatorExpanded,
                        onExpandedChange = { moderatorExpanded = it }
                    ) {
                        CcTextField(
                            value = moderator.ifBlank { "Keinen Moderator auswählen" },
                            onValueChange = {},
                            readOnly = true,
                            label = "Moderator",
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = moderatorExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = moderatorExpanded,
                            onDismissRequest = { moderatorExpanded = false },
                            containerColor = BomColors.SurfacePanelLight
                        ) {
                            DropdownMenuItem(
                                text = { Text("Keinen Moderator auswählen", color = BomColors.TextSecondary) },
                                onClick = {
                                    moderator = ""
                                    moderatorExpanded = false
                                }
                            )
                            data.moderatorOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option, color = BomColors.TextPrimary) },
                                    onClick = {
                                        moderator = option
                                        moderatorExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    CcTextField(
                        value = data.ownerDisplayName,
                        onValueChange = {},
                        readOnly = true,
                        label = "Moderator"
                    )
                }

                Text("Sendungsdatum (${dates.size})", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                dates.forEachIndexed { idx, dateValue ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CcSecondaryButton(
                            text = formatGermanDate(dateValue),
                            icon = Icons.Default.CalendarToday,
                            onClick = { openDatePicker(idx) },
                            modifier = Modifier.weight(1f)
                        )
                        if (editShow == null && dates.size > 1) {
                            IconButton(onClick = { dates.removeAt(idx) }) {
                                Icon(Icons.Default.Close, contentDescription = "Entfernen", tint = BomColors.CoralError)
                            }
                        }
                    }
                }
                if (editShow == null && dates.size < 31) {
                    TextButton(onClick = { openDatePicker(null) }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = BomColors.NeonCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Weiteres Datum hinzufügen (max. 31)", color = BomColors.NeonCyan)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CcSecondaryButton(
                        text = "Beginn: $startTime",
                        icon = Icons.Default.Schedule,
                        onClick = { openTimePicker(startTime) { startTime = it } },
                        modifier = Modifier.weight(1f)
                    )
                    CcSecondaryButton(
                        text = "Ende: $endTime",
                        icon = Icons.Default.Schedule,
                        onClick = { openTimePicker(endTime) { endTime = it } },
                        modifier = Modifier.weight(1f)
                    )
                }

                CcTextField(
                    value = description,
                    onValueChange = { if (it.length <= 2000) description = it },
                    label = "Beschreibung",
                    singleLine = false,
                    minLines = 3
                )

                CcTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = "Sortierreihenfolge",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                if (data.permissions.musicRequests) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Musikwünsche annehmen", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                        Switch(checked = acceptMusicRequests, onCheckedChange = { acceptMusicRequests = it })
                    }
                }

                if (data.permissions.status) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Öffentlich im Sendeplan", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                            if (lockedActive) {
                                Text(
                                    "Aktive Sendungen können von normalen Moderatoren nicht deaktiviert werden.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BomColors.TextMuted
                                )
                            }
                        }
                        Switch(
                            checked = if (lockedActive) true else isActive,
                            onCheckedChange = { if (!lockedActive) isActive = it },
                            enabled = !lockedActive
                        )
                    }
                }
            }
        },
        confirmButton = {
            CcPrimaryButton(
                text = if (busy) "Speichert …" else "Speichern",
                enabled = !busy && title.isNotBlank() && dates.isNotEmpty(),
                onClick = {
                    onSave(
                        title.trim(),
                        moderator,
                        dates.toList(),
                        startTime,
                        endTime,
                        description.trim(),
                        sortOrder.toIntOrNull() ?: 0,
                        acceptMusicRequests,
                        if (lockedActive) true else isActive
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = BomColors.TextSecondary)
            }
        }
    )
}

internal fun formatGermanDate(isoDate: String): String {
    val parts = isoDate.split("-")
    return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else isoDate
}
