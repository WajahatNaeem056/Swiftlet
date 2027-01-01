package com.wajahatnaeem.Swiftlet

import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.button.CouiButtonDefaults
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import android.content.Intent
import android.text.format.Formatter
import android.webkit.URLUtil
import android.net.Uri
import android.os.Build
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.menu.CouiMenuDefaults
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.textfield.TextField
import com.itos.coui.topappbar.TopAppBarButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcel
import android.util.Base64
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.*
import android.widget.Toast
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.itos.coui.switch.Switch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.clickable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.chaquo.python.Python
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.theme.CouiTheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream

private val MEDIA = Regex("\\.(mp4|webm|m4v|mov|mkv|m3u8|mpd|mp3|m4a|aac|apk|zip|rar|7z|pdf)$", RegexOption.IGNORE_CASE)
private val SOCIAL = listOf("youtube.com", "youtu.be", "instagram.com", "facebook.com", "fb.watch", "tiktok.com",
    "x.com", "twitter.com", "threads.com", "threads.net", "reddit.com", "snapchat.com")

private fun onSite(url: String, sites: List<String>): Boolean {
    val host = Uri.parse(url).host ?: return false
    return sites.any { host == it || host.endsWith(".$it") }
}

// one video or post, not a home page, feed, search or profile
private val VIDEO_PAGE = Regex(
    """youtu\.be/[\w-]+|youtube\.com/(watch\?(.*&)?v=|shorts/|live/)[\w-]+""" +
        """|instagram\.com/([\w.]+/)?(p|reel|reels|tv)/[\w-]+|instagram\.com/stories/[\w.]+/\d+""" +
        """|facebook\.com/(watch/?\?(.*&)?v=|reel/|share/[rvp]/|[^?]+/videos/|story\.php)|fb\.watch/\w+""" +
        """|tiktok\.com/(@[\w.]+/(video|photo)/\d+|t/\w+)|(vm|vt)\.tiktok\.com/\w+""" +
        """|(x|twitter)\.com/\w+/status/\d+|threads\.(com|net)/(@[\w.]+/post|t)/[\w-]+""" +
        """|reddit\.com/(r|user)/\w+/(comments|s)/\w+|snapchat\.com/(spotlight|t|p)/[\w-]+"""
)

internal const val PRIVATE_PREFS = "browser_private"

private fun copySettings(context: Context, into: android.content.SharedPreferences) {
    val normal = context.getSharedPreferences("browser", Context.MODE_PRIVATE)
    val edit = into.edit().clear()
    for (key in listOf("engine", "home", "language"))
        normal.getString(key, null)?.let { edit.putString(key, it) }
    if (normal.contains("zoom")) edit.putInt("zoom", normal.getInt("zoom", 100))
    for (key in listOf("ads", "popups", "desktop", "js"))
        if (normal.contains(key)) edit.putBoolean(key, normal.getBoolean(key, true))
    normal.getStringSet("allowed", null)?.let { edit.putStringSet("allowed", it) }
    edit.commit()
}

private val ENGINES = linkedMapOf("Google" to "https://www.google.com/search?q=",
    "DuckDuckGo" to "https://duckduckgo.com/?q=", "Bing" to "https://www.bing.com/search?q=")

/** The built-in start page. ".invalid" never resolves; the WebView gets an empty page and Compose draws over it. */
internal const val HOME_PAGE = "https://swiftlet.invalid/"

private const val HAS_VIDEO = "[...document.querySelectorAll('video')].some(v => v.videoWidth > 0)"

// YouTube stops or blocks its video when it thinks it is hidden or has become a small window.
// Method follows brave-core's youtube_script_injector (MPL-2.0).
private const val YOUTUBE_AWAKE = """(() => {
  if (!/(^|[.])youtube[.]com/.test(location.hostname)) return;
  if (!window.__swAwake) {
    window.__swAwake = true;
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => 'visible' });
    Object.defineProperty(document, 'hidden', { configurable: true, get: () => false });
    window.addEventListener('visibilitychange', e => e.stopImmediatePropagation(), true);
  }
  const unblock = () => {
    const c = window.ytcfg?.get('WEB_PLAYER_CONTEXT_CONFIGS')?.WEB_PLAYER_CONTEXT_CONFIG_ID_MWEB_WATCH;
    if (typeof c?.serializedExperimentFlags !== 'string') return;
    c.serializedExperimentFlags = c.serializedExperimentFlags.replace(
      /(html5_picture_in_picture_(?:blocking_(?:ontimeupdate|onresize|document_fullscreen|standard_api)|logging_onresize))=true/g,
      (all, name) => name + '=false');
  };
  unblock();
  document.addEventListener('load', unblock, true);
})()"""

/** What is playing, for the media card. */
private const val NOW_PLAYING = """(() => {
  const all = [...document.querySelectorAll('video')];
  const video = all.find(v => !v.paused) || all[0];
  if (!video) return null;
  const about = navigator.mediaSession?.metadata;
  const player = /youtube[.]com/.test(location.hostname) ? document.getElementById('movie_player') : null;
  const data = player?.getVideoData?.();
  const id = new URLSearchParams(location.search).get('v');
  const art = about?.artwork?.length ? about.artwork[about.artwork.length - 1].src
    : id && /youtube[.]com/.test(location.hostname) ? 'https://i.ytimg.com/vi/' + encodeURIComponent(id) + '/hqdefault.jpg' : '';
  return { title: about?.title || document.title, artist: about?.artist || data?.author || '', art: art,
    skips: !!player?.nextVideo,
    position: Math.round(video.currentTime * 1000),
    duration: Number.isFinite(video.duration) ? Math.round(video.duration * 1000) : 0,
    playing: !video.paused };
})()"""

/** The previous video of a playlist. False when there is none, so the page goes back instead. */
private const val PREVIOUS_IN_LIST = """(() => {
  const player = document.getElementById('movie_player');
  if (!(player?.getPlaylistIndex?.() > 0)) return false;
  player.previousVideo();
  return true;
})()"""

/** Fills the page with the playing video and returns its width and height, or null. */
private const val FLOAT_ON = """(() => {
  const all = [...document.querySelectorAll('video')].filter(v => v.videoWidth > 0);
  const video = all.find(v => !v.paused) || all[0];
  if (!video) return null;
  video.setAttribute('data-float', 'video');
  for (let e = video.parentElement; e; e = e.parentElement) e.setAttribute('data-float', 'around');
  const style = document.createElement('style');
  style.id = 'float-style';
  style.textContent = 'body * { visibility: hidden !important }' +
    '[data-float=around] { transform: none !important; filter: none !important; contain: none !important;' +
    ' perspective: none !important; will-change: auto !important; overflow: visible !important }' +
    'video[data-float=video] { visibility: visible !important; position: fixed !important; top: 0 !important;' +
    ' left: 0 !important; width: 100vw !important; height: 100vh !important; max-width: none !important;' +
    ' max-height: none !important; margin: 0 !important; transform: none !important;' +
    ' object-fit: contain !important; background: #000 !important; z-index: 2147483647 !important }';
  document.documentElement.appendChild(style);
  // A pause in the first seconds of the floating window is not the person's: play again.
  window.__swKeep = !video.paused;
  window.__swUntil = Date.now() + 5000;
  if (!video.__swWatched) {
    video.__swWatched = true;
    video.addEventListener('pause', () => {
      if (window.__swKeep && Date.now() < window.__swUntil && !video.ended)
        setTimeout(() => window.__swKeep && video.play(), 300);
    });
  }
  return [video.videoWidth, video.videoHeight];
})()"""

private const val FLOAT_OFF = """(() => {
  document.getElementById('float-style')?.remove();
  document.querySelectorAll('[data-float]').forEach(e => e.removeAttribute('data-float'));
})()"""
// Google's own favicon is tiny and blurs when scaled up; this is its 128px transparent "G"
private const val GOOGLE_HOST = "www.google.com"
private const val GOOGLE_ICON = "https://www.google.com/images/branding/googleg/1x/googleg_standard_color_128dp.png"
private const val YOUTUBE_ICON = "https://www.gstatic.com/youtube/img/branding/favicon/favicon_192x192.png"
private val SHARP_ICONS = mapOf(GOOGLE_HOST to GOOGLE_ICON,
    "www.youtube.com" to YOUTUBE_ICON, "m.youtube.com" to YOUTUBE_ICON)

/** Top of the start page's gradient, also painted behind the status bar. */
internal fun homeTint(light: Boolean) = if (light) Color(0xFFE0EDFF) else Color(0xFF00305A)

/** One tab: its own page and the files found on it. */
class Page(val web: WebView, var pending: String?) {
    var state: String? = null                            // saved back/forward list
    var id = java.util.UUID.randomUUID().toString()
    var opener = ""                                      // id of the tab that opened this one
    val trail = mutableListOf<String>()                  // pages reached by a tap, for Back
    var link = ""                                        // where the tapped link points
    var linkAt = 0L
    var tapped = 0L
    var cut = false                                      // web history no longer matches trail
    var blocked by mutableIntStateOf(0)
    internal var translation by mutableStateOf(Translation.NONE)
    internal val translator = Translator(web) { translation = it }
    var translateHidden by mutableStateOf(false)     // the popup was swiped away
    var source by mutableStateOf("")                  // the language the page declares
    var address by mutableStateOf(pending ?: "")
    var title by mutableStateOf("")
    var color by mutableStateOf<Color?>(null)          // the page's own colour, for the top bar
    var progress by mutableIntStateOf(100)
    var error by mutableStateOf("")                    // why the page did not load
    val found = mutableStateListOf<String>()
    val console = mutableStateListOf<String>()       // messages from the page's scripts
    var matches by mutableStateOf("")                 // find in page: "2/5"
    var shot by mutableStateOf<ImageBitmap?>(null)     // picture for the tab grid
    var icon by mutableStateOf<ImageBitmap?>(null)
    fun add(url: String) {
        if (url.startsWith("http") && url !in found && found.size < 50) found.add(url)
    }
}

/** A new window a page asked for; answer(false) refuses it. */
class NewWindow(val from: String, val answer: (Boolean) -> Unit)

/** A jump to another site that was stopped, kept so the person can still open it. */
class Jump(val web: WebView, val url: String)

/** A file a site wants to send. size is 0 or less when the server does not say. */
data class Asked(val url: String, val name: String, val size: Long)

/** answer(null) means the question was dismissed: deny this time, remember nothing. */
class Wanted(val origin: String, val what: String, val answer: (Boolean?) -> Unit)

/** A blob: or data: file a page wants to save, waiting for the person's yes. */
class PageFile(val web: WebView, val url: String, val disposition: String?, val mime: String?)

/** One history entry. Entries saved by older versions have no time (0). */
data class Visit(val url: String, val title: String, val time: Long) {
    val day: LocalDate? get() = if (time == 0L) null
        else Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
    // the same page on the same day is listed once, whatever its tracking parameters
    val key get() = Triple(day, title, Uri.parse(url).host.orEmpty() + Uri.parse(url).path.orEmpty())
}

