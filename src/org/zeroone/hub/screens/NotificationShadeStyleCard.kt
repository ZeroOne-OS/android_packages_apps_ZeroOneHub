/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.zeroone.hub.R
import org.zeroone.hub.ui.ChoiceItem
import org.zeroone.hub.ui.ChoiceList
import org.zeroone.hub.ui.SettingsCard

internal const val KEY_NOTIF_SHADE_STYLE = "zeroone_notif_shade_style"

/**
 * Live Notification Shade design picker shared between ZeroOne Hub's Notifications page
 * and Quick Settings page so users can match notification card appearance with any Control Center.
 */
@Composable
fun NotificationShadeStyleCard() {
    val context = LocalContext.current
    val cr = context.contentResolver
    var style by remember {
        mutableIntStateOf(
            runCatching { Settings.Secure.getInt(cr, KEY_NOTIF_SHADE_STYLE, 0) }
                .getOrDefault(0)
                .coerceIn(0, 4),
        )
    }

    val choices = listOf(
        ChoiceItem(
            0,
            stringResource(R.string.notif_style_m3_title),
            stringResource(R.string.notif_style_m3_summary),
            Icons.Rounded.AutoAwesome,
        ),
        ChoiceItem(
            1,
            stringResource(R.string.notif_style_glass_title),
            stringResource(R.string.notif_style_glass_summary),
            Icons.Rounded.BlurOn,
        ),
        ChoiceItem(
            2,
            stringResource(R.string.notif_style_hyperos_title),
            stringResource(R.string.notif_style_hyperos_summary),
            Icons.Rounded.WaterDrop,
        ),
        ChoiceItem(
            3,
            stringResource(R.string.notif_style_outline_title),
            stringResource(R.string.notif_style_outline_summary),
            Icons.Rounded.CropSquare,
        ),
        ChoiceItem(
            4,
            stringResource(R.string.notif_style_liquid_acrylic_title),
            stringResource(R.string.notif_style_liquid_acrylic_summary),
            Icons.Rounded.WaterDrop,
        ),
    )

    SettingsCard(
        title = stringResource(R.string.notif_style_section_title),
        icon = Icons.Rounded.NotificationsActive,
    ) {
        NotificationShadeLivePreview(style = style)
        Spacer(Modifier.height(10.dp))
        ChoiceList(
            choices = choices,
            selected = style,
            onSelect = { next ->
                style = next
                runCatching { Settings.Secure.putInt(cr, KEY_NOTIF_SHADE_STYLE, next) }
            },
        )
    }
}

@Composable
private fun NotificationShadeLivePreview(style: Int) {
    val isDark = isSystemInDarkTheme()
    val colors = MaterialTheme.colorScheme

    val backdropBrush = remember(isDark, colors.primaryContainer, colors.tertiaryContainer) {
        if (isDark) {
            Brush.linearGradient(
                listOf(Color(0xFF1A252C), Color(0xFF232938), Color(0xFF161C24)),
            )
        } else {
            Brush.linearGradient(
                listOf(Color(0xFFDCE5F2), Color(0xFFE7E2F4), Color(0xFFD5E1EE)),
            )
        }
    }

    val cardBg = when (style) {
        1 -> if (isDark) Color(0xAA1C222B) else Color(0xCCF5F7FC)
        2 -> if (isDark) Color(0x9E191E26) else Color(0xD8F2F5FA)
        3 -> if (isDark) Color(0x82181C24) else Color(0xB8F5F7FC)
        4 -> if (isDark) Color(0x7A211F33) else Color(0xC6FFFFFF)
        else -> colors.surfaceContainerHigh
    }
    val cardBorder: Brush? = when (style) {
        1 -> Brush.verticalGradient(
            if (isDark) listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f))
            else listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.08f)),
        )
        3 -> SolidColor(colors.primary.copy(alpha = if (isDark) 0.58f else 0.48f))
        4 -> Brush.verticalGradient(
            if (isDark) listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.36f),
            ) else listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.72f),
            ),
        )
        else -> null
    }
    val cardShape = RoundedCornerShape(22.dp)
    val titleColor = if (isDark) Color(0xFFF3F5FC) else Color(0xFF151822)
    val bodyColor = if (isDark) Color(0xFFB9C0D0) else Color(0xFF4B5262)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(backdropBrush)
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PreviewNotifRow(
                icon = Icons.Rounded.Forum,
                iconBg = Color(0xFF29A9EB),
                iconTint = Color.White,
                title = stringResource(R.string.notif_style_preview_title),
                subtitle = stringResource(R.string.notif_style_preview_body),
                cardBg = cardBg,
                cardBorder = cardBorder,
                cardShape = cardShape,
                titleColor = titleColor,
                bodyColor = bodyColor,
            )
            PreviewNotifRow(
                icon = Icons.Rounded.Usb,
                iconBg = colors.primaryContainer,
                iconTint = colors.onPrimaryContainer,
                title = stringResource(R.string.notif_style_preview_silent_title),
                subtitle = stringResource(R.string.notif_style_preview_silent_body),
                cardBg = cardBg,
                cardBorder = cardBorder,
                cardShape = cardShape,
                titleColor = titleColor,
                bodyColor = bodyColor,
            )
        }
    }
}

@Composable
private fun PreviewNotifRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    cardBg: Color,
    cardBorder: Brush?,
    cardShape: RoundedCornerShape,
    titleColor: Color,
    bodyColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBg, cardShape)
            .then(
                if (cardBorder != null) Modifier.border(1.dp, cardBorder, cardShape)
                else Modifier,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = bodyColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
