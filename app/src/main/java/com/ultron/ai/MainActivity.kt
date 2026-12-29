package com.ultron.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ultron.ai.ui.CodeScreen
import com.ultron.ai.ui.HomeScreen
import com.ultron.ai.ui.SettingsScreen
import com.ultron.ai.ui.ToolsScreen
import com.ultron.ai.ui.UltronTheme

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UltronTheme {
                val context = LocalContext.current
                val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    if (it) model.toggleMic() else model.micDenied()
                }
                val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                val onMic = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) model.toggleMic() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }

                BackHandler(enabled = model.screen != Screen.HOME) { model.screen = Screen.HOME }

                Surface(Modifier.fillMaxSize()) {
                    val padding = Modifier.fillMaxSize().padding(16.dp)
                    when (model.screen) {
                        Screen.HOME -> HomeScreen(model, onMic, padding)
                        Screen.CODE -> CodeScreen(model, padding)
                        Screen.TOOLS -> ToolsScreen(model, padding)
                        Screen.SETTINGS -> SettingsScreen(model, padding)
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        model.onBackground()
    }
}
