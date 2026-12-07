package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.data.model.PermissionDefinition
import de.beatzofmelody.controlcenter.data.model.RolePermissionsItem
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun PermissionsScreen(
    state: ControlCenterUiState,
    onSaveRolePermissions: (roleId: Int, permissionIds: List<Int>) -> Unit
) {
    val data = state.permissionsData

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CcPageIntro(
            eyebrow = "ZUGRIFFSKONTROLLE",
            title = "Rechteverwaltung",
            subtitle = "Lege fest, welche Bereiche die Teamrollen verwenden dürfen."
        )

        CcGlassCard(borderColor = BomColors.AmberWarn.copy(alpha = 0.45f)) {
            Text("Geschützte Rollen & Sicherheitsregeln", style = MaterialTheme.typography.titleSmall, color = BomColors.AmberWarn)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Der Super-Administrator bleibt uneingeschränkt. Die Rechte des Radio-Inhabers sowie kritische Systemrechte (Benutzer, Rechte, Einstellungen, Datenbank) können ausschließlich vom Super-Administrator verändert werden.",
                style = MaterialTheme.typography.bodySmall,
                color = BomColors.TextSecondary
            )
        }

        if (!state.permissionsError.isNullOrBlank()) {
            CcNoticeBanner(text = state.permissionsError, isError = true)
        }

        if (state.permissionsLoading && data == null) {
            CcLoadingBox("Rollen & Rechte werden geladen …")
            return@Column
        }

        if (data != null) {
            data.roles.forEach { role ->
                RolePermissionsCard(
                    role = role,
                    allPermissions = data.permissions,
                    busy = state.actionBusy,
                    onSave = { selectedIds -> onSaveRolePermissions(role.id, selectedIds) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RolePermissionsCard(
    role: RolePermissionsItem,
    allPermissions: List<PermissionDefinition>,
    busy: Boolean,
    onSave: (List<Int>) -> Unit
) {
    var expanded by remember(role.id) { mutableStateOf(false) }
    val selectedIds = remember(role.id, role.permissionIds) {
        mutableStateListOf<Int>().apply { addAll(role.permissionIds) }
    }

    CcGlassCard(borderColor = BomColors.ElectricViolet.copy(alpha = 0.4f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ROLLENPROFIL", style = MaterialTheme.typography.labelSmall, color = BomColors.NeonCyan)
                Text(role.name, style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
                if (role.description.isNotBlank()) {
                    Text(role.description, style = MaterialTheme.typography.bodySmall, color = BomColors.TextSecondary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CcTag("${selectedIds.size} Rechte", BomColors.ElectricViolet)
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
            Spacer(modifier = Modifier.height(8.dp))

            allPermissions.forEach { perm ->
                val checked = selectedIds.contains(perm.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !perm.locked) {
                            if (checked) selectedIds.remove(perm.id) else selectedIds.add(perm.id)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        enabled = !perm.locked,
                        onCheckedChange = {
                            if (!perm.locked) {
                                if (it) {
                                    if (!selectedIds.contains(perm.id)) selectedIds.add(perm.id)
                                } else {
                                    selectedIds.remove(perm.id)
                                }
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                perm.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (perm.locked) BomColors.TextMuted else BomColors.TextPrimary
                            )
                            if (perm.locked) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.Lock, contentDescription = "Gesperrt", tint = BomColors.AmberWarn, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (perm.description.isNotBlank()) {
                            Text(perm.description, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            CcPrimaryButton(
                text = if (busy) "Speichert …" else "Rechte speichern",
                icon = Icons.Default.Save,
                enabled = !busy,
                onClick = { onSave(selectedIds.toList()) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
