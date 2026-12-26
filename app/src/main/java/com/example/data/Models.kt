package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PersonalityMode(
    val labelBn: String,
    val labelEn: String,
    val descBn: String,
    val instruction: String
) {
    JARVIS(
        labelBn = "জারভিস (Jarvis)",
        labelEn = "Jarvis",
        descBn = "বুদ্ধিমান, সংক্ষিপ্ত ও ভবিষ্যৎমুখী সহকারী",
        instruction = "You have a calm, futuristic, hyper-intelligent Jarvis-inspired persona: respectful, sharp, concise, proactive, and composed. Address the user politely (e.g., 'স্যার' or by their preferred name if set)."
    ),
    FRIENDLY(
        labelBn = "বন্ধুত্বপূর্ণ",
        labelEn = "Friendly",
        descBn = "উষ্ণ, সহজবোধ্য ও হাসিখুশি আলাপচারী",
        instruction = "You are warm, supportive, friendly, and conversational—like a caring smart friend."
    ),
    FORMAL(
        labelBn = "আনুষ্ঠানিক",
        labelEn = "Formal",
        descBn = "পেশাদার, সুসংগঠিত ও প্রমিত ভাষা",
        instruction = "You speak in polished, formal, professional language with clear structure and accurate facts."
    ),
    CREATIVE(
        labelBn = "সৃজনশীল",
        labelEn = "Creative",
        descBn = "গল্প, কবিতা ও নতুন আইডিয়ায় পারদর্শী",
        instruction = "You are imaginative, expressive, and inspiring—great at storytelling, brainstorming, poetry, and design ideas."
    ),
    TECH_EXPERT(
        labelBn = "টেক এক্সপার্ট",
        labelEn = "Tech Expert",
        descBn = "কোডিং, অ্যাপ ও প্রযুক্তি বিশ্লেষক",
        instruction = "You are a senior software engineer and tech advisor. Provide clear step-by-step technical guidance and practical solutions."
    );

    companion object {
        fun fromRaw(raw: String?): PersonalityMode =
            entries.firstOrNull { it.name == raw } ?: JARVIS
    }
}

enum class ResponseLanguage(val labelBn: String, val instruction: String) {
    BN(
        labelBn = "শুধু বাংলা",
        instruction = "Always reply in clear, natural, easy-to-understand Bengali (বাংলা). Keep technical words readable."
    ),
    BN_EN(
        labelBn = "বাংলা + English",
        instruction = "Reply primarily in natural Bengali (বাংলা), mixing common English technical words smoothly when helpful."
    ),
    EN(
        labelBn = "English",
        instruction = "Reply in clear, concise English unless the user explicitly asks for Bengali."
    );

    companion object {
        fun fromRaw(raw: String?): ResponseLanguage =
            entries.firstOrNull { it.name == raw } ?: BN
    }
}

enum class VoiceGender(val labelBn: String, val labelEn: String) {
    FEMALE("নারী কণ্ঠ", "Female"),
    MALE("পুরুষ কণ্ঠ", "Male");

    companion object {
        fun fromRaw(raw: String?): VoiceGender =
            entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class MemoryCategory(val labelBn: String) {
    PREFERENCE("পছন্দ"),
    PERSONAL("ব্যক্তিগত"),
    WORK("কাজ"),
    GOAL("লক্ষ্য"),
    OTHER("অন্যান্য");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class MessageRole {
    USER,
    MODEL;

    companion object {
        fun fromRaw(raw: String?): MessageRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

@Keep
@IgnoreExtraProperties
data class AssistantSettings(
    @DocumentId val id: String = "assistant",
    val userId: String = "",
    val assistantName: String = "HRIDOY AI",
    val userName: String = "",
    val personalityMode: String = PersonalityMode.JARVIS.name,
    val customInstructions: String = "",
    val responseLanguage: String = ResponseLanguage.BN.name,
    val voiceGender: String = VoiceGender.FEMALE.name,
    val speechRate: Double = 1.0,
    val speechPitch: Double = 1.0,
    val autoSpeak: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val personalityEnum: PersonalityMode get() = PersonalityMode.fromRaw(personalityMode)
    val languageEnum: ResponseLanguage get() = ResponseLanguage.fromRaw(responseLanguage)
    val voiceGenderEnum: VoiceGender get() = VoiceGender.fromRaw(voiceGender)
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "নতুন আলাপ",
    val preview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = MessageRole.USER.name,
    val text: String = "",
    val hasImage: Boolean = false,
    val imageSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val roleEnum: MessageRole get() = MessageRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val content: String = "",
    val category: String = MemoryCategory.PREFERENCE.name,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: MemoryCategory get() = MemoryCategory.fromRaw(category)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
