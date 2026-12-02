/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.zeroone.hub.R
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.NavRow
import org.zeroone.hub.ui.SettingSwitch
import org.zeroone.hub.ui.SettingsCard
import org.zeroone.hub.ui.rememberHaptic

internal const val KEY_DYNAMIC_ISLAND_ENABLED = "status_bar_show_dynamic_island"
internal const val KEY_DYNAMIC_BAR_ENABLED = "ax_dynamic_bar_enabled"
internal const val KEY_DYNAMIC_BAR_THEME = "ax_dynamic_bar_theme"
private const val KEY_DYNAMIC_BAR_CHIP_STYLE = "ax_dynamic_bar_chip_style"

private data class IslandThemeOption(
    val id: Int,
    @StringRes val title: Int,
    @StringRes val summary: Int,
    val icon: ImageVector,
)

private val ISLAND_THEMES = listOf(
    IslandThemeOption(0, R.string.di_theme_obsidian, R.string.di_theme_obsidian_summary, Icons.Rounded.AutoAwesome),
    IslandThemeOption(1, R.string.di_theme_liquid_glass, R.string.di_theme_liquid_glass_summary, Icons.Rounded.BlurOn),
    IslandThemeOption(2, R.string.di_theme_material_you, R.string.di_theme_material_you_summary, Icons.Rounded.Palette),
    IslandThemeOption(3, R.string.di_theme_hyperos, R.string.di_theme_hyperos_summary, Icons.Rounded.Layers),
    IslandThemeOption(4, R.string.di_theme_neon_glow, R.string.di_theme_neon_glow_summary, Icons.Rounded.Bolt),
    IslandThemeOption(5, R.string.di_theme_minimal_light, R.string.di_theme_minimal_light_summary, Icons.Rounded.LightMode),
)

@StringRes
internal fun dynamicIslandThemeTitleRes(id: Int): Int =
    ISLAND_THEMES.firstOrNull { it.id == id }?.title ?: R.string.di_theme_obsidian

@Composable
fun DynamicIslandStyleScreen(
    onOpenLiveStatus: () -> Unit,
    onOpenLyrics: () -> Unit = {},
    onBack: () -> Unit,
) {
    val cr = LocalContext.current.contentResolver
    var islandEnabled by remember {
        mutableStateOf(Settings.System.getInt(cr, KEY_DYNAMIC_ISLAND_ENABLED, 0) == 1)
    }
    var enabled by remember {
        mutableStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ENABLED, 0) == 1)
    }
    var selectedTheme by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_THEME, 0).coerceIn(0, 5))
    }
    var chipStyle by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_CHIP_STYLE, 0).coerceIn(0, 1))
    }
    var previewMode by remember { mutableIntStateOf(0) } // 0 = Media, 1 = Notification

    val themeChoices = ISLAND_THEMES.map { opt ->
        ChoiceItem(
            value = opt.id,
            title = stringResource(opt.title),
            summary = stringResource(opt.summary),
            icon = opt.icon,
        )
    }
    val chipStyleChoices = listOf(
        ChoiceItem(
            value = 0,
            title = stringResource(R.string.di_chip_pill),
            summary = stringResource(R.string.di_chip_pill_summary),
            icon = Icons.Rounded.Crop169,
        ),
        ChoiceItem(
            value = 1,
            title = stringResource(R.string.di_chip_circle),
            summary = stringResource(R.string.di_chip_circle_summary),
            icon = Icons.Rounded.RadioButtonChecked,
        ),
    )

    HubPage(title = stringResource(R.string.di_nav_title), onBack = onBack) {
        item(key = "di_preview") {
            DynamicIslandLivePreviewCard(
                themeId = selectedTheme,
                chipStyle = chipStyle,
                previewMode = previewMode,
                onPreviewModeChange = { previewMode = it },
            )
        }

        item(key = "di_themes") {
            SettingsCard(
                title = stringResource(R.string.di_theme_section),
                icon = Icons.Rounded.Palette,
            ) {
                ChoiceList(
                    choices = themeChoices,
                    selected = selectedTheme,
                    onSelect = { id ->
                        selectedTheme = id
                        Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_THEME, id)
                    },
                )
            }
        }

        item(key = "di_controls") {
            SettingsCard(
                title = stringResource(R.string.di_controls_section),
                icon = Icons.Rounded.Tune,
            ) {
                SettingSwitch(
                    title = stringResource(R.string.di_enable_island_title),
                    subtitle = stringResource(R.string.di_enable_island_summary),
                    checked = islandEnabled,
                    onCheckedChange = { on ->
                        islandEnabled = on
                        Settings.System.putInt(cr, KEY_DYNAMIC_ISLAND_ENABLED, if (on) 1 else 0)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_enable_title),
                    subtitle = stringResource(R.string.di_enable_summary),
                    checked = enabled,
                    onCheckedChange = { on ->
                        enabled = on
                        Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ENABLED, if (on) 1 else 0)
                    },
                )
                Spacer(Modifier.height(4.dp))
                ChoiceList(
                    choices = chipStyleChoices,
                    selected = chipStyle,
                    onSelect = { style ->
                        chipStyle = style
                        Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_CHIP_STYLE, style)
                    },
                )
                Spacer(Modifier.height(4.dp))
                NavRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = stringResource(R.string.di_manage_events_title),
                    summary = stringResource(R.string.di_manage_events_summary),
                    onClick = onOpenLiveStatus,
                )
                NavRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.lyrics_title),
                    summary = stringResource(R.string.lyrics_summary),
                    onClick = onOpenLyrics,
                )
            }
        }
    }
}

