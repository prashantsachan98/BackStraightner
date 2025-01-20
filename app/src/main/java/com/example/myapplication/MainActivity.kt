package com.example.tiltsensor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {

    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission()
        } else {
            // Create the notification channel for lower API levels
            createNotificationChannel()
        }

        setContent {
            MaterialTheme {
                TiltSensorApp()
            }
        }
    }

    private fun requestNotificationPermission() {
        if (ActivityCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST_CODE
            )
        } else {
            // Permission already granted, create the notification channel
            createNotificationChannel()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "posture_notifications",
                "Posture Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for posture reminders"
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, create the notification channel
                createNotificationChannel()
            } else {
                Toast.makeText(this, "Notification permission is required for reminders.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

class TiltSensorViewModel(
    private val sensorManager: SensorManager,
    private val context: Context
) : ViewModel() {
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var pitch by mutableStateOf(0f)
        private set
    var roll by mutableStateOf(0f)
        private set

    private var angleRange = 20f..60f // Default angle range
    private var notificationDelay = 30 // Default delay time in seconds
    private var isInRange = false

    private var sensorListener: android.hardware.SensorEventListener? = null
    private val handler = Handler(Looper.getMainLooper())
    private var notificationRunnable: Runnable? = null

    init {
        sensorListener = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]

                    pitch = Math.toDegrees(
                        atan2(
                            (-x).toDouble(),
                            sqrt(y * y + z * z.toDouble())
                        )
                    ).toFloat()

                    roll = Math.toDegrees(
                        atan2(y.toDouble(), z.toDouble())
                    ).toFloat()

                    // Check for bad posture angles based on the angle range
                    checkPosture(abs(pitch), abs(roll))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    fun startListening(context: Context?) {
        context?.let {
            sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(sensorListener)
        notificationRunnable?.let { handler.removeCallbacks(it) } // Remove any pending notifications
    }

    fun updateAngleRange(newMin: Float, newMax: Float) {
        angleRange = newMin..newMax
    }

    fun updateNotificationDelay(newDelay: Int) {
        notificationDelay = newDelay
    }

    private fun checkPosture(pitchAngle: Float, rollAngle: Float) {
        if ((pitchAngle in angleRange) || (rollAngle in angleRange)) {
            if (!isInRange) {
                isInRange = true
                startNotificationTimer()
            }
        } else {
            isInRange = false
            notificationRunnable?.let { handler.removeCallbacks(it) } // Stop the timer if out of range
        }
    }

    private fun startNotificationTimer() {
        notificationRunnable = Runnable {
            showPostureNotification("Hey! Your phone is tilted at ~${pitch.toInt()}°. Straighten up! 🌟")
            isInRange = false // Reset the state after notification
        }
        handler.postDelayed(notificationRunnable!!, notificationDelay * 1000L) // Delay in milliseconds
    }

    private fun showPostureNotification(message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = androidx.core.app.NotificationCompat.Builder(context, "posture_notifications")
            .setSmallIcon(R.drawable.ic_notification) // Set your notification icon here
            .setContentTitle("Posture Reminder")
            .setContentText(message)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }
}

@Composable
fun TiltSensorApp() {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    val viewModel = viewModel { TiltSensorViewModel(sensorManager, context) }
    var minAngle by remember { mutableStateOf(20f) }
    var maxAngle by remember { mutableStateOf(60f) }
    var notificationDelay by remember { mutableStateOf(30) } // Default 30 seconds

    // Start listening to the sensor when the screen is on
    DisposableEffect(Unit) {
        viewModel.startListening(context)
        onDispose { viewModel.stopListening() }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Posture Reminder",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Slider for minimum angle selection
            Text(text = "Select Minimum Angle: ${minAngle.toInt()}°")
            Slider(
                value = minAngle,
                onValueChange = { if (it <= maxAngle) minAngle = it },
                valueRange = 0f..90f,
                steps = 90,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Slider for maximum angle selection
            Text(text = "Select Maximum Angle: ${maxAngle.toInt()}°")
            Slider(
                value = maxAngle,
                onValueChange = { if (it >= minAngle) maxAngle = it },
                valueRange = 0f..90f,
                steps = 90,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Slider for notification delay selection
            Text(text = "Select Notification Delay: ${notificationDelay} seconds")
            Slider(
                value = notificationDelay.toFloat(),
                onValueChange = { notificationDelay = it.toInt() },
                valueRange = 0f..300f, // 0 to 5 minutes (300 seconds)
                steps = 300,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Reset button to set angles back to default values
            Button(onClick = {
                minAngle = 20f
                maxAngle = 60f
                notificationDelay = 30 // Reset notification delay to default
                viewModel.updateAngleRange(minAngle, maxAngle) // Update view model with default values
                viewModel.updateNotificationDelay(notificationDelay) // Update view model with default delay
            }) {
                Text(text = "Reset to Default (20° - 60°) & 30 seconds")
            }
        }
    }

    // Update the angle range and notification delay in the view model
    LaunchedEffect(minAngle, maxAngle, notificationDelay) {
        viewModel.updateAngleRange(minAngle, maxAngle)
        viewModel.updateNotificationDelay(notificationDelay)
    }
}
