# ULTRON AI Android — starter project

Android Studio project for an Indonesian voice assistant with a red/black ULTRON-inspired interface.

## Included
- Kotlin + Jetpack Compose Android app (min Android 8.0 / API 26)
- Speech recognition through Android's speech service
- Spoken replies through Android TextToSpeech (actual voice depends on installed device voices)
- Online AI connection through a small backend proxy
- Node.js backend example using the OpenAI Responses API

## Important setup
1. Deploy `backend/` to a server that supports Node.js and HTTPS.
2. Set `OPENAI_API_KEY` as a server environment variable. Never put the API key in the APK.
3. Set `OPENAI_MODEL` to a model enabled for your API account.
4. In `app/build.gradle.kts`, replace `https://YOUR-BACKEND.example.com/chat` with your deployed HTTPS `/chat` URL.
5. Open this folder in Android Studio, let Gradle sync, then build the debug APK.

## Build APK
Android Studio: Build > Build Bundle(s) / APK(s) > Build APK(s).

## Current limitations
- This is a starter project, not a finished signed APK.
- The backend must be deployed and configured before online AI replies work.
- Speech recognition may use the Android device's speech service and may require internet.
- "Hey ULTRON" always-on wake-word detection, background operation, phone automation, and persistent memory are not included yet.
- Android permission prompts and device-specific speech/TTS availability apply.


## Build from an Android phone using GitHub Actions
1. Create a GitHub account and a new repository in your phone browser.
2. Upload the project files/folders from this ZIP to the repository root (GitHub web upload supports multiple files; preserve folder paths).
3. Commit the upload to the `main` branch.
4. Open the repository's Actions tab and run **Build ULTRON APK** (or wait for the push build).
5. Open the completed workflow run, scroll to Artifacts, and download `ultron-ai-debug-apk`.
6. Extract the downloaded artifact ZIP and install `app-debug.apk`. Allow installation from that browser/file manager if Android asks.

The workflow builds a debug APK in GitHub's cloud. It does not deploy the AI backend. For AI replies, deploy `backend/` to an HTTPS Node.js host, configure `OPENAI_API_KEY` and `OPENAI_MODEL`, then replace `AI_BACKEND_URL` in `app/build.gradle.kts` with the deployed `/chat` endpoint before building.
