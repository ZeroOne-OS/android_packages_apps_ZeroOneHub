/*
 * SPDX-FileCopyrightText: 2027 bezke
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.android.internal.graphics.EdgeLightRenderer
import com.android.internal.graphics.PoliceLight
import com.android.internal.graphics.PolicePatterns
import com.android.internal.graphics.SideLight
import org.zeroone.hub.data.FeatureSpec

// A phone that is smaller than a real one, so its light is thinner too
private const val WIDTH_DP = 140
private const val HEIGHT_DP = 300
private const val CORNER_DP = 20
private const val STROKE_SCALE = 0.4f

// One round of the designs, and how far the glow reaches: as in SystemUI's EdgeLightView
private const val CYCLE_MS = 2000L
private const val MAX_SPREAD = 0.4f

private class SideLook(val colorMode: String, val customColor: Int, val reach: Float, val duration: Int, val reverses: Boolean) {
    fun color(accent: Int): Int = if (colorMode == "custom") customColor else accent
}

private class EdgeLook(context: Context) {
    private val cr = context.contentResolver
    private val page = FeatureSpec.page(context, "edge_light")

    private fun item(key: String) =
        page?.sections?.firstNotNullOfOrNull { s -> s.items.firstOrNull { it.key == key } }

    private fun int(key: String, default: Int): Int = item(key)?.let { FeatureSpec.intValue(cr, it) } ?: default
    private fun text(key: String): String = item(key)?.let { FeatureSpec.listValue(cr, it) }.orEmpty()
    private fun color(key: String): Int = text(key).toLongOrNull()?.toInt() ?: -1
    private fun on(key: String): Boolean = item(key)?.let { FeatureSpec.switchValue(cr, it) } ?: false

    val style = text(Settings.System.EDGE_LIGHT_STYLE)
    val effect = text(Settings.System.EDGE_LIGHT_ANIMATION_EFFECT)
    val colorMode = text(Settings.System.EDGE_LIGHT_COLOR_MODE)
    val customColor = color(Settings.System.EDGE_LIGHT_CUSTOM_COLOR)
    val stroke = int(Settings.System.EDGE_LIGHT_STROKE_WIDTH, 8)
    val glow = int(Settings.System.EDGE_LIGHT_GLOW, 0)
    val speed = int(Settings.System.EDGE_LIGHT_SPEED, 100)
    val length = int(Settings.System.EDGE_LIGHT_DESIGN_LENGTH, 35)
    val size = int(Settings.System.EDGE_LIGHT_DESIGN_SIZE, 30)
    val density = int(Settings.System.EDGE_LIGHT_DESIGN_DENSITY, 50)
    val backwards = on(Settings.System.EDGE_LIGHT_BACKWARDS)
    val police = text(Settings.System.EDGE_LIGHT_POLICE_STYLE).toIntOrNull() ?: PolicePatterns.OFF
    val place = text(Settings.System.EDGE_LIGHT_POLICE_PLACE).toIntOrNull() ?: PoliceLight.PLACE_EDGES
    val policeLeft = color(Settings.System.EDGE_LIGHT_POLICE_LEFT)
    val policeRight = color(Settings.System.EDGE_LIGHT_POLICE_RIGHT)
    val sides = text(Settings.System.EDGE_LIGHT_SIDES).toIntOrNull() ?: SideLight.OFF
    val left = SideLook(
        text(Settings.System.EDGE_LIGHT_LEFT_COLOR_MODE),
        color(Settings.System.EDGE_LIGHT_LEFT_COLOR),
        int(Settings.System.EDGE_LIGHT_LEFT_REACH, 80) / 100f,
        int(Settings.System.EDGE_LIGHT_LEFT_DURATION, 2000),
        on(Settings.System.EDGE_LIGHT_LEFT_REVERSES),
    )
    val right = SideLook(
        text(Settings.System.EDGE_LIGHT_RIGHT_COLOR_MODE),
        color(Settings.System.EDGE_LIGHT_RIGHT_COLOR),
        int(Settings.System.EDGE_LIGHT_RIGHT_REACH, 80) / 100f,
        int(Settings.System.EDGE_LIGHT_RIGHT_DURATION, 2000),
        on(Settings.System.EDGE_LIGHT_RIGHT_REVERSES),
    )
}

/** A phone with the chosen edge light, drawn by the classes that SystemUI uses. */
@Composable
internal fun EdgeLightPreview(version: Int) {
    val context = LocalContext.current
    val look = remember(version) { EdgeLook(context) }
    val renderer = remember { EdgeLightRenderer() }
    val policeLight = remember { PoliceLight() }
    val sideLight = remember { SideLight() }
    val accent = MaterialTheme.colorScheme.primary.toArgb()

    var time by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameMillis {
                if (start < 0) start = it
                time = it - start
            }
        }
    }

    val shape = RoundedCornerShape(CORNER_DP.dp)
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .size(WIDTH_DP.dp, HEIGHT_DP.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .clip(shape)
                .background(Color.Black),
        ) {
            val shown = time * look.speed / 100
            val stroke = look.stroke.dp.toPx() * STROKE_SCALE
            val corner = CORNER_DP.dp.toPx()
            val sides = SideLight.isStyle(look.sides)
            if (sides) sideLight.setBounds(size.width, size.height, look.sides, look.left.reach, look.right.reach)
            drawIntoCanvas {
                if (PolicePatterns.isStyle(look.police)) {
                    policeLight.setShape(if (sides) sideLight else null)
                    policeLight.setBounds(size.width, size.height, corner, stroke, look.style != "default")
                    policeLight.setPlace(look.place)
                    policeLight.setColors(look.policeLeft, look.policeRight)
                    policeLight.setGlow(look.glow / 100f)
                    policeLight.draw(it.nativeCanvas, look.police, shown)
                } else if (sides) {
                    sideLight.draw(
                        it.nativeCanvas, shown, look.left.color(accent), look.right.color(accent),
                        look.left.duration, look.right.duration, look.left.reverses, look.right.reverses,
                    )
                } else {
                    renderer.configure(
                        look.style, look.effect, stroke, look.length, look.size, look.density,
                        if (look.backwards) 1 else 0, look.glow * MAX_SPREAD / 100f, look.glow / 100f,
                    )
                    renderer.setColor(
                        if (look.colorMode == "custom") look.customColor else accent,
                        look.colorMode == "rainbow",
                    )
                    renderer.setBounds(size.width, size.height, FloatArray(8) { corner })
                    renderer.draw(it.nativeCanvas, (shown % CYCLE_MS) / CYCLE_MS.toFloat())
                }
            }
        }
    }
}
