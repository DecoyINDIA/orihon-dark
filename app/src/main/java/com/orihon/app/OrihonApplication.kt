package com.orihon.app

import android.app.Application
import com.orihon.app.data.OrihonRepository
import com.orihon.app.platform.WallpaperScene
import com.orihon.app.platform.WallpaperSceneSource
import com.orihon.app.platform.WallpaperSurface
import java.time.ZonedDateTime

class OrihonApplication : Application(), WallpaperSceneSource {
    val repository: OrihonRepository by lazy { OrihonRepository(this) }

    override fun sceneForWallpaper(now: ZonedDateTime, surface: WallpaperSurface): WallpaperScene =
        repository.wallpaperScene(now, surface)

    override fun onWallpaperScenePresented(scene: WallpaperScene) {
        repository.onWallpaperScenePresented(scene)
    }
}
