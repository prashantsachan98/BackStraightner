//package com.prashantsachan.postureguard
//
//import BootReceiver
//import android.app.*
//import android.content.Context
//import android.content.Intent
//import android.hardware.Sensor
//import android.hardware.SensorEvent
//import android.hardware.SensorManager
//import android.os.Build
//import android.os.IBinder
//import android.util.Log
//import androidx.core.app.NotificationCompat
//import kotlin.math.atan2
//import kotlin.math.sqrt
//
//class PostureService : Service() {
//
//    private val CHANNEL_ID = "posture_channel_id"
//    private val NOTIFICATION_ID = 1
//    private lateinit var sensorManager: SensorManager
//    private var accelerometer: Sensor? = null
//    private var isMonitoring = false
//
//    override fun onCreate() {
//        super.onCreate()
//        createNotificationChannel()
//        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
//        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        startForegroundServiceWithNotification()
//        startMonitoring() // Start monitoring posture
//        return START_STICKY
//    }
//
//    private fun createNotificationChannel() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            val channel = NotificationChannel(
//                CHANNEL_ID,
//                "Posture Alerts",
//                NotificationManager.IMPORTANCE_DEFAULT
//            )
//            val notificationManager = getSystemService(NotificationManager::class.java)
//            notificationManager.createNotificationChannel(channel)
//        }
//    }
//
//    private fun startForegroundServiceWithNotification() {
//        val intent = Intent(this, MainActivity::class.java)
//        val pendingIntent = PendingIntent.getActivity(
//            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
//            .setContentTitle("Tilt Alert")
//            .setContentText("Monitoring posture...")
//            .setSmallIcon(R.drawable.ic_notification)
//            .setContentIntent(pendingIntent)
//            .setOngoing(true) // Prevents swipe away
//            .build()
//
//        startForeground(NOTIFICATION_ID, notification)
//    }
//
//    private fun startMonitoring() {
//        if (!isMonitoring) {
//            accelerometer?.let {
//                sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_NORMAL)
//                isMonitoring = true
//            }
//        }
//    }
//
//    private fun stopMonitoring() {
//        if (isMonitoring) {
//            sensorManager.unregisterListener(sensorEventListener)
//            isMonitoring = false
//        }
//    }
//
//    // Sensor event listener
//    private val sensorEventListener = object : android.hardware.SensorEventListener {
//        override fun onSensorChanged(event: SensorEvent?) {
//            if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
//                val x = event.values[0]
//                val y = event.values[1]
//                val z = event.values[2]
//
//                val pitch = Math.toDegrees(atan2((-x).toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat()
//                val roll = Math.toDegrees(atan2(y.toDouble(), z.toDouble())).toFloat()
//
//                detectPosture(pitch, roll)
//            }
//        }
//
//        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
//    }
//
//    private fun detectPosture(pitch: Float, roll: Float) {
//        val pitchThreshold = 15f
//        val rollThreshold = 15f
//
//        if (pitch > pitchThreshold || pitch < -pitchThreshold || roll > rollThreshold || roll < -rollThreshold) {
//            showNotification("Posture Alert", "Your posture is not ideal! Please adjust.")
//            Log.d("PostureService", "Posture detected: Pitch: $pitch, Roll: $roll")
//        }
//    }
//
//    private fun showNotification(title: String, message: String) {
//        val notificationManager = getSystemService(NotificationManager::class.java)
//
//        val intent = Intent(this, MainActivity::class.java)
//        val pendingIntent = PendingIntent.getActivity(
//            this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
//            .setContentTitle(title)
//            .setContentText(message)
//            .setSmallIcon(R.drawable.ic_notification)
//            .setContentIntent(pendingIntent)
//            .setOngoing(true)
//            .build()
//
//        notificationManager.notify(NOTIFICATION_ID, notification)
//    }
//
//    override fun onTaskRemoved(rootIntent: Intent?) {
//        val restartServiceIntent = Intent(applicationContext, PostureService::class.java).apply {
//            setPackage(packageName)
//        }
//        val restartPendingIntent = PendingIntent.getService(
//            this, 1, restartServiceIntent, PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
//        alarmManager.setExact(
//            AlarmManager.RTC_WAKEUP,
//            System.currentTimeMillis() + 1000, // Restart in 1 second
//            restartPendingIntent
//        )
//
//        super.onTaskRemoved(rootIntent)
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        stopMonitoring() // Clean up when service is destroyed
//
//        // Restart the service when it's killed
//        val broadcastIntent = Intent(this, BootReceiver::class.java)
//        sendBroadcast(broadcastIntent)
//
//    }
//
//    override fun onBind(intent: Intent?): IBinder? {
//        return null
//    }
//}
