package com.fakeskyline.skeleton

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import java.io.File

class MainActivity : Activity(), TextureView.SurfaceTextureListener {
    private lateinit var videoView: TextureView
    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var clipFile: File? = null
    private var wallpaperPromptStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        hideSystemUi()

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        videoView = TextureView(this).apply {
            surfaceTextureListener = this@MainActivity
        }
        root.addView(videoView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)

        clipFile = copyClipToCache()
        if (clipFile == null) showAssetHint(root)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        startVideo(surface)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        applyFullScreenStretch(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private fun startVideo(texture: SurfaceTexture) {
        val file = clipFile ?: return
        try {
            val surface = Surface(texture)
            videoSurface = surface
            val player = MediaPlayer()
            mediaPlayer = player
            player.setDataSource(file.absolutePath)
            player.setSurface(surface)
            player.isLooping = true
            player.setVolume(1f, 1f)
            player.setOnVideoSizeChangedListener { _, videoWidth, videoHeight ->
                if (videoWidth > 0 && videoHeight > 0) {
                    applyFullScreenStretch(videoView.width, videoView.height)
                }
            }
            player.setOnPreparedListener {
                applyFullScreenStretch(videoView.width, videoView.height)
                it.start()
            }
            player.setOnErrorListener { _, _, _ ->
                releasePlayer()
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            releasePlayer()
        }
    }

    // Non-uniform scaling deliberately fills the entire display without letterboxing.
    private fun applyFullScreenStretch(width: Int, height: Int) {
        val player = mediaPlayer ?: return
        val videoWidth = player.videoWidth
        val videoHeight = player.videoHeight
        if (width <= 0 || height <= 0 || videoWidth <= 0 || videoHeight <= 0) return

        val matrix = Matrix().apply {
            setScale(
                width.toFloat() / videoWidth,
                height.toFloat() / videoHeight,
                width / 2f,
                height / 2f
            )
        }
        videoView.setTransform(matrix)
    }

    private fun releasePlayer() {
        mediaPlayer?.let {
            try {
                it.setOnPreparedListener(null)
                it.setOnVideoSizeChangedListener(null)
                it.setOnErrorListener(null)
                it.stop()
            } catch (_: Exception) {
            }
            it.release()
        }
        mediaPlayer = null
        videoSurface?.release()
        videoSurface = null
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
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.CENTER
        ))
    }

    override fun onResume() {
        super.onResume()
        if (!wallpaperPromptStarted) {
            wallpaperPromptStarted = true
            val expected = ComponentName(this, MemeWallpaperService::class.java)
            val alreadyApplied = WallpaperManager.getInstance(this).wallpaperInfo?.component == expected
            if (!alreadyApplied) {
                window.decorView.post {
                    if (!isFinishing) openWallpaperPicker()
                }
            }
        }
    }

    private fun openWallpaperPicker() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, MemeWallpaperService::class.java)
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Keep the looping video usable if the device has no live-wallpaper picker.
        }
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
