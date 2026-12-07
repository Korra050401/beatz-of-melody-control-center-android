package de.beatzofmelody.controlcenter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.beatzofmelody.controlcenter.ui.components.CcCosmicBackground
import de.beatzofmelody.controlcenter.ui.components.CcGlassCard
import de.beatzofmelody.controlcenter.ui.components.CcNoticeBanner
import de.beatzofmelody.controlcenter.ui.components.CcPrimaryButton
import de.beatzofmelody.controlcenter.ui.components.CcTextField
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState

@Composable
fun LoginScreen(
    state: ControlCenterUiState,
    onLogin: (identifier: String, password: String, rememberMe: Boolean) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        CcCosmicBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CcGlassCard(
                modifier = Modifier.widthIn(max = 460.dp),
                borderColor = BomColors.BorderGlow
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BomColors.PrimaryGradient)
                        .border(1.dp, BomColors.TextPrimary.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "B",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = BomColors.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "BEATZ OF MELODY",
                    style = MaterialTheme.typography.labelSmall,
                    color = BomColors.NeonCyan,
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Control Center",
                    style = MaterialTheme.typography.displaySmall,
                    color = BomColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Melde dich mit deinem Admin- oder berechtigten Teamkonto an.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BomColors.TextSecondary
                )

                if (!state.loginNotice.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CcNoticeBanner(text = state.loginNotice, isError = false)
                }

                if (!state.loginError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CcNoticeBanner(text = state.loginError, isError = true)
                }

                Spacer(modifier = Modifier.height(18.dp))

                CcTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = "E-Mail-Adresse oder Benutzername",
                    enabled = !state.loginBusy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                CcTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Passwort",
                    enabled = !state.loginBusy,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Passwort verbergen" else "Passwort anzeigen",
                                tint = BomColors.TextSecondary
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !state.loginBusy) { rememberMe = !rememberMe }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        enabled = !state.loginBusy,
                        colors = CheckboxDefaults.colors(
                            checkedColor = BomColors.DeepViolet,
                            checkmarkColor = BomColors.TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Angemeldet bleiben (30 Tage)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BomColors.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                CcPrimaryButton(
                    text = if (state.loginBusy) "Wird angemeldet …" else "Anmelden",
                    icon = Icons.AutoMirrored.Filled.Login,
                    enabled = !state.loginBusy && identifier.isNotBlank() && password.isNotEmpty(),
                    onClick = { onLogin(identifier, password, rememberMe) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
