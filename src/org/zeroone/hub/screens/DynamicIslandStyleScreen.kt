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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShortText
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
private const val KEY_DYNAMIC_BAR_EVENTS = "ax_dynamic_bar_events"
private const val KEY_DYNAMIC_BAR_COMPACT_NOTIFS = "ax_dynamic_bar_compact_notifications"
private const val KEY_DYNAMIC_BAR_KEYGUARD = "ax_dynamic_bar_keyguard_enabled"
private const val KEY_DYNAMIC_BAR_EXCLUDED_APPS = "ax_dynamic_bar_excluded_apps"
private const val KEY_DYNAMIC_BAR_ALERT_TIMEOUT = "ax_dynamic_bar_alert_timeout"
private const val KEY_DYNAMIC_BAR_NOTIF_STYLE = "ax_dynamic_bar_notif_style"
private const val KEY_DYNAMIC_BAR_OPEN_ANIM = "ax_dynamic_bar_open_anim"
private const val KEY_DYNAMIC_BAR_MEDIA_GESTURES = "ax_dynamic_bar_media_gestures"
private const val KEY_DYNAMIC_BAR_TORCH_SWIPE = "ax_dynamic_bar_torch_swipe"
private const val KEY_DYNAMIC_BAR_EXPRESSIVE_MEDIA = "ax_dynamic_bar_expressive_media"
private const val KEY_DYNAMIC_BAR_ALERT_CORNER = "ax_dynamic_bar_alert_corner_dp"
private const val KEY_DYNAMIC_BAR_ALERT_SHOW_ACTIONS = "ax_dynamic_bar_alert_show_actions"
private const val KEY_DYNAMIC_BAR_ALERT_SHOW_APP_NAME = "ax_dynamic_bar_alert_show_app_name"
private const val KEY_DI_ONGOING = "status_bar_dynamic_island_ongoing_activities"
private const val KEY_DI_WIDTH = "status_bar_dynamic_island_width"
private const val KEY_DI_HEIGHT_SCALE = "status_bar_dynamic_island_height_scale"
private const val KEY_DI_VERTICAL_OFFSET = "status_bar_dynamic_island_vertical_offset"

private const val DEFAULT_DI_WIDTH = 110
private const val DEFAULT_DI_HEIGHT_SCALE = 100
private const val DEFAULT_DI_VERTICAL_OFFSET = 0

private val ALERT_TIMEOUT_OPTIONS = listOf(
    2500 to "2.5s",
    3500 to "3.5s",
    4500 to "4.5s",
    6000 to "6s",
    8000 to "8s",
)

private fun readDisabledIslandEvents(cr: android.content.ContentResolver): Set<String> {
    val raw = runCatching { Settings.Secure.getString(cr, KEY_DYNAMIC_BAR_EVENTS) }.getOrNull().orEmpty()
    if (raw.isBlank()) return emptySet()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
    }.getOrDefault(emptySet())
}

private fun writeDisabledIslandEvents(cr: android.content.ContentResolver, disabled: Set<String>) {
    val arr = JSONArray()
    disabled.sorted().forEach { arr.put(it) }
    runCatching { Settings.Secure.putString(cr, KEY_DYNAMIC_BAR_EVENTS, arr.toString()) }
}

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
    IslandThemeOption(6, R.string.di_theme_liquid_acrylic, R.string.di_theme_liquid_acrylic_summary, Icons.Rounded.WaterDrop),
)

