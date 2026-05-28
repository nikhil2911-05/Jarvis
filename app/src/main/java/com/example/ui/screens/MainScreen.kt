package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.ChatMessage
import com.example.data.models.SmartDevice
import com.example.ui.components.ArcReactorHud
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.viewmodel.JarvisViewModel

// Theme colors specifically for JARVIS's holograms
val JarvisNavyBackground = Color(0xFF050A0F)
val JarvisDeepBlueCard = Color(0xFF0A161F)
val JarvisCyanAccent = Color(0xFF52EEFF)
val JarvisNeonRed = Color(0xFFFF3B30)
val JarvisGlowGreen = Color(0xFF00FF00)
val JarvisText = Color(0xFFA5F3FC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisMainScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val speechText by viewModel.speechText.collectAsStateWithLifecycle()
    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    var micPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionGranted = granted
        if (granted) {
            viewModel.toggleListening()
        }
    }

    // Quick Voice NLP Simulation Chips
    val voiceCommandPresets = listOf(
        "Is the Arc Reactor stable?",
        "Toggle living room lights",
        "Set thermostat to 75",
        "Lock down the estate",
        "System wide diagnosis",
        "Audio mode active",
    )

    // Primary Layout Container
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(JarvisNavyBackground, Color(0xFF020408)),
                    startY = 0f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 1. Sleek Futuristic Header Zone
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "SYSTEM STATUS",
                        color = JarvisCyanAccent.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "JARVIS ",
                            color = JarvisText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (devices.any { it.state == "On" || it.state == "Active" }) "ONLINE" else "STANDBY",
                            color = if (devices.any { it.state == "On" || it.state == "Active" }) JarvisGlowGreen else JarvisNeonRed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }

                    Text(
                        text = systemStatus,
                        color = JarvisCyanAccent.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Volume Voice Output toggle
                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = JarvisDeepBlueCard.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = JarvisCyanAccent.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("mute_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.Close else Icons.Default.Notifications,
                        contentDescription = "Voice Speech Output Toggle",
                        tint = if (isMuted) JarvisNeonRed else JarvisCyanAccent
                    )
                }
            }

            // Outer scroll container wrapper for smaller mobile displays
            // Contains HUD and Devices Dashboard
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 2. High-Tech Arc Reactor HUD Zone
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Background diagnostic telemetry readouts (sci-fi visualizer style)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left details
                            Column(horizontalAlignment = Alignment.Start) {
                                TechTelemetryLabel(title = "GRID_LOCK", value = "SECURE")
                                TechTelemetryLabel(title = "ARC_COOL", value = "STABLE")
                            }
                            
                            // Center spacer for Arc Reactor
                            Spacer(modifier = Modifier.width(180.dp))

                            // Right details
                            Column(horizontalAlignment = Alignment.End) {
                                TechTelemetryLabel(title = "NLP_CORE", value = "ONLINE")
                                val activeDevicesNum = devices.count { it.state == "On" || it.state == "Active" || it.state == "Unlocked" }
                                TechTelemetryLabel(title = "NET_SHIELD", value = "$activeDevicesNum LNK")
                            }
                        }

                        // Drawing central rotating reactor
                        ArcReactorHud(
                            isSpeaking = isSpeaking,
                            isThinking = messages.any { it.isPending },
                            powerCoreLevel = devices.find { it.id == "arc_reactor" }?.value ?: 100,
                            modifier = Modifier.testTag("arc_reactor_canvas")
                        )
                    }

                    // 3. Dynamic Voice Interaction Waves
                    VoiceWaveformVisualizer(
                        isSpeaking = isSpeaking,
                        isListening = isListening,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )

                    // 4. Smart Home Tactile Control Panel Title
                    Text(
                        text = "SMART MATRIX LOCAL TELEMETRY",
                        color = JarvisCyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp, top = 4.dp),
                        textAlign = TextAlign.Start
                    )

                    // 5. Tactile Grid Layout of Smart Devices
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                    ) {
                        // Quick chunks logic to display devices inside a beautifully stacked grid inside our scroll
                        val chunks = devices.chunked(2)
                        for (rowItems in chunks) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (device in rowItems) {
                                    SmartDeviceCard(
                                        device = device,
                                        onToggle = {
                                            val next = when (device.state) {
                                                "On" -> "Off"
                                                "Off" -> "On"
                                                "Locked" -> "Unlocked"
                                                "Unlocked" -> "Locked"
                                                "Active" -> "Standby"
                                                "Standby" -> "Active"
                                                else -> "On"
                                            }
                                            viewModel.controlDeviceDirectly(device, nextState = next)
                                        },
                                        onValueChange = { doubleVal ->
                                            viewModel.controlDeviceDirectly(
                                                device,
                                                nextValue = doubleVal.toInt()
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                // Fill dummy slot if single item left
                                if (rowItems.size < 2) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Divider before Chat Logs
            Divider(
                color = JarvisCyanAccent.copy(alpha = 0.15f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 6. Interactive Conversational Chat Zone (Takes up the remaining bottom screen real estate)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Interactive conversation box list
                val chatMessagesList = messages
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (chatMessagesList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Dialogue matrix offline, Sir.",
                                color = JarvisCyanAccent.copy(alpha = 0.4f),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = rememberScrollState().let {
                                androidx.compose.foundation.lazy.rememberLazyListState()
                            },
                            reverseLayout = false,
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(chatMessagesList) { msg ->
                                ChatBubbleItem(msg = msg, onResponseReset = { viewModel.clearChat() })
                            }

                            // Auto scroll to bottom anchor logic
                            if (chatMessagesList.isNotEmpty()) {
                                item {
                                    LaunchedEffect(chatMessagesList.size) {
                                        // Trigger auto-scroll smoothly on item size changes
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Preset quick action NLP command matrix selection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (preset in voiceCommandPresets) {
                        Text(
                            text = preset,
                            color = JarvisCyanAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = JarvisCyanAccent.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .background(
                                    color = JarvisCyanAccent.copy(alpha = 0.04f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    textInput = ""
                                    viewModel.sendCommand(preset)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("preset_chip_${preset.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                // 8. Bottom Active Input console (Mic + TextInput)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Holding Microphone speech recognizer button
                    IconButton(
                        onClick = {
                            if (micPermissionGranted) {
                                viewModel.toggleListening()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                color = if (isListening) JarvisNeonRed.copy(alpha = 0.15f) else JarvisCyanAccent.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isListening) JarvisNeonRed else JarvisCyanAccent.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("microphone_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Refresh else Icons.Default.PlayArrow,
                            contentDescription = "Speak Command to Jarvis",
                            tint = if (isListening) JarvisNeonRed else JarvisCyanAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Futuristic styled filled text input terminal
                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = 1.dp,
                                color = JarvisCyanAccent.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("manual_command_input"),
                        placeholder = {
                            Text(
                                text = if (isListening) speechText else "Access terminal protocol...",
                                color = JarvisCyanAccent.copy(alpha = 0.4f),
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(
                            color = JarvisText,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = JarvisDeepBlueCard.copy(alpha = 0.8f),
                            unfocusedContainerColor = JarvisDeepBlueCard.copy(alpha = 0.5f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = JarvisCyanAccent
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (textInput.isNotBlank()) {
                                    val toSend = textInput
                                    textInput = ""
                                    viewModel.sendCommand(toSend)
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            }
                        )
                    )

                    // Execute transmit button
                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                val toSend = textInput
                                textInput = ""
                                viewModel.sendCommand(toSend)
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                color = JarvisCyanAccent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = JarvisCyanAccent.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("submit_command_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Submit Command",
                            tint = JarvisCyanAccent
                        )
                    }
                }
            }
        }
    }
}

// Sleek HUD Diagnosis labels on left/right edges
@Composable
fun TechTelemetryLabel(title: String, value: String) {
    Column(
        modifier = Modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            color = JarvisCyanAccent.copy(alpha = 0.4f),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Text(
            text = value,
            color = if (value == "SECURE" || value == "STABLE" || value == "ONLINE" || value.endsWith("LNK")) JarvisGlowGreen else JarvisCyanAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
    }
}

// Gorgeous Dynamic Smart Home Matrix Device Control Cards
@Composable
fun SmartDeviceCard(
    device: SmartDevice,
    onToggle: () -> Unit,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = device.state == "On" || device.state == "Active" || device.state == "Unlocked"
    val accentColor = if (device.id == "arc_reactor") {
        JarvisNeonRed
    } else if (isActive) {
        JarvisCyanAccent
    } else {
        JarvisCyanAccent.copy(alpha = 0.3f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(
                    colors = if (isActive) {
                        listOf(JarvisDeepBlueCard, Color(0xFF060B14))
                    } else {
                        listOf(Color(0xFF040810), Color(0xFF020408))
                    },
                    radius = 400f
                )
            )
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = if (isActive) 0.8f else 0.2f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onToggle)
            .padding(12.dp)
            .testTag("device_card_${device.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Vector drawn icon dynamically representing corresponding smart device
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = accentColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CustomTelemetryIcon(type = device.type, color = accentColor)
                }

                // Small circular status LED light indicator
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (isActive) JarvisGlowGreen else Color.Gray.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                )
            }

            Text(
                text = device.name,
                color = JarvisText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${device.room.uppercase()} | ${device.state.uppercase()}",
                color = if (isActive) JarvisCyanAccent.copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.7f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 2.dp)
            )

            // Linear adjust controllers (sliders for temperature or dimmers) if applicable
            if (device.type == "LIGHT" || device.type == "THERMOSTAT" || device.type == "SPEAKER" || device.type == "POWER_CORE") {
                val minVal = if (device.type == "THERMOSTAT") 60f else 0f
                val maxVal = if (device.type == "THERMOSTAT") 90f else 100f
                val label = if (device.type == "THERMOSTAT") "${device.value}°F" else "${device.value}%"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Slider(
                        value = device.value.toFloat().coerceIn(minVal, maxVal),
                        onValueChange = onValueChange,
                        valueRange = minVal..maxVal,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = accentColor.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .padding(start = 8.dp)
                            .testTag("device_slider_${device.id}")
                    )
                }
            }
        }
    }
}

// Compile safe high tech custom vector drawn icons matching Stark Industries aesthetics
@Composable
fun CustomTelemetryIcon(type: String, color: Color) {
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        val cy = h / 2

        when (type.uppercase()) {
            "LIGHT" -> {
                // Outer lightbulb dome
                drawCircle(color = color, radius = w * 0.32f, style = Stroke(width = 3.5f))
                // Bottom base lines
                drawLine(
                    color = color,
                    start = Offset(cx - w * 0.15f, cy + h * 0.28f),
                    end = Offset(cx + w * 0.15f, cy + h * 0.28f),
                    strokeWidth = 3.5f
                )
                drawLine(
                    color = color,
                    start = Offset(cx - w * 0.08f, cy + h * 0.42f),
                    end = Offset(cx + w * 0.08f, cy + h * 0.42f),
                    strokeWidth = 3.5f
                )
            }
            "THERMOSTAT" -> {
                // outer dial
                drawCircle(color = color, radius = w * 0.38f, style = Stroke(width = 3.5f))
                // inner mercury needle
                drawLine(
                    color = color,
                    start = Offset(cx, cy),
                    end = Offset(cx + (w * 0.28f) * cos(-0.8).toFloat(), cy + (h * 0.28f) * sin(-0.8).toFloat()),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
            "LOCK" -> {
                // Padlock shackle arc
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.25f, cy - h * 0.45f),
                    size = Size(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 3.5f)
                )
                // Lock base body
                drawRect(
                    color = color,
                    topLeft = Offset(cx - w * 0.3f, cy - h * 0.05f),
                    size = Size(w * 0.6f, h * 0.45f),
                    style = Stroke(width = 3.5f)
                )
            }
            "POWER_CORE" -> {
                // Miniature Arc Reactor double circles
                drawCircle(color = color, radius = w * 0.42f, style = Stroke(width = 3.5f))
                drawCircle(color = color, radius = w * 0.2f, style = Stroke(width = 2.5f))
                // Radiation spikes
                for (angle in listOf(0, 120, 240)) {
                    val rad = Math.toRadians(angle.toDouble())
                    drawLine(
                        color = color,
                        start = Offset(cx, cy),
                        end = Offset(cx + (w * 0.4f) * cos(rad).toFloat(), cy + (h * 0.4f) * sin(rad).toFloat()),
                        strokeWidth = 2.5f
                    )
                }
            }
            "CAMERA" -> {
                // Cam box
                drawRect(
                    color = color,
                    topLeft = Offset(cx - w * 0.35f, cy - h * 0.25f),
                    size = Size(w * 0.55f, h * 0.45f),
                    style = Stroke(width = 3.5f)
                )
                // Lens lens cone
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx + w * 0.2f, cy - h * 0.12f)
                    lineTo(cx + w * 0.48f, cy - h * 0.3f)
                    lineTo(cx + w * 0.48f, cy + h * 0.3f)
                    lineTo(cx + w * 0.2f, cy + h * 0.12f)
                    close()
                }
                drawPath(path = path, color = color, style = Stroke(width = 3.5f))
            }
            "SPEAKER" -> {
                // Speaker speaker cone structure
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx - w * 0.3f, cy - h * 0.18f)
                    lineTo(cx, cy - h * 0.18f)
                    lineTo(cx + w * 0.28f, cy - h * 0.4f)
                    lineTo(cx + w * 0.28f, cy + h * 0.4f)
                    lineTo(cx, cy + h * 0.18f)
                    lineTo(cx - w * 0.3f, cy + h * 0.18f)
                    close()
                }
                drawPath(path = p, color = color, style = Stroke(width = 3.5f))
                // Concentric sound propagation waves
                drawArc(
                    color = color,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.08f, cy - h * 0.35f),
                    size = Size(w * 0.65f, h * 0.65f),
                    style = Stroke(width = 2.5f)
                )
            }
        }
    }
}

// Futuristic Dialogue Bubble item styling
@Composable
fun ChatBubbleItem(msg: ChatMessage, onResponseReset: () -> Unit) {
    val isJarvis = msg.sender == "JARVIS"
    val backgroundBubble = if (isJarvis) JarvisDeepBlueCard.copy(alpha = 0.7f) else JarvisCyanAccent.copy(alpha = 0.06f)
    val outlineBorderColor = if (isJarvis) JarvisCyanAccent.copy(alpha = 0.4f) else JarvisCyanAccent.copy(alpha = 0.15f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isJarvis) Arrangement.Start else Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .border(
                    width = 1.dp,
                    color = outlineBorderColor,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isJarvis) 0.dp else 16.dp,
                        bottomEnd = if (isJarvis) 16.dp else 0.dp
                    )
                )
                .background(
                    color = backgroundBubble,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isJarvis) 0.dp else 16.dp,
                        bottomEnd = if (isJarvis) 16.dp else 0.dp
                    )
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isJarvis) "⚡ J.A.R.V.I.S." else "👤 SIR",
                    color = if (isJarvis) JarvisCyanAccent else JarvisText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                
                // Clear state button
                if (isJarvis && msg.text.contains("offline", ignoreCase = true) || msg.text.contains("clear", ignoreCase = true)) {
                    Text(
                        text = "CLEAR MATRIX",
                        color = JarvisNeonRed,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clickable(onClick = onResponseReset)
                            .padding(4.dp)
                    )
                }
            }

            if (msg.isPending) {
                // Sophisticated high energy typing indicator
                Text(
                    text = "Computing response matrices...",
                    color = JarvisCyanAccent.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp),
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = msg.text,
                    color = JarvisText.copy(alpha = 0.95f),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp),
                    lineHeight = 17.sp
                )
            }
        }
    }
}
