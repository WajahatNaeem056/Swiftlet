package com.wajahatnaeem.Swiftlet

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewDatabase
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme

/**
 * Private window: the same browser in its incognito mode. It runs in its own process with its own
 * WebView data folder, so cookies, cache and site storage are not shared with normal tabs. No history,
 * tabs or permissions are saved, and everything is cleared on open and on close.
 */
class PrivateActivity : ComponentActivity() {
    private var browser: Browser? = null
    private var permitted: ((Boolean) -> Unit)? = null

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        // approximate location alone is enough
        permitted?.invoke(result.isNotEmpty() && (result.values.all { it } ||
            result[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true))
        permitted = null
    }

    private val filePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        browser?.filesPicked(if (it.resultCode == RESULT_OK) it.data else null)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // must happen before this process creates its first WebView
        if (!separated) { WebView.setDataDirectorySuffix("private"); separated = true }
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        // a killed process never reaches onDestroy, so leftovers are cleared here too
        wipe()
        val session = Browser(this, { filePicker.launch(it) }, { wanted, answer ->
            permitted?.invoke(false)
            permitted = answer
            permissions.launch(wanted)
        }, incognito = true)
        browser = session
        val theme = getSharedPreferences("ui", MODE_PRIVATE).getInt("theme", 0)
        fun download(url: String) {
            startForegroundService(session.handOff(Intent(this, DownloadService::class.java), url))
        }
        setContent {
            CouiTheme(darkTheme = if (theme == 0) isSystemInDarkTheme() else theme == 2) {
                ProvideCouiMenuBackdrop { windowSource ->
                    Box(Modifier.fillMaxSize().then(windowSource).background(CouiTheme.colorScheme.background)) {
                        BrowserPage(session, Modifier.fillMaxSize().systemBarsPadding().imePadding(), bottom = 0.dp,
                            download = ::download, youtube = ::download, exit = { finish() })
                    }
                }
            }
        }
    }

    override fun onPause() {
        browser?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        browser?.resume()
    }

    private fun wipe() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        GeolocationPermissions.getInstance().clearAll()
        WebViewDatabase.getInstance(this).clearHttpAuthUsernamePassword()
        WebView(this).apply { clearCache(true); destroy() }
        deleteSharedPreferences(PRIVATE_PREFS)
    }

    override fun onDestroy() {
        browser?.destroy()
        browser = null
        wipe()
        super.onDestroy()
    }

    private companion object { var separated = false }
}
