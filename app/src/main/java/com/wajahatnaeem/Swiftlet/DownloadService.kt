package com.wajahatnaeem.Swiftlet

import android.media.MediaScannerConnection
import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONArray
import kotlin.concurrent.thread

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // the private window's process needs no downloader
        if (getProcessName().endsWith(":private")) return
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
    }
}

/** Blocking calls: use off the main thread. */
fun bridge(context: Context): PyObject {
    val module = Python.getInstance().getModule("bridge")
    val out = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Swiftlet")
    module.callAttr("init", context.filesDir.path, out.path, context.applicationInfo.nativeLibraryDir)
    return module
}

/** Keeps the download alive with the screen off. */
class DownloadService : Service() {
    private var worker: Thread? = null
    private val incoming = AtomicInteger()      // start requests not yet handed to Python
    @Volatile private var commands = 0
    private var lastStart = 0

    override fun onBind(intent: Intent?): IBinder? = null

    private fun note(text: String, percent: Int): Notification {
        val builder = Notification.Builder(this, "dl")
            .setSmallIcon(R.drawable.ic_stat_swiftlet)
            .setContentTitle("Swiftlet")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            // Android may otherwise hold the notification for 10 s, longer than short downloads take
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        if (Build.VERSION.SDK_INT >= 36) {
            // Android 16 Live Update: status bar chip and a pinned progress card
            builder.setStyle(Notification.ProgressStyle()
                .setProgress(percent.coerceAtLeast(0))
                .setProgressIndeterminate(percent < 0))
            builder.addExtras(Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
            if (percent >= 0) builder.setShortCriticalText("$percent%")
        } else {
            builder.setProgress(100, percent, percent < 0)
        }
        return builder.build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, note("Connecting", -1))
        lastStart = startId
        // one link, or every item of a playlist in order
        val links = intent?.getStringArrayListExtra("links") ?: listOfNotNull(intent?.getStringExtra("link"))
        if (intent != null && links.isNotEmpty()) {
            incoming.incrementAndGet()
            commands++
            thread {
                try {
                    intent.getStringExtra("agent")?.let { agent ->
                        bridge(this)
                        val direct = Python.getInstance().getModule("direct")
                        direct.callAttr("set_headers", links[0], intent.getStringExtra("cookie") ?: "",
                            intent.getStringExtra("referer") ?: "", agent)
                        intent.getStringExtra("name")?.let { direct.callAttr("set_name", links[0], it) }
                    }
                    for (link in links) bridge(this).callAttr(
                        "start", link, intent.getIntExtra("connections", 4), intent.getBooleanExtra("verify", true),
                        intent.getStringExtra("sha") ?: "", intent.getIntExtra("quality", 0),
                        intent.getIntExtra("split", 1), intent.getIntExtra("limit", 3)
                    )
                } finally {
                    incoming.decrementAndGet()
                }
            }
        }
        if (worker == null) watch(manager)
        return START_NOT_STICKY
    }

    /** One watcher for all downloads: progress notification, new files, and stopping when idle. */
    private fun watch(manager: NotificationManager) {
        worker = thread {
            val lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "swiftlet:dl")
            lock.acquire(6 * 60 * 60 * 1000L)
            var seen = commands
            var running = emptySet<String>()
            manager.createNotificationChannel(NotificationChannel("done", "Finished downloads", NotificationManager.IMPORTANCE_DEFAULT))
            try {
                val py = bridge(this)
                while (true) {
                    Thread.sleep(1000)
                    seen = commands
                    val starting = incoming.get() > 0
                    val s = JSONObject(py.callAttr("status").toString())
                    // Tell Android about new files so the gallery shows them
                    val done = JSONArray(py.callAttr("finished").toString())
                    if (done.length() > 0) MediaScannerConnection.scanFile(
                        applicationContext, Array(done.length()) { done.getString(it) }, null, null
                    )
                    // tell the person about each download that ended since the last look
                    val now = s.getJSONObject("jobs").keys().asSequence().toSet()
                    val waiting = s.getJSONArray("queued").let { q -> (0 until q.length()).map { q.getString(it) } }
                    val ended = running - now - waiting.toSet()
                    if (ended.isNotEmpty()) {
                        val history = JSONArray(py.callAttr("history").toString())
                        for (i in 0 until history.length()) {
                            val h = history.getJSONObject(i)
                            if (h.getString("link") !in ended) continue
                            val state = h.optString("status")
                            if (state == "paused" || state == "queued" || state == "downloading") continue
                            manager.notify(h.getString("link").hashCode(), Notification.Builder(this, "done")
                                .setSmallIcon(R.drawable.ic_stat_swiftlet)
                                .setContentTitle(if (state == "failed") "Download failed" else "Download complete")
                                .setContentText(h.optString("name"))
                                .setAutoCancel(true)
                                .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
                                .build())
                        }
                    }
                    running = now + waiting
                    if (!s.optBoolean("busy")) {
                        if (starting) continue
                        break
                    }
                    val jobs = s.getJSONObject("jobs")
                    var size = 0L
                    var got = 0L
                    var speed = 0.0
                    for (key in jobs.keys()) {
                        val job = jobs.getJSONObject(key)
                        speed += job.optDouble("speed", 0.0)
                        if (job.optLong("size") > 0) {
                            size += job.optLong("size")
                            got += job.optLong("received")
                        }
                    }
                    val queued = s.getJSONArray("queued").length()
                    val text = "${jobs.length()} downloading" + (if (queued > 0) " · $queued queued" else "") +
                        "  ${(speed / 1024).toInt()} KB/s"
                    manager.notify(1, note(text, if (size > 0) (got * 100 / size).toInt() else -1))
                }
            } finally {
                if (lock.isHeld) lock.release()
                Handler(mainLooper).post {
                    worker = null
                    // A download may have been added while the watcher was ending
                    if (commands != seen) watch(manager) else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf(lastStart)
                    }
                }
            }
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        thread { bridge(this).callAttr("pause") }
        stopSelf()
    }
}
