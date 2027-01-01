/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.app.Dialog
import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.provider.Settings
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.android.internal.powermenu.PowerMenuItem
import com.android.internal.powermenu.PowerMenuLook
import com.android.internal.powermenu.PowerMenuView
import org.zeroone.hub.R
import org.zeroone.hub.data.PowerMenuActions
import org.zeroone.hub.data.writeSysInt
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubChoiceRow
import org.zeroone.hub.ui.HubColorRow
import org.zeroone.hub.ui.HubGroup
import org.zeroone.hub.ui.HubNoteRow
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubToggleRow
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette

private val STYLES = listOf(
    PowerMenuLook.STYLE_ANDROID to R.string.pmenu_android,
    PowerMenuLook.STYLE_SLIDER to R.string.pmenu_slider,
    PowerMenuLook.STYLE_DIAL to R.string.pmenu_dial,
    PowerMenuLook.STYLE_SIDE to R.string.pmenu_side,
    PowerMenuLook.STYLE_HOLD to R.string.pmenu_hold,
    PowerMenuLook.STYLE_SHEET to R.string.pmenu_sheet,
    PowerMenuLook.STYLE_LETTERS to R.string.pmenu_letters,
    PowerMenuLook.STYLE_CONSOLE to R.string.pmenu_console,
)

/** As wide as high as the page that the styles are drawn on. */
private const val PHONE_RATIO = 390f / 844f
private const val BLUR_RADIUS_DP = 34

/** The name of the chosen style, for the row that opens this page. */
internal fun powerMenuStyleTitle(context: Context): Int {
    val style = PowerMenuLook.read(context.contentResolver).style
    return STYLES.first { it.first == style }.second
}

/** The look of the power menu. The previews are the views that SystemUI shows. */
@Composable
fun PowerMenuScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    var look by remember { mutableStateOf(PowerMenuLook.read(context.contentResolver)) }
    // Counts the changes of the items, which are read again then
    var version by remember { mutableIntStateOf(0) }
    val items = remember(version) { PowerMenuActions.previewItems(context) }
    val wallpaper = rememberHomeWallpaper()

    fun save(key: String, value: Int) {
        writeSysInt(context, key, value)
        look = PowerMenuLook.read(context.contentResolver)
    }

    HubPage(
        title = stringResource(R.string.pmenu_title),
        onBack = onBack,
        hero = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Phone(wallpaper, Modifier.width(196.dp).aspectRatio(PHONE_RATIO)) {
                    MenuPicture(look, accent, items)
                }
                if (look.style != PowerMenuLook.STYLE_ANDROID) {
                    Button(onClick = { haptic(Haptic.CLICK); tryMenu(context, look, accent, items) }) {
                        Text(stringResource(R.string.pmenu_try))
                    }
                }
            }
        },
    ) {
        item(key = "pmenu_styles") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                STYLES.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (style, title) ->
                            StyleTile(
                                look = PowerMenuLook(style, look.background, look.color, look.confirm),
                                title = stringResource(title),
                                chosen = look.style == style,
                                accent = accent,
                                items = items,
                                modifier = Modifier.weight(1f),
                            ) {
                                haptic(Haptic.CLICK)
                                save(Settings.System.POWER_MENU_STYLE, style)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (look.style != PowerMenuLook.STYLE_ANDROID) {
            item(key = "pmenu_look") { LookOptions(look, accent, ::save) }
        }
        item(key = "pmenu_items") { ItemOptions(version) { version++ } }
    }
}

@Composable
private fun LookOptions(look: PowerMenuLook, accent: Int, save: (String, Int) -> Unit) {
    HubGroup(title = stringResource(R.string.pmenu_look)) {
        if (PowerMenuLook.hasBackground(look.style)) {
            HubChoiceRow(
                title = stringResource(R.string.pmenu_background),
                options = listOf(
                    PowerMenuLook.BACKGROUND_BLUR to stringResource(R.string.pmenu_blur),
                    PowerMenuLook.BACKGROUND_DARK to stringResource(R.string.pmenu_dark),
                    PowerMenuLook.BACKGROUND_BLACK to stringResource(R.string.pmenu_black),
                ),
                selected = look.background.coerceIn(0, 2),
            ) { save(Settings.System.POWER_MENU_BACKGROUND, it) }
        }
        HubToggleRow(
            title = stringResource(R.string.pmenu_theme_color),
            checked = look.color == 0,
        ) { save(Settings.System.POWER_MENU_COLOR, if (it) 0 else accent) }
        if (look.color != 0) {
            HubColorRow(stringResource(R.string.pmenu_color), look.color) {
                save(Settings.System.POWER_MENU_COLOR, it)
            }
        }
        if (PowerMenuLook.hasConfirm(look.style)) {
            HubToggleRow(
                title = stringResource(R.string.pmenu_confirm),
                summary = stringResource(R.string.pmenu_confirm_sub),
                checked = look.confirm,
            ) { save(Settings.System.POWER_MENU_CONFIRM, if (it) 1 else 0) }
        }
    }
}

