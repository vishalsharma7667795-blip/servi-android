package com.servi.ai

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

object UnavailableModePanel {
    fun addTo(activity: Activity, root: LinearLayout) {
        val heading = TextView(activity).apply {
            text = "UNAVAILABLE MODE"
            textSize = 17f
            setTextColor(0xFF72F5D0.toInt())
            setPadding(0, 24, 0, 8)
        }
        val explanation = TextView(activity).apply {
            text = "Custom WhatsApp quick reply when you are unavailable. Replies work only when WhatsApp exposes a supported notification Reply action."
            textSize = 13f
            setTextColor(0xFFE4FFFA.toInt())
        }
        val editor = EditText(activity).apply {
            setText(UnavailableMode.getReply(activity))
            hint = "Write your automatic reply"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFB9D8D1.toInt())
            setBackgroundColor(0xFF153235.toInt())
        }
        val save = Button(activity).apply {
            text = "Save custom reply"
            isAllCaps = false
            setOnClickListener { UnavailableMode.setReply(activity, editor.text.toString()) }
        }
        val toggle = Button(activity).apply {
            text = if (UnavailableMode.isEnabled(activity)) "Turn Unavailable Mode OFF" else "Turn Unavailable Mode ON"
            isAllCaps = false
            setOnClickListener {
                val enabled = !UnavailableMode.isEnabled(activity)
                UnavailableMode.setEnabled(activity, enabled)
                text = if (enabled) "Turn Unavailable Mode OFF" else "Turn Unavailable Mode ON"
            }
        }
        val access = Button(activity).apply {
            text = "Enable notification access"
            isAllCaps = false
            setOnClickListener { activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        listOf(heading, explanation, editor, save, toggle, access).forEach { view ->
            root.addView(view, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
    }
}