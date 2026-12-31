package com.wajahatnaeem.Swiftlet

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings

/** Receives shared links: floating icon when that is on, otherwise the app. */
class ShareActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        val floating = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("bubble", false) &&
            Settings.canDrawOverlays(this) && !Regex("t\\.me/|telegram\\.me/|^tg:").containsMatchIn(text)
        if (floating) startForegroundService(Intent(this, BubbleService::class.java).putExtra("link", text))
        else startActivity(Intent(this, MainActivity::class.java).putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
