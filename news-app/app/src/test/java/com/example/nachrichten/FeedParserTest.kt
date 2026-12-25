package com.example.nachrichten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FeedParserTest {
    @Test
    fun parsesYoutubeVideoFeed() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xmlns:yt="http://www.youtube.com/xml/schemas/2015">
                <title>Testkanal</title>
                <entry>
                    <id>yt:video:video-1</id>
                    <yt:videoId>video-1</yt:videoId>
                    <title>Neueste Nachricht</title>
                    <link rel="alternate" href="https://www.youtube.com/watch?v=video-1" />
                    <published>2024-12-25T22:53:00+00:00</published>
                    <updated>2024-12-25T22:53:00+00:00</updated>
                </entry>
            </feed>
        """.trimIndent()

        val videos = VideoFeedParser.parse(xml.byteInputStream(), "Testquelle")

        assertEquals(1, videos.size)
        val video = videos.single()
        assertEquals("video-1", video.videoId)
        assertEquals("Neueste Nachricht", video.title)
        assertEquals("https://www.youtube.com/watch?v=video-1", video.link)
        assertEquals("25.12.2024, 22:53", video.publishedAt)
        assertEquals("Testquelle", video.source)
        assertEquals("https://i.ytimg.com/vi/video-1/hqdefault.jpg", video.thumbnailUrl)
        assertTrue(video.publishedTimestamp > 0)
    }

    @Test
    fun providesInternationalVideoSources() {
        assertEquals(4, NewsSources.all.size)
        assertTrue(NewsSources.all.all { it.feedUrl.contains("channel_id=") })
    }

    @Test(expected = IOException::class)
    fun rejectsUnknownFeedFormat() {
        VideoFeedParser.parse("<html></html>".byteInputStream(), "Testquelle")
    }
}
