/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.tan
import kotlinx.coroutines.delay
import org.zeroone.hub.data.LockStudioConfig
import org.zeroone.hub.data.LockStudioConst

private const val PREVIEW_LIQUID_GLASS_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
        float2 p = uv * 2.0 - 1.0;
        float2 lightDir = normalize(float2(-0.55 + uTilt.x * 0.9, -0.75 + uTilt.y * 0.9));
        float sweep = dot(p, lightDir);
        float caustic = 0.5 + 0.5 * sin((uv.x * 5.2 + uv.y * 3.8 + uTilt.x * 1.4) * 3.14159);
        float rim = smoothstep(0.15, 0.95, abs(sweep));
        float spec = pow(clamp(1.0 - abs(sweep - 0.18), 0.0, 1.0), 5.0);
        float3 baseCol = mix(uTint.rgb, float3(1.0), 0.32);
        float3 chroma = float3(
            mix(baseCol.r, 1.0, spec * 0.85),
            mix(baseCol.g, uAccent.g, caustic * 0.25 + spec * 0.55),
            mix(baseCol.b, uAccent.b, rim * 0.35 + spec * 0.75)
        );
        float glassAlpha = clamp((0.46 + 0.24 * rim + 0.28 * spec) * uOpacity, 0.18, 0.96);
        return half4(half3(chroma * glassAlpha), half(glassAlpha));
    }
"""

private const val PREVIEW_GYRO_METALLIC_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
        float grain = 0.92 + 0.08 * sin(fragCoord.y * 1.85 + fragCoord.x * 0.25);
        float diag = (uv.x * 0.82 + uv.y * 0.57) - (0.48 + uTilt.x * 0.55 + uTilt.y * 0.25);
        float band1 = exp(-diag * diag * 26.0);
        float band2 = exp(-(diag - 0.22) * (diag - 0.22) * 90.0) * 0.65;
        float darkTrough = smoothstep(0.0, 0.45, abs(diag + 0.14));
        float3 shadowTone = uTint.rgb * 0.46;
        float3 midTone = mix(uTint.rgb * 0.88, uAccent.rgb * 0.72, 0.25);
        float3 col = mix(shadowTone, midTone, darkTrough) * grain;
        col = mix(col, float3(1.0), clamp(band1 * 0.92 + band2, 0.0, 1.0));
        return half4(half3(col * uOpacity), half(uOpacity));
    }
"""

private const val PREVIEW_IRIDESCENT_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    float3 spectral(float t) {
        return 0.55 + 0.45 * cos(6.28318 * (t + float3(0.0, 0.33, 0.67)));
    }

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
        float phase = uv.x * 0.65 + uv.y * 0.55 + uTilt.x * 0.42 - uTilt.y * 0.32;
        float3 rainbow = spectral(phase);
        float shimmer = pow(0.5 + 0.5 * cos((uv.x - uv.y + uTilt.x) * 8.0), 3.0);
        float3 col = mix(mix(uTint.rgb, rainbow, 0.68), float3(1.0), shimmer * 0.32);
        return half4(half3(col * uOpacity), half(uOpacity));
    }
