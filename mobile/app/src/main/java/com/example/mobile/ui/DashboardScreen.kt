package com.example.mobile.ui

import android.content.Intent
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.data.DeviceCreate
import com.example.mobile.data.DeviceResponse
import com.example.mobile.data.RetrofitClient
import com.example.mobile.service.BatteryService
import com.example.mobile.utils.BatteryMonitor
import com.example.mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val api = remember { RetrofitClient(context).api }

    val batteryMonitor = remember { BatteryMonitor(context) }
    val state by batteryMonitor.batteryState.collectAsState()

    LaunchedEffect(Unit) {
        batteryMonitor.startMonitoring()
        val intent = Intent(context, BatteryService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    LaunchedEffect(Unit) {
        if (sessionManager.fetchDeviceId() == null) {
            registerDevice(api, sessionManager)
        }
    }

    val isCritical = state.voltage > 4500 || state.temperature >= 45.0
    val mainColor by animateColorAsState(if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, label = "color")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("VoltGuardian", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = {
                        sessionManager.clearSession()
                        context.stopService(Intent(context, BatteryService::class.java))
                        onLogout()
                    }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(mainColor.copy(alpha = 0.2f), mainColor.copy(alpha = 0.05f))
                        )
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.voltage / 1000f}",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "VOLTS",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = mainColor,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if(isCritical) "WARNING" else "NORMAL",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    title = "Charge",
                    value = "${state.level}%",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Temp",
                    value = "${state.temperature}°C",
                    isWarning = state.temperature > 40,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    title = "Current",
                    value = "${state.currentNow / 1000} mA",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Power",
                    value = String.format("%.2f W", state.power),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Детальна інформація
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Device Status", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow("Health", state.health)
                    DetailRow("Plugged", state.plugged)
                    DetailRow("Status", state.status)
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if(isWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if(isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

private fun registerDevice(api: com.example.mobile.data.ApiService, sessionManager: SessionManager) {
    val uniqueId = sessionManager.getOrGenerateClientUniqueId()

    val newDevice = DeviceCreate(
        device_name = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
        manufacturer = android.os.Build.MANUFACTURER,
        model = android.os.Build.MODEL,
        android_version = android.os.Build.VERSION.RELEASE,
        device_unique_id = uniqueId
    )

    api.createDevice(newDevice).enqueue(object : Callback<DeviceResponse> {
        override fun onResponse(call: Call<DeviceResponse>, r: Response<DeviceResponse>) {
            if (r.isSuccessful) {
                r.body()?.id?.let { sessionManager.saveDeviceId(it) }
            }
        }
        override fun onFailure(call: Call<DeviceResponse>, t: Throwable) {}
    })
}