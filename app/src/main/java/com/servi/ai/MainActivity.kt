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
            setPadding(32, 48, 32, 32)
            setBackgroundColor(0xFF071A1C.toInt())
        }
        val title = TextView(this).apply {
            text = "SERVI AI"
            textSize = 30f
            setTextColor(0xFF72F5D0.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Your voice. Your phone. Your assistant."
            textSize = 15f
            setTextColor(0xFFE4FFFA.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Ready. Enable wake phrase or tap Talk to SERVI."
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 28, 8, 28)
        }
        val wakeOn = Button(this).apply {
            text = "Enable “Hey Servi” listening"
            setOnClickListener { startWakeListening() }
        }
        val wakeOff = Button(this).apply {
            text = "Stop wake listening"
            setOnClickListener { stopWakeListening() }
        }
        val listen = Button(this).apply {
            text = "Talk to SERVI"
            setOnClickListener { startListening() }
        }
        val bubble = Button(this).apply {
            text = "Enable floating SERVI bubble"
            setOnClickListener { enableBubble() }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(wakeOn)
        root.addView(wakeOff)
        root.addView(listen)
        root.addView(bubble)
        setContentView(root)

        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 21)
    }

    private fun startWakeListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestNeededPermissions()
            status.text = "Allow microphone permission, then tap Enable again."
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 22)
            status.text = "Allow notifications, then tap Enable again."
            return
        }
        try {
            val intent = Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
            else startService(intent)
            status.text = "Wake listener started. Say “Hey Servi”. Keep its notification visible."
        } catch (e: Exception) {
            status.text = "Could not start listening: ${e.localizedMessage ?: "Android restriction"}"
        }
    }

    private fun stopWakeListening() {
        startService(Intent(this, WakeWordService::class.java).setAction(WakeWordService.ACTION_STOP))
        status.text = "Wake listening stopped."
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
        Toast.makeText(this, "SERVI floating bubble enabled.", Toast.LENGTH_SHORT).show()
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is unavailable on this device."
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
            override fun onError(error: Int) { status.text = "Could not hear that. Tap to try again." }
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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to SERVI")
        }
        recognizer?.startListening(intent)
    }

    private fun say(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "servi_reply")
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase(Locale.getDefault()).trim()
        when {
            command.contains("time") -> say("The time is " + java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date()))
            command.contains("youtube") -> {
                val q = command.substringAfter("youtube").replace("search for", "").replace("search", "").trim()
                openWeb("https://www.youtube.com/results?search_query=" + Uri.encode(q.ifBlank { "trending videos" }))
                say("Opening YouTube.")
            }
            command.contains("google") || command.startsWith("search") -> {
                val q = command.substringAfter("for", command.removePrefix("search")).trim()
                openWeb("https://www.google.com/search?q=" + Uri.encode(q))
                say("Searching Google.")
            }
            command.startsWith("open ") -> {
                val app = command.removePrefix("open ").trim()
                val packageToOpen = when {
                    app.contains("whatsapp") -> "com.whatsapp"
                    app.contains("instagram") -> "com.instagram.android"
                    app.contains("youtube") -> "com.google.android.youtube"
                    app.contains("chrome") -> "com.android.chrome"
                    else -> null
                }
                val launch = packageToOpen?.let { packageManager.getLaunchIntentForPackage(it) }
                if (launch != null) {
                    startActivity(launch)
                    say("Opening $app.")
                } else {
                    openWeb("https://www.google.com/search?q=" + Uri.encode(app))
                    say("I couldn't find that app, so I searched for it.")
                }
            }
            command.contains("message") || command.contains("sms") -> {
                val body = raw.substringAfter("that", raw.substringAfter("message", "")).trim()
                val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", body)
                try {
                    startActivity(sms)
                    say("I opened Messages with your draft. Please review and send it.")
                } catch (_: Exception) {
                    say("The Messages app is not available.")
                }
            }
            command.contains("hey servi") || command.contains("hey serve") || command == "servi" ->
                say("I'm here. What do you need?")
            else -> say("I can tell the time, search Google or YouTube, open supported apps, and prepare an SMS.")
        }
    }

    private fun openWeb(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "No browser is available.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
