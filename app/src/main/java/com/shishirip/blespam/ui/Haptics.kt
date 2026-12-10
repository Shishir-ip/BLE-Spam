package com.shishirip.blespam.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Central place for the tactile feedback used across the app.
 *
 * Every effect is short and deliberately low in amplitude, so repeated use
 * stays comfortable and a toggle never lands as a hard buzz.
 */
class Haptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var enabled: Boolean = true

    /** Barely there, used while stepping through values. */
    fun tick() = pulse(milliseconds = 8L, amplitude = 60)

    /** Default feedback for pressing a control. */
    fun tap() = pulse(milliseconds = 11L, amplitude = 90)

    /** Switching something on or off, a touch stronger when it turns on. */
    fun toggle(on: Boolean) = if (on) pulse(16L, 140) else pulse(12L, 100)

    /** Two soft pulses, used when something finishes successfully. */
    fun confirm() = pattern(
        longArrayOf(0, 14, 70, 18),
        intArrayOf(0, 120, 0, 160)
    )

    /** Something could not be done, for example a missing permission. */
    fun blocked() = pattern(
        longArrayOf(0, 20, 70, 20),
        intArrayOf(0, 170, 0, 170)
    )

    private fun pulse(milliseconds: Long, amplitude: Int) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        runCatching { device.vibrate(VibrationEffect.createOneShot(milliseconds, amplitude)) }
    }

    private fun pattern(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        runCatching { device.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1)) }
    }
}
