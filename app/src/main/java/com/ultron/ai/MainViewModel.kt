package com.ultron.ai

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultron.ai.action.ActionExecutor
import com.ultron.ai.action.ReminderScheduler
import com.ultron.ai.core.AppMatcher
import com.ultron.ai.core.CodeLanguage
import com.ultron.ai.core.CommandParser
import com.ultron.ai.core.LocalCommand
import com.ultron.ai.core.MathEval
import com.ultron.ai.data.AssistantResponse
import com.ultron.ai.data.GeminiClient
import com.ultron.ai.data.GeminiEndpoint
import com.ultron.ai.data.GeminiException
import com.ultron.ai.data.Memory
import com.ultron.ai.data.Message
import com.ultron.ai.data.Note
import com.ultron.ai.data.Prompts
import com.ultron.ai.data.Reminder
import com.ultron.ai.data.SecureKeyStore
import com.ultron.ai.data.Settings
import com.ultron.ai.data.SettingsStore
import com.ultron.ai.data.UltronDatabase
import com.ultron.ai.voice.SpeechInput
import com.ultron.ai.voice.SpeechOutput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen { HOME, CODE, TOOLS, SETTINGS }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = UltronDatabase.get(app).dao()
    private val store = SettingsStore(app)
    private val keys = SecureKeyStore(app)
    private val gemini = GeminiClient()
    private val actions = ActionExecutor(app)
    private val voiceOut = SpeechOutput(app)

    val messages = dao.messages()
    val notes = dao.notes()
    val reminders = dao.reminders()
    val memories = dao.memories()

    var screen by mutableStateOf(Screen.HOME)
    var settings by mutableStateOf(Settings())
        private set
    var input by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var listening by mutableStateOf(false)
        private set
    var level by mutableStateOf(0f)
        private set
    var status by mutableStateOf("")
    var connection by mutableStateOf("Not tested")
        private set
    var online by mutableStateOf(false)
        private set
    var models by mutableStateOf(listOf<String>())
        private set
    var code by mutableStateOf("")
    var codeLanguage by mutableStateOf(CodeLanguage.PYTHON)

    var hasApiKey by mutableStateOf(keys.read(SecureKeyStore.API_KEY).isNotBlank())
        private set

    private val voiceIn = SpeechInput(
        app,
        onPartial = { status = it },
        onResult = { submit(it) },
        onLevel = { level = it },
        onEnd = { error ->
            listening = false
            level = 0f
            status = error.orEmpty()
        }
    )

    init {
        viewModelScope.launch {
            settings = store.flow.first()
            if (endpoint().configured && settings.geminiEnabled) testConnection()
        }
    }

    private fun endpoint() = GeminiEndpoint(
        keys.read(SecureKeyStore.API_KEY), settings.backendUrl, keys.read(SecureKeyStore.BACKEND_TOKEN)
    )

    fun updateSettings(new: Settings) {
        settings = new
        viewModelScope.launch { store.save(new) }
    }

    /** Blank fields keep the saved value. */
    fun connect(apiKey: String, backendUrl: String, token: String) {
        val url = backendUrl.trim()
        if (url.isNotEmpty() && !url.startsWith("https://") &&
            !url.startsWith("http://127.0.0.1") && !url.startsWith("http://localhost")
        ) {
            connection = "Backend URL must use https://"
            return
        }
        if (apiKey.isNotBlank()) keys.save(SecureKeyStore.API_KEY, apiKey)
        if (token.isNotBlank()) keys.save(SecureKeyStore.BACKEND_TOKEN, token)
        hasApiKey = keys.read(SecureKeyStore.API_KEY).isNotBlank()
        updateSettings(settings.copy(backendUrl = url, geminiEnabled = true))
        testConnection()
    }

    fun forgetKey() {
        keys.save(SecureKeyStore.API_KEY, "")
        keys.save(SecureKeyStore.BACKEND_TOKEN, "")
        hasApiKey = false
        online = false
        models = emptyList()
        connection = "Key removed"
    }

    fun testConnection() {
        connection = "Testing..."
        viewModelScope.launch {
            try {
                models = gemini.listModels(endpoint())
                if (models.isNotEmpty() && settings.model !in models) {
                    updateSettings(settings.copy(model = models.firstOrNull { "flash" in it } ?: models.first()))
                }
                online = models.isNotEmpty()
                connection = if (online) "Connected: ${models.size} models" else "No usable models for this key"
            } catch (e: GeminiException) {
                online = false
                connection = e.message.orEmpty()
            }
        }
    }

    fun toggleMic() {
        if (listening) {
            voiceIn.stop()
        } else if (!busy) {
            voiceOut.stop()
            listening = true
            status = "Listening..."
            voiceIn.start(settings.speechLanguage)
        }
    }

    fun micDenied() {
        status = "Allow the microphone in Android app settings to use voice."
    }

    fun submit(text: String = input) {
        val request = text.trim()
        if (request.isEmpty() || busy) return
        input = ""
        busy = true
        voiceOut.stop()
        viewModelScope.launch {
            try {
                val history = dao.recentMessages(12)
                dao.add(Message(fromUser = true, text = request))
                process(request, history)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiException) {
                online = false
                say(e.message.orEmpty(), "en-IN")
            } catch (e: Exception) {
                say("Something went wrong: ${e.message ?: e.javaClass.simpleName}", "en-IN")
            } finally {
                busy = false
                status = ""
            }
        }
    }

    private suspend fun process(request: String, history: List<Message>) {
        val local = CommandParser.parse(request)

        // Fast path: an exact installed app name needs no AI.
        if (local is LocalCommand.OpenApp) {
            val wanted = AppMatcher.normalize(local.name)
            if (actions.installedApps().any { AppMatcher.normalize(it.label) == wanted }) {
                runLocal(local)
                return
            }
        }
        if (!settings.geminiEnabled || !endpoint().configured) {
            runLocal(local)
            return
        }

        status = "Thinking..."
        val now = SimpleDateFormat("EEEE, yyyy-MM-dd'T'HH:mm:ss zzz", Locale.US).format(Date())
        val system = Prompts.system(
            now,
            actions.installedApps().map { it.label }.take(200),
            dao.recentMemories().map { it.fact }
        )
        val prompt = if (code.isBlank()) request else
            "$request\n\n[Code currently in the editor (${codeLanguage.display}); use it only if relevant]\n```\n${code.take(30000)}\n```"
        val answer = AssistantResponse.parse(
            gemini.generate(endpoint(), settings.model, system, history, prompt)
        )
        online = true
        perform(answer)
    }

    private suspend fun perform(r: AssistantResponse) {
        if (r.remember.isNotBlank()) dao.add(Memory(fact = r.remember))
        val failure: String? = when (r.action) {
            "open_app" -> if (actions.openApp(r.target)) null else "I couldn't open ${r.target}. It may not be installed."
            "youtube" -> if (actions.youtube(r.target)) null else "I couldn't open YouTube."
            "web_search" -> if (actions.webSearch(r.target)) null else "I couldn't open a browser."
            "email" -> if (actions.emailDraft(r.target, r.subject, r.body)) null else "No email app was found."
            "note" -> if (r.body.isBlank()) "The note was empty, so nothing was saved." else {
                dao.add(Note(text = r.body))
                null
            }
            "reminder" -> {
                val time = try {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(r.whenIso)?.time
                } catch (e: ParseException) {
                    null
                }
                if (time == null || time <= System.currentTimeMillis()) "I couldn't set that. Tell me a future time."
                else {
                    say(addReminder(r.body.ifBlank { "Reminder" }, time), "en-IN")
                    return
                }
            }
            "code" -> if (r.code.isBlank()) "No code was returned. Please ask again." else {
                code = r.code
                codeLanguage = CodeLanguage.from(r.codeLanguage)
                screen = Screen.CODE
                null
            }
            else -> null
        }
        if (failure != null) say(failure, "en-IN")
        else say(r.reply.ifBlank { "Request sent." }, r.lang)
    }

    private suspend fun runLocal(command: LocalCommand) {
        val reply = when (command) {
            is LocalCommand.OpenApp ->
                if (actions.openApp(command.name)) "Opening ${command.name}." else "I couldn't find ${command.name}."
            is LocalCommand.YouTube ->
                if (actions.youtube(command.query)) "Searching YouTube for ${command.query}." else "I couldn't open YouTube."
            is LocalCommand.Note -> {
                dao.add(Note(text = command.text))
                "Note saved."
            }
            is LocalCommand.Reminder ->
                addReminder(command.text, System.currentTimeMillis() + command.delayMillis)
            is LocalCommand.Calculate ->
                MathEval.evaluate(command.expression)?.let { "Answer: ${MathEval.format(it)}" } ?: "I couldn't calculate that."
            LocalCommand.Time -> "It is " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
            LocalCommand.Date -> "Today is " + DateFormat.getDateInstance(DateFormat.FULL).format(Date())
            LocalCommand.Unknown -> "Connect Gemini in Settings so I can answer that."
        }
        say(reply, "en-IN")
    }

    private suspend fun addReminder(text: String, time: Long): String {
        val context = getApplication<Application>()
        if (!ReminderScheduler.canNotify(context)) {
            return "Reminder not set. Allow notifications for ULTRON AI first."
        }
        val id = dao.add(Reminder(text = text, triggerAt = time))
        val exact = ReminderScheduler.schedule(context, Reminder(id, text, time))
        val at = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time))
        return if (exact) "Reminder set for $at."
        else "Reminder set for $at. It may be late unless you allow Alarms & reminders for this app."
    }

    private suspend fun say(text: String, language: String) {
        dao.add(Message(fromUser = false, text = text))
        if (settings.speakReplies) voiceOut.speak(text, language)
    }

    fun codeRequest(instruction: String) {
        if (code.isBlank()) return
        screen = Screen.HOME
        submit(instruction)
    }

    fun downloadCode() {
        if (code.isBlank()) return
        val name = "ultron_${System.currentTimeMillis()}.${codeLanguage.extension}"
        status = actions.saveToDownloads(name, code)?.let { "Saved to Downloads/$it" } ?: "Could not save the file."
    }

    fun openApp(name: String) {
        if (!actions.openApp(name)) status = "Could not open $name."
    }

    fun openYouTube() {
        if (!actions.youtube("")) status = "Could not open YouTube."
    }

    fun apps() = actions.installedApps()

    fun clearHistory() = viewModelScope.launch { dao.clearMessages() }
    fun addNote(text: String) = viewModelScope.launch { if (text.isNotBlank()) dao.add(Note(text = text.trim())) }
    fun delete(note: Note) = viewModelScope.launch { dao.delete(note) }
    fun delete(memory: Memory) = viewModelScope.launch { dao.delete(memory) }
    fun delete(reminder: Reminder) = viewModelScope.launch {
        ReminderScheduler.cancel(getApplication(), reminder)
        dao.delete(reminder)
    }

    fun onBackground() {
        if (listening) voiceIn.destroy()
        listening = false
        level = 0f
    }

    override fun onCleared() {
        voiceIn.destroy()
        voiceOut.shutdown()
    }
}
