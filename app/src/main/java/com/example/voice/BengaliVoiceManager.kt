package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "BengaliVoiceManager"

class BengaliVoiceManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceStatusMessage = MutableStateFlow<String?>(null)
    val voiceStatusMessage: StateFlow<String?> = _voiceStatusMessage.asStateFlow()

    private val _detectedBengaliVoices = MutableStateFlow<List<String>>(emptyList())
    val detectedBengaliVoices: StateFlow<List<String>> = _detectedBengaliVoices.asStateFlow()

    private var availableBengaliVoices: List<Voice> = emptyList()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val tts = textToSpeech ?: return@TextToSpeech
                    val bnBd = Locale.Builder().setLanguage("bn").setRegion("BD").build()
                    val bnIn = Locale.Builder().setLanguage("bn").setRegion("IN").build()
                    val resBd = tts.setLanguage(bnBd)
                    if (resBd == TextToSpeech.LANG_MISSING_DATA || resBd == TextToSpeech.LANG_NOT_SUPPORTED) {
                        val resIn = tts.setLanguage(bnIn)
                        if (resIn == TextToSpeech.LANG_MISSING_DATA || resIn == TextToSpeech.LANG_NOT_SUPPORTED) {
                            Log.w(TAG, "Bengali TTS language not installed; falling back to default locale.")
                        }
                    }

                    availableBengaliVoices = tts.voices
                        ?.filter { voice ->
                            val lang = voice.locale.language.lowercase()
                            lang == "bn" || voice.name.lowercase().contains("bn-")
                        }
                        ?.sortedBy { it.name }
                        .orEmpty()

                    _detectedBengaliVoices.value = availableBengaliVoices.map { it.name }
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingMessageId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingMessageId.value = null
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _speakingMessageId.value = null
                        }
                    })
                    ttsReady = true
                    Log.d(TAG, "TTS initialized with ${availableBengaliVoices.size} Bengali voices.")
                } else {
                    Log.e(TAG, "TTS initialization failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating TextToSpeech", e)
        }
    }

    private fun selectVoiceForGender(gender: VoiceGender): Voice? {
        if (availableBengaliVoices.isEmpty()) return null
        val femaleHints = listOf("female", "woman", "f0", "sfg", "bnf", "bna", "bn-bd-x-ban", "bn-in-x-bnf")
        val maleHints = listOf("male", "man", "m0", "smg", "bnm", "bnd", "bn-bd-x-baa", "bn-in-x-bnd", "bn-in-x-bnc")

        val matched = availableBengaliVoices.firstOrNull { voice ->
            val lower = voice.name.lowercase()
            val features = voice.features?.joinToString(" ")?.lowercase().orEmpty()
            val combined = "$lower $features"
            when (gender) {
                VoiceGender.FEMALE -> femaleHints.any { it in combined } && !combined.contains("male")
                VoiceGender.MALE -> maleHints.any { it in combined } && !combined.contains("female")
            }
        }

        if (matched != null) return matched
        return if (availableBengaliVoices.size >= 2) {
            if (gender == VoiceGender.FEMALE) availableBengaliVoices.first() else availableBengaliVoices.last()
        } else {
            availableBengaliVoices.first()
        }
    }

    fun speak(
        text: String,
        gender: VoiceGender,
        speechRate: Float,
        speechPitch: Float,
        messageId: String? = null
    ) {
        val tts = textToSpeech
        if (tts == null || !ttsReady) {
            _voiceStatusMessage.value = "বাংলা ভয়েস ইঞ্জিন এখনও প্রস্তুত নয়।"
            return
        }

        val cleanedText = text
            .replace(Regex("[*_`#~>]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanedText.isBlank()) return

        stopSpeaking()

        val selectedVoice = selectVoiceForGender(gender)
        if (selectedVoice != null) {
            tts.voice = selectedVoice
        }

        // Apply subtle gender pitch shaping so Male & Female always sound distinct
        val hasDistinctVoices = availableBengaliVoices.size >= 2
        val effectivePitch = when (gender) {
            VoiceGender.FEMALE -> (speechPitch * if (hasDistinctVoices) 1.04f else 1.22f).coerceIn(0.6f, 1.8f)
            VoiceGender.MALE -> (speechPitch * if (hasDistinctVoices) 0.90f else 0.78f).coerceIn(0.55f, 1.5f)
        }
        tts.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        tts.setPitch(effectivePitch)

        _speakingMessageId.value = messageId
        _isSpeaking.value = true
        val utteranceId = UUID.randomUUID().toString()
        tts.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed stopping TTS", e)
        }
        _isSpeaking.value = false
        _speakingMessageId.value = null
    }

    fun startListening(
        languageCode: String = "bn-BD",
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val msg = "এই ডিভাইসে ভয়েস রিকগনিশন সেবা পাওয়া যায়নি।"
            _voiceStatusMessage.value = msg
            onError(msg)
            return
        }

        stopListening()
        _partialTranscript.value = ""
        _audioLevel.value = 0f
        _voiceStatusMessage.value = null

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {
                _isListening.value = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _audioLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _isListening.value = false
                _audioLevel.value = 0f
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _audioLevel.value = 0f
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "অডিও রেকর্ড করতে সমস্যা হয়েছে।"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন অনুমতি প্রয়োজন।"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "ইন্টারনেট সংযোগ পরীক্ষা করুন।"
                    SpeechRecognizer.ERROR_NO_MATCH -> "কথা স্পষ্ট শোনা যায়নি, আবার বলুন।"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি।"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ভয়েস সিস্টেম ব্যস্ত আছে, একটু পর চেষ্টা করুন।"
                    else -> "ভয়েস ইনপুট ব্যর্থ হয়েছে ($error)।"
                }
                _voiceStatusMessage.value = message
                onError(message)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _audioLevel.value = 0f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _partialTranscript.value = ""
                if (transcript.isNotBlank()) {
                    onFinalResult(transcript)
                } else {
                    onError("কোনো কথা শনাক্ত করা যায়নি।")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotBlank()) {
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "HRIDOY AI শুনছে... বাংলায় বলুন")
        }

        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            val msg = "ভয়েস চালু করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}"
            _voiceStatusMessage.value = msg
            onError(msg)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        } finally {
            speechRecognizer = null
            _isListening.value = false
            _audioLevel.value = 0f
        }
    }

    fun clearStatusMessage() {
        _voiceStatusMessage.value = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            textToSpeech?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        textToSpeech = null
        ttsReady = false
    }
}
