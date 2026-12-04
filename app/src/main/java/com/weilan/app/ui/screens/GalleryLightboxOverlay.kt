package com.weilan.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.components.MediaArtTile
import com.weilan.app.ui.components.WeiboNetworkImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private data class ImageTile(
    val bitmap: ImageBitmap,
    val srcTop: Int,
    val srcBottom: Int,
    val byteCount: Int
)

private data class LoadedFullImage(
    val width: Int,
    val height: Int,
    val tiles: List<ImageTile>
) {
    val byteCount: Int get() = tiles.sumOf { it.byteCount }
}

private object LightboxImageLoader {
    private const val MAX_TILE_HEIGHT = 2048
    private const val MAX_TILE_WIDTH = 4096
    private const val MAX_TOTAL_PIXELS = 24_000_000L
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"

    @Volatile
    private var httpClient: OkHttpClient? = null

    private val memoryCache = object : LruCache<String, LoadedFullImage>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: LoadedFullImage): Int {
            return value.byteCount.coerceAtLeast(1)
        }
    }

    private fun getClient(context: Context): OkHttpClient {
        return httpClient ?: synchronized(this) {
            httpClient ?: OkHttpClient.Builder()
                .cache(Cache(File(context.cacheDir, "weilan_lightbox_cache"), 64L * 1024L * 1024L))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
                .also { httpClient = it }
        }
    }

    suspend fun load(
        context: Context,
        primaryUrl: String,
        fallbackUrl: String?,
        targetMaxWidthPx: Int
    ): LoadedFullImage? = withContext(Dispatchers.IO) {
        memoryCache.get(primaryUrl)?.let { return@withContext it }

        val bytes = downloadBytes(context, primaryUrl)
            ?: if (!fallbackUrl.isNullOrBlank() && fallbackUrl != primaryUrl) {
                downloadBytes(context, fallbackUrl)
            } else {
                null
            } ?: return@withContext null

        val decoded = decodeTiled(bytes, targetMaxWidthPx) ?: return@withContext null
        memoryCache.put(primaryUrl, decoded)
        decoded
    }

    private fun downloadBytes(context: Context, url: String): ByteArray? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Referer", "https://m.weibo.cn/")
                .header("User-Agent", USER_AGENT)
                .build()
            getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.bytes()
            }
        }.getOrNull()
    }

    private fun decodeTiled(bytes: ByteArray, targetMaxWidthPx: Int): LoadedFullImage? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        val safeMaxW = targetMaxWidthPx.coerceIn(1080, MAX_TILE_WIDTH)
        var sampleSize = 1
        while (origW / (sampleSize * 2) >= safeMaxW) {
            sampleSize *= 2
        }
        while (origW / sampleSize > MAX_TILE_WIDTH) {
            sampleSize *= 2
        }
        while ((origW.toLong() / sampleSize) * (origH.toLong() / sampleSize) > MAX_TOTAL_PIXELS) {
            sampleSize *= 2
        }

        val scaledH = (origH + sampleSize - 1) / sampleSize
        if (scaledH <= MAX_TILE_HEIGHT) {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
            return LoadedFullImage(
                width = origW,
                height = origH,
                tiles = listOf(ImageTile(bmp.asImageBitmap(), 0, origH, bmp.allocationByteCount))
            )
        }

        // Tall image: decode in crisp horizontal strips via BitmapRegionDecoder
        val regionTiles = runCatching {
            val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(bytes, 0, bytes.size)
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(bytes, 0, bytes.size, false)
            }
            try {
                val tiles = mutableListOf<ImageTile>()
                val step = MAX_TILE_HEIGHT * sampleSize
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                var y = 0
                while (y < origH) {
                    val bottom = min(y + step, origH)
                    val tileBmp = decoder.decodeRegion(Rect(0, y, origW, bottom), opts)
                    if (tileBmp != null) {
                        tiles += ImageTile(
                            bitmap = tileBmp.asImageBitmap(),
                            srcTop = y,
                            srcBottom = bottom,
                            byteCount = tileBmp.allocationByteCount
                        )
                    }
                    y = bottom
                }
                tiles.takeIf { it.isNotEmpty() }
            } finally {
                decoder.recycle()
            }
        }.getOrNull()

        if (regionTiles != null) {
            return LoadedFullImage(width = origW, height = origH, tiles = regionTiles)
        }

        // Fallback (e.g. GIF or format unsupported by BitmapRegionDecoder): decode then slice
        val fallbackOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val fullBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, fallbackOpts) ?: return null
        val tiles = mutableListOf<ImageTile>()
        val bmpH = fullBmp.height
        val bmpW = fullBmp.width
        var reusedFull = false
        var y = 0
        while (y < bmpH) {
            val sliceH = min(MAX_TILE_HEIGHT, bmpH - y)
            val slice = Bitmap.createBitmap(fullBmp, 0, y, bmpW, sliceH)
            if (slice === fullBmp) reusedFull = true
            val srcTop = (y.toLong() * origH / bmpH).toInt()
            val srcBottom = ((y + sliceH).toLong() * origH / bmpH).toInt()
            tiles += ImageTile(slice.asImageBitmap(), srcTop, srcBottom, slice.allocationByteCount)
            y += sliceH
        }
        if (!reusedFull) {
            fullBmp.recycle()
        }
        return LoadedFullImage(width = origW, height = origH, tiles = tiles)
    }
}