@Composable
private fun ItemOptions(version: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    val advanced = remember(version) { PowerMenuActions.hasAdvancedRestart(context) }
    HubGroup(title = stringResource(R.string.pmenu_items)) {
        @Composable
        fun item(action: String, title: Int) {
            HubToggleRow(
                title = stringResource(title),
                checked = remember(version) { PowerMenuActions.has(context, action) },
            ) {
                PowerMenuActions.set(context, action, it)
                onChanged()
            }
        }
        item(PowerMenuActions.SCREENSHOT, R.string.pmenu_screenshot)
        item(PowerMenuActions.LOCKDOWN, R.string.pmenu_lock)
        HubToggleRow(
            title = stringResource(R.string.pmenu_advanced),
            summary = stringResource(R.string.pmenu_advanced_sub),
            checked = advanced,
        ) {
            PowerMenuActions.setAdvancedRestart(context, it)
            onChanged()
        }
        item(PowerMenuActions.RESTART_SYSTEM_UI, R.string.pmenu_restart_ui)
        HubNoteRow(stringResource(R.string.pmenu_note))
    }
}

/** A screen with the wallpaper of the user and something on it. */
@Composable
private fun Phone(wallpaper: android.graphics.Bitmap?, modifier: Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(24.dp))) {
        if (wallpaper != null) {
            Image(
                bitmap = remember(wallpaper) { wallpaper.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(colors.primary, colors.tertiary))))
        }
        content()
    }
}

/** The open menu as a still picture. */
@Composable
private fun MenuPicture(look: PowerMenuLook, accent: Int, items: List<PowerMenuItem>) {
    val dim = when {
        look.style == PowerMenuLook.STYLE_ANDROID -> 0.6f
        !PowerMenuLook.hasBackground(look.style) -> 0f
        look.background == PowerMenuLook.BACKGROUND_BLACK -> 1f
        // There is no blur in a picture, so it is a little darker instead
        else -> 0.76f
    }
    if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
    if (look.style == PowerMenuLook.STYLE_ANDROID) {
        AndroidMenu()
        return
    }
    AndroidView(
        factory = { PowerMenuView(it).apply { setPreview(true) } },
        modifier = Modifier.fillMaxSize(),
        update = {
            it.setLook(look, accent)
            it.setItems(items)
        },
    )
}

/** Four buttons on a card, which stand for the menu that Android has. */
@Composable
private fun AndroidMenu() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(0.72f).aspectRatio(1f).clip(RoundedCornerShape(percent = 12))
                .background(Color(0xFF1B1F25)).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(Color(0xFFFFDAD5), Color(0xFF2F3743), Color(0xFF2F3743), Color(0xFF2F3743))
                .chunked(2).forEach { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach {
                            Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(percent = 30)).background(it))
                        }
                    }
                }
        }
    }
}

@Composable
private fun StyleTile(
    look: PowerMenuLook,
    title: String,
    chosen: Boolean,
    accent: Int,
    items: List<PowerMenuItem>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val serene = rememberHubSerenePalette()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (chosen) serene.tonalActive else serene.card,
        contentColor = colors.onSurface,
        border = if (chosen) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.semantics { role = Role.RadioButton; selected = chosen },
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(PHONE_RATIO).clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFF26323A)),
            ) { MenuPicture(look, accent, items) }
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 7.dp, bottom = 3.dp),
            )
        }
    }
}

/** The real menu over the Hub. It answers to the finger, but only says what it would do. */
private fun tryMenu(context: Context, look: PowerMenuLook, accent: Int, items: List<PowerMenuItem>) {
    val dialog = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar)
    val view = PowerMenuView(context)
    dialog.setContentView(
        view,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
    )
    var blurs = false
    dialog.window?.apply {
        setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        setDecorFitsSystemWindows(false)
        isNavigationBarContrastEnforced = false
        attributes = attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        blurs = look.wantsBlur() && windowManager.isCrossWindowBlurEnabled
        if (blurs) {
            setBackgroundBlurRadius((BLUR_RADIUS_DP * context.resources.displayMetrics.density).toInt())
        }
    }
    view.setLook(look, accent)
    view.setItems(items)
    view.setBlurred(blurs)
    view.setListener(
        object : PowerMenuView.Listener {
            override fun onChosen(item: PowerMenuItem) {
                Toast.makeText(context, item.label, Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }

            override fun onClosed() = dialog.dismiss()
        },
    )
    dialog.show()
    view.open()
}
