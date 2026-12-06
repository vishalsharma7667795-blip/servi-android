SERVI AI — Proper Android patch

Is ZIP mein:
- Proper Android adaptive launcher icon: teal S logo
- Dashboard logo drawable
- Draggable floating SERVI bubble
- Smart voice app launching, YouTube/Google search, Maps navigation, camera/settings shortcuts
- Unavailable Mode panel: custom reply, ON/OFF, notification access shortcut
- WhatsApp notification quick-reply service foundation

GitHub par ye files add/replace karein:
REPLACE:
1. app/src/main/AndroidManifest.xml
2. app/src/main/java/com/servi/ai/MainActivity.kt
3. app/src/main/java/com/servi/ai/FloatingBubbleService.kt

NEW FILES:
4. app/src/main/java/com/servi/ai/UnavailableModePanel.kt
5. app/src/main/java/com/servi/ai/UnavailableMode.kt
6. app/src/main/java/com/servi/ai/ServiNotificationListener.kt
7. app/src/main/res/drawable/servi_orb.xml
8. app/src/main/res/drawable/servi_launcher_foreground.xml
9. app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
10. app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
11. app/src/main/res/values/colors.xml
12. app/src/main/res/values/strings.xml

IMPORTANT:
- Existing WakeWordService.kt ko preserve karein.
- Existing Gradle files aur GitHub Actions workflow ko is patch mein badalne ki zaroorat nahi.
- Ye source patch hai; compiled/device-tested APK nahi.
- Play Protect warning ka matlab zaroori nahi malware ho; sideloaded/unknown APK par warning aa sakti hai. Source ko verify karein, trusted release key se sign karein, aur Play Protect malware detection ko bypass/ignore na karein.
- WhatsApp auto-reply sirf notification ke RemoteInput Reply action par kaam karta hai. Chat history access nahi hota. Sensitive filter heuristic hai.
- Hey SERVI current SpeechRecognizer loop experimental hai; reliable offline hotword engine nahi.
- iQOO/Android 16 par permissions aur background limits test karna zaroori hai.
