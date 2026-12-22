/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.tiles

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import org.zeroone.hub.R
import org.zeroone.hub.data.AdBlock

/** Quick Settings tile for ad blocking: on and off, and out of a pause. */
class AdBlockTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val s = AdBlock.current(this)
        if (s.paused()) AdBlock.pause(this, 0) else AdBlock.setOn(this, !s.on)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val s = AdBlock.current(this)
        val paused = s.paused()
        tile.label = getString(R.string.ab_title)
        tile.state = if (s.on && !paused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(
            when {
                paused -> R.string.ab_paused
                s.on -> R.string.state_on
                else -> R.string.state_off
            },
        )
        tile.updateTile()
    }
}
