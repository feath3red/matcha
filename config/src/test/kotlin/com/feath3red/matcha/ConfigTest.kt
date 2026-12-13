package com.feath3red.matcha

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class ConfigTest {
    private fun config(vararg values: Pair<Key<*>, Any>) = Snapshot(values.associate { (key, value) -> key.id to value })

    @Test fun `no region leaves the phone alone`() = assertNull(config().region())

    @Test fun `a listed region brings its network and language`() {
        val japan = config(Keys.regionCode to "jp").region()!!
        assertEquals(Region("JP", "ja", "44010"), japan)
        assertEquals(Locale("ja", "JP"), japan.locale(Locale("ru", "RU")))
    }

    @Test fun `the phone's language can stay`() {
        val germany = config(Keys.regionCode to "DE", Keys.regionLanguage to false).region()!!
        assertEquals(Locale("ru", "DE"), germany.locale(Locale("ru", "RU")))
        assertNull(germany.parameter("app_language"))
    }

    @Test fun `a typed region uses the typed network`() {
        assertEquals(Region("FR", null, "20801"), config(Keys.regionCode to "FR", Keys.regionOperator to "20801").region())
        assertEquals("", config(Keys.regionCode to "FR", Keys.regionOperator to "abc").region()!!.operator)
        assertNull(config(Keys.regionCode to "FRA").region())
    }

    @Test fun `only region parameters of TikTok addresses change`() {
        val us = config(Keys.regionCode to "US").region()!!
        assertEquals(
            "https://api16.tiktokv.com/feed?aid=1233&carrier_region=US&sys_region=US&region=US&mcc_mnc=310260&app_language=en#x",
            us.rewrite("https://api16.tiktokv.com/feed?aid=1233&carrier_region=RU&sys_region=RU&region=RU&mcc_mnc=25001&app_language=ru#x"),
        )
        listOf(
            "https://example.com/?region=RU", "https://eviltiktok.com/?region=RU",
            "https://example.com/tiktok.com?region=RU", "https://tiktok.com@example.com/?region=RU",
            "https://api16.tiktokv.com/feed", "not an address?region=RU",
        ).forEach { assertEquals(it, us.rewrite(it)) }
    }

    @Test fun `rewriting twice changes nothing more`() {
        val us = config(Keys.regionCode to "US").region()!!
        val once = us.rewrite("https://www.tiktok.com/?region=RU&region_x=RU")
        assertEquals("https://www.tiktok.com/?region=US&region_x=RU", once)
        assertEquals(once, us.rewrite(once))
    }

    @Test fun `subtitles are read and ad reads found`() {
        val vtt = "WEBVTT\r\n\r\n1\r\n00:00:01.000 --> 00:00:03.500 align:start\r\n<c>Привет</c>\r\n\r\n" +
            "00:03.500 --> 00:06.000\r\nмой\r\nпромокод\r\n\r\nNOTE skip me\r\n\r\n01:00:00,000 --> 01:00:02,000\r\nSponsored by X"
        assertEquals(
            listOf(Caption(1000, 3500, "Привет"), Caption(3500, 6000, "мой промокод"), Caption(3_600_000, 3_602_000, "Sponsored by X")),
            parseSubtitles(vtt),
        )
        assertEquals(listOf(3500L..6000L, 3_600_000L..3_602_000L), config(Keys.skipSponsors to true).adReads(vtt))
        assertTrue(config().adReads(vtt).isEmpty())
    }

    @Test fun `ghost mode blocks only what was switched on`() {
        val config = config(Keys.hideRead to true)
        assertEquals(listOf(Signal.Read), Signal.entries.filter { config.blocks(it) })
        assertEquals(Keys.ghost.toSet(), Signal.entries.map { it.key }.toSet())
    }
}
