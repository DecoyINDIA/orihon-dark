package com.orihon.app.sharing

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.orihon.app.BuildConfig
import com.orihon.app.data.OrihonRepository
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareCardsTest {
    private lateinit var context: Context
    private lateinit var repository: OrihonRepository

    @Before fun prepare() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("orihon_state_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("orihon_verified_receipts_v1", Context.MODE_PRIVATE).edit().clear().commit()
        repository = OrihonRepository(context)
    }

    @Test fun shareIsReadablePngWithNarrowReadGrantAndNoPreviewStoreLink() {
        assertTrue(BuildConfig.REFERENCE_CONTENT)
        val entry = requireNotNull(repository.content[1])
        repository.reference(1)
        val intent = ShareCards(context).fold(repository, entry, requireNotNull(repository.referenceDate()))
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(0, intent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        val uri = stream(intent)
        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.files", uri.authority)
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
        val caption = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(caption.contains("composition study", ignoreCase = true))
        assertFalse(caption.contains("play.google.com"))
        assertTrue(caption.contains(entry.noteSource))
        context.contentResolver.openInputStream(uri).use { input ->
            val bitmap = requireNotNull(BitmapFactory.decodeStream(input))
            try { assertEquals(1080, bitmap.width); assertEquals(1350, bitmap.height) } finally { bitmap.recycle() }
        }
    }

    @Test fun anotherShareNeverOverwritesAnExistingUri() {
        repository.reference(35)
        val cards = ShareCards(context)
        val entry = requireNotNull(repository.content[35])
        val date = requireNotNull(repository.referenceDate())
        val first = stream(cards.fold(repository, entry, date))
        val second = stream(cards.fold(repository, entry, date))
        assertNotEquals(first, second)
        assertTrue(context.contentResolver.openInputStream(first).use { requireNotNull(it).read() } >= 0)
    }

    @Test fun compositionDateAndIdentityCannotBeMislabelled() {
        repository.reference(1)
        val cards = ShareCards(context)
        assertThrows(IllegalArgumentException::class.java) {
            cards.fold(repository, requireNotNull(repository.content[35]), requireNotNull(repository.referenceDate()))
        }
        assertThrows(IllegalArgumentException::class.java) {
            cards.fold(repository, requireNotNull(repository.content[1]), LocalDate.of(2028, 1, 2))
        }
    }

    @Test fun unavailableArtAndFutureDatesCannotBeExportedAsRealDailyPages() {
        repository.reference(null)
        val cards = ShareCards(context)
        assertThrows(IllegalArgumentException::class.java) {
            cards.fold(repository, requireNotNull(repository.content[2]), LocalDate.of(2028, 1, 2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            cards.fold(repository, requireNotNull(repository.content[1]), LocalDate.now().plusDays(1))
        }
    }

    @Test fun weeklyAndYearCardsUseRealHistoryAndProduceReadableImages() {
        repository.reference(1)
        val cards = ShareCards(context)
        val weekly = cards.weekly(repository, requireNotNull(repository.referenceDate()))
        val yearly = cards.year(repository, 2028)
        assertTrue(yearly.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("366 pages"))
        assertTrue(yearly.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("0 opened"))
        assertTrue(repository.openedDates().isEmpty())
        for (intent in listOf(weekly, yearly)) {
            context.contentResolver.openInputStream(stream(intent)).use { input ->
                val bitmap = requireNotNull(BitmapFactory.decodeStream(input))
                try { assertEquals(1080, bitmap.width); assertEquals(1350, bitmap.height) } finally { bitmap.recycle() }
            }
            assertFalse(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("play.google.com"))
        }
    }

    @Suppress("DEPRECATION")
    private fun stream(intent: Intent): Uri = requireNotNull(intent.getParcelableExtra(Intent.EXTRA_STREAM))
}