"""

/**
 * Interactive WYSIWYG Lockscreen phone preview used in Lock Studio.
 * Uses the exact same layout, AGSL shaders, subject-cast shadow, and 3D parallax math as SystemUI.
 */
@Composable
fun LockStudioPreviewCanvas(
    config: LockStudioConfig,
    wallpaper: ImageBitmap?,
    subjectCutout: ImageBitmap?,
    aodPreview: Boolean,
    notifPreview: Boolean,
    tiltX: Float,
    tiltY: Float,
    interactiveDrag: Boolean = true,
    onDragOffset: ((newOffsetX: Float, newOffsetY: Float) -> Unit)? = null,
    onDoubleTapReset: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var isDragging by remember { mutableStateOf(false) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(config.showSeconds) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(if (config.showSeconds) 1000L else 10_000L)
        }
    }

    val dozeFactor = if (aodPreview) 1f else 0f
    val notifFadeDepth = notifPreview && config.notifBehavior != LockStudioConst.NOTIF_KEEP_DEPTH
    val compactProgress = if (notifPreview && config.notifBehavior == LockStudioConst.NOTIF_FADE_AND_COMPACT && !aodPreview) 1f else 0f
    val depthAlpha = if (!config.depthEnabled || aodPreview || notifFadeDepth) 0f else config.depthOpacity

    val (primaryArgb, secondaryArgb) = remember(config.colorMode, config.primaryColor, config.secondaryColor, context) {
        resolvePreviewColors(context, config)
    }

    val maxShiftPx = 18f * config.parallaxStrength * (1f - dozeFactor)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black)
            .onSizeChanged { canvasSize = it }
            .then(
                if (interactiveDrag && onDragOffset != null) {
                    Modifier
                        .pointerInput(config.offsetX, config.offsetY, canvasSize) {
                            var curX = config.offsetX
                            var curY = config.offsetY
                            detectDragGestures(
                                onDragStart = {
                                    curX = config.offsetX
                                    curY = config.offsetY
                                    isDragging = true
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    curX = (curX + dragAmount.x / w).coerceIn(-0.42f, 0.42f)
                                    curY = (curY + dragAmount.y / h).coerceIn(-0.38f, 0.40f)
                                    // Magnetic snap to horizontal center
                                    val snappedX = if (abs(curX) < 0.025f) 0f else curX
                                    onDragOffset(snappedX, curY)
                                },
                            )
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { onDoubleTapReset?.invoke() })
                        }
                } else {
                    Modifier
                }
            ),
    ) {
        // Layer 0: Wallpaper (or lush fallback gradient when wallpaper unavailable)
        if (!aodPreview) {
            if (wallpaper != null) {
                val bgBlur = remember(config.bgBlur) {
                    if (config.bgBlur > 0.5f) {
                        RenderEffect.createBlurEffect(
                            config.bgBlur * 0.9f,
                            config.bgBlur * 0.9f,
                            Shader.TileMode.CLAMP,
                        ).asComposeRenderEffect()
                    } else null
                }
                Image(
                    bitmap = wallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            renderEffect = bgBlur
                            scaleX = 1.06f
                            scaleY = 1.06f
                            translationX = -tiltX * maxShiftPx * 0.45f
                            translationY = -tiltY * maxShiftPx * 0.45f
                        },
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF312E81), Color(0xFF0F172A))
                            )
                        ),
                )
            }
            if (config.bgDim > 0.01f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.bgDim)))
            }
        }

        // Layer 1: Custom Clock
        PreviewClockCanvas(
            config = config,
            nowMs = nowMs,
            primaryArgb = primaryArgb,
            secondaryArgb = secondaryArgb,
            tiltX = tiltX,
            tiltY = tiltY,
            dozeFactor = dozeFactor,
            compactProgress = compactProgress,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tiltX * maxShiftPx * 0.15f
                    translationY = tiltY * maxShiftPx * 0.15f
                },
        )

        // Layer 2 & 3: Subject-Cast Ambient Shadow + Depth Subject Foreground
        if (subjectCutout != null && depthAlpha > 0.01f) {
            val fgX = tiltX * maxShiftPx
            val fgY = tiltY * maxShiftPx
            if (config.subjectCastShadow > 0.02f) {
                val shadowBlur = remember(config.subjectCastShadow) {
                    val r = (6f + config.subjectCastShadow * 10f).coerceAtLeast(2f)
                    RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP).asComposeRenderEffect()
                }
                Image(
                    bitmap = subjectCutout,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.tint(Color.Black),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            renderEffect = shadowBlur
                            scaleX = config.depthScale * 1.015f
                            scaleY = config.depthScale * 1.015f
                            translationX = size.width * config.depthOffsetX + fgX + 3f
                            translationY = size.height * config.depthOffsetY + fgY + 7f
                            alpha = depthAlpha * config.subjectCastShadow * 0.58f
                        },
                )
            }
            val feather = remember(config.depthFeatherPx) {
                if (config.depthFeatherPx >= 0.8f) {
                    RenderEffect.createBlurEffect(
                        config.depthFeatherPx * 0.35f,
                        config.depthFeatherPx * 0.35f,
                        Shader.TileMode.CLAMP,
                    ).asComposeRenderEffect()
                } else null
            }
            Image(
                bitmap = subjectCutout,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = feather
                        scaleX = config.depthScale
                        scaleY = config.depthScale
                        translationX = size.width * config.depthOffsetX + fgX
                        translationY = size.height * config.depthOffsetY + fgY
                        alpha = depthAlpha
                    },
            )
        }

        // Center-snap alignment guide while dragging clock
        if (isDragging) {
            Canvas(Modifier.fillMaxSize()) {
                val guideColor = if (config.offsetX == 0f) Color(0xCC38BDF8) else Color(0x55FFFFFF)
                drawLine(guideColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.5f)
            }
        }

        // Simulated notification card when notifPreview is toggled
        if (notifPreview && !aodPreview) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xB8141720))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("ZeroOne OS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Notification preview over depth layer", color = Color(0xCCFFFFFF), fontSize = 10.sp)
                }
            }
        }

        // Subtle UDFPS fingerprint ring indicator near bottom so user avoids placing clock over sensor
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (aodPreview) 0.08f else 0.14f)),
        ) {
            Icon(
                Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PreviewClockCanvas(
    config: LockStudioConfig,
    nowMs: Long,
    primaryArgb: Int,
    secondaryArgb: Int,
    tiltX: Float,
    tiltY: Float,
    dozeFactor: Float,
    compactProgress: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Scale relative to a 390dp phone reference width so mini-previews match real lockscreen 1:1
        val uiScale = (w / (390f * density)).coerceIn(0.32f, 1.25f)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val is24 = when (config.use24h) {
            1 -> true
            2 -> false
            else -> DateFormat.is24HourFormat(context)
        }
        val hourInt = if (is24) cal.get(Calendar.HOUR_OF_DAY) else {
            val h12 = cal.get(Calendar.HOUR)
            if (h12 == 0) 12 else h12
        }
        val hourStr = String.format(Locale.US, "%02d", hourInt)
        val minStr = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
        val secStr = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))

        val effectiveScale = config.scale * (1f - 0.34f * compactProgress)
        val anchorX = w * (0.5f + config.offsetX * (1f - compactProgress * 0.7f))
        val anchorY = h * (0.5f + config.offsetY * (1f - compactProgress) - 0.28f * compactProgress)

        val dateText = if (config.showDate) formatPreviewDate(Date(nowMs), config.dateFormat) else ""
        val taglineText = config.tagline.trim()

        val aodMorph = config.aodOutlineMorph && dozeFactor > 0.5f
        val effectiveMat = if (aodMorph) LockStudioConst.MATERIAL_HOLLOW else config.material
        val effectiveOpacity = if (dozeFactor > 0.5f) 0.84f else config.opacity
        val effectiveShadowAlpha = config.shadowOpacity * (1f - dozeFactor)

        drawIntoCanvas { composeCanvas ->
            val nc = composeCanvas.nativeCanvas
            nc.save()
            nc.translate(anchorX, anchorY)
            nc.rotate(config.rotationDeg * (1f - compactProgress))

            val baseTextSize = when (config.layout) {
                LockStudioConst.LAYOUT_GIANT_BLEED -> w * 0.54f * effectiveScale
                LockStudioConst.LAYOUT_STACKED -> w * 0.38f * effectiveScale
                LockStudioConst.LAYOUT_VERTICAL -> w * 0.28f * effectiveScale
                LockStudioConst.LAYOUT_DIAGONAL -> w * 0.34f * effectiveScale
                LockStudioConst.LAYOUT_EDITORIAL -> w * 0.36f * effectiveScale
                LockStudioConst.LAYOUT_ASYMMETRIC -> w * 0.34f * effectiveScale
                LockStudioConst.LAYOUT_MINIMAL_PILL -> w * 0.19f * effectiveScale
                else -> w * 0.25f * effectiveScale
            }

            val hourWeight = if (config.hourWeight > 0) config.hourWeight else config.fontWeight
            val minWeight = config.fontWeight
            val skewX = -tan(Math.toRadians(config.slantDeg.toDouble())).toFloat()

            fun makePaint(weight: Int, isMinute: Boolean, sizePx: Float): Paint {
                val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                    textSize = sizePx
                    typeface = resolvePreviewTypeface(config.fontFamily, weight, config.slantDeg)
                    textScaleX = config.stretchX
                    textSkewX = skewX
                    letterSpacing = config.letterSpacing / 100f
                    textAlign = when (config.alignment) {
                        1 -> Paint.Align.LEFT
                        2 -> Paint.Align.RIGHT
                        else -> Paint.Align.CENTER
                    }
                }
                val color = if (isMinute && effectiveMat == LockStudioConst.MATERIAL_DUOTONE) secondaryArgb else primaryArgb
                val finalArgb = applyArgbAlpha(color, effectiveOpacity)

                when (effectiveMat) {
                    LockStudioConst.MATERIAL_HOLLOW -> {
                        p.style = Paint.Style.STROKE
                        p.strokeWidth = (if (aodMorph) 2.2f else config.strokeWidth) * density * uiScale
                        p.strokeJoin = Paint.Join.ROUND
                        p.color = finalArgb
                    }
                    LockStudioConst.MATERIAL_DUOTONE -> {
                        if (isMinute) {
                            p.style = Paint.Style.STROKE
                            p.strokeWidth = config.strokeWidth * density * uiScale
                            p.strokeJoin = Paint.Join.ROUND
                            p.color = finalArgb
                        } else {
                            p.style = Paint.Style.FILL
                            p.color = finalArgb
                        }
                    }
                    LockStudioConst.MATERIAL_NEON -> {
                        p.style = Paint.Style.FILL
                        p.color = applyArgbAlpha(0xFFFFFFFF.toInt(), effectiveOpacity)
                        val glowColor = applyArgbAlpha(secondaryArgb, 0.92f * (1f - dozeFactor * 0.5f))
                        p.setShadowLayer(config.shadowRadius.coerceAtLeast(14f) * density * uiScale, 0f, 0f, glowColor)
                    }
                    LockStudioConst.MATERIAL_LIQUID_GLASS,
                    LockStudioConst.MATERIAL_GYRO_METALLIC,
                    LockStudioConst.MATERIAL_IRIDESCENT,
                    LockStudioConst.MATERIAL_GRADIENT -> {
                        p.style = Paint.Style.FILL
                        p.shader = buildPreviewShader(
                            effectiveMat, sizePx * 2.4f, sizePx * 2.2f, tiltX, tiltY, primaryArgb, secondaryArgb, effectiveOpacity,
                        )
                        p.color = finalArgb
                    }
                    else -> {
                        p.style = Paint.Style.FILL
                        p.color = finalArgb
                    }
                }
                if (effectiveMat != LockStudioConst.MATERIAL_NEON && config.shadowRadius > 0.5f && effectiveShadowAlpha > 0.01f) {
                    p.setShadowLayer(
                        config.shadowRadius * density * uiScale,
                        0f,
                        3f * density * uiScale,
                        AndroidColor.argb((effectiveShadowAlpha * 255f).toInt().coerceIn(0, 255), 0, 0, 0),
                    )
                }
                return p
            }

            fun drawGlassRim(text: String, x: Float, y: Float, basePaint: Paint) {
                if (effectiveMat != LockStudioConst.MATERIAL_LIQUID_GLASS || aodMorph) return
                val rim = Paint(basePaint).apply {
                    shader = null
                    clearShadowLayer()
                    style = Paint.Style.STROKE
                    strokeWidth = (1.35f * density * uiScale).coerceAtLeast(1.1f)
                    color = applyArgbAlpha(0xFFFFFFFF.toInt(), 0.72f * effectiveOpacity)
                }
                nc.drawText(text, x, y, rim)
            }

            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                textSize = 15.5f * density * uiScale * effectiveScale.coerceIn(0.75f, 1.35f)
                typeface = resolvePreviewTypeface(
                    if (config.layout == LockStudioConst.LAYOUT_EDITORIAL) LockStudioConst.FONT_SERIF else config.fontFamily,
                    600,
                    0f,
                )
                letterSpacing = if (config.dateFormat == 1) 0.14f else 0.03f
                color = applyArgbAlpha(primaryArgb, 0.88f * effectiveOpacity)
                textAlign = when (config.alignment) {
                    1 -> Paint.Align.LEFT
                    2 -> Paint.Align.RIGHT
                    else -> Paint.Align.CENTER
                }
            }

            val alignX = when (config.alignment) {
                1 -> -w * 0.36f
                2 -> w * 0.36f
                else -> 0f
            }

            var topY = 0f
            var bottomY = 0f

            when (config.layout) {
                LockStudioConst.LAYOUT_HORIZONTAL,
                LockStudioConst.LAYOUT_MINIMAL_PILL -> {
                    val timeText = if (config.showSeconds && dozeFactor < 0.5f) "$hourStr:$minStr:$secStr" else "$hourStr:$minStr"
                    val p = makePaint(hourWeight, false, baseTextSize)
                    val fm = p.fontMetrics
                    val baseline = -(fm.ascent + fm.descent) / 2f
                    if (config.layout == LockStudioConst.LAYOUT_MINIMAL_PILL && !aodMorph) {
                        val tw = p.measureText(timeText)
                        val padX = 28f * density * uiScale
                        val padY = 14f * density * uiScale
                        val left = alignX - when (config.alignment) { 1 -> padX; 2 -> tw + padX; else -> tw / 2f + padX }
                        val right = left + tw + padX * 2f
                        val top = baseline + fm.ascent - padY
                        val bottom = baseline + fm.descent + padY
                        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.argb((64 * (1f - dozeFactor)).toInt(), 20, 22, 28)
                        }
                        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.2f * density * uiScale
                            color = applyArgbAlpha(primaryArgb, 0.38f * (1f - dozeFactor))
                        }
                        val corner = (bottom - top) / 2f
                        nc.drawRoundRect(left, top, right, bottom, corner, corner, pillFill)
                        nc.drawRoundRect(left, top, right, bottom, corner, corner, pillStroke)
                    }
                    nc.drawText(timeText, alignX, baseline, p)
                    drawGlassRim(timeText, alignX, baseline, p)
                    topY = baseline + fm.ascent
                    bottomY = baseline + fm.descent
                }
                LockStudioConst.LAYOUT_DIAGONAL -> {
                    val hp = makePaint(hourWeight, false, baseTextSize)
                    val mp = makePaint(minWeight, true, baseTextSize)
                    val shiftX = baseTextSize * 0.28f
                    val stepY = baseTextSize * 0.42f * config.lineHeightScale
                    val hBase = -stepY
                    val mBase = stepY + baseTextSize * 0.56f
                    nc.drawText(hourStr, alignX - shiftX, hBase, hp)
                    drawGlassRim(hourStr, alignX - shiftX, hBase, hp)
                    nc.drawText(minStr, alignX + shiftX, mBase, mp)
                    drawGlassRim(minStr, alignX + shiftX, mBase, mp)
                    topY = hBase + hp.fontMetrics.ascent
                    bottomY = mBase + mp.fontMetrics.descent
                }
                LockStudioConst.LAYOUT_ASYMMETRIC -> {
                    val hp = makePaint(hourWeight, false, baseTextSize * 1.18f)
                    val mp = makePaint(minWeight, true, baseTextSize * 0.78f)
                    hp.textAlign = Paint.Align.RIGHT
                    mp.textAlign = Paint.Align.LEFT
                    val gap = 10f * density * uiScale
                    val base = -(hp.fontMetrics.ascent + hp.fontMetrics.descent) / 2f
                    nc.drawText(hourStr, alignX - gap, base, hp)
                    drawGlassRim(hourStr, alignX - gap, base, hp)
                    nc.drawText(minStr, alignX + gap, base - baseTextSize * 0.16f, mp)
                    drawGlassRim(minStr, alignX + gap, base - baseTextSize * 0.16f, mp)
                    topY = base + hp.fontMetrics.ascent
                    bottomY = base + hp.fontMetrics.descent
                }
                LockStudioConst.LAYOUT_VERTICAL -> {
                    val digits = "$hourStr$minStr"
                    val p = makePaint(hourWeight, false, baseTextSize)
                    val lineStep = baseTextSize * 0.88f * config.lineHeightScale
                    val totalH = lineStep * digits.length
                    var y = -totalH / 2f + lineStep * 0.82f
                    topY = y + p.fontMetrics.ascent
                    digits.forEachIndexed { idx, ch ->
                        val dp = if (idx >= 2) makePaint(minWeight, true, baseTextSize) else p
                        val s = ch.toString()
                        nc.drawText(s, alignX, y, dp)
                        drawGlassRim(s, alignX, y, dp)
                        if (idx == digits.lastIndex) bottomY = y + dp.fontMetrics.descent
                        y += lineStep
                    }
                }
                else -> {
                    val hp = makePaint(hourWeight, false, baseTextSize)
                    val mp = makePaint(minWeight, true, baseTextSize)
                    val lineGap = baseTextSize * 0.84f * config.lineHeightScale
                    val hBase = -lineGap * 0.10f
                    val mBase = lineGap * 0.90f
                    nc.drawText(hourStr, alignX, hBase, hp)
                    drawGlassRim(hourStr, alignX, hBase, hp)
                    nc.drawText(minStr, alignX, mBase, mp)
                    drawGlassRim(minStr, alignX, mBase, mp)
                    if (config.showSeconds && dozeFactor < 0.5f) {
                        val sp = makePaint(500, true, baseTextSize * 0.24f)
                        nc.drawText(":$secStr", alignX + baseTextSize * 0.68f, mBase, sp)
                    }
                    topY = hBase + hp.fontMetrics.ascent
                    bottomY = mBase + mp.fontMetrics.descent
                }
            }

            if (dateText.isNotEmpty()) {
                val dateY = when (config.datePosition) {
                    LockStudioConst.DATE_BELOW -> bottomY + 26f * density * uiScale
                    LockStudioConst.DATE_EDITORIAL_HEADER -> topY - 12f * density * uiScale
                    else -> topY - 18f * density * uiScale
                }
                nc.drawText(dateText, alignX, dateY, metaPaint)
                if (config.datePosition == LockStudioConst.DATE_EDITORIAL_HEADER) {
                    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyArgbAlpha(primaryArgb, 0.35f * effectiveOpacity)
                        strokeWidth = 1f * density * uiScale
                    }
                    nc.drawLine(alignX - w * 0.22f, dateY + 7f * density * uiScale, alignX + w * 0.22f, dateY + 7f * density * uiScale, rulePaint)
                }
            }

            if (taglineText.isNotEmpty()) {
                val tagPaint = Paint(metaPaint).apply {
                    textSize = 12.5f * density * uiScale * effectiveScale.coerceIn(0.8f, 1.3f)
                    letterSpacing = 0.22f
                    color = applyArgbAlpha(secondaryArgb, 0.85f * effectiveOpacity)
                }
                val tagY = if (config.datePosition == LockStudioConst.DATE_BELOW && dateText.isNotEmpty()) {
                    bottomY + 50f * density * uiScale
                } else {
                    bottomY + 26f * density * uiScale
                }
                nc.drawText(taglineText.uppercase(Locale.getDefault()), alignX, tagY, tagPaint)
            }

            nc.restore()
        }
    }
}

private fun resolvePreviewColors(context: Context, config: LockStudioConfig): Pair<Int, Int> {
    return when (config.colorMode) {
        LockStudioConst.COLOR_WHITE -> 0xFFFFFFFF.toInt() to 0xFFE2E8F0.toInt()
        LockStudioConst.COLOR_CUSTOM -> config.primaryColor to config.secondaryColor
        else -> {
            val p = runCatching { context.getColor(android.R.color.system_accent1_100) }.getOrDefault(0xFFFFFFFF.toInt())
            val s = runCatching { context.getColor(android.R.color.system_accent2_200) }.getOrDefault(0xFF7DD3FC.toInt())
            p to s
        }
    }
}

private fun buildPreviewShader(
    material: Int,
    width: Float,
    height: Float,
    tiltX: Float,
    tiltY: Float,
    primaryArgb: Int,
    secondaryArgb: Int,
    opacity: Float,
): Shader? {
    val w = width.coerceAtLeast(1f)
    val h = height.coerceAtLeast(1f)
    return when (material) {
        LockStudioConst.MATERIAL_LIQUID_GLASS -> createPreviewAgsl(PREVIEW_LIQUID_GLASS_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_GYRO_METALLIC -> createPreviewAgsl(PREVIEW_GYRO_METALLIC_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_IRIDESCENT -> createPreviewAgsl(PREVIEW_IRIDESCENT_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_GRADIENT -> LinearGradient(
            0f, 0f, w * 0.85f, h,
            applyArgbAlpha(primaryArgb, opacity),
            applyArgbAlpha(secondaryArgb, opacity),
            Shader.TileMode.CLAMP,
        )
        else -> null
    }
}

private fun createPreviewAgsl(
    src: String,
    w: Float,
    h: Float,
    tiltX: Float,
    tiltY: Float,
    primaryArgb: Int,
    secondaryArgb: Int,
    opacity: Float,
): Shader? = runCatching {
    RuntimeShader(src).apply {
        setFloatUniform("uSize", w, h)
        setFloatUniform("uTilt", tiltX, tiltY)
        setFloatUniform("uTint", AndroidColor.red(primaryArgb) / 255f, AndroidColor.green(primaryArgb) / 255f, AndroidColor.blue(primaryArgb) / 255f, 1f)
        setFloatUniform("uAccent", AndroidColor.red(secondaryArgb) / 255f, AndroidColor.green(secondaryArgb) / 255f, AndroidColor.blue(secondaryArgb) / 255f, 1f)
        setFloatUniform("uOpacity", opacity.coerceIn(0.15f, 1f))
    }
}.getOrNull()

private fun applyArgbAlpha(argb: Int, alphaFraction: Float): Int {
    val a = (AndroidColor.alpha(argb) * alphaFraction.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
    return AndroidColor.argb(a, AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
}

private fun resolvePreviewTypeface(fontFamily: Int, weight: Int, slantDeg: Float): Typeface {
    val base = when (fontFamily) {
        LockStudioConst.FONT_SERIF -> Typeface.SERIF
        LockStudioConst.FONT_CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        LockStudioConst.FONT_MONO -> Typeface.MONOSPACE
        LockStudioConst.FONT_GEOMETRIC -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        LockStudioConst.FONT_SLAB -> Typeface.create("serif", Typeface.BOLD)
        LockStudioConst.FONT_CURSIVE -> Typeface.create("cursive", Typeface.NORMAL)
        else -> Typeface.SANS_SERIF
    }
    return Typeface.create(base, weight.coerceIn(100, 900), abs(slantDeg) >= 6f && slantDeg > 0f)
}

private fun formatPreviewDate(date: Date, formatId: Int): String {
    val pattern = when (formatId) {
        1 -> "EEEE · d MMM"
        2 -> "dd.MM.yyyy"
        3 -> "M/d (E)"
        else -> "EEE, MMM d"
    }
    val formatted = SimpleDateFormat(pattern, Locale.getDefault()).format(date)
    return if (formatId == 1) formatted.uppercase(Locale.getDefault()) else formatted
}
