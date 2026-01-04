package com.example.mobile.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.data.RetrofitClient
import com.example.mobile.data.StatsResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun AnalyticsScreen(deviceId: String) {
    val context = LocalContext.current
    val api = remember { RetrofitClient(context).api }
    var stats by remember { mutableStateOf<StatsResponse?>(null) }

    LaunchedEffect(deviceId) {
        api.getDeviceStats(deviceId).enqueue(object : Callback<StatsResponse> {
            override fun onResponse(call: Call<StatsResponse>, response: Response<StatsResponse>) {
                if (response.isSuccessful) stats = response.body()
            }
            override fun onFailure(call: Call<StatsResponse>, t: Throwable) {}
        })
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("Аналітика (7 днів)", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        stats?.let { s ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalyticsCard("Avg Voltage", "${s.avg_voltage.toInt()} mV", Modifier.weight(1f))
                AnalyticsCard("Avg Temp", "${s.avg_temperature} °C", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalyticsCard("Max Surge", "${s.max_voltage} mV", Modifier.weight(1f), isBad = s.max_voltage > 4500)
                AnalyticsCard("Anomalies", "${s.total_anomalies}", Modifier.weight(1f), isBad = s.total_anomalies > 0)
            }
        } ?: CircularProgressIndicator()
    }
}

@Composable
fun AnalyticsCard(title: String, value: String, modifier: Modifier, isBad: Boolean = false) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (isBad) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}