package com.example.mobile.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.mobile.R
import com.example.mobile.data.LogCreate
import com.example.mobile.data.RetrofitClient
import com.example.mobile.utils.BatteryMonitor
import com.example.mobile.utils.SessionManager
import kotlinx.coroutines.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BatteryService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var sessionManager: SessionManager

    companion object {
        const val CHANNEL_ID = "VoltGuardianMonitor"
        const val ALERT_CHANNEL_ID = "VoltGuardianAlerts"
    }

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(this)
        batteryMonitor = BatteryMonitor(this)
        batteryMonitor.startMonitoring()

        // ВИПРАВЛЕННЯ: Додано перевірку версії Android
        // Канали сповіщень потрібні лише для Android 8.0 (Oreo) і новіше
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannels()
        }

        startForegroundService()
        startMonitoringLoop()
    }

    // Цей метод викликається тільки якщо версія Android >= O (API 26)
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        // 1. Тихий канал для постійного сповіщення
        val serviceChannel = NotificationChannel(
            CHANNEL_ID, "Monitoring Service", NotificationManager.IMPORTANCE_LOW
        )

        // 2. Гучний канал для АНОМАЛІЙ (Система захисту)
        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID, "Critical Alerts", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            enableVibration(true)
            description = "Alerts for Overheating and Overvoltage"
        }

        manager.createNotificationChannel(serviceChannel)
        manager.createNotificationChannel(alertChannel)
    }

    private fun startForegroundService() {
        // Для старих версій Android (до 8.0) канали не потрібні, тому builder працює без них,
        // але ми передаємо CHANNEL_ID для сумісності з новими.
        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("VoltGuardian Active")
            .setContentText("Protecting your battery in background")
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        startForeground(1, notificationBuilder.build())
    }

    private fun startMonitoringLoop() {
        serviceScope.launch {
            while (isActive) {
                val state = batteryMonitor.batteryState.value

                // 1. Відправка на сервер (якщо дані валідні)
                if (state.voltage > 0) {
                    sendDataToBackend(state)
                }

                // 2. Локальна Система Захисту (Local Protection)
                checkLocalAnomalies(state)

                delay(10000) // Кожні 10 секунд
            }
        }
    }

    private fun checkLocalAnomalies(state: com.example.mobile.utils.BatteryState) {
        val manager = getSystemService(NotificationManager::class.java)

        // Поріг: 45°C
        if (state.temperature >= 45.0) {
            val alert = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
                .setContentTitle("🔥 CRITICAL OVERHEAT")
                .setContentText("Battery reached ${state.temperature}°C! Unplug immediately!")
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .build()
            manager.notify(101, alert)
        }

        // Поріг: 4.5V (4500 mV)
        if (state.voltage > 4500) {
            val alert = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
                .setContentTitle("⚡ DANGEROUS VOLTAGE")
                .setContentText("Voltage spike detected (${state.voltage}mV)!")
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            manager.notify(102, alert)
        }
    }

    private fun sendDataToBackend(state: com.example.mobile.utils.BatteryState) {
        val deviceId = sessionManager.fetchDeviceId() ?: return

        val log = LogCreate(
            voltage = state.voltage,
            level = state.level,
            temperature = state.temperatureRaw,
            current_now = state.currentNow,
            power = state.power,
            status = state.status,
            health = state.health,
            plugged = state.plugged
        )

        RetrofitClient(this).api.createLog(deviceId, log).enqueue(object : Callback<LogCreate> {
            override fun onResponse(call: Call<LogCreate>, response: Response<LogCreate>) {}
            override fun onFailure(call: Call<LogCreate>, t: Throwable) {}
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        batteryMonitor.stopMonitoring()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}