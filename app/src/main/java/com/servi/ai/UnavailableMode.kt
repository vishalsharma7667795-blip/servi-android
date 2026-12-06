package com.servi.ai

import android.content.Context

object UnavailableMode {
    private const val PREFS = "servi_unavailable_mode"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_REPLY = "reply"

    const val DEFAULT_REPLY =
        "Hi! I'm currently unavailable. I've received your message and will get back to you as soon as I can. — SERVI"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getReply(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REPLY, DEFAULT_REPLY) ?: DEFAULT_REPLY

    fun setReply(context: Context, reply: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_REPLY, reply.trim().ifBlank { DEFAULT_REPLY }).apply()
    }
}
