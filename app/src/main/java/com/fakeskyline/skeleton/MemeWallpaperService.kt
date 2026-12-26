package com.fakeskyline.skeleton

import android.service.wallpaper.WallpaperService
import android.media.MediaPlayer
import android.view.SurfaceHolder

class MemeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = MemeEngine()

    private inner class MemeEngine : Engine(), SurfaceHolder.Callback {
        private var player: MediaPlayer? = null
        private var visible = false
        private var surfaceReady = false

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            surfaceHolder.addCallback(this)
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            startVideo(holder)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            player?.setDisplay(holder)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            releasePlayer()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            if (isVisible && surfaceReady) {
                if (player == null) startVideo(surfaceHolder) else player?.start()
            } else {
                player?.pause()
            }
        }

        override fun onDestroy() {
            surfaceHolder.removeCallback(this)
            releasePlayer()
            super.onDestroy()
        }

        private fun startVideo(holder: SurfaceHolder) {
            if (!visible || player != null) return
            try {
                val descriptor = assets.openFd("dancing.mp4")
                val media = MediaPlayer()
                media.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                descriptor.close()
                media.setDisplay(holder)
                media.isLooping = true
                media.setVolume(0f, 0f)
                media.setOnPreparedListener {
                    if (visible) it.start()
                }
                media.setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    true
                }
                player = media
                media.prepareAsync()
            } catch (_: Exception) {
                releasePlayer()
            }
        }

        private fun releasePlayer() {
            player?.let {
                try {
                    it.setOnPreparedListener(null)
                    it.setOnErrorListener(null)
                    it.stop()
                } catch (_: Exception) {
                }
                it.release()
            }
            player = null
        }
    }
}
