package com.example.ui.components

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.delay

/**
 * Friction guard for Strict / Hard discipline mode:
 * requires either device PIN/Biometric verification or completing a 15-second deliberate cooldown
 * before stopping the guard, clearing blocked apps, or downgrading back to Normal mode.
 */
@Composable
fun StrictGuardUnlockDialog(
    visible: Boolean,
    actionLabel: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current

    val keyguard = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val hasDeviceCredential = remember(keyguard) {
        runCatching { keyguard?.isDeviceSecure == true }.getOrDefault(false)
    }

    var secondsLeft by remember(visible, actionLabel) { mutableIntStateOf(15) }
    LaunchedEffect(visible, actionLabel) {
        secondsLeft = 15
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onUnlocked()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = palette.crimsonError)
                Text(strings.strictLockTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.strictLockDesc} ($actionLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                LinearProgressIndicator(
                    progress = { ((15 - secondsLeft) / 15f).coerceIn(0f, 1f) },
                    color = if (secondsLeft == 0) palette.emeraldSuccess else palette.amberWarning,
                    trackColor = palette.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = if (secondsLeft > 0) {
                        strings.strictLockCooldownFormat.format(secondsLeft)
                    } else {
                        strings.strictLockReady
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (secondsLeft == 0) palette.emeraldSuccess else palette.amberWarning,
                    fontWeight = FontWeight.SemiBold
                )
                if (hasDeviceCredential) {
                    CommandTonalButton(
                        text = strings.strictLockUsePinBtn,
                        icon = Icons.Default.Fingerprint,
                        accent = palette.tealPrimary,
                        onClick = {
                            @Suppress("DEPRECATION")
                            val intent = keyguard?.createConfirmDeviceCredentialIntent(
                                strings.strictLockTitle,
                                actionLabel
                            )
                            if (intent != null) {
                                runCatching { credentialLauncher.launch(intent) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            CommandPrimaryButton(
                text = if (secondsLeft > 0) "${secondsLeft}s" else strings.strictLockConfirmBtn,
                enabled = secondsLeft == 0,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUnlocked()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.proofCancelBtn)
            }
        }
    )
}
