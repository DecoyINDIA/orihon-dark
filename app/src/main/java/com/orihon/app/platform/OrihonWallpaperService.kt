package com.orihon.app.platform

import android.app.KeyguardManager
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import com.orihon.core.CoreSchedule
import java.time.Duration
import java.time.ZonedDateTime

/** No frame loop, wake lock, sensor, network call, or drawing while hidden. */
class OrihonWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = PaperEngine()

    inner class PaperEngine : Engine() {
        private val renderThread = HandlerThread("Orihon wallpaper").apply { start() }
        private val handler = Handler(renderThread.looper)
        private var renderer: WallpaperRenderer? = null
        @Volatile private var surfaceReady = false
        @Volatile private var visible = false
        @Volatile private var destroyed = false
        @Volatile private var lockOnly = false
        private var receiverRegistered = false
        private val tick = Runnable { renderFrame() }
        private val changes = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { requestFrame() }
        }

        override fun onCreate(holder: SurfaceHolder) {
            super.onCreate(holder)
            setOffsetNotificationsEnabled(false)
            setTouchEventsEnabled(false)
            if (Build.VERSION.SDK_INT >= 34) lockOnly = wallpaperFlags == WallpaperManager.FLAG_LOCK
            val filter = IntentFilter().apply {
                addAction(ACTION_REFRESH)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
            }
            ContextCompat.registerReceiver(this@OrihonWallpaperService, changes, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(tick)
            if (isVisible) requestFrame()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            requestFrame()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceReady = true
            requestFrame()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) { requestFrame() }

        override fun onWallpaperFlagsChanged(which: Int) {
            lockOnly = which == WallpaperManager.FLAG_LOCK
            requestFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            handler.removeCallbacks(tick)
            super.onSurfaceDestroyed(holder)
        }

        private fun requestFrame() {
            handler.removeCallbacks(tick)
            if (!destroyed && visible && surfaceReady) handler.post(tick)
        }

        private fun renderFrame() {
            if (destroyed || !visible || !surfaceReady) return
            val now = ZonedDateTime.now()
            val keyguard = getSystemService(KeyguardManager::class.java)
            // OEM lock-clock hiding cannot be reliably queried. Paper-only is always the safe default.
            val role = when {
                isPreview -> WallpaperSurface.PREVIEW
                lockOnly || keyguard?.isKeyguardLocked == true -> WallpaperSurface.LOCK_PAPER
                else -> WallpaperSurface.HOME
            }
            val source = application as? WallpaperSceneSource ?: return
            val scene = source.sceneForWallpaper(now, role)
            if (renderer == null) {
                val renderingContext = if (Build.VERSION.SDK_INT >= 29) displayContext ?: this@OrihonWallpaperService else this@OrihonWallpaperService
                renderer = WallpaperRenderer(renderingContext)
            }
            var canvas: android.graphics.Canvas? = null
            var drawn = false
            try {
                if (surfaceHolder.surface.isValid) {
                    canvas = surfaceHolder.lockCanvas()
                    if (canvas != null) {
                        renderer?.draw(canvas, scene, now, role)
                        drawn = true
                    }
                }
            } catch (_: IllegalArgumentException) {
                // The system may destroy a surface between isValid and lockCanvas.
            } catch (_: IllegalStateException) {
                // A concurrent launcher transition will request a fresh surface.
            } finally {
                canvas?.let {
                    val posted = runCatching { surfaceHolder.unlockCanvasAndPost(it) }.isSuccess
                    // Wallpaper-picker previews never consume a Shuffle page or mark a lived day.
                    if (posted && drawn && !isPreview) source.onWallpaperScenePresented(scene)
                }
            }
            if (!destroyed && visible && surfaceReady) {
                val instant = java.time.Instant.now()
                val delay = Duration.between(instant, CoreSchedule.nextMinute(instant)).toMillis().coerceAtLeast(1)
                handler.postDelayed(tick, delay)
            }
        }

        override fun onDestroy() {
            destroyed = true
            visible = false
            handler.removeCallbacksAndMessages(null)
            if (receiverRegistered) {
                unregisterReceiver(changes)
                receiverRegistered = false
            }
            handler.post { renderer?.close(); renderer = null; renderThread.quitSafely() }
            super.onDestroy()
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.orihon.app.WALLPAPER_CHANGED"
        fun refresh(context: Context) {
            context.sendBroadcast(Intent(ACTION_REFRESH).setPackage(context.packageName))
        }
    }
}
