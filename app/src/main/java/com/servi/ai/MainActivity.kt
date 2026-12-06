package com.servi.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 40, 32, 28)
            setBackgroundColor(0xFF071A1C.toInt())
        }
        val title = TextView(this).apply {
            text = "SERVI AI"
            textSize = 30f
            setTextColor(0xFF72F5D0.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Smart voice control for your phone"
            textSize = 15f
            setTextColor(0xFFE4FFFA.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Ready. Tap Talk to SERVI and give a command."
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 24)
        }
        fun actionButton(label: String, action: () -> Unit) =
            Button(this).apply { text = label; setOnClickListener { action() } }

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(actionButton("Talk to SERVI") { startListening() })
        root.addView(actionButton("Enable “Hey Servi” listening") { startWakeListening() })
        root.addView(actionButton("Stop wake listening") { stopWakeListening() })
        root.addView(actionButton("Enable floating SERVI bubble") { enableBubble() })
        root.addView(actionButton("Show voice command examples") {
            say("Try: Open YouTube. Search YouTube for cricket highlights. Open Instagram. Navigate to railway station. Open camera. Open settings.")
        })
        UnavailableModePanel.addTo(this, root)
        setContentView(root)
        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 21)
    }

    private fun startWakeListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestNeededPermissions()
            say("Please allow microphone permission first.")
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 22)
            say("Please allow notifications, then try again.")
            return
        }
        try {
            val intent = Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
            say("Wake listener started. You can say Hey Servi. This experimental listener may stop due to Android battery restrictions.")
        } catch (e: Exception) {
            say("Could not start wake listening: ${e.localizedMessage ?: "Android restriction"}")
        }
    }

    private fun stopWakeListening() {
        startService(Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_STOP))
        say("Wake listening stopped.")
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    private fun enableBubble() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Allow display over other apps, then return and tap again.", Toast.LENGTH_LONG).show()
            return
        }
        startService(Intent(this, FloatingBubbleService::class.java))
        say("SERVI floating bubble enabled.")
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("Speech recognition is unavailable on this device.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestNeededPermissions()
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening…" }
            override fun onBeginningOfSpeech() { status.text = "I'm listening…" }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Thinking…" }
            override fun onError(error: Int) { status.text = "I couldn't hear that. Tap Talk to try again." }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                status.text = "You said: $spoken"
                handleCommand(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to SERVI in Hindi or English")
        }
        recognizer?.startListening(intent)
    }

    private fun say(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "servi_reply")
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.ROOT).trim()
        when {
            command.isBlank() -> say("Please say a command.")
            command.contains("hey servi") || command.contains("hey serve") || command == "servi" ->
                say("I'm here. What would you like me to do?")
            command.contains("what time") || command == "time" || command.contains("current time") ->
                say("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
            command.contains("youtube") && (command.contains("search") || command.contains("find") || command.contains("play")) -> {
                val query = extractSearchQuery(raw, listOf("youtube", "search", "for", "find", "play", "on"))
                searchYouTube(query.ifBlank { "trending videos" })
            }
            command.contains("youtube") || command.contains("you tube") -> openAppByName("YouTube")
            command.contains("navigate") || command.contains("directions") || command.contains("route to") || command.startsWith("go to ") ->
                navigate(extractSearchQuery(raw, listOf("navigate", "directions", "route", "to", "go")))
            command.contains("google") || command.startsWith("search ") || command.startsWith("find ") ->
                searchGoogle(extractSearchQuery(raw, listOf("google", "search", "for", "find")))
            command.contains("camera") || command.contains("take a photo") || command.contains("take photo") ->
                launchIntent(Intent("android.media.action.IMAGE_CAPTURE"), "Camera")
            command.contains("flashlight") || command.contains("torch") ->
                say("Flashlight control needs camera permission and a device-specific torch controller. It is not enabled in this build.")
            command.contains("settings") ->
                launchIntent(Intent(Settings.ACTION_SETTINGS), "Settings")
            command.contains("bluetooth") ->
                launchIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings")
            command.contains("wifi") || command.contains("wi-fi") ->
                launchIntent(Intent(Settings.ACTION_WIFI_SETTINGS), "Wi-Fi settings")
            command.contains("phone") || command.contains("dialer") || command.contains("call app") ->
                launchIntent(Intent(Intent.ACTION_DIAL), "Phone")
            command.contains("sms") || command.contains("messages app") || command == "open messages" ->
                launchIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING), "Messages")
            command.contains("maps") || command.contains("google maps") ->
                launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")), "Maps")
            command.contains("play store") ->
                launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=apps")), "Play Store")
            command.contains("chrome") || command.contains("browser") ->
                openAppByName("Chrome")
            command.startsWith("open ") || command.startsWith("launch ") || command.startsWith("start ") -> {
                val appName = raw.substringAfter(' ').trim()
                openAppByName(appName)
            }
            command.contains("message") || command.contains("send whatsapp") -> {
                launchIntent(Intent(Intent.ACTION_SEND).setType("text/plain"), "Share")
            }
            else -> say("I can open installed apps, search YouTube or Google, navigate with Maps, and open Camera, Phone, Messages, Wi-Fi and Settings. Tell me the app name.")
        }
    }

    private fun extractSearchQuery(raw: String, words: List<String>): String {
        var result = raw
        words.forEach { word ->
            result = result.replace(Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE), " ")
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }

    private fun searchYouTube(query: String) {
        val encoded = Uri.encode(query)
        val appIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", query)
        }
        try {
            startActivity(appIntent)
            say("Searching YouTube for $query.")
        } catch (_: Exception) {
            openWeb("https://www.youtube.com/results?search_query=$encoded")
            say("Opening YouTube search for $query.")
        }
    }

    private fun searchGoogle(query: String) {
        val q = query.ifBlank { "latest news" }
        openWeb("https://www.google.com/search?q=${Uri.encode(q)}")
        say("Searching Google for $q.")
    }

    private fun navigate(destination: String) {
        val place = destination.ifBlank { "nearby places" }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(place)}"))
        try {
            startActivity(intent)
            say("Starting navigation to $place.")
        } catch (_: Exception) {
            openWeb("https://www.google.com/maps/search/?api=1&query=${Uri.encode(place)}")
            say("Opening Maps for $place.")
        }
    }

    private fun openAppByName(requested: String) {
        val wanted = requested.trim().removePrefix("the ").trim()
        val knownAliases = mapOf(
            "whatsapp" to "com.whatsapp",
            "instagram" to "com.instagram.android",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "facebook" to "com.facebook.katana",
            "gmail" to "com.google.android.gm",
            "google maps" to "com.google.android.apps.maps",
            "maps" to "com.google.android.apps.maps",
            "spotify" to "com.spotify.music",
            "telegram" to "org.telegram.messenger",
            "snapchat" to "com.snapchat.android",
            "linkedin" to "com.linkedin.android",
            "amazon" to "in.amazon.mShop.android.shopping",
            "phonepe" to "com.phonepe.app",
            "paytm" to "net.one97.paytm",
            "google pay" to "com.google.android.apps.nbu.paisa.user"
        )
        val key = wanted.lowercase(Locale.ROOT)
        val packageName = knownAliases[key]
        val directIntent = packageName?.let { packageManager.getLaunchIntentForPackage(it) }
        if (directIntent != null) {
            startActivity(directIntent)
            say("Opening $wanted.")
            return
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = packageManager.queryIntentActivities(launcherIntent, 0)
        val match = matches.firstOrNull {
            it.loadLabel(packageManager).toString().equals(wanted, ignoreCase = true)
        } ?: matches.firstOrNull {
            it.loadLabel(packageManager).toString().contains(wanted, ignoreCase = true)
        }

        if (match != null) {
            val launch = packageManager.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (launch != null) {
                startActivity(launch)
                say("Opening ${match.loadLabel(packageManager)}.")
                return
            }
        }
        if (wanted.isNotBlank()) {
            searchGoogle(wanted)
            say("I couldn't find $wanted as an installed app, so I searched for it.")
        } else say("Please tell me which app to open.")
    }

    private fun launchIntent(intent: Intent, label: String) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            say("Opening $label.")
        } catch (_: Exception) {
            say("$label is not available on this device.")
        }
    }

    private fun openWeb(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "No browser is available.", Toast.LENGTH_SHORT).show()
            say("No browser is available.")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
