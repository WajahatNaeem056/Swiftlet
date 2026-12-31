package com.wajahatnaeem.Swiftlet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.theme.CouiTheme

private const val UPDATED = "Last updated: 31 December 2026"

val PRIVACY = "Privacy Policy" to listOf(
    "Overview" to "Swiftlet has no account of its own, no ads and no analytics. The developer does not run a server that collects your data.",
    "Stored on your device" to "Downloaded files (in Download/Swiftlet) and a list of up to 100 recent downloads with their links. In the browser: open tabs, history, bookmarks, cookies, site data and permissions, site icons and settings. Also your proxy links and your Telegram api_id, api_hash and login session. A Telegram range download also saves the text of its messages in messages.txt. Android backup is turned off for Swiftlet.",
    "Telegram" to "If you sign in, your phone number, login code and two-step password are sent to Telegram to log you in. The password is not stored. Swiftlet uses your session to read and download what your links point to. For a bot link, it presses Start on that bot from your account. Signing out ends the session; api_id and api_hash stay on your phone.",
    "Services the app connects to" to "Websites you open or download from receive your IP address and the usual browser data. A download started from the built-in browser can send that site its cookies, page address and browser name. Searches go to Google, DuckDuckGo or Bing, as you choose. Android WebView may use Google Safe Browsing to check for harmful pages. Page translation sends the page's text to Google Translate, after asking you the first time. Ad blocking downloads filter lists from their publishers. Update checks and update downloads use GitHub. A proxy, if you set one, can see your IP address and that you use Telegram. Pages opened over http are not encrypted. Each service has its own privacy policy.",
    "Private window" to "Its history, cookies and site data are cleared when you close it. Files you download there stay on your phone and in the download list. Websites and your network can still see your activity.",
    "Permissions" to "Camera, microphone and location are used only for websites that ask and that you allow. Notifications show download progress. Display over other apps is for the floating icon. Install packages is for app updates and APK files you open. Storage is used on older Android versions to save files. Ignoring battery optimisation is optional and keeps downloads running.",
    "Deleting your data" to "Delete browsing data in the browser removes history, cookies, site data and cache; bookmarks and open tabs stay. Delete downloads in the app, and sign out of Telegram to end the session. Clearing the app's storage or uninstalling removes its private data; files in your Download folder may remain.",
    "Contact" to "github.com/WajahatNaeem056/Swiftlet/issues. Issues there are public, so do not post private details.",
)

val TERMS = "Terms and Conditions" to listOf(
    "Using Swiftlet" to "By using Swiftlet you agree to these terms. If you do not agree, do not use the app.",
    "Your responsibility" to "Download or share only content you own or have permission to use. Follow the law where you live and the terms of each website and of Telegram. You are responsible for your Telegram account and for the bots, proxies and links you use.",
    "Third party services" to "Swiftlet is not affiliated with or endorsed by Telegram, YouTube, Google, Instagram, DuckDuckGo, Bing or any other service. Those services can change or block features at any time.",
    "No warranty" to "The app is provided as is. Downloads can fail and features can stop working. Ad blocking, safety warnings and translation can miss things or be wrong.",
    "Liability" to "As far as the law allows, the developer is not responsible for loss or damage from using the app, including lost data or action taken against your accounts.",
    "Open source" to "The source code and its license are on GitHub at WajahatNaeem056/Swiftlet. These terms do not limit your rights under that license.",
    "Changes and contact" to "These terms may change with app updates. Questions: github.com/WajahatNaeem056/Swiftlet/issues",
)

@Composable
fun LegalText(sections: List<Pair<String, String>>) = Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
    BasicText(UPDATED, style = TextStyle(color = CouiTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp))
    sections.forEach { (heading, body) ->
        BasicText(heading, Modifier.padding(top = 20.dp, bottom = 6.dp),
            style = TextStyle(color = CouiTheme.contentColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
        BasicText(body, style = TextStyle(color = CouiTheme.contentColor, fontSize = 15.sp, lineHeight = 22.sp))
    }
}