/** Kept by the activity; tabs, history and settings are also saved for the next launch. */
class Browser(private val context: Context, private val pick: (Intent) -> Unit,
              private val permit: (Array<String>, (Boolean) -> Unit) -> Unit,
              val incognito: Boolean = false) {
    // the private window has its own settings file, so its process never writes the normal one
    private val prefs = context.getSharedPreferences(if (incognito) PRIVATE_PREFS else "browser", Context.MODE_PRIVATE)
        .also { if (incognito) copySettings(context, it) }
    var open by mutableStateOf(false)          // the list of found files
    var held by mutableStateOf("")             // link under a long press
    var heldAt by mutableStateOf(IntOffset.Zero) // where the finger went down
    var asked by mutableStateOf<Asked?>(null)  // a tapped download waiting for an answer
    var full by mutableStateOf<android.view.View?>(null)   // a video shown on the whole screen
        private set
    private var fullDone: WebChromeClient.CustomViewCallback? = null
    var floating by mutableStateOf(false)      // the video is in a small floating window
        private set

    init {
        val activity = context as? androidx.activity.ComponentActivity
        activity?.addOnPictureInPictureModeChangedListener { info ->
            if (!info.isInPictureInPictureMode && floating) {
                floating = false
                page.web.evaluateJavascript(FLOAT_OFF, null)
                // still stopped means the window was closed, not opened back up: the video
                // pauses, and the media card stays so it can be played again from there
                if (activity.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.CREATED) {
                    page.web.evaluateJavascript("window.__swKeep = false; document.querySelectorAll('video').forEach(v => v.pause())", null)
                    if (behind == null) pause()     // a private tab leaves nothing running
                } else stopBehind()
            }
        }
    }

    /** Home from a full screen video: it goes on in the floating window. */
    fun floatFullScreen() {
        val activity = context as? android.app.Activity ?: return
        if (full == null || floating) return
        // asked at once: Android no longer allows it after the app has left
        val tall = activity.requestedOrientation == android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        val ratio = if (tall) android.util.Rational(9, 16) else android.util.Rational(16, 9)
        floating = true
        val shown = runCatching {
            activity.enterPictureInPictureMode(
                android.app.PictureInPictureParams.Builder().setAspectRatio(ratio).build())
        }.getOrDefault(false)
        if (!shown) floating = false
        else if (!incognito) playBehind(page.web)
    }

    /** Shows only the page's video, in a window that stays over other apps. */
    fun floatVideo() {
        val activity = context as? android.app.Activity ?: return
        val web = page.web
        web.evaluateJavascript(YOUTUBE_AWAKE, null)
        web.evaluateJavascript(FLOAT_ON) { size ->
            val (w, h) = Regex("\\d+").findAll(size).map { it.value.toInt() }.toList()
                .takeIf { it.size == 2 } ?: return@evaluateJavascript
            floating = true
            val shown = runCatching {
                // Android refuses windows narrower or wider than about 1:2.39
                val ratio = if (w > h * 2.35f) android.util.Rational(235, 100)
                    else if (h > w * 2.35f) android.util.Rational(100, 235) else android.util.Rational(w, h)
                activity.enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder().setAspectRatio(ratio).build())
            }.getOrDefault(false)
            if (shown && !incognito) playBehind(web)
            if (!shown) {
                floating = false
                web.evaluateJavascript(FLOAT_OFF, null)
                android.widget.Toast.makeText(context, "Floating video is not available", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    var askedPage by mutableStateOf<PageFile?>(null)
    var newWindow by mutableStateOf<NewWindow?>(null)
    var jump by mutableStateOf<Jump?>(null)
    private var wantsFrom: Any? = null         // the page request behind the permission dialog
    var login by mutableStateOf<Login?>(null)          // a site asking for a name and password
    var barHidden by mutableStateOf(false)     // address and bottom bars; they stay while scrolling
        private set
    var panel by mutableStateOf("")            // "", "menu", "tabs", "history", "filters" or "bookmarks"
    var ownHome by mutableStateOf(prefs.getString("home", "")!!)
        private set
    val marks = mutableStateListOf<Mark>().apply { addAll(marksFromJson(prefs.getString("marks", "[]")!!)) }
    val closed = mutableStateListOf<Mark>().apply { addAll(marksFromJson(prefs.getString("closed", "[]")!!)) }
    var editing by mutableStateOf<Mark?>(null)
    var query by mutableStateOf<String?>(null)   // what is in a search field while it has the focus
    val shortcuts = mutableStateListOf<Mark>().apply { addAll(marksFromJson(prefs.getString("shortcuts", null)
        ?: marksToJson(listOf(Mark("https://m.facebook.com/", "Facebook"), Mark("https://m.youtube.com/", "YouTube"),
            Mark("https://www.google.com/", "Google"), Mark("https://x.com/", "X"))).toString())) }

    fun addShortcut(name: String, address: String) {
        val typed = address.trim()
        if (typed.isEmpty()) return
        val url = if ("://" in typed) typed else "https://$typed"
        if (!url.startsWith("http")) return
        shortcuts.add(Mark(url, name.ifBlank { Uri.parse(url).host ?: url }))
        saveShortcuts()
    }

    fun removeShortcut(item: Mark) { shortcuts.remove(item); saveShortcuts() }

    private fun saveShortcuts() {
        if (!incognito) prefs.edit().putString("shortcuts", marksToJson(shortcuts).toString()).apply()
    }

    fun voice() {
        onPicked = { data ->
            data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { go(it) }
        }
        runCatching {
            pick(Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
        }.onFailure { Toast.makeText(context, "Voice search is not available", Toast.LENGTH_SHORT).show() }
    }
    var wants by mutableStateOf<Wanted?>(null)  // a site asking for camera, microphone or location
    private var onPicked: ((Intent?) -> Unit)? = null
    var blockAds by mutableStateOf(prefs.getBoolean("ads", true))
        private set
    var desktop by mutableStateOf(prefs.getBoolean("desktop", false))
        private set
    var engine by mutableStateOf(prefs.getString("engine", "Google")!!)
        private set
    var scripts by mutableStateOf(prefs.getBoolean("js", true))
        private set
    var zoom by mutableIntStateOf(prefs.getInt("zoom", 100))       // text size, percent
        private set
    var finding by mutableStateOf(false)
        private set
    var unsafe by mutableStateOf("")           // a site Safe Browsing stopped
    var permissionChange by mutableIntStateOf(0)
        private set
    /** The person's own homepage, else the built-in start page. */
    val home get() = ownHome.ifEmpty { HOME_PAGE }
    var popups by mutableStateOf(prefs.getBoolean("popups", true))
        private set
    var allowed by mutableStateOf(prefs.getStringSet("allowed", emptySet())!!.toSet())
        private set
    val tabs = mutableStateListOf<Page>()
    var current by mutableIntStateOf(0)
        private set
    val history = mutableStateListOf<Visit>()                    // newest first
    val page get() = tabs[current]

    init {
        AdBlock.load(context.filesDir, context.assets, download = !incognito)
        runCatching {
            val h = JSONArray(prefs.getString("history", "[]"))
            for (i in 0 until h.length()) h.getJSONObject(i).let { history.add(Visit(it.getString("u"), it.getString("t"), it.optLong("w"))) }
            val t = JSONArray(prefs.getString("tabs", "[]"))
            val states = JSONArray(prefs.getString("states", "[]"))
            val ids = JSONArray(prefs.getString("ids", "[]"))
            val openers = JSONArray(prefs.getString("openers", "[]"))
            for (i in 0 until t.length()) tabs.add(create(t.getString(i)).also { p ->
                p.id = ids.optString(i).ifEmpty { p.id }
                p.opener = openers.optString(i)
                p.state = states.optString(i).ifEmpty { null }
            })
        }
        if (tabs.isEmpty()) tabs.add(create(home))
        show(prefs.getInt("current", 0))
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun create(url: String): Page {
        val web: WebView = PlayerWebView(context)
        val tab = Page(web, url)
        web.settings.javaScriptEnabled = scripts
        web.settings.textZoom = zoom
        web.settings.safeBrowsingEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.useWideViewPort = true
        web.settings.loadWithOverviewMode = true
        web.settings.builtInZoomControls = true
        // new windows come to onCreateWindow; without a tap WebView refuses them itself
        web.settings.setSupportMultipleWindows(true)
        web.settings.displayZoomControls = false
        // dark pages when the phone is in dark mode, like other browsers
        if (android.os.Build.VERSION.SDK_INT >= 33) web.settings.isAlgorithmicDarkeningAllowed = true
        if (desktop) web.settings.userAgentString = desktopAgent()
        web.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) heldAt = IntOffset(e.x.toInt(), e.y.toInt())
            if (e.action == MotionEvent.ACTION_UP && e.eventTime - e.downTime < 300) {
                tab.tapped = System.currentTimeMillis()
                tab.link = ""
                tab.linkAt = tab.tapped
                web.requestFocusNodeHref(Handler(Looper.getMainLooper()) { m ->
                    tab.link = m.data.getString("url") ?: ""
                    true
                }.obtainMessage())
            }
            false
        }
        web.setFindListener { active, count, done ->
            if (done) tab.matches = if (count == 0) "0/0" else "${active + 1}/$count"
        }
        web.webViewClient = object : WebViewClient() {
            override fun onSafeBrowsingHit(view: WebView, request: WebResourceRequest, threatType: Int,
                                           callback: SafeBrowsingResponse) {
                callback.backToSafety(false)      // nothing is reported to Google
                if (request.isForMainFrame) unsafe = request.url.host ?: "This site"
            }

            // true keeps the app alive when the page's renderer crashes or is killed for memory
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                recover(view)
                return true
            }

            // links that open other apps would only show an error page
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (hijack(view, tab, request)) return true
                if (request.url.scheme !in listOf("http", "https")) {
                    // only a tap may leave the browser, never a page on its own
                    if (request.hasGesture()) openOutside(view, request.url)
                    return true
                }
                return (blocking(tab) && AdBlock.verdict(request.url.toString(), tab.address, "document") != null) ||
                    popup(view, tab, request)
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (request.url.toString() == HOME_PAGE)
                    return WebResourceResponse("text/html", "utf-8", ByteArrayInputStream("<title>Home</title>".toByteArray()))
                if (blocking(tab) && !request.isForMainFrame) {
                    val type = AdBlock.typeOf(request.requestHeaders["Accept"] ?: "", request.url.path ?: "")
                    AdBlock.verdict(request.url.toString(), tab.address, type)?.let { redirect ->
                        view.post { tab.blocked++ }
                        val mime = redirect.substringAfter("data:", "text/plain").substringBefore(';')
                        val body = if (";base64," in redirect) android.util.Base64.decode(redirect.substringAfter(";base64,"), 0) else ByteArray(0)
                        return WebResourceResponse(mime, "utf-8", 200, "OK", mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(body))
                    }
                }
                if (MEDIA.containsMatchIn(request.url.path ?: "")) view.post { tab.add(request.url.toString()) }
                return null
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) tab.error = error.description.toString()
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                handler.cancel()      // never load a page whose certificate is wrong
                if (error.url == tab.address || error.url == view.url)
                    tab.error = "The site's security certificate is not valid."
            }

            override fun onReceivedHttpAuthRequest(view: WebView, handler: HttpAuthHandler, host: String, realm: String) {
                login?.handler?.cancel()
                login = null
                if (view === page.web) login = Login(host, handler) else handler.cancel()
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                view.evaluateJavascript(YOUTUBE_AWAKE, null)
                tab.error = ""
                tab.translator.reset()
                tab.translateHidden = false
                tab.found.clear()
                tab.console.clear()
                barHidden = false
                tab.blocked = 0
                tab.address = url
                darken(view, url)
                if (blocking(tab) && url.startsWith("http")) view.evaluateJavascript(AdBlock.script(url), null)
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                tab.address = url
                if (!isReload) record(tab, url)
                tab.state = pack(view)
                save()
            }

            override fun onPageCommitVisible(view: WebView, url: String) = readColor(tab, view)

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(YOUTUBE_AWAKE, null)
                readColor(tab, view)
                if (!url.startsWith("http") || url == HOME_PAGE) return
                view.evaluateJavascript("document.documentElement.lang") { answer ->
                    tab.source = answer.trim('"').substringBefore('-').lowercase()
                    if (scripts && tab.source.isNotEmpty() && tab.source != language.substringBefore('-')) {
                        if (autoTranslate && translateAllowed) tab.translator.start(language)
                        else tab.translation = Translation.OFFER
                    }
                }
                if (blocking(tab)) view.evaluateJavascript(AdBlock.NAMES) { names ->
                    view.evaluateJavascript(AdBlock.script(url, names), null)
                }
                if (incognito) return
                val visit = Visit(url, view.title ?: url, System.currentTimeMillis())
                history.removeAll { it.url == url || it.key == visit.key }
                history.add(0, visit)
                while (history.size > 200) history.removeAt(history.lastIndex)
                saveHistory()
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>,
                                           params: FileChooserParams) = chooseFiles(view, callback, params)
            override fun onPermissionRequest(request: PermissionRequest) {
                val kinds = request.resources.filter {
                    it == PermissionRequest.RESOURCE_VIDEO_CAPTURE || it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }
                if (kinds.isEmpty()) return request.deny()
                val android = kinds.map { if (it == PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                    android.Manifest.permission.CAMERA else android.Manifest.permission.RECORD_AUDIO }
                val what = kinds.joinToString(" and ") { if (it == PermissionRequest.RESOURCE_VIDEO_CAPTURE) "camera" else "microphone" }
                wantsFrom = request
                ask(request.origin.toString(), what, android.toTypedArray()) { ok ->
                    if (ok) request.grant(kinds.toTypedArray()) else request.deny()
                }
            }
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) =
                ask(origin, "location", arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.Manifest.permission.ACCESS_FINE_LOCATION)) { callback.invoke(origin, it, false) }
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                tab.progress = newProgress
                // hide ad boxes early, without waiting for the whole page
                if (blocking(tab) && newProgress in 40..80) view.evaluateJavascript(AdBlock.script(tab.address), null)
            }
            override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
                tab.icon = icon?.asImageBitmap()
                if (icon != null) keepIcon(hostOf(view.url.orEmpty()), icon)
            }
            // kept in memory for the Console page only, not written to the system log
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                tab.console.add("${message.messageLevel()} ${message.sourceId().substringAfterLast('/')}:" +
                    "${message.lineNumber()}  ${message.message().take(500)}")
                while (tab.console.size > 200) tab.console.removeAt(0)
                return true
            }
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean,
                                        resultMsg: android.os.Message) =
                isUserGesture && openWindow(tab, resultMsg)
            override fun onCloseWindow(window: WebView) {
                tabs.indexOfFirst { it.web === window }.let { if (it >= 0) close(it) }
            }
            override fun onPermissionRequestCanceled(request: PermissionRequest) {
                if (wantsFrom === request) wants = null
            }
            override fun onGeolocationPermissionsHidePrompt() {
                if (wants?.what == "location") wants = null
            }
            override fun onReceivedTitle(view: WebView, title: String?) { tab.title = title ?: "" }
            override fun onShowCustomView(view: android.view.View, callback: CustomViewCallback) =
                enterFullScreen(web, view, callback)
            override fun onHideCustomView() = leaveFullScreen()
        }
        web.setDownloadListener { u, _, disposition, mime, length ->
            if (u.startsWith("http")) {
                tab.add(u)     // stays in the list if the popup is cancelled
                asked = Asked(u, fileName(u, disposition, mime), length)
                if (tab.address.isEmpty()) web.post { tabs.indexOf(tab).let { if (it >= 0) close(it) } }
            } else if (u.startsWith("blob:") || u.startsWith("data:")) {
                // these exist only inside the page, so the downloader cannot fetch them
                // ask first, one at a time, so a page cannot fill Downloads by itself
                if (askedPage == null) askedPage = PageFile(web, u, disposition, mime)
            }
        }
        // press and hold a picture to get it
        // press and hold a link or a picture for its actions
        web.setOnLongClickListener {
            val hit = web.hitTestResult
            val extra = hit.extra
            fun hold(url: String?): Boolean {
                if (url == null || !url.startsWith("http")) return false
                held = url
                return true
            }
            when (hit.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE, WebView.HitTestResult.IMAGE_TYPE -> hold(extra)
                // for a linked picture "extra" is the picture, so ask the page where it leads
                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    web.requestFocusNodeHref(Handler(Looper.getMainLooper()) { m ->
                        hold(m.data.getString("url") ?: extra)
                        true
                    }.obtainMessage())
                    true
                }
                else -> false
            }
        }
        return tab
    }

    /** A link tapped to another site opens at once; anything else is asked about while the blocker is on. */
    private fun openWindow(from: Page, result: android.os.Message): Boolean {
        val transport = result.obj as? WebView.WebViewTransport ?: return false
        if (newWindow != null) return false
        fun accept() {
            val child = create("")
            child.pending = null       // the page that asked loads it, keeping window.opener
            child.opener = from.id
            tabs.add(child)
            show(tabs.lastIndex)
            transport.webView = child.web
            result.sendToTarget()
        }
        val link = if (System.currentTimeMillis() - from.linkAt < 2000) from.link else ""
        val tappedAway = link.startsWith("http") && !sameSite(link, from.address)
        if (!popups || hostOf(from.address) in allowed || tappedAway) accept()
        else newWindow = NewWindow(hostOf(from.address)) { yes ->
            newWindow = null
            if (yes) accept() else { transport.webView = null; result.sendToTarget() }
        }
        return true
    }

    private fun enterFullScreen(web: WebView, view: android.view.View, callback: WebChromeClient.CustomViewCallback) {
        val activity = context as? android.app.Activity
        if (activity == null || full != null) return callback.onCustomViewHidden()
        full = view
        fullDone = callback
        view.setBackgroundColor(android.graphics.Color.BLACK)
        view.keepScreenOn = true
        (activity.window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(-1, -1))
        activity.window.insetsController?.let {
            it.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(android.view.WindowInsets.Type.systemBars())
        }
        // turn the screen sideways unless the playing video is a tall one
        web.evaluateJavascript(TALL_VIDEO) { tall ->
            if (full === view) activity.requestedOrientation =
                if (tall == "true") android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun leaveFullScreen() {
        val view = full ?: return
        val activity = context as? android.app.Activity ?: return
        full = null
        (view.parent as? ViewGroup)?.removeView(view)
        activity.window.insetsController?.show(android.view.WindowInsets.Type.systemBars())
        activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        fullDone?.onCustomViewHidden()
        fullDone = null
    }

    private var picking: ValueCallback<Array<Uri>>? = null    // the page waiting for files
    private var pickingFor: WebView? = null

    private fun chooseFiles(web: WebView, callback: ValueCallback<Array<Uri>>,
                            params: WebChromeClient.FileChooserParams): Boolean {
        answerFiles(null)     // every request must get exactly one answer
        picking = callback
        pickingFor = web
        // a site may list types ("image/*") or endings (".pdf")
        val accepted = params.acceptTypes.flatMap { it.split(',') }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val types = accepted.mapNotNull {
            if ('/' in it) it else MimeTypeMap.getSingleton().getMimeTypeFromExtension(it.removePrefix("."))
        }.distinct()
        val intent = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        // filter only when every type is known, so that no allowed file is hidden
        if (types.isNotEmpty() && types.size == accepted.distinct().size)
            intent.putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray())
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE)
        runCatching { pick(intent) }.onFailure {
            answerFiles(null)
            Toast.makeText(context, "No app can pick files", Toast.LENGTH_SHORT).show()
        }
        return true
    }

    /** What the system picker returned; null when it was cancelled. */
    fun filesPicked(data: Intent?) {
        onPicked?.let { onPicked = null; it(data); return }
        val clip = data?.clipData
        val uris = if (clip != null) (0 until clip.itemCount).map { clip.getItemAt(it).uri }
            else listOfNotNull(data?.data)
        // only content: addresses, so another app cannot point the page at this app's private files
        answerFiles(uris.filter { it.scheme == "content" }.toTypedArray().takeIf { it.isNotEmpty() })
    }

    private fun answerFiles(files: Array<Uri>?) {
        picking?.onReceiveValue(files)
        picking = null
        pickingFor = null
    }

    private fun discard(web: WebView) {
        if (pickingFor === web) answerFiles(null)
        if (askedPage?.web === web) askedPage = null
        if (jump?.web === web) jump = null
        (web.parent as? ViewGroup)?.removeView(web)
        web.destroy()
    }

    private var crashedAt = mutableMapOf<String, Long>()

    /** Replaces only the tab whose renderer is gone. Other tabs are told separately if theirs went too. */
    private fun recover(web: WebView) {
        val index = tabs.indexOfFirst { it.web === web }
        if (index < 0) return discard(web)
        if (index == current) leaveFullScreen()
        val old = tabs[index]
        val url = old.address
        val now = System.currentTimeMillis()
        // a second crash within a minute: do not load it again by itself
        val again = now - (crashedAt[url] ?: 0L) < 60_000
        crashedAt[url] = now
        val fresh = create(url).also {
            it.state = old.state
            it.id = old.id
            it.opener = old.opener
            it.trail.addAll(old.trail)
            it.title = old.title
            it.icon = old.icon
            it.shot = old.shot
        }
        tabs[index] = fresh
        discard(web)
        if (again) {
            fresh.pending = null
            fresh.cut = true
            fresh.web.loadDataWithBaseURL(url,
                "<meta name=viewport content='width=device-width'><p>This page keeps crashing. Enter the address again to retry.</p>",
                "text/html", "utf-8", url)
        } else if (index == current) load(fresh)    // background tabs load when shown
        if (index == current) {
            open = false
            barHidden = false
        }
    }

    /** A restored or recovered tab loads only when first shown. */
    private fun load(tab: Page) {
        val url = tab.pending ?: return
        tab.pending = null
        if (tab.state?.let { unpack(tab.web, it) } != true) {
            tab.cut = true
            tab.web.loadUrl(url)
        }
    }

    /** Frees every WebView when the activity is destroyed. The saved tabs stay. */
    fun destroy() {
        stopBehind()
        login?.handler?.cancel()
        login = null
        leaveFullScreen()
        tabs.forEach { discard(it.web) }
    }

    private fun desktopAgent() = WebSettings.getDefaultUserAgent(context)
        .replace(Regex("\\(Linux; [^)]*\\)"), "(X11; Linux x86_64)").replace("Version/4.0 ", "").replace("Mobile ", "")

    private var behind: WebView? = null        // the page that plays on without the screen

    private fun playBehind(web: WebView) {
        behind = web
        (web as? PlayerWebView)?.stayVisible = true
        PlaybackService.control = { play ->
            web.evaluateJavascript(if (play) "document.querySelector('video')?.play()"
                else "window.__swKeep = false; document.querySelectorAll('video').forEach(v => v.pause())", null)
        }
        PlaybackService.seek = { to ->
            web.evaluateJavascript("document.querySelectorAll('video').forEach(v => v.currentTime = ${to / 1000.0})", null)
        }
        PlaybackService.skip = { next ->
            if (next) web.evaluateJavascript("document.getElementById('movie_player')?.nextVideo()", null)
            else web.evaluateJavascript(PREVIOUS_IN_LIST) { done -> if (done != "true" && web.canGoBack()) web.goBack() }
        }
        PlaybackService.start(context, web.title.orEmpty())
        report(web)
    }

    /** Tells the media card what is playing, once a second while the page plays on. */
    private fun report(web: WebView) {
        if (behind !== web) return
        web.evaluateJavascript(NOW_PLAYING) { answer ->
            if (behind !== web) return@evaluateJavascript
            runCatching {
                val now = org.json.JSONObject(answer)
                PlaybackService.update(PlaybackService.Info(now.getString("title"), now.getString("artist"),
                    now.getString("art"), now.getLong("position"), now.getLong("duration"), now.getBoolean("playing"),
                    now.getBoolean("skips")))
            }
            Handler(Looper.getMainLooper()).postDelayed({ report(web) }, 1000)
        }
    }

    private fun stopBehind() {
        val web = behind ?: return
        behind = null
        (web as? PlayerWebView)?.stayVisible = false
        PlaybackService.control = null
        PlaybackService.seek = null
        PlaybackService.skip = null
        PlaybackService.stop(context)
    }

    fun pause() {
        if (behind != null) return
        // a floating video keeps playing
        if (floating && (context as? android.app.Activity)?.isInPictureInPictureMode == true) return
        tabs.forEach { it.web.onPause() }
        page.web.pauseTimers()
    }

    fun resume() {
        stopBehind()
        page.web.resumeTimers()
        tabs.forEach { it.web.onResume() }
    }

    /** The person's earlier answer for this site is used again; otherwise ask. */
    private fun ask(origin: String, what: String, android: Array<String>, answer: (Boolean) -> Unit) {
        val key = "perm:$what:$origin"
        fun allow() = permit(android) { answer(it) }
        if (prefs.contains(key)) {
            if (prefs.getBoolean(key, false)) allow() else answer(false)
            return
        }
        wants?.answer?.invoke(null)
        var done = false
        wants = Wanted(origin, what) { ok ->
            if (!done) {
                done = true
                wants = null
                if (ok != null && !incognito) prefs.edit().putBoolean(key, ok).apply()
                if (ok == true) allow() else answer(false)
            }
        }
    }

    fun resetPermissions() {
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith("perm:") }.forEach { edit.remove(it) }
        edit.apply()
        GeolocationPermissions.getInstance().clearAll()
        Toast.makeText(context, "Site permissions reset", Toast.LENGTH_SHORT).show()
    }

    private fun saveMarks() {
        if (!incognito) prefs.edit().putString("marks", marksToJson(marks).toString())
            .putString("closed", marksToJson(closed).toString()).apply()
    }

    fun marked() = marks.any { it.url == page.address }

    fun toggleMark() {
        if (marked()) marks.removeAll { it.url == page.address }
        else if (page.address.startsWith("http") && page.address != HOME_PAGE) marks.add(0, Mark(page.address, page.title.ifEmpty { page.address }))
        saveMarks()
    }

    fun removeMark(mark: Mark) { marks.remove(mark); saveMarks() }

    fun changeMark(old: Mark, title: String, url: String) {
        val i = marks.indexOf(old)
        if (i >= 0 && url.startsWith("http")) { marks[i] = Mark(url, title.ifBlank { url }); saveMarks() }
    }

    fun reopen() {
        val last = closed.removeFirstOrNull() ?: return
        saveMarks()
        newTab(last.url)
    }

    /** An empty address goes back to the built-in start page. */
    fun setHomePage(url: String) {
        if (url.isNotEmpty() && !url.startsWith("http")) return
        ownHome = url
        prefs.edit().putString("home", url).apply()
        Toast.makeText(context, "Homepage saved", Toast.LENGTH_SHORT).show()
    }

    fun exportData() {
        onPicked = picked@{ data ->
            val uri = data?.data ?: return@picked
            runCatching {
                val all = JSONObject().put("bookmarks", marksToJson(marks))
                    .put("history", JSONArray(prefs.getString("history", "[]")))
                context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(all.toString().toByteArray()) }
            }.onSuccess { Toast.makeText(context, "Exported", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show() }
        }
        pick(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
            .putExtra(Intent.EXTRA_TITLE, "swiftlet-backup.json"))
    }

    fun importData() {
        onPicked = picked@{ data ->
            val uri = data?.data ?: return@picked
            runCatching {
                val all = JSONObject(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() })
                val new = marksFromJson(all.getJSONArray("bookmarks").toString()).filter { m -> marks.none { it.url == m.url } }
                marks.addAll(new)
                val old = all.getJSONArray("history")
                for (i in 0 until old.length()) old.getJSONObject(i).let { v ->
                    val url = v.getString("u")
                    if (url.startsWith("http") && history.none { it.url == url })
                        history.add(Visit(url, v.optString("t"), v.optLong("w")))
                }
                history.sortByDescending { it.time }
                while (history.size > 200) history.removeAt(history.lastIndex)
                saveMarks()
                saveHistory()
            }.onSuccess { Toast.makeText(context, "Imported", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "Not a Swiftlet backup file", Toast.LENGTH_SHORT).show() }
        }
        pick(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
    }

    /** A change right after a tap is a new page; anything else is a redirect and takes its place. */
    private fun record(tab: Page, url: String) {
        if (!url.startsWith("http") || tab.trail.lastOrNull() == url) return
        if (tab.trail.isEmpty() || System.currentTimeMillis() - tab.tapped < 3000) tab.trail.add(url)
        else tab.trail[tab.trail.lastIndex] = url
        tab.tapped = 0
    }

    /** Goes to the page before this one. False when there is none. */
    fun back(): Boolean {
        val tab = page
        val web = tab.web
        if (tab.trail.size < 2) {
            if (!tab.cut && web.canGoBack()) { web.goBack(); return true }
            return closeChild()
        }
        tab.trail.removeAt(tab.trail.lastIndex)
        val url = tab.trail.last()
        val list = web.copyBackForwardList()
        if (web.canGoBack() && list.getItemAtIndex(list.currentIndex - 1).url == url) web.goBack() else { tab.cut = true; web.loadUrl(url) }
        return true
    }

    /** With no history left, a tab opened by another tab closes and that tab is shown again. */
    private fun closeChild(): Boolean {
        val opener = tabs.indexOfFirst { it.id == page.opener }
        if (opener < 0) return false
        val child = current
        show(opener)
        close(child)
        return true
    }

    fun forward() {
        if (!page.web.canGoForward()) return
        page.tapped = System.currentTimeMillis()
        page.web.goForward()
    }

    private val icons = mutableStateMapOf<String, ImageBitmap>()
    private fun iconFile(host: String) = java.io.File(context.filesDir, "icons/$host.png")

    private fun keepIcon(host: String, icon: Bitmap) {
        // a page's small favicon must not replace a sharper icon already kept
        if (host.isEmpty() || icon.width < iconWidth(host)) return
        icons[host] = icon.asImageBitmap()
        if (incognito) return
        runCatching {
            iconFile(host).apply { parentFile?.mkdirs() }.outputStream()
                .use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun iconWidth(host: String) = icons[host]?.width ?: android.graphics.BitmapFactory.Options().run {
        inJustDecodeBounds = true
        android.graphics.BitmapFactory.decodeFile(iconFile(host).path, this)
        outWidth.coerceAtLeast(0)
    }

    /** Gets a shortcut's icon from the site itself, once. Not in a private window. */
    suspend fun fetchIcon(address: String) {
        val host = Uri.parse(address).host ?: return
        val sharp = SHARP_ICONS[host]
        if (incognito || iconWidth(host) >= (if (sharp != null) 96 else 1)) return
        val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            listOfNotNull(sharp, "https://$host/apple-touch-icon.png",
                "https://$host/favicon.ico").firstNotNullOfOrNull { address ->
                runCatching {
                    val c = java.net.URL(address).openConnection().apply { connectTimeout = 8000; readTimeout = 8000 }
                    c.getInputStream().use { android.graphics.BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
        if (found != null) keepIcon(host, found)
    }

    /** The saved icon of a site, or null if it was never visited since icons are kept. */
    @Composable
    fun iconOf(host: String): ImageBitmap? = icons[host] ?: remember(host) {
        android.graphics.BitmapFactory.decodeFile(iconFile(host).path)?.asImageBitmap()
    }

    /** YouTube has its own dark theme; darkening it again hides its cards and inverts its pictures. */
    private fun darken(web: WebView, url: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33)
            web.settings.isAlgorithmicDarkeningAllowed = !onSite(url, listOf("youtube.com"))
    }

    private fun blocking(tab: Page) = blockAds && hostOf(tab.address) !in allowed
    private fun hostOf(url: String) = Uri.parse(url).host ?: ""

    /** Same registrable domain, by the public suffix list (so a.com.pk and b.com.pk differ). */
    private fun sameSite(a: String, b: String) = hostOf(a) == hostOf(b) || Engine.sameSite(a, b)

    /** A tap on a link of this site that goes elsewhere is an ad. The link itself is opened. */
    private fun hijack(view: WebView, tab: Page, request: WebResourceRequest): Boolean {
        val link = tab.link
        if (!popups || hostOf(tab.address) in allowed || !request.isForMainFrame || request.isRedirect) return false
        if (!link.startsWith("http") || System.currentTimeMillis() - tab.linkAt > 2000) return false
        if (!sameSite(link, tab.address) || sameSite(request.url.toString(), tab.address)) return false
        tab.link = ""
        tab.tapped = System.currentTimeMillis()
        Toast.makeText(view.context, "Ad blocked: ${request.url.host}", Toast.LENGTH_SHORT).show()
        view.post { view.loadUrl(link) }
        return true
    }

    /** A jump to another site that nobody tapped for. Server redirects are left alone. */
    private fun popup(view: WebView, tab: Page, request: WebResourceRequest): Boolean {
        if (!popups || !tab.address.startsWith("http") || hostOf(tab.address) in allowed) return false
        if (!request.isForMainFrame || request.hasGesture() || request.isRedirect) return false
        if (sameSite(request.url.toString(), tab.address)) return false
        if (view === page.web && jump == null) jump = Jump(view, request.url.toString())
        else Toast.makeText(view.context, "Pop-up blocked: ${request.url.host}", Toast.LENGTH_SHORT).show()
        return true
    }

    private fun pack(web: WebView): String? {
        val bundle = Bundle()
        web.saveState(bundle) ?: return null
        val parcel = Parcel.obtain()
        return try {
            parcel.writeBundle(bundle)
            Base64.encodeToString(parcel.marshall(), Base64.NO_WRAP)
        } finally { parcel.recycle() }
    }

    private fun unpack(web: WebView, state: String) = runCatching {
        val bytes = Base64.decode(state, Base64.NO_WRAP)
        val parcel = Parcel.obtain()
        try {
            parcel.unmarshall(bytes, 0, bytes.size)
            parcel.setDataPosition(0)
            web.restoreState(parcel.readBundle(javaClass.classLoader)!!) != null
        } finally { parcel.recycle() }
    }.getOrDefault(false)

    fun toggleSite() {
        val host = hostOf(page.address)
        if (host.isEmpty()) return
        allowed = if (host in allowed) allowed - host else allowed + host
        prefs.edit().putStringSet("allowed", allowed).apply()
        page.web.reload()
    }

    fun siteAllowed() = hostOf(page.address) in allowed

    private fun save() {
        if (!incognito) prefs.edit()
            .putString("states", JSONArray(tabs.map { it.state ?: "" }).toString())
            .putString("tabs", JSONArray(tabs.map { it.address }).toString())
            .putString("ids", JSONArray(tabs.map { it.id }).toString())
            .putString("openers", JSONArray(tabs.map { it.opener }).toString())
            .putInt("current", current).apply()
    }

    fun wipeHistory() {
        history.clear()
        saveHistory()
    }

    fun forget(visit: Visit) {
        history.removeAll { it.key == visit.key }
        saveHistory()
    }

    private fun saveHistory() {
        if (!incognito) prefs.edit().putString("history",
            JSONArray(history.map { JSONObject().put("u", it.url).put("t", it.title).put("w", it.time) }).toString()).apply()
    }

    private fun snap() {
        val web = tabs.getOrNull(current)?.web ?: return
        if (!web.isAttachedToWindow || web.width < 3 || web.height < 3) return
        val picture = Bitmap.createBitmap(web.width / 3, web.height / 3, Bitmap.Config.RGB_565)
        Canvas(picture).apply {
            scale(1 / 3f, 1 / 3f)
            translate(-web.scrollX.toFloat(), -web.scrollY.toFloat())
            web.draw(this)
        }
        page.shot = picture.asImageBitmap()
    }

    fun openTabs() {
        snap()
        open = false
        panel = "tabs"
    }

    fun closeAll() {
        while (tabs.size > 1) close(tabs.lastIndex)
        close(0)
    }

    fun show(index: Int) {
        closeFind()
        query = null
        snap()
        barHidden = false
        current = index.coerceIn(0, tabs.lastIndex)
        load(page)
        open = false
        save()
    }

    fun newBackgroundTab(url: String) {
        tabs.add(create(url).also { it.opener = page.id })
        save()
    }

    /** A tab opened from a link on the current page; Back closes it and returns there. */
    fun openChild(url: String) {
        val from = page.id
        newTab(url)
        page.opener = from
        save()
    }

    fun newTab(url: String = home) {
        tabs.add(create(url))
        show(tabs.lastIndex)
    }

    fun close(index: Int) {
        val gone = tabs.removeAt(index)
        if (gone.address.startsWith("http") && gone.address != HOME_PAGE) {
            closed.add(0, Mark(gone.address, gone.title))
            while (closed.size > 10) closed.removeAt(closed.lastIndex)
            saveMarks()
        }
        discard(gone.web)
        if (tabs.isEmpty()) tabs.add(create(home))
        show(if (index < current) current - 1 else current)
    }

    fun toggle(key: String) {
        when (key) {
            "ads" -> blockAds = !blockAds
            "desktop" -> desktop = !desktop
            "popups" -> popups = !popups
            "js" -> scripts = !scripts
        }
        prefs.edit().putBoolean("ads", blockAds).putBoolean("desktop", desktop)
            .putBoolean("popups", popups).putBoolean("js", scripts).apply()
        tabs.forEach {
            it.web.settings.userAgentString = if (desktop) desktopAgent() else ""
            it.web.settings.javaScriptEnabled = scripts
        }
        page.web.reload()
    }

    fun textSize(percent: Int) {
        zoom = percent
        prefs.edit().putInt("zoom", percent).apply()
        tabs.forEach { it.web.settings.textZoom = percent }
    }

    fun openFind() { page.matches = ""; finding = true }
    fun find(text: String) {
        if (text.isEmpty()) { page.web.clearMatches(); page.matches = "" } else page.web.findAllAsync(text)
    }
    fun closeFind() {
        if (!finding) return
        finding = false
        tabs.forEach { it.web.clearMatches(); it.matches = "" }
    }

    /** Saved answers as (key, site, what, allowed). */
    fun permissions(): List<List<Any>> = prefs.all.keys.filter { it.startsWith("perm:") }.sorted().map {
        val parts = it.split(':', limit = 3)
        listOf(it, parts[2], parts[1], prefs.getBoolean(it, false))
    }

    /** null forgets the answer, so the site asks again. */
    fun setPermission(key: String, allow: Boolean?) {
        val edit = prefs.edit()
        if (allow == null) edit.remove(key) else edit.putBoolean(key, allow)
        edit.apply()
        permissionChange++
    }

    fun printPage() {
        val title = page.title.ifEmpty { "Page" }
        runCatching {
            context.getSystemService(android.print.PrintManager::class.java)
                .print(title, page.web.createPrintDocumentAdapter(title), null)
        }.onFailure { Toast.makeText(context, "This page cannot be printed", Toast.LENGTH_SHORT).show() }
    }

    /** The page as one .mht file in Download/Swiftlet. */
    fun savePage() {
        if (!page.address.startsWith("http") || page.address == HOME_PAGE) return
        val folder = java.io.File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Swiftlet")
        folder.mkdirs()
        val name = page.title.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_").trim().trimStart('.').take(60).ifEmpty { "page" }
        var file = java.io.File(folder, "$name.mht")
        var n = 1
        while (file.exists()) file = java.io.File(folder, "$name (${n++}).mht")
        page.web.saveWebArchive(file.path, false) { saved ->
            if (saved != null) android.media.MediaScannerConnection.scanFile(context.applicationContext, arrayOf(saved), null, null)
            Toast.makeText(context, if (saved != null) "Saved to Download/Swiftlet" else "The page could not be saved",
                Toast.LENGTH_SHORT).show()
        }
    }

    fun useEngine(name: String) {
        engine = name
        prefs.edit().putString("engine", engine).apply()
        panel = ""
        if (ownHome.isEmpty() && page.address != HOME_PAGE) go(home)
    }

    fun clearData() {
        history.clear()
        saveHistory()
        icons.clear()
        if (!incognito) java.io.File(context.filesDir, "icons").deleteRecursively()
        WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()      // M11
        CookieManager.getInstance().removeAllCookies(null)
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().flush()
        GeolocationPermissions.getInstance().clearAll()
        resetPermissions()
        closed.clear()
        saveMarks()
        tabs.forEach {
            it.web.clearCache(true)
            it.web.clearHistory()
            it.web.clearFormData()
            it.state = null
            it.trail.clear()
            it.found.clear()
            it.shot = null
            it.icon = null
        }
        save()
    }

    /** Gives the downloader the same cookies, referer and browser name the page uses. */
    fun share(url: String) {
        if (incognito) return       // Python runs only in the main process; see handOff
        Python.getInstance().getModule("direct").callAttr("set_headers", url,
            CookieManager.getInstance().getCookie(url) ?: "", page.address, page.web.settings.userAgentString)
    }

    private val names = mutableMapOf<String, String>()

    fun rename(url: String, name: String) {
        if (incognito) names[url] = name
        else Python.getInstance().getModule("direct").callAttr("set_name", url, name)
    }

    /** What the download service (main process) needs for a file found in the private window. */
    fun handOff(intent: Intent, url: String): Intent = intent.putExtra("link", url)
        .putExtra("cookie", CookieManager.getInstance().getCookie(url) ?: "")
        .putExtra("referer", page.address).putExtra("agent", page.web.settings.userAgentString)
        .putExtra("name", names[url])

    var language by mutableStateOf(prefs.getString("language", java.util.Locale.getDefault().language)!!)
    var autoTranslate by mutableStateOf(prefs.getBoolean("autoTranslate", false))

    var asksTranslate by mutableStateOf<String?>(null)     // the language waiting for consent
    private val translateAllowed get() = prefs.getBoolean("translateOk", false)

    /** Page text leaves the phone when translated, so the first time the person is asked. */
    fun startTranslation(to: String) {
        if (!scripts) Toast.makeText(context, "Turn on JavaScript to translate", Toast.LENGTH_SHORT).show()
        else if (translateAllowed) page.translator.start(to) else asksTranslate = to
    }

    fun allowTranslation() {
        val to = asksTranslate ?: return
        asksTranslate = null
        prefs.edit().putBoolean("translateOk", true).apply()
        page.translator.start(to)
    }

    fun translate(to: String) {
        language = to
        prefs.edit().putString("language", to).apply()
        page.translateHidden = false
        // the source is detected per text, so a page in the same language can still have other text
        startTranslation(to)
    }

    /** Menu button: brings up the popup and translates; the language is picked from its settings. */
    fun showTranslate() {
        page.translateHidden = false
        if (page.translation != Translation.BUSY && page.translation != Translation.DONE) startTranslation(language)
    }

    fun toggleAutoTranslate() {
        autoTranslate = !autoTranslate
        prefs.edit().putBoolean("autoTranslate", autoTranslate).apply()
        if (autoTranslate && page.translation == Translation.OFFER) startTranslation(language)
    }

    /** What was searched for, newest first; only the last four are shown. */
    val searches = mutableStateListOf<String>().apply {
        val saved = JSONArray(prefs.getString("searches", "[]"))
        for (i in 0 until saved.length()) add(saved.getString(i))
    }

    /** Set in the browser's settings: recent searches are neither saved nor shown. */
    fun recentOff() = context.getSharedPreferences("ui", Context.MODE_PRIVATE).getBoolean("no_recent", false)

    private fun noteSearch(text: String) {
        if (incognito || recentOff()) return
        searches.remove(text)
        searches.add(0, text)
        while (searches.size > 4) searches.removeAt(searches.lastIndex)
        saveSearches()
    }

    private fun saveSearches() = prefs.edit().putString("searches", JSONArray(searches.toList()).toString()).apply()

    fun clearSearches() {
        searches.clear()
        if (!incognito) saveSearches()
    }

    fun go(typed: String) {
        val text = typed.trim()
        if (text.isEmpty()) return
        val url = when {
            "://" in text || text == "about:blank" -> text
            // a bare name with a port is a machine on the local network
            Regex("^[A-Za-z0-9-]+:\\d{1,5}(/.*)?$").matches(text) -> "http://$text"
            Regex("^localhost(:\\d+)?(/.*)?$").matches(text) -> "http://$text"
            "." in text && " " !in text -> "https://$text"
            else -> ENGINES.getValue(engine) + Uri.encode(text).also { noteSearch(text) }
        }
        page.address = url
        page.tapped = System.currentTimeMillis()
        page.web.loadUrl(url)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HomePage(browser: Browser) {
    val light = CouiTheme.contentColor.luminance() < 0.5f
    val top = homeTint(light)
    var text by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Mark?>(null) }
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxSize()
        .background(androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to if (browser.query == null) top else CouiTheme.colorScheme.background, (if (light) 0.3f else 0.45f) to CouiTheme.colorScheme.background))
        .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = if (browser.query == null) 150.dp else 12.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (browser.query == null) Label("Swiftlet", size = 48)
        Row(Modifier.fillMaxWidth().height(48.dp).then(if (light) Modifier.shadow(6.dp, CouiCapsuleShape).background(Color.White, CouiCapsuleShape)
            else Modifier.background(CouiPageDefaults.themeColors().card, CouiCapsuleShape))
            .padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val faint = CouiTheme.contentColor.copy(alpha = 0.6f)
            val engineUrl = ENGINES.getValue(browser.engine)
            val engineIcon = browser.iconOf(Uri.parse(engineUrl).host ?: "")
            androidx.compose.runtime.LaunchedEffect(engineUrl) { browser.fetchIcon(engineUrl) }
            if (engineIcon != null) androidx.compose.foundation.Image(
                remember(engineIcon) { if (browser.engine.contains("google", true)) noWhite(engineIcon) else engineIcon },
                null, Modifier.size(22.dp))
            else Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_search), contentDescription = null, tint = faint)
            TextField(value = text, onValueChange = { text = it; browser.query = it },
                modifier = Modifier.weight(1f).background(Color.Transparent).onFocusChanged {
                    if (it.isFocused) browser.query = text
                    else if (browser.query != null) browser.query = null
                },
                placeholder = "Search or enter a URL",
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                textStyle = TextStyle(fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); browser.go(text) }))
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { browser.voice() }, contentAlignment = Alignment.Center) {
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_mic), contentDescription = "Voice search", tint = faint)
            }
            if (browser.query != null) Label("Search", Modifier.clickable { focus.clearFocus(); browser.go(text) }
                .padding(horizontal = 10.dp, vertical = 8.dp), color = faint)
        }
        if (browser.query != null) Column { Suggestions(browser) }
        else (browser.shortcuts + null).chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { saved ->
                    // the built-in Google shortcut follows the chosen search engine
                    val item = if (saved?.title == "Google" && saved.url == "https://www.google.com/")
                        Mark(ENGINES.getValue(browser.engine).substringBefore("search?").substringBefore("?"), browser.engine)
                        else saved
                    Column(Modifier.weight(1f).combinedClickable(
                        onClick = { if (item == null) adding = true else browser.go(item.url) },
                        onLongClick = { removing = saved }),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val icon = item?.let { browser.iconOf(Uri.parse(it.url).host ?: "") }
                        androidx.compose.runtime.LaunchedEffect(item?.url) { item?.let { browser.fetchIcon(it.url) } }
                        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(CouiPageDefaults.themeColors().card),
                            contentAlignment = Alignment.Center) {
                            // the sharp Google "G" is transparent, so it gets its white disc here
                            val disc = icon != null && icon.width >= 96 && item?.url?.let { Uri.parse(it).host } == GOOGLE_HOST
                            if (icon != null) androidx.compose.foundation.Image(icon, null, Modifier.size(36.dp)
                                .clip(if (disc) CircleShape else RoundedCornerShape(8.dp))
                                .then(if (disc) Modifier.background(Color.White).padding(6.dp) else Modifier))
                            else Label(item?.title?.take(1) ?: "+", size = 24)
                        }
                        Label(item?.title ?: "Add", size = 12, color = CouiTheme.contentColor.copy(alpha = 0.65f))
                    }
                }
                repeat(5 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
    if (adding) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { adding = false },
            confirmAction = CouiDialogAction("Add", { browser.addShortcut(name, url); adding = false },
                style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Cancel", { adding = false })) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Add shortcut", size = 20)
                TextField(value = name, onValueChange = { name = it }, placeholder = "Name", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(CouiTheme.contentColor.copy(alpha = 0.08f)))
                TextField(value = url, onValueChange = { url = it }, placeholder = "Address", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(CouiTheme.contentColor.copy(alpha = 0.08f)))
            }
        }
    }
    removing?.let { item ->
        Dialog(onDismissRequest = { removing = null }, title = "Remove shortcut?",
            message = if (item.title == "Google" && item.url == "https://www.google.com/") browser.engine else item.title,
            confirmAction = CouiDialogAction("Remove", { browser.removeShortcut(item); removing = null },
                style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Cancel", { removing = null }))
    }
}

/** Copied text, then history and bookmarks that match what is being typed. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Suggestions(browser: Browser, edit: (String) -> Unit = {}) {
    val typed = browser.query?.trim() ?: return
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    fun open(to: String) { focus.clearFocus(); browser.go(to) }
    BackHandler { focus.clearFocus() }
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    val found = (browser.history.map { it.title to it.url } + browser.marks.map { it.title to it.url })
        .filter { (title, url) -> url != HOME_PAGE && (title.contains(typed, true) || url.contains(typed, true)) }
        .distinctBy { it.second }.take(if (typed.isEmpty()) 0 else 5)
    val faint = CouiTheme.contentColor.copy(alpha = 0.6f)
    var wiping by remember { mutableStateOf(false) }
    @Composable
    fun Line(title: String, under: String, tap: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = tap)
        .padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // "under" is the site's host; the rows without one are searches
        val icon = if (under.isEmpty()) null else browser.iconOf(under)
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            if (icon != null) androidx.compose.foundation.Image(icon, null, Modifier.fillMaxSize())
            else if (under.isEmpty()) Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_search),
                contentDescription = null, tint = faint)
            else Label(under.removePrefix("www.").removePrefix("m.").take(1).uppercase(), size = 16, color = faint)
        }
        Column(Modifier.weight(1f)) {
            Label(title)
            if (under.isNotEmpty()) Label(under, size = 13, color = faint)
        }
    }
    @Composable
    fun Act(icon: Int, name: String, tap: () -> Unit) = Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = tap),
        contentAlignment = Alignment.Center) {
        Icon(imageVector = ImageVector.vectorResource(icon), contentDescription = name, tint = faint)
    }
    val card = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp))
        .background(CouiPageDefaults.themeColors().card)
    val here = browser.page.address
    if (typed.isEmpty() && here.startsWith("http") && here != HOME_PAGE) {
        val host = Uri.parse(here).host.orEmpty()
        Row(card.clickable { open(here) }.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            browser.iconOf(host)?.let {
                androidx.compose.foundation.Image(it, null, Modifier.padding(end = 12.dp).size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                BasicText(browser.page.web.title?.ifEmpty { null } ?: host, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = CouiTheme.contentColor, fontSize = 15.sp))
                BasicText(here, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = faint, fontSize = 12.sp))
            }
            Act(R.drawable.ic_menu_share, "Share") {
                context.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND)
                    .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, here), "Share link"))
            }
            Act(R.drawable.ic_copy, "Copy") {
                clipboard.setPrimaryClip(ClipData.newPlainText("link", here))
                Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
            }
            Act(R.drawable.ic_edit, "Edit") { edit(here) }
        }
    }
    // the clipboard is read only when asked for, so that Android does not report a paste on every focus
    var revealed by remember { mutableStateOf<String?>(null) }
    fun copied() = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
    if (typed.isEmpty() && clipboard.hasPrimaryClip()) Row(card.clickable { copied()?.let { open(it) } }
        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(revealed ?: "Link that you copied", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = CouiTheme.contentColor, fontSize = 15.sp))
        Act(R.drawable.ic_eye, "Show") { revealed = if (revealed == null) copied() else null }
    }
    if (!browser.recentOff()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("Recent searches", Modifier.weight(1f), size = 18)
            if (browser.searches.isNotEmpty()) Box(Modifier.size(44.dp).clip(CircleShape).clickable { wiping = true },
                contentAlignment = Alignment.Center) {
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_trash), contentDescription = "Clear searches", tint = faint)
            }
        }
        if (typed.isEmpty()) FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            browser.searches.forEach { word ->
                Box(Modifier.clip(CouiCapsuleShape).background(CouiTheme.contentColor.copy(alpha = 0.1f))
                    .clickable { open(word) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Label(if (word.length > 22) word.take(22) + "\u2026" else word, size = 13)
                }
            }
        }
    }
    if (typed.isNotEmpty()) Line("Search \u201C$typed\u201D", "") { open(typed) }
    found.forEach { (title, url) -> Line(title.ifEmpty { url }, Uri.parse(url).host ?: url) { open(url) } }
    if (wiping) Dialog(onDismissRequest = { wiping = false }, title = "Clear searches?",
        message = "Your recent searches will be removed.",
        confirmAction = CouiDialogAction("Clear", { browser.clearSearches(); wiping = false }, style = CouiButtonStyle.Primary),
        dismissAction = CouiDialogAction("Cancel", { wiping = false }))
}

/** Google's icon comes on a white disc; only its colours are wanted in the search bar. */
private fun noWhite(icon: ImageBitmap): ImageBitmap {
    val copy = icon.asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, true) ?: return icon
    val pixels = IntArray(copy.width * copy.height)
    copy.getPixels(pixels, 0, copy.width, 0, 0, copy.width, copy.height)
    for (i in pixels.indices) pixels[i].let {
        if (minOf(it shr 16 and 255, it shr 8 and 255, it and 255) > 225) pixels[i] = 0
    }
    copy.setPixels(pixels, 0, copy.width, 0, 0, copy.width, copy.height)
    return copy.asImageBitmap()
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier, size: Int = 16, color: Color = CouiTheme.contentColor,
                  lines: Int = 1) = BasicText(
    text, modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Medium)
)

