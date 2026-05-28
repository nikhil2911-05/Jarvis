package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.JarvisDatabase
import com.example.data.models.ChatMessage
import com.example.data.models.SmartDevice
import com.example.data.repository.JarvisRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getDatabase(application)
    private val repository = JarvisRepository(
        database.smartDeviceDao(),
        database.chatMessageDao(),
        database.commandLogDao()
    )

    // UI States
    val devices: StateFlow<List<SmartDevice>> = repository.allDevicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessage>> = repository.allMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<com.example.data.models.CommandLog>> = repository.allLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _speechText = MutableStateFlow("")
    val speechText: StateFlow<String> = _speechText.asStateFlow()

    private val _systemStatus = MutableStateFlow("Diagnostics: Offline")
    val systemStatus: StateFlow<String> = _systemStatus.asStateFlow()

    // Speech-To-Text (STT) Engine
    private var speechRecognizer: SpeechRecognizer? = null
    private val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }

    // Text-To-Speech (TTS) Engine
    private var textToSpeech: TextToSpeech? = null

    init {
        // Initialize Default devices
        viewModelScope.launch {
            repository.initializeDefaultDevicesIfNeeded()
            updateSystemStatusInfo()
        }

        // Initialize Speech TTS
        textToSpeech = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.UK // Sophisticated British accent
                textToSpeech?.setPitch(0.9f) // Slightly deeper, robotic metallic resonance
                textToSpeech?.setSpeechRate(1.05f) // Confident butler cadence
                
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            } else {
                Log.e("JarvisViewModel", "TTS initialization failed!")
            }
        }

        // Initialize Speech Recognizer
        try {
            if (SpeechRecognizer.isRecognitionAvailable(application)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(application).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _speechText.value = "Listening..."
                        }

                        override fun onBeginningOfSpeech() {
                            _speechText.value = "Voice synthesis processing..."
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            // Can be used for custom dynamic layouts if desired
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            val message = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error, Sir."
                                SpeechRecognizer.ERROR_CLIENT -> "Internal protocol error, Sir."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission credentials lacking, Sir."
                                SpeechRecognizer.ERROR_NETWORK -> "Network carrier failure, Sir."
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network deadline timeout, Sir."
                                SpeechRecognizer.ERROR_NO_MATCH -> "I'm afraid I didn't catch that, Sir."
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "My cognitive matrices are currently occupied, Sir."
                                SpeechRecognizer.ERROR_SERVER -> "Sovereign server failure, Sir."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Input timeout, Sir."
                                else -> "Unspecified telemetry error."
                            }
                            _speechText.value = message
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                val transcript = matches[0]
                                _speechText.value = transcript
                                // Auto process spoken text!
                                sendCommand(transcript)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                _speechText.value = matches[0]
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
            }
        } catch (e: Exception) {
            Log.e("JarvisViewModel", "Failed to create SpeechRecognizer", e)
        }

        // Monitor devices to update core telemetry summary
        viewModelScope.launch {
            devices.collect { devList ->
                updateSystemStatusInfo(devList)
            }
        }
    }

    private fun updateSystemStatusInfo(currentDevices: List<SmartDevice> = devices.value) {
        val activeCount = currentDevices.count { it.state == "On" || it.state == "Active" || it.state == "Unlocked" }
        val arcReactor = currentDevices.find { it.id == "arc_reactor" }
        val powerString = arcReactor?.let { "CORE: ${it.value}%" } ?: "CORE: ABSENT"
        _systemStatus.value = "JARVIS: ONLINE | GRID: $activeCount/$MINIMUM_GRID_SIZE DEVICE | $powerString"
    }

    // Toggle mute state
    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value && isSpeaking.value) {
            textToSpeech?.stop()
            _isSpeaking.value = false
        }
    }

    // Toggle speech listener
    fun toggleListening() {
        if (_isListening.value) {
            speechRecognizer?.stopListening()
            _isListening.value = false
        } else {
            _speechText.value = "Initializing listening protocols..."
            speechRecognizer?.startListening(speechIntent)
        }
    }

    // Direct command execution (either via voice input or manual keystroke)
    fun sendCommand(text: String) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            // Stop speaking while processing new inputs
            textToSpeech?.stop()
            _isSpeaking.value = false

            // Process text NLP
            val jarvisResponse = repository.processUserCommand(text)
            
            // Speak the response if unmuted
            if (!_isMuted.value) {
                textToSpeech?.speak(
                    jarvisResponse,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "JARVIS_SPEECH_ID"
                )
            }
        }
    }

    fun controlDeviceDirectly(device: SmartDevice, nextState: String? = null, nextValue: Int? = null) {
        viewModelScope.launch {
            var updated = device
            if (nextState != null) {
                updated = updated.copy(state = nextState)
            }
            if (nextValue != null) {
                updated = updated.copy(value = nextValue)
            }
            repository.updateDeviceDirectly(updated)
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            textToSpeech?.stop()
            _isSpeaking.value = false
            repository.clearChatHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        speechRecognizer?.destroy()
    }

    companion object {
        private const val MINIMUM_GRID_SIZE = 6
    }
}
