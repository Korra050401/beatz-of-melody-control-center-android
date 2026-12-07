package de.beatzofmelody.controlcenter.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import de.beatzofmelody.controlcenter.data.model.TeamMemberItem
import de.beatzofmelody.controlcenter.data.model.TeamResponse
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun TeamScreen(
    state: ControlCenterUiState,
    resolveImageUrl: (String) -> String,
    onSaveMember: (
        id: Int?,
        profileType: String,
        displayName: String,
        selectedRoles: List<String>,
        bio: String,
        sortOrder: Int,
        isActive: Boolean,
        guardianUserId: Int?,
        loginUsername: String,
        loginEmail: String,
        loginPassword: String,
        loginRole: String,
        removeImage: Boolean,
        imageBytes: ByteArray?,
        imageMime: String?,
        imageFilename: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleMember: (Int) -> Unit,
    onDeleteMember: (Int) -> Unit
) {
    val data = state.teamData
    var editorOpen by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<TeamMemberItem?>(null) }
    var pendingDelete by remember { mutableStateOf<TeamMemberItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "COMMUNITY",
            title = "Teamverwaltung",
            subtitle = "Verwalte die öffentlichen Profile deines Beatz-of-Melody-Teams.",
            trailing = {
                CcPrimaryButton(
                    text = "Neu",
                    icon = Icons.Default.PersonAdd,
                    onClick = {
                        editingMember = null
                        editorOpen = true
                    }
                )
            }
        )

        if (!state.teamError.isNullOrBlank()) {
            CcNoticeBanner(text = state.teamError, isError = true)
        }

        if (state.teamLoading && data == null) {
            CcLoadingBox("Teamprofile werden geladen …")
            return@Column
        }

        if (data != null) {
            if (data.members.isEmpty()) {
                CcEmptyState(
                    icon = Icons.Default.Stars,
                    title = "Noch keine Teammitglieder",
                    subtitle = "Tippe auf „Neu“, um das erste öffentliche Teamprofil anzulegen."
                )
            } else {
                data.members.forEach { member ->
                    CcGlassCard(
                        borderColor = if (member.isActive) BomColors.ElectricViolet.copy(alpha = 0.4f) else BomColors.Border
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BomColors.BackgroundDeep)
                                    .border(1.dp, BomColors.Border, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (member.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = resolveImageUrl(member.imageUrl),
                                        contentDescription = member.displayName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = BomColors.ElectricViolet, modifier = Modifier.size(34.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        member.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BomColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CcTag(
                                        text = if (member.isActive) "Sichtbar" else "Versteckt",
                                        accent = if (member.isActive) BomColors.LiveMint else BomColors.TextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(member.role, style = MaterialTheme.typography.bodySmall, color = BomColors.NeonCyan)
                                if (member.isChildProfile && !member.guardianName.isNullOrBlank()) {
                                    Text(
                                        "Verantwortliches Konto: ${member.guardianName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BomColors.AmberWarn
                                    )
                                }
                                Text(
                                    "Sortierung: ${member.sortOrder}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BomColors.TextMuted
                                )
                            }
                        }

                        if (member.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(member.bio, style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CcSecondaryButton(
                                text = "Bearbeiten",
                                icon = Icons.Default.Edit,
                                enabled = !state.actionBusy,
                                onClick = {
                                    editingMember = member
                                    editorOpen = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CcSecondaryButton(
                                text = if (member.isActive) "Verstecken" else "Anzeigen",
                                enabled = !state.actionBusy,
                                onClick = { onToggleMember(member.id) },
                                modifier = Modifier.weight(1f)
                            )
                            CcDangerButton(
                                text = "",
                                icon = Icons.Default.Delete,
                                enabled = !state.actionBusy,
                                onClick = { pendingDelete = member }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (editorOpen && data != null) {
        TeamMemberEditorDialog(
            data = data,
            editMember = editingMember,
            busy = state.actionBusy,
            onDismiss = { editorOpen = false },
            onSave = { profileType, name, roles, bio, sort, active, guardianId, user, email, pw, loginRole, removeImg, bytes, mime, fileName ->
                onSaveMember(
                    editingMember?.id, profileType, name, roles, bio, sort, active,
                    guardianId, user, email, pw, loginRole, removeImg, bytes, mime, fileName
                ) {
                    editorOpen = false
                }
            }
        )
    }

    pendingDelete?.let { member ->
        CcConfirmDialog(
            title = "Teammitglied löschen?",
            text = "Möchtest du das öffentliche Profil von „${member.displayName}“ wirklich dauerhaft löschen?",
            onConfirm = {
                pendingDelete = null
                onDeleteMember(member.id)
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamMemberEditorDialog(
    data: TeamResponse,
    editMember: TeamMemberItem?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        profileType: String,
        displayName: String,
        selectedRoles: List<String>,
        bio: String,
        sortOrder: Int,
        isActive: Boolean,
        guardianUserId: Int?,
        loginUsername: String,
        loginEmail: String,
        loginPassword: String,
        loginRole: String,
        removeImage: Boolean,
        imageBytes: ByteArray?,
        imageMime: String?,
        imageFilename: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var profileType by remember {
        mutableStateOf(if (editMember?.isChildProfile == true) "child" else "account")
    }
    var displayName by remember { mutableStateOf(editMember?.displayName ?: "") }
    val selectedRoles = remember {
        mutableStateListOf<String>().apply {
            editMember?.roles?.forEach { add(it) }
        }
    }
    var bio by remember { mutableStateOf(editMember?.bio ?: "") }
    var sortOrder by remember { mutableStateOf((editMember?.sortOrder ?: 0).toString()) }
    var isActive by remember { mutableStateOf(editMember?.isActive ?: true) }
    var guardianUserId by remember {
        mutableStateOf(editMember?.guardianUserId ?: data.guardianAccounts.firstOrNull()?.id)
    }
    var guardianDropdown by remember { mutableStateOf(false) }

    var loginUsername by remember { mutableStateOf("") }
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginRole by remember { mutableStateOf(data.loginRoles.firstOrNull()?.roleKey ?: "") }
    var loginRoleDropdown by remember { mutableStateOf(false) }

    var removeImage by remember { mutableStateOf(false) }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedMime by remember { mutableStateOf<String?>(null) }
    var pickedName by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val cr = context.contentResolver
                val mime = cr.getType(uri) ?: "image/jpeg"
                var fileName = "profile.jpg"
                cr.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(idx) ?: fileName
                    }
                }
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    pickedBytes = bytes
                    pickedMime = mime
                    pickedName = fileName
                    removeImage = false
                }
            }
        }
    }

    val isChild = profileType == "child"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BomColors.SurfacePanel,
        title = {
            Text(
                if (editMember != null) "Mitglied bearbeiten" else "Neues Mitglied hinzufügen",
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
                if (editMember == null) {
                    Text("Profilart", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isChild,
                            onClick = { profileType = "account" },
                            label = { Text("Eigenes Konto") }
                        )
                        FilterChip(
                            selected = isChild,
                            onClick = { profileType = "child" },
                            label = { Text("Kinder-Mod") }
                        )
                    }
                } else {
                    CcTag(
                        text = if (isChild) "Profilart: Kinder-Moderator" else "Profilart: Teammitglied mit Konto",
                        accent = BomColors.NeonCyan
                    )
                }

                CcTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 120) displayName = it },
                    label = "Anzeigename *"
                )

                if (!isChild) {
                    Text("Teamrollen (${selectedRoles.size})", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                    data.availableRoles.forEach { roleName ->
                        val checked = selectedRoles.contains(roleName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedRoles.remove(roleName) else selectedRoles.add(roleName)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) {
                                        if (!selectedRoles.contains(roleName)) selectedRoles.add(roleName)
                                    } else {
                                        selectedRoles.remove(roleName)
                                    }
                                }
                            )
                            Text(roleName, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                        }
                    }
                } else {
                    val selectedGuardian = data.guardianAccounts.firstOrNull { it.id == guardianUserId }
                    ExposedDropdownMenuBox(
                        expanded = guardianDropdown,
                        onExpandedChange = { guardianDropdown = it }
                    ) {
                        CcTextField(
                            value = selectedGuardian?.let { "${it.displayName} (${it.username})" } ?: "Konto auswählen",
                            onValueChange = {},
                            readOnly = true,
                            label = "Verantwortliches Konto *",
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = guardianDropdown) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = guardianDropdown,
                            onDismissRequest = { guardianDropdown = false },
                            containerColor = BomColors.SurfacePanelLight
                        ) {
                            data.guardianAccounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text("${acc.displayName} (${acc.username})", color = BomColors.TextPrimary) },
                                    onClick = {
                                        guardianUserId = acc.id
                                        guardianDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Login account fields when creating a new normal member
                if (editMember == null && !isChild) {
                    HorizontalDivider(color = BomColors.Border)
                    Text("Login-Konto (Neu oder bestehende E-Mail)", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                    CcTextField(
                        value = loginEmail,
                        onValueChange = { loginEmail = it },
                        label = "E-Mail-Adresse *",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    CcTextField(
                        value = loginUsername,
                        onValueChange = { loginUsername = it },
                        label = "Benutzername (für neues Konto)",
                        placeholder = "3–50 Zeichen"
                    )
                    CcTextField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it },
                        label = "Startpasswort (mind. 12 Zeichen)",
                        visualTransformation = PasswordVisualTransformation()
                    )
                    val selectedLoginRole = data.loginRoles.firstOrNull { it.roleKey == loginRole }
                    ExposedDropdownMenuBox(
                        expanded = loginRoleDropdown,
                        onExpandedChange = { loginRoleDropdown = it }
                    ) {
                        CcTextField(
                            value = selectedLoginRole?.name ?: "Login-Rolle wählen",
                            onValueChange = {},
                            readOnly = true,
                            label = "Login-Berechtigung *",
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = loginRoleDropdown) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = loginRoleDropdown,
                            onDismissRequest = { loginRoleDropdown = false },
                            containerColor = BomColors.SurfacePanelLight
                        ) {
                            data.loginRoles.forEach { roleOpt ->
                                DropdownMenuItem(
                                    text = { Text(roleOpt.name, color = BomColors.TextPrimary) },
                                    onClick = {
                                        loginRole = roleOpt.roleKey
                                        loginRoleDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BomColors.Border)
                Text("Profilbild (JPG/PNG/WebP, max. 5 MB)", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                CcSecondaryButton(
                    text = pickedName?.let { "Bild: $it" } ?: "Profilbild auswählen",
                    icon = Icons.Default.PhotoLibrary,
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (editMember != null && editMember.imageUrl.isNotBlank() && pickedBytes == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = removeImage, onCheckedChange = { removeImage = it })
                        Text("Vorhandenes Profilbild entfernen", style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                    }
                }

                CcTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 5000) bio = it },
                    label = "Kurzbeschreibung / Bio",
                    singleLine = false,
                    minLines = 3
                )

                CcTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = "Sortierreihenfolge",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Auf der Website sichtbar", style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            CcPrimaryButton(
                text = if (busy) "Speichert …" else "Speichern",
                enabled = !busy && displayName.isNotBlank() && (isChild || selectedRoles.isNotEmpty()),
                onClick = {
                    onSave(
                        profileType,
                        displayName.trim(),
                        selectedRoles.toList(),
                        bio.trim(),
                        sortOrder.toIntOrNull() ?: 0,
                        isActive,
                        if (isChild) guardianUserId else null,
                        loginUsername.trim(),
                        loginEmail.trim(),
                        loginPassword,
                        loginRole,
                        removeImage,
                        pickedBytes,
                        pickedMime,
                        pickedName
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
