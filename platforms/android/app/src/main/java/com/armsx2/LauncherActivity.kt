package com.armsx2

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class LauncherActivity : Activity() {
    private lateinit var status: TextView
    private val gameDir = File("/sdcard/CaptainTsubasa")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val bg = File(gameDir, "bg.jpg")
            if (bg.exists()) background = BitmapDrawable(resources, BitmapFactory.decodeFile(bg.path))
            else setBackgroundColor(Color.rgb(10, 18, 32))
            setPadding(64, 64, 64, 64)
        }
        val title = TextView(this).apply {
            text = "CAPTAIN TSUBASA"
            textSize = 34f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(170, 200, 230))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 48)
        }
        val play = Button(this).apply {
            text = "PLAY"
            textSize = 26f
            setPadding(120, 36, 120, 36)
            setOnClickListener { play() }
        }
        root.addView(title)
        root.addView(status)
        root.addView(play)
        setContentView(root)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refresh()
    }

    private fun findGame(): File? =
        gameDir.listFiles()?.firstOrNull {
            it.isFile && it.extension.lowercase() in listOf("iso", "chd", "cso", "bin")
                && it.length() > 50_000_000
        }

    private fun findBios(): File? =
        gameDir.listFiles()?.firstOrNull {
            it.isFile && it.name.lowercase().contains("bios") && it.extension.lowercase() == "bin"
        } ?: File(gameDir, "bios.bin").takeIf { it.isFile }

    private fun refresh() {
        status.text = when {
            Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager() ->
                "Tekan PLAY, izinkan akses semua file dulu"
            findGame() == null ->
                "Game tidak ketemu. Taruh file .iso di folder CaptainTsubasa"
            findBios() == null ->
                "BIOS tidak ketemu. Taruh bios.bin di folder CaptainTsubasa"
            else -> "Siap main: " + findGame()!!.name
        }
    }

    private fun play() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        val game = findGame() ?: run { refresh(); return }
        val biosSrc = findBios() ?: run { refresh(); return }
        val biosDir = File(getExternalFilesDir(null) ?: dataDir, "bios").apply { mkdirs() }
        val biosDst = File(biosDir, biosSrc.name)
        if (!biosDst.exists() || biosDst.length() != biosSrc.length()) {
            biosSrc.copyTo(biosDst, overwrite = true)
        }
        getSharedPreferences("ARMSX2", MODE_PRIVATE).edit()
            .putString("bios", biosDst.absolutePath)
            .putBoolean("setupComplete", true)
            .putBoolean("ui.bootLogo", false)
            .apply()
        startActivity(
            Intent(this, Main::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.fromFile(game)
            }
        )
    }
}
