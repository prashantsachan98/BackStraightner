package com.prashantsachan.postureguard.sensor

import kotlin.math.acos
import kotlin.math.sqrt

object PostureAngleCalculator {
    const val DEFAULT_MIN_ANGLE = 20f
    const val DEFAULT_MAX_ANGLE = 60f

    // Hard safety guardrails so users cannot lock out normal flat or upright phone usage.
    const val SAFE_MIN_ANGLE = 15f
    const val SAFE_MAX_ANGLE = 65f
    const val MIN_SPAN_DEGREES = 5f
    const val MAX_SPAN_DEGREES = 45f

    /**
     * Computes the device tilt angle in degrees relative to lying flat face-up (0°).
     * Vertical upright is ~90°, tilted forward/backward 45° is ~45°, and flat face-down is ~180°.
     * Normalizes by the acceleration magnitude to stay invariant under minor linear acceleration.
     */
    fun calculateTiltAngle(x: Float, y: Float, z: Float): Float {
        val magnitude = sqrt((x * x + y * y + z * z).toDouble())
        if (magnitude == 0.0) return 0f
        val cosTheta = (z / magnitude).coerceIn(-1.0, 1.0)
        val angle = Math.toDegrees(acos(cosTheta)).toFloat()
        return if (angle.isNaN()) 0f else angle
    }

    fun isPoorPosture(angle: Float, minAngle: Float, maxAngle: Float): Boolean {
        return angle in minAngle..maxAngle
    }

    fun isAngleRangeSafe(minAngle: Float, maxAngle: Float): Boolean {
        if (minAngle.isNaN() || maxAngle.isNaN()) return false
        if (minAngle < SAFE_MIN_ANGLE || maxAngle > SAFE_MAX_ANGLE) return false
        val span = maxAngle - minAngle
        return span >= MIN_SPAN_DEGREES && span <= MAX_SPAN_DEGREES
    }

    /**
     * Returns a guaranteed safe (minAngle, maxAngle) pair inside [SAFE_MIN_ANGLE, SAFE_MAX_ANGLE]
     * with span within [MIN_SPAN_DEGREES, MAX_SPAN_DEGREES].
     */
    fun clampAngleRange(minAngle: Float, maxAngle: Float): Pair<Float, Float> {
        if (minAngle.isNaN() || maxAngle.isNaN()) {
            return DEFAULT_MIN_ANGLE to DEFAULT_MAX_ANGLE
        }
        var safeMin = minAngle.coerceIn(SAFE_MIN_ANGLE, SAFE_MAX_ANGLE - MIN_SPAN_DEGREES)
        var safeMax = maxAngle.coerceIn(SAFE_MIN_ANGLE + MIN_SPAN_DEGREES, SAFE_MAX_ANGLE)

        if (safeMax - safeMin < MIN_SPAN_DEGREES) {
            safeMax = (safeMin + MIN_SPAN_DEGREES).coerceAtMost(SAFE_MAX_ANGLE)
            safeMin = (safeMax - MIN_SPAN_DEGREES).coerceAtLeast(SAFE_MIN_ANGLE)
        }

        if (safeMax - safeMin > MAX_SPAN_DEGREES) {
            val excess = (safeMax - safeMin) - MAX_SPAN_DEGREES
            safeMin = (safeMin + excess / 2f).coerceAtLeast(SAFE_MIN_ANGLE)
            safeMax = (safeMin + MAX_SPAN_DEGREES).coerceAtMost(SAFE_MAX_ANGLE)
            if (safeMax - safeMin > MAX_SPAN_DEGREES) {
                safeMin = (safeMax - MAX_SPAN_DEGREES).coerceAtLeast(SAFE_MIN_ANGLE)
            }
        }

        return safeMin to safeMax
    }
}
