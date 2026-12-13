package com.feath3red.matcha

import android.content.Context
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LogicTest {
    private lateinit var settings: Settings

    @Before fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("matcha", Context.MODE_PRIVATE).edit().clear().commit()
        settings = Settings.open(app)
    }

    @Test fun `feed filters hide what was asked and nothing else`() {
        assertTrue(settings.hides(Clip(isAd = true)))
        assertFalse(settings.hides(Clip(isLive = true)))
        settings[Keys.minLikes] = 1000
        assertTrue(settings.hides(Clip(likes = 999)))
        assertFalse(settings.hides(Clip(likes = 1000)))
        settings[Keys.maxSeconds] = 60
        assertTrue(settings.hides(Clip(likes = 1000, seconds = 61)))
        assertFalse(settings.hides(Clip(likes = 1000, seconds = 61, isPhoto = true)))
        settings[Keys.stopWords] = "Казино, spoiler"
        assertTrue(settings.hides(Clip(likes = 1000, description = "лучшее КАЗИНО")))
    }

    @Test fun `nearby ad captions become one segment`() {
        val captions = listOf(
            Caption(0, 2000, "Привет"), Caption(2000, 4000, "Мой ПРОМОКОД"),
            Caption(4000, 6000, "вводите"), Caption(6000, 8000, "переходи по ссылке"),
            Caption(30_000, 32_000, "промокод ещё раз"),
        )
        val segments = sponsorSegments(captions, splitWords(settings[Keys.sponsorWords]))
        assertEquals(listOf(2000L..8000L, 30_000L..32_000L), segments)
        assertEquals(8000L, skipTarget(segments, 2500))
        assertNull(skipTarget(segments, 8000))
    }

    @Test fun `settings survive export and import`() {
        settings[Keys.minViews] = 5000
        settings[Keys.accent] = "#112233"
        val file = settings.export()
        settings[Keys.minViews] = 0
        assertEquals(Keys.all.size, settings.import(file))
        assertEquals(5000, settings[Keys.minViews])
        assertEquals("#112233", Settings.open(RuntimeEnvironment.getApplication())[Keys.accent])
    }

    @Test fun `import ignores bad values and rejects other files`() {
        val loaded = settings.import("""{"app":"matcha","settings":{"min_likes":-5,"accent":"red","hide_live":true}}""")
        assertEquals(1, loaded)
        assertEquals(0, settings[Keys.minLikes])
        assertThrows(IllegalArgumentException::class.java) { settings.import("""{"app":"other"}""") }
    }

    @Test fun `versions compare by number`() {
        assertTrue(isNewer("v0.10.0", "0.9.9"))
        assertFalse(isNewer("0.1.0", "0.1.0"))
        assertNull(parseRelease("[]"))
        assertThrows(IllegalArgumentException::class.java) {
            parseRelease("""[{"tag_name":"v9","html_url":"https://example.com/x"}]""")
        }
    }

    @Test fun `reminder moves to tomorrow once the time has passed`() {
        val now = ZonedDateTime.parse("2026-12-13T21:00:00+03:00")
        assertEquals(14, nextReminder(now, 21 * 60).dayOfMonth)
        assertEquals(13, nextReminder(now, 21 * 60 + 1).dayOfMonth)
    }
}
