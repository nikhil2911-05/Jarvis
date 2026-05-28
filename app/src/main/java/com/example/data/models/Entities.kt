package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "smart_devices")
data class SmartDevice(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // LIGHT, THERMOSTAT, LOCK, POWER_CORE, CAMERA, SPEAKER
    val state: String, // On, Off, Locked, Unlocked, Active, Standby
    val value: Int, // 0 to 100 for brightness/volume, temp degrees for thermostats, etc.
    val color: String, // hex string or clear display name
    val room: String,
    val iconName: String
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // USER, JARVIS, SYSTEM
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPending: Boolean = false
)

@Entity(tableName = "command_logs")
data class CommandLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val commandText: String,
    val parsedAction: String,
    val targetDeviceName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val success: Boolean
)
