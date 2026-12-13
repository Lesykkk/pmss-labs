package com.example.drivingstyleanalyzer.integrations.actuators

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.VibrationEffect
import android.os.VibratorManager
import android.util.Log
import com.example.drivingstyleanalyzer.models.ActuatorResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SmartActuator @Inject constructor(@ApplicationContext context: Context) : ActuatorDevice {
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    private val hasFlash = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    override fun toggleFlashlight(enabled: Boolean): ActuatorResult {
        val camera = cameraManager
        if (!hasFlash || camera == null) return ActuatorResult.SIMULATED

        return try {
            val flashCamera = camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ActuatorResult.SIMULATED
            camera.setTorchMode(flashCamera, enabled)
            ActuatorResult.APPLIED
        } catch (error: CameraAccessException) {
            torchError(error)
        } catch (error: IllegalArgumentException) {
            torchError(error)
        } catch (error: SecurityException) {
            torchError(error)
        }
    }

    override fun triggerAlarm(): ActuatorResult {
        val device = vibrator ?: return ActuatorResult.SIMULATED
        if (!device.hasVibrator()) return ActuatorResult.SIMULATED
        return try {
            device.vibrate(VibrationEffect.createOneShot(350L, VibrationEffect.DEFAULT_AMPLITUDE))
            ActuatorResult.APPLIED
        } catch (error: SecurityException) {
            Log.w(TAG, "Could not request vibration", error)
            ActuatorResult.FAILED
        }
    }

    private fun torchError(error: Exception): ActuatorResult {
        Log.w(TAG, "Could not set torch mode", error)
        return ActuatorResult.FAILED
    }

    private companion object {
        const val TAG = "SmartActuator"
    }
}