@Composable
private fun ZoomableFullscreenImage(
    primaryUrl: String?,
    thumbnailUrl: String?,
    contentDescription: String,
    isActivePage: Boolean = true,
    onImageDimensionsResolved: ((Int, Int) -> Unit)? = null,
    onSingleTap: () -> Unit,
    fallbackContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnSingleTap by rememberUpdatedState(onSingleTap)

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var loadedImage by remember(primaryUrl) { mutableStateOf<LoadedFullImage?>(null) }
    var loadFailed by remember(primaryUrl) { mutableStateOf(false) }

    val screenWidthPx = remember(context) { context.resources.displayMetrics.widthPixels }

    LaunchedEffect(primaryUrl) {
        if (primaryUrl.isNullOrBlank()) return@LaunchedEffect
        val maxW = (screenWidthPx * 2).coerceAtLeast(2160)
        loadFailed = false
        val result = LightboxImageLoader.load(
            context = context,
            primaryUrl = primaryUrl,
            fallbackUrl = thumbnailUrl,
            targetMaxWidthPx = maxW
        )
        if (result != null) {
            loadedImage = result
            onImageDimensionsResolved?.invoke(result.width, result.height)
        } else {
            loadFailed = true
        }
    }

    var scale by remember(primaryUrl) { mutableFloatStateOf(1f) }
    var posX by remember(primaryUrl) { mutableFloatStateOf(0f) }
    var posY by remember(primaryUrl) { mutableFloatStateOf(0f) }
    var activeAnimJob by remember(primaryUrl) { mutableStateOf<Job?>(null) }

    val viewW = viewSize.width.toFloat()
    val viewH = viewSize.height.toFloat()

    val img = loadedImage
    val isLongImage = remember(img, viewSize) {
        if (img == null || viewW <= 0f || viewH <= 0f) {
            false
        } else {
            val imgAspect = img.height.toFloat() / img.width.toFloat().coerceAtLeast(1f)
            val widthFitH = viewW * imgAspect
            (imgAspect >= 2.0f && widthFitH > viewH * 1.05f) ||
                (imgAspect >= 1.8f && widthFitH > viewH * 1.25f)
        }
    }

    val baseSize = remember(img, viewSize, isLongImage) {
        if (img == null || viewW <= 0f || viewH <= 0f) {
            Offset.Zero
        } else if (isLongImage) {
            Offset(viewW, viewW * (img.height.toFloat() / img.width.toFloat().coerceAtLeast(1f)))
        } else {
            val fitScale = minOf(
                viewW / img.width.toFloat().coerceAtLeast(1f),
                viewH / img.height.toFloat().coerceAtLeast(1f)
            )
            Offset(img.width * fitScale, img.height * fitScale)
        }
    }

    val baseW = baseSize.x
    val baseH = baseSize.y
    val maxScale = remember(baseSize, viewSize, isLongImage) {
        if (baseW <= 0f || baseH <= 0f || viewW <= 0f || viewH <= 0f) {
            5f
        } else if (isLongImage) {
            5f
        } else {
            maxOf(5f, (viewH / baseH) * 1.5f, (viewW / baseW) * 1.5f).coerceAtMost(8f)
        }
    }

    val currentBaseW by rememberUpdatedState(baseW)
    val currentBaseH by rememberUpdatedState(baseH)
    val currentViewW by rememberUpdatedState(viewW)
    val currentViewH by rememberUpdatedState(viewH)
    val currentMaxScale by rememberUpdatedState(maxScale)
    val currentIsLongImage by rememberUpdatedState(isLongImage)

    fun clampPosition(x: Float, y: Float, s: Float): Offset {
        val cw = currentBaseW * s
        val ch = currentBaseH * s
        val cx = if (cw <= currentViewW) (currentViewW - cw) / 2f else x.coerceIn(currentViewW - cw, 0f)
        val cy = if (ch <= currentViewH) (currentViewH - ch) / 2f else y.coerceIn(currentViewH - ch, 0f)
        return Offset(cx, cy)
    }

    fun resetToInitial() {
        activeAnimJob?.cancel()
        activeAnimJob = null
        scale = 1f
        if (currentBaseW > 0f && currentBaseH > 0f && currentViewW > 0f && currentViewH > 0f) {
            posX = if (currentIsLongImage) 0f else (currentViewW - currentBaseW) / 2f
            posY = if (currentIsLongImage) 0f else (currentViewH - currentBaseH) / 2f
        } else {
            posX = 0f
            posY = 0f
        }
    }

    LaunchedEffect(img, viewSize) {
        resetToInitial()
    }

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            resetToInitial()
        }
    }

    fun animateScaleTo(targetScale: Float, focalPoint: Offset) {
        if (currentBaseW <= 0f || currentBaseH <= 0f) return
        activeAnimJob?.cancel()
        val startScale = scale
        val startX = posX
        val startY = posY
        val imgLocalX = (focalPoint.x - startX) / startScale
        val imgLocalY = (focalPoint.y - startY) / startScale
        val rawTargetX = focalPoint.x - imgLocalX * targetScale
        val rawTargetY = focalPoint.y - imgLocalY * targetScale
        val clampedTarget = clampPosition(rawTargetX, rawTargetY, targetScale)

        activeAnimJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(1f, animationSpec = tween(240)) {
                val t = value
                scale = startScale + (targetScale - startScale) * t
                posX = startX + (clampedTarget.x - startX) * t
                posY = startY + (clampedTarget.y - startY) * t
            }
        }
    }

    fun startFling(vx: Float, vy: Float) {
        if (currentBaseW <= 0f || currentBaseH <= 0f) return
        val canFlingX = abs(vx) > 60f && currentBaseW * scale > currentViewW + 1f
        val canFlingY = abs(vy) > 60f && currentBaseH * scale > currentViewH + 1f
        if (!canFlingX && !canFlingY) return

        activeAnimJob?.cancel()
        activeAnimJob = scope.launch {
            val decay = exponentialDecay<Float>(frictionMultiplier = 1.25f)
            if (canFlingX) {
                launch {
                    var last = posX
                    AnimationState(initialValue = posX, initialVelocity = vx).animateDecay(decay) {
                        val clamped = clampPosition(value, posY, scale)
                        posX = clamped.x
                        if (clamped.x != value && abs(value - last) > 0.5f) {
                            cancelAnimation()
                        }
                        last = clamped.x
                    }
                }
            }
            if (canFlingY) {
                launch {
                    var last = posY
                    AnimationState(initialValue = posY, initialVelocity = vy).animateDecay(decay) {
                        val clamped = clampPosition(posX, value, scale)
                        posY = clamped.y
                        if (clamped.y != value && abs(value - last) > 0.5f) {
                            cancelAnimation()
                        }
                        last = clamped.y
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
            .pointerInput(primaryUrl) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    activeAnimJob?.cancel()
                    activeAnimJob = null

                    var pastTouchSlop = false
                    var lockedMode = 0 // 0=undecided, 1=handled here, 2=yield to pager
                    var accumulatedPan = Offset.Zero
                    var wasMultiTouch = false
                    val touchSlop = viewConfiguration.touchSlop
                    val velocityTracker = VelocityTracker()

                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed }) break

                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            if (currentBaseW > 0f && currentBaseH > 0f) {
                                wasMultiTouch = true
                                lockedMode = 1
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val oldScale = scale
                                    val newScale = (oldScale * zoomChange).coerceIn(0.85f, currentMaxScale)
                                    val ratio = newScale / oldScale
                                    val rawX = centroid.x - (centroid.x - posX) * ratio + panChange.x
                                    val rawY = centroid.y - (centroid.y - posY) * ratio + panChange.y
                                    scale = newScale
                                    val clamped = clampPosition(rawX, rawY, newScale)
                                    posX = clamped.x
                                    posY = clamped.y
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (pressed.size == 1 && currentBaseW > 0f && currentBaseH > 0f) {
                            val change = pressed[0]
                            val delta = change.positionChange()

                            if (wasMultiTouch) {
                                if (delta != Offset.Zero && (scale > 1.01f || currentBaseH * scale > currentViewH + 1f)) {
                                    val clamped = clampPosition(posX + delta.x, posY + delta.y, scale)
                                    posX = clamped.x
                                    posY = clamped.y
                                    change.consume()
                                }
                            } else {
                                if (!pastTouchSlop) {
                                    accumulatedPan += delta
                                    if (accumulatedPan.getDistance() > touchSlop) {
                                        pastTouchSlop = true
                                        val cw = currentBaseW * scale
                                        val ch = currentBaseH * scale
                                        val minX = currentViewW - cw
                                        val canPanInDirX = when {
                                            cw <= currentViewW + 1f -> false
                                            accumulatedPan.x > 0f -> posX < -1f
                                            accumulatedPan.x < 0f -> posX > minX + 1f
                                            else -> false
                                        }
                                        val canPanY = ch > currentViewH + 1f
                                        val isMoreHorizontal = abs(accumulatedPan.x) > abs(accumulatedPan.y)

                                        lockedMode = when {
                                            scale > 1.01f -> {
                                                if (isMoreHorizontal && !canPanInDirX) 2 else 1
                                            }
                                            canPanY -> {
                                                if (isMoreHorizontal) 2 else 1
                                            }
                                            else -> 2
                                        }

                                        if (lockedMode == 1) {
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            val clamped = clampPosition(
                                                posX + accumulatedPan.x,
                                                posY + accumulatedPan.y,
                                                scale
                                            )
                                            posX = clamped.x
                                            posY = clamped.y
                                            change.consume()
                                        }
                                    }
                                } else if (lockedMode == 1) {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (delta != Offset.Zero) {
                                        val clamped = clampPosition(posX + delta.x, posY + delta.y, scale)
                                        posX = clamped.x
                                        posY = clamped.y
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (wasMultiTouch && scale < 1f) {
                        animateScaleTo(1f, Offset(currentViewW / 2f, currentViewH / 2f))
                    } else if (lockedMode == 1 && !wasMultiTouch) {
                        val velocity = velocityTracker.calculateVelocity()
                        startFling(velocity.x, velocity.y)
                    }
                }
            }
            .pointerInput(primaryUrl) {
                detectTapGestures(
                    onTap = { latestOnSingleTap() },
                    onDoubleTap = { tapOffset ->
                        if (currentBaseW > 0f && currentBaseH > 0f) {
                            val target = if (scale > 1.05f) {
                                1f
                            } else {
                                if (currentIsLongImage) 2.5f else minOf(2.8f, currentMaxScale)
                            }
                            animateScaleTo(target, tapOffset)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        when {
            img != null && baseW > 0f && baseH > 0f -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val totalW = baseW * scale
                    val totalH = baseH * scale
                    val dstLeft = posX.roundToInt()
                    val dstWidth = totalW.roundToInt().coerceAtLeast(1)
                    val imgHFloat = img.height.toFloat().coerceAtLeast(1f)

                    for (tile in img.tiles) {
                        val topPx = posY + (tile.srcTop / imgHFloat) * totalH
                        val bottomPx = posY + (tile.srcBottom / imgHFloat) * totalH
                        if (bottomPx < -2f || topPx > size.height + 2f) continue
                        val dstTop = topPx.roundToInt()
                        val dstBottom = bottomPx.roundToInt()
                        val dstHeight = (dstBottom - dstTop).coerceAtLeast(1)
                        drawImage(
                            image = tile.bitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dstWidth, dstHeight),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            }

            !primaryUrl.isNullOrBlank() -> {
                val previewUrl = thumbnailUrl?.takeIf { it.isNotBlank() } ?: primaryUrl
                WeiboNetworkImage(
                    url = previewUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (!loadFailed) {
                    CircularProgressIndicator(
                        color = Color.White.copy(alpha = 0.85f),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            fallbackContent != null -> {
                fallbackContent()
            }
        }
    }
}

@Composable
fun GalleryLightboxOverlay(
    post: WeiboPost,
    initialIndex: Int,
    isQuoteMedia: Boolean = false,
    onIndexChanged: (Int) -> Unit,
    onSaveOriginal: () -> Unit,
    onClose: () -> Unit
) {
    val arts = if (isQuoteMedia) post.quote?.mediaArts.orEmpty() else post.mediaArts
    if (arts.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, arts.lastIndex),
        pageCount = { arts.size }
    )
    var resolvedDims by remember(post.id, isQuoteMedia) { mutableStateOf<Map<Int, Pair<Int, Int>>>(emptyMap()) }

    LaunchedEffect(pagerState.currentPage) {
        onIndexChanged(pagerState.currentPage)
    }

    val currentPage = pagerState.currentPage.coerceIn(0, arts.lastIndex)
    val currentArt = arts[currentPage]
    val exifLabel = resolvedDims[currentPage]?.let { (w, h) ->
        "${w} × ${h} · 原图"
    } ?: currentArt.exif

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen Swipeable, Zoomable & Long-Image-Scrollable Gallery
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val art = arts[page]
            val primaryUrl = art.largeImageUrl ?: art.imageUrl
            ZoomableFullscreenImage(
                primaryUrl = primaryUrl,
                thumbnailUrl = art.imageUrl,
                contentDescription = art.title,
                isActivePage = pagerState.currentPage == page,
                onImageDimensionsResolved = { w, h ->
                    resolvedDims = resolvedDims + (page to (w to h))
                },
                onSingleTap = onClose,
                fallbackContent = {
                    MediaArtTile(
                        art = art,
                        showBadge = false,
                        preferLarge = true,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }

        // Top Floating Overlay Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x4D000000))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "返回", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x4D000000))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${currentPage + 1} / ${arts.size}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x4D000000))
                    .clickable(onClick = onSaveOriginal),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Download, "保存原图", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        // Bottom Floating EXIF Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(post.author, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x38FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(exifLabel, color = Color(0xEEFFFFFF), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun SingleImageLightboxOverlay(
    url: String,
    title: String,
    subtitle: String,
    onSaveOriginal: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        ZoomableFullscreenImage(
            primaryUrl = url,
            thumbnailUrl = url,
            contentDescription = title,
            onSingleTap = onClose
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x4D000000))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "返回", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x4D000000))
                    .clickable(onClick = onSaveOriginal),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Download, "保存原图", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xAAFFFFFF), fontSize = 11.5.sp)
        }
    }
}
