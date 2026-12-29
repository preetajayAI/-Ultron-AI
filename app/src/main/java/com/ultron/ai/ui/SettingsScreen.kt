package com.ultron.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ultron.ai.MainViewModel
import com.ultron.ai.Screen

@Composable
fun SettingsScreen(model: MainViewModel, modifier: Modifier) {
    val settings = model.settings
    // Not saveable on purpose: secrets must not end up in saved instance state.
    var apiKey by remember { mutableStateOf("") }
    var url by remember(settings.backendUrl) { mutableStateOf(settings.backendUrl) }
    var token by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }

    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { model.screen = Screen.HOME }) { Text("← Back") }
            Text("GEMINI AI SETTINGS", style = MaterialTheme.typography.titleMedium)
        }

        Toggle("Enable Gemini", settings.geminiEnabled) { model.updateSettings(settings.copy(geminiEnabled = it)) }

        OutlinedTextField(
            apiKey, { apiKey = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (model.hasApiKey) "API key saved (type to replace)" else "Gemini API key") },
            visualTransformation = PasswordVisualTransformation()
        )

        Text("Production: use your own backend so the Gemini key never reaches the phone.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Backend URL (optional)") })
        OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Backend token") }, visualTransformation = PasswordVisualTransformation())

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                model.connect(apiKey, url, token)
                apiKey = ""
                token = ""
            }) { Text("Connect Gemini") }
            OutlinedButton(onClick = { model.testConnection() }) { Text("Test") }
        }
        Text("Status: ${model.connection}", color = UltronRed)
        TextButton(onClick = { model.forgetKey() }) { Text("Remove saved key and token") }

        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Model: ${settings.model} ▾")
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (model.models.isEmpty()) {
                    DropdownMenuItem(text = { Text("Test the connection to load models") }, onClick = { menu = false })
                }
                model.models.forEach { name ->
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        model.updateSettings(settings.copy(model = name))
                        menu = false
                    })
                }
            }
        }

        Toggle("Read answers aloud", settings.speakReplies) { model.updateSettings(settings.copy(speakReplies = it)) }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange)
    }
}
