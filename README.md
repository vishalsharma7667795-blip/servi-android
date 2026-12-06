# SERVI AI (Android starter)

A native Android voice-assistant starter with a floating overlay bubble, tap-to-talk speech recognition, spoken responses, and a local command router.

## Build
Open this repository's **Actions** tab. The workflow named **Build SERVI AI APK** runs on every push and can also be started manually. Download the `servi-ai-debug-apk` artifact from a successful run.

## Current scope
- Floating bubble shown over other apps after the user grants overlay permission.
- Experimental continuous wake-phrase listening using Android SpeechRecognizer in a foreground microphone service (say “Hey Servi”).
- Tap-to-talk command recognition in the app.
- Text-to-speech responses.
- Local commands for opening supported apps, web/YouTube searches, telling time, and drafting an SMS.
- No custom backend or API key.

## Important limitations
- The included wake listener is an experimental continuous SpeechRecognizer loop, not a dedicated offline hotword model. The phone's speech provider may use network services, recognition can stop under battery/background restrictions, and battery use may be high. For reliable offline wake-word detection, integrate a dedicated on-device keyword model and test on the target phone.
- SMS opens the system messaging app with the message prefilled. The user must review and send it. Silent WhatsApp sending is not implemented.
- Use the in-app **Enable “Hey Servi” listening** button while SERVI is visible. Use **Stop wake listening** to stop it. Android requires a foreground microphone service and persistent notification. Grant microphone permission and allow background activity as needed. Some commands require internet and installed apps.
- Test on a real device; GitHub build success proves compilation, not every device feature.

## Install
Download the debug APK artifact from GitHub Actions, install it on your Android phone, open SERVI, grant microphone and “display over other apps” permissions, then enable the floating bubble.
