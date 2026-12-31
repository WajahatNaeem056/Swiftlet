package com.wajahatnaeem.Swiftlet

import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import android.webkit.HttpAuthHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.layout.Divider
import com.itos.coui.theme.CouiTheme
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import kotlin.concurrent.thread

internal const val TALL_VIDEO = """(function(){
    var v = document.querySelectorAll('video');
    for (var i = 0; i < v.length; i++) if (!v[i].paused && v[i].videoHeight > v[i].videoWidth) return true;
    return false;
})()"""

/** Opens mail, phone, WhatsApp, intent: and similar links in their own app. */
internal fun openOutside(view: WebView, url: Uri) {
    if (url.scheme in listOf(null, "about", "blob", "content", "data", "file", "javascript")) return
    var intent: Intent? = null
    try {
        intent = if (url.scheme == "intent") Intent.parseUri(url.toString(), Intent.URI_INTENT_SCHEME)
            else Intent(Intent.ACTION_VIEW, url)
        // a page may only reach screens that accept links from a browser
        intent.addCategory(Intent.CATEGORY_BROWSABLE)
        intent.component = null
        intent.selector = null
        intent.flags = 0
        view.context.startActivity(intent)
    } catch (e: Exception) {
        val other = intent?.getStringExtra("browser_fallback_url")
        if (other != null && (other.startsWith("https://") || other.startsWith("http://"))) view.loadUrl(other)
        else Toast.makeText(view.context, "No app can open this link", Toast.LENGTH_SHORT).show()
    }
}

private val SAVING = Any()       // one save at a time, so two never pick the same name

// Reads a blob: address inside the page. 30 MB at most, because it all passes through memory.
private const val READ_BLOB = """(function(u){ try {
    var x = new XMLHttpRequest();
    x.open('GET', u, false);
    x.overrideMimeType('text/plain; charset=x-user-defined');
    x.send();
    var t = x.responseText;
    if (t.length > 31457280) return 'big';
    var parts = [];
    for (var i = 0; i < t.length; i += 32768) {
        var p = t.slice(i, i + 32768), a = new Array(p.length);
        for (var j = 0; j < p.length; j++) a[j] = p.charCodeAt(j) & 255;
        parts.push(String.fromCharCode.apply(null, a));
    }
    var link = document.querySelector('a[download][href="' + u + '"]');
    return JSON.stringify({ name: link ? link.download : '', data: btoa(parts.join('')) });
} catch (e) { return ''; } })"""

/** Saves a blob: or data: file, which only the page itself holds. */
internal fun savePageFile(web: WebView, url: String, disposition: String?, mime: String?) {
    val context = web.context
    fun say(text: String) { web.post { Toast.makeText(context, text, Toast.LENGTH_SHORT).show() } }
    fun save(data: String, asked: String) = thread {
        synchronized(SAVING) { try {
            val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Swiftlet")
            folder.mkdirs()
            val ending = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
            val guess = if (disposition.isNullOrEmpty()) "download.$ending"
                else URLUtil.guessFileName("https://file/download", disposition, mime)
            val name = asked.ifEmpty { guess }.replace(Regex("""[\\/:*?"<>|]"""), "_").trimStart('.')
                .takeLast(100).ifEmpty { "download.$ending" }
            var file = File(folder, name)
            var n = 1
            while (file.exists()) {
                val dot = name.lastIndexOf('.')
                file = File(folder, if (dot > 0) "${name.take(dot)} ($n)${name.substring(dot)}" else "$name ($n)")
                n++
            }
            file.writeBytes(Base64.decode(data, Base64.DEFAULT))
            MediaScannerConnection.scanFile(context.applicationContext, arrayOf(file.path), null, null)
            say("Saved ${file.name} to Download/Swiftlet")
        } catch (e: Exception) {
            say("The file could not be saved")
        } catch (e: OutOfMemoryError) {
            say("The file is too big to save")
        } }
    }
    if (url.startsWith("data:")) {
        val head = url.substringBefore(',')
        val body = url.substringAfter(',', "")
        if (body.length > 42_000_000) return say("This file is over 30 MB and cannot be saved yet")
        save(if (head.endsWith(";base64")) body
            else Base64.encodeToString(Uri.decode(body).toByteArray(), Base64.DEFAULT), "")
        return
    }
    web.evaluateJavascript("$READ_BLOB(${JSONObject.quote(url)})") { answer ->
        val text = JSONTokener(answer).nextValue() as? String ?: ""
        when {
            text == "big" -> say("This file is over 30 MB and cannot be saved yet")
            text.isEmpty() -> say("The site did not let this file be read")
            else -> JSONObject(text).let { save(it.getString("data"), it.getString("name")) }
        }
    }
}

class Login(val host: String, val handler: HttpAuthHandler)

/** Covers a page that did not load. */
@Composable
internal fun LoadError(address: String, why: String, retry: () -> Unit) = Column(
    // the empty click keeps taps away from the page underneath
    Modifier.fillMaxSize().background(CouiTheme.colorScheme.background).clickable(enabled = true) {}.padding(32.dp),
    Arrangement.Center, Alignment.CenterHorizontally
) {
    val faint = CouiTheme.colorScheme.onSurfaceVariant
    BasicText("This page did not load", style = TextStyle(color = CouiTheme.contentColor, fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center))
    BasicText(Uri.parse(address).host.orEmpty(), Modifier.padding(top = 8.dp),
        style = TextStyle(color = faint, fontSize = 14.sp, textAlign = TextAlign.Center))
    BasicText(why, Modifier.padding(top = 4.dp, bottom = 24.dp),
        style = TextStyle(color = faint, fontSize = 14.sp, textAlign = TextAlign.Center))
    Button(text = "Try again", onClick = retry, style = CouiButtonStyle.Primary)
}

/** The name and password some sites ask for before showing anything. Nothing is stored here. */
@Composable
internal fun LoginDialog(login: Login, close: () -> Unit) {
    var name by remember(login) { mutableStateOf("") }
    var password by remember(login) { mutableStateOf("") }
    fun cancel() { login.handler.cancel(); close() }

    @Composable
    fun Field(label: String, value: String, look: VisualTransformation, change: (String) -> Unit) = Column {
        BasicText(label, style = TextStyle(color = CouiTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp))
        BasicTextField(value, change, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), singleLine = true,
            textStyle = TextStyle(color = CouiTheme.contentColor, fontSize = 16.sp),
            cursorBrush = SolidColor(CouiTheme.colorScheme.accent), visualTransformation = look)
        Divider()
    }

    Dialog(
        onDismissRequest = { cancel() },
        title = "Sign in",
        message = login.host,
        confirmAction = CouiDialogAction("Sign in", {
            login.handler.proceed(name, password)
            close()
        }, style = CouiButtonStyle.Primary),
        dismissAction = CouiDialogAction("Cancel", { cancel() })
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Username", name, VisualTransformation.None) { name = it }
            Field("Password", password, PasswordVisualTransformation()) { password = it }
        }
    }
}
