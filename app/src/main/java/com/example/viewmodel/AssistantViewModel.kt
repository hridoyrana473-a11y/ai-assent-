package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssistantRepository
import com.example.data.AssistantSettings
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.GeminiAiService
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.MessageRole
import com.example.data.VoiceGender
import com.example.utils.ImageUtils
import com.example.voice.BengaliVoiceManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AssistantViewModel"

class AssistantViewModel(
    private val uid: String,
    private val repository: AssistantRepository,
    private val aiService: GeminiAiService,
    private val voiceManager: BengaliVoiceManager,
    private val appContext: Context
) : ViewModel() {

    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val isSpeaking: StateFlow<Boolean> = voiceManager.isSpeaking
    val speakingMessageId: StateFlow<String?> = voiceManager.speakingMessageId
    val audioLevel: StateFlow<Float> = voiceManager.audioLevel
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceStatusMessage: StateFlow<String?> = voiceManager.voiceStatusMessage
    val detectedBengaliVoices: StateFlow<List<String>> = voiceManager.detectedBengaliVoices

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _attachedImageUri = MutableStateFlow<Uri?>(null)
    val attachedImageUri: StateFlow<Uri?> = _attachedImageUri.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _pendingUserPrompt = MutableStateFlow<String?>(null)
    val pendingUserPrompt: StateFlow<String?> = _pendingUserPrompt.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var activeStreamJob: Job? = null

    val settings: StateFlow<AssistantSettings> = repository.observeSettings()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(repository.defaultSettings(uid))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = repository.defaultSettings(uid)
        )

    val conversations: StateFlow<List<Conversation>> = repository.observeConversations()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            _errorMessage.value = "চ্যাট ইতিহাস লোড করা যায়নি: ${(fsError ?: error).localizedMessage}"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeMessages(convId)
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        _errorMessage.value = "বার্তাগুলো লোড করা যায়নি।"
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val memories: StateFlow<List<MemoryItem>> = repository.observeMemories()
        .map { list -> list.sortedByDescending { it.pinned } }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            _errorMessage.value = "মেমরি লোড করা যায়নি।"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun onComposerTextChanged(text: String) {
        _composerText.value = text
    }

    fun attachImage(uri: Uri?) {
        _attachedImageUri.value = uri
    }

    fun startNewConversation() {
        activeStreamJob?.cancel()
        voiceManager.stopSpeaking()
        _activeConversationId.value = null
        _streamingReply.value = ""
        _pendingUserPrompt.value = null
        _isGenerating.value = false
        _attachedImageUri.value = null
        _composerText.value = ""
    }

    fun selectConversation(conversationId: String) {
        voiceManager.stopSpeaking()
        _activeConversationId.value = conversationId
        _streamingReply.value = ""
        _pendingUserPrompt.value = null
        _errorMessage.value = null
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val result = repository.deleteConversation(conversationId)
            result.onSuccess {
                if (_activeConversationId.value == conversationId) {
                    _activeConversationId.value = null
                }
                _toastMessage.value = "আলাপ মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "আলাপ মুছতে সমস্যা হয়েছে।"
            }
        }
    }

    fun sendMessage(overrideText: String? = null) {
        if (_isGenerating.value) return
        val rawPrompt = (overrideText ?: _composerText.value).trim()
        val imageUri = _attachedImageUri.value
        if (rawPrompt.isBlank() && imageUri == null) return

        val finalPrompt = rawPrompt.ifBlank { "এই ছবিটিতে কী আছে? বাংলায় বুঝিয়ে বলুন।" }
        val currentHistory = messages.value
        val currentSettings = settings.value
        val currentMemories = memories.value

        _composerText.value = ""
        _attachedImageUri.value = null
        _errorMessage.value = null
        _isGenerating.value = true
        _streamingReply.value = ""
        _pendingUserPrompt.value = finalPrompt
        voiceManager.stopSpeaking()

        activeStreamJob = viewModelScope.launch {
            try {
                // 1. Scale attached image safely if present
                val bitmap: Bitmap? = if (imageUri != null) {
                    ImageUtils.loadScaledBitmap(appContext, imageUri)
                } else {
                    null
                }

                if (imageUri != null && bitmap == null) {
                    _errorMessage.value = "ছবিটি পড়া যায়নি। অন্য একটি ছবি চেষ্টা করুন।"
                    _isGenerating.value = false
                    _pendingUserPrompt.value = null
                    return@launch
                }

                // 2. Ensure conversation document exists
                var convId = _activeConversationId.value
                if (convId.isNullOrBlank()) {
                    val title = finalPrompt.replace("\n", " ").take(42)
                    val createRes = repository.createConversation(
                        title = title,
                        preview = finalPrompt.take(200)
                    )
                    convId = createRes.getOrElse { err ->
                        _errorMessage.value = "নতুন আলাপ তৈরি করা যায়নি: ${err.localizedMessage}"
                        _isGenerating.value = false
                        _pendingUserPrompt.value = null
                        return@launch
                    }
                    _activeConversationId.value = convId
                }

                // 3. Save user message to Firestore
                val imageNote = if (bitmap != null) "ক্যামেরা/গ্যালারি ছবি সংযুক্ত" else ""
                repository.addMessage(
                    conversationId = convId,
                    role = MessageRole.USER,
                    text = finalPrompt,
                    hasImage = bitmap != null,
                    imageSummary = imageNote
                ).onFailure {
                    Log.w(TAG, "Failed saving user message to Firestore", it)
                }
                _pendingUserPrompt.value = null

                // 4. Stream Gemini AI reply via Firebase AI Logic
                val fullReply = aiService.streamReply(
                    historyMessages = currentHistory,
                    userPrompt = finalPrompt,
                    attachedImage = bitmap,
                    settings = currentSettings,
                    memories = currentMemories,
                    onPartialText = { partial ->
                        _streamingReply.value = partial
                    }
                )

                val safeReply = fullReply.trim()
                if (safeReply.isNotEmpty()) {
                    val saveRes = repository.addMessage(
                        conversationId = convId,
                        role = MessageRole.MODEL,
                        text = safeReply
                    )
                    val savedId = saveRes.getOrNull()
                    _streamingReply.value = ""

                    // Auto-speak reply in Bengali using selected Male/Female voice
                    if (currentSettings.autoSpeak) {
                        voiceManager.speak(
                            text = safeReply,
                            gender = currentSettings.voiceGenderEnum,
                            speechRate = currentSettings.speechRate.toFloat(),
                            speechPitch = currentSettings.speechPitch.toFloat(),
                            messageId = savedId
                        )
                    }
                } else {
                    _errorMessage.value = "AI কোনো উত্তর দিতে পারেনি। আবার চেষ্টা করুন।"
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini AI request timed out", e)
                _errorMessage.value = "সার্ভার থেকে উত্তর আসতে বেশি সময় লাগছে। আবার চেষ্টা করুন।"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI error", e)
                _errorMessage.value = e.localizedMessage
                    ?: "AI এর সাথে সংযোগ করা যায়নি। ইন্টারনেট ও Firebase কনফিগারেশন পরীক্ষা করুন।"
            } finally {
                _isGenerating.value = false
                _streamingReply.value = ""
                _pendingUserPrompt.value = null
            }
        }
    }

    fun toggleBengaliVoiceInput() {
        if (voiceManager.isListening.value) {
            voiceManager.stopListening()
            return
        }
        val langTag = if (settings.value.languageEnum.name == "EN") "en-US" else "bn-BD"
        voiceManager.startListening(
            languageCode = langTag,
            onFinalResult = { transcript ->
                sendMessage(overrideText = transcript)
            },
            onError = { msg ->
                _errorMessage.value = msg
            }
        )
    }

    fun stopVoiceInput() {
        voiceManager.stopListening()
    }

    fun speakMessage(messageId: String?, text: String) {
        if (speakingMessageId.value == messageId && isSpeaking.value) {
            voiceManager.stopSpeaking()
            return
        }
        val cfg = settings.value
        voiceManager.speak(
            text = text,
            gender = cfg.voiceGenderEnum,
            speechRate = cfg.speechRate.toFloat(),
            speechPitch = cfg.speechPitch.toFloat(),
            messageId = messageId
        )
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun testVoice(gender: VoiceGender, rate: Float, pitch: Float) {
        val sample = if (gender == VoiceGender.FEMALE) {
            "নমস্কার! আমি আপনার ব্যক্তিগত সহকারী হৃদয় এআই। আমি আপনার কাজে সাহায্য করতে প্রস্তুত।"
        } else {
            "আসসালামু আলাইকুম স্যার! আমি হৃদয় এআই। আপনার নির্দেশের অপেক্ষায় আছি।"
        }
        voiceManager.speak(
            text = sample,
            gender = gender,
            speechRate = rate,
            speechPitch = pitch,
            messageId = "voice_preview"
        )
    }

    fun addMemory(content: String, category: MemoryCategory, pinned: Boolean) {
        viewModelScope.launch {
            repository.addMemory(content, category, pinned)
                .onSuccess { _toastMessage.value = "নতুন মেমরি সংরক্ষিত হয়েছে।" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "মেমরি সংরক্ষণ করা যায়নি।" }
        }
    }

    fun updateMemory(
        memoryId: String,
        content: String? = null,
        category: MemoryCategory? = null,
        pinned: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateMemory(memoryId, content, category, pinned)
                .onSuccess {
                    if (content != null) _toastMessage.value = "মেমরি আপডেট হয়েছে।"
                }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "মেমরি আপডেট করা যায়নি।" }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onSuccess { _toastMessage.value = "মেমরি মুছে ফেলা হয়েছে।" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "মেমরি মুছতে সমস্যা হয়েছে।" }
        }
    }

    fun saveSettings(updated: AssistantSettings) {
        viewModelScope.launch {
            repository.saveSettings(updated)
                .onSuccess { _toastMessage.value = "সেটিংস সংরক্ষিত হয়েছে।" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "সেটিংস সংরক্ষণ করা যায়নি।" }
        }
    }

    fun clearError() {
        _errorMessage.value = null
        voiceManager.clearStatusMessage()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        activeStreamJob?.cancel()
        voiceManager.release()
        super.onCleared()
    }
}
