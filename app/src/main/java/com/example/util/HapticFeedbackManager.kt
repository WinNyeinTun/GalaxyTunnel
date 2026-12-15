package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticStyle {
    LIGHT_TAP,
    MEDIUM_CLICK,
    HEAVY_ACTION,
}

class HapticFeedbackManager(private val context: Context) {

    @Suppress("DEPRECATION")
    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Suppress("DEPRECATION")
    fun perform(enabled: Boolean, style: HapticStyle = HapticStyle.LIGHT_TAP) {
        if (!enabled) return
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effect = when (style) {
                    HapticStyle.LIGHT_TAP -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    HapticStyle.MEDIUM_CLICK -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    HapticStyle.HEAVY_ACTION -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                }
                vibrator.vibrate(effect)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (durationMs, amplitude) = when (style) {
                    HapticStyle.LIGHT_TAP -> 14L to 75
                    HapticStyle.MEDIUM_CLICK -> 24L to 135
                    HapticStyle.HEAVY_ACTION -> 42L to 210
                }
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                val durationMs = when (style) {
                    HapticStyle.LIGHT_TAP -> 14L
                    HapticStyle.MEDIUM_CLICK -> 24L
                    HapticStyle.HEAVY_ACTION -> 42L
                }
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
