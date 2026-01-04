package com.example.mobile.data

data class StatsResponse(
    val min_voltage: Int,
    val max_voltage: Int,
    val avg_voltage: Float,
    val avg_temperature: Float,
    val total_anomalies: Int
)