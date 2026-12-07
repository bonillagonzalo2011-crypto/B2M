package com.fakelag.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import java.util.Locale

class BubbleService : Service() {

    private var wm: WindowManager? = null
    private var bola: FrameLayout? = null
    private var texto: TextView? = null
    private val h = Handler(Looper.getMainLooper())
    private var fin = 0L
    private var contando = false

    private val tick = object : Runnable {
        override fun run() {
            val resto = Math.max(0L, fin - System.currentTimeMillis())
            texto?.text = String.format(Locale.US, "%.1f", resto.toFloat() * 3f / 4000f)
            if (resto <= 0L) {
                parar()
            } else {
                h.postDelayed(this, 50)
            }
        }
    }

    private fun parar() {
        contando = false
        h.removeCallbacks(tick)
        texto?.text = ""
    }

    private fun alternarCuenta() {
        if (contando) {
            parar()
            return
        }
        contando = true
        fin = System.currentTimeMillis() + 4000L
        texto?.text = "3.0"
        h.postDelayed(tick, 50)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        iniciarNotificacion()
        if (bola == null) {
            crearBola()
        }
        return START_STICKY
    }

    private fun iniciarNotificacion() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canal = "bola"
        nm.createNotificationChannel(
            NotificationChannel(canal, "Bola flotante", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, canal)
            .setContentTitle("FAKE LAG")
            .setContentText("Bola flotante activa")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, n)
    }

    private fun crearBola() {
        val wmgr = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm = wmgr
        val d = resources.displayMetrics.density
        val tam = (60 * d).toInt()
        val maxX = resources.displayMetrics.widthPixels - tam
        val maxY = resources.displayMetrics.heightPixels - tam

        val cont = FrameLayout(this)
        val fondo = GradientDrawable()
        fondo.setShape(GradientDrawable.OVAL)
        fondo.setColor(Color.BLACK)
        cont.background = fondo
        cont.clipToOutline = true
        cont.outlineProvider = ViewOutlineProvider.BACKGROUND

        val img = ImageView(this)
        img.setImageResource(R.mipmap.ic_launcher)
        img.scaleType = ImageView.ScaleType.CENTER_CROP
        cont.addView(
            img,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val t = TextView(this)
        t.gravity = Gravity.CENTER
        t.setTextColor(Color.BLACK)
        t.setShadowLayer(3f, 0f, 0f, Color.WHITE)
        t.textSize = 14f
        t.typeface = Typeface.DEFAULT_BOLD
        cont.addView(
            t,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        texto = t

        val p = WindowManager.LayoutParams(
            tam,
            tam,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = (20 * d).toInt()
        p.y = (120 * d).toInt()

        var ix = 0
        var iy = 0
        var tx = 0f
        var ty = 0f
        var movido = false

        cont.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    ix = p.x
                    iy = p.y
                    tx = e.rawX
                    ty = e.rawY
                    movido = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - tx
                    val dy = e.rawY - ty
                    if (Math.abs(dx) + Math.abs(dy) > 8 * d) {
                        movido = true
                    }
                    p.x = (ix + dx.toInt()).coerceIn(0, maxX)
                    p.y = (iy + dy.toInt()).coerceIn(0, maxY)
                    wmgr.updateViewLayout(cont, p)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!movido) {
                        alternarCuenta()
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wmgr.addView(cont, p)
            bola = cont
        } catch (e: Exception) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        parar()
        val b = bola
        if (b != null) {
            try {
                wm?.removeView(b)
            } catch (e: Exception) {
            }
        }
        bola = null
        super.onDestroy()
    }
}
