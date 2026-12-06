package com.example.senter

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Kecepatan kedip. periodMs = lama menyala = lama mati. */
enum class BlinkMode(val label: String, val periodMs: Long) {
    OFF("Mati", 0),
    SLOW("Pelan", 1000),
    MEDIUM("Sedang", 500),
    FAST("Cepat", 250),
    VERY_FAST("Sangat cepat", 100),
}

data class FlashState(
    val isOn: Boolean = false,
    val brightness: Int = 100, // 0..100
    val blink: BlinkMode = BlinkMode.OFF,
)

/** Satu-satunya sumber state; dipakai bersama oleh UI, Tile, dan Service. */
object FlashlightStore {
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(FlashState())
    val state: StateFlow<FlashState> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("flashlight", Context.MODE_PRIVATE)
        prefs = p
        _state.update {
            it.copy(
                brightness = p.getInt("brightness", 100).coerceIn(0, 100),
                blink = BlinkMode.entries.getOrElse(p.getInt("blink", 0)) { BlinkMode.OFF },
            )
        }
    }

    fun setOn(on: Boolean) = _state.update { it.copy(isOn = on) }

    fun setBrightness(value: Int) {
        val v = value.coerceIn(0, 100)
        _state.update { it.copy(brightness = v) }
        prefs?.edit()?.putInt("brightness", v)?.apply()
    }

    fun setBlink(mode: BlinkMode) {
        _state.update { it.copy(blink = mode) }
        prefs?.edit()?.putInt("blink", mode.ordinal)?.apply()
    }
}

object FlashlightController {
    fun setOn(context: Context, on: Boolean) {
        FlashlightStore.init(context)
        FlashlightStore.setOn(on)
        if (on) {
            ContextCompat.startForegroundService(
                context.applicationContext,
                Intent(context.applicationContext, FlashlightService::class.java),
            )
        }
        // Saat off, service melihat state dan berhenti sendiri.
    }

    fun toggle(context: Context) {
        FlashlightStore.init(context)
        setOn(context, !FlashlightStore.state.value.isOn)
    }
}
