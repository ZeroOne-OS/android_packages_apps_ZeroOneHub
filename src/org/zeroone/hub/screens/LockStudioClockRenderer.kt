/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.delay
import org.zeroone.hub.R
import org.zeroone.hub.data.LockStudioConfig
import org.zeroone.hub.data.LockStudioConst

private const val PREVIEW_LIQUID_GLASS_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float2 p = uv * 2.0 - 1.0;
        float2 lightDir = normalize(float2(-0.55 + uTilt.x * 0.9, -0.75 + uTilt.y * 0.9));
        float sweep = dot(p, lightDir);
        float caustic = 0.5 + 0.5 * sin((uv.x * 5.2 + uv.y * 3.8 + uTilt.x * 1.4) * 3.14159);
        float rim = smoothstep(0.15, 0.95, abs(sweep));
        float spec = pow(clamp(1.0 - abs(sweep - 0.18), 0.0, 1.0), 4.2);
        float3 baseCol = mix(uTint.rgb, float3(1.0), 0.44);
        float3 chroma = float3(
            mix(baseCol.r, 1.0, spec * 0.88),
            mix(baseCol.g, mix(1.0, uAccent.g, 0.55), caustic * 0.25 + spec * 0.55),
            mix(baseCol.b, mix(1.0, uAccent.b, 0.65), rim * 0.35 + spec * 0.75)
        );
        float glassAlpha = clamp((0.64 + 0.18 * rim + 0.22 * spec) * uOpacity, 0.42, 0.98);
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
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float grain = 0.92 + 0.08 * sin(fragCoord.y * 1.85 + fragCoord.x * 0.25);
        float diag = (uv.x * 0.82 + uv.y * 0.57) - (0.68 + uTilt.x * 0.55 + uTilt.y * 0.25);
        float band1 = exp(-diag * diag * 26.0);
        float band2 = exp(-(diag - 0.22) * (diag - 0.22) * 90.0) * 0.65;
        float darkTrough = smoothstep(0.0, 0.45, abs(diag + 0.14));
        float3 shadowTone = uTint.rgb * 0.52;
        float3 midTone = mix(uTint.rgb * 0.90, uAccent.rgb * 0.76, 0.25);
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
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float phase = uv.x * 0.65 + uv.y * 0.55 + uTilt.x * 0.42 - uTilt.y * 0.32;
        float3 rainbow = spectral(phase);
        float shimmer = pow(0.5 + 0.5 * cos((uv.x - uv.y + uTilt.x) * 8.0), 3.0);
        float3 col = mix(mix(uTint.rgb, rainbow, 0.68), float3(1.0), shimmer * 0.32);
        return half4(half3(col * uOpacity), half(uOpacity));
    }
"""

private const val PREVIEW_LIQUID_CHROME_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float ripple = 0.055 * sin(uv.x * 9.0 + uTilt.x * 3.2) + 0.035 * cos(uv.y * 7.0 - uTilt.y * 2.5);
        float horizon = uv.y + ripple - (0.50 + uTilt.y * 0.28);
        float skyMask = smoothstep(-0.04, 0.04, -horizon);
        float3 sky = mix(float3(0.96, 0.98, 1.0), uAccent.rgb, clamp(uv.y * 1.1, 0.0, 0.55));
        float3 ground = mix(uTint.rgb * 0.26, uTint.rgb * 0.72, smoothstep(0.0, 0.42, horizon));
        float3 col = mix(ground, sky, skyMask);
        float ridge = exp(-horizon * horizon * 260.0);
        float glint = pow(clamp(1.0 - abs(uv.x - (0.5 + uTilt.x * 0.45)), 0.0, 1.0), 6.0);
        col = mix(col, float3(1.0), clamp(ridge * 0.95 + glint * 0.45, 0.0, 1.0));
        return half4(half3(col * uOpacity), half(uOpacity));
    }
"""

private const val PREVIEW_AURORA_SILK_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;
    uniform float uTime;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float t = uTime * 1.15;
        float w1 = 0.5 + 0.5 * sin(uv.x * 4.2 + uv.y * 2.1 + t + uTilt.x * 2.0);
        float w2 = 0.5 + 0.5 * cos(uv.x * 2.8 - uv.y * 4.6 - t * 0.8 + uTilt.y * 1.8);
        float ribbon = smoothstep(0.25, 0.95, w1 * 0.6 + w2 * 0.4);
        float3 thirdCol = float3(uAccent.b, uTint.r, max(uAccent.g, 0.72));
        float3 col = mix(uTint.rgb, uAccent.rgb, w1);
        col = mix(col, thirdCol, w2 * 0.45);
        col = mix(col, float3(1.0), pow(ribbon, 3.0) * 0.35);
        return half4(half3(col * uOpacity), half(uOpacity));
    }
"""

private const val PREVIEW_FROSTED_GLASS_AGSL = """
    uniform float2 uSize;
    uniform float2 uTilt;
    uniform float4 uTint;
    uniform float4 uAccent;
    uniform float uOpacity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uSize, float2(1.0, 1.0)) + 0.5;
        float keyLight = clamp(1.0 - (uv.x * 0.65 + uv.y * 0.85) + uTilt.x * 0.25 + uTilt.y * 0.25, 0.0, 1.0);
        float noise = 0.96 + 0.04 * sin(fragCoord.x * 1.7 + fragCoord.y * 2.3);
        float3 milk = mix(uTint.rgb, float3(0.98, 0.99, 1.0), 0.60);
        float3 col = mix(milk * 0.84, float3(1.0), pow(keyLight, 2.2) * 0.65) * noise;
        col = mix(col, uAccent.rgb, (1.0 - keyLight) * 0.14);
        float a = clamp((0.72 + keyLight * 0.22) * uOpacity, 0.46, 0.98);
        return half4(half3(col * a), half(a));
    }
