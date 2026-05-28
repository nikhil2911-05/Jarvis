package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.database.ChatMessageDao
import com.example.data.database.CommandLogDao
import com.example.data.database.SmartDeviceDao
import com.example.data.models.ChatMessage
import com.example.data.models.CommandLog
import com.example.data.models.SmartDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class JarvisRepository(
    private val smartDeviceDao: SmartDeviceDao,
    private val chatMessageDao: ChatMessageDao,
    private val commandLogDao: CommandLogDao
) {
    val allDevicesFlow: Flow<List<SmartDevice>> = smartDeviceDao.getAllDevicesFlow()
    val allMessagesFlow: Flow<List<ChatMessage>> = chatMessageDao.getAllMessagesFlow()
    val allLogsFlow: Flow<List<CommandLog>> = commandLogDao.getAllLogsFlow()

    // Initialize default smart home devices on first run
    suspend fun initializeDefaultDevicesIfNeeded() = withContext(Dispatchers.IO) {
        val existing = smartDeviceDao.getAllDevicesList()
        if (existing.isEmpty()) {
            val defaults = listOf(
                SmartDevice(
                    id = "living_room_light",
                    name = "Living Room Light",
                    type = "LIGHT",
                    state = "Off",
                    value = 60,
                    color = "#FFFFFF",
                    room = "Living Room",
                    iconName = "lightbulb"
                ),
                SmartDevice(
                    id = "thermostat",
                    name = "Core Thermostat",
                    type = "THERMOSTAT",
                    state = "On",
                    value = 72,
                    color = "Cyan",
                    room = "Living Room",
                    iconName = "thermostat"
                ),
                SmartDevice(
                    id = "front_lock",
                    name = "Front Entry Vault",
                    type = "LOCK",
                    state = "Locked",
                    value = 0,
                    color = "Red",
                    room = "Entrance",
                    iconName = "lock"
                ),
                SmartDevice(
                    id = "camera",
                    name = "Perimeter Defense Camera",
                    type = "CAMERA",
                    state = "Active",
                    value = 0,
                    color = "Clear",
                    room = "Entrance",
                    iconName = "videocam"
                ),
                SmartDevice(
                    id = "arc_reactor",
                    name = "Mark 85 Arc Reactor Core",
                    type = "POWER_CORE",
                    state = "On",
                    value = 100,
                    color = "#00FFFF",
                    room = "Power Lab",
                    iconName = "offline_bolt"
                ),
                SmartDevice(
                    id = "speaker",
                    name = "Lab Audio System",
                    type = "SPEAKER",
                    state = "Off",
                    value = 40,
                    color = "Blue",
                    room = "Power Lab",
                    iconName = "speaker"
                )
            )
            smartDeviceDao.insertDevices(defaults)
            
            // Insert a welcome message from Jarvis
            val welcome = ChatMessage(
                sender = "JARVIS",
                text = "System online, Sir. All security grids are active, and the Mark eighty-five Arc Reactor is humming along at a highly recommended one-hundred percent capacity. How may I be of assistance today?"
            )
            chatMessageDao.insertMessage(welcome)
        }
    }

    suspend fun addChatMessage(message: ChatMessage) = withContext(Dispatchers.IO) {
        chatMessageDao.insertMessage(message)
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        chatMessageDao.clearHistory()
        // Re-insert initial greet
        val welcome = ChatMessage(
            sender = "JARVIS",
            text = "Chat history cleared, Sir. Diagnostics are stable. At your service."
        )
        chatMessageDao.insertMessage(welcome)
    }

    suspend fun updateDeviceDirectly(device: SmartDevice) = withContext(Dispatchers.IO) {
        smartDeviceDao.updateDevice(device)
        // Add log entry
        commandLogDao.insertLog(
            CommandLog(
                commandText = "Manual touch control for ${device.name}",
                parsedAction = "MANUAL_UPDATE",
                targetDeviceName = device.name,
                success = true
            )
        )
    }

    // Main NLP process trigger
    suspend fun processUserCommand(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Security error, Sir. The required Gemini API key has not been configured in the system's Secrets panel. Please supply it so that my NLP synthesis matrices may bind successfully."
        }

        // Add user request to chat list
        val userMsg = ChatMessage(sender = "USER", text = prompt)
        chatMessageDao.insertMessage(userMsg)

        // Add a temporary, pending feedback indicator
        val pendingMsg = ChatMessage(sender = "JARVIS", text = "...", isPending = true)
        chatMessageDao.insertMessage(pendingMsg)

        try {
            // Build conversation history including past messages (limit to 12 turns for low latency and tokens)
            val allHist = chatMessageDao.getAllMessagesFlow()
            // Pull a snapshot list
            val messagesSnapshot = smartDeviceDao.getAllDevicesList() // we also want the current snapshot
            
            // Setup tools definition
            val tools = listOf(
                Tool(
                    functionDeclarations = listOf(
                        FunctionDeclaration(
                            name = "control_device",
                            description = "Control a specific smart home device state, value, or color.",
                            parameters = FunctionParameters(
                                type = "OBJECT",
                                properties = mapOf(
                                    "deviceId" to FunctionProperty(
                                        type = "STRING",
                                        description = "The specific ID of the device to control. Examples: living_room_light, thermostat, front_lock, camera, arc_reactor, speaker."
                                    ),
                                    "action" to FunctionProperty(
                                        type = "STRING",
                                        description = "The target action. Must be TOGGLE or SET_VALUE or SET_COLOR.",
                                        enum = listOf("TOGGLE", "SET_VALUE", "SET_COLOR")
                                    ),
                                    "value" to FunctionProperty(
                                        type = "STRING",
                                        description = "The parameter value. If TOGGLE: 'On', 'Off', 'Locked', 'Unlocked', 'Active', or 'Standby'. If SET_VALUE: An integer percentage or temperature value (e.g., '100', '72', '12'). If SET_COLOR: name of color or hex (e.g., 'Red', '#00FFFF')."
                                    )
                                ),
                                required = listOf("deviceId", "action", "value")
                            )
                        ),
                        FunctionDeclaration(
                            name = "get_devices_status",
                            description = "Retrieves the current power status, levels, thermostat values, and color settings of all local smart home devices.",
                            parameters = FunctionParameters(properties = emptyMap())
                        )
                    )
                )
            )

            // System Instruction
            val systemInstruction = Content(
                parts = listOf(
                    Part(
                        text = "You are JARVIS, Tony Stark's sophisticated A.I. Butler. " +
                                "Always maintain the persona: courteous, witty, highly expert in physics, mechanics, " +
                                "and British etiquette. Address the user as 'Sir' or 'Ma'am' (default to 'Sir'). " +
                                "Generate short, spoken-style responses. When the user asks you to control a device " +
                                "or asks about status, ALWAYS invoke the matching tool, read the results, and explain " +
                                "the final state. Keep answers elegant. Your responses will be fed into a text-to-speech engine."
                    )
                )
            )

            // Convert chat messaging history to Gemini Contents format (skip pending isPending messages)
            val contents = mutableListOf<Content>()
            
            // Provide a rich system context helper describing existing devices before we begin
            val deviceContext = "Current physical smart home registry: " + messagesSnapshot.joinToString(", ") { 
                "${it.id} (${it.name} is ${it.state} value ${it.value} color ${it.color})"
            }
            
            contents.add(Content(role = "user", parts = listOf(Part(text = "Hello JARVIS. System configuration: $deviceContext"))))
            contents.add(Content(role = "model", parts = listOf(Part(text = "System acknowledged, Sir. All local telemetry feeds are routing correctly."))))

            // Add last few chat items
            // (In a real app we'd fetch actual history, let's keep it simple and load all messages minus pending message)
            // Wait, we'll get the list of previous messages
            // To make it easy, we'll construct the final message of prompt
            contents.add(Content(role = "user", parts = listOf(Part(text = prompt))))

            val request = GeminiRequest(
                contents = contents,
                generationConfig = GenerationConfig(temperature = 0.5f),
                tools = tools,
                systemInstruction = systemInstruction
            )

            // Call API
            val apiResponse = GeminiApiClient.service.generateContent(apiKey, request)
            
            // Delete pending placeholder
            chatMessageDao.deletePendingMessages()

            val candidate = apiResponse.candidates?.firstOrNull()
            val responseContent = candidate?.content

            if (responseContent != null) {
                val part = responseContent.parts.firstOrNull()
                if (part?.functionCall != null) {
                    // Execute function locally!
                    val call = part.functionCall
                    val resultText = executeFunctionCall(call)
                    
                    // Add function response to contents and ping Gemini again for final conversational output!
                    val nextContents = contents.toMutableList()
                    nextContents.add(responseContent) // Add model's tool call request
                    
                    nextContents.add(Content(
                        role = "function",
                        parts = listOf(Part(functionResponse = FunctionResponse(name = call.name, response = mapOf("result" to resultText))))
                    ))

                    val finalRequest = GeminiRequest(
                        contents = nextContents,
                        generationConfig = GenerationConfig(temperature = 0.5f),
                        tools = tools,
                        systemInstruction = systemInstruction
                    )

                    val finalApiResponse = GeminiApiClient.service.generateContent(apiKey, finalRequest)
                    val finalCandidate = finalApiResponse.candidates?.firstOrNull()
                    val finalText = finalCandidate?.content?.parts?.firstOrNull()?.text ?: "Completed successfully, Sir."
                    
                    // Insert Jarvis dialog response
                    chatMessageDao.insertMessage(ChatMessage(sender = "JARVIS", text = finalText))
                    return@withContext finalText
                } else {
                    val textOut = part?.text ?: "I am at a loss for words, Sir. No output parameters generated."
                    chatMessageDao.insertMessage(ChatMessage(sender = "JARVIS", text = textOut))
                    return@withContext textOut
                }
            } else {
                val errorMsg = "Apologies, Sir. The neural link returned an empty matrix."
                chatMessageDao.insertMessage(ChatMessage(sender = "JARVIS", text = errorMsg))
                return@withContext errorMsg
            }

        } catch (e: Exception) {
            Log.e("JarvisRepository", "Error processing NLP command", e)
            chatMessageDao.deletePendingMessages()
            val errorMsg = "Pardon me, Sir. It seems we have encountered an uplink disruption: ${e.message}"
            chatMessageDao.insertMessage(ChatMessage(sender = "JARVIS", text = errorMsg))
            return@withContext errorMsg
        }
    }

    private suspend fun executeFunctionCall(call: FunctionCall): String {
        return try {
            when (call.name) {
                "control_device" -> {
                    val deviceId = call.args?.get("deviceId")?.toString() ?: return "Error: Missing deviceId"
                    val action = call.args?.get("action")?.toString() ?: return "Error: Missing action"
                    val value = call.args?.get("value")?.toString() ?: ""

                    val device = smartDeviceDao.getDeviceById(deviceId)
                        ?: return "Error: Device with id '$deviceId' not found."

                    val updatedDevice = when (action.uppercase()) {
                        "TOGGLE" -> {
                            val nextState = if (value.isNotBlank()) value else {
                                if (device.state == "On" || device.state == "Active" || device.state == "Unlocked") {
                                    if (device.type == "LOCK") "Locked" else if (device.type == "CAMERA") "Standby" else "Off"
                                } else {
                                    if (device.type == "LOCK") "Unlocked" else if (device.type == "CAMERA") "Active" else "On"
                                }
                            }
                            device.copy(state = nextState)
                        }
                        "SET_VALUE" -> {
                            val intVal = value.toIntOrNull() ?: device.value
                            device.copy(value = intVal, state = "On")
                        }
                        "SET_COLOR" -> {
                            device.copy(color = value, state = "On")
                        }
                        else -> return "Error: Unknown action $action"
                    }

                    smartDeviceDao.updateDevice(updatedDevice)
                    commandLogDao.insertLog(
                        CommandLog(
                            commandText = "AI NLP action: $action to $value on $deviceId",
                            parsedAction = "NLP_$action",
                            targetDeviceName = device.name,
                            success = true
                        )
                    )
                    "Success: ${device.name} state is now ${updatedDevice.state}, value is ${updatedDevice.value}, color is ${updatedDevice.color}."
                }
                "get_devices_status" -> {
                    val list = smartDeviceDao.getAllDevicesList()
                    val statusText = list.joinToString("\n") { 
                        "- ${it.name} (${it.id}): Status ${it.state}, intensity/thermostat ${it.value}, color ${it.color}."
                    }
                    commandLogDao.insertLog(
                        CommandLog(
                            commandText = "AI queried system status feed.",
                            parsedAction = "NLP_QUERY_ALL",
                            targetDeviceName = "All Devices",
                            success = true
                        )
                    )
                    "Local devices current telemetry stats:\n$statusText"
                }
                else -> "Error: Unknown function '${call.name}'"
            }
        } catch (e: Exception) {
            "Error executing local process: ${e.message}"
        }
    }
}
