package de.beatzofmelody.controlcenter.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.DatabaseBackupItem
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DatabaseScreen(
    state: ControlCenterUiState,
    onSelectTable: (table: String?, page: Int) -> Unit,
    onCreateBackup: (onCreated: (String) -> Unit) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onDownloadBackup: (filename: String, onLoaded: (ByteArray) -> Unit) -> Unit,
    onRestoreFromSaved: (savedFile: String, onSuccess: () -> Unit) -> Unit,
    onRestoreFromUpload: (bytes: ByteArray, filename: String, onSuccess: () -> Unit) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val data = state.databaseData
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy · HH:mm:ss", Locale.GERMANY) }

    var pendingCreateBackupConfirm by remember { mutableStateOf(false) }
    var pendingDeleteBackup by remember { mutableStateOf<DatabaseBackupItem?>(null) }
    var restoreDialogOpen by remember { mutableStateOf(false) }

    var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }
    val saveDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/sql")
    ) { uri: Uri? ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                onNotify("Backup wurde lokal auf dem Gerät gespeichert.", false)
            }.onFailure {
                onNotify("Backup konnte nicht auf dem Gerät gespeichert werden.", true)
            }
        }
    }

    fun triggerDownloadToDevice(filename: String) {
        onDownloadBackup(filename) { bytes ->
            pendingSaveBytes = bytes
            saveDocLauncher.launch(filename)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CcPageIntro(
            eyebrow = "SYSTEM · DATENBANK",
            title = "Datenbankverwaltung",
            subtitle = if (data?.isSuperAdmin == true)
                "Tabellen und Datensätze geschützt einsehen sowie Backups und Wiederherstellungen verwalten."
            else
                "Tabellen und Datensätze geschützt einsehen."
        )

        if (!state.databaseError.isNullOrBlank()) {
            CcNoticeBanner(text = state.databaseError, isError = true)
        }

        if (state.databaseLoading && data == null) {
            CcLoadingBox("Datenbankinformationen werden geladen …")
            return@Column
        }

        if (data != null) {
            // Summary Card
            CcGlassCard(borderColor = BomColors.NeonCyan.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VERBUNDENE DATENBANK", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                        Text(data.databaseName.ifBlank { "Beatz of Melody" }, style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                        Text("${data.tables.size} Tabellen erkannt · Tabellenansicht nur lesend", style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                    }
                    CcTag("LESEANSICHT", BomColors.NeonCyan)
                }
            }

            // Super-Admin Backup & Restore Panels
            if (data.isSuperAdmin) {
                CcGlassCard(borderColor = BomColors.ElectricViolet.copy(alpha = 0.45f)) {
                    Text("SICHERUNG", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                    Text("Datenbank-Backup", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Erstellt einen vollständigen SQL-Export, speichert eine Kopie im geschützten Sicherungsverlauf außerhalb des Webroots und lädt die Datei optional herunter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CcPrimaryButton(
                            text = if (state.actionBusy) "Erstellt …" else "Backup erstellen",
                            icon = Icons.Default.Backup,
                            enabled = !state.actionBusy,
                            onClick = { pendingCreateBackupConfirm = true },
                            modifier = Modifier.weight(1f)
                        )
                        CcDangerButton(
                            text = "Wiederherstellen",
                            icon = Icons.Default.Restore,
                            enabled = !state.actionBusy,
                            onClick = { restoreDialogOpen = true }
                        )
                    }
                }

                // Saved Backups List
                CcGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SICHERUNGSVERLAUF", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                            Text("Gespeicherte Backups", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                            Text("${data.backups.size} lokale Sicherungen · maximal 10 werden behalten", style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                        }
                        CcTag("${data.backups.size}", BomColors.ElectricViolet)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (data.backups.isEmpty()) {
                        Text(
                            "Noch keine gespeicherten Backups. Erstelle oben ein neues Backup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BomColors.TextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            data.backups.forEach { backup ->
                                val sizeMb = String.format(Locale.GERMANY, "%.2f MB", backup.size / 1048576.0)
                                val timeStr = dateFmt.format(Date(backup.time * 1000L))
                                CcGlassCard(containerColor = BomColors.BackgroundDeep.copy(alpha = 0.7f)) {
                                    Text(backup.name, style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary)
                                    Text("$timeStr Uhr · $sizeMb", style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CcSecondaryButton(
                                            text = "Download",
                                            icon = Icons.Default.Download,
                                            enabled = !state.actionBusy,
                                            onClick = { triggerDownloadToDevice(backup.name) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CcDangerButton(
                                            text = "Löschen",
                                            icon = Icons.Default.Delete,
                                            enabled = !state.actionBusy,
                                            onClick = { pendingDeleteBackup = backup }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tables Selector
            CcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DATENBANK", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                        Text("Tabellen", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                    }
                    CcTag("${data.tables.size}", BomColors.NeonCyan)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.tables.forEach { table ->
                        val isSelected = data.selectedTable?.name == table.name
                        val shape = RoundedCornerShape(10.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(
                                    if (isSelected) BomColors.DeepViolet.copy(alpha = 0.35f)
                                    else BomColors.BackgroundDeep.copy(alpha = 0.6f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) BomColors.ElectricViolet else BomColors.Border,
                                    shape
                                )
                                .clickable { onSelectTable(table.name, 1) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                table.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = BomColors.TextPrimary
                            )
                            Text(table.type, style = MaterialTheme.typography.labelSmall, color = BomColors.TextMuted)
                        }
                    }
                }
            }

            // Selected Table Inspector
            val selected = data.selectedTable
            if (selected != null) {
                CcGlassCard(borderColor = BomColors.BorderGlow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TABELLENINHALT", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                            Text(selected.name, style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                            Text(
                                "${selected.totalRows} Datensätze · Seite ${selected.page} von ${selected.lastPage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BomColors.TextSecondary
                            )
                        }
                        CcTag("Nur Ansicht", BomColors.ElectricViolet)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Spaltenstruktur", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selected.columns.forEach { col ->
                            Surface(
                                color = BomColors.BackgroundDeep.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BomColors.Border)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        col.field + if (col.isPrimary) " 🔑" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = BomColors.TextPrimary
                                    )
                                    Text(col.type, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Datensätze", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))

                    if (selected.rows.isEmpty()) {
                        Text("Diese Tabelle enthält noch keine Datensätze.", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column {
                                // Header row
                                Row(
                                    modifier = Modifier
                                        .background(BomColors.SurfacePanelLight)
                                        .padding(vertical = 8.dp)
                                ) {
                                    selected.columns.forEach { col ->
                                        Text(
                                            text = col.field,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            color = BomColors.NeonCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .width(140.dp)
                                                .padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = BomColors.Border)
                                selected.rows.forEach { row ->
                                    Row(modifier = Modifier.padding(vertical = 7.dp)) {
                                        row.forEach { cell ->
                                            Text(
                                                text = cell,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                color = if (cell == "[geschützt]") BomColors.AmberWarn else BomColors.TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .width(140.dp)
                                                    .padding(horizontal = 8.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = BomColors.Border.copy(alpha = 0.45f))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CcSecondaryButton(
                                text = "← Zurück",
                                enabled = selected.page > 1 && !state.databaseLoading,
                                onClick = { onSelectTable(selected.name, selected.page - 1) }
                            )
                            Text("Seite ${selected.page} / ${selected.lastPage}", style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                            CcSecondaryButton(
                                text = "Weiter →",
                                enabled = selected.page < selected.lastPage && !state.databaseLoading,
                                onClick = { onSelectTable(selected.name, selected.page + 1) }
                            )
                        }
                    }
                }
            }

            // Safety Note
            CcGlassCard {
                Text("Datenschutz & Schutzmodus", style = MaterialTheme.typography.titleSmall, color = BomColors.NeonCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Sensible Felder wie Passwort-Hashes und Tokens werden in der Tabellenansicht automatisch maskiert. Backup- und Wiederherstellungsfunktionen stehen ausschließlich dem Super-Administrator zur Verfügung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (pendingCreateBackupConfirm) {
        CcConfirmDialog(
            title = "Datenbank-Backup erstellen?",
            text = "Ein vollständiger SQL-Export wird erstellt und im geschützten Sicherungsverlauf gespeichert. Anschließend kannst du die Datei direkt herunterladen.",
            confirmLabel = "Backup erstellen",
            isDestructive = false,
            onConfirm = {
                pendingCreateBackupConfirm = false
                onCreateBackup { filename ->
                    triggerDownloadToDevice(filename)
                }
            },
            onDismiss = { pendingCreateBackupConfirm = false }
        )
    }

    pendingDeleteBackup?.let { backup ->
        CcConfirmDialog(
            title = "Backup löschen?",
            text = "Möchtest du die Sicherung „${backup.name}“ wirklich dauerhaft vom Server löschen?",
            onConfirm = {
                pendingDeleteBackup = null
                onDeleteBackup(backup.name)
            },
            onDismiss = { pendingDeleteBackup = null }
        )
    }

    if (restoreDialogOpen && data != null) {
        DatabaseRestoreDialog(
            savedBackups = data.backups,
            busy = state.actionBusy,
            onDismiss = { restoreDialogOpen = false },
            onRestoreSaved = { file ->
                onRestoreFromSaved(file) { restoreDialogOpen = false }
            },
            onRestoreUpload = { bytes, name ->
                onRestoreFromUpload(bytes, name) { restoreDialogOpen = false }
            }
        )
    }
}

@Composable
private fun DatabaseRestoreDialog(
    savedBackups: List<DatabaseBackupItem>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRestoreSaved: (String) -> Unit,
    onRestoreUpload: (ByteArray, String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("file") }
    var selectedSaved by remember { mutableStateOf(savedBackups.firstOrNull()?.name ?: "") }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var understood by remember { mutableStateOf(false) }
    var finalConfirm by remember { mutableStateOf(false) }

    val sqlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val cr = context.contentResolver
                var name = "backup.sql"
                cr.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
                }
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    pickedBytes = bytes
                    pickedFileName = name
                }
            }
        }
    }

    val canStart = understood && !busy && if (mode == "file") pickedBytes != null else selectedSaved.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BomColors.SurfacePanel,
        title = { Text("Datenbank wiederherstellen", style = MaterialTheme.typography.titleLarge, color = BomColors.CoralError) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CcNoticeBanner(
                    text = "Achtung: Alle verwalteten Tabellen und Datensätze werden ersetzt. Vor dem Import wird automatisch ein Sicherheitsbackup angelegt.",
                    isError = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "file",
                        onClick = { mode = "file" },
                        label = { Text("SQL-Datei") }
                    )
                    if (savedBackups.isNotEmpty()) {
                        FilterChip(
                            selected = mode == "saved",
                            onClick = { mode = "saved" },
                            label = { Text("Server-Backup") }
                        )
                    }
                }

                if (mode == "file") {
                    CcSecondaryButton(
                        text = pickedFileName ?: "SQL-Backup auswählen (max. 25 MB)",
                        icon = Icons.Default.UploadFile,
                        onClick = { sqlPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    savedBackups.forEach { b ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSaved = b.name },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedSaved == b.name, onClick = { selectedSaved = b.name })
                            Text(b.name, style = MaterialTheme.typography.bodySmall, color = BomColors.TextPrimary)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { understood = !understood },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = understood, onCheckedChange = { understood = it })
                    Text(
                        "Ich verstehe, dass der aktuelle Datenbankinhalt vollständig ersetzt wird.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BomColors.TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            CcDangerButton(
                text = if (busy) "Stellt wieder her …" else "Wiederherstellen",
                enabled = canStart,
                onClick = { finalConfirm = true }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = BomColors.TextSecondary)
            }
        }
    )

    if (finalConfirm) {
        CcConfirmDialog(
            title = "Letzte Sicherheitsabfrage",
            text = "Die gesamte aktuelle Datenbank wird jetzt ersetzt. Vorher wird automatisch ein Sicherheitsbackup gespeichert. Fortfahren?",
            confirmLabel = "Jetzt wiederherstellen",
            onConfirm = {
                finalConfirm = false
                if (mode == "file") {
                    val b = pickedBytes ?: return@CcConfirmDialog
                    onRestoreUpload(b, pickedFileName ?: "backup.sql")
                } else {
                    onRestoreSaved(selectedSaved)
                }
            },
            onDismiss = { finalConfirm = false }
        )
    }
}
