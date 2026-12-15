/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.media.AudioManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lineageos.providers.LineageSettings
import org.zeroone.hub.R
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic

private const val KEY_VOLUME_PANEL_STYLE = "zeroone_volume_panel_style"

private data class VolumeStyleOption(
    val id: Int,
    @StringRes val title: Int,
    @StringRes val summary: Int,
)

private val VOLUME_STYLES = listOf(
    VolumeStyleOption(0, R.string.vol_style_stock, R.string.vol_style_stock_summary),
    VolumeStyleOption(1, R.string.vol_style_expandable, R.string.vol_style_expandable_summary),
    VolumeStyleOption(2, R.string.vol_style_oneui, R.string.vol_style_oneui_summary),
    VolumeStyleOption(3, R.string.vol_style_myui, R.string.vol_style_myui_summary),
    VolumeStyleOption(4, R.string.vol_style_coloros, R.string.vol_style_coloros_summary),
    VolumeStyleOption(5, R.string.vol_style_hyperos, R.string.vol_style_hyperos_summary),
)

private val StageGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF474E6E),
        Color(0xFF283F8C),
        Color(0xFF1F3894),
    ),
)

@Composable
fun VolumePanelStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }

    var selectedStyle by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_VOLUME_PANEL_STYLE, 0).coerceIn(0, 5))
    }
    var panelOnLeft by remember {
        mutableStateOf(
            runCatching {
                LineageSettings.Secure.getInt(
                    cr,
                    LineageSettings.Secure.VOLUME_PANEL_ON_LEFT,
                    0,
                ) != 0
            }.getOrDefault(false),
        )
    }
    var appVolumeEnabled by remember {
        mutableStateOf(
            runCatching {
                Settings.System.getInt(cr, Settings.System.SHOW_APP_VOLUME, 0) != 0
            }.getOrDefault(false),
        )
    }
    var liveCaptionButtonEnabled by remember {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(cr, Settings.Secure.ODI_CAPTIONS_VOLUME_UI_ENABLED, 0) != 0
            }.getOrDefault(false),
        )
    }

    val activeOption = VOLUME_STYLES.firstOrNull { it.id == selectedStyle } ?: VOLUME_STYLES.first()

    HubPage(title = stringResource(R.string.vol_style_title), onBack = onBack) {
        // 1. Large Hero Visual Stage (matches Screenshot 2)
        item(key = "vol_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(StageGradient),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = selectedStyle,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = tween(200))) togetherWith
                            (fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130)))
                    },
                    label = "vol_hero_style",
                ) { styleId ->
                    VolumeStyleGlyph(styleId = styleId, large = true)
                }
            }
        }

        // 2. Horizontal Selectable Style Gallery Row
        item(key = "vol_gallery") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(VOLUME_STYLES, key = { it.id }) { opt ->
                    val isSelected = opt.id == selectedStyle
                    val borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Transparent
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(82.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 82.dp, height = 96.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(StageGradient)
                                .border(
                                    width = if (isSelected) 2.2.dp else 0.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .clickable {
                                    haptic(Haptic.CLICK)
                                    selectedStyle = opt.id
                                    Settings.Secure.putInt(cr, KEY_VOLUME_PANEL_STYLE, opt.id)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            VolumeStyleGlyph(styleId = opt.id, large = false)
                        }
                        Text(
                            text = stringResource(opt.title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // 3. Active Style Summary Card
        item(key = "vol_summary") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.vol_style_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${stringResource(activeOption.title)} — ${stringResource(activeOption.summary)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 4. Live Preview Trigger & Side Placement
        item(key = "vol_controls") {
            SettingsCard(
                title = stringResource(R.string.vol_style_controls_title),
                icon = Icons.Rounded.Tune,
            ) {
                NavRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.vol_style_test_title),
                    summary = stringResource(R.string.vol_style_test_summary),
                    onClick = {
                        runCatching {
                            audioManager?.adjustStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                AudioManager.ADJUST_SAME,
                                AudioManager.FLAG_SHOW_UI,
                            )
                        }
                    },
                )
                Spacer(Modifier.height(4.dp))
                SettingSwitch(
                    title = stringResource(R.string.vol_style_left_title),
                    subtitle = stringResource(R.string.vol_style_left_summary),
                    checked = panelOnLeft,
                    onCheckedChange = { on ->
                        panelOnLeft = on
                        runCatching {
                            LineageSettings.Secure.putInt(
                                cr,
                                LineageSettings.Secure.VOLUME_PANEL_ON_LEFT,
                                if (on) 1 else 0,
                            )
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.vol_app_volume_title),
                    subtitle = stringResource(R.string.vol_app_volume_summary),
                    checked = appVolumeEnabled,
                    onCheckedChange = { on ->
                        appVolumeEnabled = on
                        runCatching {
                            Settings.System.putInt(
                                cr,
                                Settings.System.SHOW_APP_VOLUME,
                                if (on) 1 else 0,
                            )
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.vol_live_caption_title),
                    subtitle = stringResource(R.string.vol_live_caption_summary),
                    checked = liveCaptionButtonEnabled,
                    onCheckedChange = { on ->
                        liveCaptionButtonEnabled = on
                        runCatching {
                            Settings.Secure.putInt(
                                cr,
                                Settings.Secure.ODI_CAPTIONS_VOLUME_UI_ENABLED,
                                if (on) 1 else 0,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun VolumeStyleGlyph(styleId: Int, large: Boolean) {
    val scale = if (large) 1f else 0.42f
    when (styleId) {
        0 -> StockGlyph(scale)
        1 -> ExpandableGlyph(scale)
        2 -> OneUiGlyph(scale)
        3 -> MyUiGlyph(scale)
        4 -> ColorOsGlyph(scale)
        else -> HyperOsGlyph(scale)
    }
}

@Composable
private fun StockGlyph(s: Float) {
    val w = (40 * s).dp
    val h = (146 * s).dp
    Box(
        modifier = Modifier
            .size(w, h)
            .clip(RoundedCornerShape((20 * s).dp))
            .background(Color(0xFF1F2330)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = (10 * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size((10 * s).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.72f)),
            )
            Box(
                modifier = Modifier
                    .width((18 * s).dp)
                    .height((84 * s).dp)
                    .clip(RoundedCornerShape((9 * s).dp))
                    .background(Color.White.copy(alpha = 0.25f)),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                        .background(Color(0xFFD8E2FF)),
                )
            }
            Box(
                modifier = Modifier
                    .size((8 * s).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.55f)),
            )
        }
    }
}

@Composable
private fun ExpandableGlyph(s: Float) {
    val levels = listOf(0.56f, 0.42f, 0.78f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((10 * s).dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((10 * s).dp)) {
            levels.forEach { frac ->
                Box(
                    modifier = Modifier
                        .size((24 * s).dp, (108 * s).dp)
                        .clip(RoundedCornerShape((12 * s).dp))
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(frac)
                            .background(Color.White),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = (6 * s).dp)
                            .size((6 * s).dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F2330)),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy((18 * s).dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size((10 * s).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2230)),
                )
            }
        }
    }
}

@Composable
private fun OneUiGlyph(s: Float) {
    val levels = listOf(0.68f, 0.44f, 0.84f, 0.34f)
    Box(
        modifier = Modifier
            .size((156 * s).dp, (176 * s).dp)
            .clip(RoundedCornerShape((22 * s).dp))
            .background(Color(0x99959FB8))
            .padding(horizontal = (12 * s).dp, vertical = (12 * s).dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = (4 * s).dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size((36 * s).dp, (8 * s).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF282E3D)),
                )
                Box(
                    modifier = Modifier
                        .size((12 * s).dp)
                        .clip(CircleShape)
                        .background(Color(0x88384056)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                levels.forEach { frac ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((6 * s).dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size((24 * s).dp, (112 * s).dp)
                                .clip(RoundedCornerShape((12 * s).dp))
                                .background(Color.White.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(frac)
                                    .background(Color.White),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = (6 * s).dp)
                                    .size((6 * s).dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1E28)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size((14 * s).dp, (4 * s).dp)
                                .clip(CircleShape)
                                .background(Color(0xFF252A38)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyUiGlyph(s: Float) {
    val levels = listOf(0.55f, 0.78f, 0.42f, 0.66f)
    Box(
        modifier = Modifier
            .size((146 * s).dp, (160 * s).dp)
            .clip(RoundedCornerShape((20 * s).dp))
            .background(Color(0xFF1A1E29))
            .border((1 * s).dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape((20 * s).dp))
            .padding((14 * s).dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                levels.forEach { frac ->
                    val trackH = (96 * s).dp
                    Box(
                        modifier = Modifier.width((18 * s).dp).height(trackH),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width((4 * s).dp)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(frac)
                                    .background(Color(0xFF8AB4F8)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = -(trackH * frac * 0.85f))
                                .size((10 * s).dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((10 * s).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
            )
        }
    }
}

@Composable
private fun ColorOsGlyph(s: Float) {
    val levels = listOf(0.52f, 0.76f, 0.60f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((12 * s).dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((10 * s).dp)) {
            levels.forEach { frac ->
                Box(
                    modifier = Modifier
                        .size((24 * s).dp, (108 * s).dp)
                        .clip(RoundedCornerShape((8 * s).dp))
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(frac)
                            .background(Color.White),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size((22 * s).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.40f)),
        )
    }
}

@Composable
private fun HyperOsGlyph(s: Float) {
    val specs = listOf(
        0.55f to Color(0xFF7767F9),
        0.74f to Color(0xFFFF9F05),
        0.46f to Color(0xFF1DCD3A),
        0.82f to Color(0xFF3482FF),
    )
    Box(
        modifier = Modifier
            .size((154 * s).dp, (164 * s).dp)
            .clip(RoundedCornerShape((24 * s).dp))
            .background(Color(0x9916181F))
            .padding((12 * s).dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            specs.forEach { (frac, dotColor) ->
                Box(
                    modifier = Modifier
                        .size((24 * s).dp, (124 * s).dp)
                        .clip(RoundedCornerShape((12 * s).dp))
                        .background(Color.Black.copy(alpha = 0.32f)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(frac)
                            .background(Color(0xF7FFFFFF)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = (7 * s).dp)
                            .size((8 * s).dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}