@StringRes
internal fun dynamicIslandThemeTitleRes(id: Int): Int =
    ISLAND_THEMES.firstOrNull { it.id == id }?.title ?: R.string.di_theme_obsidian

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicIslandStyleScreen(
    onOpenLiveStatus: () -> Unit,
    onOpenLyrics: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cr = context.contentResolver
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    var islandEnabled by remember {
        mutableStateOf(Settings.System.getInt(cr, KEY_DYNAMIC_ISLAND_ENABLED, 0) == 1)
    }
    var enabled by remember {
        mutableStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ENABLED, 0) == 1)
    }
    var selectedTheme by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_THEME, 0).coerceIn(0, 6))
    }
    var chipStyle by remember {
        mutableIntStateOf(Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_CHIP_STYLE, 0).coerceIn(0, 1))
    }
    var islandWidth by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_DI_WIDTH, DEFAULT_DI_WIDTH) }
                .getOrDefault(DEFAULT_DI_WIDTH)
                .coerceIn(80, 200),
        )
    }
    var islandHeightScale by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_DI_HEIGHT_SCALE, DEFAULT_DI_HEIGHT_SCALE) }
                .getOrDefault(DEFAULT_DI_HEIGHT_SCALE)
                .coerceIn(70, 140),
        )
    }
    var islandVerticalOffset by remember {
        mutableIntStateOf(
            runCatching { Settings.System.getInt(cr, KEY_DI_VERTICAL_OFFSET, DEFAULT_DI_VERTICAL_OFFSET) }
                .getOrDefault(DEFAULT_DI_VERTICAL_OFFSET)
                .coerceIn(-100, 100),
        )
    }
    var disabledEvents by remember { mutableStateOf(readDisabledIslandEvents(cr)) }
    var notifAlertsEnabled by remember { mutableStateOf("notification" !in disabledEvents) }
    var ongoingEnabled by remember {
        mutableStateOf(
            "promoted_ongoing" !in disabledEvents &&
                runCatching { Settings.System.getInt(cr, KEY_DI_ONGOING, 1) == 1 }.getOrDefault(true),
        )
    }
    var compactNotifs by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_COMPACT_NOTIFS, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var keyguardEnabled by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_KEYGUARD, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var alertTimeoutMs by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ALERT_TIMEOUT, 4500) }
                .getOrDefault(4500)
                .coerceIn(2000, 10000),
        )
    }
    var notifStyle by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_NOTIF_STYLE, 0) }
                .getOrDefault(0)
                .coerceIn(0, 4),
        )
    }
    var openAnimStyle by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_OPEN_ANIM, 0) }
                .getOrDefault(0)
                .coerceIn(0, 2),
        )
    }
    var mediaGestures by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_MEDIA_GESTURES, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var torchSwipeDim by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_TORCH_SWIPE, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var expressiveMedia by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_EXPRESSIVE_MEDIA, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var alertCornerDp by remember {
        val raw = runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ALERT_CORNER, -1) }.getOrDefault(-1)
        mutableIntStateOf(if (raw < 0) -1 else raw.coerceIn(8, 36))
    }
    var alertShowActions by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ALERT_SHOW_ACTIONS, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var alertShowAppName by remember {
        mutableStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_DYNAMIC_BAR_ALERT_SHOW_APP_NAME, 1) == 1 }
                .getOrDefault(true),
        )
    }
    var tripEnabled by remember { mutableStateOf("trip" !in disabledEvents) }
    var otpEnabled by remember { mutableStateOf("otp" !in disabledEvents) }
    var privacyEnabled by remember { mutableStateOf("privacy" !in disabledEvents) }
    var chargingEnabled by remember { mutableStateOf("charging" !in disabledEvents) }
    var torchEnabled by remember { mutableStateOf("torch" !in disabledEvents) }
    var excludedApps by remember {
        mutableStateOf(
            parsePipeList(
                runCatching { Settings.Secure.getString(cr, KEY_DYNAMIC_BAR_EXCLUDED_APPS) }.getOrNull(),
            ),
        )
    }
    var allApps by remember { mutableStateOf<List<SimpleAppInfo>>(emptyList()) }
    var showExcludedPicker by remember { mutableStateOf(false) }
    var previewMode by remember { mutableIntStateOf(0) } // 0 = Media, 1 = Notification

    LaunchedEffect(Unit) {
        allApps = withContext(Dispatchers.IO) { loadInstalledUserApps(context) }
    }
    val labelByPkg = remember(allApps) { allApps.associate { it.packageName to it.label } }

    fun updateExcludedApps(next: Set<String>) {
        excludedApps = next
        runCatching {
            Settings.Secure.putString(cr, KEY_DYNAMIC_BAR_EXCLUDED_APPS, serializePipeList(next))
        }
    }

    val anyActive = islandEnabled || enabled
    val hasCustomDimensions =
        islandWidth != DEFAULT_DI_WIDTH ||
            islandHeightScale != DEFAULT_DI_HEIGHT_SCALE ||
            islandVerticalOffset != DEFAULT_DI_VERTICAL_OFFSET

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
    val notifStyleChoices = listOf(
        ChoiceItem(
            value = 0,
            title = stringResource(R.string.di_notif_style_classic),
            summary = stringResource(R.string.di_notif_style_classic_summary),
            icon = Icons.Rounded.NotificationsActive,
        ),
        ChoiceItem(
            value = 1,
            title = stringResource(R.string.di_notif_style_expressive),
            summary = stringResource(R.string.di_notif_style_expressive_summary),
            icon = Icons.Rounded.AutoAwesome,
        ),
        ChoiceItem(
            value = 2,
            title = stringResource(R.string.di_notif_style_glass),
            summary = stringResource(R.string.di_notif_style_glass_summary),
            icon = Icons.Rounded.BlurOn,
        ),
        ChoiceItem(
            value = 3,
            title = stringResource(R.string.di_notif_style_ticker),
            summary = stringResource(R.string.di_notif_style_ticker_summary),
            icon = Icons.Rounded.ShortText,
        ),
        ChoiceItem(
            value = 4,
            title = stringResource(R.string.di_notif_style_split),
            summary = stringResource(R.string.di_notif_style_split_summary),
            icon = Icons.Rounded.ChatBubbleOutline,
        ),
    )
    val openAnimChoices = listOf(
        ChoiceItem(
            value = 0,
            title = stringResource(R.string.di_anim_morph),
            summary = stringResource(R.string.di_anim_morph_summary),
            icon = Icons.Rounded.Animation,
        ),
        ChoiceItem(
            value = 1,
            title = stringResource(R.string.di_anim_liquid_drop),
            summary = stringResource(R.string.di_anim_liquid_drop_summary),
            icon = Icons.Rounded.WaterDrop,
        ),
        ChoiceItem(
            value = 2,
            title = stringResource(R.string.di_anim_soft_bounce),
            summary = stringResource(R.string.di_anim_soft_bounce_summary),
            icon = Icons.Rounded.AutoAwesome,
        ),
    )

    fun toggleEventKey(key: String, on: Boolean) {
        val next = if (on) disabledEvents - key else disabledEvents + key
        disabledEvents = next
        writeDisabledIslandEvents(cr, next)
    }

    HubPage(title = stringResource(R.string.di_nav_title), onBack = onBack) {
        item(key = "di_preview") {
            DynamicIslandLivePreviewCard(
                themeId = selectedTheme,
                chipStyle = chipStyle,
                previewMode = previewMode,
                notifStyle = notifStyle,
                alertCornerDp = alertCornerDp,
                alertShowActions = alertShowActions,
                alertShowAppName = alertShowAppName,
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

        // Size & Position customization for Center Dynamic Island
        item(key = "di_dimensions") {
            SettingsCard(
                title = stringResource(R.string.di_dimensions_section),
                icon = Icons.Rounded.Straighten,
                trailing = if (islandEnabled && hasCustomDimensions) {
                    {
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                islandWidth = DEFAULT_DI_WIDTH
                                islandHeightScale = DEFAULT_DI_HEIGHT_SCALE
                                islandVerticalOffset = DEFAULT_DI_VERTICAL_OFFSET
                                runCatching {
                                    Settings.System.putInt(cr, KEY_DI_WIDTH, DEFAULT_DI_WIDTH)
                                    Settings.System.putInt(cr, KEY_DI_HEIGHT_SCALE, DEFAULT_DI_HEIGHT_SCALE)
                                    Settings.System.putInt(cr, KEY_DI_VERTICAL_OFFSET, DEFAULT_DI_VERTICAL_OFFSET)
                                }
                            },
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.di_reset_dimensions),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSecondaryContainer,
                                )
                            }
                        }
                    }
                } else null,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (islandEnabled) 1f else 0.48f)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.di_width_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${islandWidth} dp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = islandWidth.toFloat(),
                        onValueChange = { raw ->
                            islandWidth = ((raw / 5f).roundToInt() * 5).coerceIn(80, 200)
                        },
                        onValueChangeFinished = {
                            runCatching { Settings.System.putInt(cr, KEY_DI_WIDTH, islandWidth) }
                        },
                        valueRange = 80f..200f,
                        enabled = islandEnabled,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.di_height_scale_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${islandHeightScale}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = islandHeightScale.toFloat(),
                        onValueChange = { raw ->
                            islandHeightScale = ((raw / 5f).roundToInt() * 5).coerceIn(70, 140)
                        },
                        onValueChangeFinished = {
                            runCatching {
                                Settings.System.putInt(cr, KEY_DI_HEIGHT_SCALE, islandHeightScale)
                            }
                        },
                        valueRange = 70f..140f,
                        enabled = islandEnabled,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.di_vertical_offset_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (islandVerticalOffset > 0) "+${islandVerticalOffset}%" else "${islandVerticalOffset}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = islandVerticalOffset.toFloat(),
                        onValueChange = { raw ->
                            islandVerticalOffset = ((raw / 5f).roundToInt() * 5).coerceIn(-100, 100)
                        },
                        onValueChangeFinished = {
                            runCatching {
                                Settings.System.putInt(cr, KEY_DI_VERTICAL_OFFSET, islandVerticalOffset)
                            }
                        },
                        valueRange = -100f..100f,
                        enabled = islandEnabled,
                    )
                }
            }
        }

        // Notifications & Heads-Up Studio (5 variants + full customization)
        item(key = "di_notif_studio") {
            SettingsCard(
                title = stringResource(R.string.di_notif_studio_section),
                icon = Icons.Rounded.Style,
                trailing = if (alertCornerDp >= 0) {
                    {
                        Surface(
                            onClick = {
                                haptic(Haptic.CLICK)
                                alertCornerDp = -1
                                runCatching {
                                    Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ALERT_CORNER, -1)
                                }
                            },
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.di_reset_dimensions),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSecondaryContainer,
                                )
                            }
                        }
                    }
                } else null,
            ) {
                ChoiceList(
                    choices = notifStyleChoices,
                    selected = notifStyle,
                    onSelect = { style ->
                        notifStyle = style
                        previewMode = 1
                        runCatching { Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_NOTIF_STYLE, style) }
                    },
                )
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (anyActive && notifAlertsEnabled) 1f else 0.48f)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.di_alert_corner_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (alertCornerDp < 0) stringResource(R.string.di_alert_corner_auto) else "${alertCornerDp} dp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = (if (alertCornerDp < 0) 28 else alertCornerDp).toFloat(),
                        onValueChange = { raw ->
                            alertCornerDp = ((raw / 2f).roundToInt() * 2).coerceIn(8, 36)
                            previewMode = 1
                        },
                        onValueChangeFinished = {
                            runCatching { Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ALERT_CORNER, alertCornerDp) }
                        },
                        valueRange = 8f..36f,
                        enabled = anyActive && notifAlertsEnabled,
                    )
                }
                SettingSwitch(
                    title = stringResource(R.string.di_alert_show_actions_title),
                    subtitle = stringResource(R.string.di_alert_show_actions_summary),
                    checked = alertShowActions,
                    enabled = anyActive && notifAlertsEnabled,
                    onCheckedChange = { on ->
                        alertShowActions = on
                        previewMode = 1
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ALERT_SHOW_ACTIONS, if (on) 1 else 0)
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_alert_show_app_name_title),
                    subtitle = stringResource(R.string.di_alert_show_app_name_summary),
                    checked = alertShowAppName,
                    enabled = anyActive && notifAlertsEnabled,
                    onCheckedChange = { on ->
                        alertShowAppName = on
                        previewMode = 1
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ALERT_SHOW_APP_NAME, if (on) 1 else 0)
                        }
                    },
                )
            }
        }

        // Open Animation & Pill Gestures
        item(key = "di_motion_gestures") {
            SettingsCard(
                title = stringResource(R.string.di_motion_gestures_section),
                icon = Icons.Rounded.Gesture,
            ) {
                ChoiceList(
                    choices = openAnimChoices,
                    selected = openAnimStyle,
                    onSelect = { style ->
                        openAnimStyle = style
                        runCatching { Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_OPEN_ANIM, style) }
                    },
                )
                Spacer(Modifier.height(4.dp))
                SettingSwitch(
                    title = stringResource(R.string.di_media_gestures_title),
                    subtitle = stringResource(R.string.di_media_gestures_summary),
                    checked = mediaGestures,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        mediaGestures = on
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_MEDIA_GESTURES, if (on) 1 else 0)
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_torch_swipe_title),
                    subtitle = stringResource(R.string.di_torch_swipe_summary),
                    checked = torchSwipeDim,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        torchSwipeDim = on
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_TORCH_SWIPE, if (on) 1 else 0)
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_expressive_media_title),
                    subtitle = stringResource(R.string.di_expressive_media_summary),
                    checked = expressiveMedia,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        expressiveMedia = on
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_EXPRESSIVE_MEDIA, if (on) 1 else 0)
                        }
                    },
                )
            }
        }

        // Smart Activity Modules (Rides, Universal OTP, Privacy, Charging Watt/Temp, Torch)
        item(key = "di_modules") {
            SettingsCard(
                title = stringResource(R.string.di_modules_section),
                icon = Icons.Rounded.Extension,
            ) {
                SettingSwitch(
                    title = stringResource(R.string.di_mod_trip_title),
                    subtitle = stringResource(R.string.di_mod_trip_summary),
                    checked = tripEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        tripEnabled = on
                        toggleEventKey("trip", on)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_mod_otp_title),
                    subtitle = stringResource(R.string.di_mod_otp_summary),
                    checked = otpEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        otpEnabled = on
                        toggleEventKey("otp", on)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_mod_privacy_title),
                    subtitle = stringResource(R.string.di_mod_privacy_summary),
                    checked = privacyEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        privacyEnabled = on
                        toggleEventKey("privacy", on)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_mod_charging_title),
                    subtitle = stringResource(R.string.di_mod_charging_summary),
                    checked = chargingEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        chargingEnabled = on
                        toggleEventKey("charging", on)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_mod_torch_title),
                    subtitle = stringResource(R.string.di_mod_torch_summary),
                    checked = torchEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        torchEnabled = on
                        toggleEventKey("torch", on)
                    },
                )
            }
        }

        // Notifications & Behavior customization
        item(key = "di_behavior") {
            SettingsCard(
                title = stringResource(R.string.di_behavior_section),
                icon = Icons.Rounded.NotificationsActive,
            ) {
                SettingSwitch(
                    title = stringResource(R.string.di_notif_alerts_title),
                    subtitle = stringResource(R.string.di_notif_alerts_summary),
                    checked = notifAlertsEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        notifAlertsEnabled = on
                        val next = if (on) disabledEvents - "notification" else disabledEvents + "notification"
                        disabledEvents = next
                        writeDisabledIslandEvents(cr, next)
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_compact_notif_title),
                    subtitle = stringResource(R.string.di_compact_notif_summary),
                    checked = compactNotifs,
                    enabled = anyActive && notifAlertsEnabled,
                    onCheckedChange = { on ->
                        compactNotifs = on
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_COMPACT_NOTIFS, if (on) 1 else 0)
                        }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_ongoing_title),
                    subtitle = stringResource(R.string.di_ongoing_summary),
                    checked = ongoingEnabled,
                    enabled = anyActive,
                    onCheckedChange = { on ->
                        ongoingEnabled = on
                        val next = if (on) disabledEvents - "promoted_ongoing" else disabledEvents + "promoted_ongoing"
                        disabledEvents = next
                        writeDisabledIslandEvents(cr, next)
                        runCatching { Settings.System.putInt(cr, KEY_DI_ONGOING, if (on) 1 else 0) }
                    },
                )
                SettingSwitch(
                    title = stringResource(R.string.di_lockscreen_title),
                    subtitle = stringResource(R.string.di_lockscreen_summary),
                    checked = keyguardEnabled,
                    enabled = enabled,
                    onCheckedChange = { on ->
                        keyguardEnabled = on
                        runCatching {
                            Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_KEYGUARD, if (on) 1 else 0)
                        }
                    },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (anyActive && notifAlertsEnabled) 1f else 0.48f)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.di_alert_timeout_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ALERT_TIMEOUT_OPTIONS.forEach { (ms, label) ->
                            val selected = alertTimeoutMs == ms
                            Surface(
                                enabled = anyActive && notifAlertsEnabled,
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    alertTimeoutMs = ms
                                    runCatching {
                                        Settings.Secure.putInt(cr, KEY_DYNAMIC_BAR_ALERT_TIMEOUT, ms)
                                    }
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Per-App Exclusion List (e.g. Franco Kernel Manager, background monitors)
        item(key = "di_excluded_apps") {
            AppPackageFilterCard(
                sectionLabel = stringResource(R.string.di_excluded_apps_title),
                description = stringResource(R.string.di_excluded_apps_summary),
                packages = excludedApps,
                labelByPkg = labelByPkg,
                enabled = anyActive,
                onAddClick = { showExcludedPicker = true },
                onRemove = { pkg -> updateExcludedApps(excludedApps - pkg) },
            )
        }
    }

    if (showExcludedPicker) {
        MultiAppPickerDialog(
            title = stringResource(R.string.di_excluded_apps_title),
            apps = allApps,
            selected = excludedApps,
            onToggle = { pkg ->
                val next = if (pkg in excludedApps) excludedApps - pkg else excludedApps + pkg
                updateExcludedApps(next)
            },
            onDismiss = { showExcludedPicker = false },
        )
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
        6 -> PreviewIslandPalette(
            bg = Color(0xD80B0D16),
            onCard = Color(0xFFF8FAFF),
            secondary = Color(0xB8F0F4FF),
            pillBg = Color.White.copy(alpha = 0.14f),
            btnBg = Color.White.copy(alpha = 0.14f),
            borderColor = Color.White.copy(alpha = 0.46f),
            borderWidth = 1.15.dp,
            auraAlpha = 0.42f,
            cornerRadius = 30.dp,
            chipFill = lerp(Color(0xD60C0E16), accent, 0.22f),
            chipBorder = Color.White.copy(alpha = 0.44f),
            chipContent = Color.White,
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
    notifStyle: Int = 0,
    alertCornerDp: Int = -1,
    alertShowActions: Boolean = true,
    alertShowAppName: Boolean = true,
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
    val effectiveCorner =
        if (previewMode == 1 && alertCornerDp >= 0) alertCornerDp.dp
        else if (previewMode == 1 && notifStyle == 3) 26.dp
        else palette.cornerRadius
    val capsuleShape = RoundedCornerShape(effectiveCorner)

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
            val isSplitNotifPreview = previewMode == 1 && notifStyle == 4
            if (isSplitNotifPreview) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(animatedBg)
                            .border(1.5.dp, accent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(capsuleShape)
                            .background(animatedBg)
                            .then(
                                if (palette.borderColor != null && palette.borderWidth > 0.dp) {
                                    Modifier.border(palette.borderWidth, palette.borderColor, capsuleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Nadia Putri",
                                        color = animatedText,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                    if (alertShowAppName) {
                                        Text(
                                            text = "Messages",
                                            color = palette.secondary,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.di_preview_notif_body),
                                    color = palette.secondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (alertShowActions) {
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
                }
            } else {
            val notifBgOverride = when {
                previewMode != 1 -> animatedBg
                notifStyle == 1 -> lerp(animatedBg, accent, 0.22f)
                notifStyle == 2 -> Color(0xB8141722)
                else -> animatedBg
            }
            val notifBorderOverride = when {
                previewMode != 1 -> palette.borderColor
                notifStyle == 1 -> accent.copy(alpha = 0.55f)
                notifStyle == 2 -> Color.White.copy(alpha = 0.45f)
                else -> palette.borderColor
            }
            val notifBorderWidth = when {
                previewMode == 1 && (notifStyle == 1 || notifStyle == 2) -> 1.15.dp
                else -> palette.borderWidth
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(capsuleShape)
                    .background(notifBgOverride)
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
                        if (notifBorderOverride != null && notifBorderWidth > 0.dp) {
                            Modifier.border(
                                width = notifBorderWidth,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        notifBorderOverride,
                                        notifBorderOverride.copy(alpha = notifBorderOverride.alpha * 0.35f),
                                    ),
                                ),
                                shape = capsuleShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(
                        horizontal = if (previewMode == 1 && notifStyle == 3) 12.dp else 16.dp,
                        vertical = if (previewMode == 1 && notifStyle == 3) 8.dp else 14.dp,
                    ),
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
                } else if (notifStyle == 3) {
                    // Minimal Ticker preview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = "Nadia",
                            color = animatedText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.di_preview_notif_body),
                            color = palette.secondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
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
                                .size(if (notifStyle == 1) 44.dp else 40.dp)
                                .clip(RoundedCornerShape(if (notifStyle == 1) 16.dp else 13.dp))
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Nadia Putri",
                                    color = animatedText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                if (alertShowAppName) {
                                    Text(
                                        text = "Messages",
                                        color = palette.secondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.di_preview_notif_body),
                                color = palette.secondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (alertShowActions) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (notifStyle == 1) accent else palette.pillBg)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.di_preview_reply),
                                    color = if (notifStyle == 1) Color.White else animatedText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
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
