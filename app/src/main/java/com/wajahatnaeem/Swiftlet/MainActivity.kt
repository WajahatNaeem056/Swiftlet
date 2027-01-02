package com.wajahatnaeem.Swiftlet

import androidx.compose.foundation.layout.statusBarsPadding
import android.widget.Toast
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import android.Manifest
import android.content.ClipboardManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.app.DownloadManager
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.os.PowerManager
import android.net.Uri
import java.net.URL
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import android.media.MediaScannerConnection
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.progressbar.ProgressBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.textfield.TextField
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBarButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Filled house with rounded corners and a door, to sit beside COUI's solid gear. */
private val HomeIcon: ImageVector = ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(10.5f, 3.6f); quadTo(12f, 2.4f, 13.5f, 3.6f)
        lineTo(19.5f, 8.4f); quadTo(21f, 9.6f, 21f, 11.5f)
        lineTo(21f, 18.5f); quadTo(21f, 21f, 18.5f, 21f)
        lineTo(15f, 21f); lineTo(15f, 15.5f); quadTo(15f, 14f, 13.5f, 14f)
        lineTo(10.5f, 14f); quadTo(9f, 14f, 9f, 15.5f)
        lineTo(9f, 21f); lineTo(5.5f, 21f); quadTo(3f, 21f, 3f, 18.5f)
        lineTo(3f, 11.5f); quadTo(3f, 9.6f, 4.5f, 8.4f)
        close()
    }
}.build()

private val GlobeIcon: ImageVector = ImageVector.Builder("Globe", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(12f, 3f); quadTo(21f, 3f, 21f, 12f); quadTo(21f, 21f, 12f, 21f)
        quadTo(3f, 21f, 3f, 12f); quadTo(3f, 3f, 12f, 3f); close()
        moveTo(3f, 12f); lineTo(21f, 12f)
        moveTo(12f, 3f); quadTo(4f, 12f, 12f, 21f); quadTo(20f, 12f, 12f, 3f)
    }
}.build()

private fun chevron(name: String, edge: Float, middle: Float): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
        ) { moveTo(6f, edge); lineTo(12f, middle); lineTo(18f, edge) }
    }.build()

private val OutwardIcon = ImageVector.Builder("Outward", 24.dp, 24.dp, 24f, 24f).apply {
    path(
        stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) { moveTo(7f, 17f); lineTo(17f, 7f); moveTo(9f, 7f); lineTo(17f, 7f); lineTo(17f, 15f) }
}.build()

private const val REPO = "https://github.com/WajahatNaeem056/Swiftlet"

private val PlayIcon = ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
}.build()

private val PauseIcon = ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 5f); lineTo(10.5f, 5f); lineTo(10.5f, 19f); lineTo(7f, 19f); close()
        moveTo(13.5f, 5f); lineTo(17f, 5f); lineTo(17f, 19f); lineTo(13.5f, 19f); close()
    }
}.build()

private fun solid(name: String, draw: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black), pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd, pathBuilder = draw)
    }.build()

// Settings icons for the "Shared links" rows
private fun outline(name: String, draw: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = draw
        )
    }

private val FloatingIcon: ImageVector = outline("Floating") {
    moveTo(7f, 4f); lineTo(17f, 4f); quadTo(21f, 4f, 21f, 8f); lineTo(21f, 16f)
    quadTo(21f, 20f, 17f, 20f); lineTo(7f, 20f); quadTo(3f, 20f, 3f, 16f)
    lineTo(3f, 8f); quadTo(3f, 4f, 7f, 4f); close()
}.apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(10.8f, 13.5f)
        arcToRelative(3.5f, 3.5f, 0f, true, true, 7f, 0f)
        arcToRelative(3.5f, 3.5f, 0f, true, true, -7f, 0f)
        close()
    }
}.build()

private val GrabIcon: ImageVector = outline("Grab") {
    moveTo(12f, 3.5f); lineTo(12f, 15f)
    moveTo(7f, 10.5f); lineTo(12f, 15.5f); lineTo(17f, 10.5f)
    moveTo(3.5f, 17f); lineTo(3.5f, 20.5f); lineTo(20.5f, 20.5f); lineTo(20.5f, 17f)
}.build()

// Outlined film clapper with a play triangle
private val VideoIcon: ImageVector = ImageVector.Builder("Video", 24.dp, 24.dp, 24f, 24f).apply {
    path(
        stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(6f, 4.5f); lineTo(18f, 4.5f); quadTo(21f, 4.5f, 21f, 7.5f); lineTo(21f, 16.5f)
        quadTo(21f, 19.5f, 18f, 19.5f); lineTo(6f, 19.5f); quadTo(3f, 19.5f, 3f, 16.5f)
        lineTo(3f, 7.5f); quadTo(3f, 4.5f, 6f, 4.5f); close()
        moveTo(3f, 9f); lineTo(21f, 9f)
        moveTo(8f, 4.5f); lineTo(10f, 9f)
        moveTo(14f, 4.5f); lineTo(16f, 9f)
        moveTo(10.5f, 11.8f); lineTo(14.5f, 14f); lineTo(10.5f, 16.2f); close()
    }
}.build()

private val ImageIcon = solid("Image") {
    moveTo(3f, 4f); lineTo(21f, 4f); lineTo(21f, 20f); lineTo(3f, 20f); close()
    moveTo(5f, 18f); lineTo(10f, 11f); lineTo(13f, 15f); lineTo(15f, 13f); lineTo(19f, 18f); close()
}

private val AudioIcon = solid("Audio") {
    moveTo(10f, 4f); lineTo(19f, 4f); lineTo(19f, 8f); lineTo(13f, 8f); lineTo(13f, 17f)
    arcTo(3.5f, 3.5f, 0f, true, true, 10f, 13.6f); close()
}

private val ApkIcon = solid("Apk") {
    moveTo(3f, 18f); arcTo(9f, 9f, 0f, false, true, 21f, 18f); close()
    moveTo(7f, 14f); lineTo(9f, 14f); lineTo(9f, 16f); lineTo(7f, 16f); close()
    moveTo(15f, 14f); lineTo(17f, 14f); lineTo(17f, 16f); lineTo(15f, 16f); close()
}

private val ArchiveIcon = solid("Archive") {
    moveTo(3f, 4f); lineTo(21f, 4f); lineTo(21f, 8f); lineTo(3f, 8f); close()
    moveTo(4f, 9.5f); lineTo(20f, 9.5f); lineTo(20f, 20f); lineTo(4f, 20f); close()
    moveTo(9f, 12f); lineTo(15f, 12f); lineTo(15f, 14f); lineTo(9f, 14f); close()
}

