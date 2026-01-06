package com.prashantsachan.postureguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import kotlin.math.acos
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.prashantsachan.postureguard.ui.theme.*
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.data.PostureStats
import com.prashantsachan.postureguard.ui.dashboard.DashboardScreen
import com.prashantsachan.postureguard.ui.onboarding.OnboardingScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    private lateinit var dataManager: PostureDataManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        enableEdgeToEdge()
        
        dataManager = PostureDataManager(this)

        // Only request notification permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this, 
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), 
                    100
                )
            }
        }

        // Start service
        startCustomService(Intent(this, PostureService::class.java))

        setContent { 
            MyApplicationTheme {
                AppNavigation(dataManager)
            }
        }
    }

    private fun startCustomService(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, intent)
        } else {
            applicationContext.startService(intent)
        }
    }
}

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Dashboard : Screen("dashboard")
    object Settings : Screen("settings")
}

@Composable
fun AppNavigation(dataManager: PostureDataManager) {
    val navController = rememberNavController()
    val isOnboardingCompleted by dataManager.isOnboardingCompleted.collectAsState(initial = null)
    
    // Show loading until we know the onboarding status
    if (isOnboardingCompleted == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            // Simple loading without CircularProgressIndicator to avoid compatibility issues
            Text(
                text = "Loading...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        return
    }
    
    val startDestination = if (isOnboardingCompleted == true) {
        Screen.Dashboard.route
    } else {
        Screen.Onboarding.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding.route) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            
            OnboardingScreen(
                onComplete = {
                    scope.launch {
                        dataManager.setOnboardingCompleted(true)
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                }
            )
        }
        
        composable(Screen.Dashboard.route) {
            val totalWarnings by dataManager.totalWarnings.collectAsState(initial = 0)
            val todayWarnings by dataManager.todayWarnings.collectAsState(initial = 0)
            val streakDays by dataManager.streakDays.collectAsState(initial = 0)
            val bestStreak by dataManager.bestStreak.collectAsState(initial = 0)
            val weeklyWarnings by dataManager.getWeeklyWarnings().collectAsState(initial = List(7) { 0 })
            
            val stats = PostureStats(
                totalWarnings = totalWarnings,
                todayWarnings = todayWarnings,
                streakDays = streakDays,
                bestStreak = bestStreak,
                weeklyWarnings = weeklyWarnings
            )
            
            DashboardScreen(
                stats = stats,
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
    private lateinit var windowManager: WindowManager
    private lateinit var blockingView: View
    private lateinit var sensorManager: SensorManager
    private lateinit var accelerometer: Sensor
    private lateinit var handler: Handler
    private lateinit var dataManager: PostureDataManager
    private lateinit var vibrator: Vibrator

    private var isMonitoring = false
    private var lastCheckTime = 0L
    private val checkRunnable = Runnable { performPostureCheck() }
    private val activeCheckRunnable = Runnable { performActiveCheck() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        dataManager = PostureDataManager(this)
        createNotificationChannel()
        setupForegroundService()
        setupOverlay()
        setupSensorSystem()
        setupVibrator()
        handler = Handler(Looper.getMainLooper())
        scheduleDelayedCheck()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Return START_STICKY to make service persistent
        // Android will restart the service if it gets killed
        return START_STICKY
    }

    private fun setupSensorSystem() {
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)!!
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
                "posture_channel",
                "Posture Monitoring",
                NotificationManager.IMPORTANCE_DEFAULT  // Changed from LOW to DEFAULT for persistence
            ).apply {
                description = "Monitoring device orientation for posture"
                setShowBadge(false)
                (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                    .createNotificationChannel(this)
            }
        }
    }

    private fun setupForegroundService() {
        // Create intent to open app when notification is tapped
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val notification = NotificationCompat.Builder(this, "posture_channel")
            .setContentTitle("Posture Guard Active")
            .setContentText("Monitoring your posture")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)  // Makes notification persistent
            .setAutoCancel(false)  // Prevents dismissal
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

        startForeground(1, notification)
    }

    private fun setupOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        blockingView = createBlockingView()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(blockingView, params)
        blockingView.visibility = View.GONE
    }

    private fun createBlockingView(): View {
        return FrameLayout(this).apply {
            setBackgroundColor(0xE6000000.toInt())
            isClickable = true
            
            val container = FrameLayout(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.CENTER
                    setMargins(48, 0, 48, 0)
                }
            }
            
            container.addView(TextView(context).apply {
                text = "⚠️\n\nStraighten Your Posture!\n\nPlease hold your device upright to continue"
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(32, 48, 32, 48)
                setBackgroundColor(0x40FF6B6B.toInt())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            })
            
            addView(container)
        }
    }

    private fun scheduleDelayedCheck() {
        kotlinx.coroutines.GlobalScope.launch {
            val delay = dataManager.delay.first()
            handler.postDelayed(checkRunnable, delay * 1000L)
        }
    }

    private fun performPostureCheck() {
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun performActiveCheck() {
        if (isMonitoring) {
            val rate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SensorManager.SENSOR_DELAY_NORMAL
            } else {
                SensorManager.SENSOR_DELAY_FASTEST
            }

            sensorManager.registerListener(this, accelerometer, rate)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        if (!isMonitoring) {
            handleInitialCheck(event)
        } else {
            handleActiveMonitoring(event)
        }
    }

    private fun handleInitialCheck(event: SensorEvent) {
        sensorManager.unregisterListener(this)
        
        kotlinx.coroutines.GlobalScope.launch {
            val (pitch, roll) = calculateAngles(event)
            val minAngle = dataManager.minAngle.first()
            val maxAngle = dataManager.maxAngle.first()

            if (checkAngles(pitch, roll, minAngle, maxAngle)) {
                val aggressive = dataManager.aggressiveVibration.first()
                showOverlay(aggressive)
                startActiveMonitoring()
                dataManager.incrementWarningCount()
            } else {
                scheduleDelayedCheck()
            }
        }
    }

    private fun handleActiveMonitoring(event: SensorEvent) {
        if (System.currentTimeMillis() - lastCheckTime < 1000) return

        lastCheckTime = System.currentTimeMillis()
        
        kotlinx.coroutines.GlobalScope.launch {
            val (pitch, roll) = calculateAngles(event)
            val minAngle = dataManager.minAngle.first()
            val maxAngle = dataManager.maxAngle.first()

            if (!checkAngles(pitch, roll, minAngle, maxAngle)) {
                hideOverlay()
                stopActiveMonitoring()
                scheduleDelayedCheck()
            }
        }
    }

    private fun calculateAngles(event: SensorEvent): Pair<Float, Float> {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val pitch = Math.toDegrees(atan2(-x.toDouble(), sqrt(y * y + z * z).toDouble())).toFloat()
        val roll = Math.toDegrees(atan2(y.toDouble(), z.toDouble())).toFloat()
        return abs(pitch) to abs(roll)
    }

    private fun checkAngles(pitch: Float, roll: Float, minAngle: Float, maxAngle: Float): Boolean {
        return pitch in minAngle..maxAngle || roll in minAngle..maxAngle
    }

    private fun startActiveMonitoring() {
        isMonitoring = true
        handler.post(activeCheckRunnable)
    }

    private fun stopActiveMonitoring() {
        isMonitoring = false
        sensorManager.unregisterListener(this)
        handler.removeCallbacks(activeCheckRunnable)
    }

    private fun showOverlay(aggressive: Boolean) {
        handler.post {
            if (Settings.canDrawOverlays(this@PostureService)) {
                blockingView.visibility = View.VISIBLE
                startVibration(aggressive)
            }
        }
    }

    private fun hideOverlay() {
        handler.post {
            blockingView.visibility = View.GONE
            stopVibration()
        }
    }
    
    private fun startVibration(aggressive: Boolean) {
        if (aggressive) {
            // Continuous heavy vibration: Wait 0, Vibrate 500, Sleep 200...
            val pattern = longArrayOf(0, 500, 200) 
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // 0 means repeat at index 0
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        } else {
            // Single short vibration when appearing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(200)
            }
        }
    }

    private fun stopVibration() {
        vibrator.cancel()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        
        // Restart the service when app is removed from recent apps
        val restartServiceIntent = Intent(applicationContext, PostureService::class.java)
        restartServiceIntent.setPackage(packageName)
        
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
        handler.removeCallbacks(checkRunnable)
        handler.removeCallbacks(activeCheckRunnable)
        sensorManager.unregisterListener(this)
        windowManager.removeView(blockingView)
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    dataManager: PostureDataManager,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var minAngle by remember { mutableStateOf(20f) }
    var maxAngle by remember { mutableStateOf(60f) }
    var delay by remember { mutableStateOf(30) }
    var serviceRunning by remember { mutableStateOf(true) }
    var aggressiveVibration by remember { mutableStateOf(false) }
    var showSavedAnimation by remember { mutableStateOf(false) }
    var showStopServiceDialog by remember { mutableStateOf(false) }
    var showStartServiceDialog by remember { mutableStateOf(false) }
    
    // Live angle state
    var currentLiveAngle by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        minAngle = dataManager.minAngle.first()
        maxAngle = dataManager.maxAngle.first()
        delay = dataManager.delay.first()
        serviceRunning = dataManager.serviceRunning.first()
        aggressiveVibration = dataManager.aggressiveVibration.first()
    }
    
    // Sensor listener for live angle
    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    if (it.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                        val z = it.values[2]
                        // Simple clamp for acos domain
                        val zClamped = z.coerceIn(-9.81f, 9.81f)
                        val rawAngle = Math.toDegrees(kotlin.math.acos(zClamped / 9.81).toDouble()).toFloat()
                        if (!rawAngle.isNaN()) {
                             currentLiveAngle = rawAngle
                        }
                    }
                }
            }
            override fun onAccuracyChanged(p0: Sensor?, p1: Int) {}
        }

        if (accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    LaunchedEffect(showSavedAnimation) {
        if (showSavedAnimation) {
            kotlinx.coroutines.delay(2000)
            showSavedAnimation = false
        }
    }

    
    if (showStopServiceDialog) {
        AlertDialog(
            onDismissRequest = { showStopServiceDialog = false },
            title = { Text("Stop Monitoring Service") },
            text = { Text("This will stop posture monitoring. You can restart it anytime from settings.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dataManager.setServiceRunning(false)
                            context.stopService(Intent(context, PostureService::class.java))
                            serviceRunning = false
                            showStopServiceDialog = false
                            Toast.makeText(context, "Service stopped", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Stop", color = PostureBad)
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
            title = { Text("Start Monitoring Service") },
            text = { Text("This will start posture monitoring and tracking.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dataManager.saveSettings(minAngle, maxAngle, delay)
                            dataManager.setServiceRunning(true)
                            dataManager.setAggressiveVibration(aggressiveVibration)
                            
                            // Start/Restart service to apply changes immediately
                            val intent = Intent(context, PostureService::class.java)
                            intent.action = "UPDATE_SETTINGS"
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                context.startForegroundService(intent)
                            } else {
                                context.startService(intent)
                            }
                            
                            serviceRunning = true
                            showStartServiceDialog = false
                            showSavedAnimation = true
                            Toast.makeText(context, "Service started", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Start", color = PostureGood)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartServiceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Consolidated Monitoring Preferences Card
            SettingsCard(
                title = "Monitoring Preferences",
                icon = Icons.Default.Settings
            ) {
                // Live Angle Indicator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Live Phone Angle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${currentLiveAngle.toInt()}°",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (currentLiveAngle >= minAngle && currentLiveAngle <= maxAngle) 
                            PostureBad 
                        else 
                            PostureGood
                    )
                    Text(
                        text = if (currentLiveAngle >= minAngle && currentLiveAngle <= maxAngle) "Poor Posture" else "Good Posture",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentLiveAngle >= minAngle && currentLiveAngle <= maxAngle) 
                            PostureBad 
                        else 
                            PostureGood
                    )
                }

                SettingSlider(
                    label = "Minimum Angle",
                    value = minAngle,
                    onValueChange = { 
                        // Ensure safe range 10-70 and min <= max
                        if (it in 10f..70f && it <= maxAngle) minAngle = it 
                    },
                    valueRange = 10f..70f,
                    icon = Icons.Default.KeyboardArrowDown,
                    valueText = "${minAngle.toInt()}°"
                )

                Spacer(Modifier.height(16.dp))

                SettingSlider(
                    label = "Maximum Angle",
                    value = maxAngle,
                    onValueChange = { 
                        // Ensure safe range 10-70 and max >= min
                        if (it in 10f..70f && it >= minAngle) maxAngle = it 
                    },
                    valueRange = 10f..70f,
                    icon = Icons.Default.KeyboardArrowUp,
                    valueText = "${maxAngle.toInt()}°"
                )
                
                Divider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                )
                
                SettingSlider(
                    label = "Check Interval",
                    value = delay.toFloat(),
                    onValueChange = { delay = it.toInt() },
                    valueRange = 1f..120f,
                    icon = Icons.Default.DateRange,
                    valueText = "${delay}s"
                )
                
                Divider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                )
                
                // Aggressive Vibration Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aggressive Vibration",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Vibrate continuously until you sit straight",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = aggressiveVibration,
                        onCheckedChange = { aggressiveVibration = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                            checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }

            // Save Button
            Button(
                onClick = {
                    scope.launch {
                        dataManager.saveSettings(minAngle, maxAngle, delay)
                        dataManager.setAggressiveVibration(aggressiveVibration)
                        
                        // Restart service to apply settings if running
                        if (serviceRunning) {
                             val intent = Intent(context, PostureService::class.java)
                             intent.action = "UPDATE_SETTINGS"
                             if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                 context.startForegroundService(intent)
                             } else {
                                 context.startService(intent)
                             }
                        }
                        
                        showSavedAnimation = true
                        Toast.makeText(context, "Settings saved!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Save Changes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            // Stop/Start Service Button
            OutlinedButton(
                onClick = { 
                    if (serviceRunning) {
                        showStopServiceDialog = true
                    } else {
                        showStartServiceDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (serviceRunning) PostureWarning else PostureGood
                ),
                border = BorderStroke(1.5.dp, if (serviceRunning) PostureWarning else PostureGood)
            ) {
                Icon(
                    imageVector = if (serviceRunning) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (serviceRunning) "Stop Service" else "Start Service",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Success Animation
            AnimatedVisibility(
                visible = showSavedAnimation,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = PostureGood.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = PostureGood,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Settings saved successfully!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PostureGood,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 20.dp)
            )
            
            content()
        }
    }
}

@Composable
fun SettingSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    icon: ImageVector,
    valueText: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        
        Spacer(Modifier.height(12.dp))
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = (valueRange.endInclusive - valueRange.start).toInt() - 1,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
