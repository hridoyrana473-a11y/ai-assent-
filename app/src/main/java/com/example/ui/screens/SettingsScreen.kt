package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantSettings
import com.example.data.PersonalityMode
import com.example.data.ResponseLanguage
import com.example.data.VoiceGender
import com.example.ui.components.HudPanel
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ErrorNeon
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighlight
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    userEmail: String,
    detectedVoicesCount: Int,
    onSaveSettings: (AssistantSettings) -> Unit,
    onTestVoice: (VoiceGender, Float, Float) -> Unit,
    onSignOut: () -> Unit,
    onBackToAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToAssistant)

    var assistantName by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var personality by remember(settings.personalityMode) { mutableStateOf(settings.personalityEnum) }
    var customInstructions by remember(settings.customInstructions) { mutableStateOf(settings.customInstructions) }
    var language by remember(settings.responseLanguage) { mutableStateOf(settings.languageEnum) }
    var voiceGender by remember(settings.voiceGender) { mutableStateOf(settings.voiceGenderEnum) }
    var speechRate by remember(settings.speechRate) { mutableFloatStateOf(settings.speechRate.toFloat()) }
    var speechPitch by remember(settings.speechPitch) { mutableFloatStateOf(settings.speechPitch.toFloat()) }
    var autoSpeak by remember(settings.autoSpeak) { mutableStateOf(settings.autoSpeak) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "SYSTEM CONFIG",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonGreen
                )
                Text(
                    text = "পার্সোনালিটি ও ভয়েস সেটিংস",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Bengali Voice Selection (Male / Female)
            HudPanel(active = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "বাংলা কণ্ঠস্বর (TTS ভয়েস)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (detectedVoicesCount > 0) {
                            "ডিভাইসে ${detectedVoicesCount}টি বাংলা ভয়েস পাওয়া গেছে।"
                        } else {
                            "পিচ টিউনিংয়ের মাধ্যমে নারী ও পুরুষ কণ্ঠ আলাদা করা হবে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VoiceGenderCard(
                            selected = voiceGender == VoiceGender.FEMALE,
                            icon = Icons.Rounded.Face3,
                            title = VoiceGender.FEMALE.labelBn,
                            subtitle = "কোমল ও স্পষ্ট",
                            onClick = { voiceGender = VoiceGender.FEMALE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_female_card")
                        )
                        VoiceGenderCard(
                            selected = voiceGender == VoiceGender.MALE,
                            icon = Icons.Rounded.Face,
                            title = VoiceGender.MALE.labelBn,
                            subtitle = "গম্ভীর ও আত্মবিশ্বাসী",
                            onClick = { voiceGender = VoiceGender.MALE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_male_card")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("কথার গতি", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = String.format("%.2fx", speechRate),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                    }
                    Slider(
                        value = speechRate,
                        onValueChange = { speechRate = it },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonGreen,
                            activeTrackColor = NeonGreen,
                            inactiveTrackColor = BorderHairline
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("কণ্ঠের পিচ (Pitch)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = String.format("%.2f", speechPitch),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                    }
                    Slider(
                        value = speechPitch,
                        onValueChange = { speechPitch = it },
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonGreen,
                            activeTrackColor = NeonGreen,
                            inactiveTrackColor = BorderHairline
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("উত্তর স্বয়ংক্রিয়ভাবে পড়ে শোনাও", style = MaterialTheme.typography.bodyMedium)
                            Text("নতুন উত্তর এলে সাথে সাথে বলবে", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = autoSpeak,
                            onCheckedChange = { autoSpeak = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnNeonGreen,
                                checkedTrackColor = NeonGreen
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onTestVoice(voiceGender, speechRate, speechPitch) },
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ভয়েস পরীক্ষা করুন", color = NeonGreen)
                    }
                }
            }

            // 2. Personality Presets
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = CyberTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "সহকারীর ব্যক্তিত্ব (Personality)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    PersonalityMode.entries.forEach { mode ->
                        val isSelected = personality == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) PanelHighlight else PanelElevated.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NeonGreen.copy(alpha = 0.7f) else BorderHairline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { personality = mode }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.labelBn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) NeonGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.descBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "নির্বাচিত",
                                        tint = NeonGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Language & Identity
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ভাষা ও পরিচিতি",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResponseLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(lang.labelBn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PanelHighlight,
                                    selectedLabelColor = NeonGreen
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = { if (it.length <= 40) assistantName = it },
                        label = { Text("সহকারীর নাম") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = BorderHairline,
                            cursorColor = NeonGreen
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = userName,
                        onValueChange = { if (it.length <= 60) userName = it },
                        label = { Text("আপনাকে কী নামে ডাকবে?") },
                        placeholder = { Text("যেমন: হৃদয় বা স্যার") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = BorderHairline,
                            cursorColor = NeonGreen
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customInstructions,
                        onValueChange = { if (it.length <= 500) customInstructions = it },
                        label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: সবসময় সহজ ও সংক্ষিপ্ত উত্তর দিও") },
                        minLines = 2,
                        maxLines = 4,
                        supportingText = { Text("${customInstructions.length}/500") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = BorderHairline,
                            cursorColor = NeonGreen
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            assistantName = assistantName.trim().ifBlank { "HRIDOY AI" },
                            userName = userName.trim(),
                            personalityMode = personality.name,
                            customInstructions = customInstructions.trim(),
                            responseLanguage = language.name,
                            voiceGender = voiceGender.name,
                            speechRate = speechRate.toDouble(),
                            speechPitch = speechPitch.toDouble(),
                            autoSpeak = autoSpeak
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = OnNeonGreen
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("সেটিংস সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }

            // Account & Sign Out
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = NeonGreen,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google অ্যাকাউন্ট",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = userEmail.ifBlank { "সংযুক্ত" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, ErrorNeon.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = ErrorNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out), color = ErrorNeon)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VoiceGenderCard(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) PanelHighlight else PanelElevated.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NeonGreen else BorderHairline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) NeonGreen else TextSecondary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) NeonGreen else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