private data class PreviewIslandPalette(
    val bg: Color,
    val onCard: Color,
    val secondary: Color,
    val pillBg: Color,
    val btnBg: Color,
    val borderColor: Color?,
    val borderWidth: Dp,
    val auraAlpha: Float,
    val cornerRadius: Dp,
    val chipFill: Color,
    val chipBorder: Color?,
    val chipContent: Color,
)

@Composable
private fun previewPaletteFor(themeId: Int, accent: Color): PreviewIslandPalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    return when (themeId) {
        1 -> if (isDark) {
            PreviewIslandPalette(
                bg = Color(0xC210141D),
                onCard = Color(0xFFF6F9FF),
                secondary = Color(0xB8F6F9FF),
                pillBg = Color.White.copy(alpha = 0.14f),
                btnBg = Color.White.copy(alpha = 0.12f),
                borderColor = Color.White.copy(alpha = 0.24f),
                borderWidth = 1.dp,
                auraAlpha = 0.18f,
                cornerRadius = 30.dp,
                chipFill = lerp(Color(0xD6121722), accent, 0.18f),
                chipBorder = Color.White.copy(alpha = 0.24f),
                chipContent = Color.White,
            )
        } else {
            PreviewIslandPalette(
                bg = Color(0xD9F4F7FC),
                onCard = Color(0xFF121620),
                secondary = Color(0xA8121620),
                pillBg = Color.Black.copy(alpha = 0.08f),
                btnBg = Color.Black.copy(alpha = 0.07f),
                borderColor = Color.White.copy(alpha = 0.76f),
                borderWidth = 1.dp,
                auraAlpha = 0.14f,
                cornerRadius = 30.dp,
                chipFill = lerp(Color(0xE0F2F6FC), accent, 0.14f),
                chipBorder = Color.White.copy(alpha = 0.72f),
                chipContent = Color(0xFF121620),
            )
        }
        2 -> PreviewIslandPalette(
            bg = scheme.surfaceContainerHigh,
            onCard = scheme.onSurface,
            secondary = scheme.onSurfaceVariant,
            pillBg = scheme.secondaryContainer.copy(alpha = 0.70f),
            btnBg = scheme.surfaceContainerHighest,
            borderColor = null,
            borderWidth = 0.dp,
            auraAlpha = 0.10f,
            cornerRadius = 26.dp,
            chipFill = lerp(scheme.surfaceContainerHigh, accent, 0.24f),
            chipBorder = null,
            chipContent = scheme.onSurface,
        )
        3 -> if (isDark) {
            PreviewIslandPalette(
                bg = Color(0xCC16181E),
                onCard = Color(0xFFF7F8FA),
                secondary = Color(0xA8F7F8FA),
                pillBg = Color.White.copy(alpha = 0.12f),
                btnBg = Color.White.copy(alpha = 0.10f),
                borderColor = null,
                borderWidth = 0.dp,
                auraAlpha = 0f,
                cornerRadius = 28.dp,
                chipFill = Color(0xD916181E),
                chipBorder = null,
                chipContent = Color.White,
            )
        } else {
            PreviewIslandPalette(
                bg = Color(0xDCF4F6FA),
                onCard = Color(0xFF151821),
                secondary = Color(0x9E151821),
                pillBg = Color.Black.copy(alpha = 0.08f),
                btnBg = Color.Black.copy(alpha = 0.07f),
                borderColor = null,
                borderWidth = 0.dp,
                auraAlpha = 0f,
                cornerRadius = 28.dp,
                chipFill = Color(0xE8F4F6FA),
                chipBorder = null,
                chipContent = Color(0xFF151821),
            )
        }
        4 -> PreviewIslandPalette(
            bg = Color(0xFF000000),
            onCard = Color.White,
            secondary = Color(0xB3F0F4FF),
            pillBg = Color.White.copy(alpha = 0.12f),
            btnBg = Color.White.copy(alpha = 0.10f),
            borderColor = accent.copy(alpha = 0.80f),
            borderWidth = 1.25.dp,
            auraAlpha = 0.38f,
            cornerRadius = 32.dp,
            chipFill = lerp(Color(0xFF000000), accent, 0.14f),
            chipBorder = accent.copy(alpha = 0.80f),
            chipContent = Color.White,
        )
        5 -> PreviewIslandPalette(
            bg = Color(0xFFF8F9FC),
            onCard = Color(0xFF141720),
            secondary = Color(0x9E141720),
            pillBg = Color.Black.copy(alpha = 0.07f),
            btnBg = Color.Black.copy(alpha = 0.06f),
            borderColor = Color.Black.copy(alpha = 0.08f),
            borderWidth = 0.75.dp,
            auraAlpha = 0f,
            cornerRadius = 26.dp,
            chipFill = lerp(Color(0xFFF8F9FC), accent, 0.10f),
            chipBorder = Color.Black.copy(alpha = 0.08f),
            chipContent = Color(0xFF141720),
        )
        else -> PreviewIslandPalette(
            bg = Color(0xFF06070A),
            onCard = Color(0xFFF6F8FF),
            secondary = Color(0xA6F6F8FF),
            pillBg = Color.White.copy(alpha = 0.11f),
            btnBg = Color.White.copy(alpha = 0.09f),
            borderColor = Color.White.copy(alpha = 0.09f),
            borderWidth = 1.dp,
            auraAlpha = 0.24f,
            cornerRadius = 32.dp,
            chipFill = lerp(Color(0xFF0A0D14), accent, 0.16f),
            chipBorder = Color.White.copy(alpha = 0.14f),
            chipContent = Color.White,
        )
    }
}