"""

/**
 * Interactive WYSIWYG Lockscreen phone preview used in Lock Studio.
 * Uses the exact same layout, AGSL shaders, backdrop art, ambient FX, subject-cast shadow, and 3D parallax math as SystemUI.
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
    onPinchScale: ((newScale: Float) -> Unit)? = null,
    onDoubleTapReset: (() -> Unit)? = null,
    /** A single tap at (x, y) on a canvas of (w, h) px, for the editor's tap-the-clock. */
    onTapAt: ((x: Float, y: Float, w: Float, h: Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var isDragging by remember { mutableStateOf(false) }
    // The tap detector below is installed once; read the latest callbacks through these.
    val latestOnTapAt by rememberUpdatedState(onTapAt)
    val latestOnDoubleTapReset by rememberUpdatedState(onDoubleTapReset)

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(config.showSeconds) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(if (config.showSeconds) 1000L else 10_000L)
        }
    }

    // Animate live atmospheric particles & Aurora Plasma ONLY on the primary interactive preview
    val needsLiveAnim = interactiveDrag && !aodPreview && (
        config.ambientEffect != LockStudioConst.AMBIENT_NONE ||
            config.material == LockStudioConst.MATERIAL_AURORA_SILK
        )
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(needsLiveAnim) {
        if (!needsLiveAnim) return@LaunchedEffect
        val startNs = System.nanoTime()
        while (true) {
            animTimeSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).toFloat()
            delay(32L)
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
                        .pointerInput(config.offsetX, config.offsetY, config.scale, canvasSize) {
                            var curX = config.offsetX
                            var curY = config.offsetY
                            var curScale = config.scale
                            detectTransformGestures { _, pan, zoom, _ ->
                                isDragging = true
                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                if (pan != Offset.Zero) {
                                    curX = (curX + pan.x / w).coerceIn(-0.42f, 0.42f)
                                    curY = (curY + pan.y / h).coerceIn(-0.38f, 0.40f)
                                    val snappedX = if (abs(curX) < 0.025f) 0f else curX
                                    onDragOffset(snappedX, curY)
                                }
                                if (onPinchScale != null && abs(zoom - 1f) > 0.004f) {
                                    curScale = (curScale * zoom).coerceIn(0.50f, 2.0f)
                                    onPinchScale(curScale)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { pos ->
                                    isDragging = false
                                    latestOnTapAt?.invoke(
                                        pos.x,
                                        pos.y,
                                        canvasSize.width.toFloat(),
                                        canvasSize.height.toFloat(),
                                    )
                                },
                                onDoubleTap = {
                                    isDragging = false
                                    latestOnDoubleTapReset?.invoke()
                                },
                            )
                        }
                } else {
                    Modifier
                }
            ),
    ) {
        // Layer 0: Wallpaper + Backdrop Art Filter (Color-Pop B&W, Cinema, Duotone Poster, Matte Frame)
        if (!aodPreview) {
            val backdropFilter = remember(config.backdropStyle, primaryArgb, secondaryArgb) {
                buildPreviewBackdropFilter(config.backdropStyle, primaryArgb, secondaryArgb)
            }
            val bgBlur = remember(config.bgBlur) {
                if (config.bgBlur > 0.5f) {
                    RenderEffect.createBlurEffect(
                        config.bgBlur * 0.9f,
                        config.bgBlur * 0.9f,
                        Shader.TileMode.CLAMP,
                    ).asComposeRenderEffect()
                } else null
            }
            if (config.backdropStyle == LockStudioConst.BACKDROP_MATTE_FRAME) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(primaryArgb).copy(alpha = 0.18f),
                                    Color(0xFF0E1118),
                                    Color(secondaryArgb).copy(alpha = 0.16f),
                                )
                            )
                        ),
                ) {
                    if (wallpaper != null) {
                        Image(
                            bitmap = wallpaper,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 28.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color(primaryArgb).copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                .graphicsLayer {
                                    renderEffect = bgBlur
                                    translationX = -tiltX * maxShiftPx * 0.35f
                                    translationY = -tiltY * maxShiftPx * 0.35f
                                },
                        )
                    }
                }
            } else if (wallpaper != null) {
                Image(
                    bitmap = wallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = backdropFilter,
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
            if (config.backdropStyle == LockStudioConst.BACKDROP_CINEMA) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0x88080A10)),
                            center = Offset(size.width * 0.5f, size.height * 0.45f),
                            radius = size.maxDimension * 0.68f,
                        ),
                    )
                }
            }
            if (config.bgDim > 0.01f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = config.bgDim)))
            }
            if (config.ambientEffect != LockStudioConst.AMBIENT_NONE) {
                PreviewAmbientEffectCanvas(
                    effect = config.ambientEffect,
                    timeSec = animTimeSec,
                    tiltX = tiltX,
                    tiltY = tiltY,
                    primaryArgb = primaryArgb,
                    secondaryArgb = secondaryArgb,
                    modifier = Modifier.fillMaxSize(),
                )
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
            timeSec = animTimeSec,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tiltX * maxShiftPx * 0.15f
                    translationY = tiltY * maxShiftPx * 0.15f
                },
        )

        // Layer 2 & 3: Subject-Cast Ambient Shadow + Depth Subject Foreground
        if (subjectCutout != null && depthAlpha > 0.01f) {
            val hasSeparatedBackdrop =
                config.bgBlur > 0.5f || config.backdropStyle != LockStudioConst.BACKDROP_ORIGINAL
            val fgX = if (hasSeparatedBackdrop) tiltX * maxShiftPx else 0f
            val fgY = if (hasSeparatedBackdrop) tiltY * maxShiftPx else 0f
            if (config.subjectCastShadow > 0.02f) {
                val shadowBlur = remember(config.subjectCastShadow) {
                    val r = (3f + config.subjectCastShadow * 6f).coerceAtLeast(1.5f)
                    RenderEffect.createBlurEffect(r, r, Shader.TileMode.DECAL).asComposeRenderEffect()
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
                            scaleX = config.depthScale
                            scaleY = config.depthScale
                            translationX = size.width * config.depthOffsetX + fgX + 1.5f
                            translationY = size.height * config.depthOffsetY + fgY + 3.5f
                            alpha = depthAlpha * config.subjectCastShadow * 0.34f
                        },
                )
            }
            val feather = remember(config.depthFeatherPx) {
                createPreviewAlphaEdgeFeatherEffect(config.depthFeatherPx)?.asComposeRenderEffect()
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

        // Simulated notification card positioned dynamically right below the clock (1:1 with SystemUI)
        if (notifPreview && !aodPreview) {
            val densityObj = LocalDensity.current
            val wPx = canvasSize.width.coerceAtLeast(1).toFloat()
            val hPx = canvasSize.height.coerceAtLeast(1).toFloat()
            val uiScalePrev = (wPx / (390f * densityObj.density)).coerceIn(0.32f, 1.25f)
            val statusBarPrevPx = 44f * densityObj.density * uiScalePrev
            val placement = computePreviewClockPlacement(
                config = config,
                w = wPx,
                h = hPx,
                scaledDensity = densityObj.density * uiScalePrev,
                statusBarPx = statusBarPrevPx,
                compactProgress = compactProgress,
            )
            val isCompact = config.notifBehavior == LockStudioConst.NOTIF_FADE_AND_COMPACT
            val notifTopPx = if (!isCompact && placement.topScreenPx >= hPx * 0.44f) {
                statusBarPrevPx + 18f * densityObj.density * uiScalePrev
            } else {
                (placement.bottomScreenPx + 16f * densityObj.density * uiScalePrev)
                    .coerceIn(statusBarPrevPx + 52f * densityObj.density * uiScalePrev, hPx * 0.56f)
            }
            val notifTopDp = with(densityObj) { notifTopPx.toDp() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = notifTopDp, start = 14.dp, end = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xC8141720))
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
                    Text(stringResource(R.string.ls_notification_clears_clock_automatically), color = Color(0xCCFFFFFF), fontSize = 10.sp)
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
    timeSec: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Scale relative to a 390dp phone reference width so mini-previews match real lockscreen 1:1
        val uiScale = (w / (390f * density)).coerceIn(0.32f, 1.35f)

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
        val minInt = cal.get(Calendar.MINUTE)
        val secInt = cal.get(Calendar.SECOND)
        val hourStr = String.format(Locale.US, "%02d", hourInt)
        val minStr = String.format(Locale.US, "%02d", minInt)
        val secStr = String.format(Locale.US, "%02d", secInt)

        val scaledDensity = density * uiScale
        val wordLines = if (config.layout == LockStudioConst.LAYOUT_WORD_CLOCK) {
            buildPreviewWordClockLines(hourInt, minInt, is24).size
        } else {
            2
        }
        val placement = computePreviewClockPlacement(
            config = config,
            w = w,
            h = h,
            scaledDensity = scaledDensity,
            statusBarPx = 44f * scaledDensity,
            compactProgress = compactProgress,
            wordLineCount = wordLines,
        )
        val effectiveScale = placement.effectiveScale
        val anchorX = placement.anchorX
        val anchorY = placement.anchorY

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
            nc.rotate(config.rotationDeg * (1f - compactProgress * 0.75f))

            val baseTextSize = when (config.layout) {
                LockStudioConst.LAYOUT_GIANT_BLEED -> w * 0.54f * effectiveScale
                LockStudioConst.LAYOUT_STACKED -> w * 0.38f * effectiveScale
                LockStudioConst.LAYOUT_VERTICAL -> w * 0.28f * effectiveScale
                LockStudioConst.LAYOUT_DIAGONAL -> w * 0.34f * effectiveScale
                LockStudioConst.LAYOUT_EDITORIAL -> w * 0.36f * effectiveScale
                LockStudioConst.LAYOUT_ASYMMETRIC -> w * 0.34f * effectiveScale
                LockStudioConst.LAYOUT_MINIMAL_PILL -> w * 0.19f * effectiveScale
                LockStudioConst.LAYOUT_SPLIT_BAR -> w * 0.24f * effectiveScale
                LockStudioConst.LAYOUT_ANALOG_HYBRID -> w * 0.24f * effectiveScale
                LockStudioConst.LAYOUT_DOT_MATRIX -> w * 0.22f * effectiveScale
                LockStudioConst.LAYOUT_WORD_CLOCK -> w * 0.145f * effectiveScale
                LockStudioConst.LAYOUT_MAGAZINE_FRAME -> w * 0.24f * effectiveScale
                LockStudioConst.LAYOUT_ORBIT_RINGS -> w * 0.26f * effectiveScale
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
                    LockStudioConst.MATERIAL_LIQUID_CHROME,
                    LockStudioConst.MATERIAL_AURORA_SILK,
                    LockStudioConst.MATERIAL_FROSTED_GLASS,
                    LockStudioConst.MATERIAL_GRADIENT -> {
                        p.style = Paint.Style.FILL
                        p.shader = buildPreviewShader(
                            effectiveMat, sizePx * 2.4f, sizePx * 2.2f, tiltX, tiltY, primaryArgb, secondaryArgb, effectiveOpacity, timeSec,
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
                if ((effectiveMat != LockStudioConst.MATERIAL_LIQUID_GLASS &&
                        effectiveMat != LockStudioConst.MATERIAL_FROSTED_GLASS) || aodMorph
                ) return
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
                    val pillPadY = if (config.layout == LockStudioConst.LAYOUT_MINIMAL_PILL) 14f * scaledDensity else 0f
                    if (config.layout == LockStudioConst.LAYOUT_MINIMAL_PILL && !aodMorph) {
                        val tw = p.measureText(timeText)
                        val padX = 28f * scaledDensity
                        val left = alignX - when (config.alignment) { 1 -> padX; 2 -> tw + padX; else -> tw / 2f + padX }
                        val right = left + tw + padX * 2f
                        val top = baseline + fm.ascent - pillPadY
                        val bottom = baseline + fm.descent + pillPadY
                        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.argb((64 * (1f - dozeFactor)).toInt(), 20, 22, 28)
                        }
                        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.2f * scaledDensity
                            color = applyArgbAlpha(primaryArgb, 0.38f * (1f - dozeFactor))
                        }
                        val corner = (bottom - top) / 2f
                        nc.drawRoundRect(left, top, right, bottom, corner, corner, pillFill)
                        nc.drawRoundRect(left, top, right, bottom, corner, corner, pillStroke)
                    }
                    nc.drawText(timeText, alignX, baseline, p)
                    drawGlassRim(timeText, alignX, baseline, p)
                    topY = baseline + fm.ascent - pillPadY
                    bottomY = baseline + fm.descent + pillPadY
                }
                LockStudioConst.LAYOUT_SPLIT_BAR -> {
                    val hp = makePaint(hourWeight, false, baseTextSize)
                    val mp = makePaint(minWeight, true, baseTextSize)
                    hp.textAlign = Paint.Align.RIGHT
                    mp.textAlign = Paint.Align.LEFT
                    val gap = 14f * scaledDensity
                    val fm = hp.fontMetrics
                    val base = -(fm.ascent + fm.descent) / 2f
                    val barH = baseTextSize * 0.72f
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyArgbAlpha(secondaryArgb, 0.90f * effectiveOpacity)
                        strokeWidth = 3f * scaledDensity
                        strokeCap = Paint.Cap.ROUND
                        if (effectiveMat == LockStudioConst.MATERIAL_NEON) {
                            setShadowLayer(12f * scaledDensity, 0f, 0f, applyArgbAlpha(secondaryArgb, 0.9f))
                        }
                    }
                    nc.drawLine(alignX, -barH / 2f, alignX, barH / 2f, barPaint)
                    nc.drawText(hourStr, alignX - gap, base, hp)
                    drawGlassRim(hourStr, alignX - gap, base, hp)
                    nc.drawText(minStr, alignX + gap, base, mp)
                    drawGlassRim(minStr, alignX + gap, base, mp)
                    if (config.showSeconds && dozeFactor < 0.5f) {
                        val sp = makePaint(500, true, baseTextSize * 0.28f)
                        sp.textAlign = Paint.Align.LEFT
                        val minW = mp.measureText(minStr)
                        nc.drawText(":$secStr", alignX + gap + minW + 4f * scaledDensity, base, sp)
                    }
                    topY = base + fm.ascent
                    bottomY = base + fm.descent
                }
                LockStudioConst.LAYOUT_ANALOG_HYBRID -> {
                    val radius = baseTextSize
                    val cx = alignX
                    val cy = 0f
                    if (!aodMorph) {
                        val dialFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.argb((44 * (1f - dozeFactor)).toInt(), 14, 17, 24)
                        }
                        nc.drawCircle(cx, cy, radius, dialFill)
                    }
                    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (if (aodMorph) 1.5f else 2.2f) * scaledDensity
                        color = applyArgbAlpha(primaryArgb, 0.55f * effectiveOpacity)
                        if (effectiveMat == LockStudioConst.MATERIAL_LIQUID_GLASS ||
                            effectiveMat == LockStudioConst.MATERIAL_GYRO_METALLIC ||
                            effectiveMat == LockStudioConst.MATERIAL_IRIDESCENT ||
                            effectiveMat == LockStudioConst.MATERIAL_GRADIENT
                        ) {
                            shader = buildPreviewShader(
                                effectiveMat, radius * 2f, radius * 2f, tiltX, tiltY,
                                primaryArgb, secondaryArgb, effectiveOpacity,
                            )
                        }
                    }
                    nc.drawCircle(cx, cy, radius, ringPaint)
                    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
                    for (i in 0 until 12) {
                        val angle = Math.toRadians((i * 30.0) - 90.0)
                        val isCardinal = i % 3 == 0
                        val outerR = radius * 0.90f
                        val innerR = radius * (if (isCardinal) 0.74f else 0.82f)
                        tickPaint.strokeWidth = (if (isCardinal) 2.6f else 1.4f) * scaledDensity
                        tickPaint.color = applyArgbAlpha(
                            if (isCardinal) secondaryArgb else primaryArgb,
                            (if (isCardinal) 0.92f else 0.45f) * effectiveOpacity,
                        )
                        nc.drawLine(
                            cx + (cos(angle) * innerR).toFloat(),
                            cy + (sin(angle) * innerR).toFloat(),
                            cx + (cos(angle) * outerR).toFloat(),
                            cy + (sin(angle) * outerR).toFloat(),
                            tickPaint,
                        )
                    }
                    val subPaint = makePaint(600, false, radius * 0.25f).apply {
                        textAlign = Paint.Align.CENTER
                    }
                    nc.drawText("$hourStr:$minStr", cx, cy + radius * 0.48f, subPaint)
                    val hourAngle = Math.toRadians(((cal.get(Calendar.HOUR) + minInt / 60.0) * 30.0) - 90.0)
                    val hourHandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = (if (aodMorph) 2.6f else 4.2f) * scaledDensity
                        color = applyArgbAlpha(primaryArgb, effectiveOpacity)
                    }
                    nc.drawLine(
                        cx, cy,
                        cx + (cos(hourAngle) * radius * 0.46f).toFloat(),
                        cy + (sin(hourAngle) * radius * 0.46f).toFloat(),
                        hourHandPaint,
                    )
                    val minAngle = Math.toRadians(((minInt + secInt / 60.0) * 6.0) - 90.0)
                    val minHandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = (if (aodMorph) 1.8f else 2.8f) * scaledDensity
                        color = applyArgbAlpha(primaryArgb, 0.92f * effectiveOpacity)
                    }
                    nc.drawLine(
                        cx, cy,
                        cx + (cos(minAngle) * radius * 0.68f).toFloat(),
                        cy + (sin(minAngle) * radius * 0.68f).toFloat(),
                        minHandPaint,
                    )
                    if (config.showSeconds && dozeFactor < 0.5f) {
                        val secAngle = Math.toRadians((secInt * 6.0) - 90.0)
                        val secHandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            strokeCap = Paint.Cap.ROUND
                            strokeWidth = 1.6f * scaledDensity
                            color = applyArgbAlpha(secondaryArgb, 0.95f * effectiveOpacity)
                        }
                        nc.drawLine(
                            cx - (cos(secAngle) * radius * 0.14f).toFloat(),
                            cy - (sin(secAngle) * radius * 0.14f).toFloat(),
                            cx + (cos(secAngle) * radius * 0.74f).toFloat(),
                            cy + (sin(secAngle) * radius * 0.74f).toFloat(),
                            secHandPaint,
                        )
                    }
                    val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyArgbAlpha(secondaryArgb, effectiveOpacity)
                    }
                    nc.drawCircle(cx, cy, 4f * scaledDensity, pinPaint)
                    topY = -radius - 4f * scaledDensity
                    bottomY = radius + 4f * scaledDensity
                }
                LockStudioConst.LAYOUT_DOT_MATRIX -> {
                    val timeGlyphs = "$hourStr:$minStr"
                    val colsPerChar = intArrayOf(5, 5, 2, 5, 5)
                    val gapCols = 1.2f
                    val totalCols = 5 + 5 + 2 + 5 + 5 + gapCols * 4f
                    val cell = (w * 0.74f * effectiveScale) / totalCols
                    val totalW = totalCols * cell
                    val totalH = 7f * cell
                    val startX = alignX - when (config.alignment) {
                        1 -> 0f
                        2 -> totalW
                        else -> totalW / 2f
                    }
                    val startY = -totalH / 2f
                    val dotR = cell * 0.37f
                    val hourDotPaint = makePaint(hourWeight, false, totalH)
                    val minDotPaint = makePaint(minWeight, true, totalH)
                    val colonDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = if (effectiveMat == LockStudioConst.MATERIAL_HOLLOW) Paint.Style.STROKE else Paint.Style.FILL
                        strokeWidth = 1.6f * scaledDensity
                        color = applyArgbAlpha(secondaryArgb, effectiveOpacity)
                        if (effectiveMat == LockStudioConst.MATERIAL_NEON) {
                            setShadowLayer(12f * scaledDensity, 0f, 0f, applyArgbAlpha(secondaryArgb, 0.95f))
                        }
                    }
                    val dimDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyArgbAlpha(primaryArgb, 0.09f * (1f - dozeFactor))
                    }
                    var cursorX = startX
                    timeGlyphs.forEachIndexed { idx, ch ->
                        val bitmapRows = previewDotMatrixRows(ch)
                        val cols = colsPerChar[idx]
                        val activePaint = when {
                            ch == ':' -> colonDotPaint
                            idx >= 3 -> minDotPaint
                            else -> hourDotPaint
                        }
                        for (r in 0 until 7) {
                            val rowBits = bitmapRows[r]
                            for (c in 0 until cols) {
                                val bit = (rowBits shr (cols - 1 - c)) and 1
                                val px = cursorX + (c + 0.5f) * cell
                                val py = startY + (r + 0.5f) * cell
                                if (bit == 1) {
                                    nc.drawCircle(px, py, dotR, activePaint)
                                } else if (dozeFactor < 0.5f && ch != ':') {
                                    nc.drawCircle(px, py, dotR * 0.72f, dimDotPaint)
                                }
                            }
                        }
                        cursorX += (cols + gapCols) * cell
                    }
                    topY = startY - 4f * scaledDensity
                    bottomY = startY + totalH + 4f * scaledDensity
                }
                LockStudioConst.LAYOUT_WORD_CLOCK -> {
                    val lines = buildPreviewWordClockLines(hourInt, minInt, is24)
                    val probeHp = makePaint(hourWeight, false, baseTextSize)
                    val maxLineW = lines.maxOf { probeHp.measureText(it) }.coerceAtLeast(1f)
                    val fitSize = if (maxLineW > w * 0.86f) baseTextSize * (w * 0.86f / maxLineW) else baseTextSize
                    val hp = makePaint(hourWeight, false, fitSize)
                    val mp = makePaint(minWeight, true, fitSize * 0.92f)
                    val lineStep = fitSize * 1.02f * config.lineHeightScale
                    val totalH = lineStep * lines.size
                    var y = -totalH / 2f + lineStep * 0.80f
                    topY = y + hp.fontMetrics.ascent
                    lines.forEachIndexed { idx, line ->
                        val p = if (idx == 0) hp else mp
                        nc.drawText(line, alignX, y, p)
                        drawGlassRim(line, alignX, y, p)
                        if (idx == lines.lastIndex) bottomY = y + p.fontMetrics.descent
                        y += lineStep
                    }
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
                LockStudioConst.LAYOUT_MAGAZINE_FRAME -> {
                    val timeText = if (config.showSeconds && dozeFactor < 0.5f) "$hourStr:$minStr:$secStr" else "$hourStr:$minStr"
                    val p = makePaint(hourWeight, false, baseTextSize)
                    val fm = p.fontMetrics
                    val baseline = -(fm.ascent + fm.descent) / 2f
                    val halfRuleW = w * 0.38f
                    val topRuleY = baseline + fm.ascent - 10f * scaledDensity
                    val botRuleY = baseline + fm.descent + 12f * scaledDensity
                    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyArgbAlpha(primaryArgb, 0.55f * effectiveOpacity)
                        strokeWidth = 1.1f * scaledDensity
                    }
                    nc.drawLine(alignX - halfRuleW, topRuleY, alignX + halfRuleW, topRuleY, rulePaint)
                    nc.drawLine(alignX - halfRuleW, botRuleY, alignX + halfRuleW, botRuleY, rulePaint)
                    val issueLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                        .format(Date(nowMs)).uppercase(Locale.getDefault())
                    val mastPaint = Paint(metaPaint).apply {
                        textSize = 11f * scaledDensity * effectiveScale.coerceIn(0.8f, 1.25f)
                        letterSpacing = 0.28f
                        textAlign = Paint.Align.CENTER
                        color = applyArgbAlpha(secondaryArgb, 0.92f * effectiveOpacity)
                    }
                    nc.drawText("EDITION · $issueLabel", alignX, topRuleY - 7f * scaledDensity, mastPaint)
                    nc.drawText(timeText, alignX, baseline, p)
                    drawGlassRim(timeText, alignX, baseline, p)
                    topY = topRuleY - 20f * scaledDensity
                    bottomY = botRuleY + 8f * scaledDensity
                }
                LockStudioConst.LAYOUT_ORBIT_RINGS -> {
                    val radius = baseTextSize
                    val cx = alignX
                    val cy = 0f
                    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 2.4f * scaledDensity
                        color = applyArgbAlpha(primaryArgb, 0.18f * effectiveOpacity)
                    }
                    val outerArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = (if (aodMorph) 2.2f else 3.6f) * scaledDensity
                        color = applyArgbAlpha(primaryArgb, 0.92f * effectiveOpacity)
                    }
                    val midArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = (if (aodMorph) 1.8f else 2.8f) * scaledDensity
                        color = applyArgbAlpha(secondaryArgb, 0.92f * effectiveOpacity)
                    }
                    val rOuter = radius * 0.96f
                    val rMid = radius * 0.80f
                    val rInner = radius * 0.66f
                    nc.drawCircle(cx, cy, rOuter, trackPaint)
                    nc.drawCircle(cx, cy, rMid, trackPaint)
                    val hourSweep = ((cal.get(Calendar.HOUR) + minInt / 60f) / 12f) * 360f
                    val minSweep = ((minInt + secInt / 60f) / 60f) * 360f
                    nc.drawArc(RectF(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter), -90f, hourSweep.coerceAtLeast(8f), false, outerArc)
                    nc.drawArc(RectF(cx - rMid, cy - rMid, cx + rMid, cy + rMid), -90f, minSweep.coerceAtLeast(6f), false, midArc)
                    if (config.showSeconds && dozeFactor < 0.5f) {
                        val secSweep = (secInt / 60f) * 360f
                        val innerArc = Paint(midArc).apply {
                            strokeWidth = 1.8f * scaledDensity
                            color = applyArgbAlpha(0xFFFFFFFF.toInt(), 0.78f * effectiveOpacity)
                        }
                        nc.drawArc(RectF(cx - rInner, cy - rInner, cx + rInner, cy + rInner), -90f, secSweep.coerceAtLeast(4f), false, innerArc)
                    }
                    val corePaint = makePaint(hourWeight, false, radius * 0.44f).apply {
                        textAlign = Paint.Align.CENTER
                    }
                    val cfm = corePaint.fontMetrics
                    val cBase = -(cfm.ascent + cfm.descent) / 2f
                    val coreText = "$hourStr:$minStr"
                    nc.drawText(coreText, cx, cBase, corePaint)
                    drawGlassRim(coreText, cx, cBase, corePaint)
                    topY = -radius - 6f * scaledDensity
                    bottomY = radius + 6f * scaledDensity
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
    timeSec: Float = 0f,
): Shader? {
    val w = width.coerceAtLeast(1f)
    val h = height.coerceAtLeast(1f)
    return when (material) {
        LockStudioConst.MATERIAL_LIQUID_GLASS -> createPreviewAgsl(PREVIEW_LIQUID_GLASS_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_GYRO_METALLIC -> createPreviewAgsl(PREVIEW_GYRO_METALLIC_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_IRIDESCENT -> createPreviewAgsl(PREVIEW_IRIDESCENT_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_LIQUID_CHROME -> createPreviewAgsl(PREVIEW_LIQUID_CHROME_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_AURORA_SILK -> createPreviewAgsl(PREVIEW_AURORA_SILK_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity, timeSec)
        LockStudioConst.MATERIAL_FROSTED_GLASS -> createPreviewAgsl(PREVIEW_FROSTED_GLASS_AGSL, w, h, tiltX, tiltY, primaryArgb, secondaryArgb, opacity)
        LockStudioConst.MATERIAL_GRADIENT -> LinearGradient(
            -w * 0.45f, -h * 0.45f, w * 0.45f, h * 0.45f,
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
    timeSec: Float? = null,
): Shader? = runCatching {
    RuntimeShader(src).apply {
        setFloatUniform("uSize", w, h)
        setFloatUniform("uTilt", tiltX, tiltY)
        setFloatUniform("uTint", AndroidColor.red(primaryArgb) / 255f, AndroidColor.green(primaryArgb) / 255f, AndroidColor.blue(primaryArgb) / 255f, 1f)
        setFloatUniform("uAccent", AndroidColor.red(secondaryArgb) / 255f, AndroidColor.green(secondaryArgb) / 255f, AndroidColor.blue(secondaryArgb) / 255f, 1f)
        setFloatUniform("uOpacity", opacity.coerceIn(0.15f, 1f))
        if (timeSec != null) {
            setFloatUniform("uTime", timeSec)
        }
    }
}.getOrNull()

private fun applyArgbAlpha(argb: Int, alphaFraction: Float): Int {
    val a = (AndroidColor.alpha(argb) * alphaFraction.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
    return AndroidColor.argb(a, AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
}

/** The typeface the clock uses for [fontFamily] at [weight], for font samples in the editor. */
internal fun lockStudioTypeface(fontFamily: Int, weight: Int): Typeface =
    resolvePreviewTypeface(fontFamily, weight, 0f)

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

private data class PreviewClockPlacement(
    val anchorX: Float,
    val anchorY: Float,
    val effectiveScale: Float,
    val topScreenPx: Float,
    val bottomScreenPx: Float,
)

private fun estimatePreviewLocalExtents(
    config: LockStudioConfig,
    w: Float,
    scaledDensity: Float,
    scale: Float,
    wordLineCount: Int = 2,
): Pair<Float, Float> {
    val lineH = config.lineHeightScale
    var topY: Float
    var bottomY: Float

    when (config.layout) {
        LockStudioConst.LAYOUT_HORIZONTAL -> {
            val ts = w * 0.25f * scale
            topY = -0.58f * ts
            bottomY = 0.58f * ts
        }
        LockStudioConst.LAYOUT_MINIMAL_PILL -> {
            val ts = w * 0.19f * scale
            val padY = 14f * scaledDensity
            topY = -0.58f * ts - padY
            bottomY = 0.58f * ts + padY
        }
        LockStudioConst.LAYOUT_SPLIT_BAR -> {
            val ts = w * 0.24f * scale
            topY = -0.58f * ts
            bottomY = 0.58f * ts
        }
        LockStudioConst.LAYOUT_ANALOG_HYBRID -> {
            val r = w * 0.24f * scale
            topY = -r - 4f * scaledDensity
            bottomY = r + 4f * scaledDensity
        }
        LockStudioConst.LAYOUT_DOT_MATRIX -> {
            val cell = (w * 0.74f * scale) / 25.5f
            val totalH = cell * 7f
            topY = -totalH / 2f - 4f * scaledDensity
            bottomY = totalH / 2f + 4f * scaledDensity
        }
        LockStudioConst.LAYOUT_WORD_CLOCK -> {
            val ts = w * 0.145f * scale
            val step = ts * 1.02f * lineH
            val totalH = step * wordLineCount.coerceIn(2, 3).toFloat()
            topY = -totalH / 2f
            bottomY = totalH / 2f + ts * 0.24f
        }
        LockStudioConst.LAYOUT_MAGAZINE_FRAME -> {
            val ts = w * 0.24f * scale
            topY = -0.58f * ts - 26f * scaledDensity
            bottomY = 0.58f * ts + 22f * scaledDensity
        }
        LockStudioConst.LAYOUT_ORBIT_RINGS -> {
            val r = w * 0.26f * scale
            topY = -r - 6f * scaledDensity
            bottomY = r + 6f * scaledDensity
        }
        LockStudioConst.LAYOUT_DIAGONAL -> {
            val ts = w * 0.34f * scale
            val stepY = ts * 0.42f * lineH
            topY = -stepY - 0.92f * ts
            bottomY = stepY + 0.80f * ts
        }
        LockStudioConst.LAYOUT_ASYMMETRIC -> {
            val ts = w * 0.34f * scale
            topY = -0.68f * ts
            bottomY = 0.68f * ts
        }
        LockStudioConst.LAYOUT_VERTICAL -> {
            val ts = w * 0.28f * scale
            val lineStep = ts * 0.88f * lineH
            val totalH = lineStep * 4f
            val firstY = -totalH / 2f + lineStep * 0.82f
            topY = firstY - 0.92f * ts
            bottomY = firstY + lineStep * 3f + 0.24f * ts
        }
        else -> {
            val ts = when (config.layout) {
                LockStudioConst.LAYOUT_GIANT_BLEED -> w * 0.54f * scale
                LockStudioConst.LAYOUT_EDITORIAL -> w * 0.36f * scale
                else -> w * 0.38f * scale
            }
            val lineGap = ts * 0.84f * lineH
            topY = -lineGap * 0.10f - 0.92f * ts
            bottomY = lineGap * 0.90f + 0.24f * ts
        }
    }

    val metaSize = 15.5f * scaledDensity * scale.coerceIn(0.75f, 1.35f)
    if (config.showDate) {
        when (config.datePosition) {
            LockStudioConst.DATE_BELOW -> bottomY += 26f * scaledDensity + metaSize * 0.35f
            LockStudioConst.DATE_EDITORIAL_HEADER -> topY -= 12f * scaledDensity + metaSize * 1.05f
            else -> topY -= 18f * scaledDensity + metaSize * 1.05f
        }
    }
    if (config.tagline.isNotBlank()) {
        val tagExtra = if (config.showDate && config.datePosition == LockStudioConst.DATE_BELOW) {
            28f * scaledDensity
        } else {
            30f * scaledDensity
        }
        bottomY += tagExtra
    }
    return topY to bottomY
}

private fun computePreviewClockPlacement(
    config: LockStudioConfig,
    w: Float,
    h: Float,
    scaledDensity: Float,
    statusBarPx: Float,
    compactProgress: Float,
    wordLineCount: Int = 2,
): PreviewClockPlacement {
    val (fullTop, fullBottom) = estimatePreviewLocalExtents(config, w, scaledDensity, config.scale, wordLineCount)
    val fullBlockH = (fullBottom - fullTop).coerceAtLeast(1f)

    val maxCompactH = when (config.layout) {
        LockStudioConst.LAYOUT_HORIZONTAL,
        LockStudioConst.LAYOUT_MINIMAL_PILL,
        LockStudioConst.LAYOUT_ASYMMETRIC,
        LockStudioConst.LAYOUT_SPLIT_BAR,
        LockStudioConst.LAYOUT_DOT_MATRIX -> min(148f * scaledDensity, h * 0.175f)
        LockStudioConst.LAYOUT_ANALOG_HYBRID,
        LockStudioConst.LAYOUT_ORBIT_RINGS -> min(172f * scaledDensity, h * 0.20f)
        LockStudioConst.LAYOUT_MAGAZINE_FRAME -> min(168f * scaledDensity, h * 0.195f)
        else -> min(188f * scaledDensity, h * 0.215f)
    }

    val compactScale = min(
        config.scale * 0.84f,
        config.scale * (maxCompactH / fullBlockH),
    ).coerceIn(0.36f, 1.00f)

    val (compactTop, _) = estimatePreviewLocalExtents(config, w, scaledDensity, compactScale, wordLineCount)
    val compactAnchorY = (statusBarPx + 14f * scaledDensity) - compactTop

    val normalAnchorY = h * (0.5f + config.offsetY)
    val t = compactProgress.coerceIn(0f, 1f)
    val effectiveScale = config.scale + (compactScale - config.scale) * t
    val anchorX = w * (0.5f + config.offsetX * (1f - t * 0.75f))
    val anchorY = normalAnchorY + (compactAnchorY - normalAnchorY) * t

    val (curTop, curBottom) = estimatePreviewLocalExtents(config, w, scaledDensity, effectiveScale, wordLineCount)
    return PreviewClockPlacement(
        anchorX = anchorX,
        anchorY = anchorY,
        effectiveScale = effectiveScale,
        topScreenPx = anchorY + curTop,
        bottomScreenPx = anchorY + curBottom,
    )
}

/**
 * The clock block's box on a [w] x [h] px screen, laid out as [PreviewClockCanvas] and the
 * lockscreen lay it out (rotation ignored). Depth Auto-fit measures the subject against it.
 */
internal fun lockStudioClockBox(config: LockStudioConfig, w: Float, h: Float, density: Float): RectF {
    val uiScale = (w / (390f * density)).coerceIn(0.32f, 1.35f)
    val sd = density * uiScale
    val p = computePreviewClockPlacement(
        config = config,
        w = w,
        h = h,
        scaledDensity = sd,
        statusBarPx = 44f * sd,
        compactProgress = 0f,
    )
    // Widest line of the layout as a share of the screen width at scale 1 (sizes as drawn below).
    val widthShare = when (config.layout) {
        LockStudioConst.LAYOUT_HORIZONTAL -> 0.75f
        LockStudioConst.LAYOUT_GIANT_BLEED -> 0.66f
        LockStudioConst.LAYOUT_DIAGONAL -> 0.62f
        LockStudioConst.LAYOUT_EDITORIAL -> 0.46f
        LockStudioConst.LAYOUT_ASYMMETRIC -> 0.60f
        LockStudioConst.LAYOUT_VERTICAL -> 0.34f
        LockStudioConst.LAYOUT_MINIMAL_PILL -> 0.62f
        LockStudioConst.LAYOUT_SPLIT_BAR -> 0.72f
        LockStudioConst.LAYOUT_ANALOG_HYBRID -> 0.50f
        LockStudioConst.LAYOUT_DOT_MATRIX -> 0.74f
        LockStudioConst.LAYOUT_WORD_CLOCK -> 0.70f
        LockStudioConst.LAYOUT_MAGAZINE_FRAME -> 0.72f
        LockStudioConst.LAYOUT_ORBIT_RINGS -> 0.54f
        else -> 0.48f
    }
    val half = (w * widthShare * p.effectiveScale * config.stretchX / 2f).coerceAtMost(w / 2f)
    val alignX = when (config.alignment) {
        1 -> -w * 0.36f + half
        2 -> w * 0.36f - half
        else -> 0f
    }
    val cx = p.anchorX + alignX
    return RectF(
        (cx - half).coerceAtLeast(0f),
        p.topScreenPx.coerceAtLeast(0f),
        (cx + half).coerceAtMost(w),
        p.bottomScreenPx.coerceAtMost(h),
    )
}

private fun previewDotMatrixRows(ch: Char): IntArray = when (ch) {
    '0' -> intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110)
    '1' -> intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110)
    '2' -> intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111)
    '3' -> intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b00001, 0b10001, 0b01110)
    '4' -> intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010)
    '5' -> intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110)
    '6' -> intArrayOf(0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110)
    '7' -> intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000)
    '8' -> intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110)
    '9' -> intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100)
    ':' -> intArrayOf(0b00, 0b00, 0b11, 0b00, 0b11, 0b00, 0b00)
    else -> intArrayOf(0, 0, 0, 0, 0, 0, 0)
}

private fun buildPreviewWordClockLines(hour: Int, minute: Int, is24h: Boolean): List<String> {
    val ones = arrayOf(
        "ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE",
        "TEN", "ELEVEN", "TWELVE", "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN",
        "SEVENTEEN", "EIGHTEEN", "NINETEEN",
    )
    val tens = arrayOf("", "", "TWENTY", "THIRTY", "FORTY", "FIFTY")
    val hourWord = when {
        hour == 0 -> if (is24h) "ZERO" else "TWELVE"
        hour < 20 -> ones[hour]
        hour == 20 -> "TWENTY"
        else -> "TWENTY ${ones[hour - 20]}"
    }
    return when {
        minute == 0 -> listOf(hourWord, "O'CLOCK")
        minute < 10 -> listOf(hourWord, "OH ${ones[minute]}")
        minute < 20 -> listOf(hourWord, ones[minute])
        minute % 10 == 0 -> listOf(hourWord, tens[minute / 10])
        else -> listOf(hourWord, tens[minute / 10], ones[minute % 10])
    }
}

private fun buildPreviewBackdropFilter(style: Int, primaryArgb: Int, secondaryArgb: Int): ColorFilter? {
    return when (style) {
        LockStudioConst.BACKDROP_COLOR_POP_BW -> {
            val m = ColorMatrix().apply { setToSaturation(0f) }
            val contrast = ColorMatrix(
                floatArrayOf(
                    1.18f, 0f, 0f, 0f, -18f,
                    0f, 1.18f, 0f, 0f, -18f,
                    0f, 0f, 1.18f, 0f, -18f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
            m.timesAssign(contrast)
            ColorFilter.colorMatrix(m)
        }
        LockStudioConst.BACKDROP_CINEMA -> {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0.04f, 0f, 0f, 6f,
                        0f, 1.02f, 0.03f, 0f, 0f,
                        -0.03f, 0.02f, 0.94f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
        LockStudioConst.BACKDROP_POSTER -> {
            val r = AndroidColor.red(secondaryArgb) / 255f
            val g = AndroidColor.green(secondaryArgb) / 255f
            val b = AndroidColor.blue(secondaryArgb) / 255f
            val pr = AndroidColor.red(primaryArgb) / 255f
            val pg = AndroidColor.green(primaryArgb) / 255f
            val pb = AndroidColor.blue(primaryArgb) / 255f
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.30f * (0.45f + pr * 0.55f), 0.59f * (0.45f + r * 0.55f), 0.11f, 0f, r * 28f,
                        0.30f * (0.45f + pg * 0.55f), 0.59f * (0.45f + g * 0.55f), 0.11f, 0f, g * 28f,
                        0.30f * (0.45f + pb * 0.55f), 0.59f * (0.45f + b * 0.55f), 0.11f, 0f, b * 28f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
        else -> null
    }
}

@Composable
private fun PreviewAmbientEffectCanvas(
    effect: Int,
    timeSec: Float,
    tiltX: Float,
    tiltY: Float,
    primaryArgb: Int,
    secondaryArgb: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val primaryCol = Color(primaryArgb)
        val accentCol = Color(secondaryArgb)
        val scale = (w / 412f).coerceIn(0.30f, 1.25f)

        when (effect) {
            LockStudioConst.AMBIENT_BOKEH -> {
                for (i in 0 until 14) {
                    val seed = i * 1.618033f
                    val baseX = ((seed * 3.7f) % 1f) * w
                    val speed = 0.025f + (i % 4) * 0.012f
                    val baseY = (1f - ((seed * 2.1f + timeSec * speed) % 1.15f)) * h
                    val driftX = sin(timeSec * 0.7f + seed * 6f) * (16f + (i % 3) * 10f) * scale + tiltX * (18f + i * 2f) * scale
                    val driftY = tiltY * (14f + i * 1.5f) * scale
                    val radius = (18f + (i % 5) * 16f) * scale
                    val col = if (i % 2 == 0) accentCol else primaryCol
                    val orbAlpha = 0.14f + 0.10f * sin(timeSec * 1.2f + seed * 4f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = orbAlpha), Color.Transparent),
                            center = Offset(baseX + driftX, baseY + driftY),
                            radius = radius,
                        ),
                        radius = radius,
                        center = Offset(baseX + driftX, baseY + driftY),
                    )
                }
            }
            LockStudioConst.AMBIENT_STARLIGHT -> {
                for (i in 0 until 28) {
                    val seed = i * 2.39996f
                    val x = ((seed * 4.13f) % 1f) * w + tiltX * (8f + (i % 4) * 4f) * scale
                    val y = (1f - ((seed * 1.73f + timeSec * (0.018f + (i % 3) * 0.008f)) % 1.05f)) * h + tiltY * 8f * scale
                    val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(timeSec * (1.8f + i % 4) + seed * 7f))
                    val r = (1.6f + (i % 3) * 1.2f) * scale
                    drawCircle(
                        color = (if (i % 3 == 0) accentCol else Color.White).copy(alpha = twinkle * 0.78f),
                        radius = r,
                        center = Offset(x, y),
                    )
                }
            }
            LockStudioConst.AMBIENT_AURORA -> {
                for (band in 0 until 3) {
                    val path = Path()
                    val baseY = h * (0.20f + band * 0.13f) + tiltY * 22f * scale
                    val amp = h * (0.045f + band * 0.015f)
                    val step = w / 16f
                    path.moveTo(0f, baseY)
                    for (s in 0..16) {
                        val px = s * step
                        val phase = (px / w) * 2f * PI.toFloat() + timeSec * (0.45f + band * 0.18f) + band * 1.7f + tiltX * 1.4f
                        val py = baseY + sin(phase) * amp
                        path.lineTo(px, py)
                    }
                    val col = when (band) {
                        0 -> accentCol.copy(alpha = 0.24f)
                        1 -> primaryCol.copy(alpha = 0.18f)
                        else -> Color(0xFF38BDF8).copy(alpha = 0.16f)
                    }
                    drawPath(
                        path = path,
                        color = col,
                        style = Stroke(width = (56f + band * 24f) * scale, cap = StrokeCap.Round),
                    )
                }
            }
            LockStudioConst.AMBIENT_RAIN -> {
                for (i in 0 until 24) {
                    val seed = i * 1.913f
                    val x = ((seed * 5.17f) % 1f) * w + tiltX * 14f * scale
                    val y = ((seed * 3.11f + timeSec * (0.48f + (i % 4) * 0.14f)) % 1.2f - 0.1f) * h
                    val len = (24f + (i % 4) * 14f) * scale
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f + (i % 3) * 0.07f),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.14f, y + len),
                        strokeWidth = 1.4f * scale,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private const val PREVIEW_ALPHA_EDGE_FEATHER_AGSL = """
    uniform shader inputShader;
    uniform float uRadius;

    half4 main(float2 fragCoord) {
        half4 center = inputShader.eval(fragCoord);
        float cA = float(center.a);
        if (cA <= 0.004 || uRadius <= 0.4) {
            return center;
        }
        float r = uRadius;
        float d = r * 0.7071;
        float a = cA * 2.0;
        a += float(inputShader.eval(fragCoord + float2( r,  0.0)).a);
        a += float(inputShader.eval(fragCoord + float2(-r,  0.0)).a);
        a += float(inputShader.eval(fragCoord + float2(0.0,  r )).a);
        a += float(inputShader.eval(fragCoord + float2(0.0, -r )).a);
        a += float(inputShader.eval(fragCoord + float2( d,   d )).a);
        a += float(inputShader.eval(fragCoord + float2(-d,   d )).a);
        a += float(inputShader.eval(fragCoord + float2( d,  -d )).a);
        a += float(inputShader.eval(fragCoord + float2(-d,  -d )).a);
        float avgA = a * 0.1;
        float newA = min(cA, avgA);
        float scale = newA / max(cA, 0.004);
        return half4(half3(float3(center.rgb) * scale), half(newA));
    }
"""

private fun createPreviewAlphaEdgeFeatherEffect(featherPx: Float): RenderEffect? {
    if (featherPx < 0.5f) return null
    return runCatching {
        val shader = RuntimeShader(PREVIEW_ALPHA_EDGE_FEATHER_AGSL).apply {
            setFloatUniform("uRadius", (featherPx * 0.45f).coerceIn(0.5f, 8f))
        }
        RenderEffect.createRuntimeShaderEffect(shader, "inputShader")
    }.getOrNull()
}