private const val PAGE_COLOR = """(function(){
    var meta = Array.from(document.querySelectorAll('meta[name="theme-color"]'))
        .find(function(m){ return !m.media || matchMedia(m.media).matches });
    if (meta) {
        var probe = document.createElement('i');
        probe.style.color = meta.content;
        document.documentElement.appendChild(probe);
        var found = probe.style.color && getComputedStyle(probe).color;
        probe.remove();
        if (found) return found;
    }
    var list = [document.body, document.documentElement];
    for (var i = 0; i < list.length; i++) {
        var c = list[i] && getComputedStyle(list[i]).backgroundColor;
        if (c && c != 'transparent' && c != 'rgba(0, 0, 0, 0)') return c;
    }
    return '';
})()"""

/** Reads the colour a page uses, so the top bar can continue it as Chrome does. */
private fun readColor(tab: Page, view: WebView) = view.evaluateJavascript(PAGE_COLOR) { answer ->
    if (tab.address == HOME_PAGE) return@evaluateJavascript      // the start page sets its own tint
    val rgb = Regex("""rgba?\((\d+), (\d+), (\d+)""").find(answer)?.destructured
    tab.color = rgb?.let { (r, g, b) -> Color(r.toInt(), g.toInt(), b.toInt()) }
}

@Composable
fun BrowserPage(
    browser: Browser, modifier: Modifier, bottom: androidx.compose.ui.unit.Dp,
    download: (String) -> Unit, youtube: (String) -> Unit, exit: () -> Unit,
    playlist: ((String) -> Unit)? = null,     // not in the private window, which has no Python
    atBottom: Boolean = false,                // address bar under the page
    moveBar: (Boolean) -> Unit = {},          // its switch in the browser's settings
    app: ((Int) -> Unit)? = null              // opens another page of the app
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val surface = CouiPageDefaults.themeColors().card
    val light = CouiTheme.contentColor.luminance() < 0.5f
    val tab = browser.page
    // short form while reading: no https://, www. or closing slash
    val shown = if (tab.address.trimEnd('/') == browser.home.trimEnd('/')) ""
        else tab.address.removePrefix("https://").removePrefix("www.").removeSuffix("/")
    // one field for each tab: a page that moves on while you type must not wipe the text
    val field = remember(tab) { TextFieldState(shown) }
    var editing by remember(field) { mutableStateOf(false) }
    LaunchedEffect(field, shown) { if (!editing) field.setTextAndPlaceCursorAtEnd(shown) }
    LaunchedEffect(field, editing) {
        // after leaving the field query is null, and must stay so or the panel covers the page
        if (editing) snapshotFlow { field.text.toString() }.collect { if (browser.query != null) browser.query = it }
    }
    val listed = playlist != null && tab.address.isNotEmpty() && onSite(tab.address, listOf("youtube.com")) &&
        !Uri.parse(tab.address).getQueryParameter("list").isNullOrEmpty()
    val page = tab.address.takeIf { it.isNotEmpty() && onSite(it, SOCIAL) && (listed || VIDEO_PAGE.containsMatchIn(it)) }
    // a video inside a playlist can mean either one, so ask
    var either by remember { mutableStateOf<String?>(null) }
    either?.let { url ->
        Dialog(
            onDismissRequest = { either = null },
            title = "Download",
            message = "This video is part of a playlist.",
            neutralAction = CouiDialogAction("This video", { either = null; browser.share(url); youtube(url) },
                colors = CouiButtonDefaults.secondaryColors().copy(content = CouiTheme.contentColor)),
            confirmAction = CouiDialogAction("Whole playlist", { either = null; playlist?.invoke(url) },
                colors = CouiButtonDefaults.secondaryColors().copy(content = CouiTheme.contentColor)),
            dismissAction = CouiDialogAction("Cancel", { either = null },
                colors = CouiButtonDefaults.secondaryColors().copy(content = CouiDialogDefaults.colors(CouiTheme.isDark).destructive))
        )
    }
    val items = listOfNotNull(page) + tab.found

    // a file found on the page opens the same card as a tapped download
    fun ask(url: String) { browser.open = false; browser.asked = Asked(url, fileName(url, null, null), 0) }
    LaunchedEffect(browser.open, tab.found.size) {
        if (browser.open && items.size == 1 && tab.found.size == 1) ask(tab.found[0])
    }

    // several files: choose one in the same card, then the download card takes over
    if (browser.open && !(items.size == 1 && tab.found.size == 1)) Dialog(
        onDismissRequest = { browser.open = false },
        confirmAction = CouiDialogAction("Cancel", { browser.open = false })
    ) {
        val faint = CouiTheme.colorScheme.onSurfaceVariant
        Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Label("Download file", Modifier.padding(top = 16.dp, bottom = 12.dp), size = 20)
            items.forEach { url ->
                val uri = Uri.parse(url)
                Column(Modifier.fillMaxWidth().clickable {
                    if (url in tab.found) ask(url)
                    else {
                        browser.open = false
                        browser.share(url)
                        download(url)
                        Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
                    }
                }.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(uri.lastPathSegment ?: url, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = CouiTheme.contentColor, fontSize = 16.sp))
                    Label(uri.host.orEmpty(), size = 13, color = faint)
                    Divider()
                }
            }
        }
    }

    browser.asked?.let { file ->
        // a found link does not say its size, so ask the server (not from a private window)
        var size by remember(file) { mutableStateOf(file.size) }
        val agent = tab.web.settings.userAgentString
        LaunchedEffect(file) {
            if (file.size <= 0 && !browser.incognito) size = withContext(Dispatchers.IO) {
                runCatching {
                    val link = java.net.URL(file.url).openConnection() as java.net.HttpURLConnection
                    try {
                        link.requestMethod = "HEAD"
                        link.connectTimeout = 8000
                        link.readTimeout = 8000
                        link.setRequestProperty("User-Agent", agent)
                        link.setRequestProperty("Accept-Encoding", "identity")
                        android.webkit.CookieManager.getInstance().getCookie(file.url)?.let { link.setRequestProperty("Cookie", it) }
                        if (link.responseCode == 200) link.contentLengthLong else 0L
                    } finally { link.disconnect() }
                }.getOrDefault(0L)
            }
        }
        // the name is edited without its type, which is shown beside it
        val type = file.name.substringAfterLast('.', "")
        var name by remember(file) { mutableStateOf(if (type.isEmpty()) file.name else file.name.dropLast(type.length + 1)) }
        val disk = remember(file) { Environment.getExternalStorageDirectory() }
        val free = remember(file) { disk.usableSpace }
        val faint = CouiTheme.colorScheme.onSurfaceVariant
        Dialog(
            onDismissRequest = { browser.asked = null },
            confirmAction = CouiDialogAction("Start", {
                browser.asked = null
                browser.share(file.url)
                val typed = name.trim().ifEmpty { "file" }
                browser.rename(file.url, if (type.isEmpty()) typed else "$typed.$type")
                download(file.url)
                Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
            }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Cancel", { browser.asked = null })
        ) {
            val accent = CouiTheme.colorScheme.accent
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Download file", Modifier.padding(top = 16.dp, bottom = 6.dp), size = 20)
                Column {
                    Label("Save as:", size = 14, color = faint)
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            BasicTextField(value = name, onValueChange = { name = it.replace("\n", "") },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), cursorBrush = SolidColor(accent),
                                textStyle = TextStyle(color = CouiTheme.contentColor, fontSize = 16.sp))
                            Divider()
                        }
                        if (type.isNotEmpty()) Column(Modifier.padding(start = 12.dp).width(56.dp)) {
                            Label(type, Modifier.padding(bottom = 6.dp), color = accent)
                            Divider()
                        }
                    }
                }
                // 1024-based like download managers; the site may not say the size at all
                Label(if (size <= 0) "Size unknown" else (if (size < 1L shl 30)
                    "%.2fMB".format(size / 1048576.0) else "%.2fGB".format(size / 1073741824.0)) +
                    " (${size} bytes)", size = 14, color = faint)
                Label("Save to Download/Swiftlet · " + Formatter.formatFileSize(context, free) + " free",
                    size = 13, color = faint)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(Uri.parse(file.url).host.orEmpty(), Modifier.weight(1f), size = 13, color = faint)
                    Label("Copy link", Modifier.clickable {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("link", file.url))
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), size = 14, color = accent)
                }
            }
        }
    }

    browser.askedPage?.let { file ->
        Dialog(
            onDismissRequest = { browser.askedPage = null },
            title = "Save file?",
            message = "${Uri.parse(file.web.url.orEmpty()).host ?: "This page"} wants to save a " +
                "${file.mime?.ifEmpty { null } ?: "unknown type"} file to Download/Swiftlet.",
            confirmAction = CouiDialogAction("Save", {
                browser.askedPage = null
                savePageFile(file.web, file.url, file.disposition, file.mime)
            }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Cancel", { browser.askedPage = null })
        )
    }
    if (browser.asksTranslate != null) Dialog(
        onDismissRequest = { browser.asksTranslate = null },
        title = "Translate with Google?",
        message = "The text of the page, including anything private on it, is sent to Google.",
        confirmAction = CouiDialogAction("Translate", { browser.allowTranslation() }, style = CouiButtonStyle.Primary),
        dismissAction = CouiDialogAction("Cancel", { browser.asksTranslate = null })
    )
    browser.newWindow?.let { w ->
        Dialog(
            onDismissRequest = { w.answer(false) },
            title = "Open new window?",
            message = "${w.from} wants to open a new window.",
            confirmAction = CouiDialogAction("Open", { w.answer(true) }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Block", { w.answer(false) })
        )
    }
    browser.jump?.let { j ->
        Dialog(
            onDismissRequest = { browser.jump = null },
            title = "Redirect blocked",
            message = "The page tried to move to ${Uri.parse(j.url).host}.",
            confirmAction = CouiDialogAction("Open", { browser.jump = null; j.web.loadUrl(j.url) }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Stay", { browser.jump = null })
        )
    }
    if (browser.unsafe.isNotEmpty()) Dialog(
        onDismissRequest = { browser.unsafe = "" },
        title = "Dangerous site blocked",
        message = "Google Safe Browsing reports that ${browser.unsafe} may harm your phone or steal your data.",
        confirmAction = CouiDialogAction("OK", { browser.unsafe = "" }, style = CouiButtonStyle.Primary)
    )
    browser.login?.let { login -> LoginDialog(login) { browser.login = null } }

    browser.wants?.let { w ->
        Dialog(
            onDismissRequest = { w.answer(null) },
            title = "Allow ${w.what}?",
            message = "${w.origin} wants to use your ${w.what}.",
            confirmAction = CouiDialogAction("Allow", { w.answer(true) }, style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Block", { w.answer(false) })
        )
    }
    browser.editing?.let { mark ->
        var title by remember(mark) { mutableStateOf(mark.title) }
        var url by remember(mark) { mutableStateOf(mark.url) }
        Dialog(
            onDismissRequest = { browser.editing = null },
            confirmAction = CouiDialogAction("Save", { browser.changeMark(mark, title, url.trim()); browser.editing = null },
                style = CouiButtonStyle.Primary),
            dismissAction = CouiDialogAction("Cancel", { browser.editing = null })
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Edit bookmark", size = 20)
                TextField(value = title, onValueChange = { title = it }, placeholder = "Name", modifier = Modifier.fillMaxWidth())
                TextField(value = url, onValueChange = { url = it }, placeholder = "Address", modifier = Modifier.fillMaxWidth())
            }
        }
    }
    // a private window loses its tabs on leaving, so that one still asks
    var quitting by remember { mutableStateOf(false) }
    if (quitting) Dialog(
        onDismissRequest = { quitting = false },
        title = "Close private window?",
        message = "All private tabs will be closed.",
        confirmAction = CouiDialogAction("Yes", { quitting = false; browser.closeAll(); exit() },
            style = CouiButtonStyle.Primary),
        dismissAction = CouiDialogAction("No", { quitting = false })
    )
    BackHandler {
        when {
            browser.full != null -> browser.leaveFullScreen()
            browser.finding -> browser.closeFind()
            browser.panel.isNotEmpty() -> browser.panel = ""
            browser.open -> browser.open = false
            // as in Chrome: with no page to go back to, the app is put away
            !browser.back() -> if (browser.incognito) quitting = true
                else (context as? android.app.Activity)?.moveTaskToBack(true)
        }
    }
    if (browser.panel in listOf("history", "filters", "bookmarks", "permissions", "console", "settings")) {
        Panel(browser, modifier.padding(bottom = 8.dp), atBottom, moveBar)
        return
    }
    if (browser.panel == "tabs") {
        TabGrid(browser, modifier.padding(bottom = bottom), surface)
        return
    }

    @Composable
    fun Tool(sign: String, tap: () -> Unit) = Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = tap).semantics { contentDescription = "Close" },
        contentAlignment = Alignment.Center
    ) { Label(sign, size = 22) }

    // pages add their video late, so keep looking
    var hasVideo by remember(tab) { mutableStateOf(false) }
    LaunchedEffect(tab, tab.address) {
        hasVideo = false
        while (tab.address != HOME_PAGE) {
            tab.web.evaluateJavascript(HAS_VIDEO) { hasVideo = it == "true" }
            kotlinx.coroutines.delay(1500)
        }
    }

    // the start page stays as it is
    val low = atBottom && tab.address != HOME_PAGE
    val bar: @Composable () -> Unit = {
        AnimatedVisibility(!browser.floating && (!browser.barHidden || browser.panel == "menu") &&
            !(browser.query != null && tab.address == HOME_PAGE),      // searching takes the whole start page
            enter = expandVertically(), exit = shrinkVertically()) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tab.address == HOME_PAGE) Box(Modifier.weight(1f).height(40.dp))
                else {
                Box(Modifier.padding(end = 4.dp).size(40.dp).clip(CircleShape)
                    .clickable { focus.clearFocus(); browser.go(browser.home) }
                    .semantics { contentDescription = "Home" },
                    contentAlignment = Alignment.Center) {
                    Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_home),
                        contentDescription = null, modifier = Modifier.size(22.dp))
                }
                // a slim field: the kit's own is taller than a browser bar needs
                TextField(
                    state = field,
                    modifier = Modifier.weight(1f).height(40.dp).clip(CouiCapsuleShape)
                        .onFocusChanged {
                            editing = it.isFocused
                            if (it.isFocused) { field.clearText(); browser.query = "" }
                            else if (browser.query != null) {
                                browser.query = null
                                field.setTextAndPlaceCursorAtEnd(shown)
                            }
                        }
                        // the card colour vanishes on a tinted page, so tint the field from the text colour
                        .background(if (tab.color == null) surface else CouiTheme.contentColor.copy(alpha = 0.1f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    textStyle = TextStyle(fontSize = 15.sp),
                    placeholder = if (browser.incognito) "Private: search or type address"
                        else "Search ${browser.engine} or type URL",
                    // the search engine while typing, the site's permissions while reading
                    leading = {
                        if (editing) {
                            val from = ENGINES.getValue(browser.engine)
                            val logo = browser.iconOf(Uri.parse(from).host ?: "")
                            LaunchedEffect(from) { browser.fetchIcon(from) }
                            if (logo != null) androidx.compose.foundation.Image(
                                remember(logo) { if (browser.engine.contains("google", true)) noWhite(logo) else logo },
                                null, Modifier.padding(end = 8.dp).size(18.dp))
                            else Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_search),
                                contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                        } else Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_site),
                            contentDescription = "Site permissions",
                            modifier = Modifier.padding(end = 8.dp).size(18.dp).clickable { browser.panel = "permissions" })
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    onKeyboardAction = { val to = field.text.toString(); focus.clearFocus(); browser.go(to) }
                )
                if (editing && field.text.isNotEmpty()) Box(Modifier.size(36.dp).clip(CircleShape)
                    .clickable { field.clearText() }.semantics { contentDescription = "Clear" },
                    contentAlignment = Alignment.Center) { Label("\u2715", size = 16) }
                }
                if (hasVideo && !editing) Box(Modifier.padding(start = 4.dp).size(40.dp).clip(CircleShape)
                    .clickable { browser.floatVideo() }.semantics { contentDescription = "Floating video" },
                    contentAlignment = Alignment.Center) {
                    Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_float),
                        contentDescription = null, modifier = Modifier.size(24.dp))
                }
                Box(Modifier.padding(start = 4.dp).size(40.dp).clip(CircleShape).clickable { browser.openTabs() }
                    .semantics { contentDescription = "Tabs" },
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(24.dp).border(2.dp, CouiTheme.contentColor, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center) { Label("${browser.tabs.size}", size = 12) }
                }
                Box {
                    Column(Modifier.size(40.dp).clip(CircleShape).clickable { browser.panel = "menu" }
                        .semantics { contentDescription = "Menu" },
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        repeat(3) { Box(Modifier.size(4.5.dp).clip(CircleShape).background(CouiTheme.contentColor)) }
                    }
                    BrowserMenu(browser, items.isNotEmpty(), app.takeIf { low })
                }
            }
        }
    }

    Column(if (low) modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)) else modifier) {
        if (!low) bar()
        if (browser.finding) FindBar(browser)
        if (tab.progress < 100) Box(
            Modifier.fillMaxWidth(tab.progress / 100f).height(2.dp).background(CouiTheme.colorScheme.accent))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // a point under the finger for the link menu to open from
            Box(Modifier.offset { browser.heldAt }.size(1.dp)) { LinkMenu(browser) }
            key(tab) {
                AndroidView(
                    factory = {
                        (tab.web.parent as? ViewGroup)?.removeView(tab.web)
                        // without this WebView counts as wrap-content and sizes page heights (vh) wrongly
                        tab.web.apply { layoutParams = ViewGroup.LayoutParams(-1, -1) }
                    },
                    modifier = Modifier.fillMaxSize().clipToBounds(),
                    // no white flash between pages in the dark theme
                    update = { it.setBackgroundColor(if (light) android.graphics.Color.WHITE else android.graphics.Color.BLACK) }
                )
            }
            if (tab.address == HOME_PAGE) HomePage(browser)
            else if (browser.query != null) Column(Modifier.fillMaxSize().background(CouiTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()).padding(12.dp)) {
                Suggestions(browser) { field.setTextAndPlaceCursorAtEnd(it) }
            }
            if (tab.translation != Translation.NONE && !tab.translateHidden) TranslateBar(browser,
                Modifier.align(Alignment.TopCenter))
            if (tab.error.isNotEmpty()) LoadError(tab.address, tab.error) { tab.web.reload() }
            if (items.isNotEmpty() && !browser.open && !browser.floating) Box(
                Modifier.align(Alignment.BottomEnd).padding(bottom = if (low) 0.dp else bottom).padding(16.dp).size(60.dp).clip(CircleShape)
                    .background(CouiTheme.colorScheme.accent).clickable {
                        // a video page goes straight to its sheet, the list is only for files found on other pages
                        when {
                            page == null -> browser.open = true
                            !listed -> { browser.share(page); youtube(page) }
                            Uri.parse(page).getQueryParameter("v") != null -> either = page
                            else -> playlist?.invoke(page)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Download" }) {
                    fun at(x: Float, y: Float) = center + androidx.compose.ui.geometry.Offset(x.dp.toPx(), y.dp.toPx())
                    fun line(a: androidx.compose.ui.geometry.Offset, b: androidx.compose.ui.geometry.Offset) =
                        drawLine(Color.White, a, b, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                    val tip = at(0f, 12f)
                    line(at(0f, -13f), tip)
                    line(at(-9.5f, 2.5f), tip)
                    line(at(9.5f, 2.5f), tip)
                }
            }
        }
        if (low) bar()
    }
}

