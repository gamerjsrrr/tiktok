package com.example.nachrichten

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.w3c.dom.Element
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory

data class NewsSource(
    val id: String,
    val name: String,
    val channelId: String,
) {
    val feedUrl: String
        get() = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"
}

data class NewsVideo(
    val id: String,
    val videoId: String,
    val title: String,
    val link: String,
    val publishedAt: String,
    val publishedTimestamp: Long,
    val source: String,
    val thumbnailUrl: String,
)

object NewsSources {
    val all = listOf(
        NewsSource("dw", "DW", "UCknLrEdhRCp1aegoMqRaCZg"),
        NewsSource("france24", "France 24", "UCCCPCZNChQdGa9EkATeye4g"),
        NewsSource("al_jazeera", "Al Jazeera", "UCNye-wNBqNL5ZzHSJj3l8Bg"),
        NewsSource("reuters", "Reuters", "UChqUTb7kYRX8-EiaN3XFrSQ"),
    )
}

class NewsRepository {
    suspend fun loadVideos(source: NewsSource? = null): List<NewsVideo> = coroutineScope {
        val sources = source?.let { listOf(it) } ?: NewsSources.all
        val results = sources.map { item ->
            async(Dispatchers.IO) {
                try {
                    downloadVideos(item)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    emptyList<NewsVideo>()
                }
            }
        }.awaitAll()
        val videos = results.flatten().sortedByDescending { it.publishedTimestamp }
        if (videos.isEmpty() && sources.isNotEmpty()) {
            throw IOException("Keine Videos geladen")
        }
        videos
    }

    private fun downloadVideos(source: NewsSource): List<NewsVideo> {
        val connection = URL(source.feedUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "Weltnachrichten-App/1.0")
            return connection.getInputStream().use { input ->
                VideoFeedParser.parse(input, source.name)
            }
        } finally {
            connection.disconnect()
        }
    }
}

object VideoFeedParser {
    fun parse(input: InputStream, source: String): List<NewsVideo> {
        val document = newDocumentBuilder().parse(input)
        val root = document.documentElement
        if (root.tagName.lowercase() != "feed") {
            throw IOException("Unsupported feed format: ${root.tagName}")
        }
        return root.childElements("entry").mapNotNull { entry ->
            val videoId = entry.childText("videoId").ifEmpty { entry.childText("yt:videoId") }
            val title = cleanHtml(entry.childText("title"))
            if (videoId.isBlank() || title.isBlank()) {
                null
            } else {
                val rawDate = entry.childText("published").ifEmpty { entry.childText("updated") }
                val date = parseDate(rawDate)
                val link = atomLink(entry).ifEmpty { "https://www.youtube.com/watch?v=$videoId" }
                NewsVideo(
                    id = entry.childText("id").ifEmpty { videoId },
                    videoId = videoId,
                    title = title,
                    link = link,
                    publishedAt = date?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")) ?: rawDate,
                    publishedTimestamp = date?.toEpochSecond() ?: 0L,
                    source = source,
                    thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                )
            }
        }
    }

    private fun newDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        runCatching { isXIncludeAware = false }
        isExpandEntityReferences = false
    }.newDocumentBuilder()

    private fun Element.childElements(tagName: String): List<Element> {
        val nodes = getElementsByTagName(tagName)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    }

    private fun Element.childText(tagName: String): String {
        return getElementsByTagName(tagName).item(0)?.textContent?.trim().orEmpty()
    }

    private fun atomLink(entry: Element): String {
        val links = entry.childElements("link")
        val selected = links.firstOrNull { it.getAttribute("rel").equals("alternate", ignoreCase = true) }
            ?: links.firstOrNull()
        return selected?.getAttribute("href").orEmpty()
    }

    private fun cleanHtml(value: String): String {
        return value
            .replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseDate(value: String): ZonedDateTime? {
        if (value.isBlank()) return null
        val isoDate = runCatching {
            ZonedDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        }.getOrNull()
        return isoDate ?: runCatching {
            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
        }.getOrNull()
    }
}
