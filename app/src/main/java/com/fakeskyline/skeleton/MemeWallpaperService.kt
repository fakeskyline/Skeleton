package com.fakeskyline.skeleton

import android.media.MediaPlayer
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.io.File

class MemeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = MemeEngine()

    private inner class MemeEngine : Engine() {
        private var player: MediaPlayer? = null
        private var visible = false
        private var surfaceReady = false
        private var currentHolder: SurfaceHolder? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            currentHolder = holder
            surfaceReady = true
            startVideoIfReady()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            currentHolder = holder
            surfaceReady = true
            player?.setDisplay(holder)
            startVideoIfReady()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            currentHolder = null
            releasePlayer()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            if (isVisible) {
                startVideoIfReady()
                player?.let { media ->
                    if (media.isPlaying.not()) {
                        try { media.start() } catch (_: IllegalStateException) { }
                    }
                }
            } else {
                try { if (player?.isPlaying == true) player?.pause() } catch (_: IllegalStateException) { }
            }
        }

        override fun onDestroy() {
            visible = false
            releasePlayer()
            super.onDestroy()
        }

        private fun startVideoIfReady() {
            if (!visible || !surfaceReady || player != null) return
            val holder = currentHolder ?: return

            try {
                // Copy the asset to a real file. This works even when APK packaging compresses MP4 assets;
                // openFd() can fail for compressed assets and leave the wallpaper black.
                val videoFile = File(cacheDir, "skeleton-wallpaper.mp4")
                if (!videoFile.exists() || videoFile.length() == 0L) {
                    assets.open("dancing.mp4").use { input ->
                        videoFile.outputStream().use { output -> input.copyTo(output) }
                    }
                }

                val media = MediaPlayer()
                player = media
                media.setDataSource(videoFile.absolutePath)
                media.setDisplay(holder)
                media.isLooping = true
                media.setVolume(0f, 0f)
                media.setOnPreparedListener { prepared ->
                    if (visible && surfaceReady && player === prepared) {
                        try {
                            currentHolder?.let(prepared::setDisplay)
                            prepared.start()
                        } catch (_: IllegalStateException) { }
                    }
                }
                media.setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    true
                }
                media.prepareAsync()
            } catch (_: Exception) {
                releasePlayer()
            }
        }

        private fun releasePlayer() {
            val oldPlayer = player
            player = null
            oldPlayer?.let {
                try {
                    it.setOnPreparedListener(null)
                    it.setOnErrorListener(null)
                    it.setOnCompletionListener(null)
                    it.setOnVideoSizeChangedListener(null)
                    if (it.isPlaying) it.stop()
                } catch (_: Exception) { }
                try { it.reset() } catch (_: Exception) { }
                it.release()
            }
        }
    }
}
