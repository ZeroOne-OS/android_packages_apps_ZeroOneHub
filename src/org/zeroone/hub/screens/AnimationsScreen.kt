/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.zeroone.hub.R
import org.zeroone.hub.data.HubSettings
import org.zeroone.hub.ui.ChoiceGrid
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.support.expressive.ConnectedSegmentedGroup

private enum class AnimStyleMode { OFF, SUBTLE, EXPRESSIVE }

@Composable
fun AnimationsScreen(onBack: () -> Unit) {
    val cr = LocalContext.current.contentResolver
    val haptic = rememberHaptic()
    var preset by remember { mutableStateOf(animPreset(HubSettings.animationPreset(cr)).key) }
    var speed by remember { mutableFloatStateOf(HubSettings.animationScale(cr)) }
    var mode by remember {
        mutableStateOf(
            when {
                speed <= 0.01f -> AnimStyleMode.OFF
                speed <= 0.6f -> AnimStyleMode.SUBTLE
                else -> AnimStyleMode.EXPRESSIVE
            },
        )
    }

    HubPage(
        title = stringResource(R.string.anim_title),
        subtitle = stringResource(R.string.hub_anim_subtitle),
        onBack = onBack,
    ) {
        // 1. Live Interactive Morphing Preview Stage
        item(key = "anim_stage") {
            LiveAnimationStage(mode = mode, speed = speed)
        }

        // 2. Three-way Connected Button Group (Off / Subtle / Expressive)
        item(key = "anim_mode_group") {
            ConnectedSegmentedGroup(
                options = listOf(
                    AnimStyleMode.OFF to stringResource(R.string.hub_anim_mode_off),
                    AnimStyleMode.SUBTLE to stringResource(R.string.hub_anim_mode_subtle),
                    AnimStyleMode.EXPRESSIVE to stringResource(R.string.hub_anim_mode_expressive),
                ),
                selected = mode,
                onSelect = { next ->
                    mode = next
                    val targetScale = when (next) {
                        AnimStyleMode.OFF -> 0f
                        AnimStyleMode.SUBTLE -> 0.5f
                        AnimStyleMode.EXPRESSIVE -> if (speed <= 0.6f) 1.0f else speed
                    }
                    if (HubSettings.setAnimationScale(cr, targetScale)) {
                        speed = targetScale
                    }
                    if (next == AnimStyleMode.SUBTLE && preset != HubSettings.PRESET_DEFAULT) {
                        if (HubSettings.setAnimationPreset(cr, HubSettings.PRESET_DEFAULT)) {
                            preset = HubSettings.PRESET_DEFAULT
                        }
                    }
                },
            )
        }

        // 3. Real System Animation Speed Slider (0.0x to 2.0x in 0.25x steps)
        item(key = "anim_speed") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.hub_anim_speed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = String.format("%.2g×", speed),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = speed,
                        onValueChange = { raw ->
                            val snapped = (raw * 4f).roundToInt() / 4f
                            if (snapped != speed) {
                                haptic(Haptic.CLICK)
                                speed = snapped
                                mode = when {
                                    snapped <= 0.01f -> AnimStyleMode.OFF
                                    snapped <= 0.6f -> AnimStyleMode.SUBTLE
                                    else -> AnimStyleMode.EXPRESSIVE
                                }
                                HubSettings.setAnimationScale(cr, snapped)
                            }
                        },
                        valueRange = 0f..2f,
                        steps = 7,
                    )
                }
            }
        }

        // 4. WMShell Transition Style Presets (all 6 real presets preserved)
        item(key = "anim_presets") {
            SettingsCard(title = stringResource(R.string.anim_style)) {
                ChoiceGrid(
                    choices = ANIM_PRESETS.map { ChoiceItem(it.key, stringResource(it.title), icon = it.icon) },
                    selected = preset,
                ) { key ->
                    if (HubSettings.setAnimationPreset(cr, key)) {
                        preset = key
                    }
                }
            }
        }

        item(key = "anim_hint") {
            InfoBannerCard(stringResource(R.string.anim_hint))
        }
    }
}

@Composable
private fun LiveAnimationStage(mode: AnimStyleMode, speed: Float) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    var step by remember { mutableIntStateOf(0) }
    val active = mode != AnimStyleMode.OFF && speed > 0.01f

    LaunchedEffect(active, speed, mode) {
        if (!active) {
            step = 0
            return@LaunchedEffect
        }
        val baseMs = (1100f * speed.coerceAtLeast(0.25f)).toLong().coerceIn(350L, 2200L)
        while (true) {
            delay(baseMs)
            step = (step + 1) % 3
        }
    }

    val damping = when (mode) {
        AnimStyleMode.EXPRESSIVE -> Spring.DampingRatioLowBouncy
        AnimStyleMode.SUBTLE -> Spring.DampingRatioNoBouncy
        AnimStyleMode.OFF -> Spring.DampingRatioNoBouncy
    }
    val stiffness = (Spring.StiffnessMediumLow / speed.coerceAtLeast(0.25f)).coerceIn(80f, 1200f)

    val rotation by animateFloatAsState(
        targetValue = when (step) {
            0 -> 45f
            1 -> 135f
            else -> 225f
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_rot",
    )
    val scale by animateFloatAsState(
        targetValue = when (step) {
            1 -> if (mode == AnimStyleMode.EXPRESSIVE) 1.12f else 1.04f
            2 -> if (mode == AnimStyleMode.EXPRESSIVE) 0.90f else 0.97f
            else -> 1f
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_scale",
    )
    val corner by animateDpAsState(
        targetValue = when (step) {
            0 -> 28.dp
            1 -> 44.dp
            else -> 18.dp
        },
        animationSpec = if (active) spring(damping, stiffness) else snap(),
        label = "stage_corner",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(32.dp))
            .clickable {
                haptic(Haptic.CLICK)
                if (active) step = (step + 1) % 3
            },
        shape = RoundedCornerShape(32.dp),
        color = colors.surfaceContainerLowest,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(corner))
                    .background(colors.primary),
            )
        }
    }
}
