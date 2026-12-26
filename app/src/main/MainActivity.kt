package com.loafs.launcher

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.graphics.Color
import android.view.Gravity
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(48, 48, 48, 48)
        }

        val btnStart = Button(this).apply {
            text = "LOAFS OVERLAY & MINECRAFT"
            setBackgroundColor(Color.WHITE)
            setTextColor(Color.BLACK)
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    val svc = Intent(this@MainActivity, LoafsOverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(svc)
                    } else {
                        startService(svc)
                    }
                    val mc = packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("minecraft://"))
                    mc.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(mc)
                }
            }
        }

        layout.addView(btnStart)
        setContentView(layout)
    }
}