@Composable
private fun TabGrid(browser: Browser, modifier: Modifier, surface: Color) {
    var query by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val accent = CouiTheme.colorScheme.accent
    val shown = browser.tabs.filter { (it.title + " " + it.address).contains(query, ignoreCase = true) }
    fun done() { browser.panel = "" }
    var picking by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<Page>()) }
    val context = LocalContext.current
    fun stopPicking() { picking = false; picked = emptySet() }
    BackHandler(picking) { stopPicking() }

    @Composable
    fun Key(text: String, tap: () -> Unit) = HeaderButton(tap) {
        val name = if (text == "+") "New tab" else "Cancel selection"
        Label(text, Modifier.semantics { contentDescription = name }, size = 30)
    }

    Box(modifier) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (picking) {
                Key("✕") { stopPicking() }
                Spacer(Modifier.weight(1f))
                Label("${picked.size} selected", size = 18)
                Spacer(Modifier.weight(1f))
                Label("Close", Modifier.clip(CircleShape).clickable(enabled = picked.isNotEmpty()) {
                    picked.forEach { t -> browser.tabs.indexOf(t).let { if (it >= 0) browser.close(it) } }
                    stopPicking()
                }.padding(10.dp), color = if (picked.isEmpty()) CouiTheme.colorScheme.onSurfaceVariant else accent)
            } else {
                Key("+") { browser.newTab(); done() }
                Spacer(Modifier.weight(1f))
                Label("${browser.tabs.size} tabs", size = 18)
                Spacer(Modifier.weight(1f))
                Box {
                    HeaderButton({ menu = true }) { MenuDots() }
                    Menu(
                        expanded = menu, onDismissRequest = { menu = false },
                        items = listOf(
                            menuItem("new", "New tab", R.drawable.ic_menu_add),
                            menuItem("close", "Close all tabs", R.drawable.ic_menu_trash),
                            menuItem("select", "Select tabs", R.drawable.ic_menu_filter),
                            menuItem("settings", "Settings", R.drawable.ic_menu_code, divider = true)),
                        onItemClick = {
                            menu = false
                            when (it.value) {
                                "new" -> { browser.newTab(); done() }
                                "close" -> { browser.closeAll(); done() }
                                "select" -> picking = true
                                else -> browser.panel = "settings"
                            }
                        },
                        style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                    )
                }
            }
        }
        Box(Modifier.layout { measurable, limits ->
            val side = 16.dp.roundToPx()
            val wide = limits.maxWidth + side * 2
            val bar = measurable.measure(limits.copy(minWidth = wide, maxWidth = wide))
            layout(limits.maxWidth, bar.height) { bar.place(-side, 0) }
        }) { PanelSearch(query, { query = it }, "Search your tabs") }
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.weight(1f).padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(shown) { t ->
                val index = browser.tabs.indexOf(t)
                val selected = if (picking) t in picked else index == browser.current
                Column(Modifier.border(2.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(24.dp))
                    .padding(4.dp).clip(RoundedCornerShape(20.dp)).background(surface)
                    .clickable {
                        if (picking) picked = if (t in picked) picked - t else picked + t
                        else { browser.show(index); done() }
                    }) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val icon = t.icon
                        val iconSize = Modifier.padding(end = 8.dp).size(22.dp)
                        if (icon != null) Image(icon, null, iconSize.clip(CircleShape))
                        else Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_site), contentDescription = null,
                            modifier = iconSize)
                        Label(t.title.ifEmpty { Uri.parse(t.address).host ?: "New tab" }, Modifier.weight(1f), size = 14)
                        if (!picking) Label("✕", Modifier.clickable { browser.close(index) }.padding(horizontal = 6.dp), size = 18)
                    }
                    Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        t.shot?.let { Image(it, null, Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter) }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MenuDots() = Column(Modifier.semantics { contentDescription = "More" },
    verticalArrangement = Arrangement.spacedBy(3.dp)) {
    repeat(3) { Box(Modifier.size(4.dp).clip(CircleShape).background(CouiTheme.contentColor)) }
}

