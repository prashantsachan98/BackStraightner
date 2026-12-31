package com.prashantsachan.postureguard.ui.settings

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.prashantsachan.postureguard.data.PostureDataManager
import com.prashantsachan.postureguard.sensor.PostureAngleCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val COUNTDOWN_SECONDS = 3
private const val SAMPLE_MILLIS = 1500L
private const val MAX_WOBBLE_DEGREES = 8f

/** Sets the warning angles from the way the user holds the phone while sitting upright. */
@Composable
internal fun CalibrationCard(
    dataManager: PostureDataManager,
    onCalibrated: (minAngle: Float, maxAngle: Float) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    suspend fun calibrate() {
        for (secondsLeft in COUNTDOWN_SECONDS downTo 1) {
            status = "Hold still in your upright position… $secondsLeft"
            delay(1000L)
        }
        status = "Measuring…"

        val angles = sampleTiltAngles(context)
        if (angles.isEmpty()) {
            status = "Couldn't read the motion sensor. Nothing was changed."
            return
        }
        if (angles.max() - angles.min() > MAX_WOBBLE_DEGREES) {
            status = "The phone moved too much. Nothing was changed, so try again."
            return
        }

        val upright = angles.average().toFloat()
        val range = PostureAngleCalculator.rangeForUprightAngle(upright)
        if (range == null) {
            status = "${upright.roundToInt()}° doesn't look upright. Raise the phone toward eye level and try again."
            return
        }

        val (minAngle, maxAngle) = range
        dataManager.setAngleRange(minAngle, maxAngle)
        onCalibrated(minAngle, maxAngle)
        status = "Saved. You held the phone at ${upright.roundToInt()}°, so warnings now apply " +
            "from ${minAngle.toInt()}° to ${maxAngle.toInt()}°."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text(
                text = "One-tap calibration",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sit upright, hold the phone the way you should be using it, then tap the button.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            calibrate()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (busy) "Calibrating…" else "Calibrate now")
            }
            status?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private suspend fun sampleTiltAngles(context: Context): List<Float> {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        ?: return emptyList()
    val angles = mutableListOf<Float>()
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            angles += PostureAngleCalculator.calculateTiltAngle(
                event.values[0],
                event.values[1],
                event.values[2]
            )
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    try {
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        delay(SAMPLE_MILLIS)
    } finally {
        sensorManager.unregisterListener(listener)
    }
    return angles.toList()
}
