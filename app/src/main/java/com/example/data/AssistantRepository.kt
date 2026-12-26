package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val SETTINGS_DOC_ID = "assistant"

class AssistantRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore ব্যবহার করতে Google দিয়ে সাইন ইন করুন।")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeSettings(): Flow<AssistantSettings> = flow {
        val uid = requireUserId()
        val docRef = userRoot(uid).collection("settings").document(SETTINGS_DOC_ID)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AssistantSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: defaultSettings(uid)
                    } else {
                        defaultSettings(uid)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun defaultSettings(uid: String): AssistantSettings = AssistantSettings(
        id = SETTINGS_DOC_ID,
        userId = uid,
        assistantName = "HRIDOY AI",
        userName = auth.currentUser?.displayName?.trim().orEmpty().take(60),
        personalityMode = PersonalityMode.JARVIS.name,
        customInstructions = "",
        responseLanguage = ResponseLanguage.BN.name,
        voiceGender = VoiceGender.FEMALE.name,
        speechRate = 1.0,
        speechPitch = 1.0,
        autoSpeak = true
    )

    suspend fun saveSettings(settings: AssistantSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("settings").document(SETTINGS_DOC_ID)
            docPath = docRef.path

            val safeName = settings.assistantName.trim().ifBlank { "HRIDOY AI" }.take(40)
            val safeUserName = settings.userName.trim().take(60)
            val safeInstructions = settings.customInstructions.trim().take(500)
            val safeRate = settings.speechRate.coerceIn(0.5, 2.0)
            val safePitch = settings.speechPitch.coerceIn(0.5, 2.0)
            val safeMode = PersonalityMode.fromRaw(settings.personalityMode).name
            val safeLang = ResponseLanguage.fromRaw(settings.responseLanguage).name
            val safeGender = VoiceGender.fromRaw(settings.voiceGender).name

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "assistantName" to safeName,
                        "userName" to safeUserName,
                        "personalityMode" to safeMode,
                        "customInstructions" to safeInstructions,
                        "responseLanguage" to safeLang,
                        "voiceGender" to safeGender,
                        "speechRate" to safeRate,
                        "speechPitch" to safePitch,
                        "autoSpeak" to settings.autoSpeak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "assistantName" to safeName,
                        "userName" to safeUserName,
                        "personalityMode" to safeMode,
                        "customInstructions" to safeInstructions,
                        "responseLanguage" to safeLang,
                        "voiceGender" to safeGender,
                        "speechRate" to safeRate,
                        "speechPitch" to safePitch,
                        "autoSpeak" to settings.autoSpeak,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val colRef = userRoot(uid).collection("conversations")
        emitAll(
            colRef.orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val colRef = userRoot(uid)
            .collection("conversations")
            .document(conversationId)
            .collection("messages")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createConversation(title: String, preview: String): Result<String> {
        var colPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("conversations").document()
            colPath = docRef.path
            val safeTitle = title.trim().ifBlank { "নতুন আলাপ" }.take(120)
            val safePreview = preview.trim().take(240)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "preview" to safePreview,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        conversationId: String,
        role: MessageRole,
        text: String,
        hasImage: Boolean = false,
        imageSummary: String = ""
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
            val convRef = userRoot(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path

            val safeText = text.trim().ifBlank { "..." }.take(12000)
            val safeImageSummary = imageSummary.trim().take(300)
            val safePreview = safeText.replace("\n", " ").take(240)

            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "conversationId" to conversationId,
                    "role" to role.name,
                    "text" to safeText,
                    "hasImage" to hasImage,
                    "imageSummary" to safeImageSummary,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            convRef.update(
                mapOf(
                    "preview" to safePreview,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = userRoot(uid).collection("conversations").document(conversationId)
            path = convRef.path
            val messages = convRef.collection("messages").get().await()
            val batch = db.batch()
            for (doc in messages.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(convRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMemories(): Flow<List<MemoryItem>> = flow {
        val uid = requireUserId()
        val colRef = userRoot(uid).collection("memories")
        emitAll(
            colRef.orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.pinned }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(
        content: String,
        category: MemoryCategory,
        pinned: Boolean = false
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val clean = content.trim()
            require(clean.isNotEmpty() && clean.length <= 400) {
                "মেমরি ১ থেকে ৪০০ অক্ষরের মধ্যে হতে হবে।"
            }
            val docRef = userRoot(uid).collection("memories").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "content" to clean,
                    "category" to category.name,
                    "pinned" to pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        content: String? = null,
        category: MemoryCategory? = null,
        pinned: Boolean? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("memories").document(memoryId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (content != null) {
                val clean = content.trim()
                require(clean.isNotEmpty() && clean.length <= 400) {
                    "মেমরি ১ থেকে ৪০০ অক্ষরের মধ্যে হতে হবে।"
                }
                updates["content"] = clean
            }
            if (category != null) updates["category"] = category.name
            if (pinned != null) updates["pinned"] = pinned
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("memories").document(memoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
