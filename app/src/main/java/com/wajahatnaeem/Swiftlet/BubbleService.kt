package com.wajahatnaeem.Swiftlet

import android.app.*
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.animation.*
import android.widget.*
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

/** Floating icon that checks a shared link, then shows its qualities over the current app. */
class BubbleService : Service() {
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val main = Handler(Looper.getMainLooper())
    private var shown: View? = null
    private var request = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("bubble", "Floating icon", NotificationManager.IMPORTANCE_LOW))
        startForeground(7, Notification.Builder(this, "bubble").setContentTitle("Swiftlet is checking a link")
            .setSmallIcon(R.mipmap.ic_launcher).build())
        val link = intent?.getStringExtra("link") ?: return stop()
        val mine = ++request
        var video: JSONObject? = null
        var failed = false
        // A thin ring with a turning arc around a round icon
        val spinner = object : View(this) {
            val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = dp(3).toFloat(); strokeCap = Paint.Cap.ROUND
            }
            override fun onDraw(canvas: Canvas) {
                val edge = dp(3).toFloat()
                pen.color = 0x55FFFFFF
                canvas.drawOval(edge, edge, width - edge, height - edge, pen)
                pen.color = -1
                canvas.drawArc(edge, edge, width - edge, height - edge, -90f, 100f, false, pen)
            }
        }
        spinner.startAnimation(RotateAnimation(0f, 360f, Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f).apply {
            duration = 900; repeatCount = Animation.INFINITE; interpolator = LinearInterpolator()
        })
        val icon = FrameLayout(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(-1) }
            clipToOutline = true
            for (layer in listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground))
                addView(ImageView(context).apply { setImageResource(layer); scaleX = 1.45f; scaleY = 1.45f },
                    FrameLayout.LayoutParams(-1, -1))
        }
        val bubble = FrameLayout(this).apply {
            addView(spinner, FrameLayout.LayoutParams(dp(68), dp(68)))
            addView(icon, FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER))
            setOnClickListener {
                val v = video
                if (v != null) sheet(link, v)
                else if (failed) {   // the app shows the full error
                    startActivity(Intent(context, MainActivity::class.java).putExtra(Intent.EXTRA_TEXT, link)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    stop()
                }
            }
        }
        show(bubble, WindowManager.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.TOP, dp(140))
        thread {
            val result = runCatching { JSONObject(bridge(this).callAttr("qualities", link).toString()) }
            main.post {
                if (mine != request) return@post
                video = result.getOrNull()
                failed = video == null
                spinner.visibility = View.GONE; video?.let { sheet(link, it) }
                if (failed) Toast.makeText(this, "Could not check the link. Tap the icon.", Toast.LENGTH_LONG).show()
            }
        }
        return START_NOT_STICKY
    }

    private fun sheet(link: String, video: JSONObject) {
        // Allowed from the background because the overlay is still on screen
        startActivity(Intent(this, SheetActivity::class.java)
            .putExtra(Intent.EXTRA_TEXT, link).putExtra("video", video.toString())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        main.postDelayed({ stop() }, 500)
    }

    private fun show(view: View, width: Int, gravity: Int, y: Int) {
        remove()
        val params = WindowManager.LayoutParams(width, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        params.gravity = gravity
        params.y = y
        if (width != -1) params.x = dp(8)
        windows.addView(view, params)
        shown = view
    }

    private fun remove() { shown?.let { windows.removeView(it) }; shown = null }
    private fun stop(): Int { request++; remove(); stopSelf(); return START_NOT_STICKY }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    override fun onDestroy() { remove(); super.onDestroy() }
}