/** COUI top bar back button; a plain circle below Android 14, where the kit's one is unavailable. */
@Composable
internal fun BackButton(back: () -> Unit) = HeaderButton(back) {
    Icon(imageVector = CouiIcons.Outlined.Back, contentDescription = "Back")
}

@Composable
private fun HeaderButton(tap: () -> Unit, content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= 34) {
        // The button samples what is behind it, so the source must not contain the button itself
        val backdrop = rememberCouiBackdrop()
        val background = CouiTheme.colorScheme.background
        Box {
            Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(background))
            TopAppBarButton(onClick = tap, backdrop = backdrop) { content() }
        }
    } else {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(CouiTheme.contentColor.copy(alpha = 0.1f))
                .clickable(onClick = tap),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
private fun menuItem(key: String, text: String, icon: Int, divider: Boolean = false, checked: Boolean? = null,
                 enabled: Boolean = true) = CouiMenuItem(
    value = key, text = text, icon = ImageVector.vectorResource(icon), dividerBefore = divider,
    checked = checked, enabled = enabled)

/** The name the server gives, then one found in the address. Android's guess alone often ends in ".bin". */
private fun fileName(url: String, disposition: String?, mime: String?): String {
    fun sent(pattern: String) =
        Regex(pattern, RegexOption.IGNORE_CASE).find(disposition.orEmpty())?.groupValues?.get(1)?.trim()
    val typed = Regex("\\.(mkv|mp4|webm|avi|mov|m4v|mp3|m4a|flac|apk|apks|zip|rar|7z|pdf|iso|exe|srt|jpe?g|png)$", RegexOption.IGNORE_CASE)
    val address = Uri.parse(url)
    val name = sent("filename\\*\\s*=\\s*[\\w-]+'[^']*'([^;]+)")?.let { Uri.decode(it) }
        ?: sent("filename\\s*=\\s*\"([^\"]+)\"")
        ?: sent("filename\\s*=\\s*([^;\"]+)")
        ?: address.lastPathSegment?.takeIf { typed.containsMatchIn(it) }
        // download hosts often carry the name as a parameter
        ?: address.queryParameterNames.firstNotNullOfOrNull { key ->
            address.getQueryParameter(key)?.takeIf { typed.containsMatchIn(it) }
        }
    return name?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: URLUtil.guessFileName(url, disposition, mime)
}

/** Actions for a link or picture that was pressed and held. */
@Composable
private fun LinkMenu(browser: Browser) {
    val context = LocalContext.current
    // kept while the menu animates away
    var link by remember { mutableStateOf("") }
    if (browser.held.isNotEmpty()) link = browser.held
    Menu(
        expanded = browser.held.isNotEmpty(), onDismissRequest = { browser.held = "" },
        items = listOf(
            menuItem("new", "Open in new tab", R.drawable.ic_menu_add),
            menuItem("background", "Open in background tab", R.drawable.ic_menu_add),
            menuItem("copy", "Copy link", R.drawable.ic_menu_site, divider = true),
            menuItem("share", "Share link", R.drawable.ic_menu_share),
            menuItem("download", "Download", R.drawable.ic_menu_download)),
        onItemClick = {
            browser.held = ""
            when (it.value) {
                "new" -> browser.openChild(link)
                "background" -> browser.newBackgroundTab(link)
                "copy" -> {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("link", link))
                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                }
                "share" -> {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link)
                    context.startActivity(Intent.createChooser(send, null))
                }
                "download" -> { browser.page.add(link); browser.open = true }
            }
        },
        style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
    )
}

