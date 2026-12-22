package com.feath3red.matcha.hooks

import android.content.Context
import android.os.Bundle
import android.telephony.TelephonyManager
import com.feath3red.matcha.Keys
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HooksTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val saved get() = app.getSharedPreferences("matcha_hooks", Context.MODE_PRIVATE)
    private val phone get() = app.getSystemService(TelephonyManager::class.java)

    private fun receive(vararg values: Pair<String, String>) =
        Matcha.accept(Bundle().apply { values.forEach { (id, value) -> putString(id, value) } }, saved)

    @Before fun setUp() {
        receive()
        shadowOf(phone).setSimCountryIso("ru")
        shadowOf(phone).setSimOperator("25001")
    }

    @Test fun `without a region the phone answers`() {
        assertEquals("ru", RegionHooks.getSimCountryIso(phone))
        assertEquals("25001", RegionHooks.getSimOperator(phone))
        assertEquals(Locale.getDefault(), RegionHooks.getDefault())
        assertEquals("https://www.tiktok.com/?region=RU", RegionHooks.url("https://www.tiktok.com/?region=RU"))
        assertEquals("RU", RegionHooks.header("region", "RU"))
        assertNull(RegionHooks.url(null))
    }

    @Test fun `a chosen region answers everywhere`() {
        receive(Keys.regionCode.id to "JP")
        assertEquals("jp", RegionHooks.getSimCountryIso(phone))
        assertEquals("jp", RegionHooks.getNetworkCountryIso(phone))
        assertEquals("jp", RegionHooks.getNetworkCountryIso(phone, 0))
        assertEquals("44010", RegionHooks.getSimOperator(phone))
        assertEquals("44010", RegionHooks.getNetworkOperator(phone))
        assertEquals(Locale("ja", "JP"), RegionHooks.getDefault())
        assertEquals(Locale("ja", "JP"), RegionHooks.getDefault(Locale.Category.FORMAT))
        assertEquals("https://www.tiktok.com/?region=JP", RegionHooks.url("https://www.tiktok.com/?region=RU"))
        assertEquals("JP", RegionHooks.header("sys_region", "RU"))
        assertEquals("gzip", RegionHooks.header("Accept-Encoding", "gzip"))
    }

    @Test fun `the last settings are used when MaTcha is missing`() {
        receive(Keys.regionCode.id to "DE")
        Matcha.start(app)
        assertEquals("de", RegionHooks.getSimCountryIso(phone))
    }

    @Test fun `a deleted message stays readable`() {
        DeletedMessages(app, null).use { messages ->
            messages.received("1", "chat", "Привет", 1000)
            messages.received("1", "chat", "", 1000)
            assertEquals("Привет", messages.find("1")!!.label)
            assertEquals("Привет\nУдалено отправителем", messages.deleted("1")!!.label)
            assertNull(messages.deleted("unknown"))
            assertEquals(1, messages.forgetBefore(1001))
            assertNull(messages.find("1"))
        }
    }

    class Post(private val stamp: Long) {
        fun getCreateTime() = stamp
        fun getDesc() = "summer"
    }

    @Test fun ageAndWords() {
        val config = com.feath3red.matcha.Snapshot(mapOf(Keys.maxAgeDays.id to 2))
        val now = 1800000000L
        assertTrue(Feed.hidden(Post(now - 3*86400), config, now))
        assertFalse(Feed.hidden(Post(now * 1000), config, now))
        assertFalse(Feed.hidden(Any(), config, now))
        receive(Keys.stopWords.id to "summer")
        val mixed = listOf(Post(now), "keep")
        assertEquals(listOf("keep"), Feed.filter(mixed))
        val all = listOf(Post(now))
        assertSame(all, Feed.filter(all))
    }

    class VideoBar(context: Context) : android.widget.SeekBar(context)

    @Test fun waveAvoidsUnrelatedControls() {
        val volume = android.widget.SeekBar(app)
        val original = volume.progressDrawable
        Player.progress(volume, 40)
        assertSame(original, volume.progressDrawable)
        val video = VideoBar(app)
        val previous = video.progressDrawable
        Player.progress(video, 35)
        assertNotSame(previous, video.progressDrawable)
        assertEquals(35, video.progress)
    }

    @Test fun videoBoundariesAndHold() {
        assertTrue(Playback.completed(.99f, 1f))
        assertTrue(Playback.completed(.98f, .01f))
        assertFalse(Playback.completed(.1f, .2f))
        assertFalse(Playback.completed(1f, 1f))
        receive(Keys.holdSpeed.id to "3.0")
        val params = android.media.PlaybackParams()
        assertEquals(3f, Hold.speed(params, 2f).speed, .001f)
        assertEquals(1f, Hold.speed(params, 1f).speed, .001f)
    }

    @Test fun privacySignalsAreIndependent() {
        Matcha.accept(Bundle().apply { putBoolean(Keys.hideRead.id, true) }, saved)
        assertTrue(Privacy.read())
        assertFalse(Privacy.typing() || Privacy.profile() || Privacy.story() || Privacy.online())
    }

    @Test fun appearanceTargetsAndShapes() {
        val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
        val renderer = Appearance(activity)
        val config = com.feath3red.matcha.Snapshot(mapOf(Keys.hideShop.id to true))
        val tab = android.widget.TextView(activity)
        renderer.style(tab, "tab_shop_textview", config)
        assertEquals(android.view.View.GONE, tab.visibility)
        val other = android.widget.TextView(activity)
        renderer.style(other, "tab_friends_textview", config)
        assertEquals(android.view.View.VISIBLE, other.visibility)
        Keys.avatarShape.options.forEach { assertFalse(avatarPath(it, 64,64).isEmpty) }
    }
}
