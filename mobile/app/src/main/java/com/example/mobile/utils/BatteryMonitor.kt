package com.example.mobile.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

data class BatteryState(
    val voltage: Int = 0,        // mV
    val temperature: Float = 0f, // °C (float для зручності UI)
    val temperatureRaw: Int = 0, // 0.1°C (для бекенду)
    val level: Int = 0,
    val currentNow: Int = 0,     // µA
    val power: Float = 0f,       // W
    val status: String = "Unknown",
    val health: String = "Unknown",
    val plugged: String = "Unknown",
    val isCharging: Boolean = false
)

class BatteryMonitor(private val context: Context) {

    private val _batteryState = MutableStateFlow(BatteryState())
    val batteryState: StateFlow<BatteryState> = _batteryState

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            intent?.let { updateBatteryData(it) }
        }
    }

    private fun updateBatteryData(intent: Intent) {
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) // 0.1°C
        val temperature = tempRaw / 10f

        val statusRaw = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val healthRaw = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)
        val pluggedRaw = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

        val currentMicroAmps = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

        val powerWatts = (voltageMv / 1000f) * (abs(currentMicroAmps) / 1_000_000f)

        _batteryState.value = BatteryState(
            voltage = voltageMv,
            temperature = temperature,
            temperatureRaw = tempRaw,
            level = level,
            currentNow = currentMicroAmps,
            power = powerWatts,
            status = getStatusString(statusRaw),
            health = getHealthString(healthRaw),
            plugged = getPluggedString(pluggedRaw),
            isCharging = statusRaw == BatteryManager.BATTERY_STATUS_CHARGING || statusRaw == BatteryManager.BATTERY_STATUS_FULL
        )
    }

    private fun getStatusString(status: Int): String {
        return when(status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }
    }

    private fun getHealthString(health: Int): String {
        return when(health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
    }

    private fun getPluggedString(plugged: Int): String {
        return when(plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            0 -> "On Battery"
            else -> "Unknown"
        }
    }

    fun startMonitoring() {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(batteryReceiver, filter)
    }

    fun stopMonitoring() {
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}