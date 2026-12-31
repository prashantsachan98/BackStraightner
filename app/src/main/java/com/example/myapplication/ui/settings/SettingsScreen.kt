package com.prashantsachan.postureguard.ui.settings

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.prashantsachan.postureguard.EveningSummaryReceiver
import com.prashantsachan.postureguard.PostureService
import com.prashantsachan.postureguard.R
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.sensor.PostureAngleCalculator
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import com.prashantsachan.postureguard.ui.theme.PostureBad
import com.prashantsachan.postureguard.ui.theme.PostureGood
import com.prashantsachan.postureguard.ui.theme.PostureWarning
import kotlinx.coroutines.delay as coroutineDelay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    dataManager: PostureDataManager,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var minAngle by remember { mutableStateOf(PostureAngleCalculator.DEFAULT_MIN_ANGLE) }
    var maxAngle by remember { mutableStateOf(PostureAngleCalculator.DEFAULT_MAX_ANGLE) }
    var checkDelay by remember { mutableStateOf(30) }
    var gracePeriodSeconds by remember { mutableStateOf(PostureScheduleHelper.DEFAULT_GRACE_PERIOD_SECONDS) }
    var blockingEnabled by remember { mutableStateOf(true) }
    var serviceRunning by remember { mutableStateOf(true) }
    var aggressiveVibration by remember { mutableStateOf(false) }
    var pocketModeEnabled by remember { mutableStateOf(false) }
    var quietHoursEnabled by remember { mutableStateOf(false) }
    var quietStartHour by remember { mutableStateOf(PostureScheduleHelper.DEFAULT_QUIET_START_HOUR) }
    var quietEndHour by remember { mutableStateOf(PostureScheduleHelper.DEFAULT_QUIET_END_HOUR) }
    var dailyGoal by remember { mutableStateOf(PostureScheduleHelper.DEFAULT_DAILY_GOAL) }
    var eveningSummaryEnabled by remember { mutableStateOf(false) }

    var advancedExpanded by remember { mutableStateOf(false) }
    var showAdvancedWarningDialog by remember { mutableStateOf(false) }
    var angleSafetyMessage by remember { mutableStateOf<String?>(null) }
    var showSavedBanner by remember { mutableStateOf(false) }
    var showStopServiceDialog by remember { mutableStateOf(false) }
    var showStartServiceDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }

    var currentLiveAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        val (safeMin, safeMax) = PostureAngleCalculator.clampAngleRange(
            dataManager.minAngle.first(),
            dataManager.maxAngle.first()
        )
        minAngle = safeMin
        maxAngle = safeMax
        checkDelay = dataManager.delay.first()
        gracePeriodSeconds = dataManager.gracePeriodSeconds.first()
        blockingEnabled = dataManager.blockingEnabled.first()
        serviceRunning = dataManager.serviceRunning.first()
        aggressiveVibration = dataManager.aggressiveVibration.first()
        pocketModeEnabled = dataManager.pocketModeEnabled.first()
        quietHoursEnabled = dataManager.quietHoursEnabled.first()
        quietStartHour = dataManager.quietHoursStartHour.first()
        quietEndHour = dataManager.quietHoursEndHour.first()
        dailyGoal = dataManager.dailyGoal.first()
        eveningSummaryEnabled = dataManager.eveningSummaryEnabled.first()
    }

    // Only listen to the accelerometer while Advanced Settings is expanded
    DisposableEffect(advancedExpanded) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    if (it.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        currentLiveAngle = PostureAngleCalculator.calculateTiltAngle(
                            it.values[0],
                            it.values[1],
                            it.values[2]
                        )
                    }
                }
            }

            override fun onAccuracyChanged(p0: Sensor?, p1: Int) {}
        }

        if (advancedExpanded && accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    LaunchedEffect(showSavedBanner) {
        if (showSavedBanner) {
            coroutineDelay(1800)
            showSavedBanner = false
        }
    }

    suspend fun persistAllSettings(startOrUpdateService: Boolean) {
        if (!PostureAngleCalculator.isAngleRangeSafe(minAngle, maxAngle)) {
            Toast.makeText(
                context,
                "Keep angles between ${PostureAngleCalculator.SAFE_MIN_ANGLE.toInt()}° and ${PostureAngleCalculator.SAFE_MAX_ANGLE.toInt()}° (range ${PostureAngleCalculator.MIN_SPAN_DEGREES.toInt()}°–${PostureAngleCalculator.MAX_SPAN_DEGREES.toInt()}°).",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        dataManager.saveSettings(minAngle, maxAngle, checkDelay, blockingEnabled)
        dataManager.setGracePeriodSeconds(gracePeriodSeconds)
        dataManager.setAggressiveVibration(aggressiveVibration)
        dataManager.setPocketModeEnabled(pocketModeEnabled)
        dataManager.setQuietHours(quietHoursEnabled, quietStartHour, quietEndHour)
        dataManager.setDailyGoal(dailyGoal)
        dataManager.setEveningSummaryEnabled(eveningSummaryEnabled)

        if (eveningSummaryEnabled) {
            EveningSummaryReceiver.schedule(context)
        } else {
            EveningSummaryReceiver.cancel(context)
        }

        if (startOrUpdateService) {
            PostureService.startSafe(
                context = context,
                action = PostureService.ACTION_UPDATE_SETTINGS
            )
        }
        showSavedBanner = true
    }

    if (showAdvancedWarningDialog) {
        AlertDialog(
            onDismissRequest = { showAdvancedWarningDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_warning_minimal),
                    contentDescription = null,
                    tint = PostureWarning,
                    modifier = Modifier.size(24.dp)
                )
            },
            title = { Text("Angle calibration warning") },
            text = {
                Text(
                    "Wrong angle thresholds can trigger warnings too often and make your phone hard to use.\n\n" +
                        "Limits (${PostureAngleCalculator.SAFE_MIN_ANGLE.toInt()}°–${PostureAngleCalculator.SAFE_MAX_ANGLE.toInt()}°, " +
                        "max span ${PostureAngleCalculator.MAX_SPAN_DEGREES.toInt()}°) are enforced so flat and upright positions stay unlocked."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAdvancedWarningDialog = false
                        advancedExpanded = true
                    }
                ) {
                    Text("I understand", color = PostureWarning, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdvancedWarningDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showStopServiceDialog) {
        AlertDialog(
            onDismissRequest = { showStopServiceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Stop monitoring?") },
            text = { Text("Posture checks will stop until you turn them back on. Tip: use Quick Pause on the dashboard for short breaks.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dataManager.setServiceRunning(false)
                            dataManager.setPausedUntilMillis(0L)
                            context.stopService(Intent(context, PostureService::class.java))
                            serviceRunning = false
                            showStopServiceDialog = false
                            Toast.makeText(context, "Service stopped", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Stop", color = PostureBad, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopServiceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showStartServiceDialog) {
        AlertDialog(
            onDismissRequest = { showStartServiceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Start monitoring?") },
            text = { Text("Posture Guard will run quietly in the background and pause automatically when your screen is off.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dataManager.setServiceRunning(true)
                            dataManager.setPausedUntilMillis(0L)
                            persistAllSettings(startOrUpdateService = true)
                            serviceRunning = true
                            showStartServiceDialog = false
                            Toast.makeText(context, "Service started", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Start", color = PostureGood, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartServiceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResetStatsDialog) {
        AlertDialog(
            onDismissRequest = { showResetStatsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset statistics?") },
            text = { Text("This clears today's count, weekly history, total warnings, and current streak.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dataManager.resetStatistics()
                            showResetStatsDialog = false
                            Toast.makeText(context, "Statistics reset", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Reset", color = PostureBad, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetStatsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Monitoring Card
            MinimalSectionCard(title = "Monitoring") {
                MinimalSliderSetting(
                    iconRes = R.drawable.ic_snooze,
                    label = "Check interval",
                    value = checkDelay.toFloat(),
                    onValueChange = { checkDelay = it.toInt() },
                    valueRange = 1f..120f,
                    valueText = "${checkDelay}s",
                    helper = "30–60s balances responsiveness and battery life"
                )

                SectionDivider()

                MinimalSliderSetting(
                    iconRes = R.drawable.ic_grace_period,
                    label = "Grace period",
                    value = gracePeriodSeconds.toFloat(),
                    onValueChange = { gracePeriodSeconds = it.toInt() },
                    valueRange = 0f..PostureScheduleHelper.MAX_GRACE_PERIOD_SECONDS.toFloat(),
                    valueText = if (gracePeriodSeconds == 0) "Off" else "${gracePeriodSeconds}s",
                    helper = "Re-checks posture before warning to avoid false alarms"
                )

                SectionDivider()

                MinimalToggleRow(
                    iconRes = R.drawable.ic_vibration,
                    title = "Aggressive vibration",
                    subtitle = "Vibrate continuously until upright",
                    checked = aggressiveVibration,
                    onCheckedChange = { aggressiveVibration = it }
                )

                SectionDivider()

                MinimalToggleRow(
                    iconRes = R.drawable.ic_overlay,
                    title = "Blocking overlay",
                    subtitle = "Full-screen reminder with 5m snooze",
                    checked = blockingEnabled,
                    onCheckedChange = { blockingEnabled = it }
                )

                SectionDivider()

                MinimalToggleRow(
                    iconRes = R.drawable.ic_pocket,
                    title = "Pocket mode",
                    subtitle = "Pause when proximity sensor is covered",
                    checked = pocketModeEnabled,
                    onCheckedChange = { pocketModeEnabled = it }
                )
            }

            // Schedule & Goals Card
            MinimalSectionCard(title = "Schedule & goals") {
                MinimalToggleRow(
                    iconRes = R.drawable.ic_quiet_hours,
                    title = "Quiet hours",
                    subtitle = if (quietHoursEnabled) {
                        "${PostureScheduleHelper.formatHour(quietStartHour)} – ${PostureScheduleHelper.formatHour(quietEndHour)}"
                    } else {
                        "Pause automatically overnight"
                    },
                    checked = quietHoursEnabled,
                    onCheckedChange = { quietHoursEnabled = it }
                )

                AnimatedVisibility(visible = quietHoursEnabled) {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        HourStepperRow(
                            label = "Starts at",
                            hour = quietStartHour,
                            onChange = { quietStartHour = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        HourStepperRow(
                            label = "Ends at",
                            hour = quietEndHour,
                            onChange = { quietEndHour = it }
                        )
                    }
                }

                SectionDivider()

                MinimalSliderSetting(
                    iconRes = R.drawable.ic_target,
                    label = "Daily warning goal",
                    value = dailyGoal.toFloat(),
                    onValueChange = { dailyGoal = it.toInt() },
                    valueRange = 1f..20f,
                    valueText = "$dailyGoal",
                    helper = "Tracked softly on your dashboard"
                )

                SectionDivider()

                MinimalToggleRow(
                    iconRes = R.drawable.ic_bell_minimal,
                    title = "Evening summary",
                    subtitle = "Quiet daily recap around 8 PM",
                    checked = eveningSummaryEnabled,
                    onCheckedChange = { eveningSummaryEnabled = it }
                )
            }

            CalibrationCard(
                dataManager = dataManager,
                onCalibrated = { newMin, newMax ->
                    minAngle = newMin
                    maxAngle = newMax
                    angleSafetyMessage = null
                }
            )

            // Advanced Settings Card (Angle Calibration - gated by warning)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (advancedExpanded) {
                                    advancedExpanded = false
                                } else {
                                    showAdvancedWarningDialog = true
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_calibrate),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Advanced",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Angle calibration · ${minAngle.toInt()}°–${maxAngle.toInt()}°",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = if (advancedExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(if (advancedExpanded) 90f else 0f)
                        )
                    }

                    AnimatedVisibility(visible = advancedExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = PostureWarning.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, PostureWarning.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_warning_minimal),
                                        contentDescription = null,
                                        tint = PostureWarning,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(top = 2.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Safe bounds (${PostureAngleCalculator.SAFE_MIN_ANGLE.toInt()}°–${PostureAngleCalculator.SAFE_MAX_ANGLE.toInt()}°, max ${PostureAngleCalculator.MAX_SPAN_DEGREES.toInt()}° span) keep flat and upright angles unlocked.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            val isBadNow = PostureAngleCalculator.isPoorPosture(currentLiveAngle, minAngle, maxAngle)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Live phone angle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${currentLiveAngle.toInt()}°",
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isBadNow) PostureBad else PostureGood
                                    )
                                    Text(
                                        text = if (isBadNow) "Poor posture" else "Good posture",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBadNow) PostureBad else PostureGood
                                    )
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            MinimalSliderSetting(
                                iconRes = null,
                                label = "Minimum angle",
                                value = minAngle,
                                onValueChange = { candidate ->
                                    val snapped = candidate.toInt().toFloat()
                                    val minAllowed = (maxAngle - PostureAngleCalculator.MAX_SPAN_DEGREES)
                                        .coerceAtLeast(PostureAngleCalculator.SAFE_MIN_ANGLE)
                                    val maxAllowed = (maxAngle - PostureAngleCalculator.MIN_SPAN_DEGREES)
                                        .coerceAtMost(PostureAngleCalculator.SAFE_MAX_ANGLE)
                                    when {
                                        snapped < minAllowed -> {
                                            minAngle = minAllowed
                                            angleSafetyMessage = "Maximum range is ${PostureAngleCalculator.MAX_SPAN_DEGREES.toInt()}° so your phone stays usable."
                                        }
                                        snapped > maxAllowed -> {
                                            minAngle = maxAllowed
                                            angleSafetyMessage = "Keep at least ${PostureAngleCalculator.MIN_SPAN_DEGREES.toInt()}° between min and max."
                                        }
                                        else -> {
                                            minAngle = snapped
                                            angleSafetyMessage = null
                                        }
                                    }
                                },
                                valueRange = PostureAngleCalculator.SAFE_MIN_ANGLE..PostureAngleCalculator.SAFE_MAX_ANGLE,
                                valueText = "${minAngle.toInt()}°"
                            )

                            Spacer(Modifier.height(14.dp))

                            MinimalSliderSetting(
                                iconRes = null,
                                label = "Maximum angle",
                                value = maxAngle,
                                onValueChange = { candidate ->
                                    val snapped = candidate.toInt().toFloat()
                                    val minAllowed = (minAngle + PostureAngleCalculator.MIN_SPAN_DEGREES)
                                        .coerceAtLeast(PostureAngleCalculator.SAFE_MIN_ANGLE)
                                    val maxAllowed = (minAngle + PostureAngleCalculator.MAX_SPAN_DEGREES)
                                        .coerceAtMost(PostureAngleCalculator.SAFE_MAX_ANGLE)
                                    when {
                                        snapped < minAllowed -> {
                                            maxAngle = minAllowed
                                            angleSafetyMessage = "Keep at least ${PostureAngleCalculator.MIN_SPAN_DEGREES.toInt()}° between min and max."
                                        }
                                        snapped > maxAllowed -> {
                                            maxAngle = maxAllowed
                                            angleSafetyMessage = "Maximum range is ${PostureAngleCalculator.MAX_SPAN_DEGREES.toInt()}° so your phone stays usable."
                                        }
                                        else -> {
                                            maxAngle = snapped
                                            angleSafetyMessage = null
                                        }
                                    }
                                },
                                valueRange = PostureAngleCalculator.SAFE_MIN_ANGLE..PostureAngleCalculator.SAFE_MAX_ANGLE,
                                valueText = "${maxAngle.toInt()}°"
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "Blocked: ${minAngle.toInt()}°–${maxAngle.toInt()}° (${(maxAngle - minAngle).toInt()}° span). Unlocked: < ${minAngle.toInt()}° and > ${maxAngle.toInt()}°.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            angleSafetyMessage?.let { msg ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PostureWarning,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            OutlinedButton(
                                onClick = {
                                    minAngle = PostureAngleCalculator.DEFAULT_MIN_ANGLE
                                    maxAngle = PostureAngleCalculator.DEFAULT_MAX_ANGLE
                                    angleSafetyMessage = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_reset),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Reset angles to default (20°–60°)")
                            }
                        }
                    }
                }
            }

            // Primary Save button
            Button(
                onClick = {
                    scope.launch {
                        persistAllSettings(startOrUpdateService = serviceRunning)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_minimal),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Save changes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Saved inline confirmation
            AnimatedVisibility(
                visible = showSavedBanner,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PostureGood.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, PostureGood.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_minimal),
                            contentDescription = null,
                            tint = PostureGood,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Settings saved",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PostureGood,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Secondary actions: Service control & Reset statistics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (serviceRunning) showStopServiceDialog = true
                        else showStartServiceDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (serviceRunning) PostureWarning else PostureGood
                    ),
                    border = BorderStroke(
                        1.dp,
                        (if (serviceRunning) PostureWarning else PostureGood).copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = if (serviceRunning) "Stop service" else "Start service",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = { showResetStatsDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_reset),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reset stats",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            SupportCard()

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MinimalSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 14.dp)
            )
            content()
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 14.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
private fun MinimalToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun MinimalSliderSetting(
    @DrawableRes iconRes: Int?,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    helper: String? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconRes != null) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = ((valueRange.endInclusive - valueRange.start).toInt() - 1).coerceAtLeast(0),
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )

        helper?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { onChange((hour + 23) % 24) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("−", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(
                text = PostureScheduleHelper.formatHour(hour),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.widthIn(min = 52.dp)
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { onChange((hour + 1) % 24) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
