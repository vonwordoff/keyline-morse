package com.keyline.morse.audio

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Coordinates optional haptic pulses and rear camera flashlight (torch) keying.
 * Gracefully degrades on devices without vibration hardware or flash.
 */
class FeedbackEngine(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val cameraManager: CameraManager? =
        runCatching { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }.getOrNull()

    private val torchCameraId: String? = runCatching {
        cameraManager?.cameraIdList?.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    val hasTorch: Boolean
        get() = torchCameraId != null

    @Volatile
    private var torchIsOn = false

    fun pulseHaptic(durationMs: Long = 22L, amplitude: Int = 110) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs.coerceIn(10L, 400L),
                        amplitude.coerceIn(1, 255)
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs.coerceIn(10L, 400L))
            }
        }
    }

    fun clickHaptic(correct: Boolean) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (correct) {
                    vib.vibrate(VibrationEffect.createOneShot(24L, 140))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 45, 50, 45), intArrayOf(0, 180, 0, 140), -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(if (correct) 24L else 90L)
            }
        }
    }

    fun setTorch(on: Boolean) {
        val id = torchCameraId ?: return
        val cm = cameraManager ?: return
        if (torchIsOn == on) return
        torchIsOn = on
        runCatching {
            cm.setTorchMode(id, on)
        }
    }

    fun release() {
        setTorch(false)
    }
}
