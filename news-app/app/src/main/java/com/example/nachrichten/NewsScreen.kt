package com.example.nachrichten

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

private val TikTokPink = Color(0xFFFF2D55)
private val TikTokCyan = Color(0xFF25F4EE)
private const val PLAYER_BASE_URL = "https://github.com/gamerjsrrr/tiktok/"

@Composable
fun NewsScreen(viewModel: NewsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    TikTokFeed(
        state = state,
        onSelectSource = viewModel::selectSource,
        onRefresh = viewModel::refresh,
    )
}

@Composable
private fun TikTokFeed(
    state: NewsUiState,
    onSelectSource: (NewsSource?) -> Unit,
    onRefresh: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TikTokPink)
                }
            }

            state.errorMessage != null -> {
                MessageState(
                    message = state.errorMessage.orEmpty(),
                    actionLabel = "Erneut versuchen",
                    onAction = onRefresh,
                )
            }

            state.videos.isEmpty() -> {
                MessageState(
                    message = "Keine Videos gefunden.",
                    actionLabel = "Aktualisieren",
                    onAction = onRefresh,
                )
            }

            else -> {
                TikTokPager(
                    videos = state.videos,
                    sources = state.sources,
                    selectedSource = state.selectedSource,
                    onSelectSource = onSelectSource,
                    onRefresh = onRefresh,
                )
            }
        }
    }
}

@Composable
private fun TikTokPager(
    videos: List<NewsVideo>,
    sources: List<NewsSource>,
    selectedSource: NewsSource?,
    onSelectSource: (NewsSource?) -> Unit,
    onRefresh: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { videos.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(videos.map { it.id }) {
        pagerState.scrollToPage(0)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
        ) { index ->
            TikTokVideoPage(
                video = videos[index],
                onNavigate = { direction ->
                    val target = (pagerState.currentPage + direction).coerceIn(0, videos.lastIndex)
                    if (target != pagerState.currentPage) {
                        scope.launch { pagerState.animateScrollToPage(target) }
                    }
                },
            )
        }
        TikTokTopBar(
            sources = sources,
            selectedSource = selectedSource,
            currentPage = pagerState.currentPage,
            pageCount = videos.size,
            onSelectSource = onSelectSource,
            onRefresh = onRefresh,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding(),
        )
    }
}

@Composable
private fun TikTokTopBar(
    sources: List<NewsSource>,
    selectedSource: NewsSource?,
    currentPage: Int,
    pageCount: Int,
    onSelectSource: (NewsSource?) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Für dich",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${currentPage + 1} / $pageCount",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium,
                )
                TextButton(onClick = onRefresh) {
                    Text(text = "Neu", color = TikTokCyan)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TikTokFilterChip(
                    label = "Alle",
                    selected = selectedSource == null,
                    onClick = { onSelectSource(null) },
                )
            }
            items(sources, key = { it.id }) { source ->
                TikTokFilterChip(
                    label = source.name,
                    selected = selectedSource?.id == source.id,
                    onClick = { onSelectSource(source) },
                )
            }
        }
    }
}

@Composable
private fun TikTokFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Black.copy(alpha = 0.55f),
            selectedContainerColor = TikTokPink,
            labelColor = Color.White,
            selectedLabelColor = Color.White,
        ),
    )
}

@Composable
private fun TikTokVideoPage(video: NewsVideo, onNavigate: (Int) -> Unit) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        VideoPlayer(
            videoId = video.videoId,
            modifier = Modifier.fillMaxSize(),
            onNavigate = onNavigate,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = video.source,
                color = TikTokPink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = video.title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = video.publishedAt,
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Wischen für das nächste Video",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TikTokActionButton(label = "↑", caption = "Weiter", onClick = { onNavigate(1) })
            TikTokActionButton(label = "↓", caption = "Zurück", onClick = { onNavigate(-1) })
            TikTokActionButton(
                label = "YT",
                caption = "Öffnen",
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.link)))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Kein Browser gefunden.", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}

@Composable
private fun TikTokActionButton(label: String, caption: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier.size(48.dp).clickable(onClick = onClick),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.55f),
            contentColor = Color.White,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = label, fontWeight = FontWeight.Bold)
            }
        }
        Text(text = caption, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MessageState(message: String, actionLabel: String, onAction: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = message, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun VideoPlayer(
    videoId: String,
    modifier: Modifier = Modifier,
    onNavigate: (Int) -> Unit,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            var downY = 0f
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                setBackgroundColor(android.graphics.Color.BLACK)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                setOnTouchListener { _, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> downY = event.rawY
                        MotionEvent.ACTION_UP -> {
                            val delta = event.rawY - downY
                            if (abs(delta) > 80) {
                                onNavigate(if (delta < 0) 1 else -1)
                            }
                        }
                    }
                    false
                }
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
