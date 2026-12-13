package com.example.game.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.model.HapticCue

/**
 * Distinct tactile haptic language using Android VibrationEffect:
 * - Light Tick          : Card snaps into Wok slot
 * - Crisp Thud          : Bowl lands on a booth
 * - Double-Pulse Rumble : Booth enters Critical Tension
 * - Heavy Buzz          : Bar Brawl erupts
 */
class HapticEngine(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun trigger(cue: HapticCue, enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (cue) {
                    HapticCue.LIGHT_TICK ->
                        VibrationEffect.createOneShot(16L, 80)
                    HapticCue.CRISP_THUD ->
                        VibrationEffect.createOneShot(36L, 175)
                    HapticCue.DOUBLE_PULSE_RUMBLE ->
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 45L, 55L, 65L),
                            intArrayOf(0, 170, 0, 215),
                            -1
                        )
                    HapticCue.HEAVY_BUZZ ->
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 110L, 35L, 175L),
                            intArrayOf(0, 255, 0, 255),
                            -1
                        )
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val duration = when (cue) {
                    HapticCue.LIGHT_TICK -> 16L
                    HapticCue.CRISP_THUD -> 36L
                    HapticCue.DOUBLE_PULSE_RUMBLE -> 95L
                    HapticCue.HEAVY_BUZZ -> 220L
                }
                @Suppress("DEPRECATION")
                v.vibrate(duration)
            }
        }
    }
}
