/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import org.zeroone.support.expressive.ZeroOneExpressiveTheme

/** Wallpaper (Monet) colors driven by the shared ZeroOneExpressiveUI design system. */
@Composable
fun ZeroOneHubTheme(content: @Composable () -> Unit) {
    ZeroOneExpressiveTheme {
        // Screens that draw their own background instead of a Surface would otherwise fall back to
        // black text and icons, also in the dark theme.
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}
