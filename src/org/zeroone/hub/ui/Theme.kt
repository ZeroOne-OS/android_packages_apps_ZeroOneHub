/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import androidx.compose.runtime.Composable
import org.zeroone.support.expressive.ZeroOneExpressiveTheme

/** Wallpaper (Monet) colors driven by the shared ZeroOneExpressiveUI design system. */
@Composable
fun ZeroOneHubTheme(content: @Composable () -> Unit) {
    ZeroOneExpressiveTheme(content = content)
}
