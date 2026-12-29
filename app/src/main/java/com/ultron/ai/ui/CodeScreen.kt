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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.ai.MainViewModel
import com.ultron.ai.Screen
import com.ultron.ai.core.CodeLanguage

private val tokens = Regex(
    "(\"(?:[^\"\\\\\\n]++|\\\\.)*+\"|'(?:[^'\\\\\\n]++|\\\\.)*+')" +
        "|(//[^\\n]*|(?m:^\\s*#(?!include)[^\\n]*)|(?m:^\\s*--[^\\n]*))" +
        "|\\b(def|class|fun|val|var|let|const|function|return|if|else|elif|for|while|do|switch|case|when|" +
        "import|from|package|public|private|protected|static|void|int|float|double|char|boolean|new|try|" +
        "catch|except|finally|true|false|null|None|True|False|SELECT|FROM|WHERE|INSERT|UPDATE|DELETE|CREATE|TABLE)\\b"
)

private object Highlight : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = AnnotatedString.Builder(text.text)
        // Very large files are shown plain to keep typing responsive.
        if (text.length < 20000) tokens.findAll(text.text).forEach {
            val color = when {
                it.groups[1] != null -> Color(0xFF9CDC8C)
                it.groups[2] != null -> Color(0xFF8A7A7C)
                else -> Color(0xFFFF6B73)
            }
            styled.addStyle(SpanStyle(color = color), it.range.first, it.range.last + 1)
        }
        return TransformedText(styled.toAnnotatedString(), OffsetMapping.Identity)
    }
}

@Composable
fun CodeScreen(model: MainViewModel, modifier: Modifier) {
    val clipboard = LocalClipboardManager.current
    var menu by remember { mutableStateOf(false) }
    val style = TextStyle(
        fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp, color = Color(0xFFF5E9EA)
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { model.screen = Screen.HOME }) { Text("← Back") }
            Text("CODE LAB", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { menu = true }) { Text(model.codeLanguage.display + " ▾") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    CodeLanguage.entries.forEach { language ->
                        DropdownMenuItem(
                            text = { Text(language.display) },
                            onClick = {
                                model.codeLanguage = language
                                menu = false
                            }
                        )
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().background(UltronPanel).border(1.dp, UltronDeepRed)) {
            Row(Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
                val lines = model.code.count { it == '\n' } + 1
                Text(
                    (1..lines).joinToString("\n"),
                    style = style.copy(color = Color(0xFF7A5A5E)),
                    modifier = Modifier.padding(end = 10.dp)
                )
                Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                    BasicTextField(
                        value = model.code,
                        onValueChange = { model.code = it },
                        textStyle = style,
                        cursorBrush = SolidColor(UltronRed),
                        visualTransformation = Highlight,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.padding(end = 24.dp),
                        decorationBox = { field ->
                            Box {
                                if (model.code.isEmpty()) Text("Type or paste code here", style = style.copy(color = Color.Gray))
                                field()
                            }
                        }
                    )
                }
            }
        }

        Text(model.status, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                clipboard.setText(AnnotatedString(model.code))
                model.status = "Code copied."
            }) { Text("Copy") }
            Button(onClick = { model.downloadCode() }) { Text("Download") }
            OutlinedButton(onClick = { model.code = "" }) { Text("Clear") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = !model.busy && model.code.isNotBlank(),
                onClick = { model.codeRequest("Is code ko simple Hindi mein samjhao.") }
            ) { Text("Explain") }
            OutlinedButton(
                enabled = !model.busy && model.code.isNotBlank(),
                onClick = { model.codeRequest("Find and fix the errors in the editor code. Return the full corrected code.") }
            ) { Text("Fix errors") }
        }
    }
}
