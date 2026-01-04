package com.example.mobile.data

data class LogCreate(
    val voltage: Int,        // mV (Integer для бекенду)
    val level: Int,          // %
    val temperature: Int,    // 0.1 C
    val current_now: Int,    // µA
    val power: Float,        // Watts
    val status: String,
    val health: String,
    val plugged: String
)