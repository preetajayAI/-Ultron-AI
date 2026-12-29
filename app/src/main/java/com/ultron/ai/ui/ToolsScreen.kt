package com.ultron.ai.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ultron.ai.MainViewModel
import com.ultron.ai.Screen
import com.ultron.ai.core.MathEval
import java.text.DateFormat
import java.util.Date

private val starters = listOf(
    "Translate" to "Translate into Marathi: ",
    "Study" to "Mujhe ye topic simple Hindi mein samjhao: ",
    "Maths" to "Solve step by step: ",
    "Writer" to "Write a paragraph about: ",
    "Email draft" to "Draft an email about: ",
    "Web search" to "Search the web for: ",
    "Remind me" to "Remind me in 10 minutes to "
)

@Composable
fun ToolsScreen(model: MainViewModel, modifier: Modifier) {
    val notes by model.notes.collectAsStateWithLifecycle(emptyList())
    val reminders by model.reminders.collectAsStateWithLifecycle(emptyList())
    val memories by model.memories.collectAsStateWithLifecycle(emptyList())
    var sum by remember { mutableStateOf("") }
    var newNote by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var showApps by remember { mutableStateOf(false) }
    val apps = remember { model.apps() }

    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { model.screen = Screen.HOME }) { Text("← Back") }
                Text("TOOLS", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(starters) { (name, prompt) ->
            TextButton(onClick = {
                model.input = prompt
                model.screen = Screen.HOME
            }) { Text(name) }
        }

        item {
            Text("CALCULATOR", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(sum, { sum = it }, Modifier.fillMaxWidth(), placeholder = { Text("(25+5)*3, sqrt(81), sin(30)") })
            val result = MathEval.evaluate(sum)
            Text(if (result != null) "= " + MathEval.format(result) else "", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Text("NOTES", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(newNote, { newNote = it }, Modifier.fillMaxWidth(), placeholder = { Text("New note") })
            Button(onClick = {
                model.addNote(newNote)
                newNote = ""
            }) { Text("Save note") }
        }
        items(notes, key = { "n${it.id}" }) { Line(it.text) { model.delete(it) } }

        item { Text("REMINDERS", style = MaterialTheme.typography.titleMedium) }
        items(reminders, key = { "r${it.id}" }) {
            val at = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it.triggerAt))
            Line("$at: ${it.text}") { model.delete(it) }
        }

        item { Text("AI MEMORY", style = MaterialTheme.typography.titleMedium) }
        items(memories, key = { "m${it.id}" }) { Line(it.fact) { model.delete(it) } }
        item { TextButton(onClick = { model.clearHistory() }) { Text("Clear conversation history") } }

        item {
            TextButton(onClick = { showApps = !showApps }) { Text(if (showApps) "Hide apps" else "APP LAUNCHER") }
            if (showApps) OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), placeholder = { Text("Find app") })
        }
        if (showApps) {
            items(apps.filter { it.label.contains(filter, ignoreCase = true) }, key = { it.packageName }) { app ->
                Text(app.label, Modifier.fillMaxWidth().clickable { model.openApp(app.label) }.padding(12.dp))
            }
        }
    }
}

@Composable
private fun Line(text: String, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        TextButton(onClick = onDelete) { Text("Delete") }
    }
}
