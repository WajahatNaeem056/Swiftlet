package com.wajahatnaeem.Swiftlet

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.progressbar.ProgressBar
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

const val PRIVACY_UPDATES = "Update checks and update downloads use GitHub. "
const val PRIVACY_INSTALL = "Install packages is for app updates and APK files you open. "

private const val RELEASES = "https://github.com/WajahatNaeem056/Swiftlet/releases"

/** The newest release version if it is newer than [current], else null. Uses the redirect, so no API rate limit. */
private fun newerVersion(current: String): String? = runCatching {
    val c = URL("$RELEASES/latest").openConnection() as HttpURLConnection
    try {
        c.instanceFollowRedirects = false
        c.requestMethod = "HEAD"
        c.connectTimeout = 8000
        c.readTimeout = 8000
        val tag = c.getHeaderField("Location").orEmpty().substringAfter("/releases/tag/", "").trim('/')
        val latest = tag.removePrefix("v")
        fun parts(v: String) = v.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val a = parts(latest)
        val b = parts(current)
        val first = (0 until maxOf(a.size, b.size)).map { a.getOrElse(it) { 0 } - b.getOrElse(it) { 0 } }.firstOrNull { it != 0 }
        latest.takeIf { it.isNotEmpty() && (first ?: 0) > 0 }
    } finally {
        c.disconnect()
    }
}.getOrNull()

private fun downloadApk(version: String, dest: File, progress: (Float) -> Unit): Boolean = runCatching {
    val c = URL("$RELEASES/download/v$version/Swiftlet-v$version.apk").openConnection() as HttpURLConnection
    c.connectTimeout = 15000
    c.readTimeout = 30000
    try {
        check(c.responseCode == 200)
        val total = c.contentLengthLong
        var done = 0L
        dest.parentFile?.mkdirs()
        c.inputStream.use { input ->
            dest.outputStream().use { out ->
                val buf = ByteArray(65536)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0) progress(done.toFloat() / total)
                }
            }
        }
        total <= 0 || done == total
    } finally {
        c.disconnect()
    }
}.getOrDefault(false)

private fun install(context: Context, apk: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_SYSTEM_ONLY)
        .firstOrNull()?.let { intent.setPackage(it.activityInfo.packageName) }
    context.startActivity(intent)
}

/** Checks as soon as the app opens and shows a popup only when a newer release exists. */
@Composable
fun AppUpdatePrompt() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val current = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        version = withContext(Dispatchers.IO) { newerVersion(current) }
    }
    val v = version ?: return
    val busy = progress != null
    Dialog(
        onDismissRequest = {},      // no way to skip the update
        title = "New app update found",
        message = "Version $v is available on GitHub.\nUpdate to get the latest fixes and features.",
        confirmAction = CouiDialogAction(if (busy) "Downloading..." else "Update", {
            if (!context.packageManager.canRequestPackageInstalls()) {
                error = "Allow \"Install unknown apps\" for this app, then tap Update again."
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            } else scope.launch {
                error = null
                progress = 0f
                val apk = File(context.cacheDir, "updates/Swiftlet.apk")
                val ok = withContext(Dispatchers.IO) { downloadApk(v, apk) { progress = it } }
                progress = null
                if (ok) { version = null; install(context, apk) }
                else error = "Download failed. Check your connection and try again."
            }
        }, style = CouiButtonStyle.Primary, enabled = !busy)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            progress?.let {
                if (Build.VERSION.SDK_INT >= 33) ProgressBar(progress = it, playing = false, modifier = Modifier.fillMaxWidth())
                BasicText("Downloading ${(it * 100).toInt()}%", modifier = Modifier.offset(y = (-12).dp), style = TextStyle(color = CouiTheme.contentColor, fontSize = 14.sp))
            }
            error?.let { BasicText(it, modifier = Modifier.offset(y = (-12).dp), style = TextStyle(color = Color(0xFFE57373), fontSize = 14.sp)) }
        }
    }
}
