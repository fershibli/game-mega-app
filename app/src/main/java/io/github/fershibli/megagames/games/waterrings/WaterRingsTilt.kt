package io.github.fershibli.megagames.games.waterrings

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.fershibli.megagames.R
import io.github.fershibli.megagames.core.GameVariant
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * How much turning the phone turns the water, chosen before the game like the rules of other
 * games: not at all, up to 45° to each side (90° in all), up to 90° to each side (180°), or all
 * the way round. The angles are counted from the phone held upright.
 */
enum class TiltMode(val key: String, val limit: Float) {
    NONE("tilt_none", 0f),
    LIMITED("tilt_limited", PI.toFloat() / 4),
    PARTIAL("tilt_partial", PI.toFloat() / 2),
    TOTAL("tilt_total", PI.toFloat());

    /** The pull for the phone turned by [angle] (radians from upright, positive with its right side down). */
    fun clamp(angle: Float): Float = if (this == TOTAL) angle else angle.coerceIn(-limit, limit)

    companion object {
        /** The modes as variants, the calmest first: it is the one picked the first time. */
        val VARIANTS = listOf(
            GameVariant(NONE.key, R.string.waterrings_variant_none, R.string.waterrings_variant_none_desc),
            GameVariant(LIMITED.key, R.string.waterrings_variant_limited, R.string.waterrings_variant_limited_desc),
            GameVariant(PARTIAL.key, R.string.waterrings_variant_partial, R.string.waterrings_variant_partial_desc),
            GameVariant(TOTAL.key, R.string.waterrings_variant_total, R.string.waterrings_variant_total_desc),
        )

        fun of(key: String?): TiltMode = entries.firstOrNull { it.key == key } ?: NONE
    }
}

/**
 * Turns an angle into the same angle between -π and π, so the shortest way round is taken.
 */
internal fun wrapAngle(a: Float): Float {
    var r = a % (2 * PI.toFloat())
    if (r > PI.toFloat()) r -= 2 * PI.toFloat()
    if (r < -PI.toFloat()) r += 2 * PI.toFloat()
    return r
}

/**
 * Which way the phone is turned, read from its gravity sensor: [angle] in radians from upright
 * (positive with its right side down) and [strength], how much of the pull lies in the screen's
 * plane (0 with the phone flat on a table, 1 held upright). Written by the sensor, read by the
 * game's clock; nothing is created per reading.
 */
class PhoneTilt {
    @Volatile var angle = 0f
    @Volatile var strength = 0f
}

/** Lets the screenshots and tests turn the tank without a phone: `null` reads the sensor. */
internal object WaterRingsTiltOverride {
    @Volatile var angle: Float? = null
}

/**
 * Reads the phone's turn while [active] (the tank running in a mode that uses it), and stops the
 * sensor otherwise, so it never runs in the background. Phones without a gravity sensor use the
 * accelerometer, smoothed.
 */
@Composable
fun rememberPhoneTilt(active: Boolean): PhoneTilt {
    val context = LocalContext.current
    val tilt = remember { PhoneTilt() }
    DisposableEffect(active) {
        val manager = if (active) context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager else null
        val gravity = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val sensor = gravity ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || sensor == null) {
            tilt.angle = 0f
            tilt.strength = 0f
            return@DisposableEffect onDispose { }
        }
        @Suppress("DEPRECATION")
        val rotation = (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        val smooth = gravity == null
        val listener = object : SensorEventListener {
            private var fx = 0f
            private var fy = 0f
            private var first = true

            override fun onSensorChanged(event: SensorEvent) {
                var ax = event.values[0]
                var ay = event.values[1]
                if (smooth) {
                    if (first) {
                        fx = ax
                        fy = ay
                        first = false
                    }
                    fx += (ax - fx) * 0.15f
                    fy += (ay - fy) * 0.15f
                    ax = fx
                    ay = fy
                }
                // From the sensor's axes to the screen's (the app stays upright, but some tablets
                // are wide by nature), then which way is down on the screen (y grows downwards).
                val sx: Float
                val sy: Float
                when (rotation) {
                    Surface.ROTATION_90 -> { sx = -ay; sy = ax }
                    Surface.ROTATION_180 -> { sx = -ax; sy = -ay }
                    Surface.ROTATION_270 -> { sx = ay; sy = -ax }
                    else -> { sx = ax; sy = ay }
                }
                val downX = -sx
                val downY = sy
                tilt.angle = atan2(downX, downY)
                tilt.strength = (sqrt(downX * downX + downY * downY) / SensorManager.GRAVITY_EARTH).coerceIn(0f, 1f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            manager.unregisterListener(listener)
            tilt.angle = 0f
            tilt.strength = 0f
        }
    }
    return tilt
}

/**
 * Where the pull should head now in [mode]: the phone's turn, held within the mode's limit, and
 * back towards upright as the phone lies flat (then the turn means nothing).
 */
fun tiltTarget(mode: TiltMode, angle: Float, strength: Float): Float {
    if (mode == TiltMode.NONE) return 0f
    val weight = ((strength - 0.2f) / 0.3f).coerceIn(0f, 1f)
    return mode.clamp(wrapAngle(angle)) * weight
}
