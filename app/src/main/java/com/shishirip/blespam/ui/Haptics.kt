package com.shishirip.blespam.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Central place for the tactile feedback used across the app. */
class Haptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var enabled: Boolean = true

    /** Barely there, used while stepping through values. */
    fun tick() = play(VibrationEffect.EFFECT_TICK, 8L, 70)

    /** Default feedback for pressing a control. */
    fun tap() = play(VibrationEffect.EFFECT_CLICK, 14L, 140)

    /** Switching a mode on or off. */
    fun heavy() = play(VibrationEffect.EFFECT_HEAVY_CLICK, 26L, 255)

    /** Two quick pulses, used when something finishes successfully. */
    fun confirm() {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(
            longArrayOf(0, 16, 70, 24),
            intArrayOf(0, 120, 0, 210),
            -1
        )
        runCatching { device.vibrate(effect) }
    }

    private fun play(predefined: Int, fallbackMs: Long, amplitude: Int) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(predefined)
        } else {
            VibrationEffect.createOneShot(fallbackMs, amplitude)
        }
        runCatching { device.vibrate(effect) }
    }
}
