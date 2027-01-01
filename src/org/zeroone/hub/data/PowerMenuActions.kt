/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.data

import android.content.Context
import com.android.internal.powermenu.PowerMenuItem
import lineageos.app.LineageGlobalActions
import lineageos.providers.LineageSettings

/**
 * What is in the power menu. The same settings as on the power menu page of the system, so that a
 * change on either of them is a change on both.
 */
internal object PowerMenuActions {
    const val SCREENSHOT = "screenshot"
    const val LOCKDOWN = "lockdown"
    const val RESTART_SYSTEM_UI = "restart_systemui"
    private const val EMERGENCY = "emergency"
    private const val AIRPLANE = "airplane"

    fun has(context: Context, action: String): Boolean =
        runCatching { LineageGlobalActions.getInstance(context).userConfigContains(action) }
            .getOrDefault(action != AIRPLANE)

    fun set(context: Context, action: String, on: Boolean) {
        runCatching { LineageGlobalActions.getInstance(context).updateUserConfig(on, action) }
    }

    fun hasAdvancedRestart(context: Context): Boolean = runCatching {
        LineageSettings.Secure.getInt(context.contentResolver, LineageSettings.Secure.ADVANCED_REBOOT, 1) == 1
    }.getOrDefault(true)

    fun setAdvancedRestart(context: Context, on: Boolean) {
        runCatching {
            LineageSettings.Secure.putInt(
                context.contentResolver, LineageSettings.Secure.ADVANCED_REBOOT, if (on) 1 else 0,
            )
        }
    }

    /** The items for a preview, in the order of the real menu. Nothing happens when they are chosen. */
    fun previewItems(context: Context): List<PowerMenuItem> = buildList {
        fun add(kind: Int, label: String) = add(PowerMenuItem(kind, label, null, false, false))
        fun text(id: Int) = context.getString(id)
        if (has(context, EMERGENCY)) add(PowerMenuItem.EMERGENCY, text(AndroidText.global_action_emergency))
        if (has(context, LOCKDOWN)) add(PowerMenuItem.LOCK, text(AndroidText.global_action_lockdown))
        add(PowerMenuItem.POWER_OFF, text(AndroidText.global_action_power_off))
        add(PowerMenuItem.RESTART, text(AndroidText.global_action_restart))
        if (hasAdvancedRestart(context)) {
            add(PowerMenuItem.RECOVERY, "Recovery")
            add(PowerMenuItem.BOOTLOADER, "Bootloader")
            add(PowerMenuItem.FASTBOOT, "Fastbootd")
        }
        if (has(context, SCREENSHOT)) add(PowerMenuItem.SCREENSHOT, text(AndroidText.global_action_screenshot))
        if (has(context, AIRPLANE)) {
            add(PowerMenuItem.AIRPLANE, text(AndroidText.global_actions_toggle_airplane_mode))
        }
        if (has(context, RESTART_SYSTEM_UI)) {
            add(PowerMenuItem.SYSTEM_UI, context.getString(org.zeroone.hub.R.string.pmenu_system_ui))
        }
    }
}

private typealias AndroidText = com.android.internal.R.string