@Composable
private fun FindBar(browser: Browser) {
    var text by remember { mutableStateOf("") }
    val accent = CouiTheme.colorScheme.accent

    @Composable
    fun Key(sign: String, name: String, tap: () -> Unit) = Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(onClick = tap).semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) { Label(sign, size = 20, color = accent) }

    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextField(value = text, onValueChange = { text = it; browser.find(it) }, modifier = Modifier.weight(1f),
            placeholder = "Find in page", autoFocus = true)
        Label(browser.page.matches, Modifier.padding(horizontal = 8.dp), size = 13)
        Key("↑", "Previous match") { browser.page.web.findNext(false) }
        Key("↓", "Next match") { browser.page.web.findNext(true) }
        Key("✕", "Close find") { browser.closeFind() }
    }
}

/** The translate popup over the top of the page, built from COUI-Kit parts. */
@Composable
private fun TranslateBar(browser: Browser, modifier: Modifier) {
    val tab = browser.page
    var choosing by remember { mutableStateOf(false) }
    val action = when (tab.translation) {
        Translation.OFFER -> "Translate"
        Translation.FAILED -> "Retry"
        else -> "Undo"
    }
    var dragged by remember { mutableFloatStateOf(0f) }
    val solid = CouiPageDefaults.themeColors().card.compositeOver(
        if (androidx.compose.foundation.isSystemInDarkTheme()) Color.Black else Color.White)
    Box(modifier.padding(8.dp).clip(RoundedCornerShape(28.dp)).background(solid).pointerInput(tab) {
        // swipe up to put the popup away; the page stays translated
        detectVerticalDragGestures(onDragStart = { dragged = 0f }) { _, amount ->
            dragged += amount
            if (dragged < -40f) tab.translateHidden = true
        }
    }) {
        Item(
            icon = { Icon(imageVector = CouiIcons.Outlined.Translate, contentDescription = null) },
            summary = { Label(if (tab.translation == Translation.FAILED) tab.translator.error
                else "Auto to ${languageName(browser.language)}", size = 13,
                color = CouiTheme.colorScheme.onSurfaceVariant) },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).clickable { choosing = true },
                        contentAlignment = Alignment.Center) {
                        Icon(imageVector = CouiIcons.Outlined.Setting, contentDescription = "Translate settings")
                    }
                    Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 28.dp)
                        .background(CouiTheme.colorScheme.outlineVariant))
                    if (tab.translation == Translation.BUSY) Box(Modifier.width(60.dp),
                        contentAlignment = Alignment.Center) { Spinner() }
                    else Box(Modifier.width(60.dp).height(40.dp).clip(CouiCapsuleShape).clickable {
                        if (action == "Undo") tab.translator.stop() else browser.startTranslation(browser.language)
                    }, contentAlignment = Alignment.Center) {
                        Label(action, size = 14, color = CouiTheme.colorScheme.accent)
                    }
                }
            }
        ) {
            Label(when (tab.translation) {
                Translation.OFFER -> "Translate page?"
                Translation.BUSY -> "Translating page"
                Translation.FAILED -> "Translation failed"
                else -> "Page translated"
            })
        }
    }
    SingleChoiceDialog(
        visible = choosing,
        title = "Translate to",
        items = LANGUAGES.map { (code, name) -> CouiSingleChoiceItem(code, name) },
        selectedValue = browser.language,
        onItemSelected = { choosing = false; browser.translate(it) },
        onDismissRequest = { choosing = false },
        actionRows = listOf(listOf(CouiDialogAction(
            if (browser.autoTranslate) "Turn off auto translate" else "Always translate",
            { choosing = false; browser.toggleAutoTranslate() })))
    )
}

