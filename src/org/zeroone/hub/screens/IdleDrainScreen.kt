/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.ChargingHistoryStore
import org.zeroone.hub.data.IdleDrainStore
import org.zeroone.hub.data.IdleDrainStore.IdleSession
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSereneWellRow
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.hub.ui.squishable

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdleDrainScreen(
    onOpenChargingHistory: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var sessions by remember { mutableStateOf<List<IdleSession>>(emptyList()) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showClear by remember { mutableStateOf(false) }
    val bootStats = remember { IdleDrainStore.readBootSleepStats() }

    LaunchedEffect(Unit) {
        sessions = withContext(Dispatchers.IO) { IdleDrainStore.load() }
    }

    val selected = remember(sessions, selectedId) {
        sessions.firstOrNull { it.id == selectedId } ?: sessions.firstOrNull()
    }
    val todayWord = stringResource(R.string.ch_today)
    val yesterdayWord = stringResource(R.string.ch_yesterday)

    HubPage(
        title = stringResource(R.string.idle_title),
        subtitle = stringResource(R.string.idle_subtitle),
        onBack = onBack,
        actions = {
            if (sessions.isNotEmpty()) {
                HubTopBarCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.ch_clear_history),
                    onClick = {
                        haptic(Haptic.CLICK)
                        showClear = true
                    },
                )
            }
        },
    ) {
        // 1. Hero Card: Latest/Selected Idle Session OR Since-Boot Deep Sleep Overview
        item(key = "idle_hero") {
            HubSilkHeroCard(serene = serene) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HubGlassChip(serene = serene) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                if (selected != null) R.string.idle_chip_session
                                else R.string.idle_chip_since_boot
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = serene.heroOnContent,
                        )
                    }
                    HubGlassChip(serene = serene) {
                        Text(
                            text = stringResource(
                                R.string.idle_chip_boot_sleep,
                                bootStats.deepSleepPct.roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = serene.heroOnContent,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (selected != null) {
                    val ts = ChargingHistoryStore.formatSessionTimestamp(
                        context, selected.startTime, todayWord, yesterdayWord
                    )
                    Text(
                        text = stringResource(R.string.idle_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${selected.startLevel}% → ${selected.endLevel}% (-${selected.levelDrop}%) · $ts",
                        style = MaterialTheme.typography.bodySmall,
                        color = serene.heroOnContent.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(12.dp))

                    // Deep Sleep vs Awake visual bar
                    val sleepFrac = (selected.deepSleepPct / 100f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(serene.heroPillBg),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(sleepFrac)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(serene.okDot.copy(alpha = 0.75f), colors.primary)
                                    )
                                ),
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IdleMetricBox(
                            label = stringResource(R.string.idle_metric_drain_hr),
                            primary = String.format(Locale.US, "%.2f%%/h", selected.drainPerHourPct),
                            secondary = "-${selected.levelDrop}%",
                            accent = drainColor(selected.drainPerHourPct, serene.isDark),
                            serene = serene,
                            modifier = Modifier.weight(1f),
                        )
                        IdleMetricBox(
                            label = stringResource(R.string.idle_metric_deep_sleep),
                            primary = "${selected.deepSleepPct.roundToInt()}%",
                            secondary = ChargingHistoryStore.formatDuration(selected.deepSleepSec, compact = true),
                            accent = serene.okDot,
                            serene = serene,
                            modifier = Modifier.weight(1f),
                        )
                        IdleMetricBox(
                            label = stringResource(R.string.idle_metric_awake),
                            primary = ChargingHistoryStore.formatDuration(selected.awakeSec, compact = true),
                            secondary = ChargingHistoryStore.formatDuration(selected.durationSec, compact = true),
                            accent = colors.primary,
                            serene = serene,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.idle_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.idle_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = serene.heroOnContent.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IdleMetricBox(
                            label = stringResource(R.string.idle_metric_deep_sleep),
                            primary = "${bootStats.deepSleepPct.roundToInt()}%",
                            secondary = ChargingHistoryStore.formatDuration(bootStats.deepSleepSec.toInt(), compact = true),
                            accent = serene.okDot,
                            serene = serene,
                            modifier = Modifier.weight(1f),
                        )
                        IdleMetricBox(
                            label = stringResource(R.string.idle_metric_awake),
                            primary = ChargingHistoryStore.formatDuration(bootStats.awakeSec.toInt(), compact = true),
                            secondary = ChargingHistoryStore.formatDuration(bootStats.totalUptimeSec.toInt(), compact = true),
                            accent = colors.primary,
                            serene = serene,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 2. Multi-Session Drain & Deep Sleep Trend Curve
        if (sessions.size >= 2) {
            item(key = "idle_curve") {
                val recent = remember(sessions) { sessions.take(7).reversed() }
                HubSereneSectionCard(
                    title = stringResource(R.string.idle_curve_title),
                    icon = Icons.Rounded.Insights,
                    serene = serene,
                ) {
                    IdleDrainCurve(
                        sessions = recent,
                        drainColor = if (serene.isDark) Color(0xFFF38BA8) else Color(0xFFDC2626),
                        sleepColor = serene.okDot,
                        gridColor = colors.onSurface.copy(alpha = 0.10f),
                    )
                    Spacer(Modifier.height(8.dp))
                    val avgDrain = recent.map { it.drainPerHourPct }.average()
                    val avgSleep = recent.map { it.deepSleepPct }.average()
                    Text(
                        text = stringResource(
                            R.string.idle_curve_footer,
                            String.format(Locale.US, "%.2f%%/h", avgDrain),
                            avgSleep.roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        // 3. Recent Idle Sessions List
        if (sessions.isNotEmpty()) {
            item(key = "idle_list") {
                HubSereneSectionCard(
                    title = stringResource(R.string.idle_recent_title),
                    icon = Icons.Rounded.History,
                    serene = serene,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sessions.take(12).forEach { s ->
                            val isSel = s.id == selected?.id
                            val ts = ChargingHistoryStore.formatSessionTimestamp(
                                context, s.startTime, todayWord, yesterdayWord
                            )
                            val dur = ChargingHistoryStore.formatDuration(s.durationSec, compact = true)
                            val dot = drainColor(s.drainPerHourPct, serene.isDark)
                            Surface(
                                onClick = {
                                    haptic(Haptic.CLICK)
                                    selectedId = s.id
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSel) serene.tonalActive.copy(alpha = 0.6f) else serene.well,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = if (isSel) BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.fillMaxWidth().squishable(scaleDown = 0.985f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "$ts · $dur",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "-${s.levelDrop}% (${s.startLevel}→${s.endLevel}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = dot,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.2f%%/h", s.drainPerHourPct),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.idle_row_sleep,
                                                s.deepSleepPct.roundToInt(),
                                                ChargingHistoryStore.formatDuration(s.awakeSec, compact = true),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cross-link to Charging History
        item(key = "idle_link_ch") {
            HubSereneSectionCard(
                title = stringResource(R.string.idle_companion_title),
                icon = Icons.Rounded.BatteryChargingFull,
                serene = serene,
            ) {
                HubSereneWellRow(
                    title = stringResource(R.string.ch_title),
                    summary = stringResource(R.string.ch_home_summary),
                    icon = Icons.Rounded.BatteryChargingFull,
                    serene = serene,
                    onClick = onOpenChargingHistory,
                )
            }
        }
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            containerColor = serene.card,
            title = { Text(stringResource(R.string.idle_clear_title)) },
            text = { Text(stringResource(R.string.idle_clear_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClear = false
                        scope.launch {
                            withContext(Dispatchers.IO) { IdleDrainStore.clear() }
                            selectedId = null
                            sessions = emptyList()
                        }
                    }
                ) {
                    Text(stringResource(R.string.ch_clear_confirm), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun IdleMetricBox(
    label: String,
    primary: String,
    secondary: String,
    accent: Color,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    Surface(shape = RoundedCornerShape(16.dp), color = serene.heroCardBg, contentColor = serene.heroOnContent, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
            )
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.70f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IdleDrainCurve(
    sessions: List<IdleSession>,
    drainColor: Color,
    sleepColor: Color,
    gridColor: Color,
) {
    val maxDrain = max(2.0f, (sessions.maxOfOrNull { it.drainPerHourPct } ?: 2.0f) * 1.25f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        val padX = 14.dp.toPx()
        val padY = 14.dp.toPx()
        val w = (size.width - padX * 2).coerceAtLeast(1f)
        val h = (size.height - padY * 2).coerceAtLeast(1f)
        val bottomY = padY + h

        for (i in 0..2) {
            val y = padY + h * (i / 2f)
            drawLine(gridColor, Offset(padX, y), Offset(padX + w, y), strokeWidth = 1.dp.toPx())
        }
        if (sessions.size < 2) return@Canvas

        fun xAt(i: Int) = padX + w * (i.toFloat() / (sessions.size - 1))
        val sleepPts = sessions.mapIndexed { i, s ->
            Offset(xAt(i), bottomY - h * (s.deepSleepPct / 100f).coerceIn(0f, 1f))
        }
        val drainPts = sessions.mapIndexed { i, s ->
            Offset(xAt(i), bottomY - h * (s.drainPerHourPct / maxDrain).coerceIn(0f, 1f))
        }

        fun drawSmooth(pts: List<Offset>, col: Color) {
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 0 until pts.size - 1) {
                    val mid = (pts[i].x + pts[i + 1].x) / 2f
                    cubicTo(mid, pts[i].y, mid, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
                }
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(pts.last().x, bottomY)
                lineTo(pts.first().x, bottomY)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(col.copy(alpha = 0.22f), Color.Transparent)))
            drawPath(path, col, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            pts.forEach { drawCircle(col, 3.6.dp.toPx(), it) }
        }
        drawSmooth(sleepPts, sleepColor)
        drawSmooth(drainPts, drainColor)
    }
}

private fun drainColor(drainPerHour: Float, isDark: Boolean): Color = when {
    drainPerHour >= 1.5f -> if (isDark) Color(0xFFF38BA8) else Color(0xFFDC2626)
    drainPerHour >= 0.8f -> if (isDark) Color(0xFFF6C177) else Color(0xFFD97706)
    else -> if (isDark) Color(0xFF6EE7A0) else Color(0xFF15803D)
}
