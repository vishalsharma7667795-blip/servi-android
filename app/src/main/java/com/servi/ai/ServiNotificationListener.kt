package com.servi.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.app.RemoteInput
import java.util.concurrent.ConcurrentHashMap

/**
 * Best-effort WhatsApp notification quick reply.
 * It cannot read chat history or send messages when WhatsApp doesn't expose
 * an actionable RemoteInput reply action in the notification.
 */
class ServiNotificationListener : NotificationListenerService() {
    private val lastReplyAt = ConcurrentHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!UnavailableMode.isEnabled(this)) return
        val pkg = sbn.packageName
        if (pkg != "com.whatsapp" && pkg != "com.whatsapp.w4b") return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() || body.isBlank()) return
        if (looksSensitive(title + " " + body)) return

        val now = System.currentTimeMillis()
        val key = "$pkg:$title"
        val previous = lastReplyAt[key] ?: 0L
        if (now - previous < COOLDOWN_MS) return

        val actions = notification.actions ?: return
        val replyAction = actions.firstOrNull { action ->
            val inputs = action.remoteInputs
            !inputs.isNullOrEmpty() && action.actionIntent != null
        } ?: return

        val inputs = replyAction.remoteInputs ?: return
        val results = android.os.Bundle()
        inputs.forEach { input ->
            results.putCharSequence(input.resultKey, UnavailableMode.getReply(this))
        }
        val fillIn = Intent()
        RemoteInput.addResultsToIntent(inputs, fillIn, results)
        try {
            replyAction.actionIntent.send(this, 0, fillIn)
            lastReplyAt[key] = now
        } catch (_: Exception) {
            // The notification may have expired or its action may no longer be valid.
        }
    }

    private fun looksSensitive(text: String): Boolean {
        val value = text.lowercase()
        val terms = listOf(
            "otp", "one time password", "verification code", "bank", "debit card",
            "credit card", "upi pin", "transaction", "payment", "password"
        )
        return terms.any { value.contains(it) } ||
            Regex("\\b\\d{4,8}\\b").containsMatchIn(value)
    }

    companion object {
        private const val COOLDOWN_MS = 60_000L
    }
}
