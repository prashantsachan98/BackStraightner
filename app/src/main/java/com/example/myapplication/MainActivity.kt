package com.prashantsachan.postureguard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.data.PostureStats
import com.prashantsachan.postureguard.sensor.PostureAngleCalculator
import com.prashantsachan.postureguard.sensor.PostureScheduleHelper
import com.prashantsachan.postureguard.ui.dashboard.DashboardScreen
import com.prashantsachan.postureguard.ui.onboarding.OnboardingScreen
import com.prashantsachan.postureguard.ui.settings.SettingsScreen
import com.prashantsachan.postureguard.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var dataManager: PostureDataManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        dataManager = PostureDataManager(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }

        lifecycleScope.launch {
            dataManager.updateStreak()
            if (dataManager.eveningSummaryEnabled.first()) {
                EveningSummaryReceiver.schedule(this@MainActivity)
            }
            if (dataManager.isOnboardingCompleted.first() && dataManager.serviceRunning.first()) {
                PostureService.startSafe(this@MainActivity)
            }
        }

        setContent {
            MyApplicationTheme {
                AppNavigation(dataManager)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            dataManager.updateStreak()
        }
    }
}

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Dashboard : Screen("dashboard")
    data object Settings : Screen("settings")
}

@Composable
fun AppNavigation(dataManager: PostureDataManager) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val isOnboardingCompleted by dataManager.isOnboardingCompleted.collectAsState(initial = null)

    if (isOnboardingCompleted == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_posture_logo),
                contentDescription = "Posture Guard",
                modifier = Modifier.size(56.dp),
                tint = Color.Unspecified
            )
        }
        return
    }

    val startDestination = if (isOnboardingCompleted == true) {
        Screen.Dashboard.route
    } else {
        Screen.Onboarding.route
    }

    // New screens slide in from the side; going back reverses the motion
    val slide = tween<IntOffset>(durationMillis = 320, easing = FastOutSlowInEasing)
    val fade = tween<Float>(durationMillis = 320)

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { slideInHorizontally(slide) { it } },
        exitTransition = { slideOutHorizontally(slide) { -it / 4 } + fadeOut(fade) },
        popEnterTransition = { slideInHorizontally(slide) { -it / 4 } + fadeIn(fade) },
        popExitTransition = { slideOutHorizontally(slide) { it } }
    ) {
        composable(Screen.Onboarding.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            OnboardingScreen(
                onComplete = {
                    scope.launch {
                        dataManager.setOnboardingCompleted(true)
                        if (dataManager.serviceRunning.first()) {
                            PostureService.startSafe(context)
                        }
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Dashboard.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val totalWarnings by dataManager.totalWarnings.collectAsState(initial = 0)
            val todayWarnings by dataManager.todayWarnings.collectAsState(initial = 0)
            val streakDays by dataManager.streakDays.collectAsState(initial = 0)
            val bestStreak by dataManager.bestStreak.collectAsState(initial = 0)
            val weeklyWarnings by dataManager.getWeeklyWarnings().collectAsState(initial = List(7) { 0 })
            val hourlyWarnings by dataManager.hourlyWarnings.collectAsState(initial = List(24) { 0 })
            val dailyGoal by dataManager.dailyGoal.collectAsState(initial = PostureScheduleHelper.DEFAULT_DAILY_GOAL)
            val pausedUntilMillis by dataManager.pausedUntilMillis.collectAsState(initial = 0L)
            val serviceRunning by dataManager.serviceRunning.collectAsState(initial = true)
            val quietHoursEnabled by dataManager.quietHoursEnabled.collectAsState(initial = false)
            val quietStartHour by dataManager.quietHoursStartHour.collectAsState(initial = PostureScheduleHelper.DEFAULT_QUIET_START_HOUR)
            val quietEndHour by dataManager.quietHoursEndHour.collectAsState(initial = PostureScheduleHelper.DEFAULT_QUIET_END_HOUR)

            val stats = PostureStats(
                totalWarnings = totalWarnings,
                todayWarnings = todayWarnings,
                streakDays = streakDays,
                bestStreak = bestStreak,
                weeklyWarnings = weeklyWarnings
            )

            DashboardScreen(
                stats = stats,
                hourlyWarnings = hourlyWarnings,
                dailyGoal = dailyGoal,
                pausedUntilMillis = pausedUntilMillis,
                serviceRunning = serviceRunning,
                quietHoursEnabled = quietHoursEnabled,
                quietHoursStartHour = quietStartHour,
                quietHoursEndHour = quietEndHour,
                onPauseMinutes = { minutes ->
                    scope.launch {
                        val until = System.currentTimeMillis() + minutes * 60L * 1000L
                        dataManager.setPausedUntilMillis(until)
                        PostureService.startSafe(
                            context = context,
                            action = PostureService.ACTION_PAUSE_MINUTES,
                            pauseMinutes = minutes
                        )
                    }
                },
                onResume = {
                    scope.launch {
                        dataManager.setServiceRunning(true)
                        dataManager.setPausedUntilMillis(0L)
                        PostureService.startSafe(
                            context = context,
                            action = PostureService.ACTION_RESUME
                        )
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                dataManager = dataManager,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

class PostureService : Service(), SensorEventListener {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private var blockingView: View? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var isOverlayAttached = false
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null
    private lateinit var handler: Handler
    private lateinit var dataManager: PostureDataManager
    private lateinit var vibrator: Vibrator
    private lateinit var notificationManager: NotificationManager

    // Cached settings to avoid DataStore disk I/O on every sensor tick
    @Volatile private var cachedMinAngle = PostureAngleCalculator.DEFAULT_MIN_ANGLE
    @Volatile private var cachedMaxAngle = PostureAngleCalculator.DEFAULT_MAX_ANGLE
    @Volatile private var cachedDelaySeconds = 30
    @Volatile private var cachedGracePeriodSeconds = PostureScheduleHelper.DEFAULT_GRACE_PERIOD_SECONDS
    @Volatile private var cachedBlockingEnabled = true
    @Volatile private var cachedAggressiveVibration = false
    @Volatile private var isPocketModeFeatureEnabled = false
    @Volatile private var cachedServiceRunning = true
    @Volatile private var cachedPausedUntilMillis = 0L
    @Volatile private var cachedQuietHoursEnabled = false
    @Volatile private var cachedQuietStartHour = PostureScheduleHelper.DEFAULT_QUIET_START_HOUR
    @Volatile private var cachedQuietEndHour = PostureScheduleHelper.DEFAULT_QUIET_END_HOUR

    private var isMonitoring = false
    private var isConfirmingGrace = false
    private var isPocketMode = false
    private var isScreenReceiverRegistered = false
    private var isPausedForScreenOff = false
    private var lastStreakCheckDate = ""
    private var lastMarkedMonitoredDate = ""
    private var lastNotificationStateKey = ""

    private val checkRunnable = Runnable { performPostureCheck() }
    private val graceRunnable = Runnable { performGraceConfirmCheck() }
    private val activeCheckRunnable = Runnable { performActiveCheck() }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> pauseForScreenOff()
                Intent.ACTION_SCREEN_ON -> if (isDeviceUsable()) resumeFromScreenOff()
                Intent.ACTION_USER_PRESENT -> resumeFromScreenOff()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        dataManager = PostureDataManager(this)
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        if (!promoteToForeground()) {
            stopSelf()
            return
        }
        setupSensorSystem()
        setupVibrator()
        handler = Handler(Looper.getMainLooper())

        observeSettings()
        registerScreenStateReceiver()
        checkStreakIfNewDay()

        if (isDeviceUsable()) {
            isPausedForScreenOff = false
            scheduleNextCheck()
        } else {
            isPausedForScreenOff = true
        }
    }

    private fun promoteToForeground(): Boolean {
        return try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            combine(
                dataManager.minAngle,
                dataManager.maxAngle,
                dataManager.delay,
                dataManager.blockingEnabled,
                dataManager.gracePeriodSeconds
            ) { minAngle, maxAngle, delay, blocking, grace ->
                val (safeMin, safeMax) = PostureAngleCalculator.clampAngleRange(minAngle, maxAngle)
                CoreSettings(safeMin, safeMax, delay, blocking, grace)
            }.collect { settings ->
                cachedMinAngle = settings.minAngle
                cachedMaxAngle = settings.maxAngle
                cachedDelaySeconds = settings.delaySeconds
                cachedBlockingEnabled = settings.blockingEnabled
                cachedGracePeriodSeconds = settings.graceSeconds
                if (!settings.blockingEnabled) {
                    hideOverlayViewOnly()
                }
            }
        }

        serviceScope.launch {
            combine(
                dataManager.aggressiveVibration,
                dataManager.pocketModeEnabled,
                dataManager.serviceRunning,
                dataManager.pausedUntilMillis
            ) { aggressive, pocketMode, running, pausedUntil ->
                BehaviorSettings(aggressive, pocketMode, running, pausedUntil)
            }.collect { settings ->
                cachedAggressiveVibration = settings.aggressiveVibration
                isPocketModeFeatureEnabled = settings.pocketMode
                cachedServiceRunning = settings.serviceRunning
                cachedPausedUntilMillis = settings.pausedUntilMillis
                if (!settings.pocketMode) {
                    isPocketMode = false
                    proximitySensor?.let { sensorManager.unregisterListener(this@PostureService, it) }
                }
                updateNotification()
            }
        }

        serviceScope.launch {
            combine(
                dataManager.quietHoursEnabled,
                dataManager.quietHoursStartHour,
                dataManager.quietHoursEndHour
            ) { enabled, start, end ->
                Triple(enabled, start, end)
            }.collect { (enabled, start, end) ->
                cachedQuietHoursEnabled = enabled
                cachedQuietStartHour = start
                cachedQuietEndHour = end
                updateNotification()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!::handler.isInitialized) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_PAUSE_30M -> applyPauseMinutes(30)
            ACTION_PAUSE_MINUTES -> {
                val minutes = intent.getIntExtra(EXTRA_PAUSE_MINUTES, 30).coerceIn(1, 240)
                applyPauseMinutes(minutes)
            }
            ACTION_RESUME -> {
                cachedServiceRunning = true
                cachedPausedUntilMillis = 0L
                serviceScope.launch {
                    dataManager.setServiceRunning(true)
                    dataManager.setPausedUntilMillis(0L)
                }
                updateNotification()
                cancelAllChecks()
                if (isDeviceUsable()) {
                    isPausedForScreenOff = false
                    scheduleNextCheck()
                }
            }
            ACTION_UPDATE_SETTINGS -> {
                cancelAllChecks()
                hideOverlay()
                serviceScope.launch {
                    val running = dataManager.serviceRunning.first()
                    cachedServiceRunning = running
                    if (!running) {
                        stopSelf()
                        return@launch
                    }
                    reloadSettingsSnapshot()
                    updateNotification()
                    checkStreakIfNewDay()
                    if (isDeviceUsable()) {
                        isPausedForScreenOff = false
                        scheduleNextCheck()
                    } else {
                        isPausedForScreenOff = true
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun applyPauseMinutes(minutes: Int) {
        val until = System.currentTimeMillis() + minutes * 60L * 1000L
        cachedPausedUntilMillis = until
        cancelAllChecks()
        hideOverlay()
        serviceScope.launch {
            dataManager.setPausedUntilMillis(until)
        }
        updateNotification()
        if (isDeviceUsable()) {
            // Wake once when snooze expires to resume cleanly
            handler.postDelayed(checkRunnable, minutes * 60L * 1000L + 500L)
        }
    }

    private suspend fun reloadSettingsSnapshot() {
        val (safeMin, safeMax) = PostureAngleCalculator.clampAngleRange(
            dataManager.minAngle.first(),
            dataManager.maxAngle.first()
        )
        cachedMinAngle = safeMin
        cachedMaxAngle = safeMax
        cachedDelaySeconds = dataManager.delay.first()
        cachedGracePeriodSeconds = dataManager.gracePeriodSeconds.first()
        cachedBlockingEnabled = dataManager.blockingEnabled.first()
        cachedAggressiveVibration = dataManager.aggressiveVibration.first()
        isPocketModeFeatureEnabled = dataManager.pocketModeEnabled.first()
        cachedPausedUntilMillis = dataManager.pausedUntilMillis.first()
        cachedQuietHoursEnabled = dataManager.quietHoursEnabled.first()
        cachedQuietStartHour = dataManager.quietHoursStartHour.first()
        cachedQuietEndHour = dataManager.quietHoursEndHour.first()
        if (!isPocketModeFeatureEnabled) {
            isPocketMode = false
        }
    }

    private fun setupSensorSystem() {
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    }

    private fun setupVibrator() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel(
                CHANNEL_ID,
                "Posture Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitoring device orientation for posture"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
                notificationManager.createNotificationChannel(this)
            }
            NotificationChannel(
                ALERT_CHANNEL_ID,
                "Posture Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Posture reminders shown when the blocking overlay is off"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                notificationManager.createNotificationChannel(this)
            }
        }
    }

    private fun postAlertNotification() {
        if (!::notificationManager.isInitialized) return
        val openIntent = PendingIntent.getActivity(
            this,
            30,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Straighten up")
            .setContentText("Your phone has been tilted in poor posture")
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
        try {
            notificationManager.notify(ALERT_NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            // Safe guard if notification permission is not granted
        }
    }

    private fun cancelAlertNotification() {
        if (!::notificationManager.isInitialized) return
        try {
            notificationManager.cancel(ALERT_NOTIFICATION_ID)
        } catch (e: Exception) {
            // Safe ignore
        }
    }

    private fun buildNotification(): Notification {
        val now = System.currentTimeMillis()
        val isPaused = PostureScheduleHelper.isPaused(cachedPausedUntilMillis, now)
        val inQuiet = cachedQuietHoursEnabled && PostureScheduleHelper.isInQuietHours(
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            cachedQuietStartHour,
            cachedQuietEndHour
        )

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        when {
            isPaused -> {
                val timeText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(cachedPausedUntilMillis))
                val resumePendingIntent = PendingIntent.getService(
                    this,
                    11,
                    Intent(this, PostureService::class.java).apply { action = ACTION_RESUME },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder
                    .setContentTitle("Posture Guard paused")
                    .setContentText("Resumes at $timeText")
                    .addAction(0, "Resume", resumePendingIntent)
            }
            inQuiet -> {
                builder
                    .setContentTitle("Quiet hours")
                    .setContentText("Paused until ${PostureScheduleHelper.formatHour(cachedQuietEndHour)}")
            }
            else -> {
                val pausePendingIntent = PendingIntent.getService(
                    this,
                    10,
                    Intent(this, PostureService::class.java).apply { action = ACTION_PAUSE_30M },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder
                    .setContentTitle("Posture Guard active")
                    .setContentText("Quietly monitoring posture")
                    .addAction(0, "Pause 30m", pausePendingIntent)
            }
        }

        return builder.build()
    }

    private fun updateNotification() {
        if (!::notificationManager.isInitialized) return
        val now = System.currentTimeMillis()
        val isPaused = PostureScheduleHelper.isPaused(cachedPausedUntilMillis, now)
        val inQuiet = cachedQuietHoursEnabled && PostureScheduleHelper.isInQuietHours(
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            cachedQuietStartHour,
            cachedQuietEndHour
        )
        val stateKey = when {
            isPaused -> "paused:$cachedPausedUntilMillis"
            inQuiet -> "quiet:$cachedQuietEndHour"
            else -> "active"
        }
        if (stateKey == lastNotificationStateKey) return
        lastNotificationStateKey = stateKey
        try {
            notificationManager.notify(NOTIFICATION_ID, buildNotification())
        } catch (e: Exception) {
            // Safe guard if notification permission is revoked
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun ensureOverlayAttached(): Boolean {
        if (!Settings.canDrawOverlays(this)) return false
        if (isOverlayAttached && blockingView?.windowToken != null) return true

        val view = blockingView ?: createBlockingView().also { blockingView = it }
        val params = overlayLayoutParams ?: WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).also { overlayLayoutParams = it }

        return try {
            windowManager.addView(view, params)
            isOverlayAttached = true
            true
        } catch (e: Exception) {
            isOverlayAttached = false
            false
        }
    }

    private fun detachOverlayIfAttached() {
        val view = blockingView ?: return
        if (isOverlayAttached || view.windowToken != null) {
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                // View was already detached
            }
        }
        isOverlayAttached = false
    }

    private fun hideOverlayViewOnly() {
        if (::handler.isInitialized) {
            handler.post { detachOverlayIfAttached() }
        }
    }

    private fun createBlockingView(): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(AndroidColor.parseColor("#E6151210"))
            isClickable = true
        }

        val cardBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(28).toFloat()
            setColor(AndroidColor.parseColor("#FF211C18"))
            setStroke(dp(1), AndroidColor.parseColor("#33FFFBF7"))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBackground
            setPadding(dp(28), dp(36), dp(28), dp(28))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
                setMargins(dp(28), 0, dp(28), 0)
            }
        }

        val iconBadgeBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(AndroidColor.parseColor("#26E08C6D"))
        }
        val iconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_notification)
            setColorFilter(AndroidColor.parseColor("#E08C6D"))
            background = iconBadgeBg
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64)).apply {
                bottomMargin = dp(20)
            }
        }

        val titleView = TextView(this).apply {
            text = "Straighten up"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(AndroidColor.parseColor("#F5EFE9"))
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        }

        val subtitleView = TextView(this).apply {
            text = "Hold your phone upright or flat to continue"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(AndroidColor.parseColor("#B5AAA0"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(24)
            }
        }

        // Emergency Snooze 5 min pill button so user is never stuck
        val snoozeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(24).toFloat()
            setColor(AndroidColor.parseColor("#24FFFBF7"))
            setStroke(dp(1), AndroidColor.parseColor("#33FFFBF7"))
        }
        val snoozeButton = TextView(this).apply {
            text = "Snooze 5 min"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(AndroidColor.parseColor("#F2ECE6"))
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            background = snoozeBg
            setPadding(dp(24), dp(12), dp(24), dp(12))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                applyPauseMinutes(5)
            }
        }

        card.addView(iconView)
        card.addView(titleView)
        card.addView(subtitleView)
        card.addView(snoozeButton)
        root.addView(card)
        return root
    }

    private fun registerScreenStateReceiver() {
        if (isScreenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        isScreenReceiverRegistered = true
    }

    private fun unregisterScreenStateReceiver() {
        if (!isScreenReceiverRegistered) return
        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: IllegalArgumentException) {
            // Already unregistered
        }
        isScreenReceiverRegistered = false
    }

    private fun isDeviceUsable(): Boolean {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return powerManager.isInteractive && !keyguardManager.isKeyguardLocked
    }

    private fun cancelAllChecks() {
        handler.removeCallbacks(checkRunnable)
        handler.removeCallbacks(graceRunnable)
        handler.removeCallbacks(activeCheckRunnable)
        isMonitoring = false
        isConfirmingGrace = false
        sensorManager.unregisterListener(this)
    }

    private fun pauseForScreenOff() {
        isPausedForScreenOff = true
        cancelAllChecks()
        isPocketMode = false
        hideOverlay()
    }

    private fun resumeFromScreenOff() {
        if (!cachedServiceRunning) return
        if (!isDeviceUsable()) return
        val wasPaused = isPausedForScreenOff
        isPausedForScreenOff = false
        checkStreakIfNewDay()
        updateNotification()
        if (wasPaused) {
            scheduleNextCheck()
        }
    }

    private fun checkStreakIfNewDay() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (lastStreakCheckDate == today) return
        lastStreakCheckDate = today
        serviceScope.launch {
            dataManager.updateStreak()
        }
    }

    private fun markMonitoredIfNewDay() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (lastMarkedMonitoredDate == today) return
        lastMarkedMonitoredDate = today
        serviceScope.launch {
            dataManager.markMonitoredToday()
        }
    }

    private fun scheduleNextCheck() {
        handler.removeCallbacks(checkRunnable)
        if (isPausedForScreenOff || !cachedServiceRunning) return

        val now = System.currentTimeMillis()
        if (PostureScheduleHelper.isPaused(cachedPausedUntilMillis, now)) {
            updateNotification()
            val remaining = (cachedPausedUntilMillis - now).coerceAtLeast(1_000L)
            handler.postDelayed(checkRunnable, remaining + 500L)
            return
        }

        if (cachedQuietHoursEnabled && PostureScheduleHelper.isInQuietHours(
                Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                cachedQuietStartHour,
                cachedQuietEndHour
            )
        ) {
            updateNotification()
            val waitMillis = PostureScheduleHelper.millisUntilQuietHoursEnd(now, cachedQuietEndHour)
            handler.postDelayed(checkRunnable, waitMillis)
            return
        }

        updateNotification()
        handler.postDelayed(checkRunnable, cachedDelaySeconds * 1000L)
    }

    private fun shouldSkipNow(): Boolean {
        if (isPausedForScreenOff || !cachedServiceRunning || !isDeviceUsable()) return true
        val now = System.currentTimeMillis()
        if (PostureScheduleHelper.isPaused(cachedPausedUntilMillis, now)) return true
        if (cachedQuietHoursEnabled && PostureScheduleHelper.isInQuietHours(
                Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                cachedQuietStartHour,
                cachedQuietEndHour
            )
        ) return true
        return false
    }

    private fun performPostureCheck() {
        if (shouldSkipNow()) {
            if (!isDeviceUsable()) {
                pauseForScreenOff()
            } else {
                scheduleNextCheck()
            }
            return
        }
        registerSingleShotSensors()
    }

    private fun performGraceConfirmCheck() {
        if (!isConfirmingGrace || shouldSkipNow()) {
            isConfirmingGrace = false
            scheduleNextCheck()
            return
        }
        registerSingleShotSensors()
    }

    private fun performActiveCheck() {
        if (!isMonitoring || shouldSkipNow()) {
            if (!isDeviceUsable()) {
                pauseForScreenOff()
            } else {
                hideOverlay()
                cancelAllChecks()
                scheduleNextCheck()
            }
            return
        }
        registerSingleShotSensors()
    }

    private fun registerSingleShotSensors() {
        val sensor = accelerometer ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        if (isPocketModeFeatureEnabled) {
            proximitySensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
            if (!isPocketModeFeatureEnabled) {
                isPocketMode = false
                return
            }
            isPocketMode = event.values[0] < event.sensor.maximumRange
            if (isPocketMode) {
                cancelAllChecks()
                hideOverlay()
                scheduleNextCheck()
            }
            return
        }

        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        sensorManager.unregisterListener(this)

        if (shouldSkipNow() || (isPocketModeFeatureEnabled && isPocketMode)) {
            if (isMonitoring) hideOverlay()
            cancelAllChecks()
            scheduleNextCheck()
            return
        }

        val angle = PostureAngleCalculator.calculateTiltAngle(
            event.values[0],
            event.values[1],
            event.values[2]
        )

        when {
            isMonitoring -> handleActiveMonitoring(angle)
            isConfirmingGrace -> handleGraceConfirmation(angle)
            else -> handleInitialCheck(angle)
        }
    }

    private fun handleInitialCheck(angle: Float) {
        checkStreakIfNewDay()
        markMonitoredIfNewDay()
        if (PostureAngleCalculator.isPoorPosture(angle, cachedMinAngle, cachedMaxAngle)) {
            if (cachedGracePeriodSeconds > 0) {
                isConfirmingGrace = true
                handler.removeCallbacks(graceRunnable)
                handler.postDelayed(graceRunnable, cachedGracePeriodSeconds * 1000L)
            } else {
                triggerWarning()
            }
        } else {
            scheduleNextCheck()
        }
    }

    private fun handleGraceConfirmation(angle: Float) {
        isConfirmingGrace = false
        if (PostureAngleCalculator.isPoorPosture(angle, cachedMinAngle, cachedMaxAngle)) {
            triggerWarning()
        } else {
            scheduleNextCheck()
        }
    }

    private fun triggerWarning() {
        showOverlay(cachedAggressiveVibration, cachedBlockingEnabled)
        isMonitoring = true
        handler.removeCallbacks(activeCheckRunnable)
        handler.postDelayed(activeCheckRunnable, 1000L)
        serviceScope.launch {
            dataManager.incrementWarningCount()
        }
    }

    private fun handleActiveMonitoring(angle: Float) {
        if (!PostureAngleCalculator.isPoorPosture(angle, cachedMinAngle, cachedMaxAngle)) {
            hideOverlay()
            cancelAllChecks()
            scheduleNextCheck()
        } else {
            handler.removeCallbacks(activeCheckRunnable)
            handler.postDelayed(activeCheckRunnable, 1000L)
        }
    }

    private fun showOverlay(aggressive: Boolean, blockingEnabled: Boolean) {
        handler.post {
            val overlayShown = blockingEnabled && ensureOverlayAttached()
            if (overlayShown) {
                blockingView?.visibility = View.VISIBLE
                cancelAlertNotification()
            } else {
                postAlertNotification()
            }
            startVibration(aggressive)
        }
    }

    private fun hideOverlay() {
        handler.post {
            detachOverlayIfAttached()
            cancelAlertNotification()
            stopVibration()
        }
    }

    private fun startVibration(aggressive: Boolean) {
        if (!::vibrator.isInitialized) return
        try {
            val effect = if (aggressive) {
                VibrationEffect.createWaveform(longArrayOf(0, 500, 200), 0)
            } else {
                // Distinct double-pulse reminder so it feels intentional rather than a touch tap
                VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 180), -1)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // USAGE_NOTIFICATION ensures posture alerts still vibrate when touch feedback is disabled
                val vibrationAttributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_NOTIFICATION)
                    .build()
                vibrator.vibrate(effect, vibrationAttributes)
            } else {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, audioAttributes)
            }
        } catch (e: Exception) {
            // Vibrator may be restricted or unavailable on some devices
        }
    }

    private fun stopVibration() {
        if (!::vibrator.isInitialized) return
        try {
            vibrator.cancel()
        } catch (e: Exception) {
            // Safe ignore
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!cachedServiceRunning) return

        val restartServiceIntent = Intent(applicationContext, PostureService::class.java).apply {
            setPackage(packageName)
        }
        val restartServicePendingIntent = PendingIntent.getService(
            applicationContext,
            1,
            restartServiceIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.set(
            AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + 1000,
            restartServicePendingIntent
        )
    }

    override fun onDestroy() {
        unregisterScreenStateReceiver()
        if (::handler.isInitialized && ::sensorManager.isInitialized) {
            cancelAllChecks()
        }
        stopVibration()
        if (::windowManager.isInitialized) {
            detachOverlayIfAttached()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private data class CoreSettings(
        val minAngle: Float,
        val maxAngle: Float,
        val delaySeconds: Int,
        val blockingEnabled: Boolean,
        val graceSeconds: Int
    )

    private data class BehaviorSettings(
        val aggressiveVibration: Boolean,
        val pocketMode: Boolean,
        val serviceRunning: Boolean,
        val pausedUntilMillis: Long
    )

    companion object {
        private const val CHANNEL_ID = "posture_channel"
        private const val ALERT_CHANNEL_ID = "posture_alert_channel"
        private const val NOTIFICATION_ID = 1
        private const val ALERT_NOTIFICATION_ID = 4

        const val ACTION_UPDATE_SETTINGS = "UPDATE_SETTINGS"
        const val ACTION_PAUSE_30M = "com.prashantsachan.postureguard.ACTION_PAUSE_30M"
        const val ACTION_PAUSE_MINUTES = "com.prashantsachan.postureguard.ACTION_PAUSE_MINUTES"
        const val ACTION_RESUME = "com.prashantsachan.postureguard.ACTION_RESUME"
        const val EXTRA_PAUSE_MINUTES = "extra_pause_minutes"

        fun startSafe(context: Context, action: String? = null, pauseMinutes: Int? = null) {
            val intent = Intent(context, PostureService::class.java).apply {
                if (action != null) this.action = action
                if (pauseMinutes != null) putExtra(EXTRA_PAUSE_MINUTES, pauseMinutes)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                // Prevent crashes on strict OEM ROMs (e.g. Funtouch OS) / background start limits
            }
        }
    }
}
