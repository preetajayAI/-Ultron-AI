package com.ultron.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ultron.ai.MainViewModel
import com.ultron.ai.Screen

@Composable
fun HomeScreen(model: MainViewModel, onMic: () -> Unit, modifier: Modifier) {
    val messages by model.messages.collectAsStateWithLifecycle(emptyList())
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.lastIndex)
    }
    val connected = model.online && model.settings.geminiEnabled

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ULTRON AI", style = MaterialTheme.typography.headlineMedium, color = UltronRed)
                Text(if (connected) "● ONLINE" else "○ OFFLINE", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = { model.screen = Screen.SETTINGS }) { Text("Settings") }
        }

        Reactor(size = 170.dp, active = model.listening || model.busy, level = model.level, onClick = onMic)
        Waveform(if (model.listening) model.level.coerceAtLeast(0.15f) else 0f)
        Text(model.status, style = MaterialTheme.typography.bodySmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("en-IN" to "English / Hinglish", "hi-IN" to "हिन्दी", "mr-IN" to "मराठी").forEach { (tag, label) ->
                FilterChip(
                    selected = model.settings.speechLanguage == tag,
                    onClick = { model.updateSettings(model.settings.copy(speechLanguage = tag)) },
                    label = { Text(label) }
                )
            }
        }

        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { message ->
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    val shape = remember { RoundedCornerShape(14.dp) }
                    SelectionContainer {
                        Text(
                            message.text,
                            Modifier.widthIn(max = 300.dp)
                                .background(if (message.fromUser) UltronDeepRed else UltronPanel, shape)
                                .border(1.dp, UltronRed.copy(alpha = 0.35f), shape)
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { model.screen = Screen.CODE }) { Text("</> Coding") }
            OutlinedButton(onClick = { model.openYouTube() }) { Text("▶ YouTube") }
            OutlinedButton(onClick = { model.screen = Screen.TOOLS }) { Text("Tools") }
            OutlinedButton(onClick = { model.openApp("camera") }) { Text("Camera") }
            OutlinedButton(onClick = { model.openApp("chrome") }) { Text("Chrome") }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = model.input,
                onValueChange = { model.input = it },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                placeholder = { Text("Ask ULTRON...") },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { model.submit() })
            )
            Button(onClick = { model.submit() }, enabled = !model.busy) { Text("Send") }
        }
    }
}
