package com.example.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.data.local.EmergencyOverrideEntity
import com.example.data.local.FocusDatabase
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.FocusCommanderTheme
import kotlinx.coroutines.launch

class BlockedInterstitialActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val pkg = intent.getStringExtra(EXTRA_PKG).orEmpty()
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Restricted App"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Restricted under Discipline Mode"

        setContent {
            FocusCommanderTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val scope = rememberCoroutineScope()
                    var overrideReason by remember { mutableStateOf("") }
                    var confirmed by remember { mutableStateOf(false) }
                    var errorText by remember { mutableStateOf<String?>(null) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "EMERGENCY OVERRIDE AUDIT",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonError
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "App: $label",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(20.dp))
                        OutlinedTextField(
                            value = overrideReason,
                            onValueChange = {
                                overrideReason = it
                                errorText = null
                            },
                            label = { Text("Required reason for Emergency Override (min 8 chars)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("override_reason_input"),
                            minLines = 2
                        )
                        Spacer(Modifier.height(12.dp))
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = confirmed,
                                onCheckedChange = { confirmed = it },
                                modifier = Modifier.testTag("override_confirm_checkbox")
                            )
                            Text(
                                text = "I confirm this override will be permanently logged and reduce today's Focus Score.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (errorText != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = errorText!!, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@BlockedInterstitialActivity, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                )
                                finish()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("return_to_assigned_task_button")
                        ) {
                            Text("Return to Assigned Task")
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                val trimmed = overrideReason.trim()
                                if (trimmed.length < 8 || !confirmed) {
                                    errorText = "Enter a valid reason (8+ characters) and check confirmation."
                                    return@OutlinedButton
                                }
                                scope.launch {
                                    FocusDatabase.getInstance(this@BlockedInterstitialActivity)
                                        .proofAndRewardDao()
                                        .insertEmergencyOverride(
                                            EmergencyOverrideEntity(
                                                targetPackageName = pkg,
                                                targetAppLabel = label,
                                                reason = trimmed,
                                                grantedMinutes = 5
                                            )
                                        )
                                    AppMonitorService.grantTemporaryOverride(pkg, durationMinutes = 5)
                                    val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                                    if (launchIntent != null) {
                                        startActivity(launchIntent)
                                    }
                                    finish()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_emergency_override_button")
                        ) {
                            Text("Log Override & Grant 5 Min")
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_PKG = "extra_pkg"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_REASON = "extra_reason"
    }
}
