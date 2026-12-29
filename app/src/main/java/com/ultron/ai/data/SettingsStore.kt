package com.ultron.ai.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val geminiEnabled: Boolean = true,
    val model: String = "gemini-3.5-flash-lite",
    val backendUrl: String = "",
    val speechLanguage: String = "en-IN",
    val speakReplies: Boolean = true
)

class SettingsStore(private val context: Context) {
    private val enabled = booleanPreferencesKey("gemini_enabled")
    private val model = stringPreferencesKey("model")
    private val backend = stringPreferencesKey("backend_url")
    private val language = stringPreferencesKey("speech_language")
    private val speak = booleanPreferencesKey("speak_replies")

    val flow = context.dataStore.data.map { p ->
        val d = Settings()
        Settings(
            geminiEnabled = p[enabled] ?: d.geminiEnabled,
            model = p[model] ?: d.model,
            backendUrl = p[backend] ?: d.backendUrl,
            speechLanguage = p[language] ?: d.speechLanguage,
            speakReplies = p[speak] ?: d.speakReplies
        )
    }

    suspend fun save(s: Settings) {
        context.dataStore.edit {
            it[enabled] = s.geminiEnabled
            it[model] = s.model
            it[backend] = s.backendUrl
            it[language] = s.speechLanguage
            it[speak] = s.speakReplies
        }
    }
}
