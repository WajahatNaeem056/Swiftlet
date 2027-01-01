package com.wajahatnaeem.Swiftlet

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import android.webkit.WebView

/** Keeps sound going after the floating window is closed, with controls in the notification. */
class PlaybackService : Service() {
    companion object {
        /** Set by the browser: true plays, false pauses. */
        var control: ((Boolean) -> Unit)? = null

        fun start(context: Context, title: String) {
            context.startForegroundService(Intent(context, PlaybackService::class.java).putExtra("title", title))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PlaybackService::class.java))
        }
    }

    private var session: MediaSession? = null
    private var title = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        session = MediaSession(this, "playback").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = set(true)
                override fun onPause() = set(false)
                override fun onStop() = end()
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "play" -> set(true)
            "pause" -> set(false)
            "stop" -> end()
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
        media.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).build())
        media.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP)
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
            .build())
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("play", "Playing video", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, packageManager.getLaunchIntentForPackage(packageName)!!,
            PendingIntent.FLAG_IMMUTABLE)
        startForeground(8, Notification.Builder(this, "play")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentIntent(open)
            .addAction(if (playing) button("pause", "Pause", android.R.drawable.ic_media_pause)
                else button("play", "Play", android.R.drawable.ic_media_play))
            .addAction(button("stop", "Stop", android.R.drawable.ic_menu_close_clear_cancel))
            .setStyle(Notification.MediaStyle().setMediaSession(media.sessionToken).setShowActionsInCompactView(0, 1))
            .build())
    }

    override fun onDestroy() {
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
