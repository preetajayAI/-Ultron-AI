# ULTRON AI

Multilingual Android voice assistant (Kotlin, Jetpack Compose) with Google Gemini as its brain. Android 10+.

## Build in Termux

Install Termux from F-Droid or its GitHub releases, not the old Play Store build.
You need several GB of free space and a stable internet connection.

1. Put `UltronAI.zip` in your phone's Downloads folder, then:

```bash
termux-setup-storage
pkg install -y unzip
cd ~
unzip ~/storage/downloads/UltronAI.zip
cd UltronAI
```

2. Install dependencies and the Android SDK (once):

```bash
bash setup-termux.sh
```

3. Build:

```bash
bash build-apk.sh
```

4. APK location: `~/UltronAI/app/build/outputs/apk/debug/app-debug.apk`
   (also copied to `Downloads/UltronAI.apk`). Open it from your file manager and allow installation.

In Android Studio: open the folder, sync, press Run. No extra setup is needed.

### If the build fails

| Message | Fix |
|---|---|
| `AAPT2 ... Daemon startup failed` | Run `setup-termux.sh` again; check `~/.gradle/gradle.properties` |
| `failed to load include path .../android.jar` | Run `pkg upgrade aapt2`; keep `compileSdk = 34` |
| Out of memory / process killed | Close other apps; lower `-Xmx` in `gradle.properties` to `1024m` |
| `openjdk-17` not found | `pkg install openjdk-21`, then change `java-17` to `java-21` in both scripts |

## First run

1. Create a key at https://aistudio.google.com/apikey (new keys are "auth keys").
2. In the app: Settings, paste the key, tap **Connect Gemini**, pick a model.
3. Allow microphone and notifications.
4. For voice in Hindi or Marathi, tap that chip on the home screen. Install the matching
   voice in Android Settings > Text-to-speech output if replies are not spoken.

## Production backend

A key stored on a phone, even encrypted, is used by the app on that phone. For a public
release, keep the key on a server:

```bash
export GEMINI_API_KEY=your_key
export ULTRON_TOKEN=a_long_random_string_of_16_or_more
python backend/server.py
```

Enter the URL and token in Settings. `http://127.0.0.1:8080` works when the server runs on
the same phone; anything else needs HTTPS. This proxy has one shared token and no rate
limits, so add per-user authentication before serving other people.

## Folder structure

```
UltronAI/
  settings.gradle.kts  build.gradle.kts  gradle.properties  gradlew  gradle/wrapper/
  setup-termux.sh  build-apk.sh  backend/server.py
  app/build.gradle.kts
  app/src/main/AndroidManifest.xml
  app/src/main/res/            theme, icons, network security
  app/src/main/java/com/ultron/ai/
    MainActivity.kt  MainViewModel.kt  UltronApp.kt
    core/    CommandParser, MathEval, AppMatcher, CodeLanguages
    data/    GeminiClient, AssistantResponse, Prompts, Database, SettingsStore, SecureKeyStore
    action/  ActionExecutor, Reminders
    voice/   Voice (SpeechRecognizer, TextToSpeech)
    ui/      HomeScreen, Reactor, CodeScreen, ToolsScreen, SettingsScreen, Theme
```

## How it behaves

- Tap the reactor to talk. There is no always-listening "Ultron" wake word.
- Speech recognition handles one language at a time (the selected chip).
- YouTube opens search results; you tap the song. Web search opens your browser.
- Email creates a draft; you press Send.
- Without Gemini, only simple commands work (open app, YouTube search, note, reminder, sum, time).
- Sent to Gemini: your request, recent chat, code in the editor, saved AI memories and the
  names of installed apps. Delete memories and history under Tools.
