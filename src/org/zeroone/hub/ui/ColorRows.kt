/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale
import org.zeroone.support.expressive.ZeroOneSlider

private val PALETTE = listOf(
    0xFFFF4F45, 0xFFFF7A1A, 0xFFFFA62B, 0xFFFFC02E, 0xFFFFE14D, 0xFFA8E05F,
    0xFF35D07F, 0xFF2FC4F2, 0xFF3E9BFF, 0xFF7A4DFF, 0xFFE05AC8, 0xFFFFFFFF,
).map { it.toInt() }

/** A color of the user: swatches to tap, and a slider for every hue between them. */
@Composable
fun HubColorRow(title: String, color: Int, onPick: (Int) -> Unit) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val code = String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF)
    var dragged by remember { mutableStateOf<Float?>(null) }
    val shown = dragged?.let(::hueColor) ?: color
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(code, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(Color(shown))
                    .border(1.dp, colors.outlineVariant, CircleShape),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
        ) {
            PALETTE.forEach { value ->
                val sel = value == color
                val name = "$title, " + String.format(Locale.ROOT, "#%06X", value and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { haptic(Haptic.CLICK); onPick(value) }
                        .semantics {
                            role = Role.RadioButton
                            selected = sel
                            contentDescription = name
                        }
                        .border(2.dp, if (sel) colors.primary else Color.Transparent, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color(value))
                        .border(1.dp, colors.outlineVariant, CircleShape),
                )
            }
        }
        ZeroOneSlider(
            value = dragged ?: hueOf(color),
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let { onPick(hueColor(it)) }
                dragged = null
            },
            valueRange = 0f..359f,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { contentDescription = title },
        )
    }
}

private fun hueOf(color: Int): Float =
    FloatArray(3).also { AndroidColor.colorToHSV(color, it) }[0].coerceIn(0f, 359f)

private fun hueColor(hue: Float): Int = AndroidColor.HSVToColor(floatArrayOf(hue, 0.78f, 1f))
