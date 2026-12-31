/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.data.LockStudioStore
import org.zeroone.support.expressive.SectionTitle
import org.zeroone.support.expressive.SegmentedColumn
import org.zeroone.support.expressive.ZeroOneRow
import org.zeroone.support.expressive.ZeroOneSheet
import org.zeroone.support.expressive.ZeroOneSwitchRow

/** What Lock Studio asks about, one at a time. */
internal enum class StudioDialog { WALLPAPER, IMPORT, GALLERY, MORE, DISCARD }

/** Asks before work that cannot be brought back is thrown away. */
@Composable
internal fun DiscardDialog(@StringRes text: Int, onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.ls_discard_title)) },
        text = { Text(stringResource(text)) },
        confirmButton = { Button(onClick = onKeep) { Text(stringResource(R.string.ls_keep_editing)) } },
        dismissButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.ls_discard)) } },
    )
}

@Composable
internal fun WallpaperDialog(
    onLock: () -> Unit,
    onBoth: () -> Unit,
    onBrowse: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ls_change_lockscreen_wallpaper)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ls_wallpaper_about))
                Button(onClick = onLock, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.ls_wallpaper_lock))
                }
                FilledTonalButton(onClick = onBoth, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.ls_wallpaper_both))
                }
                FilledTonalButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.ls_browse_wallpaper_style))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ls_cancel)) } },
    )
}

/** @param onApply takes the code; false when it is not one, which the field then says */
@Composable
internal fun ImportDialog(onApply: (String) -> Boolean, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ls_import_code)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.ls_import_note))
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        wrong = false
                    },
                    placeholder = { Text("0NE1:eyJ…") },
                    isError = wrong,
                    supportingText = if (wrong) {
                        { Text(stringResource(R.string.ls_invalid_preset_code)) }
                    } else {
                        null
                    },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { wrong = !onApply(code) }, enabled = code.isNotBlank()) {
                Text(stringResource(R.string.ls_apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ls_cancel)) } },
    )
}

/** What belongs to Lock Studio as a whole, and to the style that is shown. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GallerySheet(
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    onShare: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var longPress by remember { mutableStateOf(LockStudioStore.opensWithLongPress(context)) }
    ZeroOneSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 12.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            SectionTitle(stringResource(R.string.lock_studio_title))
            SegmentedColumn {
                ZeroOneSwitchRow(
                    title = stringResource(R.string.ls_use_lock_studio),
                    summary = stringResource(
                        if (enabled) R.string.ls_use_lock_studio_summary else R.string.ls_use_lock_studio_off,
                    ),
                    checked = enabled,
                    onCheckedChange = onEnabled,
                )
                ZeroOneSwitchRow(
                    title = stringResource(R.string.ls_long_press),
                    summary = stringResource(
                        if (longPress) R.string.ls_long_press_on else R.string.ls_long_press_off,
                    ),
                    checked = longPress,
                    onCheckedChange = { on ->
                        if (LockStudioStore.setOpensWithLongPress(context, on)) longPress = on
                    },
                )
                ZeroOneRow(
                    title = stringResource(R.string.ls_share_code),
                    summary = stringResource(R.string.ls_share_about),
                    icon = Icons.Rounded.Share,
                    chevron = null,
                    onClick = onShare,
                )
                ZeroOneRow(
                    title = stringResource(R.string.ls_import_code),
                    summary = stringResource(R.string.ls_import_note),
                    icon = Icons.Rounded.Download,
                    chevron = null,
                    onClick = onImport,
                )
            }
        }
    }
}

/** What is done with a whole style, and not with one part of it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreSheet(
    onRemix: () -> Unit,
    onShare: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    ZeroOneSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 12.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
            SectionTitle(stringResource(R.string.ls_more))
            SegmentedColumn {
                ZeroOneRow(
                    title = stringResource(R.string.ls_magic_remix),
                    summary = stringResource(R.string.ls_remix_about),
                    icon = Icons.Rounded.Shuffle,
                    chevron = null,
                    onClick = onRemix,
                )
                ZeroOneRow(
                    title = stringResource(R.string.ls_share_code),
                    summary = stringResource(R.string.ls_share_about),
                    icon = Icons.Rounded.Share,
                    chevron = null,
                    onClick = onShare,
                )
                ZeroOneRow(
                    title = stringResource(R.string.ls_import_code),
                    summary = stringResource(R.string.ls_import_note),
                    icon = Icons.Rounded.Download,
                    chevron = null,
                    onClick = onImport,
                )
                ZeroOneRow(
                    title = stringResource(R.string.ls_reset_clock_to_default),
                    summary = stringResource(R.string.ls_reset_about),
                    icon = Icons.Rounded.RestartAlt,
                    chevron = null,
                    onClick = onReset,
                )
            }
        }
    }
}
