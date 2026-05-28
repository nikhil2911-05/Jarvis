package com.example.data.database

import androidx.room.*
import com.example.data.models.SmartDevice
import com.example.data.models.ChatMessage
import com.example.data.models.CommandLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartDeviceDao {
    @Query("SELECT * FROM smart_devices")
    fun getAllDevicesFlow(): Flow<List<SmartDevice>>

    @Query("SELECT * FROM smart_devices")
    suspend fun getAllDevicesList(): List<SmartDevice>

    @Query("SELECT * FROM smart_devices WHERE id = :id")
    suspend fun getDeviceById(id: String): SmartDevice?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevices(devices: List<SmartDevice>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: SmartDevice)

    @Update
    suspend fun updateDevice(device: SmartDevice)

    @Query("DELETE FROM smart_devices WHERE id = :id")
    suspend fun deleteDevice(id: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessagesFlow(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearHistory()

    @Query("DELETE FROM chat_messages WHERE isPending = 1")
    suspend fun deletePendingMessages()
}

@Dao
interface CommandLogDao {
    @Query("SELECT * FROM command_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<CommandLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CommandLog)
}
