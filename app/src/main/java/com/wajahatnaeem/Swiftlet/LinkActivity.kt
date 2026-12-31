package com.wajahatnaeem.Swiftlet

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Receives web links from other apps and hands them to the browser tab. */
class LinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent?.data?.toString()
        if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) startActivity(
            Intent(this, MainActivity::class.java).putExtra("open", url)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
