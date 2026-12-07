package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.AssignableRole
import de.beatzofmelody.controlcenter.data.model.UserAccountItem
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun UsersScreen(
    state: ControlCenterUiState,
    onCreateUser: (
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateUser: (
        userId: Int,
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteUser: (Int) -> Unit
) {
    val data = state.usersData
    var editorOpen by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserAccountItem?>(null) }
    var pendingDelete by remember { mutableStateOf<UserAccountItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "TEAMVERWALTUNG",
            title = "Benutzer & Rechte",
            subtitle = "Teamkonten verwalten und Rollen zuweisen.",
            trailing = {
                CcPrimaryButton(
                    text = "Neu",
                    icon = Icons.Default.PersonAdd,
                    onClick = {
                        editingUser = null
                        editorOpen = true
                    }
                )
            }
        )

        if (!state.usersError.isNullOrBlank()) {
            CcNoticeBanner(text = state.usersError, isError = true)
        }

        if (state.usersLoading && data == null) {
            CcLoadingBox("Benutzerkonten werden geladen …")
            return@Column
        }

        if (data != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vorhandene Teammitglieder", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                CcTag("${data.users.size} Konten", BomColors.InfoBlue)
            }

            if (data.users.isEmpty()) {
                CcEmptyState(
                    icon = Icons.Default.Group,
                    title = "Noch keine Teamkonten",
                    subtitle = "Tippe oben auf „Neu“, um das erste Benutzerkonto anzulegen."
                )
            } else {
                data.users.forEach { user ->
                    val statusColor = userStatusColor(user.status)
                    CcGlassCard(borderColor = statusColor.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                                Text("${user.username} · ${user.email}", style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                                if (user.roleNames.isNotBlank()) {
                                    Text("Rollen: ${user.roleNames}", style = MaterialTheme.typography.bodySmall, color = BomColors.NeonCyan)
                                }
                                Text(
                                    "Letzte Anmeldung: ${user.lastLogin ?: "Noch nie"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BomColors.TextMuted
                                )
                            }
                            CcTag(userStatusLabel(user.status), statusColor)
                        }

                        if (!user.canEdit) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Dieses Konto besitzt eine geschützte Rolle und kann nur vom Super-Administrator bearbeitet werden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BomColors.AmberWarn
                            )
                        } else {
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
                                        editingUser = user
                                        editorOpen = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (user.canDelete) {
                                    CcDangerButton(
                                        text = "Löschen",
                                        icon = Icons.Default.Delete,
                                        enabled = !state.actionBusy,
                                        onClick = { pendingDelete = user }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (editorOpen && data != null) {
        UserEditorDialog(
            editUser = editingUser,
            assignableRoles = data.assignableRoles,
            busy = state.actionBusy,
            onDismiss = { editorOpen = false },
            onSave = { username, displayName, email, password, status, roleIds ->
                val target = editingUser
                if (target == null) {
                    onCreateUser(username, displayName, email, password, status, roleIds) {
                        editorOpen = false
                    }
                } else {
                    onUpdateUser(target.id, username, displayName, email, password, status, roleIds) {
                        editorOpen = false
                    }
                }
            }
        )
    }

    pendingDelete?.let { user ->
        CcConfirmDialog(
            title = "Benutzerkonto löschen?",
            text = "Möchtest du das Teamkonto „${user.displayName}“ (${user.username}) wirklich dauerhaft löschen?",
            onConfirm = {
                pendingDelete = null
                onDeleteUser(user.id)
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserEditorDialog(
    editUser: UserAccountItem?,
    assignableRoles: List<AssignableRole>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>
    ) -> Unit
) {
    var username by remember { mutableStateOf(editUser?.username ?: "") }
    var displayName by remember { mutableStateOf(editUser?.displayName ?: "") }
    var email by remember { mutableStateOf(editUser?.email ?: "") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(editUser?.status ?: "pending") }
    var statusDropdown by remember { mutableStateOf(false) }
    val selectedRoleIds = remember {
        mutableStateListOf<Int>().apply {
            val allowedIds = assignableRoles.map { it.id }.toSet()
            editUser?.roleIds?.filter { it in allowedIds }?.forEach { add(it) }
        }
    }

    val statusOptions = listOf("pending" to "Ausstehend", "active" to "Aktiv", "suspended" to "Gesperrt")
    val isCreate = editUser == null
    val pwValid = if (isCreate) password.length >= 12 else (password.isEmpty() || password.length >= 12)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BomColors.SurfacePanel,
        title = {
            Text(
                if (isCreate) "Teammitglied anlegen" else "Benutzer bearbeiten",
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
                    value = username,
                    onValueChange = { if (it.length <= 50) username = it },
                    label = "Benutzername (3–50 Zeichen) *"
                )
                CcTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 100) displayName = it },
                    label = "Anzeigename *"
                )
                CcTextField(
                    value = email,
                    onValueChange = { if (it.length <= 190) email = it },
                    label = "E-Mail-Adresse *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                CcTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = if (isCreate) "Startpasswort (mind. 12 Zeichen) *" else "Neues Passwort (optional)",
                    placeholder = if (isCreate) null else "Leer lassen = unverändert",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                ExposedDropdownMenuBox(
                    expanded = statusDropdown,
                    onExpandedChange = { statusDropdown = it }
                ) {
                    CcTextField(
                        value = userStatusLabel(status),
                        onValueChange = {},
                        readOnly = true,
                        label = "Status",
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusDropdown) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = statusDropdown,
                        onDismissRequest = { statusDropdown = false },
                        containerColor = BomColors.SurfacePanelLight
                    ) {
                        statusOptions.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = BomColors.TextPrimary) },
                                onClick = {
                                    status = key
                                    statusDropdown = false
                                }
                            )
                        }
                    }
                }

                Text("Rollen zuweisen", style = MaterialTheme.typography.labelMedium, color = BomColors.NeonCyan)
                assignableRoles.forEach { role ->
                    val checked = selectedRoleIds.contains(role.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedRoleIds.remove(role.id) else selectedRoleIds.add(role.id)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) {
                                    if (!selectedRoleIds.contains(role.id)) selectedRoleIds.add(role.id)
                                } else {
                                    selectedRoleIds.remove(role.id)
                                }
                            }
                        )
                        Text(role.name, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextPrimary)
                    }
                }
                Text(
                    "Geschützte Rollen und höher privilegierte Rollen können hier nicht vergeben werden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.TextMuted
                )
            }
        },
        confirmButton = {
            CcPrimaryButton(
                text = if (busy) "Speichert …" else "Speichern",
                enabled = !busy && username.length >= 3 && displayName.isNotBlank() && email.contains("@") && pwValid,
                onClick = {
                    onSave(
                        username.trim(),
                        displayName.trim(),
                        email.trim(),
                        password,
                        status,
                        selectedRoleIds.toList()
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

private fun userStatusLabel(status: String): String = when (status) {
    "pending" -> "Ausstehend"
    "active" -> "Aktiv"
    "suspended" -> "Gesperrt"
    else -> status
}

private fun userStatusColor(status: String): Color = when (status) {
    "active" -> BomColors.LiveMint
    "pending" -> BomColors.AmberWarn
    "suspended" -> BomColors.CoralError
    else -> BomColors.ElectricViolet
}