private val FileIcon = solid("File") {
    moveTo(5f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(5f, 21f); close()
}

private val TickIcon: ImageVector = ImageVector.Builder("Tick", 24.dp, 24.dp, 24f, 24f).apply {
    path(
        stroke = SolidColor(Color.Black), strokeLineWidth = 3.5f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ) { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
}.build()

private val ExpandMore = chevron("ExpandMore", 9f, 15f)
private val ExpandLess = chevron("ExpandLess", 15f, 9f)

open class MainActivity : ComponentActivity() {
    private var themeMode by mutableIntStateOf(0)      // 0 follows the phone, 1 light, 2 dark

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        themeMode = getSharedPreferences("ui", MODE_PRIVATE).getInt("theme", 0)
        applyNightMode()
        if (savedInstanceState == null) openUrl = webLink(intent)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        val shared = intent?.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        // Set by the floating icon: show only the video card, over the current app
        val video = intent?.getStringExtra("video")?.let { JSONObject(it) }
        setContent {
            val dark = if (themeMode == 0) isSystemInDarkTheme() else themeMode == 2
            // Status and navigation bar icons follow the app's theme, not only the phone's
            SideEffect {
                val clear = android.graphics.Color.TRANSPARENT
                val bars = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                enableEdgeToEdge(bars, bars)
            }
            CouiTheme(darkTheme = dark) {
                // Lets dropdown menus blur the screen behind them, as in OnePlus Updater
                ProvideCouiMenuBackdrop { windowSource ->
                    Box(Modifier.fillMaxSize().then(windowSource).background(if (video == null) CouiTheme.colorScheme.background else Color(0x99000000))) {
                        if (video == null) { Screen(shared); AppUpdatePrompt() }
                        else Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                .background(CouiTheme.colorScheme.background)
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding().padding(top = 16.dp, bottom = 40.dp)
                        ) {
                            VideoCard(video, enabled = true) { downloadShared(shared, it); finish() }
                            Action(tr("Cancel"), primary = false, color = CouiDialogDefaults.colors(CouiTheme.isDark).destructive) { finish() }
                        }
                    }
                }
            }
        }
    }

    /** Web pages take light or dark from the app's configuration, so the chosen theme has to be set there. */
    private fun applyNightMode() = getSystemService(android.app.UiModeManager::class.java).setApplicationNightMode(
        when (themeMode) {
            1 -> android.app.UiModeManager.MODE_NIGHT_NO
            2 -> android.app.UiModeManager.MODE_NIGHT_YES
            else -> android.app.UiModeManager.MODE_NIGHT_AUTO
        })

    // Handled here so that open tabs survive a theme change
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        theme.applyStyle(R.style.AppTheme, true)
    }

    @Composable
    private fun Screen(shared: String) {
        val prefs = remember { getSharedPreferences("ui", MODE_PRIVATE) }
        val scope = rememberCoroutineScope()
        var tab by remember { mutableIntStateOf(0) }
        LaunchedEffect(openUrl) {
            openUrl?.let { url -> openUrl = null; theBrowser().newTab(url); tab = 2 }
        }
        var link by remember { mutableStateOf(shared) }
        var connections by remember { mutableIntStateOf(listOf(16, 8, 4, 1).first { it <= prefs.getInt("connections", 4).coerceAtLeast(1) }) }
        var split by remember { mutableIntStateOf(prefs.getInt("split", 4)) }
        var verify by remember { mutableStateOf(prefs.getBoolean("verify", true)) }
        var bottomAddress by remember { mutableStateOf(prefs.getBoolean("bottom_bar", false)) }
        var signedIn by remember { mutableStateOf<Boolean?>(null) }
        var status by remember { mutableStateOf(JSONObject()) }
        var history by remember { mutableStateOf(JSONArray()) }
        var error by remember { mutableStateOf("") }
        var working by remember { mutableStateOf(false) }
        var confirmClear by remember { mutableStateOf(false) }
        var selected by remember { mutableStateOf<JSONObject?>(null) }
        var limit by remember { mutableIntStateOf(prefs.getInt("limit", 3).coerceIn(1, 4)) }
        var proxyPage by remember { mutableStateOf(false) }
        var telegramPage by remember { mutableStateOf(false) }
        var demo by remember { mutableStateOf(false) }     // the sample Telegram walkthrough
        var downloadPage by remember { mutableStateOf(false) }
        var legalPage by remember { mutableStateOf<Pair<String, List<Pair<String, String>>>?>(null) }
        // Links of the rows picked by long press, to delete together
        var marked by remember { mutableStateOf(setOf<String>()) }
        var filter by remember { mutableIntStateOf(0) }   // all, active, finished
        var info by remember { mutableStateOf<JSONObject?>(null) }
        var deleting by remember { mutableStateOf(emptySet<String>()) }
        // The message link for which the range sheet is open
        var ranging by remember { mutableStateOf<MatchResult?>(null) }
        var allOn by remember { mutableStateOf(prefs.getBoolean("all", false)) }     // Grab all
        // The web page video waiting for a choice in the sheet
        var whole by remember { mutableStateOf<List<JSONObject>?>(null) }     // a playlist waiting for a selection
        var choices by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }     // with the link asked for
        var card by remember(link) { mutableStateOf<JSONObject?>(null) }     // Home: the video in the field

        fun py(block: suspend () -> Unit) {
            scope.launch {
                working = true
                error = ""
                try {
                    withContext(Dispatchers.IO) { block() }
                } catch (e: Exception) {
                    error = e.message ?: e.javaClass.simpleName
                }
                working = false
            }
        }

        // Separate from the list refresh: this connects to Telegram and can block for a long time
        LaunchedEffect(Unit) {
            while (true) {
                try {
                    if (signedIn == null) withContext(Dispatchers.IO) {
                        signedIn = bridge(this@MainActivity).callAttr("signed_in").toBoolean()
                    }
                } catch (_: Exception) {
                    // Telegram unreachable: retried below, and no concern of other links
                }
                delay(5000)
            }
        }

        LaunchedEffect(Unit) {
            while (true) {
                try {
                    withContext(Dispatchers.IO) {
                        val b = bridge(this@MainActivity)
                        status = JSONObject(b.callAttr("status").toString())
                        history = JSONArray(b.callAttr("history").toString())
                    }
                } catch (e: Exception) {
                    error = e.message ?: ""
                }
                delay(700)
            }
        }

        val jobs = status.optJSONObject("jobs") ?: JSONObject()
        val queued = status.optJSONArray("queued")?.let { q -> (0 until q.length()).map { q.getString(it) } }.orEmpty()
        // Asked once on Android 16+: download progress outside the app (Live Alerts)
        var askLive by remember { mutableStateOf(Build.VERSION.SDK_INT >= 36 && !prefs.getBoolean("asked_live", false)) }
        fun answered() {
            askLive = false
            prefs.edit().putBoolean("asked_live", true).apply()
        }
        if (askLive) Dialog(
            onDismissRequest = { answered() },
            title = tr("Turn on Live Alerts"),
            message = tr("See download progress on the status bar without opening Swiftlet. Turn on Live Alerts or Live Updates on the next screen."),
            confirmAction = CouiDialogAction(tr("Turn on"), {
                answered()
                openLiveSettings()
            }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction(tr("Not now"), { answered() })
        )
        if (confirmClear) Dialog(
            onDismissRequest = { confirmClear = false },
            title = tr("Clear history?"),
            message = tr("Failed downloads and their unfinished files are deleted. Paused downloads are kept. Finished files stay on your phone."),
            confirmAction = CouiDialogAction(tr("Clear"), {
                confirmClear = false
                py { bridge(this@MainActivity).callAttr("clear_history") }
            }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction(tr("Cancel"), { confirmClear = false })
        )
        if (deleting.isNotEmpty()) Dialog(
            onDismissRequest = { deleting = emptySet() },
            title = if (deleting.size == 1) tr("Delete this download?") else tr("Delete %d downloads?").format(deleting.size),
            message = tr("The files are removed from your phone. This cannot be undone."),
            confirmAction = CouiDialogAction(tr("Delete"), {
                val links = deleting
                deleting = emptySet()
                marked = emptySet()
                py { delete(links, history) }
            },
                // Filled pill with red text, like the delete dialog in the ColorOS gallery
                colors = CouiButtonDefaults.secondaryColors().copy(
                    content = CouiDialogDefaults.colors(CouiTheme.isDark).destructive)),
            dismissAction = CouiDialogAction(tr("Cancel"), { deleting = emptySet() },
                colors = CouiButtonDefaults.secondaryColors())
        )
        fun start(url: String, quality: Int) {
            startForegroundService(
                Intent(this@MainActivity, DownloadService::class.java)
                    .putExtra("link", url).putExtra("connections", connections).putExtra("split", split)
                    .putExtra("verify", verify).putExtra("sha", "").putExtra("quality", quality).putExtra("limit", limit)
            )
        }
        fun startAll(urls: List<String>, quality: Int = 0) {
            startForegroundService(
                Intent(this@MainActivity, DownloadService::class.java)
                    .putStringArrayListExtra("links", ArrayList(urls))
                    .putExtra("connections", connections).putExtra("split", split)
                    .putExtra("verify", verify).putExtra("sha", "").putExtra("quality", quality).putExtra("limit", limit)
            )
        }
        // Only something to choose is shown; without that the download just starts
        suspend fun offer(url: String, show: (JSONObject) -> Unit) {
            val found = JSONObject(bridge(this@MainActivity).callAttr("qualities", url).toString())
            withContext(Dispatchers.Main) {
                val list = found.getJSONArray("list")
                if (found.optJSONObject("audio") != null || list.length() > 1) show(found)
                else start(url, if (found.optBoolean("photo")) -1 else list.optJSONObject(0)?.optInt("p") ?: 0)
            }
        }
        ranging?.let { found ->
            RangeSheet(found.groupValues[2], found.groupValues[3],
                close = { ranging = null },
                range = { from, to -> ranging = null; start("https://t.me/${found.groupValues[2]}/$from?to=$to", 0) })
        }
        info?.let { h -> Details(h) { info = null } }
        selected?.let { h ->
            val url = h.getString("link")
            val needsLogin = Regex("(^|//|www\\.)(t\\.me|telegram\\.me)/|^tg:").containsMatchIn(url)
            val active = jobs.has(url) || url in queued
            val note = h.optString("note")
            Dialog(
                onDismissRequest = { selected = null },
                title = jobs.optJSONObject(url)?.optString("name")?.ifEmpty { null } ?: h.optString("name"),
                message = if (active) tr("Cancel download deletes the unfinished file.")
                    else "${amount(h.optLong("size"))} · ${h.optString("status")}" + if (note.isEmpty()) "" else "\n$note",
                neutralAction = CouiDialogAction(if (active) tr("Pause") else tr("Resume"), {
                    selected = null
                    if (active) py { bridge(this@MainActivity).callAttr("pause", url) }
                    else start(url, h.optInt("quality"))
                }, enabled = active || signedIn == true || !needsLogin, style = CouiButtonStyle.Primary),
                confirmAction = CouiDialogAction(if (active) tr("Cancel download") else tr("Delete"), {
                    selected = null
                    py { bridge(this@MainActivity).callAttr("cancel", url) }
                }, colors = CouiButtonDefaults.secondaryColors().copy(
                    content = CouiDialogDefaults.colors(CouiTheme.isDark).destructive)),
                dismissAction = CouiDialogAction(tr("Close"), { selected = null })
            )
        }
        BackHandler(proxyPage) { proxyPage = false; error = "" }
        BackHandler(telegramPage) { telegramPage = false; error = "" }
        BackHandler(telegramPage && demo) { demo = false }
        BackHandler(downloadPage) { downloadPage = false; error = "" }
        BackHandler(legalPage != null) { legalPage = null }
        BackHandler(marked.isNotEmpty()) { marked = emptySet() }
        Scaffold(bottomBar = { if (browser?.floating != true && !((proxyPage || telegramPage || downloadPage || legalPage != null) && tab != 2) && !(tab == 2 && (browser?.panel in listOf("tabs", "history", "filters", "bookmarks", "permissions", "settings") || browser?.barHidden == true)) && !(tab == 2 && bottomAddress && theBrowser().page.address != HOME_PAGE)) Tabs(tab) { tab = it; error = ""; marked = emptySet() } }) { pad ->
            if (tab == 2) {
                val light = CouiTheme.contentColor.luminance() < 0.5f
                fun topColor() = browser?.takeIf { it.panel == "" || it.panel == "menu" }?.page
                    ?.let { if (it.address != HOME_PAGE) it.color else if (browser?.query == null) homeTint(light) else null }
                    ?.takeIf { (it.luminance() > 0.5f) == light } ?: Color.Transparent
                BrowserPage(
                    theBrowser(),
                    Modifier.fillMaxSize().background(topColor()).padding(top = pad.calculateTopPadding()),
                    bottom = pad.calculateBottomPadding(),
                    download = { start(it, 0) },
                    youtube = { url ->                    // the sheet opens over the page
                        fun say(text: String) = Toast.makeText(this@MainActivity, text, Toast.LENGTH_SHORT).show()
                        say(tr("Checking..."))
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { offer(url) { choices = url to it } }
                            } catch (e: Exception) {
                                say(e.message ?: e.javaClass.simpleName)
                            }
                        }
                    },
                    playlist = { url ->
                        fun say(text: String) = Toast.makeText(this@MainActivity, text, Toast.LENGTH_SHORT).show()
                        say(tr("Reading playlist..."))
                        scope.launch {
                            try {
                                whole = withContext(Dispatchers.IO) {
                                    val found = JSONArray(bridge(this@MainActivity).callAttr("expand_details", url).toString())
                                    (0 until found.length()).map { found.getJSONObject(it) }
                                }
                            } catch (e: Exception) {
                                say(e.message ?: e.javaClass.simpleName)
                            }
                        }
                    },
                    exit = { tab = 0 },
                    atBottom = bottomAddress,
                    moveBar = { bottomAddress = it; prefs.edit().putBoolean("bottom_bar", it).apply() },
                    app = { tab = it; error = ""; marked = emptySet() }
                )
                return@Scaffold
            }
            Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())
                .verticalScroll(key(proxyPage, telegramPage, downloadPage, legalPage) { rememberScrollState() }).padding(bottom = pad.calculateBottomPadding())) {
                legalPage?.takeIf { tab != 0 }?.let { (title, sections) ->
                    PageHeader(title) { legalPage = null }
                    LegalText(sections)
                    return@Column
                }
                if (proxyPage) {
                    PageHeader(tr("Proxy")) { proxyPage = false; error = "" }
                    if (error.isNotEmpty()) Note(error)
                    Proxy(working, ::py) { signedIn = null }
                    return@Column
                }
                if (telegramPage && demo) {
                    PageHeader("Telegram demo") { demo = false }
                    Demo { demo = false }
                    return@Column
                }
                if (telegramPage) {
                    PageHeader(tr("Telegram")) { telegramPage = false; error = "" }
                    if (error.isNotEmpty()) Note(error)
                    if (signedIn == null) Note(tr("Connecting to Telegram. If this takes long, check your VPN or proxy."))
                    if (signedIn == false) Login(working, ::py) { signedIn = true }
                    if (signedIn != true) Action("Try demo", primary = false) { demo = true }
                    if (signedIn == true) Group(title = tr("Account")) {
                        Item(
                            summary = { Summary(tr("Signed in")) },
                            onClick = { py { bridge(this@MainActivity).callAttr("logout"); signedIn = false } }
                        ) { Title(tr("Log out")) }
                    }
                    Group(title = tr("Download")) {
                        Item(
                            summary = { Summary(tr("Telegram SHA-256 check")) },
                            trailing = {
                                Switch(checked = verify, onCheckedChange = {
                                    verify = it
                                    prefs.edit().putBoolean("verify", it).apply()
                                })
                            }
                        ) { Title(tr("Verify file")) }
                    }
                    return@Column
                }
                if (downloadPage) {
                    PageHeader(tr("Downloads")) { downloadPage = false; error = "" }
                    if (error.isNotEmpty()) Note(error)
                    Group(title = tr("Speed")) {
                        DropdownRow(tr("Simultaneous downloads"), limit, listOf(1, 2, 3, 4), "") {
                            limit = it
                            prefs.edit().putInt("limit", it).apply()
                            py { bridge(this@MainActivity).callAttr("set_limit", it) }
                        }
                        Divider()
                        ConnectionsRow(connections) {
                            connections = it
                            prefs.edit().putInt("connections", it).apply()
                        }
                        Divider()
                        DropdownRow(tr("Min split size"), split, listOf(4, 8, 16, 32, 64, 128, 256, 512), "M") {
                            split = it
                            prefs.edit().putInt("split", it).apply()
                        }
                    }
                    return@Column
                }
                if (marked.isNotEmpty()) Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "${marked.size} selected", Modifier.weight(1f),
                        style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                            fontSize = 24.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold,
                            color = CouiTheme.contentColor
                        )
                    )
                    HeaderAction(tr("Delete"), CouiDialogDefaults.colors(CouiTheme.isDark).destructive) { deleting = marked }
                    HeaderAction(tr("Cancel"), CouiTheme.contentColor) { marked = emptySet() }
                } else if (tab == 0) {
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
                        BasicText(
                            "Swiftlet",
                            style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                                fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold,
                                color = CouiTheme.contentColor
                            )
                        )
                        BasicText(
                            tr("All-in-one video & file downloader"),
                            style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                                fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal,
                                color = CouiTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                } else {
                    // Same compact large title as OnePlus Updater
                    BasicText(
                        tr("Settings"),
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                        style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                            fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold,
                            color = CouiTheme.contentColor
                        )
                    )
                }
                if (error.isNotEmpty()) Note(error)
                if (tab == 0) {
                    Group {
                        TextField(
                            value = link, onValueChange = { link = it }, modifier = Modifier.fillMaxWidth(),
                            placeholder = tr("File link"),
                            trailing = { PasteOrClear(link) { link = it } }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    // Only Telegram links need the Telegram login
                    val telegram = Regex("(^|//|www\\.)(t\\.me|telegram\\.me)/|^tg:").containsMatchIn(link.trim())
                    fun download(quality: Int) = start(link.trim(), quality)
                    // A Telegram message link can start a range
                    val message = Regex("^(https?://)?(?:t\\.me|telegram\\.me)/(c/\\d+|[A-Za-z]\\w+)(?:/\\d+)?/(\\d+)/?(\\?single)?$")
                        .find(link.trim())
                    // Once the qualities are shown, their own button is the only Download
                    if (card == null) {
                        Action(
                            if (working && !telegram) tr("Checking...") else tr("Download"), below = 10.dp,
                            enabled = !working && link.isNotBlank() && (signedIn == true || !telegram)
                        ) {
                            // Video sites show the card first; every other link downloads straight away
                            val video = Regex("(//|\\.|^)(youtube\\.com|youtu\\.be|instagram\\.com|facebook\\.com|fb\\.watch|x\\.com|" +
                                "twitter\\.com|tiktok\\.com|reddit\\.com|redd\\.it|threads\\.net|threads\\.com)/", RegexOption.IGNORE_CASE)
                                .containsMatchIn(link.trim())
                            val show: (JSONObject) -> Unit = { card = it }
                            ranging = message.takeIf { allOn }
                            // A playlist, or an Instagram post that may hold several videos
                            val many = allOn && Regex("youtu\\.?be[^ ]*[?&]list=|instagram\\.com/", RegexOption.IGNORE_CASE)
                                .containsMatchIn(link)
                            if (many) {
                                val asked = link
                                val go: (List<JSONObject>) -> Unit = { whole = it }
                                py {
                                    val found = JSONArray(bridge(this@MainActivity).callAttr("expand_details", asked).toString())
                                    val urls = (0 until found.length()).map { found.getJSONObject(it) }
                                    // a single video gets the card, several are chosen on the selection page
                                    if (urls.size == 1) offer(asked.trim(), show)
                                    else withContext(Dispatchers.Main) { go(urls) }
                                }
                            } else if (ranging == null) if (!video) download(0) else {
                                val asked = link
                                py { offer(asked.trim(), show) }
                            }
                        }
                    }
                    card?.let { video ->
                        VideoCard(video, enabled = true) { download(it); card = null }
                    }
                    if (telegram && signedIn == null) Note(tr("Connecting to Telegram. If this takes long, check your VPN or proxy."))
                    if (signedIn == false) Note(tr("Sign in from Settings to download Telegram links."))
                    val all = (0 until history.length()).map { history.getJSONObject(it) }
                    fun active(h: JSONObject) = h.optString("status") in listOf("paused", "failed", "downloading", "queued")
                    val groups = listOf(all, all.filter { active(it) }, all.filterNot { active(it) })
                    // Chips as wide as their text; the list header's own top space is partly taken back
                    Row(
                        Modifier.fillMaxWidth().layout { measurable, constraints ->
                            val row = measurable.measure(constraints)
                            layout(row.width, row.height - 12.dp.roundToPx()) { row.place(0, 0) }
                        }.padding(horizontal = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "Active", "Finished").forEachIndexed { n, label ->
                            Box(
                                Modifier.height(32.dp).clip(CircleShape)
                                    .background(if (filter == n) CouiTheme.colorScheme.accent
                                        else CouiTheme.contentColor.copy(alpha = 0.1f))
                                    .clickable { filter = n }
                                    .padding(horizontal = if (n == 0) 22.dp else 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "${tr(label)} (${groups[n].size})", maxLines = 1, softWrap = false,
                                    style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                                        fontSize = 14.sp,
                                        color = if (filter == n) Color.White else CouiTheme.contentColor
                                    )
                                )
                            }
                        }
                    }
                    if (history.length() > 0) WideGroup(
                        title = tr("Downloads"),
                        headerActions = {
                            BasicText(
                                text = tr("Clear"), style = boldAction(),
                                modifier = Modifier.clickable { confirmClear = true }.padding(start = 16.dp)
                            )
                        }
                    ) {
                        groups[filter].forEachIndexed { i, h ->
                            if (i > 0) Divider(startIndent = 8.dp, endIndent = 8.dp)
                            val url = h.getString("link")
                            val state = h.optString("status")
                            val unfinished = state in listOf("paused", "failed", "downloading", "queued")
                            val job = jobs.optJSONObject(url)
                            val waiting = url in queued
                            val needsLogin = Regex("(^|//|www\\.)(t\\.me|telegram\\.me)/|^tg:").containsMatchIn(url)
                            val name = job?.optString("name")?.ifEmpty { null } ?: h.optString("name")
                            val size = job?.optLong("size")?.takeIf { it > 0 } ?: h.optLong("size")
                            val got = job?.optLong("received") ?: h.optLong("received", -1)
                            // Row text: percent | size, then speed and time, or "Completed" and time taken
                            val progress = listOfNotNull(
                                if (!unfinished) "100%" else if (size > 0 && got >= 0) "${got * 100 / size}%" else null,
                                if (size > 0) amount(size) else null
                            ).joinToString(" | ")
                            // A range also says how many of its files are ready
                            val count = job?.optString("count") ?: h.optString("count")
                            val spent = (job ?: h).optLong("spent", -1)
                            val speed = job?.takeIf { it.optString("phase") == "downloading" }?.optDouble("speed", 0.0)
                            val state2 = when {
                                speed != null -> rate(speed)
                                job != null -> job.optString("phase").replaceFirstChar { it.uppercase() }
                                waiting -> tr("Queued")
                                !unfinished -> tr("Completed")
                                state == "downloading" || state == "queued" -> tr("Paused")
                                else -> state.replaceFirstChar { it.uppercase() }
                            }
                            val times = when {
                                speed != null -> duration(spent.coerceAtLeast(0)) +
                                    if (speed > 0 && size > 0 && got in 0..size) "/" + duration(((size - got) / speed).toLong()) else ""
                                !unfinished && spent >= 0 -> duration(spent)
                                else -> ""
                            }
                            val going = job != null || waiting
                            val enabled = going || signedIn == true || !needsLogin
                            val path = h.optString("path")
                            val saved = if (!unfinished && path.isNotEmpty()) File(path) else null
                            val shown = saved?.name ?: name
                            fun toggle() { marked = if (url in marked) marked - url else marked + url }
                            Item(
                                modifier = Modifier
                                    .background(if (url in marked) CouiTheme.colorScheme.accent.copy(alpha = 0.12f) else Color.Transparent)
                                    .combinedClickable(onLongClick = { toggle() }, onClick = {
                                    when {
                                        marked.isNotEmpty() -> toggle()
                                        unfinished -> selected = h
                                        saved == null -> link = url
                                        saved.isDirectory -> startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                                        !saved.isFile -> error = tr("File not found: it was moved or deleted.")
                                        else -> open(saved)
                                    }
                                }),
                                icon = { TypeBadge(shown, url in marked, marked.isNotEmpty()) },
                                iconSize = 28.dp,
                                // tighter than COUI's 16dp, so the name gets the width
                                contentPadding = PaddingValues(start = 8.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
                                summary = {
                                    Column(Modifier.fillMaxWidth()) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Stat(progress)
                                            Stat(state2)
                                            Stat(times)
                                        }
                                        if (count.isNotEmpty()) Stat(count)
                                        val note = job?.optString("note") ?: if (state == "failed") h.optString("note") else ""
                                        if (note.isNotEmpty()) Summary(note.lineSequence().first())
                                        if (unfinished && size > 0 && Build.VERSION.SDK_INT >= 33) ProgressBar(
                                            progress = got.coerceAtLeast(0).toFloat() / size, playing = false,
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                        )
                                    }
                                },
                                trailing = {
                                    var menu by remember(url) { mutableStateOf(false) }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Small circle, but the tap area stays 40dp
                                    // Selection mode has no row actions; the space stays so text doesn't move
                                    if (marked.isNotEmpty()) Spacer(Modifier.size(40.dp))
                                    else if (unfinished) Box(
                                        Modifier.size(40.dp).clip(CircleShape)
                                            .clickable(enabled = enabled) {
                                                if (going) py { bridge(this@MainActivity).callAttr("pause", url) }
                                                else start(url, h.optInt("quality"))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            Modifier.size(28.dp).clip(CircleShape)
                                                .background(CouiTheme.contentColor.copy(alpha = if (enabled) 0.18f else 0.08f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                if (going) PauseIcon else PlayIcon, if (going) tr("Pause") else tr("Resume"),
                                                Modifier.size(16.dp),
                                                colorFilter = ColorFilter.tint(CouiTheme.contentColor.copy(alpha = if (enabled) 1f else 0.4f))
                                            )
                                        }
                                    }
                                    if (marked.isEmpty() && !unfinished) Box(Modifier.size(40.dp).clip(CircleShape).clickable { menu = true },
                                        contentAlignment = Alignment.Center) {
                                        BasicText("⋮", style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, color = CouiTheme.contentColor))
                                        val file = saved?.takeIf { it.isFile }
                                        Menu(
                                            expanded = menu, onDismissRequest = { menu = false },
                                            items = listOfNotNull("Details", if (file != null) "Share" else null, "Copy link",
                                                if (!unfinished) "Download again" else null, "Delete")
                                                .map { CouiMenuItem(value = it, text = tr(it)) },
                                            onItemClick = {
                                                menu = false
                                                when (it.value) {
                                                    "Details" -> info = h
                                                    "Share" -> file?.let { f -> share(f) }
                                                    "Copy link" -> getSystemService(ClipboardManager::class.java)
                                                        .setPrimaryClip(android.content.ClipData.newPlainText("link", url))
                                                    "Download again" -> start(url, h.optInt("quality"))
                                                    else -> deleting = setOf(url)
                                                }
                                            },
                                            style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                                        )
                                    }
                                    }
                                }
                            ) { FileName(shown, if (unfinished && h.has("resume")) h.getBoolean("resume") else null) }
                        }
                    }
                } else {
                    Group(title = tr("Appearance")) {
                        val names = listOf("System", "Light", "Dark")
                        DropdownRow(tr("Theme"), themeMode, listOf(0, 1, 2), "", label = { tr(names[it]) },
                            image = ImageVector.vectorResource(        // sun or moon, whichever is showing
                                if (themeMode == 2 || themeMode == 0 && androidx.compose.foundation.isSystemInDarkTheme())
                                    R.drawable.ic_moon else R.drawable.ic_sun),
                            summary = tr("Light or dark look")) {
                            themeMode = it
                            applyNightMode()
                            prefs.edit().putInt("theme", it).apply()
                        }
                    }
                    Group(title = tr("Settings")) {
                        TelegramEntry(signedIn) { telegramPage = true; error = "" }
                        Divider()
                        ProxyEntry { proxyPage = true; error = "" }
                        Divider()
                        NavRow("Downloads", "Speed", CouiIcons.Filled.Transfer) {
                            downloadPage = true; error = ""
                        }
                    }
                    Group(title = tr("Shared links")) {
                        var bubble by remember { mutableStateOf(prefs.getBoolean("bubble", false)) }
                        Item(
                            icon = { Icon(imageVector = FloatingIcon, contentDescription = null) },
                            summary = { Summary(tr("Shared links are checked while you keep browsing")) },
                            trailing = {
                                Switch(checked = bubble, onCheckedChange = {
                                    bubble = it
                                    prefs.edit().putBoolean("bubble", it).apply()
                                    if (it && !Settings.canDrawOverlays(this@MainActivity)) startActivity(
                                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                })
                            }
                        ) { Title(tr("Floating icon")) }
                        Divider()
                        Item(
                            icon = { Icon(imageVector = GrabIcon, contentDescription = null) },
                            summary = { Summary(tr("Everything behind a link, in one tap")) },
                            trailing = {
                                Switch(checked = allOn, onCheckedChange = {
                                    allOn = it
                                    prefs.edit().putBoolean("all", it).apply()
                                })
                            }
                        ) { Title(tr("Grab all")) }
                    }
                    Group(title = tr("Support & About")) {
                        LinkRow("Report a problem", "Tell us what isn’t working", CouiIcons.Filled.Info, "$REPO/issues/new")
                        Divider()
                        NavRow("Privacy Policy", "How your data is handled", CouiIcons.Filled.PrivacyLock) { legalPage = PRIVACY }
                        Divider()
                        NavRow("Terms and Conditions", "Rules for using Swiftlet", CouiIcons.Filled.ScanDocument) { legalPage = TERMS }
                    }
                }
            }
        }
        whole?.let { videos ->
            PlaylistSheet(videos, close = { whole = null }) { urls, quality -> whole = null; startAll(urls, quality) }
        }
        choices?.let { (url, found) ->
            VideoSheet(found, close = { choices = null }) { quality -> choices = null; start(url, quality) }
        }
    }

    /** Removes finished files and unfinished ones, then their history entries. */
    private fun delete(links: Set<String>, history: JSONArray) {
        val entries = (0 until history.length()).map { history.getJSONObject(it) }.filter { it.getString("link") in links }
        var failed = 0
        for (h in entries) {
            val path = h.optString("path")
            if (h.optString("status") !in listOf("paused", "failed", "downloading", "queued") && path.isNotEmpty()) {
                val file = File(path)
                // Keep the entry if the file is still there, so it is not lost from the list
                if (file.exists() && !(if (file.isDirectory) file.deleteRecursively() else file.delete())) { failed++; continue }
                MediaScannerConnection.scanFile(applicationContext, arrayOf(path), null, null)
            }
            bridge(this).callAttr("cancel", h.getString("link"))
        }
        if (failed > 0) error("Could not delete $failed ${if (failed == 1) "file" else "files"}.")
    }

    /** Outlined pill, so the selection actions stand out from plain links. */
    /** COUI's Group with a wider card: 8dp at the sides instead of 16dp. */
    @Composable
    private fun WideGroup(title: String, headerActions: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
        val colors = CouiPageDefaults.themeColors()
        Column(Modifier.fillMaxWidth().padding(top = CouiPageDefaults.categoryTopSpacing)) {
            Row(Modifier.padding(start = 20.dp, end = 32.dp, top = 8.dp, bottom = 8.dp).heightIn(min = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    title, modifier = Modifier.weight(1f),
                    style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                        fontWeight = FontWeight.SemiBold, color = CouiTheme.contentColor, textAlign = TextAlign.Start
                    )
                )
                headerActions()
            }
            Column(Modifier.padding(horizontal = 8.dp).fillMaxWidth().clip(CouiPageDefaults.shape).background(colors.card),
                content = content)
        }
    }

    @Composable
    private fun HeaderAction(text: String, color: Color, onClick: () -> Unit) {
        // Filled pill, like Cancel in the ColorOS gallery's selection header
        Button(
            modifier = Modifier.padding(start = 10.dp),
            onClick = onClick,
            style = CouiButtonStyle.Secondary,
            colors = CouiButtonDefaults.secondaryColors().copy(
                content = color,
                disabledContent = color.copy(alpha = 0.38f),
            ),
        ) {
            Text(text = text, kind = CouiTextKind.Button, color = color, maxLines = 1)
        }
    }

    private fun date(seconds: Long): String? = if (seconds <= 0) null else
        java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
            .format(java.util.Date(seconds * 1000))

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        val send = Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, "Share"))
    }

    @Composable
    private fun Details(h: JSONObject, close: () -> Unit) {
        val added = h.optLong("added")
        val took = h.optLong("time") - added
        val lines = listOfNotNull(
            "Status: ${h.optString("status")}",
            h.optLong("size").takeIf { it > 0 }?.let { "Size: ${amount(it)}" },
            date(added)?.let { "Added: $it" },
            date(h.optLong("time"))?.let { "Updated: $it" },
            if (added > 0 && h.optString("status") == "done") "Total time: ${took / 60}m ${took % 60}s" else null,
            h.optString("path").takeIf { it.isNotEmpty() }?.let { "Saved to: $it" },
            "Link: ${h.optString("link")}",
            h.optString("note").takeIf { it.isNotEmpty() }?.let { "Note: $it" }
        )
        Dialog(onDismissRequest = close, title = h.optString("name"), message = lines.joinToString("\n"),
            confirmAction = CouiDialogAction(tr("Close"), close))
    }

    /** The video card as a sheet from the bottom, over a web page. */
    @Composable
    private fun VideoSheet(video: JSONObject, close: () -> Unit, download: (Int) -> Unit) {
        BackHandler(onBack = close)
        Box(Modifier.fillMaxSize().background(Color(0x99000000))
            .clickable(interactionSource = null, indication = null, onClick = close),
            contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.statusBarsPadding().fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(CouiTheme.colorScheme.background)
                    .clickable(interactionSource = null, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(top = 8.dp, bottom = 12.dp)
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape)
                    .background(CouiTheme.colorScheme.onSurfaceVariant))
                Spacer(Modifier.height(8.dp))
                VideoCard(video, enabled = true, download)
                Action(tr("Cancel"), primary = false, color = CouiDialogDefaults.colors(CouiTheme.isDark).destructive,
                    onClick = close)
            }
        }
    }

    /** Sheet from the bottom: the first and last message of a range. */
    @Composable
    private fun RangeSheet(
        chat: String, first: String, close: () -> Unit, range: (Int, Int) -> Unit
    ) = androidx.compose.ui.window.Dialog(
        onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var from by remember { mutableStateOf(first) }
        var to by remember { mutableStateOf("") }
        // a whole link may be pasted: its last number counts
        fun number(text: String) = Regex("(\\d+)\\D*$").find(text.substringBefore('?'))?.groupValues?.get(1)?.toIntOrNull()
        val a = number(from)
        val b = number(to)
        val count = if (a != null && b != null) kotlin.math.abs(b - a) + 1 else 0
        Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = close),
            contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    // Solid: the theme's card colour is see-through and the list showed behind
                    .background(if (CouiTheme.isDark) Color(0xFF1C1C1E) else Color.White)
                    .clickable(interactionSource = null, indication = null) {}
                    .navigationBarsPadding().imePadding().padding(top = 20.dp, bottom = 12.dp)
            ) {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Title(tr("Download range"))
                    Summary(if (chat.startsWith("c/")) tr("Private chat") else chat)
                }
                RangeField(tr("From"), from, "Message number or link") { from = it }
                RangeField(tr("To"), to, "Message number or link") { to = it }
                Spacer(Modifier.height(16.dp))
                Action(
                    if (count > 0) "Download $count messages" else tr("Download range"),
                    enabled = count in 1..5000, below = 0.dp
                ) { range(minOf(a!!, b!!), maxOf(a, b)) }
            }
        }
    }

    /** A labelled input in its own box, so it can be seen on the sheet. */
    @Composable
    private fun RangeField(label: String, value: String, hint: String, set: (String) -> Unit) =
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            Box(Modifier.padding(start = 8.dp, bottom = 4.dp)) { Summary(label) }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(CouiTheme.contentColor.copy(alpha = 0.08f))) {
                Field(value, hint, KeyboardType.Uri, set = set)
            }
        }

    /** Opens with the default app for this type, or lets Android ask which one. */
    private fun open(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        fun view(mime: String) = runCatching {
            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
        view(type).recoverCatching { if (it is ActivityNotFoundException) view("*/*").getOrThrow() else throw it }
            .onFailure { runCatching { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) } }
    }

    /** One line, cut in the middle so the start and the extension stay visible. */
    @Composable
    private fun FileName(name: String, resume: Boolean? = null) = Row {
        val style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(color = CouiTheme.contentColor)
        // the name gives way, so the Resume mark is always whole
        BasicText(name, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.MiddleEllipsis, style = style)
        if (resume != null) BasicText(
            buildAnnotatedString {
                append(" (Resume: ")
                withStyle(SpanStyle(color = if (resume) Color(0xFF2EAD5B) else Color(0xFFE5484D))) {
                    append(tr(if (resume) "Yes" else "No"))
                }
                append(")")
            },
            maxLines = 1, softWrap = false, style = style
        )
    }

    /** Icon for the file type. */
    @Composable
    private fun TypeBadge(name: String, marked: Boolean, selecting: Boolean) {
        val ext = name.substringAfterLast('.', "").lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext).orEmpty()
        // One plain colour: no thumbnails or tinted tiles
        val gray = CouiTheme.colorScheme.onSurfaceVariant
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (marked) Box(
                Modifier.size(28.dp).clip(CircleShape).background(CouiTheme.colorScheme.accent),
                contentAlignment = Alignment.Center
            ) { Image(TickIcon, "Selected", Modifier.size(22.dp), colorFilter = ColorFilter.tint(Color.White)) }
            else if (selecting) Box(Modifier.size(22.dp).border(2.dp, gray, CircleShape))
            else Image(
                when {
                    mime.startsWith("video/") -> VideoIcon
                    mime.startsWith("image/") -> ImageIcon
                    mime.startsWith("audio/") -> AudioIcon
                    ext == "apk" -> ApkIcon
                    ext in listOf("zip", "rar", "7z", "gz", "xz", "tar") -> ArchiveIcon
                    else -> FileIcon
                },
                null, Modifier.size(26.dp),
                // the thin video outline is faint on the light theme
                colorFilter = ColorFilter.tint(
                    if (mime.startsWith("video/") && CouiTheme.contentColor.luminance() < 0.5f)
                        CouiTheme.contentColor.copy(alpha = 0.75f) else gray)
            )
        }
    }

    /** Same COUI dropdown as OnePlus Updater: opens on the right, under the value. */
    /** Thumbnail, title and quality picker; nothing downloads until the button is tapped. */
    @Composable
    private fun VideoCard(video: JSONObject, enabled: Boolean, onDownload: (Int) -> Unit) {
        val list = video.getJSONArray("list")
        // 0 means "take what the site has", for sites that name no qualities
        val options = (0 until list.length()).map { list.getJSONObject(it).getInt("p") }.ifEmpty { listOf(if (video.optBoolean("photo")) -1 else 0) }   // -1 is a photo
        fun label(p: Int): String {
            if (p == -1) return tr("Photo")
            if (p == 0) return tr("Best available")
            val size = (0 until list.length()).map { list.getJSONObject(it) }.first { it.getInt("p") == p }.optLong("size")
            return if (size > 0) "${p}p · ${mb(size)}" else "${p}p"
        }
        var picked by remember(video) { mutableStateOf(options.firstOrNull { it in 1..720 } ?: options.last()) }
        var open by remember { mutableStateOf(false) }
        var thumb by remember(video) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(video) {
            thumb = withContext(Dispatchers.IO) {
                val urls = video.getJSONArray("thumbs")
                (0 until urls.length()).firstNotNullOfOrNull { i ->
                    runCatching {
                        val c = URL(urls.getString(i)).openConnection()
                        c.connectTimeout = 10_000
                        c.readTimeout = 10_000
                        c.getInputStream().use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                    }.getOrNull()
                }
            }
        }
        val sounds = video.optJSONObject("audio")?.optJSONArray("list")
        val rates = (0 until (sounds?.length() ?: 0)).map { sounds!!.getJSONObject(it) }
        // the best M4A stays the default; Opus is there for whoever picks it
        val usual = rates.indexOfFirst { it.optString("ext") == "m4a" }.coerceAtLeast(0)
        var rate by remember(video) { mutableStateOf(usual) }
        var audioOpen by remember { mutableStateOf(false) }
        fun audioLabel(i: Int): String {
            val size = rates[i].optLong("size")
            val kind = if (rates[i].optString("ext") == "webm") "Opus" else "M4A"
            return "${rates[i].getInt("kbps")} kbps $kind" + if (size > 0) " · ${mb(size)}" else ""
        }
        Group {
            thumb?.let {
                Image(it, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
            }
            Item { Title(video.getString("title")) }
            // Sites that name no qualities download the best one, so there is nothing to pick
            if (picked > 0) {
                Divider()
                Item(
                    onClick = { open = true },
                    trailing = {
                        Box {
                            Summary(label(picked))
                            Menu(
                                expanded = open, onDismissRequest = { open = false },
                                items = options.map { CouiMenuItem(value = it, text = label(it)) },
                                onItemClick = { open = false; picked = it.value },
                                style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                            )
                        }
                    }
                ) { Title(tr("Video quality")) }
            }
            // best first, so the first one is the default
            if (rates.isNotEmpty()) {
                Divider()
                Item(
                    onClick = { audioOpen = true },
                    trailing = {
                        Box {
                            Summary(audioLabel(rate))
                            Menu(
                                expanded = audioOpen, onDismissRequest = { audioOpen = false },
                                items = rates.indices.map { CouiMenuItem(value = it, text = audioLabel(it)) },
                                onItemClick = { audioOpen = false; rate = it.value },
                                style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                            )
                        }
                    }
                ) { Title(tr("Audio quality")) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Action(if (picked > 0) "Download ${label(picked)}" else tr(if (picked == 0 && video.has("audio")) "Download Video + Audio" else "Download"), enabled = enabled, primary = false) { onDownload(picked) }
        video.optJSONObject("audio")?.let {
            val size = it.optLong("size")
            // -2 is the best M4A sound; another quality is asked for as minus its kbps
            val picks = if (rates.isNotEmpty()) rates[rate].optLong("size") else size
            val text = if (picks > 0) "${tr("Audio only")} · ${mb(picks)}" else tr("Audio only")
            Action(text, enabled = enabled, primary = false) { onDownload(if (rate == usual) -2 else -rates[rate].getInt("kbps")) }
        }
        video.optString("why").let { if (it.isNotEmpty()) Note(it) }
    }

    private fun downloadShared(link: String, quality: Int) {
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        startForegroundService(Intent(this, DownloadService::class.java)
            .putExtra("link", link).putExtra("quality", quality)
            .putExtra("connections", prefs.getInt("connections", 4)).putExtra("split", prefs.getInt("split", 4))
            .putExtra("verify", prefs.getBoolean("verify", true)).putExtra("sha", "")
            .putExtra("limit", prefs.getInt("limit", 3)))
    }

    private fun openLiveSettings() {
        if (Build.VERSION.SDK_INT < 36) return
        // The Live Updates page if Android has it blocked, else the app's notification page where phone makers put their switch
        val blocked = !getSystemService(android.app.NotificationManager::class.java).canPostPromotedNotifications()
        fun page(action: String) = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        runCatching {
            startActivity(page(if (blocked) Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS))
        }.onFailure { runCatching { startActivity(page(Settings.ACTION_APP_NOTIFICATION_SETTINGS)) } }
    }


    @Composable
    private fun ConnectionsRow(value: Int, onPick: (Int) -> Unit) =
        DropdownRow(tr("Parallel connections"), value, listOf(1, 4, 8, 16), "", onPick = onPick)

    @Composable
    private fun DropdownRow(title: String, value: Int, options: List<Int>, unit: String, label: (Int) -> String = { "$it$unit" },
                            image: ImageVector? = null, summary: String? = null, onPick: (Int) -> Unit) {
        var open by remember { mutableStateOf(false) }
        val gray = CouiTheme.colorScheme.onSurfaceVariant
        Item(
            onClick = { open = true },
            icon = image?.let { { Icon(imageVector = it, contentDescription = null) } },
            summary = summary?.let { { Summary(it) } },
            trailing = {
                Box {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Summary(label(value))
                        Image(if (open) ExpandLess else ExpandMore, null, Modifier.size(22.dp), colorFilter = ColorFilter.tint(gray))
                    }
                    Menu(
                        expanded = open, onDismissRequest = { open = false },
                        items = options.map { CouiMenuItem(value = it, text = label(it)) },
                        onItemClick = { open = false; onPick(it.value) },
                        style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                    )
                }
            }
        ) { Title(title) }
    }

    private var browser: Browser? = null

    // this activity is exported, so any app can send the extra: take web addresses only
    private fun webLink(intent: Intent?) = intent?.getStringExtra("open")
        ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    private var openUrl by mutableStateOf<String?>(null)     // a web link from another app
    private var permitted: ((Boolean) -> Unit)? = null

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        // approximate location alone is enough
        permitted?.invoke(result.isNotEmpty() && (result.values.all { it } ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true))
        permitted = null
    }

    private fun theBrowser() = browser ?: Browser(this, { filePicker.launch(it) }, { wanted, answer ->
        permitted?.invoke(false)
        permitted = answer
        permissions.launch(wanted)
    }).also { browser = it }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openUrl = webLink(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        browser?.floatFullScreen()
    }

    override fun onPause() {
        browser?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        browser?.resume()
    }

    // a page's "Choose file" button; registered with the activity, as Android requires
    private val filePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        browser?.filesPicked(if (it.resultCode == RESULT_OK) it.data else null)
    }

    override fun onDestroy() {
        browser?.destroy()
        browser = null
        super.onDestroy()
    }

    @Composable
    private fun Tabs(selected: Int, select: (Int) -> Unit) {
        val order = listOf(0, 2, 1)          // Home, Browser, Settings
        if (Build.VERSION.SDK_INT >= 34) {
            NavigationBar(
                items = listOf(
                    CouiNavigationItem(tr("Home"), HomeIcon),
                    CouiNavigationItem(tr("Browser"), GlobeIcon),
                    CouiNavigationItem(tr("Settings"), CouiIcons.Filled.SettingDetail)
                ),
                selectedIndex = order.indexOf(selected),
                onSelection = { select(order[it]) }
            )
        } else {
            Row(Modifier.navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Home", "Browser", "Settings").forEachIndexed { i, name ->
                    Button(
                        modifier = Modifier.weight(1f), text = tr(name), onClick = { select(order[i]) },
                        style = if (order[i] == selected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary
                    )
                }
            }
        }
    }

    /** One sample download of the demo. */
    private class DemoItem(val name: String, val files: Int) {
        var done by mutableFloatStateOf(0f)
        var paused by mutableStateOf(false)
        var saved by mutableStateOf("")
    }

    /**
     * The whole Telegram flow with made-up values, for trying the app without an account.
     * Nothing is sent to or fetched from Telegram; the saved files are sample text.
     */
    @Composable
    private fun Demo(exit: () -> Unit) {
        var step by remember { mutableIntStateOf(0) }
        var check by remember { mutableStateOf(true) }
        val items = remember { mutableStateListOf<DemoItem>() }
        Note("Demo with sample data. Nothing is sent to or downloaded from Telegram.")
        if (step < 3) {
            Group(title = "Sign in (demo), step ${step + 1} of 3", footer = when (step) {
                0 -> "Sample values. In real use, api_id and api_hash come from my.telegram.org"
                1 -> "Sample code. In real use, Telegram sends you a code"
                else -> "Sample password. Asked only if two-step verification is on"
            }) {
                when (step) {
                    0 -> {
                        Item(summary = { Summary("12345") }) { Title("api_id") }
                        Divider()
                        Item(summary = { Summary("0123456789abcdef0123456789abcdef") }) { Title("api_hash") }
                        Divider()
                        Item(summary = { Summary("+00 000 0000000") }) { Title("Phone") }
                    }
                    1 -> Item(summary = { Summary("11111") }) { Title("Login code") }
                    else -> Item(summary = { Summary("********") }) { Title("Two-step verification password") }
                }
            }
            Action(if (step == 0) "Send code" else "Sign in") { step++ }
        } else {
            fun add(name: String, files: Int) {
                if (items.none { it.name == name && it.done < 1f }) items.add(0, DemoItem(name, files))
            }
            Group(title = "Account (demo)") {
                Item(summary = { Summary("Signed in. No real account") }) { Title("Demo user") }
            }
            Spacer(Modifier.height(12.dp))
            Group {
                Item(
                    summary = { Summary("Telegram SHA-256 check") },
                    trailing = { Switch(checked = check, onCheckedChange = { check = it }) }
                ) { Title("Verify file") }
            }
            Group(title = "Single message") {
                Item(summary = { Summary("https://t.me/example_channel/1") }) { Title("Sample link") }
            }
            Spacer(Modifier.height(16.dp))
            Action("Download") { add("sample_file.txt", 1) }
            Group(title = "Range", footer = "Saves every file between two messages, and their text") {
                Item(summary = { Summary("https://t.me/example_channel/1") }) { Title("From") }
                Divider()
                Item(summary = { Summary("https://t.me/example_channel/5") }) { Title("To") }
            }
            Spacer(Modifier.height(16.dp))
            Action("Download 5 messages") { add("example_channel 1 - 5", 5) }
            if (items.isNotEmpty()) Group(title = "Downloads (sample data)") {
                items.forEachIndexed { i, item ->
                    key(item) {
                        if (i > 0) Divider()
                        DemoRow(item, check)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Action("Log out", primary = false) { items.clear(); step = 0 }
        }
        Action("Exit demo", primary = false, onClick = exit)
    }

    @Composable
    private fun DemoRow(item: DemoItem, check: Boolean) {
        var open by remember { mutableStateOf(false) }
        LaunchedEffect(item) {
            while (item.done < 1f) {
                delay(200)
                if (!item.paused) item.done = (item.done + 0.04f).coerceAtMost(1f)
            }
            if (item.saved.isEmpty()) item.saved = withContext(Dispatchers.IO) { saveDemo(item.files) }
        }
        val finished = item.done >= 1f
        Item(
            onClick = { if (finished) open = !open else item.paused = !item.paused },
            summary = {
                Column {
                    val count = if (item.files > 1) "  |  ${(item.done * item.files).toInt()} of ${item.files} files" else ""
                    Summary(when {
                        finished -> "100%$count  |  Completed" + if (check) ", verified (demo)" else ""
                        else -> "${(item.done * 100).toInt()}%$count  |  " +
                            if (item.paused) "Paused, tap to resume" else "Downloading, tap to pause"
                    })
                    if (!finished && Build.VERSION.SDK_INT >= 33) ProgressBar(
                        progress = item.done, playing = false,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    if (finished && item.saved.isNotEmpty()) Summary(if (open) item.saved else "Tap for details")
                }
            }
        ) { Title(item.name) }
    }

    /** Writes the sample text files and says where they are. */
    private fun saveDemo(files: Int): String = runCatching {
        val root = File(android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOWNLOADS), "Swiftlet")
        val folder = if (files > 1) File(root, "demo-range-${System.currentTimeMillis()}") else root
        folder.mkdirs()
        repeat(files) {
            File.createTempFile("swiftlet-demo-${it + 1}-", ".txt", folder)
                .writeText("Swiftlet demo file. It was not downloaded from Telegram.\n")
        }
        val where = if (files > 1) "Download/Swiftlet/${folder.name}" else "Download/Swiftlet"
        "Saved $files sample file(s) to $where"
    }.getOrElse { "Could not save: ${it.message}" }

    @Composable
    private fun Login(working: Boolean, py: (suspend () -> Unit) -> Unit, done: () -> Unit) {
        var apiId by remember { mutableStateOf("") }
        var apiHash by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var step by remember { mutableIntStateOf(0) }

        Group(title = tr("Account"), footer = "api_id and api_hash come from my.telegram.org") {
            when (step) {
                0 -> {
                    Field(apiId, "api_id", KeyboardType.Number) { apiId = it }
                    Divider()
                    Field(apiHash, "api_hash") { apiHash = it }
                    Divider()
                    Field(phone, tr("Phone, e.g. +92..."), KeyboardType.Phone) { phone = it }
                }
                1 -> Field(code, tr("Login code"), KeyboardType.Number) { code = it }
                else -> Field(password, tr("Two-step verification password"), secret = true) { password = it }
            }
        }
        Action(if (step == 0) tr("Send code") else tr("Sign in"), enabled = !working) {
            py {
                val b = bridge(this@MainActivity)
                if (step == 0) {
                    b.callAttr("send_code", apiId.trim(), apiHash, phone)
                    step = 1
                } else if (b.callAttr("sign_in", code, password).toString() == "password") {
                    step = 2
                } else {
                    password = ""
                    done()
                }
            }
        }
        if (step > 0) Action(tr("Start again"), primary = false) { step = 0; code = ""; password = "" }
    }

    @Composable
    private fun LinkRow(title: String, summary: String, image: ImageVector, url: String) = Item(
        onClick = { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
        icon = { Icon(imageVector = image, contentDescription = null) },
        summary = { Summary(tr(summary)) },
        trailing = {
            Icon(imageVector = OutwardIcon, contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant)
        }
    ) { Title(tr(title)) }

    /** Settings row that opens a sub page. */
    @Composable
    private fun NavRow(title: String, summary: String, image: ImageVector, open: () -> Unit) = Item(
        onClick = open,
        icon = { Icon(imageVector = image, contentDescription = null) },
        summary = { Summary(tr(summary)) },
        trailing = {
            Icon(imageVector = CouiIcons.Outlined.Next, contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant)
        }
    ) { Title(tr(title)) }

    @Composable
    private fun TelegramEntry(signedIn: Boolean?, open: () -> Unit) = NavRow(
        "Telegram login",
        when (signedIn) { true -> "Signed in"; false -> "Not signed in"; else -> "Connecting..." },
        ImageVector.vectorResource(R.drawable.ic_paper_plane), open
    )

    /** Settings row that opens the proxy page. */
    @Composable
    private fun ProxyEntry(open: () -> Unit) {
        var summary by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            summary = withContext(Dispatchers.IO) {
                try {
                    val b = bridge(this@MainActivity)
                    val count = b.callAttr("proxy").toString().lines().count { it.isNotBlank() }
                    val state = if (b.callAttr("proxy_on").toBoolean()) "on" else "off"
                    if (count == 0) "Off" else "$count ${if (count == 1) "proxy" else "proxies"}, $state"
                } catch (e: Exception) {
                    ""
                }
            }
        }
        NavRow("Proxy settings", summary, CouiIcons.Filled.ShieldCheck, open)
    }

    @Composable
    private fun PageHeader(title: String, back: () -> Unit) = Row(
        Modifier.padding(start = 16.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackButton(back)
        BasicText(
            title, modifier = Modifier.padding(start = 16.dp),
            style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold,
                color = CouiTheme.contentColor
            )
        )
    }

    @Composable
    private fun Proxy(working: Boolean, py: (suspend () -> Unit) -> Unit, changed: () -> Unit) {
        var links by remember { mutableStateOf(listOf("", "", "")) }
        var saved by remember { mutableStateOf("") }
        var on by remember { mutableStateOf(true) }
        var health by remember { mutableStateOf("") }
        var round by remember { mutableIntStateOf(0) }
        LaunchedEffect(round) {
            health = "Checking..."
            health = withContext(Dispatchers.IO) {
                try {
                    bridge(this@MainActivity).callAttr("check").toString()
                } catch (e: Exception) {
                    "Not working: ${e.message}"
                }
            }
        }
        LaunchedEffect(Unit) {
            saved = withContext(Dispatchers.IO) { bridge(this@MainActivity).callAttr("proxy").toString() }
            on = withContext(Dispatchers.IO) { bridge(this@MainActivity).callAttr("proxy_on").toBoolean() }
            links = fields(saved)
        }
        Group(
            footer = if ("\n" in health) health
            else (if (saved.isEmpty() || !on) "Proxy off" else "Proxy on") + " · " + tr(health)
        ) {
            links.forEachIndexed { i, link ->
                if (i > 0) Divider()
                val set = { value: String -> links = links.toMutableList().also { it[i] = value } }
                TextField(
                    value = link, onValueChange = set, modifier = Modifier.fillMaxWidth(),
                    placeholder = "Proxy link ${i + 1}",
                    trailing = { PasteOrClear(link, set) }
                )
            }
            if (saved.isNotEmpty()) {
                Divider()
                Item(
                    summary = { Summary(tr("Turn off when using a VPN")) },
                    trailing = {
                        Switch(checked = on, onCheckedChange = { value ->
                            if (!working) py {
                                bridge(this@MainActivity).callAttr("set_proxy_on", value)
                                on = value
                                changed()
                                round++
                            }
                        })
                    }
                ) { Title(tr("Use proxy")) }
            }
        }
        Spacer(Modifier.height(8.dp))
        val typed = links.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        val edited = typed != saved
        Action(tr(if (edited) "Save proxy" else "Test connection"), enabled = !working && health != "Checking...", primary = false) {
            if (edited) py {
                bridge(this@MainActivity).callAttr("set_proxy", typed)
                saved = typed
                on = true
                links = fields(saved)
                changed()
                round++
            } else round++
        }
    }

    /** The saved links (one per line) spread over the three fields. */
    private fun fields(saved: String) = (saved.lines() + listOf("", "", "")).take(3)

    /** Paste and Clear. COUI's typeface has its weight built in, so the family is replaced for Bold to show. */
    @Composable
    private fun boldAction() = rememberCouiTextStyle(CouiTextKind.ItemValue).copy(
        color = CouiTheme.contentColor, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold
    )

    /** Empty field: Paste. Filled field: a cross that empties it. */
    @Composable
    private fun PasteOrClear(value: String, set: (String) -> Unit) = BasicText(
        text = if (value.isEmpty()) tr("Paste") else "✕",
        style = boldAction(),
        modifier = Modifier.clickable { if (value.isEmpty()) paste()?.let(set) else set("") }.padding(8.dp)
    )

    @Composable
    private fun Field(value: String, hint: String, type: KeyboardType = KeyboardType.Text, secret: Boolean = false, set: (String) -> Unit) {
        TextField(
            value = value, onValueChange = set, modifier = Modifier.fillMaxWidth(), placeholder = hint,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else type),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None
        )
    }

    @Composable
    private fun Action(
        text: String, enabled: Boolean = true, primary: Boolean = true, below: Dp = 16.dp, color: Color? = null,
        onClick: () -> Unit
    ) {
        val style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary
        val colors = if (primary) CouiButtonDefaults.primaryColors() else CouiButtonDefaults.secondaryColors()
        Button(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = below),
            text = text, onClick = onClick, enabled = enabled,
            style = style, colors = if (color == null) colors else colors.copy(content = color)
        )
    }

    @Composable
    private fun Title(text: String) = Text(text = text, kind = CouiTextKind.ItemTitle)

    @Composable
    private fun Summary(text: String) =
        Text(text = text, kind = CouiTextKind.ItemSummary, color = CouiTheme.colorScheme.onSurfaceVariant)

    /** One column of a download's info line. */
    @Composable
    private fun Stat(text: String) = BasicText(
        text, maxLines = 1, softWrap = false,
        style = rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(
            fontSize = 12.sp, color = CouiTheme.colorScheme.onSurfaceVariant)
    )

    private fun rate(bytes: Double) =
        if (bytes >= 1048576) "%.1f MB/s".format(bytes / 1048576.0) else "${(bytes / 1024).toInt()} KB/s"

    private fun duration(s: Long) = when {
        s >= 3600 -> "%dh%02dm%02ds".format(s / 3600, s / 60 % 60, s % 60)
        s >= 60 -> "%dm%02ds".format(s / 60, s % 60)
        else -> "${s}s"
    }

    @Composable
    private fun Note(text: String) = Text(
        text = text, kind = CouiTextKind.GroupFooter, color = CouiTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 12.dp)
    )

    private fun paste(): String? =
        getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()

    private fun mb(bytes: Long) = "%.1f MB".format(bytes / 1048576.0)

    private fun amount(bytes: Long) =
        if (bytes >= 1L shl 30) "%.2f GB".format(bytes / 1073741824.0) else "${bytes / 1048576} MB"


}
