package com.prashantsachan.postureguard.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.prashantsachan.postureguard.R
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.data.PostureStats
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import com.prashantsachan.postureguard.ui.theme.*
import java.util.Calendar

@Composable
fun DashboardScreen(
    stats: PostureStats,
    hourlyWarnings: List<Int>,
    dailyGoal: Int,
    pausedUntilMillis: Long,
    serviceRunning: Boolean,
    quietHoursEnabled: Boolean,
    quietHoursStartHour: Int,
    quietHoursEndHour: Int,
    onPauseMinutes: (Int) -> Unit,
    onResume: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val nowMillis = remember(pausedUntilMillis, serviceRunning, stats.todayWarnings) {
        System.currentTimeMillis()
    }
    val remainingPauseMinutes = PostureScheduleHelper.remainingPauseMinutes(pausedUntilMillis, nowMillis)
    val inQuietHours = quietHoursEnabled && PostureScheduleHelper.isInQuietHours(
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        quietHoursStartHour,
        quietHoursEndHour
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MinimalDashboardHeader(
                onSettingsClick = onNavigateToSettings
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Entrance(index = 0) {
                TodayHeroCard(
                    todayWarnings = stats.todayWarnings,
                    dailyGoal = dailyGoal,
                    serviceRunning = serviceRunning,
                    remainingPauseMinutes = remainingPauseMinutes,
                    inQuietHours = inQuietHours,
                    quietHoursEndHour = quietHoursEndHour
                )
            }

            Entrance(index = 1) {
                QuickPauseBar(
                    serviceRunning = serviceRunning,
                    remainingPauseMinutes = remainingPauseMinutes,
                    onPauseMinutes = onPauseMinutes,
                    onResume = onResume
                )
            }

            Entrance(index = 2) {
                StatsRowCard(stats = stats)
            }

            Entrance(index = 3) {
                LevelCard(streakDays = stats.streakDays, bestStreak = stats.bestStreak)
            }

            Entrance(index = 4) {
                WeeklyChartCard(weeklyData = stats.weeklyWarnings)
            }

            Entrance(index = 5) {
                HourlyChartCard(hourlyData = hourlyWarnings)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/** Fades and lifts a card into place, one after another, the first time the dashboard is shown. */
@Composable
private fun Entrance(index: Int, content: @Composable () -> Unit) {
    var hasEntered by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasEntered) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 420, delayMillis = index * 70))
        hasEntered = true
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 28.dp.toPx()
        }
    ) {
        content()
    }
}