@Composable
private fun DynamicIslandLivePreviewCard(
    themeId: Int,
    chipStyle: Int,
    previewMode: Int,
    onPreviewModeChange: (Int) -> Unit,
) {
    val haptic = rememberHaptic()
    val accent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.tertiary
    val palette = previewPaletteFor(themeId, accent)
    val animatedBg by animateColorAsState(palette.bg, tween(220), label = "di_prev_bg")
    val animatedText by animateColorAsState(palette.onCard, tween(220), label = "di_prev_fg")
    val animatedChip by animateColorAsState(palette.chipFill, tween(220), label = "di_prev_chip")

    val stageShape = RoundedCornerShape(28.dp)
    val capsuleShape = RoundedCornerShape(palette.cornerRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(stageShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        lerp(Color(0xFF172033), accent, 0.36f),
                        lerp(Color(0xFF1E1A2E), secondaryAccent, 0.30f),
                        lerp(Color(0xFF111622), accent, 0.22f),
                    ),
                ),
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Mock status bar with Dynamic Island pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "9:41",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    // Status bar Dynamic Island pill / circle preview
                    if (chipStyle == 1) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(animatedChip)
                                .then(
                                    if (palette.chipBorder != null) {
                                        Modifier.border(0.75.dp, palette.chipBorder, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (previewMode == 0) Icons.Rounded.MusicNote else Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = palette.chipContent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .height(24.dp)
                                .clip(CircleShape)
                                .background(animatedChip)
                                .then(
                                    if (palette.chipBorder != null) {
                                        Modifier.border(0.75.dp, palette.chipBorder, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (previewMode == 0) Icons.Rounded.MusicNote else Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = palette.chipContent,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (previewMode == 0) "Midnight" else "2m",
                                color = palette.chipContent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = "5G  88%",
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            // Expanded Dynamic Island preview capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(capsuleShape)
                    .background(animatedBg)
                    .then(
                        if (palette.auraAlpha > 0f) {
                            Modifier.drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(accent.copy(alpha = palette.auraAlpha), Color.Transparent),
                                        center = Offset(size.width * 0.22f, 0f),
                                        radius = size.width * 0.65f,
                                    ),
                                    radius = size.width * 0.65f,
                                    center = Offset(size.width * 0.22f, 0f),
                                )
                            }
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (palette.borderColor != null && palette.borderWidth > 0.dp) {
                            Modifier.border(
                                width = palette.borderWidth,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        palette.borderColor,
                                        palette.borderColor.copy(alpha = palette.borderColor.alpha * 0.35f),
                                    ),
                                ),
                                shape = capsuleShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (previewMode == 0) {
                    // Expanded Media preview
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accent, secondaryAccent),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Midnight City",
                                    color = animatedText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "M83 • Hurry Up, We're Dreaming",
                                    color = palette.secondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.pillBg)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "Buds",
                                    color = animatedText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            PreviewCircleBtn(palette.btnBg, animatedText, Icons.Rounded.SkipPrevious, 34.dp)
                            PreviewCircleBtn(accent, Color.White, Icons.Rounded.PlayArrow, 40.dp)
                            PreviewCircleBtn(palette.btnBg, animatedText, Icons.Rounded.SkipNext, 34.dp)
                        }
                    }
                } else {
                    // Expanded Notification Alert preview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ZeroOne OS",
                                color = animatedText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                text = stringResource(R.string.di_preview_notif_body),
                                color = palette.secondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.pillBg)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.di_preview_reply),
                                color = animatedText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Mode switcher chips (Media / Notification)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviewModeChip(
                    label = stringResource(R.string.di_preview_media),
                    selected = previewMode == 0,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onPreviewModeChange(0)
                    },
                )
                PreviewModeChip(
                    label = stringResource(R.string.di_preview_notif),
                    selected = previewMode == 1,
                    onClick = {
                        haptic(Haptic.CLICK)
                        onPreviewModeChange(1)
                    },
                )
            }
        }
    }
}

@Composable
private fun PreviewCircleBtn(bg: Color, fg: Color, icon: ImageVector, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
private fun PreviewModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
