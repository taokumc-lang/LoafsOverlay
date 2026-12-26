package com.loafs.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class LoafsOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var bubbleView: View? = null
    private var menuView: View? = null
    private val activeMods = mutableSetOf<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotif()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Settings.canDrawOverlays(this)) {
            showBubble()
        }
    }

    private fun startForegroundNotif() {
        val chId = "loafs_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Loafs Overlay", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, chId)
                .setContentTitle("Loafs Launcher")
                .setContentText("Overlay aktif")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Loafs Launcher")
                .setContentText("Overlay aktif")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }
        startForeground(101, notif)
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

    private fun showBubble() {
        val bubble = TextView(this).apply {
            text = "LOAFS"
            setTextColor(Color.BLACK)
            textSize = 11f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(3, Color.BLACK)
            }
        }

        val params = WindowManager.LayoutParams(
            130, 130,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 260
        }

        var downX = 0f
        var downY = 0f
        var initX = 0
        var initY = 0
        var moved = false

        bubble.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    initX = params.x
                    initY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downX).toInt()
                    val dy = (ev.rawY - downY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true
                    params.x = initX + dx
                    params.y = initY + dy
                    wm.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleMenu()
                    true
                }
                else -> false
            }
        }

        bubbleView = bubble
        wm.addView(bubble, params)
    }

    private fun toggleMenu() {
        if (menuView != null) {
            wm.removeView(menuView)
            menuView = null
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60A0A0A"))
                cornerRadius = 28f
                setStroke(2, Color.WHITE)
            }
        }

        val header = TextView(this).apply {
            text = "LOAFS MOD MENU (B&W)"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        root.addView(header)

        val mods = listOf(
            "no_particles" to "FPS: Partikül Silici",
            "low_weather" to "FPS: Hava Durumu Azalt",
            "entity_cull" to "FPS: Entity Gizle",
            "hitbox_view" to "Combat: Hitbox Göster",
            "crosshair_ind" to "Combat: Crosshair Indicator",
            "reach_cps" to "Combat: Reach & CPS"
        )

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 420)
        }
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        for ((id, label) in mods) {
            val on = activeMods.contains(id)
            val btn = Button(this).apply {
                text = "$label : ${if (on) "ON" else "OFF"}"
                setBackgroundColor(if (on) Color.WHITE else Color.parseColor("#181818"))
                setTextColor(if (on) Color.BLACK else Color.WHITE)
                textSize = 12f
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
                layoutParams = lp
                setOnClickListener {
                    if (activeMods.contains(id)) activeMods.remove(id) else activeMods.add(id)
                    wm.removeView(menuView)
                    menuView = null
                    toggleMenu()
                }
            }
            listBox.addView(btn)
        }
        scroll.addView(listBox)
        root.addView(scroll)

        val launchMc = Button(this).apply {
            text = "MINECRAFT'I AÇ"
            setBackgroundColor(Color.WHITE)
            setTextColor(Color.BLACK)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            layoutParams = lp
            setOnClickListener {
                val launchIntent = packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("minecraft://"))
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                wm.removeView(menuView)
                menuView = null
            }
        }
        root.addView(launchMc)

        val mParams = WindowManager.LayoutParams(
            620,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        menuView = root
        wm.addView(root, mParams)
    }

    override fun onDestroy() {
        if (bubbleView != null) wm.removeView(bubbleView)
        if (menuView != null) wm.removeView(menuView)
        super.onDestroy()
    }
}
