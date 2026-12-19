package com.maxstream.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.Image
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.skia.Image as SkiaImage
import java.util.concurrent.ConcurrentHashMap

/**
 * Enables touch and pointer-drag scrolling on Compose Desktop scrollable containers
 * without interfering with child click targets.
 */
fun Modifier.touchDragScroll(
    state: ScrollableState,
    orientation: Orientation = Orientation.Vertical,
): Modifier = this.then(
    Modifier.pointerInput(state, orientation) {
        detectDragGestures { change, dragAmount ->
            change.consume()
            val delta = if (orientation == Orientation.Vertical) -dragAmount.y else -dragAmount.x
            // Launch handled synchronously via state.dispatchRawDelta so dragging feels 1:1
            state.dispatchRawDelta(delta)
        }
    },
)

@Composable
fun MaxScrollableColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(12.dp),
    contentPadding: PaddingValues = PaddingValues(end = 14.dp, bottom = 16.dp),
    content: LazyListScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        LazyColumn(
            state = state,
            verticalArrangement = verticalArrangement,
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        scope.launch { state.scrollBy(-dragAmount.y) }
                    }
                },
            content = content,
        )
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState = state),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 4.dp),
        )
    }
}

@Composable
fun MaxScrollableRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    contentPadding: PaddingValues = PaddingValues(bottom = 10.dp),
    content: LazyListScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        LazyRow(
            state = state,
            horizontalArrangement = horizontalArrangement,
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(state) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        scope.launch { state.scrollBy(-dragAmount.x) }
                    }
                },
            content = content,
        )
        HorizontalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState = state),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(6.dp),
        )
    }
}

@Composable
fun MaxScrollableGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(14.dp),
    contentPadding: PaddingValues = PaddingValues(end = 14.dp, bottom = 16.dp),
    content: LazyGridScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        LazyVerticalGrid(
            columns = columns,
            state = state,
            verticalArrangement = verticalArrangement,
            horizontalArrangement = horizontalArrangement,
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        scope.launch { state.scrollBy(-dragAmount.y) }
                    }
                },
            content = content,
        )
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState = state),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 4.dp),
        )
    }
}

data class ResolvedDashboardMeta(
    val title: String,
    val posterUrl: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
)

object DashboardMediaCache {
    private val httpClient = HttpClient(CIO) { expectSuccess = false }
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val metaCache = ConcurrentHashMap<String, ResolvedDashboardMeta>()
    private val imageCache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun resolveMeta(
        contentId: String,
        contentType: String,
        knownTitle: String? = null,
        knownPoster: String? = null,
        knownRelease: String? = null,
        knownRating: String? = null,
    ): ResolvedDashboardMeta {
        val cleanId = contentId.trim()
        val key = "$contentType:$cleanId"
        if (!knownTitle.isNullOrBlank() && !knownPoster.isNullOrBlank()) {
            return ResolvedDashboardMeta(knownTitle, knownPoster, knownRelease, knownRating).also {
                metaCache[key] = it
            }
        }
        metaCache[key]?.let { cached ->
            if (!cached.posterUrl.isNullOrBlank() || cached.title != cleanId) return cached
        }

        val resolved = withContext(Dispatchers.IO) {
            val mediaType = if (contentType.equals("series", ignoreCase = true) || contentType.equals("tv", ignoreCase = true)) {
                "series"
            } else {
                "movie"
            }
            val imdbOrTmdbId = cleanId.substringBefore(":")
            val cinemetaResult = if (imdbOrTmdbId.startsWith("tt", ignoreCase = true)) {
                runCatching {
                    val body = httpClient.get("https://v3-cinemeta.strem.io/meta/$mediaType/$imdbOrTmdbId.json").bodyAsText()
                    val metaObj = json.parseToJsonElement(body).jsonObject["meta"]?.jsonObject
                    if (metaObj != null) {
                        ResolvedDashboardMeta(
                            title = metaObj["name"]?.jsonPrimitive?.content ?: knownTitle ?: cleanId,
                            posterUrl = metaObj["poster"]?.jsonPrimitive?.content ?: knownPoster,
                            releaseInfo = metaObj["releaseInfo"]?.jsonPrimitive?.content ?: knownRelease,
                            imdbRating = metaObj["imdbRating"]?.jsonPrimitive?.content ?: knownRating,
                        )
                    } else {
                        null
                    }
                }.getOrNull()
            } else {
                null
            }

            cinemetaResult ?: ResolvedDashboardMeta(
                title = knownTitle?.takeIf { it.isNotBlank() } ?: cleanId,
                posterUrl = knownPoster ?: if (imdbOrTmdbId.startsWith("tt")) {
                    "https://images.metahub.space/poster/medium/$imdbOrTmdbId/img"
                } else {
                    null
                },
                releaseInfo = knownRelease,
                imdbRating = knownRating,
            )
        }
        metaCache[key] = resolved
        return resolved
    }

    suspend fun loadPoster(url: String?): ImageBitmap? {
        val clean = url?.trim()?.takeIf { it.startsWith("http") } ?: return null
        imageCache[clean]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = httpClient.get(clean).readRawBytes()
                SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
            }.getOrNull()?.also { bmp ->
                if (imageCache.size < 250) imageCache[clean] = bmp
            }
        }
    }
}

@Composable
fun MaxStreamPosterCard(
    contentId: String,
    contentType: String,
    knownTitle: String? = null,
    knownPoster: String? = null,
    knownRelease: String? = null,
    knownRating: String? = null,
    subtitle: String,
    badgeTopLeft: String? = null,
    progressFraction: Float? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMaxPalette.current
    var meta by remember(contentId, contentType, knownTitle, knownPoster) {
        mutableStateOf(
            ResolvedDashboardMeta(
                title = knownTitle?.takeIf { it.isNotBlank() } ?: contentId,
                posterUrl = knownPoster,
                releaseInfo = knownRelease,
                imdbRating = knownRating,
            ),
        )
    }
    var posterBitmap by remember(meta.posterUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(contentId, contentType, knownTitle, knownPoster) {
        meta = DashboardMediaCache.resolveMeta(
            contentId = contentId,
            contentType = contentType,
            knownTitle = knownTitle,
            knownPoster = knownPoster,
            knownRelease = knownRelease,
            knownRating = knownRating,
        )
    }

    LaunchedEffect(meta.posterUrl) {
        posterBitmap = DashboardMediaCache.loadPoster(meta.posterUrl)
    }

    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bmp = posterBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = meta.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(palette.surface, palette.card),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = meta.title.take(18),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textMuted,
                            modifier = Modifier.padding(12.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Bottom scrim for badges & progress bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                            ),
                        ),
                )

                // Top-left type / episode badge
                if (!badgeTopLeft.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    ) {
                        Text(
                            text = badgeTopLeft,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                // Top-right IMDb rating pill
                meta.imdbRating?.takeIf { it.isNotBlank() }?.let { rating ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accent.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    ) {
                        Text(
                            text = "★ $rating",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.onAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                // Bottom progress bar for Currently Watching
                if (progressFraction != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "${(progressFraction * 100).toInt()}% watched",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                            color = palette.accent,
                            trackColor = Color.White.copy(alpha = 0.28f),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = meta.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = buildString {
                meta.releaseInfo?.takeIf { it.isNotBlank() }?.let {
                    append(it.take(4))
                    append(" • ")
                }
                append(subtitle)
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
