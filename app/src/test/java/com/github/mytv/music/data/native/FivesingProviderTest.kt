package com.github.mytv.music.data.native

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FivesingProviderTest {
    @Test
    fun playlistParserAcceptsHttpsSongLinksAndDecodesHtmlEntities() {
        val songs = FivesingProvider().parseSongsFromHtml(
            """
            <ul>
              <li class="p_rel">
                <a href="https://5sing.kugou.com/yc/3529943.html">河图&amp;洛天依</a>
                <a class="s_soner" href="https://5sing.kugou.com/user/123">河图</a>
              </li>
            </ul>
            """.trimIndent(),
        )

        assertEquals(1, songs.size)
        assertEquals("3529943|yc", songs.single().id)
        assertEquals("河图&洛天依", songs.single().name)
        assertEquals("河图", songs.single().artist)
        assertEquals("fivesing", songs.single().source)
        assertTrue(songs.single().link.contains("/yc/3529943.html"))
    }

    @Test
    fun bestAvailableQualityUsesTheHighestNonEmptyUrl() {
        val links = FivesingAudioLinks(
            sq = "",
            hq = "https://cdn.example/hq.mp3",
            lq = "https://cdn.example/lq.mp3",
        )

        val stream = links.bestStream()

        assertEquals("https://cdn.example/hq.mp3", stream?.url)
        assertEquals(AudioQuality.Higher, stream?.quality)
    }
}
