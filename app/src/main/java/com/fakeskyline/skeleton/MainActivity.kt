package com.fakeskyline.skeleton

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.VideoView
import java.io.File

class MainActivity : Activity() {
    private lateinit var videoView: VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        hideSystemUi()

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        videoView = VideoView(this)
        root.addView(videoView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val wallpaperButton = TextView(this).apply {
            text = "УСТАНОВИТЬ НА ОБОИ"
            textSize = 13f
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.WHITE)
            setPadding(dp(22), dp(15), dp(22), dp(15))
            setOnClickListener { openWallpaperPicker() }
            elevation = dp(8).toFloat()
        }
        val buttonParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = dp(34)
        }
        root.addView(wallpaperButton, buttonParams)
        setContentView(root)

        val clip = copyClipToCache()
        if (clip != null) {
            videoView.setVideoURI(Uri.fromFile(clip))
            videoView.setOnPreparedListener { player ->
                player.isLooping = true
                player.setVolume(1f, 1f)
                videoView.start()
            }
            videoView.setOnErrorListener { _, _, _ ->
                showAssetHint(root)
                true
            }
        } else {
            showAssetHint(root)
        }
    }

    private fun copyClipToCache(): File? = try {
        val output = File(cacheDir, "dancing.mp4")
        if (!output.exists() || output.length() == 0L) {
            assets.open("dancing.mp4").use { input ->
                output.outputStream().use { input.copyTo(it) }
            }
        }
        output
    } catch (_: Exception) {
        null
    }

    private fun showAssetHint(root: FrameLayout) {
        val hint = TextView(this).apply {
            text = "Добавь dancing.mp4 в app/src/main/assets/"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
    }

    private fun openWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, MemeWallpaperService::class.java)
            )
        }
        startActivity(intent)
    }

    private fun hideSystemUi() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