/** A turning arc, like the one in COUI-Kit's loading dialog. */
@Composable
private fun Spinner() {
    val turn by rememberInfiniteTransition(label = "spinner").animateFloat(0f, 360f,
        infiniteRepeatable(tween(900, easing = LinearEasing)), label = "turn")
    val color = CouiTheme.colorScheme.accent
    Canvas(Modifier.size(24.dp)) {
        drawArc(color, turn, 270f, useCenter = false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** The browser's three-dot menu. */
@Composable
private fun BrowserMenu(browser: Browser, files: Boolean, app: ((Int) -> Unit)? = null) {
    val context = LocalContext.current
    val engines = ENGINES.keys.map { CouiMenuItem(value = it, text = it, selected = it == browser.engine) }
    Menu(
        // the menu scrolls instead of running under the status bar
        modifier = Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp - 128).dp),
        expanded = browser.panel == "menu", onDismissRequest = { browser.panel = "" },
        items = listOfNotNull(
            menuItem("new", "New tab", R.drawable.ic_menu_add),
            if (app == null) null else menuItem("app:0", "Downloads", R.drawable.ic_menu_code),
            if (app == null) null else menuItem("app:1", "App settings", R.drawable.ic_menu_site),
            if (browser.incognito) null else menuItem("mark", if (browser.marked()) "Remove bookmark" else "Add bookmark",
                if (browser.marked()) R.drawable.ic_menu_star_filled else R.drawable.ic_menu_star),
            if (browser.incognito) null else menuItem("history", "History", R.drawable.ic_menu_history),
            menuItem("reopen", "Reopen closed tab", R.drawable.ic_menu_reload, enabled = browser.closed.isNotEmpty()),
            if (browser.incognito) null else menuItem("private", "Private window", R.drawable.ic_menu_site),
            if (browser.incognito) null else CouiMenuItem(value = "more", text = "More", icon = ImageVector.vectorResource(R.drawable.ic_menu_code),
                children = listOf(
                    CouiMenuItem(value = "home", text = "Set as homepage"),
                    CouiMenuItem(value = "homereset", text = "Default homepage"),
                    CouiMenuItem(value = "export", text = "Export bookmarks and history"),
                    CouiMenuItem(value = "import", text = "Import backup"),
                    CouiMenuItem(value = "sites", text = "Site permissions"),
                    CouiMenuItem(value = "permissions", text = "Reset site permissions"))),
            menuItem("desktop", "Desktop site", R.drawable.ic_menu_desktop, divider = true, checked = browser.desktop),
            CouiMenuItem(value = "engine", text = "Search engine",
                icon = ImageVector.vectorResource(R.drawable.ic_menu_search), children = engines),
            menuItem("translate", "Translate page", R.drawable.ic_menu_site),
            CouiMenuItem(value = "textsize", text = "Text size", icon = ImageVector.vectorResource(R.drawable.ic_menu_code),
                children = listOf(75, 100, 125, 150, 175).map {
                    CouiMenuItem(value = "zoom:$it", text = "$it%", selected = it == browser.zoom) }),
            menuItem("reload", "Reload", R.drawable.ic_menu_reload),
            CouiMenuItem(value = "settings", text = "Settings", icon = CouiIcons.Outlined.Setting, dividerBefore = true)),
        onItemClick = {
            when (it.value) {
                "desktop" -> browser.toggle(it.value)
                "history", "settings" -> browser.panel = it.value
                in ENGINES.keys -> browser.useEngine(it.value)
                "translate" -> { browser.panel = ""; browser.showTranslate() }
                else -> {
                    browser.panel = ""
                    when (it.value) {
                        "new" -> browser.newTab()
                        "app:0", "app:1" -> app?.invoke(it.value.substringAfter(':').toInt())
                        "mark" -> browser.toggleMark()
                        "reopen" -> browser.reopen()
                        "private" -> context.startActivity(Intent(context, PrivateActivity::class.java))
                        "home" -> browser.setHomePage(browser.page.address)
                        "homereset" -> browser.setHomePage("")
                        "export" -> browser.exportData()
                        "import" -> browser.importData()
                        "sites" -> browser.panel = "permissions"
                        "permissions" -> browser.resetPermissions()
                        "zoom:75", "zoom:100", "zoom:125", "zoom:150", "zoom:175" -> browser.textSize(it.value.substringAfter(':').toInt())
                        "reload" -> browser.page.web.reload()
                    }
                }
            }
        },
        showSelectionCheckmark = true,
        style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
    )
}

@Composable
private fun WipeDialog(browser: Browser, close: () -> Unit) = Dialog(
    onDismissRequest = close,
    title = "Delete browsing data?",
    message = "History, cookies, site data and cache are deleted.",
    confirmAction = CouiDialogAction("Delete", { close(); browser.clearData() }, style = CouiButtonStyle.Primary),
    dismissAction = CouiDialogAction("Cancel", close)
)

@Composable
private fun PanelSearch(query: String, onChange: (String) -> Unit, placeholder: String) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), contentAlignment = Alignment.CenterStart) {
        TextField(
            value = query, onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().height(46.dp).clip(CouiCapsuleShape).background(CouiPageDefaults.themeColors().card),
            contentPadding = PaddingValues(start = 44.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            textStyle = TextStyle(fontSize = 15.sp),
            placeholder = placeholder)
        Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_menu_search), contentDescription = null,
            modifier = Modifier.padding(start = 16.dp).size(20.dp))
    }
}

