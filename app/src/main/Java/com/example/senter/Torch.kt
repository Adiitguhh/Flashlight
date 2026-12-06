package com.example.senter

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import kotlin.math.roundToInt

/** Pembungkus CameraManager untuk lampu flash. */
class Torch(context: Context) {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val cameraId: String? = runCatching {
        manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    private val maxLevel: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cameraId != null) {
        runCatching {
            manager.getCameraCharacteristics(cameraId)
                .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        }.getOrDefault(1)
    } else 1

    val hasFlash: Boolean get() = cameraId != null
    val supportsBrightness: Boolean get() = maxLevel > 1

    /** Nyalakan dengan kecerahan [percent] (0..100). 0% = gelap. */
    fun on(percent: Int) {
        val id = cameraId ?: return
        runCatching {
            if (percent <= 0) {
                manager.setTorchMode(id, false)
            } else if (supportsBrightness && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val level = (percent / 100f * maxLevel).roundToInt().coerceIn(1, maxLevel)
                manager.turnOnTorchWithStrengthLevel(id, level)
            } else {
                manager.setTorchMode(id, true)
            }
        }
    }

    fun off() {
        val id = cameraId ?: return
        runCatching { manager.setTorchMode(id, false) }
    }
}
