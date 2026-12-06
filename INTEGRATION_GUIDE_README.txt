SERVI AI — Combined Smart App Control + Unavailable Mode patch

Files:
- app/src/main/java/com/servi/ai/MainActivity.kt
- app/src/main/java/com/servi/ai/UnavailableMode.kt
- app/src/main/java/com/servi/ai/ServiNotificationListener.kt
- app/src/main/AndroidManifest.xml

WHAT THIS PATCH ADDS
1. Voice command app launching: known apps plus matching installed launcher apps.
2. YouTube search, Google search, Maps navigation, Camera, Phone, Messages, Settings,
   Wi-Fi, Bluetooth and Play Store intents.
3. Hindi/English speech-recognition preference (actual language availability depends on
   the Android speech recognition provider).
4. Unavailable Mode storage and a WhatsApp/WhatsApp Business notification quick-reply
   listener with a 60-second per-chat cooldown and heuristic sensitive-message filter.

IMPORTANT INTEGRATION STATUS
This is a source patch, not a finished integrated APK. It does not modify your GitHub
repository automatically. It preserves the existing WakeWordService and FloatingBubbleService
manifest entries from the project inspected for this patch.

UNAVAILABLE MODE SETUP
- After installing the app, enable SERVI notification access in Android Settings >
  Notifications > Device & app notifications / Notification access (wording varies).
- The current MainActivity does not yet expose the Unavailable Mode ON/OFF and custom
  reply editor controls. The included UnavailableMode.kt and listener are the service
  foundation; add a UI panel before treating the feature as user-configurable.
- This service only replies if the WhatsApp notification includes a RemoteInput reply action.
  It cannot access WhatsApp chat history, and cannot guarantee replies to every message.
- The sensitive-message filter is heuristic, not a guaranteed detector. Test with a
  non-sensitive chat first. Use auto-reply only if you are comfortable with messages
  being sent automatically.

ANDROID LIMITATIONS
- Arbitrary in-app taps, scrolling, typing and media controls need a separately built,
  user-enabled AccessibilityService and app-specific handlers.
- Hey SERVI remains an experimental SpeechRecognizer loop, not a dedicated offline
  always-on hotword engine. Android/OEM battery and microphone restrictions may stop it.
- Camera, torch, mobile data, volume and brightness controls have different Android
  permission/API restrictions; this patch does not claim all are directly controllable.
- This patch is not yet compiled or tested on your iQOO device.

INSTALL
1. Extract the ZIP.
2. In your GitHub repository, replace MainActivity.kt and AndroidManifest.xml at the
   exact paths above.
3. Upload the two new Kotlin files to the same package folder:
   app/src/main/java/com/servi/ai/
4. Commit all changes to main.
5. GitHub > Actions > latest run > Artifacts > SERVI-AI-APK.
