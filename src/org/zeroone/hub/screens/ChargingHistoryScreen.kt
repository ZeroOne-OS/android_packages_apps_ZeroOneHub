/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.data.ChargingHistoryStore
import org.zeroone.hub.data.ChargingHistoryStore.HistoryData
import org.zeroone.hub.data.ChargingHistoryStore.LiveSnapshot
import org.zeroone.hub.data.ChargingHistoryStore.Session
import org.zeroone.hub.ui.Haptic
import org.zeroone.hub.ui.HubGlassChip
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.HubSerenePalette
import org.zeroone.hub.ui.HubSereneSectionCard
import org.zeroone.hub.ui.HubSilkHeroCard
import org.zeroone.hub.ui.HubTopBarCircleButton
import org.zeroone.hub.ui.rememberHaptic
import org.zeroone.hub.ui.rememberHubSerenePalette
import org.zeroone.hub.ui.squishable
import org.zeroone.support.expressive.ExpressiveSwitch

private enum class CurveMetric { BOTH, POWER, TEMP }
private enum class CurveScope { RECENT_7, TIMELINE }
private enum class HistoryFilter { ALL, FAST, WARM }

private data class ChartPoint(
    val xLabel: String,
    val powerW: Float,
    val tempC: Float,
    val subtitle: String,
    val sessionId: Long?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChargingHistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptic()
    val serene = rememberHubSerenePalette()
    val colors = MaterialTheme.colorScheme

    var history by remember { mutableStateOf(HistoryData(active = null, sessions = emptyList())) }
    var live by remember { mutableStateOf<LiveSnapshot?>(null) }
    var selectedSessionId by remember { mutableStateOf<Long?>(null) }
    var showDetails by remember { mutableStateOf(false) }
    var curveMetric by remember { mutableStateOf(CurveMetric.BOTH) }
    var curveScope by remember { mutableStateOf(CurveScope.RECENT_7) }
    var showFullHistorySheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Load persisted sessions + live battery telemetry; refresh every 2.5s while plugged in
    LaunchedEffect(resumeTick) {
        val initialHistory = withContext(Dispatchers.IO) { ChargingHistoryStore.load() }
        val initialLive = withContext(Dispatchers.IO) { ChargingHistoryStore.readLiveSnapshot(context) }
        history = initialHistory
        live = initialLive
        // Default to Timeline when only 1 session (or live charge) exists so the curve is rich right away
        val totalCount = initialHistory.sessions.size + if (initialHistory.active != null) 1 else 0
        if (totalCount <= 1) {
            curveScope = CurveScope.TIMELINE
        }
        while (true) {
            delay(if (live?.isPlugged == true) 2500L else 6000L)
            val snap = withContext(Dispatchers.IO) { ChargingHistoryStore.readLiveSnapshot(context) }
            val updated = withContext(Dispatchers.IO) { ChargingHistoryStore.load() }
            live = snap
            history = updated
        }
    }

    // Build combined display list (active ongoing session if plugged in, plus finished history)
    val allSessions = remember(history, live) {
        buildList {
            val active = history.active
            if (active != null && live?.isPlugged == true) {
                // Overlay instant live readings on the active session so numbers feel immediate
                val snap = live!!
                add(
                    active.copy(
                        endLevel = snap.level,
                        maxWatts = max(active.maxWatts, snap.watts),
                        maxTempC = max(active.maxTempC, snap.tempC),
                        maxVoltageMv = max(active.maxVoltageMv, snap.voltageMv),
                        peakCurrentMa = max(active.peakCurrentMa, snap.currentMa),
                        thermalCapC = if (snap.thermalCapEnabled) snap.thermalCapC else active.thermalCapC,
                        thermalCapActive = active.thermalCapActive || snap.thermalCapEnabled || snap.thermalPausedNow,
                        isLive = true,
                    )
                )
            } else if (live?.isPlugged == true) {
                // Brand-new plug-in before BatteryService finishes first checkpoint write
                val snap = live!!
                val now = System.currentTimeMillis()
                add(
                    Session(
                        id = -1L,
                        startTime = now,
                        endTime = now,
                        durationSec = 0,
                        startLevel = snap.level,
                        endLevel = snap.level,
                        plugType = snap.plugType,
                        avgWatts = snap.watts,
                        maxWatts = snap.watts,
                        avgTempC = snap.tempC,
                        maxTempC = snap.tempC,
                        minTempC = snap.tempC,
                        maxVoltageMv = snap.voltageMv,
                        peakCurrentMa = snap.currentMa,
                        addedMah = 0,
                        addedWh = 0f,
                        thermalCapC = snap.thermalCapC,
                        thermalCapActive = snap.thermalCapEnabled || snap.thermalPausedNow,
                        thermalThrottleEvents = if (snap.thermalPausedNow) 1 else 0,
                        samples = listOf(ChargingHistoryStore.Sample(0, snap.watts, snap.tempC, snap.level)),
                        isLive = true,
                    )
                )
            }
            addAll(history.sessions)
        }
    }

    val selectedSession = remember(allSessions, selectedSessionId) {
        allSessions.firstOrNull { it.id == selectedSessionId } ?: allSessions.firstOrNull()
    }
    val isViewingLatest = selectedSession == null || selectedSession.id == allSessions.firstOrNull()?.id

    val todayWord = stringResource(R.string.ch_today)
    val yesterdayWord = stringResource(R.string.ch_yesterday)

    HubPage(
        title = stringResource(R.string.ch_title),
        subtitle = stringResource(R.string.ch_subtitle),
        onBack = onBack,
        actions = {
            if (history.sessions.isNotEmpty()) {
                HubTopBarCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.ch_clear_history),
                    onClick = {
                        haptic(Haptic.CLICK)
                        showClearConfirm = true
                    },
                )
            }
        },
    ) {
        if (selectedSession == null) {
            item(key = "ch_empty") {
                EmptyChargingHistoryCard(
                    live = live,
                    serene = serene,
                )
            }
        } else {
            // 1. Hero Summary Card (Live or Selected Session)
            item(key = "ch_hero") {
                SessionHeroCard(
                    session = selectedSession,
                    live = if (selectedSession.isLive) live else null,
                    isLatest = isViewingLatest,
                    showDetails = showDetails,
                    onToggleDetails = {
                        haptic(if (it) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
                        showDetails = it
                    },
                    onResetLatest = {
                        haptic(Haptic.CLICK)
                        selectedSessionId = allSessions.firstOrNull()?.id
                    },
                    todayWord = todayWord,
                    yesterdayWord = yesterdayWord,
                    serene = serene,
                )
            }

            // 2. Interactive Power & Temp Curve Card
            item(key = "ch_curve") {
                val recentForChart = remember(allSessions) {
                    allSessions.take(7).reversed()
                }
                val canCompareRecent = recentForChart.size >= 2
                val effectiveScope = if (canCompareRecent) curveScope else CurveScope.TIMELINE

                val chartPoints = remember(effectiveScope, recentForChart, selectedSession, todayWord, yesterdayWord) {
                    if (effectiveScope == CurveScope.RECENT_7) {
                        recentForChart.map { s ->
                            ChartPoint(
                                xLabel = if (s.isLive) todayWord else ChargingHistoryStore.formatShortDate(s.startTime),
                                powerW = s.maxWatts,
                                tempC = s.maxTempC,
                                subtitle = buildString {
                                    append(
                                        ChargingHistoryStore.formatSessionTimestamp(
                                            context, s.startTime, todayWord, yesterdayWord
                                        )
                                    )
                                    append(" · ")
                                    append("${s.startLevel}% → ${s.endLevel}%")
                                },
                                sessionId = s.id,
                            )
                        }
                    } else {
                        val samples = selectedSession.samples
                        if (samples.isNotEmpty()) {
                            samples.map { sp ->
                                val mins = sp.offsetSec / 60
                                ChartPoint(
                                    xLabel = "${mins}m",
                                    powerW = sp.watts,
                                    tempC = sp.tempC,
                                    subtitle = "${ChargingHistoryStore.formatDuration(sp.offsetSec)} · ${sp.level}%",
                                    sessionId = null,
                                )
                            }
                        } else {
                            listOf(
                                ChartPoint(
                                    xLabel = "0m",
                                    powerW = selectedSession.avgWatts,
                                    tempC = selectedSession.avgTempC,
                                    subtitle = "${selectedSession.startLevel}% → ${selectedSession.endLevel}%",
                                    sessionId = null,
                                )
                            )
                        }
                    }
                }

                val thermalLimitC = selectedSession.thermalCapC.takeIf { it in 35f..50f } ?: 42.0f

                PowerAndTempCurveCard(
                    points = chartPoints,
                    metric = curveMetric,
                    onMetricChange = {
                        haptic(Haptic.CLICK)
                        curveMetric = it
                    },
                    scope = effectiveScope,
                    canSwitchScope = canCompareRecent,
                    onToggleScope = {
                        haptic(Haptic.CLICK)
                        curveScope = if (curveScope == CurveScope.RECENT_7) {
                            CurveScope.TIMELINE
                        } else {
                            CurveScope.RECENT_7
                        }
                    },
                    thermalLimitC = thermalLimitC,
                    selectedSession = selectedSession,
                    onSelectSessionId = { id ->
                        if (id != null && id != selectedSessionId) {
                            selectedSessionId = id
                        }
                    },
                    todayWord = todayWord,
                    yesterdayWord = yesterdayWord,
                    serene = serene,
                )
            }

            // 3. Quick Charging Health Insights (when >= 2 sessions exist)
            if (allSessions.size >= 2) {
                item(key = "ch_insights") {
                    ChargingInsightsCard(
                        sessions = allSessions.take(7),
                        serene = serene,
                    )
                }
            }

            // 4. Recent Charging Sessions Card
            item(key = "ch_recent") {
                RecentSessionsCard(
                    sessions = allSessions,
                    selectedSessionId = selectedSession.id,
                    onSelect = { s ->
                        haptic(Haptic.CLICK)
                        selectedSessionId = s.id
                    },
                    onViewAll = {
                        haptic(Haptic.CLICK)
                        showFullHistorySheet = true
                    },
                    todayWord = todayWord,
                    yesterdayWord = yesterdayWord,
                    serene = serene,
                )
            }
        }
    }

    // Full History Bottom Sheet
    if (showFullHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullHistorySheet = false },
            sheetState = sheetState,
            containerColor = serene.card,
            contentColor = colors.onSurface,
        ) {
            FullHistorySheetContent(
                sessions = allSessions,
                selectedSessionId = selectedSession?.id,
                onSelect = { s ->
                    haptic(Haptic.CLICK)
                    selectedSessionId = s.id
                    showFullHistorySheet = false
                },
                onRequestClear = {
                    haptic(Haptic.CLICK)
                    showFullHistorySheet = false
                    showClearConfirm = true
                },
                todayWord = todayWord,
                yesterdayWord = yesterdayWord,
                serene = serene,
            )
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = serene.card,
            title = { Text(stringResource(R.string.ch_clear_dialog_title)) },
            text = { Text(stringResource(R.string.ch_clear_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic(Haptic.CLICK)
                        showClearConfirm = false
                        scope.launch {
                            withContext(Dispatchers.IO) { ChargingHistoryStore.clearHistory() }
                            selectedSessionId = null
                            history = withContext(Dispatchers.IO) { ChargingHistoryStore.load() }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.ch_clear_confirm),
                        color = colors.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionHeroCard(
    session: Session,
    live: LiveSnapshot?,
    isLatest: Boolean,
    showDetails: Boolean,
    onToggleDetails: (Boolean) -> Unit,
    onResetLatest: () -> Unit,
    todayWord: String,
    yesterdayWord: String,
    serene: HubSerenePalette,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val tempTint = temperatureAccentColor(session.maxTempC, serene.isDark)

    HubSilkHeroCard(serene = serene) {
        // Top status pills
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HubGlassChip(serene = serene) {
                if (session.isLive) {
                    PulsingLiveDot(color = serene.okDot)
                    Text(
                        text = stringResource(R.string.ch_chip_charging_now),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(
                            if (isLatest) R.string.ch_chip_latest else R.string.ch_chip_selected
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                    )
                }
            }

            HubGlassChip(serene = serene) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = serene.heroOnContent.copy(alpha = 0.8f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = ChargingHistoryStore.formatDuration(session.durationSec, compact = true),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = serene.heroOnContent,
                )
            }

            if (session.thermalCapActive) {
                HubGlassChip(serene = serene) {
                    Icon(
                        imageVector = Icons.Rounded.DeviceThermostat,
                        contentDescription = null,
                        tint = tempTint,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(
                            R.string.ch_chip_thermal_cap,
                            session.thermalCapC.roundToInt(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = serene.heroOnContent,
                    )
                }
            }

            if (live != null && live.holdLimitPct > 0) {
                HubGlassChip(serene = serene) {
                    Text(
                        text = stringResource(R.string.ch_chip_smart_hold, live.holdLimitPct),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = serene.heroOnContent,
                    )
                }
            }

            if (!isLatest) {
                Surface(
                    onClick = onResetLatest,
                    shape = CircleShape,
                    color = colors.primary.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.squishable(scaleDown = 0.94f),
                ) {
                    Text(
                        text = stringResource(R.string.ch_back_to_latest),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = serene.heroOnContent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Session Title & Meta
        Text(
            text = stringResource(
                if (session.isLive) R.string.ch_live_summary_title
                else R.string.ch_last_summary_title
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = serene.heroOnContent,
        )
        Spacer(Modifier.height(3.dp))
        val timeLabel = ChargingHistoryStore.formatSessionTimestamp(
            context, session.startTime, todayWord, yesterdayWord
        )
        val plugLabel = plugTypeLabel(session.plugType, session.maxWatts)
        val gainText = if (session.levelGain > 0) " (+${session.levelGain}%)" else ""
        Text(
            text = "${session.startLevel}% → ${session.endLevel}%$gainText · $timeLabel · $plugLabel",
            style = MaterialTheme.typography.bodySmall,
            color = serene.heroOnContent.copy(alpha = 0.78f),
        )

        Spacer(Modifier.height(12.dp))

        // Visual Battery Range Progress Bar
        BatteryRangeBar(
            startPct = session.startLevel,
            endPct = session.endLevel,
            accent = colors.primary,
            trackColor = serene.heroPillBg,
        )

        Spacer(Modifier.height(14.dp))

        // 3 Hero Metric Wells (Power / Temp / Duration)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val powerPrimary = if (session.isLive && live != null) {
                formatWatts(live.watts)
            } else {
                formatWatts(session.maxWatts)
            }
            val powerSecondary = if (session.isLive && live != null) {
                stringResource(R.string.ch_peak_short, formatWatts(session.maxWatts))
            } else {
                stringResource(R.string.ch_avg_short, formatWatts(session.avgWatts))
            }
            HeroMetricWell(
                icon = Icons.Rounded.Bolt,
                iconTint = colors.primary,
                label = stringResource(
                    if (session.isLive) R.string.ch_metric_live_power else R.string.ch_metric_power
                ),
                primary = powerPrimary,
                secondary = powerSecondary,
                serene = serene,
                modifier = Modifier.weight(1f),
            )

            val tempPrimary = if (session.isLive && live != null) {
                formatTemp(live.tempC)
            } else {
                formatTemp(session.maxTempC)
            }
            val tempSecondary = if (session.isLive && live != null) {
                stringResource(R.string.ch_peak_short, formatTemp(session.maxTempC))
            } else {
                stringResource(R.string.ch_avg_short, formatTemp(session.avgTempC))
            }
            HeroMetricWell(
                icon = Icons.Rounded.DeviceThermostat,
                iconTint = tempTint,
                label = stringResource(R.string.ch_metric_temp),
                primary = tempPrimary,
                secondary = tempSecondary,
                serene = serene,
                modifier = Modifier.weight(1f),
            )

            val durSub = when {
                session.addedMah >= 50 -> "+${session.addedMah} mAh"
                session.levelGain > 0 -> "+${session.levelGain}%"
                else -> plugLabel
            }
            HeroMetricWell(
                icon = Icons.Rounded.Schedule,
                iconTint = serene.heroOnContent.copy(alpha = 0.85f),
                label = stringResource(R.string.ch_metric_duration),
                primary = ChargingHistoryStore.formatDuration(session.durationSec),
                secondary = durSub,
                serene = serene,
                modifier = Modifier.weight(1f),
            )
        }

        // Expandable Details Switch
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleDetails(!showDetails) }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.ch_show_details),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = serene.heroOnContent.copy(alpha = 0.88f),
            )
            ExpressiveSwitch(
                checked = showDetails,
                onCheckedChange = onToggleDetails,
            )
        }

        AnimatedVisibility(
            visible = showDetails,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailChipWell(
                        label = stringResource(R.string.ch_detail_peak_current),
                        value = if (session.peakCurrentMa > 0) "${session.peakCurrentMa} mA" else "—",
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    DetailChipWell(
                        label = stringResource(R.string.ch_detail_max_voltage),
                        value = if (session.maxVoltageMv > 0) {
                            String.format(Locale.US, "%.2f V", session.maxVoltageMv / 1000f)
                        } else "—",
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailChipWell(
                        label = stringResource(R.string.ch_detail_energy),
                        value = buildString {
                            if (session.addedWh >= 0.1f) {
                                append(String.format(Locale.US, "%.1f Wh", session.addedWh))
                            }
                            if (session.addedMah >= 50) {
                                if (isNotEmpty()) append(" · ")
                                append("${session.addedMah} mAh")
                            }
                            if (isEmpty()) append("—")
                        },
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                    DetailChipWell(
                        label = stringResource(R.string.ch_detail_temp_range),
                        value = if (session.maxTempC > 0f) {
                            "${formatTemp(session.minTempC)} – ${formatTemp(session.maxTempC)}"
                        } else "—",
                        serene = serene,
                        modifier = Modifier.weight(1f),
                    )
                }
                val thermalDesc = when {
                    session.thermalThrottleEvents > 0 -> stringResource(
                        R.string.ch_detail_thermal_throttled,
                        session.thermalCapC.roundToInt(),
                        session.thermalThrottleEvents,
                    )
                    session.thermalCapActive -> stringResource(
                        R.string.ch_detail_thermal_protected,
                        session.thermalCapC.roundToInt(),
                    )
                    session.maxTempC >= 41.0f -> stringResource(R.string.ch_detail_thermal_warm)
                    else -> stringResource(R.string.ch_detail_thermal_cool)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = serene.heroCardBg,
                    contentColor = serene.heroOnContent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = tempTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = thermalDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = serene.heroOnContent.copy(alpha = 0.88f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricWell(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    primary: String,
    secondary: String,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = serene.heroCardBg,
        contentColor = serene.heroOnContent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = serene.heroOnContent.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = serene.heroOnContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.70f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailChipWell(
    label: String,
    value: String,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = serene.heroCardBg,
        contentColor = serene.heroOnContent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = serene.heroOnContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryRangeBar(
    startPct: Int,
    endPct: Int,
    accent: Color,
    trackColor: Color,
) {
    val startFrac = (startPct / 100f).coerceIn(0f, 1f)
    val endFrac = (endPct / 100f).coerceIn(startFrac, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (endFrac > 0f) {
            // Base charge level before plug-in
            Box(
                modifier = Modifier
                    .fillMaxWidth(startFrac)
                    .fillMaxHeight()
                    .background(accent.copy(alpha = 0.30f)),
            )
            // Total end level with bright highlight over added range
            Box(
                modifier = Modifier
                    .fillMaxWidth(endFrac)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            0f to accent.copy(alpha = 0.35f),
                            startFrac.coerceIn(0.01f, 0.99f) to accent.copy(alpha = 0.65f),
                            1f to accent,
                        )
                    ),
            )
        }
    }
}

@Composable
private fun PowerAndTempCurveCard(
    points: List<ChartPoint>,
    metric: CurveMetric,
    onMetricChange: (CurveMetric) -> Unit,
    scope: CurveScope,
    canSwitchScope: Boolean,
    onToggleScope: () -> Unit,
    thermalLimitC: Float,
    selectedSession: Session,
    onSelectSessionId: (Long?) -> Unit,
    todayWord: String,
    yesterdayWord: String,
    serene: HubSerenePalette,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    var inspectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }
    val safeIndex = inspectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val inspectedPoint = points.getOrNull(safeIndex)

    val powerColor = colors.primary
    val tempColor = if (serene.isDark) Color(0xFFF6C177) else Color(0xFFD97706)
    val thermalLineColor = if (serene.isDark) Color(0xFFF38BA8) else Color(0xFFDC2626)

    HubSereneSectionCard(
        title = stringResource(R.string.ch_curve_title),
        icon = Icons.Rounded.Bolt,
        serene = serene,
        trailing = {
            Surface(
                onClick = { if (canSwitchScope) onToggleScope() },
                enabled = canSwitchScope,
                shape = CircleShape,
                color = serene.well,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    1.dp,
                    colors.outlineVariant.copy(alpha = if (serene.isDark) 0.35f else 0.55f),
                ),
                modifier = Modifier.squishable(enabled = canSwitchScope, scaleDown = 0.94f),
            ) {
                Text(
                    text = stringResource(
                        if (scope == CurveScope.RECENT_7) R.string.ch_scope_last_7
                        else R.string.ch_scope_timeline
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        },
    ) {
        // Segmented Pill Switcher: Both / Power (W) / Temp (°C)
        Surface(
            shape = CircleShape,
            color = serene.well,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CurveMetricTab(
                    label = stringResource(R.string.ch_tab_both),
                    icon = null,
                    selected = metric == CurveMetric.BOTH,
                    activeColor = serene.tonalActive,
                    onClick = { onMetricChange(CurveMetric.BOTH) },
                    modifier = Modifier.weight(0.8f),
                )
                CurveMetricTab(
                    label = stringResource(R.string.ch_tab_power),
                    icon = Icons.Rounded.Bolt,
                    selected = metric == CurveMetric.POWER,
                    activeColor = serene.tonalActive,
                    onClick = { onMetricChange(CurveMetric.POWER) },
                    modifier = Modifier.weight(1.1f),
                )
                CurveMetricTab(
                    label = stringResource(R.string.ch_tab_temp),
                    icon = Icons.Rounded.DeviceThermostat,
                    selected = metric == CurveMetric.TEMP,
                    activeColor = serene.tonalActive,
                    onClick = { onMetricChange(CurveMetric.TEMP) },
                    modifier = Modifier.weight(1.1f),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive Dual-Curve Canvas
        InteractiveDualCurveCanvas(
            points = points,
            selectedIndex = safeIndex,
            metric = metric,
            thermalLimitC = thermalLimitC,
            thermalLimitLabel = stringResource(R.string.ch_thermal_limit_label, thermalLimitC.roundToInt()),
            powerColor = powerColor,
            tempColor = tempColor,
            thermalLineColor = thermalLineColor,
            gridColor = colors.onSurface.copy(alpha = if (serene.isDark) 0.10f else 0.12f),
            labelColor = colors.onSurfaceVariant,
            surfaceColor = serene.card,
            onSelectIndex = { idx ->
                if (idx != inspectedIndex) {
                    inspectedIndex = idx
                    haptic(Haptic.CLICK)
                    if (scope == CurveScope.RECENT_7) {
                        onSelectSessionId(points.getOrNull(idx)?.sessionId)
                    }
                }
            },
        )

        Spacer(Modifier.height(10.dp))

        // Readout Footer Strip for Inspected Point
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = serene.well,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (inspectedPoint != null) {
                    Text(
                        text = inspectedPoint.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDotValue(
                            color = powerColor,
                            text = if (scope == CurveScope.RECENT_7) {
                                stringResource(
                                    R.string.ch_footer_power_pair,
                                    formatWatts(inspectedPoint.powerW),
                                    formatWatts(selectedSession.avgWatts),
                                )
                            } else {
                                formatWatts(inspectedPoint.powerW)
                            },
                        )
                        LegendDotValue(
                            color = tempColor,
                            text = if (scope == CurveScope.RECENT_7) {
                                stringResource(
                                    R.string.ch_footer_temp_pair,
                                    formatTemp(inspectedPoint.tempC),
                                    formatTemp(selectedSession.avgTempC),
                                )
                            } else {
                                formatTemp(inspectedPoint.tempC)
                            },
                        )
                    }
                } else {
                    val ts = ChargingHistoryStore.formatSessionTimestamp(
                        context, selectedSession.startTime, todayWord, yesterdayWord
                    )
                    Text(
                        text = ts,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CurveMetricTab(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor else Color.Transparent,
        label = "curve_tab_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
        label = "curve_tab_fg",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = modifier.height(36.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InteractiveDualCurveCanvas(
    points: List<ChartPoint>,
    selectedIndex: Int,
    metric: CurveMetric,
    thermalLimitC: Float,
    thermalLimitLabel: String,
    powerColor: Color,
    tempColor: Color,
    thermalLineColor: Color,
    gridColor: Color,
    labelColor: Color,
    surfaceColor: Color,
    onSelectIndex: (Int) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = TextStyle(fontSize = 10.sp, color = labelColor, fontWeight = FontWeight.Medium)
    val valueStyle = TextStyle(fontSize = 10.sp, color = powerColor, fontWeight = FontWeight.SemiBold)
    val tempValStyle = TextStyle(fontSize = 10.sp, color = tempColor, fontWeight = FontWeight.SemiBold)
    val thermalStyle = TextStyle(fontSize = 10.sp, color = thermalLineColor, fontWeight = FontWeight.SemiBold)

    val maxPowerVal = max(15f, (points.maxOfOrNull { it.powerW } ?: 30f) * 1.18f)
    val minTempVal = 24f
    val maxTempVal = max(thermalLimitC + 4f, (points.maxOfOrNull { it.tempC } ?: 42f) + 3f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .pointerInput(points) {
                if (points.isEmpty()) return@pointerInput
                fun indexForX(x: Float, width: Float): Int {
                    val left = 24.dp.toPx()
                    val right = width - 16.dp.toPx()
                    val span = (right - left).coerceAtLeast(1f)
                    if (points.size <= 1) return 0
                    val frac = ((x - left) / span).coerceIn(0f, 1f)
                    return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                }
                detectTapGestures { offset ->
                    onSelectIndex(indexForX(offset.x, size.width.toFloat()))
                }
            }
            .pointerInput(points) {
                if (points.size <= 1) return@pointerInput
                fun indexForX(x: Float, width: Float): Int {
                    val left = 24.dp.toPx()
                    val right = width - 16.dp.toPx()
                    val span = (right - left).coerceAtLeast(1f)
                    val frac = ((x - left) / span).coerceIn(0f, 1f)
                    return (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                }
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSelectIndex(indexForX(change.position.x, size.width.toFloat()))
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padLeft = 18.dp.toPx()
            val padRight = 16.dp.toPx()
            val padTop = 24.dp.toPx()
            val padBottom = 26.dp.toPx()
            val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val bottomY = padTop + plotH

            // Subtle horizontal gridlines
            for (i in 0..3) {
                val y = padTop + plotH * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(padLeft, y),
                    end = Offset(padLeft + plotW, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Thermal limit dashed reference line (shown when Temp or Both is visible)
            if (metric != CurveMetric.POWER) {
                val limitFrac = ((thermalLimitC - minTempVal) / (maxTempVal - minTempVal)).coerceIn(0.05f, 0.95f)
                val limitY = bottomY - plotH * limitFrac
                drawLine(
                    color = thermalLineColor.copy(alpha = 0.65f),
                    start = Offset(padLeft, limitY),
                    end = Offset(padLeft + plotW, limitY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                )
                val measured = textMeasurer.measure(thermalLimitLabel, thermalStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        (padLeft + plotW - measured.size.width).coerceAtLeast(padLeft),
                        (limitY - measured.size.height - 3.dp.toPx()).coerceAtLeast(0f),
                    ),
                )
            }

            if (points.isEmpty()) return@Canvas

            fun xAt(index: Int): Float =
                if (points.size <= 1) padLeft + plotW / 2f
                else padLeft + plotW * (index.toFloat() / (points.size - 1))

            fun powerY(w: Float): Float =
                bottomY - plotH * (w / maxPowerVal).coerceIn(0f, 1f)

            fun tempY(c: Float): Float =
                bottomY - plotH * ((c - minTempVal) / (maxTempVal - minTempVal)).coerceIn(0.04f, 1f)

            val powerOffsets = points.mapIndexed { i, p -> Offset(xAt(i), powerY(p.powerW)) }
            val tempOffsets = points.mapIndexed { i, p -> Offset(xAt(i), tempY(p.tempC)) }

            val showTemp = metric == CurveMetric.BOTH || metric == CurveMetric.TEMP
            val showPower = metric == CurveMetric.BOTH || metric == CurveMetric.POWER
            val tempAlpha = if (metric == CurveMetric.BOTH) 0.78f else 1f
            val powerAlpha = if (metric == CurveMetric.BOTH) 1f else 1f

            // Draw Temperature Curve
            if (showTemp && tempOffsets.isNotEmpty()) {
                drawSmoothCurveWithFill(
                    offsets = tempOffsets,
                    bottomY = bottomY,
                    lineColor = tempColor.copy(alpha = tempAlpha),
                    fillTopAlpha = if (metric == CurveMetric.TEMP) 0.28f else 0.14f,
                    strokeWidth = if (metric == CurveMetric.TEMP) 2.6.dp.toPx() else 2.0.dp.toPx(),
                )
            }

            // Draw Power Curve
            if (showPower && powerOffsets.isNotEmpty()) {
                drawSmoothCurveWithFill(
                    offsets = powerOffsets,
                    bottomY = bottomY,
                    lineColor = powerColor.copy(alpha = powerAlpha),
                    fillTopAlpha = 0.26f,
                    strokeWidth = 2.6.dp.toPx(),
                )
            }

            // Vertical crosshair at selected point
            val cursorX = xAt(selectedIndex)
            drawLine(
                color = labelColor.copy(alpha = 0.45f),
                start = Offset(cursorX, padTop),
                end = Offset(cursorX, bottomY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
            )

            // Draw nodes (sparse for long timelines, all for <= 8 points)
            val showAllDots = points.size <= 8
            points.forEachIndexed { idx, p ->
                val isSel = idx == selectedIndex
                if (showTemp && (showAllDots || isSel)) {
                    val o = tempOffsets[idx]
                    val r = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx()
                    if (isSel) {
                        drawCircle(tempColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = o)
                    }
                    drawCircle(surfaceColor, radius = r + 1.5.dp.toPx(), center = o)
                    drawCircle(tempColor, radius = r, center = o)
                }
                if (showPower && (showAllDots || isSel)) {
                    val o = powerOffsets[idx]
                    val r = if (isSel) 5.5.dp.toPx() else 3.8.dp.toPx()
                    if (isSel) {
                        drawCircle(powerColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = o)
                    }
                    drawCircle(surfaceColor, radius = r + 1.5.dp.toPx(), center = o)
                    drawCircle(powerColor, radius = r, center = o)
                }

                // Inline value label above nodes when <= 7 points OR on selected node
                val drawPowerLabel = showPower && (showAllDots || isSel) && (metric != CurveMetric.TEMP)
                val drawTempLabel = showTemp && (metric == CurveMetric.TEMP && (showAllDots || isSel)
                        || (metric == CurveMetric.BOTH && isSel))
                if (drawPowerLabel) {
                    val txt = "${p.powerW.roundToInt()}W"
                    val m = textMeasurer.measure(txt, valueStyle)
                    val o = powerOffsets[idx]
                    val lx = (o.x - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                    val ly = (o.y - m.size.height - 7.dp.toPx()).coerceAtLeast(2.dp.toPx())
                    drawText(m, topLeft = Offset(lx, ly))
                }
                if (drawTempLabel) {
                    val txt = formatTemp(p.tempC)
                    val m = textMeasurer.measure(txt, tempValStyle)
                    val o = tempOffsets[idx]
                    val lx = (o.x - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                    val ly = if (metric == CurveMetric.BOTH) {
                        (o.y + 8.dp.toPx()).coerceAtMost(bottomY - m.size.height - 2.dp.toPx())
                    } else {
                        (o.y - m.size.height - 7.dp.toPx()).coerceAtLeast(2.dp.toPx())
                    }
                    drawText(m, topLeft = Offset(lx, ly))
                }
            }

            // X-axis labels (up to 7 evenly spaced labels so they never collide)
            val labelIndices = if (points.size <= 7) {
                points.indices.toList()
            } else {
                listOf(0, points.lastIndex / 3, (points.lastIndex * 2) / 3, points.lastIndex).distinct()
            }
            labelIndices.forEach { idx ->
                val m = textMeasurer.measure(points[idx].xLabel, axisStyle)
                val lx = (xAt(idx) - m.size.width / 2f).coerceIn(4.dp.toPx(), size.width - m.size.width - 4.dp.toPx())
                drawText(m, topLeft = Offset(lx, bottomY + 6.dp.toPx()))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothCurveWithFill(
    offsets: List<Offset>,
    bottomY: Float,
    lineColor: Color,
    fillTopAlpha: Float,
    strokeWidth: Float,
) {
    if (offsets.isEmpty()) return
    if (offsets.size == 1) {
        drawCircle(lineColor, radius = strokeWidth, center = offsets.first())
        return
    }
    val linePath = Path().apply {
        moveTo(offsets[0].x, offsets[0].y)
        for (i in 0 until offsets.size - 1) {
            val p0 = offsets[i]
            val p1 = offsets[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }
    val fillPath = Path().apply {
        addPath(linePath)
        lineTo(offsets.last().x, bottomY)
        lineTo(offsets.first().x, bottomY)
        close()
    }
    val minY = offsets.minOf { it.y }
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(lineColor.copy(alpha = fillTopAlpha), Color.Transparent),
            startY = minY,
            endY = bottomY,
        ),
    )
    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

@Composable
private fun ChargingInsightsCard(
    sessions: List<Session>,
    serene: HubSerenePalette,
) {
    val colors = MaterialTheme.colorScheme
    val validPower = sessions.filter { it.maxWatts > 0f }
    val avgPeakW = if (validPower.isNotEmpty()) validPower.map { it.maxWatts }.average().toFloat() else 0f
    val validTemp = sessions.filter { it.maxTempC > 0f }
    val avgPeakTemp = if (validTemp.isNotEmpty()) validTemp.map { it.maxTempC }.average().toFloat() else 0f
    val healthTint = temperatureAccentColor(avgPeakTemp, serene.isDark)
    val healthLabel = when {
        avgPeakTemp <= 0f -> "—"
        avgPeakTemp < 38.5f -> stringResource(R.string.ch_health_optimal)
        avgPeakTemp < 41.5f -> stringResource(R.string.ch_health_warm)
        else -> stringResource(R.string.ch_health_hot)
    }

    HubSereneSectionCard(
        title = stringResource(R.string.ch_insights_title),
        icon = Icons.Rounded.Insights,
        serene = serene,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InsightWell(
                label = stringResource(R.string.ch_insight_avg_peak_w),
                value = formatWatts(avgPeakW),
                accent = colors.primary,
                serene = serene,
                modifier = Modifier.weight(1f),
            )
            InsightWell(
                label = stringResource(R.string.ch_insight_avg_peak_c),
                value = formatTemp(avgPeakTemp),
                accent = healthTint,
                serene = serene,
                modifier = Modifier.weight(1f),
            )
            InsightWell(
                label = stringResource(R.string.ch_insight_thermal),
                value = healthLabel,
                accent = healthTint,
                serene = serene,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun InsightWell(
    label: String,
    value: String,
    accent: Color,
    serene: HubSerenePalette,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = serene.well,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecentSessionsCard(
    sessions: List<Session>,
    selectedSessionId: Long,
    onSelect: (Session) -> Unit,
    onViewAll: () -> Unit,
    todayWord: String,
    yesterdayWord: String,
    serene: HubSerenePalette,
) {
    val colors = MaterialTheme.colorScheme
    val previewList = sessions.take(5)

    HubSereneSectionCard(
        title = stringResource(R.string.ch_recent_title),
        icon = Icons.Rounded.History,
        serene = serene,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewList.forEach { session ->
                SessionHistoryRow(
                    session = session,
                    selected = session.id == selectedSessionId,
                    onClick = { onSelect(session) },
                    todayWord = todayWord,
                    yesterdayWord = yesterdayWord,
                    serene = serene,
                )
            }
            Surface(
                onClick = onViewAll,
                shape = RoundedCornerShape(16.dp),
                color = serene.well,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .squishable(scaleDown = 0.98f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.ch_view_full_log, sessions.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: Session,
    selected: Boolean,
    onClick: () -> Unit,
    todayWord: String,
    yesterdayWord: String,
    serene: HubSerenePalette,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val tempTint = temperatureAccentColor(session.maxTempC, serene.isDark)
    val ts = ChargingHistoryStore.formatSessionTimestamp(
        context, session.startTime, todayWord, yesterdayWord
    )
    val dur = ChargingHistoryStore.formatDuration(session.durationSec, compact = true)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) serene.tonalActive.copy(alpha = if (serene.isDark) 0.55f else 0.72f) else serene.well,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (selected) BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .squishable(scaleDown = 0.985f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (session.isLive) {
                        PulsingLiveDot(color = serene.okDot)
                    }
                    Text(
                        text = "$ts · $dur",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = serene.card.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(
                        text = "${session.startLevel}% → ${session.endLevel}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.ch_row_power,
                        formatWatts(session.maxWatts),
                        formatWatts(session.avgWatts),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tempTint),
                    )
                    Text(
                        text = stringResource(R.string.ch_row_temp, formatTemp(session.maxTempC)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FullHistorySheetContent(
    sessions: List<Session>,
    selectedSessionId: Long?,
    onSelect: (Session) -> Unit,
    onRequestClear: () -> Unit,
    todayWord: String,
    yesterdayWord: String,
    serene: HubSerenePalette,
) {
    val colors = MaterialTheme.colorScheme
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    val filtered = remember(sessions, filter) {
        when (filter) {
            HistoryFilter.ALL -> sessions
            HistoryFilter.FAST -> sessions.filter { it.maxWatts >= 25f }
            HistoryFilter.WARM -> sessions.filter { it.maxTempC >= 40f }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.ch_full_log_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.ch_full_log_count, filtered.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (sessions.any { !it.isLive }) {
                TextButton(onClick = onRequestClear) {
                    Text(
                        text = stringResource(R.string.ch_clear_history),
                        color = colors.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Filter Chips Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterPill(
                label = stringResource(R.string.ch_filter_all),
                selected = filter == HistoryFilter.ALL,
                serene = serene,
                onClick = { filter = HistoryFilter.ALL },
            )
            FilterPill(
                label = stringResource(R.string.ch_filter_fast),
                selected = filter == HistoryFilter.FAST,
                serene = serene,
                onClick = { filter = HistoryFilter.FAST },
            )
            FilterPill(
                label = stringResource(R.string.ch_filter_warm),
                selected = filter == HistoryFilter.WARM,
                serene = serene,
                onClick = { filter = HistoryFilter.WARM },
            )
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.ch_filter_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { s ->
                    SessionHistoryRow(
                        session = s,
                        selected = s.id == selectedSessionId,
                        onClick = { onSelect(s) },
                        todayWord = todayWord,
                        yesterdayWord = yesterdayWord,
                        serene = serene,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    serene: HubSerenePalette,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) serene.tonalActive else serene.well,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (selected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun EmptyChargingHistoryCard(
    live: LiveSnapshot?,
    serene: HubSerenePalette,
) {
    val colors = MaterialTheme.colorScheme
    HubSilkHeroCard(serene = serene) {
        if (live != null) {
            HubGlassChip(serene = serene) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(
                        R.string.ch_empty_live_chip,
                        live.level,
                        formatTemp(live.tempC),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = serene.heroOnContent,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        Text(
            text = stringResource(R.string.ch_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = serene.heroOnContent,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.ch_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = serene.heroOnContent.copy(alpha = 0.80f),
        )
    }
}

@Composable
private fun LegendDotValue(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PulsingLiveDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "ch_live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ch_live_alpha",
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color),
    )
}

private fun temperatureAccentColor(tempC: Float, isDark: Boolean): Color = when {
    tempC >= 41.8f -> if (isDark) Color(0xFFF38BA8) else Color(0xFFDC2626)
    tempC >= 38.5f -> if (isDark) Color(0xFFF6C177) else Color(0xFFD97706)
    else -> if (isDark) Color(0xFF6EE7A0) else Color(0xFF15803D)
}

private fun formatWatts(watts: Float): String =
    if (watts <= 0f) "—"
    else if (watts >= 10f) "${watts.roundToInt()}W"
    else String.format(Locale.US, "%.1fW", watts)

private fun formatTemp(tempC: Float): String =
    if (tempC <= 0f) "—" else String.format(Locale.US, "%.1f°C", tempC)

@Composable
private fun plugTypeLabel(plugType: Int, maxWatts: Float): String = when (plugType) {
    BatteryManager.BATTERY_PLUGGED_WIRELESS -> stringResource(R.string.ch_plug_wireless)
    BatteryManager.BATTERY_PLUGGED_USB -> stringResource(R.string.ch_plug_usb)
    BatteryManager.BATTERY_PLUGGED_DOCK -> stringResource(R.string.ch_plug_dock)
    else -> when {
        maxWatts >= 45f -> stringResource(R.string.ch_plug_super_fast)
        maxWatts >= 18f -> stringResource(R.string.ch_plug_fast_ac)
        else -> stringResource(R.string.ch_plug_ac)
    }
}
