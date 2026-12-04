package com.orihon.app.platform

import com.orihon.core.ClockSettings
import java.time.ZonedDateTime

/** x is the canvas centre, y the canvas top; scale is canvas width / viewport width. */
data class SubjectAnchor(val x: Float = .5f, val y: Float = .36f, val scale: Float = .88f)

enum class WallpaperSurface { HOME, LOCK_PAPER, PREVIEW }

data class WallpaperScene(
    val subjectAssetPath: String?,
    val foldNo: Int,
    val name: String,
    val fieldNote: String,
    val dark: Boolean,
    val clock: ClockSettings = ClockSettings(),
    val clockAnchor: SubjectAnchor = SubjectAnchor(),
    val quietAnchor: SubjectAnchor = SubjectAnchor(y = .42f),
    val contentMissing: Boolean = false,
    val presentationToken: String? = null,
    val backdropAssetPath: String? = null,
)

/** Application implements this durable bridge. A service can start before any Activity exists. */
interface WallpaperSceneSource {
    fun sceneForWallpaper(now: ZonedDateTime, surface: WallpaperSurface): WallpaperScene
    fun onWallpaperScenePresented(scene: WallpaperScene) {}
}
