package com.example.mobile.data

data class DeviceCreate(
    val device_name: String,
    val manufacturer: String,
    val model: String,
    val android_version: String,
    val device_unique_id: String
)

data class DeviceResponse(
    val id: String,
    val device_name: String,
    val model: String,
    val is_active: Boolean
)