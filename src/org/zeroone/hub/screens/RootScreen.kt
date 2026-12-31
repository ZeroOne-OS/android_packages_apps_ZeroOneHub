/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.RootSwitch
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.HubValueRow
import org.zeroone.hub.ui.InfoBannerCard

/** What went wrong, in words. */
private fun problem(code: String): Int = when (code) {
    "locked" -> R.string.root_error_locked
    "no_pack" -> R.string.root_error_no_pack
    "foreign" -> R.string.root_error_foreign
    "bad_image", "too_big" -> R.string.root_error_image
    "storage" -> R.string.root_error_storage
    "not_written" -> R.string.root_error_not_written
    "damaged" -> R.string.root_error_damaged
    "no_lock" -> R.string.root_error_no_lock
    else -> R.string.root_error_other
}

/** The fingerprint or the screen lock, before root goes in. */
private fun confirmIdentity(context: Context, onConfirmed: () -> Unit) {
    BiometricPrompt.Builder(context)
        .setTitle(context.getString(R.string.root_confirm_identity))
        .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
        .build()
        .authenticate(
            CancellationSignal(),
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onConfirmed()
            },
        )
}

/** Root on or off, from the next restart on. */
@Composable
fun RootScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var now by remember { mutableStateOf(RootSwitch.now()) }
    var manager by remember { mutableStateOf(RootSwitch.managerInstalled(context)) }
    var busy by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        now = RootSwitch.now()
        manager = RootSwitch.managerInstalled(context)
        onPauseOrDispose { }
    }

    fun switch(what: String) {
        if (busy) return
        busy = true
        scope.launch {
            // Also when the page is left: the answer belongs to this request
            val result = withContext(NonCancellable + Dispatchers.IO) { RootSwitch.request(what) }
            now = RootSwitch.now()
            busy = false
            if (result != RootSwitch.OK) failed = result
        }
    }

    HubPage(title = stringResource(R.string.root_title), onBack = onBack) {
        item { InfoBannerCard(stringResource(R.string.root_about), icon = Icons.Rounded.Key) }
        if (now.restart) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoBannerCard(
                        stringResource(if (now.state == RootSwitch.ON) R.string.root_restart_on else R.string.root_restart_off),
                        title = stringResource(R.string.root_restart_title),
                        icon = Icons.Rounded.RestartAlt,
                    )
                    Button(
                        onClick = { RootSwitch.restart(context) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.root_restart_now)) }
                }
            }
        }
        item {
            HubGroup(null) {
                HubToggleRow(
                    title = stringResource(R.string.root_title),
                    summary = stringResource(
                        when {
                            busy -> R.string.root_working
                            now.state == "other" -> R.string.root_state_other
                            now.started == RootSwitch.ON -> R.string.root_state_on
                            else -> R.string.root_state_off
                        },
                    ),
                    checked = now.state == RootSwitch.ON,
                    icon = Icons.Rounded.Key,
                    enabled = !busy && now.state != "other",
                ) { on -> if (on) asking = true else switch(RootSwitch.OFF) }
                HubValueRow(
                    title = stringResource(R.string.root_manager),
                    summary = stringResource(if (manager) R.string.root_manager_open else R.string.root_manager_get),
                    icon = Icons.Rounded.AdminPanelSettings,
                ) { runCatching { context.startActivity(RootSwitch.managerIntent(context)) } }
            }
        }
        item {
            HubGroup(stringResource(R.string.root_know)) {
                HubNoteRow(stringResource(R.string.root_know_update))
                HubNoteRow(stringResource(R.string.root_know_banks))
                HubNoteRow(stringResource(R.string.root_know_modules))
                HubNoteRow(stringResource(R.string.root_know_computer, RootSwitch.imageFile()))
                HubNoteRow(stringResource(R.string.root_know_lock))
            }
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.root_ask_title)) },
            text = { Text(stringResource(R.string.root_ask_text)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    if (context.getSystemService(KeyguardManager::class.java).isDeviceSecure) {
                        confirmIdentity(context) { switch(RootSwitch.ON) }
                    } else {
                        failed = "no_lock"
                    }
                }) { Text(stringResource(R.string.root_ask_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }

    failed?.let { code ->
        AlertDialog(
            onDismissRequest = { failed = null },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null) },
            title = { Text(stringResource(R.string.root_error_title)) },
            text = { Text(stringResource(problem(code), RootSwitch.imageFile())) },
            confirmButton = {
                TextButton(onClick = { failed = null }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }
}
