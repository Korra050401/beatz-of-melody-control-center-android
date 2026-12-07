package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.beatzofmelody.controlcenter.ui.components.*
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun PasswordScreen(
    state: ControlCenterUiState,
    onChangePassword: (current: String, newPw: String, confirmPw: String, onSuccess: () -> Unit) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }

    val byteLength = newPassword.toByteArray(Charsets.UTF_8).size
    val validLength = newPassword.length >= 12 && byteLength <= 72
    val matches = newPassword == confirmPassword && confirmPassword.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CcPageIntro(
            eyebrow = "MEIN KONTO",
            title = "Passwort ändern",
            subtitle = "Ändere das Passwort für dein Beatz-of-Melody-Konto."
        )

        CcGlassCard(borderColor = BomColors.BorderGlow) {
            Text("Neues Passwort festlegen", style = MaterialTheme.typography.titleLarge, color = BomColors.TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Gib zuerst dein aktuelles Passwort ein. Das neue Passwort muss zwischen 12 Zeichen und 72 Bytes lang sein.",
                style = MaterialTheme.typography.bodyMedium,
                color = BomColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))

            val transform = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()
            val eyeButton: @Composable () -> Unit = {
                IconButton(onClick = { showPasswords = !showPasswords }) {
                    Icon(
                        imageVector = if (showPasswords) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = BomColors.TextSecondary
                    )
                }
            }

            CcTextField(
                value = currentPassword,
                onValueChange = { currentPassword = it },
                label = "Aktuelles Passwort",
                enabled = !state.actionBusy,
                visualTransformation = transform,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = eyeButton
            )
            Spacer(modifier = Modifier.height(12.dp))

            CcTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = "Neues Passwort",
                enabled = !state.actionBusy,
                visualTransformation = transform,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = "${newPassword.length} Zeichen · $byteLength / 72 Bytes"
            )
            Spacer(modifier = Modifier.height(12.dp))

            CcTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = "Neues Passwort wiederholen",
                enabled = !state.actionBusy,
                visualTransformation = transform,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = if (confirmPassword.isNotEmpty() && !matches) "Die Passwörter stimmen nicht überein." else null
            )

            Spacer(modifier = Modifier.height(16.dp))

            CcPrimaryButton(
                text = if (state.actionBusy) "Speichert …" else "Passwort speichern",
                icon = Icons.Default.Key,
                enabled = !state.actionBusy && currentPassword.isNotEmpty() && validLength && matches,
                onClick = {
                    onChangePassword(currentPassword, newPassword, confirmPassword) {
                        currentPassword = ""
                        newPassword = ""
                        confirmPassword = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
