package com.orihon.app.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.orihon.app.platform.WallpaperSurface
import com.orihon.core.ClockFace
import com.orihon.core.ClockLayout
import com.orihon.core.ClockSettings
import com.orihon.core.Hemisphere
import com.orihon.core.RotationMode
import java.time.ZonedDateTime
import java.util.UUID
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android preferences/assets, isolated from the installed app's user state. */
@RunWith(AndroidJUnit4::class)
class RepositoryTransactionTest {
    private lateinit var context: IsolatedContext
    private lateinit var repository: OrihonRepository
    private val prefs: SharedPreferences get() = context.getSharedPreferences("orihon_state_v1", Context.MODE_PRIVATE)

    @Before fun setUp() {
        context = IsolatedContext(InstrumentationRegistry.getInstrumentation().targetContext)
        repository = OrihonRepository(context)
        assertTrue("Debug build must contain the labelled reference crane", 1 in repository.availableIds)
        repository.reference(1)
    }

    @After fun tearDown() { context.cleanup() }

    @Test fun openingTodayAndRenderingPreviewDoesNotApplyOrConsume() {
        assertEquals(1, repository.todayContent()!!.fold.number)
        assertEquals(1, repository.previewScene().foldNo)
        repository.recordOpened()
        assertFalse(prefs.contains("active"))
        assertFalse(prefs.contains("shuffle_2028"))
        assertFalse(prefs.contains("pending_page"))
        assertTrue(repository.livedHistory().isEmpty()) // Composition studies are not earned Edition pages.
    }

    @Test fun canceledPickerKeepsPreviouslyAppliedPage() {
        assertTrue(repository.stagePage())
        assertTrue(repository.confirmPending(requireLiveWallpaper = false)) // Simulated successful static adapter result.
        assertEquals(1, prefs.getInt("reference_active", 0))
        repository.reference(35)
        assertTrue(repository.stagePage())
        assertEquals(35, repository.pendingScene().foldNo)
        assertEquals(1, prefs.getInt("reference_active", 0))
        assertTrue(repository.cancelPending())
        assertEquals(1, prefs.getInt("reference_active", 0))
        assertFalse(prefs.contains("pending_page"))
    }

    @Test fun stagedPageSurvivesRecreationWithoutBeingApplied() {
        assertTrue(repository.stagePage())
        val recreated = OrihonRepository(context)
        assertEquals(1, recreated.pendingScene().foldNo)
        assertEquals(0, prefs.getInt("reference_active", 0))
        assertTrue(recreated.confirmPending(requireLiveWallpaper = false))
        assertEquals(1, prefs.getInt("reference_active", 0))
        assertFalse(prefs.contains("pending_page"))
    }

    @Test fun onlyMatchingPresentationTokenCommits() {
        assertTrue(repository.stagePage())
        val staged = repository.pendingScene()
        repository.onWallpaperScenePresented(staged.copy(presentationToken = "stale frame"))
        assertEquals(0, prefs.getInt("reference_active", 0))
        repository.onWallpaperScenePresented(staged)
        assertEquals(1, prefs.getInt("reference_active", 0))
        assertFalse(prefs.contains("pending_page"))
        val revision = repository.revision.value
        repository.onWallpaperScenePresented(staged)
        assertEquals(revision, repository.revision.value)
    }

    @Test fun missingArtworkFrameCannotConfirmAnApply() {
        assertTrue(repository.stagePage())
        repository.onWallpaperScenePresented(repository.pendingScene().copy(contentMissing = true))
        assertEquals(0, prefs.getInt("reference_active", 0))
        assertTrue(prefs.contains("pending_page"))
    }

    @Test fun failedWriteReportsFailureAndRestoresPreviousMemory() {
        context.rejectNextCommit = true
        assertFalse(repository.stagePage())
        assertFalse(prefs.contains("pending_page"))
        assertEquals(0, prefs.getInt("reference_active", 0))
        context.rejectNextCommit = true
        repository.reference(35)
        assertEquals(1, repository.settings.value.referenceNumber)
        assertEquals(1, OrihonRepository(context).settings.value.referenceNumber)
    }