/** History and filters, each a page of its own. */
@Composable
private fun Panel(browser: Browser, modifier: Modifier, atBottom: Boolean, moveBar: (Boolean) -> Unit) {
    val context = LocalContext.current
    val accent = CouiTheme.colorScheme.accent
    val faint = CouiTheme.colorScheme.onSurfaceVariant
    var query by remember { mutableStateOf("") }
    var wipe by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }

    if (wipe) WipeDialog(browser) { wipe = false }

    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BackButton { browser.panel = "" }
            Label(browser.panel.replaceFirstChar { it.uppercase() },
                Modifier.weight(1f).padding(start = 16.dp), size = 22)
            if (browser.panel == "history") Box {
                HeaderButton({ menu = true }) { MenuDots() }
                Menu(
                    expanded = menu, onDismissRequest = { menu = false },
                    items = listOf(
                        menuItem("search", if (searching) "Close search" else "Search history", R.drawable.ic_menu_search),
                        menuItem("wipe", "Delete browsing data", R.drawable.ic_menu_trash)),
                    onItemClick = {
                        menu = false
                        if (it.value == "wipe") wipe = true else { searching = !searching; query = "" }
                    },
                    style = CouiMenuDefaults.style().copy(itemShape = CouiCapsuleShape)
                )
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            if (browser.panel == "settings") {
                // back to the page first, then act on it
                fun onPage(action: () -> Unit) { browser.panel = ""; action() }

                @Composable
                fun Rows(title: String, rows: List<Pair<String, () -> Unit>>) = Group(title = title) {
                    rows.forEachIndexed { i, (name, tap) ->
                        if (i > 0) Divider()
                        Item(onClick = tap) { Label(name) }
                    }
                }

                // a private window keeps no searches and has no bottom bar
                if (!browser.incognito) Group(title = "Search") {
                    val ui = remember { context.getSharedPreferences("ui", Context.MODE_PRIVATE) }
                    var noRecent by remember { mutableStateOf(browser.recentOff()) }
                    Item(summary = { Label("Address bar under the web page", size = 13, color = faint) },
                        trailing = { Switch(checked = atBottom, onCheckedChange = moveBar) }
                    ) { Label("Bottom search bar") }
                    Divider()
                    Item(summary = { Label("New searches are not saved or shown", size = 13, color = faint) },
                        trailing = {
                            Switch(checked = noRecent, onCheckedChange = {
                                noRecent = it
                                ui.edit().putBoolean("no_recent", it).apply()
                            })
                        }
                    ) { Label("Pause recent searches") }
                }
                Rows("This page", listOfNotNull<Pair<String, () -> Unit>>(
                    if (browser.page.web.canGoForward()) "Forward" to { onPage { browser.forward() } } else null,
                    "Find in page" to { onPage { browser.openFind() } },
                    "Share page" to {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND)
                            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, browser.page.address), null))
                    },
                    "Save page" to { onPage { browser.savePage() } },
                    "Print" to { onPage { browser.printPage() } },
                    if (browser.page.found.isNotEmpty()) "Downloads on this page" to { onPage { browser.open = true } } else null,
                    "Console" to { browser.panel = "console" }))
                if (!browser.incognito) Rows("Library", listOf("Bookmarks" to { browser.panel = "bookmarks" }))
                Group(title = "Privacy") {
                    listOf(Triple("ads", "Ad blocker", browser.blockAds), Triple("popups", "Pop-up blocker", browser.popups),
                        Triple("js", "JavaScript", browser.scripts)
                    ).forEach { (key, name, on) ->
                        Item(trailing = { Switch(checked = on, onCheckedChange = { browser.toggle(key) }) }) { Label(name) }
                        Divider()
                    }
                    Item(trailing = { Switch(checked = !browser.siteAllowed(), onCheckedChange = { browser.toggleSite() }) }) {
                        Label("Block ads on this site")
                    }
                }
                Rows("More", listOfNotNull<Pair<String, () -> Unit>>(
                    if (browser.incognito) null else "Filters" to { browser.panel = "filters" },
                    "Delete browsing data" to { wipe = true }))
            } else if (browser.panel == "filters") {
                Group {
                    Item(onClick = {
                        Toast.makeText(context, "Updating filters", Toast.LENGTH_SHORT).show()
                        AdBlock.refresh(true)
                    }) { Label("Update all filters now", color = accent) }
                }
                Group {
                    AdBlock.PRESETS.forEachIndexed { i, p ->
                        val active = remember(version) { AdBlock.isOn(p) }
                        if (i > 0) Divider()
                        val about = when (p.name) {
                            "Ads and trackers" -> "Blocks ads and tracking"
                            "Cookie notices" -> "Hides cookie popups"
                            "App promos" -> "Hides \"open in app\" banners"
                            else -> null
                        }
                        Item(summary = about?.let { text -> { Label(text, size = 13, color = faint) } }, trailing = {
                            Switch(checked = active, onCheckedChange = { AdBlock.toggle(p); version++ })
                        }) { Label(p.name) }
                    }
                }
            } else if (browser.panel == "permissions") {
                val all = remember(browser.permissionChange) { browser.permissions() }
                if (all.isEmpty()) Label("No saved permissions", Modifier.padding(32.dp), color = faint)
                else Group {
                    all.forEachIndexed { i, (key, origin, what, allowed) ->
                        if (i > 0) Divider()
                        Item(
                            onClick = { browser.setPermission(key as String, !(allowed as Boolean)) },
                            summary = { Label("$what: " + if (allowed as Boolean) "Allowed" else "Blocked", size = 13, color = faint) },
                            trailing = {
                                Label("✕", Modifier.clickable { browser.setPermission(key as String, null) }
                                    .semantics { contentDescription = "Forget permission" }.padding(10.dp), color = faint)
                            }
                        ) { Label(origin as String) }
                    }
                }
            } else if (browser.panel == "console") {
                val lines = browser.page.console
                if (lines.isEmpty()) Label("No messages", Modifier.padding(32.dp), color = faint)
                else {
                    Group {
                        Item(onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("console", lines.joinToString("\n")))
                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                        }) { Label("Copy all", color = accent) }
                    }
                    Group { lines.forEach { Label(it, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), size = 12, lines = 8) } }
                }
            } else if (browser.panel == "bookmarks") {
                PanelSearch(query, { query = it }, "Search bookmarks")
                val found = browser.marks.filter { "${it.title} ${it.url}".contains(query, ignoreCase = true) }
                if (found.isEmpty()) Column(Modifier.fillMaxWidth().padding(top = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(if (query.isEmpty()) "No bookmarks" else "No matches", size = 18, color = faint)
                    if (query.isEmpty()) Label("Saved pages show up here", Modifier.padding(top = 6.dp), size = 13, color = faint)
                }
                else Group {
                    found.forEachIndexed { i, mark ->
                        if (i > 0) Divider()
                        Item(
                            onClick = { browser.panel = ""; browser.go(mark.url) },
                            summary = { Label(Uri.parse(mark.url).host.orEmpty(), size = 13, color = faint) },
                            trailing = {
                                Row {
                                    Label("Edit", Modifier.clickable { browser.editing = mark }.padding(10.dp), size = 14, color = accent)
                                    Label("✕", Modifier.clickable { browser.removeMark(mark) }
                                        .semantics { contentDescription = "Remove bookmark" }.padding(10.dp), color = faint)
                                }
                            }
                        ) { Label(mark.title) }
                    }
                }
            } else {
                val shown = browser.history.filter { "${it.title} ${it.url}".contains(query, ignoreCase = true) }
                    .distinctBy { it.key }
                if (searching) PanelSearch(query, { query = it }, "Search history")
                if (shown.isEmpty()) Label("No history", Modifier.padding(32.dp), color = faint)
                val today = LocalDate.now()
                shown.groupBy { it.day }.forEach { (day, visits) ->
                    val name = when (day) {
                        null -> "Earlier"
                        today -> "Today"
                        today.minusDays(1) -> "Yesterday"
                        else -> day.format(DateTimeFormatter.ofPattern("d MMMM yyyy"))
                    }
                    Group(title = name) {
                        visits.forEachIndexed { i, visit ->
                            if (i > 0) Divider()
                            val host = Uri.parse(visit.url).host ?: visit.url
                            val icon = browser.iconOf(host)
                            Item(
                                onClick = { browser.panel = ""; browser.go(visit.url) },
                                icon = {
                                    Box(Modifier.size(36.dp).clip(CircleShape)
                                        .background(CouiTheme.contentColor.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center) {
                                        if (icon != null) Image(icon, null, Modifier.size(22.dp))
                                        else Label(host.removePrefix("www.").take(1).uppercase(), size = 15)
                                    }
                                },
                                iconSize = 36.dp,
                                summary = { Label(host, size = 13, color = faint) },
                                trailing = {
                                    Label("✕", Modifier.padding(start = 8.dp).clip(CircleShape)
                                        .clickable { browser.forget(visit) }.padding(10.dp), color = faint)
                                }
                            ) { Label(visit.title.takeUnless { it.isEmpty() || it.startsWith("http") } ?: host) }
                        }
                    }
                }
            }
        }
    }
}
