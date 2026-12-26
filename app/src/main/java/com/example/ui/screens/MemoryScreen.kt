package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.ui.components.HudPanel
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ErrorNeon
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelHighlight
import com.example.ui.theme.TextSecondary

@Composable
fun MemoryScreen(
    memories: List<MemoryItem>,
    onAddMemory: (String, MemoryCategory, Boolean) -> Unit,
    onUpdateMemory: (String, String?, MemoryCategory?, Boolean?) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBackToAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToAssistant)

    var selectedFilter by remember { mutableStateOf<MemoryCategory?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }

    val filtered = remember(memories, selectedFilter) {
        if (selectedFilter == null) memories
        else memories.filter { it.categoryEnum == selectedFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMemory = null
                    showEditor = true
                },
                containerColor = NeonGreen,
                contentColor = OnNeonGreen,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_memory_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.add_memory)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "MEMORY BANK",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonGreen
                )
                Text(
                    text = "পার্সোনাল মেমরি (${memories.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "এখানে সংরক্ষিত তথ্যগুলো প্রতিটি আলাপে HRIDOY AI মনে রাখবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("সবগুলো") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PanelHighlight,
                            selectedLabelColor = NeonGreen
                        )
                    )
                }
                items(MemoryCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedFilter == cat,
                        onClick = { selectedFilter = if (selectedFilter == cat) null else cat },
                        label = { Text(cat.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PanelHighlight,
                            selectedLabelColor = NeonGreen
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = NeonGreen.copy(alpha = 0.65f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.empty_memory_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_memory_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = filtered, key = { it.id }) { mem ->
                        HudPanel(
                            active = mem.pinned,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (mem.pinned) NeonGreen.copy(alpha = 0.16f) else CyberTeal.copy(alpha = 0.12f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (mem.pinned) NeonGreen.copy(alpha = 0.5f) else CyberTeal.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Text(
                                            text = if (mem.pinned) "পিন করা • ${mem.categoryEnum.labelBn}" else mem.categoryEnum.labelBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (mem.pinned) NeonGreen else CyberTeal,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { onUpdateMemory(mem.id, null, null, !mem.pinned) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = if (mem.pinned) "আনপিন করুন" else "পিন করুন",
                                            tint = if (mem.pinned) NeonGreen else TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingMemory = mem
                                            showEditor = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "সম্পাদনা",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteMemory(mem.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "মুছে ফেলুন",
                                            tint = ErrorNeon.copy(alpha = 0.85f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = mem.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = { showEditor = false },
            onSave = { content, category, pinned ->
                val target = editingMemory
                if (target == null) {
                    onAddMemory(content, category, pinned)
                } else {
                    onUpdateMemory(target.id, content, category, pinned)
                }
                showEditor = false
            }
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (String, MemoryCategory, Boolean) -> Unit
) {
    var content by remember(initial) { mutableStateOf(initial?.content.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.categoryEnum ?: MemoryCategory.PREFERENCE) }
    var pinned by remember(initial) { mutableStateOf(initial?.pinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelDark,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initial == null) "নতুন মেমরি যোগ করুন" else "মেমরি সম্পাদনা",
                style = MaterialTheme.typography.titleLarge,
                color = NeonGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 400) content = it },
                    label = { Text("HRIDOY AI কী মনে রাখবে?") },
                    placeholder = { Text("যেমন: আমি কফি পছন্দ করি এবং সকালে পড়াশোনা করি") },
                    minLines = 2,
                    maxLines = 4,
                    supportingText = { Text("${content.length}/400") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderHairline,
                        cursorColor = NeonGreen
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_content_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PanelHighlight,
                                selectedLabelColor = NeonGreen
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "অগ্রাধিকার দিয়ে পিন করুন",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = pinned,
                        onCheckedChange = { pinned = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnNeonGreen,
                            checkedTrackColor = NeonGreen
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(content.trim(), category, pinned) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = OnNeonGreen
                ),
                modifier = Modifier.testTag("save_memory_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = TextSecondary)
            }
        }
    )
}
