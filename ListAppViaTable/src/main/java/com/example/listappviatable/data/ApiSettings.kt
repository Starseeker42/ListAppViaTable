package com.example.listappviatable.data

import android.content.Context
import androidx.core.content.edit

class ApiSettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("api_Settings", Context.MODE_PRIVATE)

    val ip: String
        get() = preferences.getString("ip", "192.168.2.128") ?: "192.168.2.128"

    val port: Int
        get() = preferences.getInt("port", 5010)

    fun save(ip: String, port: Int) {
        preferences.edit {
            putString("ip", ip.trim())
                .putInt("port", port)
        }
    }

    fun baseUrl(): String = "http://$ip:$port"
}