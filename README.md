# Cursair
Build on GitHub: push the contents of this folder (including .github) to a repo root, open Actions > Build APK, download the cursair-debug artifact.
Build locally: JDK 17, SDK 35, Gradle 8.9: `gradle testDebugUnitTest assembleDebug`.
Setup: Models tab: add a key, refresh, pick a model with function calling. Settings: enable accessibility (sideloaded apps may first need "Allow restricted settings"). Home: type a task, or pick a Live model and Start voice (headphones help).
Not done: a full module split (only :core is separate), MVVM outside History and Models, vision model category (the model list does not report it), integration tests beyond the Room test (`gradle connectedDebugAndroidTest`, needs a device).
Limits: risky-action detection uses English keywords. Screenshots come from Share screen (MediaProjection) or the accessibility API. History is stored unencrypted on the device and holds your task text and screen labels.

Wake word: "Hey Jarvis" (openWakeWord, non-commercial models in assets).