@Composable
private fun MinimalDashboardHeader(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_posture_logo),
                contentDescription = "Posture Guard",
                modifier = Modifier.size(32.dp),
                tint = Color.Unspecified
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Posture",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings_minimal),
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MinimalCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
private fun TodayHeroCard(
    todayWarnings: Int,
    dailyGoal: Int,
    serviceRunning: Boolean,
    remainingPauseMinutes: Int,
    inQuietHours: Boolean,
    quietHoursEndHour: Int
) {
    val (statusLabel, statusSub, targetStatusColor, iconRes) = when {
        !serviceRunning -> StatusUi(
            label = "Stopped",
            sub = "Monitoring is turned off",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = R.drawable.ic_snooze
        )
        remainingPauseMinutes > 0 -> StatusUi(
            label = "Paused",
            sub = "Resumes in ${remainingPauseMinutes}m",
            color = PostureWarning,
            icon = R.drawable.ic_snooze
        )
        inQuietHours -> StatusUi(
            label = "Quiet hours",
            sub = "Until ${PostureScheduleHelper.formatHour(quietHoursEndHour)}",
            color = Info,
            icon = R.drawable.ic_quiet_hours
        )
        todayWarnings == 0 -> StatusUi(
            label = "Aligned",
            sub = "Zero warnings today",
            color = PostureGood,
            icon = R.drawable.ic_posture_good
        )
        todayWarnings <= dailyGoal -> StatusUi(
            label = "On track",
            sub = "Within your daily goal",
            color = PostureWarning,
            icon = R.drawable.ic_posture_good
        )
        else -> StatusUi(
            label = "Slouching",
            sub = "Above today's goal",
            color = PostureBad,
            icon = R.drawable.ic_posture_tilt
        )
    }

    val statusColor by animateColorAsState(targetStatusColor, tween(500), label = "statusColor")

    val goalProgress by animateFloatAsState(
        targetValue = (todayWarnings.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "goalProgress"
    )
    val goalColor = when {
        todayWarnings == 0 -> PostureGood
        todayWarnings <= dailyGoal -> PostureWarning
        else -> PostureBad
    }

    MinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(statusColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = statusSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                // The new count rolls up into place
                AnimatedContent(
                    targetState = todayWarnings,
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith
                            (slideOutVertically { -it } + fadeOut())
                    },
                    label = "todayWarnings"
                ) { count ->
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (todayWarnings == 1) "warning" else "warnings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_target),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Daily goal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$todayWarnings / $dailyGoal",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = goalColor
            )
        }

        Spacer(Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { goalProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = goalColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

private data class StatusUi(
    val label: String,
    val sub: String,
    val color: Color,
    val icon: Int
)

@Composable
private fun QuickPauseBar(
    serviceRunning: Boolean,
    remainingPauseMinutes: Int,
    onPauseMinutes: (Int) -> Unit,
    onResume: () -> Unit
) {
    if (!serviceRunning || remainingPauseMinutes > 0) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onResume() },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_minimal),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (!serviceRunning) "Resume monitoring" else "Resume now (${remainingPauseMinutes}m left)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(15 to "15m", 30 to "30m", 60 to "1h").forEach { (minutes, label) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPauseMinutes(minutes) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_snooze),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Pause $label",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsRowCard(stats: PostureStats) {
    MinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CompactMetric(
                label = "Total",
                value = stats.totalWarnings.toString(),
                modifier = Modifier.weight(1f)
            )
            MetricDivider()
            CompactMetric(
                label = "Week",
                value = stats.weeklyWarnings.sum().toString(),
                modifier = Modifier.weight(1f)
            )
            MetricDivider()
            CompactMetric(
                label = "Streak",
                value = "${stats.streakDays}d",
                modifier = Modifier.weight(1f)
            )
            MetricDivider()
            CompactMetric(
                label = "Best",
                value = "${stats.bestStreak}d",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompactMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(MaterialTheme.colorScheme.outline)
    )
}

@Composable
private fun LevelCard(streakDays: Int, bestStreak: Int) {
    val (level, nextTarget) = when {
        streakDays >= 30 -> "Legend" to 30
        streakDays >= 15 -> "Master" to 30
        streakDays >= 7 -> "Guardian" to 15
        streakDays >= 3 -> "Apprentice" to 7
        else -> "Novice" to 3
    }
    val progress by animateFloatAsState(
        targetValue = if (streakDays >= 30) 1f else (streakDays.toFloat() / nextTarget).coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "levelProgress"
    )

    MinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_streak),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = level,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (streakDays >= 30) "Max tier" else "$streakDays / $nextTarget d",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        if (bestStreak > streakDays && bestStreak > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Personal best: ${bestStreak} days",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyChartCard(weeklyData: List<Int>) {
    MinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${weeklyData.sum()} total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(20.dp))

        WeeklyBarChart(weeklyData)

        Spacer(Modifier.height(10.dp))

        val dayLabels = remember(weeklyData) { PostureDataManager.getLast7DayLabels() }
        Row(modifier = Modifier.fillMaxWidth()) {
            dayLabels.forEachIndexed { index, day ->
                val isToday = index == dayLabels.lastIndex
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HourlyChartCard(hourlyData: List<Int>) {
    val peakValue = hourlyData.maxOrNull() ?: 0
    val peakHours = if (peakValue > 0) {
        hourlyData.indices.filter { hourlyData[it] == peakValue }
    } else {
        emptyList()
    }
    val summary = when {
        peakHours.isEmpty() -> "New warnings will appear here"
        peakHours.size == 1 -> {
            val start = peakHours.first()
            "Most warnings: ${PostureScheduleHelper.formatHour(start)} – " +
                PostureScheduleHelper.formatHour((start + 1) % 24)
        }
        else -> "No single peak hour yet"
    }

    MinimalCard {
        Text(
            text = "By time of day",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        WeeklyBarChart(data = hourlyData, highlighted = peakHours.toSet())

        Spacer(Modifier.height(10.dp))

        // Each label covers six bars, so it starts under the bar for that hour
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf(0, 6, 12, 18).forEach { hour ->
                Text(
                    text = PostureScheduleHelper.formatHour(hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeeklyBarChart(data: List<Int>, highlighted: Set<Int> = setOf(data.lastIndex)) {
    val maxValue = data.maxOrNull()?.coerceAtLeast(1) ?: 1
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    // Bars grow from the baseline
    val growth = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        growth.animateTo(1f, tween(durationMillis = 700, delayMillis = 200))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
    ) {
        if (data.isEmpty()) return@Canvas
        val slotWidth = size.width / data.size
        val barWidth = (slotWidth * 0.46f).coerceAtMost(28f)

        data.forEachIndexed { index, value ->
            val rawHeight = (value.toFloat() / maxValue) * size.height * 0.9f
            val barHeight = if (value > 0) {
                (rawHeight.coerceAtLeast(10f) * growth.value).coerceAtLeast(6f)
            } else {
                6f
            }
            val x = index * slotWidth + (slotWidth - barWidth) / 2f

            drawRoundRect(
                color = when {
                    value == 0 -> trackColor
                    index in highlighted -> primaryColor
                    else -> mutedColor
                },
                topLeft = Offset(x, size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
