package com.ultron.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
    private val chat = mutableStateListOf<Pair<Boolean, String>>()
    private var active by mutableStateOf(false)
    private lateinit var voice: Voice

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    private val screen = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == RESULT_OK && data != null) {
            startForegroundService(Intent(this, ScreenService::class.java)
                .putExtra("code", r.resultCode).putExtra("data", data))
            moveTaskToBack(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voice = Voice(this) { on -> runOnUiThread { active = on } }
        askPermissions()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFE53935), onPrimary = Color.White)) { Screen() }
        }
    }

    private fun askPermissions() {
        val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
        perms.launch(list.toTypedArray())
    }

    private fun hasMic() =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun send(text: String) {
        chat.add(true to text)
        active = true
        Thread {
            val r = Brain.ask(this, text)
            runOnUiThread {
                active = false
                chat.add(false to r.text)
                voice.speak(r.say)
                Actions.run(this, r.action)
            }
        }.start()
    }

    private fun shareScreen() {
        if (!hasMic()) return askPermissions()
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "ULTRON को 'Display over other apps' की अनुमति दें", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        screen.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
    }

    @Composable
    private fun Screen() {
        var input by remember { mutableStateOf("") }
        var settings by remember { mutableStateOf(Brain.prefs(this).getString("key", "")!!.isEmpty()) }
        val list = rememberLazyListState()
        LaunchedEffect(chat.size) { if (chat.isNotEmpty()) list.animateScrollToItem(chat.size - 1) }

        Column(Modifier.fillMaxSize().background(Color(0xFF07070A))
            .safeDrawingPadding().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("ULTRON", color = Color(0xFFFF5252), fontSize = 24.sp)
                Row {
                    TextButton(onClick = { shareScreen() }) { Text("स्क्रीन शेयर") }
                    TextButton(onClick = { settings = true }) { Text("सेटिंग") }
                }
            }
            AndroidView(factory = { OrbView(it) }, update = { it.energy = if (active) 1f else 0f },
                modifier = Modifier.size(if (chat.isEmpty()) 320.dp else 170.dp).clickable {
                    if (hasMic()) voice.listen { send(it) } else askPermissions()
                })
            Text("ऑर्ब दबाकर बोलिए", color = Color.Gray)
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                items(chat) { (me, text) ->
                    SelectionContainer {
                        Text(text, color = if (me) Color(0xFFFFAB91) else Color.White,
                            modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(input, { input = it }, Modifier.weight(1f),
                    placeholder = { Text("या यहाँ लिखिए…") })
                TextButton(onClick = { if (input.isNotBlank()) { send(input); input = "" } }) { Text("भेजें") }
            }
        }
        if (settings) SettingsDialog { settings = false }
    }

    @Composable
    private fun SettingsDialog(close: () -> Unit) {
        val p = Brain.prefs(this)
        var key by remember { mutableStateOf(p.getString("key", "")!!) }
        var model by remember { mutableStateOf(p.getString("model", Brain.DEFAULT_MODEL)!!) }
        var lang by remember { mutableStateOf(p.getString("lang", "hi-IN")!!) }
        var pitch by remember { mutableFloatStateOf(p.getFloat("pitch", 0.55f)) }
        var rate by remember { mutableFloatStateOf(p.getFloat("rate", 0.88f)) }
        fun save() = p.edit().putString("key", key).putString("model", model).putString("lang", lang)
            .putFloat("pitch", pitch).putFloat("rate", rate).apply()
        AlertDialog(onDismissRequest = close,
            confirmButton = { TextButton(onClick = { save(); close() }) { Text("सेव") } },
            dismissButton = { TextButton(onClick = { save(); voice.speak("मैं अल्ट्रॉन हूँ। बताइए, क्या करना है?") }) { Text("आवाज़ सुनें") } },
            title = { Text("सेटिंग") },
            text = {
                Column {
                    OutlinedTextField(key, { key = it }, label = { Text("Gemini API key") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true)
                    Row {
                        listOf("hi-IN" to "हिंदी", "mr-IN" to "मराठी", "en-IN" to "English").forEach { (code, name) ->
                            FilterChip(lang == code, { lang = code }, { Text(name) }, Modifier.padding(end = 4.dp))
                        }
                    }
                    Text("आवाज़ का भारीपन (बाएँ = भारी)")
                    Slider(pitch, { pitch = it }, valueRange = 0.3f..1.2f)
                    Text("बोलने की रफ़्तार")
                    Slider(rate, { rate = it }, valueRange = 0.6f..1.3f)
                }
            })
    }

    override fun onDestroy() { voice.close(); super.onDestroy() }
}
