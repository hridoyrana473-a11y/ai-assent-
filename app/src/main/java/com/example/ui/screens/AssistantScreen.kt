package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AssistantSettings
import com.example.data.ChatMessage
import com.example.data.MessageRole
import com.example.ui.components.HudPanel
import com.example.ui.components.JarvisOrb
import com.example.ui.components.OrbVisualState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighlight
import com.example.ui.theme.TextSecondary
import com.example.utils.ImageUtils

private val QUICK_PROMPTS_BN = listOf(
    "আজকের কাজের একটি সুন্দর পরিকল্পনা বানিয়ে দাও",
    "ইংরেজি শিখতে সহজ ৫টি টিপস দাও",
    "আমার জন্য একটি ছোট অনুপ্রেরণামূলক উক্তি বলো",
    "একটি সুস্থ দৈনিক রুটিন তৈরি করো"
)

@Composable
fun AssistantScreen(
    settings: AssistantSettings,
    messages: List<ChatMessage>,
    composerText: String,
    attachedImageUri: Uri?,
    isListening: Boolean,
    isSpeaking: Boolean,
    speakingMessageId: String?,
    audioLevel: Float,
    partialTranscript: String,
    isGenerating: Boolean,
    streamingReply: String,
    pendingUserPrompt: String?,
    errorMessage: String?,
    onComposerChanged: (String) -> Unit,
    onAttachImage: (Uri?) -> Unit,
    onSend: (String?) -> Unit,
    onToggleVoice: () -> Unit,
    onSpeakMessage: (String?, String) -> Unit,
    onStopSpeaking: () -> Unit,
    onNewChat: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoice()
        } else {
            Toast.makeText(context, "ভয়েস ইনপুটের জন্য মাইক্রোফোন অনুমতি দিন।", Toast.LENGTH_SHORT).show()
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            onAttachImage(pendingCameraUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = ImageUtils.createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, "ক্যামেরা ব্যবহার করতে অনুমতি দিন।", Toast.LENGTH_SHORT).show()
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachImage(uri)
    }

    val orbState = when {
        isListening -> OrbVisualState.LISTENING
        isGenerating -> OrbVisualState.THINKING
        isSpeaking -> OrbVisualState.SPEAKING
        else -> OrbVisualState.IDLE
    }

    val statusText = when (orbState) {
        OrbVisualState.LISTENING -> stringResource(R.string.status_listening)
        OrbVisualState.THINKING -> stringResource(R.string.status_thinking)
        OrbVisualState.SPEAKING -> stringResource(R.string.status_speaking)
        OrbVisualState.IDLE -> "${settings.personalityEnum.labelEn.uppercase()} • ONLINE"
    }

    val statusColor = when (orbState) {
        OrbVisualState.LISTENING -> AcidLime
        OrbVisualState.THINKING -> CyberTeal
        OrbVisualState.SPEAKING -> NeonGreenSoft
        OrbVisualState.IDLE -> NeonGreen
    }

    val launchVoiceWithPermission: () -> Unit = {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio || isListening) {
            onToggleVoice()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val launchCameraWithPermission: () -> Unit = {
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            val (uri, _) = ImageUtils.createCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(messages.size, streamingReply.length, pendingUserPrompt) {
        val total = messages.size + (if (pendingUserPrompt != null) 1 else 0) + (if (streamingReply.isNotEmpty()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Futuristic Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = settings.assistantName.ifBlank { "HRIDOY AI" }.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonGreen
                )
                Spacer(modifier = Modifier.height(2.dp))
                StatusPill(label = statusText, dotColor = statusColor)
            }

            if (isSpeaking) {
                IconButton(
                    onClick = onStopSpeaking,
                    modifier = Modifier.testTag("stop_tts_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.StopCircle,
                        contentDescription = stringResource(R.string.stop_speak_cd),
                        tint = AcidLime,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = stringResource(R.string.new_chat),
                    tint = NeonGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Inline Error Banner
        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearError) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        val showWelcomeHub = messages.isEmpty() && pendingUserPrompt == null && streamingReply.isEmpty() && !isGenerating

        if (showWelcomeHub) {
            // Hero Jarvis Orb Hub when chat is empty
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                JarvisOrb(
                    state = orbState,
                    size = 215.dp,
                    audioLevel = audioLevel,
                    contentDescriptionText = stringResource(R.string.voice_cd),
                    onClick = launchVoiceWithPermission,
                    modifier = Modifier.testTag("hero_jarvis_orb")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isListening) {
                        partialTranscript.ifBlank { "আমি শুনছি... বাংলায় বলুন" }
                    } else if (settings.userName.isNotBlank()) {
                        "স্বাগতম, ${settings.userName}!"
                    } else {
                        "আমি কীভাবে সাহায্য করতে পারি?"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isListening) {
                        "থামাতে আবার অরবে ট্যাপ করুন"
                    } else {
                        "${stringResource(R.string.tap_orb_to_speak)} • ${settings.voiceGenderEnum.labelBn}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Quick Bengali prompt chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(QUICK_PROMPTS_BN) { prompt ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PanelElevated.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSend(prompt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 190.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Compact Reactive Orb strip + Live Chat Feed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JarvisOrb(
                    state = orbState,
                    size = 64.dp,
                    audioLevel = audioLevel,
                    contentDescriptionText = stringResource(R.string.voice_cd),
                    onClick = launchVoiceWithPermission,
                    modifier = Modifier.testTag("compact_jarvis_orb")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isListening -> partialTranscript.ifBlank { "বাংলায় শুনছি..." }
                            isGenerating -> "Gemini বিশ্লেষণ করছে..."
                            isSpeaking -> "উত্তর পড়ে শোনাচ্ছি (${settings.voiceGenderEnum.labelBn})"
                            else -> "কথা বলতে অরবে ট্যাপ করুন"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ভয়েস: ${settings.voiceGenderEnum.labelBn} • ভাষা: ${settings.languageEnum.labelBn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }
                ) { msg ->
                    ChatBubble(
                        role = msg.roleEnum,
                        text = msg.text,
                        hasImage = msg.hasImage,
                        isCurrentlySpeaking = isSpeaking && speakingMessageId == msg.id,
                        onSpeakClick = { onSpeakMessage(msg.id, msg.text) },
                        onCopyClick = { copyTextToClipboard(context, msg.text) }
                    )
                }

                if (pendingUserPrompt != null) {
                    item(key = "pending_user") {
                        ChatBubble(
                            role = MessageRole.USER,
                            text = pendingUserPrompt,
                            hasImage = false,
                            isCurrentlySpeaking = false,
                            onSpeakClick = {},
                            onCopyClick = {}
                        )
                    }
                }

                if (streamingReply.isNotEmpty() || isGenerating) {
                    item(key = "streaming_ai") {
                        ChatBubble(
                            role = MessageRole.MODEL,
                            text = streamingReply.ifEmpty { "চিন্তা করছি..." },
                            hasImage = false,
                            isCurrentlySpeaking = false,
                            isStreaming = true,
                            onSpeakClick = { if (streamingReply.isNotBlank()) onSpeakMessage("streaming", streamingReply) },
                            onCopyClick = { if (streamingReply.isNotBlank()) copyTextToClipboard(context, streamingReply) }
                        )
                    }
                }
            }
        }

        // Attached Image Preview Chip
        AnimatedVisibility(visible = attachedImageUri != null) {
            HudPanel(
                active = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = attachedImageUri,
                        contentDescription = "সংযুক্ত ছবি",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ছবি সংযুক্ত করা হয়েছে",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonGreen
                        )
                        Text(
                            text = "প্রশ্ন লিখে পাঠান বা সরাসরি সেন্ড করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { onAttachImage(null) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ছবি সরান",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Bottom Glowing Composer Bar
        Surface(
            color = PanelDark.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, if (isListening) AcidLime.copy(alpha = 0.7f) else BorderHairline),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                IconButton(
                    onClick = launchCameraWithPermission,
                    modifier = Modifier.testTag("camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.camera_cd),
                        tint = NeonGreenSoft,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.gallery_cd),
                        tint = NeonGreenSoft,
                        modifier = Modifier.size(22.dp)
                    )
                }

                OutlinedTextField(
                    value = composerText,
                    onValueChange = onComposerChanged,
                    placeholder = {
                        Text(
                            text = if (isListening) "শুনছি..." else stringResource(R.string.message_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend(null) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen.copy(alpha = 0.0f),
                        unfocusedBorderColor = NeonGreen.copy(alpha = 0.0f),
                        cursorColor = NeonGreen,
                        focusedContainerColor = PanelDark.copy(alpha = 0f),
                        unfocusedContainerColor = PanelDark.copy(alpha = 0f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input")
                )

                val showSend = composerText.isNotBlank() || attachedImageUri != null
                if (showSend && !isListening) {
                    IconButton(
                        onClick = { onSend(null) },
                        enabled = !isGenerating,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = NeonGreen,
                            contentColor = OnNeonGreen
                        ),
                        modifier = Modifier
                            .padding(end = 2.dp, bottom = 2.dp)
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.send_cd),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = launchVoiceWithPermission,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isListening) AcidLime else NeonGreen,
                            contentColor = OnNeonGreen
                        ),
                        modifier = Modifier
                            .padding(end = 2.dp, bottom = 2.dp)
                            .testTag("voice_input_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.voice_cd),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    role: MessageRole,
    text: String,
    hasImage: Boolean,
    isCurrentlySpeaking: Boolean,
    isStreaming: Boolean = false,
    onSpeakClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    val isUser = role == MessageRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) PanelHighlight else PanelElevated.copy(alpha = 0.95f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) NeonGreen.copy(alpha = 0.45f) else BorderHairline
            ),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (isUser) AcidLime else NeonGreen, CircleShape)
                    )
                    Text(
                        text = if (isUser) "আপনি" else "HRIDOY AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) AcidLime else NeonGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (hasImage) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "ছবি সংযুক্ত",
                            tint = CyberTeal,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "ছবি বিশ্লেষণ",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTeal
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!isUser && !isStreaming) {
                    Row(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .align(Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onSpeakClick) {
                            Icon(
                                imageVector = if (isCurrentlySpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isCurrentlySpeaking) stringResource(R.string.stop_speak_cd) else stringResource(R.string.speak_cd),
                                tint = if (isCurrentlySpeaking) AcidLime else NeonGreenSoft,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onCopyClick) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.copy_cd),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("HRIDOY AI", text))
    Toast.makeText(context, "কপি করা হয়েছে।", Toast.LENGTH_SHORT).show()
}
