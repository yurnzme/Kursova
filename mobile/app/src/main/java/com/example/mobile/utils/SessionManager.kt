package com.example.mobile.utils

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    companion object {
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_DEVICE_ID = "device_id" // ID з бази даних (UUID)
        const val KEY_CLIENT_UNIQUE_ID = "client_unique_id" // Постійний ID заліза
    }

    fun saveAuthToken(token: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).apply()
    }

    fun fetchAuthToken(): String? {
        return prefs.getString(KEY_ACCESS_TOKEN, null)
    }

    fun clearSession() {
        // Ми не видаляємо KEY_CLIENT_UNIQUE_ID, щоб при перелогіні це був той самий девайс
        prefs.edit().remove(KEY_ACCESS_TOKEN).remove(KEY_DEVICE_ID).apply()
    }

    fun saveDeviceId(id: String) {
        prefs.edit().putString(KEY_DEVICE_ID, id).apply()
    }

    fun fetchDeviceId(): String? {
        return prefs.getString(KEY_DEVICE_ID, null)
    }

    // --- НОВИЙ МЕТОД ---
    fun getOrGenerateClientUniqueId(): String {
        var uniqueId = prefs.getString(KEY_CLIENT_UNIQUE_ID, null)
        if (uniqueId == null) {
            uniqueId = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_CLIENT_UNIQUE_ID, uniqueId).apply()
        }
        return uniqueId!!
    }
}