package com.example.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile.data.DeviceResponse
import com.example.mobile.data.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun DeviceListScreen(onDeviceSelected: (String) -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient(context).api }
    var devices by remember { mutableStateOf<List<DeviceResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        api.getMyDevices().enqueue(object : Callback<List<DeviceResponse>> {
            override fun onResponse(call: Call<List<DeviceResponse>>, response: Response<List<DeviceResponse>>) {
                if (response.isSuccessful) {
                    devices = response.body() ?: emptyList()
                }
                isLoading = false
            }
            override fun onFailure(call: Call<List<DeviceResponse>>, t: Throwable) {
                isLoading = false
            }
        })
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Мої пристрої", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(devices) { device ->
                    DeviceCard(device, onClick = { onDeviceSelected(device.id) })
                }
            }
        }
    }
}

@Composable
fun DeviceCard(device: DeviceResponse, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(device.device_name, fontWeight = FontWeight.Bold)
                Text(device.model, style = MaterialTheme.typography.bodySmall)
                Text(
                    if (device.is_active) "🟢 Active" else "🔴 Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (device.is_active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}