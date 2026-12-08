package de.beatzofmelody.controlcenter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.beatzofmelody.controlcenter.R
import de.beatzofmelody.controlcenter.ui.theme.BomColors

@Composable
fun CcCosmicBackground(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bom_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD9070811),
                            Color(0xCC0A0C18),
                            Color(0xE606070F)
                        )
                    )
                )
        )
    }
}

@Composable
fun CcGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BomColors.Border,
    containerColor: Color = BomColors.SurfaceCard,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val baseMod = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(containerColor)
        .border(BorderStroke(1.dp, borderColor), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseMod.padding(16.dp),
        content = content
    )
}

@Composable
fun CcPageIntro(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = BomColors.NeonCyan,
                letterSpacing = 1.4.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = BomColors.TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BomColors.TextSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun CcTag(
    text: String,
    accent: Color = BomColors.ElectricViolet,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.16f),
        contentColor = accent,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun CcNoticeBanner(
    text: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = if (isError) BomColors.CoralError else BomColors.LiveMint
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = accent.copy(alpha = 0.14f),
        contentColor = if (isError) Color(0xFFFFC6D7) else Color(0xFFA7F3D0),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
fun CcPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BomColors.DeepViolet,
            contentColor = BomColors.TextPrimary,
            disabledContainerColor = BomColors.Border,
            disabledContentColor = BomColors.TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CcSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BomColors.ElectricViolet.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = BomColors.SurfacePanelLight.copy(alpha = 0.7f),
            contentColor = BomColors.TextPrimary
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CcDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BomColors.CoralError.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = BomColors.CoralError.copy(alpha = 0.14f),
            contentColor = Color(0xFFFFB4C6)
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CcTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = BomColors.TextMuted) } },
        supportingText = supportingText?.let { { Text(it, color = BomColors.TextMuted) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        readOnly = readOnly,
        enabled = enabled,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BomColors.ElectricViolet,
            unfocusedBorderColor = BomColors.Border,
            focusedLabelColor = BomColors.NeonCyan,
            unfocusedLabelColor = BomColors.TextSecondary,
            cursorColor = BomColors.NeonCyan,
            focusedTextColor = BomColors.TextPrimary,
            unfocusedTextColor = BomColors.TextPrimary,
            focusedContainerColor = BomColors.BackgroundDeep.copy(alpha = 0.65f),
            unfocusedContainerColor = BomColors.BackgroundDeep.copy(alpha = 0.55f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun CcKpiCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    CcGlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = BomColors.TextSecondary)
                Text(
                    value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = BomColors.TextPrimary
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CcLoadingBox(message: String = "Wird geladen …") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = BomColors.NeonCyan)
            Spacer(modifier = Modifier.height(12.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
        }
    }
}

@Composable
fun CcEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    CcGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = BomColors.ElectricViolet, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = BomColors.TextSecondary)
        }
    }
}

@Composable
fun CcConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Löschen",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BomColors.SurfacePanel,
        titleContentColor = BomColors.TextPrimary,
        textContentColor = BomColors.TextSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) BomColors.CoralError else BomColors.DeepViolet,
                    contentColor = BomColors.TextPrimary
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen", color = BomColors.TextSecondary)
            }
        }
    )
}

@Composable
fun CcStreamKickCard(
    streamKickConfigured: Boolean,
    isSuperAdmin: Boolean,
    busy: Boolean,
    feedback: String?,
    feedbackIsError: Boolean,
    onKick: (reason: String, banDj: Boolean, onSuccess: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var reason by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var banDj by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    var showConfirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    CcGlassCard(
        modifier = modifier,
        borderColor = BomColors.CoralError.copy(alpha = 0.42f)
    ) {
        Text(
            text = "STREAM-STEUERUNG",
            style = MaterialTheme.typography.labelSmall,
            color = BomColors.CoralError,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Aktuellen Moderator kicken",
            style = MaterialTheme.typography.titleLarge,
            color = BomColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Trennt den aktuell verbundenen Moderator sofort vom Livestream, damit der AutoDJ oder der nächste Moderator übernehmen kann.",
            style = MaterialTheme.typography.bodySmall,
            color = BomColors.TextSecondary
        )

        if (!feedback.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            CcNoticeBanner(text = feedback, isError = feedbackIsError)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (streamKickConfigured) {
            CcTextField(
                value = reason,
                onValueChange = { if (it.length <= 200) reason = it },
                label = "Optionaler Grund",
                placeholder = "z. B. Schichtwechsel / Übergabe",
                enabled = !busy
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !busy) { banDj = !banDj }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = banDj,
                    onCheckedChange = { if (!busy) banDj = it },
                    enabled = !busy,
                    colors = CheckboxDefaults.colors(
                        checkedColor = BomColors.CoralError,
                        uncheckedColor = BomColors.TextSecondary,
                        checkmarkColor = BomColors.TextPrimary
                    )
                )
                Text(
                    text = "Moderator zusätzlich in dj.beatz-of-melody.de dauerhaft sperren (bis ein Admin ihn wieder aktiviert)",
                    style = MaterialTheme.typography.bodySmall,
                    color = BomColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val buttonLabel = when {
                busy && banDj -> "Wird gekickt & gesperrt …"
                busy -> "Moderator wird getrennt …"
                banDj -> "⚡ Kicken & Sperren"
                else -> "⚡ Moderator kicken"
            }

            CcDangerButton(
                text = buttonLabel,
                enabled = !busy,
                onClick = { showConfirm = true },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = if (isSuperAdmin) {
                    "Die Stream-Anbindung ist noch nicht eingerichtet. Bitte richte sie im Web Control Center unter Einstellungen → Stream-Steuerung ein."
                } else {
                    "Die Stream-Anbindung ist noch nicht eingerichtet. Bitte wende dich an den Super-Administrator."
                },
                style = MaterialTheme.typography.bodySmall,
                color = BomColors.TextMuted
            )
        }
    }

    if (showConfirm) {
        CcConfirmDialog(
            title = if (banDj) "Moderator kicken & sperren?" else "Moderator vom Stream kicken?",
            text = if (banDj) {
                "Möchtest du den aktuell verbundenen Moderator wirklich sofort vom Livestream kicken UND in dj.beatz-of-melody.de dauerhaft sperren?"
            } else {
                "Möchtest du den aktuell verbundenen Moderator wirklich sofort vom Livestream kicken (ohne dauerhafte Sperre)?"
            },
            confirmLabel = if (banDj) "Kicken & Sperren" else "Moderator kicken",
            isDestructive = true,
            onConfirm = {
                showConfirm = false
                onKick(reason, banDj) { reason = "" }
            },
            onDismiss = { showConfirm = false }
        )
    }
}
