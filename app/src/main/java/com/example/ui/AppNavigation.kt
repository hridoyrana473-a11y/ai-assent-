package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AssistantRepository
import com.example.data.GeminiAiService
import com.example.data.signOutUser
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelHighlight
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AssistantViewModel
import com.example.voice.BengaliVoiceManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ASSISTANT("assistant", R.string.nav_assistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    HISTORY("history", R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
    MEMORY("memory", R.string.nav_memory, Icons.Rounded.Psychology, Icons.Outlined.Psychology),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedHridoyApp(
                uid = uid,
                userEmail = user.email.orEmpty(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedHridoyApp(
    uid: String,
    userEmail: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: AssistantViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                AssistantViewModel(
                    uid = uid,
                    repository = AssistantRepository(appCtx),
                    aiService = GeminiAiService(),
                    voiceManager = BengaliVoiceManager(appCtx),
                    appContext = appCtx
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val attachedImageUri by viewModel.attachedImageUri.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val pendingUserPrompt by viewModel.pendingUserPrompt.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val detectedVoices by viewModel.detectedBengaliVoices.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.ASSISTANT) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    CyberGridBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            val screenContent: @Composable (Modifier) -> Unit = { contentModifier ->
                when (currentTab) {
                    AppTab.ASSISTANT -> AssistantScreen(
                        settings = settings,
                        messages = messages,
                        composerText = composerText,
                        attachedImageUri = attachedImageUri,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        speakingMessageId = speakingMessageId,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        isGenerating = isGenerating,
                        streamingReply = streamingReply,
                        pendingUserPrompt = pendingUserPrompt,
                        errorMessage = errorMessage,
                        onComposerChanged = viewModel::onComposerTextChanged,
                        onAttachImage = viewModel::attachImage,
                        onSend = viewModel::sendMessage,
                        onToggleVoice = viewModel::toggleBengaliVoiceInput,
                        onSpeakMessage = viewModel::speakMessage,
                        onStopSpeaking = viewModel::stopSpeaking,
                        onNewChat = viewModel::startNewConversation,
                        onClearError = viewModel::clearError,
                        modifier = contentModifier
                    )

                    AppTab.HISTORY -> HistoryScreen(
                        conversations = conversations,
                        activeConversationId = activeConversationId,
                        onSelectConversation = { id ->
                            viewModel.selectConversation(id)
                            currentTab = AppTab.ASSISTANT
                        },
                        onNewChat = {
                            viewModel.startNewConversation()
                            currentTab = AppTab.ASSISTANT
                        },
                        onDeleteConversation = viewModel::deleteConversation,
                        onBackToAssistant = { currentTab = AppTab.ASSISTANT },
                        modifier = contentModifier
                    )

                    AppTab.MEMORY -> MemoryScreen(
                        memories = memories,
                        onAddMemory = viewModel::addMemory,
                        onUpdateMemory = viewModel::updateMemory,
                        onDeleteMemory = viewModel::deleteMemory,
                        onBackToAssistant = { currentTab = AppTab.ASSISTANT },
                        modifier = contentModifier
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        userEmail = userEmail,
                        detectedVoicesCount = detectedVoices.size,
                        onSaveSettings = viewModel::saveSettings,
                        onTestVoice = viewModel::testVoice,
                        onSignOut = {
                            viewModel.stopSpeaking()
                            viewModel.stopVoiceInput()
                            signOutUser(credentialManager, scope, onSignedOut)
                        },
                        onBackToAssistant = { currentTab = AppTab.ASSISTANT },
                        modifier = contentModifier
                    )
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = PanelHighlight,
                            contentColor = NeonGreen
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = OnNeonGreen,
                                        selectedTextColor = NeonGreen,
                                        indicatorColor = NeonGreen,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(
                            containerColor = ObsidianSurface.copy(alpha = 0.95f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OnNeonGreen,
                                        selectedTextColor = NeonGreen,
                                        indicatorColor = NeonGreen,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            screenContent(Modifier.fillMaxSize())
                        }
                    }
                } else {
                    screenContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}
