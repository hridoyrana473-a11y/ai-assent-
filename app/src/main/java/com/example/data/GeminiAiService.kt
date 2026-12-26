package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiAiService {

    private fun buildSystemPrompt(
        settings: AssistantSettings,
        memories: List<MemoryItem>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("You are ${settings.assistantName.ifBlank { "HRIDOY AI" }}, a personal AI assistant inspired by a sleek futuristic Jarvis interface.")
        sb.appendLine("Personality: ${settings.personalityEnum.instruction}")
        sb.appendLine("Language rule: ${settings.languageEnum.instruction}")

        if (settings.userName.isNotBlank()) {
            sb.appendLine("The user's preferred name is: ${settings.userName}.")
        }
        if (settings.customInstructions.isNotBlank()) {
            sb.appendLine("User custom instructions: ${settings.customInstructions}")
        }
        val activeMemories = memories.sortedByDescending { it.pinned }.take(20)
        if (activeMemories.isNotEmpty()) {
            sb.appendLine("Known personal memories about the user (use naturally when relevant, do not recite unnecessarily):")
            activeMemories.forEach { memory ->
                val pinMark = if (memory.pinned) "[PINNED] " else ""
                sb.appendLine("- $pinMark(${memory.categoryEnum.name}) ${memory.content}")
            }
        }
        sb.appendLine("Formatting rules: Keep answers easy to read on mobile screens and pleasant for voice playback (avoid raw markdown tables or excessive symbols). If analyzing an image, explain clearly what you see, read any visible Bengali or English text accurately, and answer the user's question directly.")
        return sb.toString().trim()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap?,
        settings: AssistantSettings,
        memories: List<MemoryItem>,
        onPartialText: (String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(settings, memories)
        val primary by lazy {
            createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        }
        val fallback by lazy {
            createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        }

        val chatHistory: List<Content> = historyMessages.takeLast(18).map { msg ->
            val roleStr = if (msg.roleEnum == MessageRole.USER) "user" else "model"
            content(roleStr) { text(msg.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            val stream = if (attachedImage != null) {
                val promptContent = content {
                    image(attachedImage)
                    text(
                        userPrompt.ifBlank {
                            "এই ছবিটি ভালোভাবে বিশ্লেষণ করে বাংলায় সহজভাবে বুঝিয়ে বলো।"
                        }
                    )
                }
                if (chatHistory.isEmpty()) {
                    model.generateContentStream(promptContent)
                } else {
                    val chat = model.startChat(history = chatHistory)
                    chat.sendMessageStream(promptContent)
                }
            } else {
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(userPrompt)
            }

            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
