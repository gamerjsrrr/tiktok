package com.example.nachrichten

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(viewModel: NewsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val video = state.selectedVideo

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (video == null) "Weltnachrichten" else "Video") },
                navigationIcon = {
                    if (video != null) {
                        TextButton(onClick = viewModel::closeVideo) {
                            Text("Zurück")
                        }
                    }
                },
                actions = {
                    if (video == null) {
                        TextButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                            Text("Aktualisieren")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (video != null) {
            VideoDetail(video = video, modifier = Modifier.padding(padding))
        } else {
            VideoList(
                state = state,
                onSelectSource = viewModel::selectSource,
                onSelectVideo = viewModel::openVideo,
                onRefresh = viewModel::refresh,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun VideoList(
    state: NewsUiState,
    onSelectSource: (NewsSource?) -> Unit,
    onSelectVideo: (NewsVideo) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Text(
            text = "Neueste Videos aus aller Welt",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.selectedSource == null,
                    onClick = { onSelectSource(null) },
                    label = { Text("Alle") },
                )
            }
            items(state.sources, key = { it.id }) { source ->
                FilterChip(
                    selected = state.selectedSource?.id == source.id,
                    onClick = { onSelectSource(source) },
                    label = { Text(source.name) },
                )
            }
        }

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.errorMessage != null -> {
                MessageState(
                    message = state.errorMessage.orEmpty(),
                    actionLabel = "Erneut versuchen",
                    onAction = onRefresh,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }

            state.videos.isEmpty() -> {
                MessageState(
                    message = "Keine Videos gefunden.",
                    actionLabel = "Aktualisieren",
                    onAction = onRefresh,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.videos, key = { it.id }) { video ->
                        VideoCard(video = video, onClick = { onSelectVideo(video) })
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCard(video: NewsVideo, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = video.source,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = video.publishedAt, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MessageState(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = message, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun VideoDetail(video: NewsVideo, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        VideoPlayer(videoId = video.videoId, modifier = Modifier.fillMaxWidth().height(220.dp))
        Text(
            text = video.source,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text = video.title, style = MaterialTheme.typography.headlineSmall)
        Text(text = video.publishedAt, style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.link)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Kein Browser gefunden.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Extern auf YouTube öffnen")
        }
    }
}

private const val PLAYER_BASE_URL = "https://github.com/gamerjsrrr/tiktok/"

@Composable
private fun VideoPlayer(videoId: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
            }
        },
        update = { webView ->
            if (webView.tag != videoId) {
                webView.tag = videoId
                val encodedVideoId = Uri.encode(videoId)
                val html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <meta name="referrer" content="strict-origin-when-cross-origin">
                    <style>html, body, iframe { margin: 0; padding: 0; width: 100%; height: 100%; border: 0; }</style>
                    </head>
                    <body>
                    <iframe src="https://www.youtube.com/embed/$encodedVideoId?autoplay=1&amp;rel=0" title="YouTube video player" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture" allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe>
                    </body>
                    </html>
                """.trimIndent()
                webView.loadDataWithBaseURL(PLAYER_BASE_URL, html, "text/html", "UTF-8", null)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
    )
}
