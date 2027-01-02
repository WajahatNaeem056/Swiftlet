package com.wajahatnaeem.Swiftlet

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.webkit.WebView
import java.net.URL
import kotlin.concurrent.thread

/** Keeps sound going after the floating window is closed, with controls in the notification. */
class PlaybackService : Service() {
    companion object {
        /** Set by the browser: true plays, false pauses. */
        var control: ((Boolean) -> Unit)? = null

        /** Set by the browser: moves the video to a position in milliseconds. */
        var seek: ((Long) -> Unit)? = null

        /** Set by the browser: true goes to the next video, false to the previous one. */
        var skip: ((Boolean) -> Unit)? = null

        private var running: PlaybackService? = null

        /** What the page says is playing, for the media card. */
        fun update(info: Info) {
            running?.apply(info)
        }

        fun start(context: Context, title: String) {
            context.startForegroundService(Intent(context, PlaybackService::class.java).putExtra("title", title))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PlaybackService::class.java))
        }
    }

    private var session: MediaSession? = null
    private var title = ""
    private var artist = ""
    private var duration = 0L
    private var position = PlaybackState.PLAYBACK_POSITION_UNKNOWN
    private var playing = true
    private var skips = false
    private var artUrl = ""
    private var art: Bitmap? = null

    class Info(val title: String, val artist: String, val art: String, val position: Long,
               val duration: Long, val playing: Boolean, val skips: Boolean)

    private fun apply(info: Info) {
        val changed = info.title != title || info.artist != artist || info.duration != duration ||
            info.playing != playing || info.skips != skips
        skips = info.skips
        title = info.title
        artist = info.artist
        duration = info.duration
        position = info.position
        playing = info.playing
        if (info.art != artUrl) load(info.art)
        if (changed) show(playing) else state()
    }

    private fun load(url: String) {
        artUrl = url
        art = null
        if (!url.startsWith("https://")) return
        thread {
            val picture = runCatching {
                val link = URL(url).openConnection()
                link.connectTimeout = 10000
                link.readTimeout = 10000
                link.getInputStream().use { BitmapFactory.decodeStream(it) }
            }.getOrNull() ?: return@thread
            Handler(Looper.getMainLooper()).post {
                if (running === this && url == artUrl) {
                    art = picture
                    show(playing)
                }
            }
        }
    }

    private fun state() {
        session?.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or
                PlaybackState.ACTION_SEEK_TO or
                (if (skips) PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT else 0L))
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, position, 1f)
            .build())
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = this
        session = MediaSession(this, "playback").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = set(true)
                override fun onPause() = set(false)
                override fun onStop() = end()
                override fun onSkipToNext() { skip?.invoke(true) }
                override fun onSkipToPrevious() { skip?.invoke(false) }
                override fun onSeekTo(pos: Long) {
                    seek?.invoke(pos)
                    position = pos
                    state()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "play" -> set(true)
            "pause" -> set(false)
            "next" -> skip?.invoke(true)
            "previous" -> skip?.invoke(false)
            else -> {
                title = intent?.getStringExtra("title").orEmpty()
                show(true)
            }
        }
        return START_NOT_STICKY
    }

    private fun set(playing: Boolean) {
        control?.invoke(playing)
        show(playing)
    }

    private fun end() {
        control?.invoke(false)
        stopSelf()
    }

    private fun button(action: String, label: String, icon: Int) = Notification.Action.Builder(
        Icon.createWithResource(this, icon), label,
        PendingIntent.getService(this, action.hashCode(), Intent(this, PlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE)
    ).build()

    private fun show(playing: Boolean) {
        val media = session ?: return
        this.playing = playing
        val about = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
        if (duration > 0) about.putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
        art?.let { about.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) }
        media.setMetadata(about.build())
        state()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("play", "Playing video", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, packageManager.getLaunchIntentForPackage(packageName)!!,
            PendingIntent.FLAG_IMMUTABLE)
        val card = Notification.Builder(this, "play")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(artist)
            .setLargeIcon(art)
            .setContentIntent(open)
        if (skips) card.addAction(button("previous", "Previous", android.R.drawable.ic_media_previous))
        card.addAction(if (playing) button("pause", "Pause", android.R.drawable.ic_media_pause)
            else button("play", "Play", android.R.drawable.ic_media_play))
        if (skips) card.addAction(button("next", "Next", android.R.drawable.ic_media_next))
        val style = Notification.MediaStyle().setMediaSession(media.sessionToken)
        if (skips) style.setShowActionsInCompactView(0, 1, 2) else style.setShowActionsInCompactView(0)
        startForeground(8, card.setStyle(style).build())
    }

    override fun onDestroy() {
        running = null
        session?.release()
        session = null
        super.onDestroy()
    }
}

/** A page is told it is hidden when the app leaves the screen, and many stop their video then. */
class PlayerWebView(context: Context) : WebView(context) {
    var stayVisible = false

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(if (stayVisible) VISIBLE else visibility)
    }
}
