/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.ClipboardManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.zeroone.hub.R
import org.zeroone.hub.data.readSysInt
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubValueRow

internal const val KEY_CLIPBOARD_AUTO_CLEAR_SEC = "zeroone_clipboard_auto_clear_sec"

/** When copied text is cleared. Which apps may read it is one of the app rules. */
@Composable
fun ClipboardGuardScreen(onOpenAppRules: () -> Unit, onOpenHistory: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var clearSec by remember { mutableIntStateOf(readSysInt(context, KEY_CLIPBOARD_AUTO_CLEAR_SEC, 0)) }
    var cleared by remember { mutableStateOf(false) }

    HubPage(title = stringResource(R.string.clip2_title), onBack = onBack) {
        item(key = "clip_clear") {
            HubGroup(title = null) {
                HubChoiceRow(
                    title = stringResource(R.string.clip2_after),
                    options = listOf(
                        0 to stringResource(R.string.sec2_never),
                        30 to stringResource(R.string.clip_timeout_30s),
                        60 to stringResource(R.string.clip_timeout_60s),
                        180 to stringResource(R.string.clip_timeout_3m),
                        300 to stringResource(R.string.clip_timeout_5m),
                    ),
                    selected = clearSec,
                ) {
                    clearSec = it
                    writeSysInt(context, KEY_CLIPBOARD_AUTO_CLEAR_SEC, it)
                }
                HubValueRow(
                    stringResource(if (cleared) R.string.clip_cleared_now else R.string.clip_clear_now),
                    chevron = false,
                ) {
                    runCatching { context.getSystemService(ClipboardManager::class.java)?.clearPrimaryClip() }
                    cleared = true
                }
            }
        }
        item(key = "clip_links") {
            HubGroup(title = null) {
                HubValueRow(
                    title = stringResource(R.string.sec2_rules),
                    summary = stringResource(R.string.clip2_apps_sub),
                    icon = Icons.Rounded.Rule,
                    onClick = onOpenAppRules,
                )
                HubValueRow(
                    title = stringResource(R.string.clip_hist_title),
                    summary = stringResource(R.string.clip2_history_sub),
                    icon = Icons.Rounded.ContentPaste,
                    onClick = onOpenHistory,
                )
            }
        }
    }
}