    @Test fun lockOnlyStaticSelectionDoesNotChangeExistingLivePage() {
        assertTrue(repository.stagePage())
        assertTrue(repository.confirmPending(requireLiveWallpaper = false))
        repository.reference(35)
        assertTrue(repository.stagePage(forStatic = true))
        assertEquals(35, repository.pendingScene().foldNo)
        assertEquals(1, repository.wallpaperScene(java.time.ZonedDateTime.now(), com.orihon.app.platform.WallpaperSurface.HOME).foldNo)
        assertTrue(repository.completeStaticPage(preserveLivePage = true))
        assertEquals(1, prefs.getInt("reference_active", 0))
        assertFalse(prefs.contains("pending_page"))
    }

    @Test fun installedWallpaperRotatesWithLocalDatesAndStoredSettings() {
        repository.reference(null)
        repository.hemisphere(Hemisphere.NORTH)
        repository.clock(ClockSettings(face = ClockFace.FRAUNCES_ITALIC))
        val first = ZonedDateTime.parse("2028-01-01T12:00:00Z")
        val second = first.plusDays(34)
        assertEquals(1, repository.wallpaperScene(first, WallpaperSurface.HOME).foldNo)
        assertEquals(35, repository.wallpaperScene(second, WallpaperSurface.HOME).foldNo)
        repository.rotation(RotationMode.SHUFFLE)
        val recreated = OrihonRepository(context)
        assertEquals(RotationMode.SHUFFLE, recreated.effectiveMode(second.toLocalDate()))
        val scene = recreated.wallpaperScene(second, WallpaperSurface.HOME)
        assertTrue(scene.foldNo in recreated.availableIds)
        assertEquals(ClockFace.FRAUNCES_ITALIC, scene.clock.face)
    }

    @Test fun defaultLayoutIsInlineAndAnExplicitStackedChoiceSurvivesRecreation() {
        assertEquals(ClockLayout.INLINE, repository.previewScene().clock.layout)
        assertTrue(prefs.edit().putString("settings", """{"clock":{}}""").commit())
        val restored = OrihonRepository(context)
        assertEquals(ClockLayout.INLINE, restored.previewScene().clock.layout)

        restored.clock(restored.settings.value.clock.copy(layout = ClockLayout.STACKED))
        assertEquals(ClockLayout.STACKED, OrihonRepository(context).previewScene().clock.layout)

        restored.clock(ClockSettings())
        assertEquals(ClockLayout.INLINE, OrihonRepository(context).previewScene().clock.layout)
    }

    private class IsolatedContext(base: Context) : ContextWrapper(base) {
        private val prefix = "orihon_test_${UUID.randomUUID()}_"
        private val names = mutableSetOf<String>()
        private val wrappers = mutableMapOf<String, SharedPreferences>()
        var rejectNextCommit = false
        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences = wrappers.getOrPut(name) {
            val actual = prefix + name
            names += actual
            val delegate = baseContext.getSharedPreferences(actual, mode)
            object : SharedPreferences by delegate {
                override fun edit(): SharedPreferences.Editor {
                    val editor = delegate.edit()
                    return object : SharedPreferences.Editor by editor {
                        override fun putString(key: String?, value: String?): SharedPreferences.Editor { editor.putString(key, value); return this }
                        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor { editor.putStringSet(key, values); return this }
                        override fun putInt(key: String?, value: Int): SharedPreferences.Editor { editor.putInt(key, value); return this }
                        override fun putLong(key: String?, value: Long): SharedPreferences.Editor { editor.putLong(key, value); return this }
                        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor { editor.putFloat(key, value); return this }
                        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor { editor.putBoolean(key, value); return this }
                        override fun remove(key: String?): SharedPreferences.Editor { editor.remove(key); return this }
                        override fun clear(): SharedPreferences.Editor { editor.clear(); return this }
                        override fun commit(): Boolean {
                            val reject = rejectNextCommit
                            if (reject) rejectNextCommit = false
                            val succeeded = editor.commit()
                            return !reject && succeeded
                        }
                    }
                }
            }
        }
        fun cleanup() { names.forEach { baseContext.deleteSharedPreferences(it) } }
    }
}
