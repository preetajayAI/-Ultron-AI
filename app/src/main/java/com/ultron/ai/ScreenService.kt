package com.ultron.ai

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.*
import android.widget.Toast
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/** स्क्रीन शेयर: हर ऐप के ऊपर लाल रिंग। दबाओ, बोलो, अल्ट्रॉन स्क्रीन देखकर जवाब देगा। */
class ScreenService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var orb: OrbView? = null
    private lateinit var voice: Voice
    private val main = Handler(Looper.getMainLooper())
    private var busy = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == "stop") { stopSelf(); return START_NOT_STICKY }
        if (projection != null) return START_NOT_STICKY

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("s", "Screen share", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1,
            Intent(this, ScreenService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this, "s")
            .setSmallIcon(R.drawable.logo)
            .setContentTitle("ULTRON स्क्रीन देख सकता है")
            .setContentText("बंद करने के लिए दबाएं")
            .setContentIntent(stop)
            .build()
        startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
            if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0)

        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<Intent>("data")!!
        projection = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(intent.getIntExtra("code", 0), data)
        projection!!.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, main)

        val m = resources.displayMetrics
        val w = m.widthPixels / 2
        val h = m.heightPixels / 2
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        display = projection!!.createVirtualDisplay("ultron", w, h, m.densityDpi / 2,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, null, null, main)

        voice = Voice(this) { on -> main.post { orb?.energy = if (on) 1f else 0f } }
        showOrb()
        return START_NOT_STICKY
    }

    private fun showOrb() {
        val size = (120 * resources.displayMetrics.density).toInt()
        val wm = getSystemService(WindowManager::class.java)
        val lp = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = (resources.displayMetrics.widthPixels - size) / 2
        lp.y = resources.displayMetrics.heightPixels - size * 2
        val v = OrbView(this)
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX - sx) > 20 || abs(e.rawY - sy) > 20) moved = true
                    if (moved) {
                        lp.x = ox + (e.rawX - sx).toInt()
                        lp.y = oy + (e.rawY - sy).toInt()
                        wm.updateViewLayout(v, lp)
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) onTap()
            }
            true
        }
        orb = v
        wm.addView(v, lp)
    }

    private fun onTap() {
        if (busy) return
        voice.listen { said ->
            busy = true
            orb?.visibility = View.INVISIBLE   // फोटो में रिंग न आए
            capture { jpeg ->
                orb?.visibility = View.VISIBLE
                orb?.energy = 1f
                Thread {
                    val r = Brain.ask(this, said, jpeg)
                    main.post {
                        busy = false
                        if (projection == null) return@post
                        orb?.energy = 0f
                        voice.speak(r.say)
                        if (r.text != r.say) Toast.makeText(this, r.text.take(300), Toast.LENGTH_LONG).show()
                        Actions.run(this, r.action)
                    }
                }.start()
            }
        }
    }

    private fun capture(done: (ByteArray?) -> Unit) {
        val rd = reader ?: return done(null)
        rd.acquireLatestImage()?.close()
        main.postDelayed({
            display?.surface = rd.surface
            main.postDelayed({
                val jpeg = rd.acquireLatestImage()?.use { img ->
                    val plane = img.planes[0]
                    val full = Bitmap.createBitmap(plane.rowStride / plane.pixelStride,
                        img.height, Bitmap.Config.ARGB_8888)
                    full.copyPixelsFromBuffer(plane.buffer)
                    val out = ByteArrayOutputStream()
                    Bitmap.createBitmap(full, 0, 0, img.width, img.height)
                        .compress(Bitmap.CompressFormat.JPEG, 70, out)
                    out.toByteArray()
                }
                display?.surface = null
                done(jpeg)
            }, 400)
        }, 100)
    }

    override fun onDestroy() {
        orb?.let { getSystemService(WindowManager::class.java).removeView(it) }
        orb = null
        display?.release()
        reader?.close()
        val p = projection
        projection = null
        p?.stop()
        if (::voice.isInitialized) voice.close()
        super.onDestroy()
    }
}
