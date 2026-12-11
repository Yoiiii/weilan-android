package com.weilan.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.weilan.app.data.VideoQualityOption
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.weilan.app.ui.theme.WeilanRadius
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.components.GradientAvatar
import kotlinx.coroutines.delay

private fun isDeviceOnWifi(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}

@Composable
fun VideoPlayerOverlay(
    post: WeiboPost,
    cookie: String = "",
    preferredQualityMode: String = "标清",
    onClose: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onRefreshUrl: () -> Unit = {},
    onOpenWebFallback: (String, String) -> Unit = { _, _ -> }
) {
    val isQuotedVideo = post.videoMeta == null && post.quote?.videoMeta != null
    val video = post.videoMeta ?: post.quote?.videoMeta ?: return
    val videoAuthor = if (isQuotedVideo) {
        post.quote?.author?.removePrefix("@")?.ifBlank { "原博主" } ?: post.author
    } else {
        post.author
    }
    val videoAvatarUrl = if (isQuotedVideo) post.quote?.avatarUrl else post.avatarUrl
    val videoAvatarChar = videoAuthor.firstOrNull()?.toString() ?: post.avatarChar
    val context = LocalContext.current
    val activity = context as? Activity
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Build available quality list (highest -> lowest)
    val qualityList = remember(video.qualityUrls, video.streamUrl) {
        when {
            video.qualityUrls.isNotEmpty() -> video.qualityUrls
            !video.streamUrl.isNullOrBlank() -> listOf(VideoQualityOption("高清", video.streamUrl))
            else -> emptyList()
        }
    }
    val onWifi = remember { isDeviceOnWifi(context) }
    val initialQualityIdx = remember(qualityList, onWifi, preferredQualityMode) {
        if (qualityList.isEmpty()) 0
        else if (onWifi) 0 // Wi-Fi 默认最高清
        else when (preferredQualityMode) {
            "超清 1080P" -> 0
            "高清 720P" -> qualityList.indexOfFirst { it.label == "720P" || it.label == "高清" }.takeIf { it >= 0 } ?: 0
            else -> qualityList.lastIndex // 移动网络默认标清省流
        }
    }
    var selectedQualityIdx by remember(post.id, qualityList.size) { mutableIntStateOf(initialQualityIdx) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }
    var pendingSeekMs by remember { mutableIntStateOf(0) }

    val activeQuality = qualityList.getOrNull(selectedQualityIdx.coerceIn(0, (qualityList.size - 1).coerceAtLeast(0)))

    var playing by remember { mutableStateOf(true) }
    var muted by remember { mutableStateOf(false) }
    val speeds = listOf(1.0f, 1.5f, 2.0f)
    var speedIdx by remember { mutableIntStateOf(0) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retriedFresh by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var boundUrl by remember { mutableStateOf<String?>(null) }
    var boundNonce by remember { mutableIntStateOf(-1) }

    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var seekFeedbackIsRight by remember { mutableStateOf(true) }

    val videoHeaders = remember(cookie) {
        buildMap {
            put("Referer", "https://m.weibo.cn/")
            put(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            if (cookie.isNotBlank()) put("Cookie", cookie)
        }
    }

    // Restore default orientation & stop playback when leaving video player
    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(750)
            seekFeedback = null
        }
    }

    LaunchedEffect(videoViewRef, isPrepared, playing, isDragging) {
        while (true) {
            val vv = videoViewRef
            if (vv != null && isPrepared && !isDragging) {
                val dur = vv.duration
                if (dur > 0) durationMs = dur
                val cur = vv.currentPosition
                if (cur >= 0) positionMs = cur
            }
            delay(250)
        }
    }

    LaunchedEffect(muted, speedIdx, mediaPlayerRef, isPrepared) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            val vol = if (muted) 0f else 1f
            mp.setVolume(vol, vol)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mp.isPlaying) {
                mp.playbackParams = mp.playbackParams.setSpeed(speeds[speedIdx])
            }
        }
    }

    fun seekBy(deltaMs: Int) {
        val vv = videoViewRef ?: return
        if (!isPrepared) return
        val dur = if (durationMs > 0) durationMs else vv.duration
        if (dur <= 0) return
        val target = (vv.currentPosition + deltaMs).coerceIn(0, dur)
        vv.seekTo(target)
        positionMs = target
        seekFeedbackIsRight = deltaMs > 0
        seekFeedback = if (deltaMs > 0) "+10s" else "-10s"
    }

    val currentStreamUrl = activeQuality?.url ?: video.streamUrl
    val webFallbackUrl = video.pageUrl ?: "https://m.weibo.cn/detail/${post.rawMid}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!currentStreamUrl.isNullOrBlank()) {
            AndroidView(
                modifier = if (isLandscape) {
                    Modifier.fillMaxHeight().align(Alignment.Center)
                } else {
                    Modifier.fillMaxWidth().align(Alignment.Center)
                },
                factory = { ctx ->
                    VideoView(ctx).apply {
                        videoViewRef = this
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            isPrepared = true
                            isBuffering = false
                            errorMessage = null
                            mp.isLooping = true
                            durationMs = mp.duration.coerceAtLeast(0)
                            if (pendingSeekMs > 0 && pendingSeekMs < durationMs) {
                                runCatching { mp.seekTo(pendingSeekMs) }
                                positionMs = pendingSeekMs
                                pendingSeekMs = 0
                            }
                            val vol = if (muted) 0f else 1f
                            runCatching { mp.setVolume(vol, vol) }
                            if (playing) mp.start()
                        }
                        setOnInfoListener { _, what, _ ->
                            when (what) {
                                MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                                MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> isBuffering = false
                            }
                            false
                        }
                        setOnErrorListener { _, what, extra ->
                            isPrepared = false
                            isBuffering = false
                            if (!retriedFresh) {
                                retriedFresh = true
                                isBuffering = true
                                onRefreshUrl()
                            } else {
                                errorMessage = "视频播放失败 ($what/$extra)"
                            }
                            true
                        }
                        boundUrl = currentStreamUrl
                        boundNonce = reloadNonce
                        isPrepared = false
                        isBuffering = true
                        setVideoURI(Uri.parse(currentStreamUrl), videoHeaders)
                    }
                },
                update = { vv ->
                    videoViewRef = vv
                    if (boundUrl != currentStreamUrl || boundNonce != reloadNonce) {
                        boundUrl = currentStreamUrl
                        boundNonce = reloadNonce
                        isPrepared = false
                        isBuffering = true
                        errorMessage = null
                        runCatching { vv.stopPlayback() }
                        vv.setVideoURI(Uri.parse(currentStreamUrl), videoHeaders)
                    } else if (isPrepared) {
                        if (playing && !vv.isPlaying) vv.start()
                        else if (!playing && vv.isPlaying) vv.pause()
                    }
                }
            )
        } else {
            LaunchedEffect(Unit) {
                if (!retriedFresh) {
                    retriedFresh = true
                    onRefreshUrl()
                }
            }
        }

        // Gesture Layer: Single tap play/pause, Left/Right double tap -10s/+10s
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isPrepared) {
                    detectTapGestures(
                        onTap = { if (isPrepared) playing = !playing },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) seekBy(-10_000) else seekBy(10_000)
                        }
                    )
                }
        )

        if (isBuffering && errorMessage == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(34.dp)
                )
                Text("正在加载视频…", color = Color(0xCCFFFFFF), fontSize = 12.sp)
            }
        }

        if (errorMessage != null || (currentStreamUrl.isNullOrBlank() && retriedFresh && !isBuffering)) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = errorMessage ?: "未能获取到直链视频流",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable {
                                errorMessage = null
                                isBuffering = true
                                reloadNonce++
                                onRefreshUrl()
                            }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("重试播放", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFE11D48))
                            .clickable { onOpenWebFallback(webFallbackUrl, video.title) }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("网页播放", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (!playing && isPrepared && errorMessage == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
                    .border(1.dp, Color(0x44FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, "继续播放", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }

        AnimatedVisibility(
            visible = seekFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekFeedbackIsRight) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 36.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(WeilanRadius.PillShape)
                    .background(Color(0x99000000))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (seekFeedbackIsRight) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(seekFeedback.orEmpty(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = if (isLandscape) 24.dp else 16.dp, vertical = if (isLandscape) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x55000000))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (qualityList.isNotEmpty()) {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x55000000))
                                .clickable { qualityMenuExpanded = true }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = activeQuality?.label ?: "清晰度",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        DropdownMenu(
                            expanded = qualityMenuExpanded,
                            onDismissRequest = { qualityMenuExpanded = false },
                            containerColor = Color(0xEE181B22),
                            shape = WeilanRadius.SheetShape
                        ) {
                            qualityList.forEachIndexed { idx, opt ->
                                val isSelected = idx == selectedQualityIdx
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = opt.label,
                                                color = if (isSelected) Color(0xFFFB7185) else Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                            if (idx == 0 && onWifi) {
                                                Text(
                                                    text = "Wi-Fi 优选",
                                                    color = Color(0x99FFFFFF),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color(0xFFFB7185),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        qualityMenuExpanded = false
                                        if (idx != selectedQualityIdx) {
                                            pendingSeekMs = positionMs
                                            selectedQualityIdx = idx
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x55000000))
                        .clickable {
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ScreenRotation, "切换横竖屏", tint = Color.White, modifier = Modifier.size(17.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x55000000))
                        .clickable { speedIdx = (speedIdx + 1) % speeds.size }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text("${speeds[speedIdx]}x", color = Color.White, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x55000000))
                        .clickable { muted = !muted }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(if (muted) "已静音" else "声音开", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // Bottom Controls (works identically & cleanly in both Portrait and Landscape!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                .navigationBarsPadding()
                .padding(
                    horizontal = if (isLandscape) 24.dp else 16.dp,
                    vertical = if (isLandscape) 8.dp else 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientAvatar(
                            char = videoAvatarChar,
                            startColor = post.avatarStart,
                            endColor = post.avatarEnd,
                            size = if (isLandscape) 26.dp else 30.dp,
                            avatarUrl = videoAvatarUrl
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = videoAuthor,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = video.title,
                        color = Color(0xEEFFFFFF),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = if (isLandscape) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Like & Comment buttons aligned cleanly with title right above the slim progress bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                            .clickable(onClick = onLikeClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (post.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "赞",
                                tint = if (post.liked) Color(0xFFFB7185) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("${post.likes}", color = Color.White, fontSize = 8.5.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x66000000))
                            .clickable(onClick = onCommentClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.ChatBubbleOutline, "评论", tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("${post.commentsCount}", color = Color.White, fontSize = 8.5.sp)
                        }
                    }
                }
            }

            // Custom Slim Progress Bar + Draggable Expanding Dot
            val safeDuration = durationMs.coerceAtLeast(1)
            val progress = if (isDragging) dragFraction else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
            val displayMs = if (isDragging) (dragFraction * durationMs).toInt() else positionMs

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(formatMs(displayMs), color = Color(0xCCFFFFFF), fontSize = 10.5.sp)
                SlimVideoProgressBar(
                    progress = progress,
                    isDragging = isDragging,
                    onDragStart = { frac ->
                        isDragging = true
                        dragFraction = frac
                    },
                    onDrag = { frac ->
                        dragFraction = frac
                    },
                    onDragEnd = { frac ->
                        val target = (frac * durationMs).toInt().coerceIn(0, durationMs)
                        videoViewRef?.seekTo(target)
                        positionMs = target
                        isDragging = false
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (durationMs > 0) formatMs(durationMs) else video.duration,
                    color = Color(0xCCFFFFFF),
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
private fun SlimVideoProgressBar(
    progress: Float,
    isDragging: Boolean,
    onDragStart: (Float) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackHeight by animateDpAsState(if (isDragging) 4.5.dp else 2.5.dp, label = "trackHeight")
    val thumbRadius by animateDpAsState(if (isDragging) 7.dp else 4.dp, label = "thumbRadius")

    Box(
        modifier = modifier
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onDragEnd(frac)
                }
            }
            .pointerInput(Unit) {
                var latestFrac = progress
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        latestFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onDragStart(latestFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onDrag(latestFrac)
                    },
                    onDragEnd = { onDragEnd(latestFrac) },
                    onDragCancel = { onDragEnd(latestFrac) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
            val cy = size.height / 2f
            val trackH = trackHeight.toPx()
            val radius = trackH / 2f
            val activeW = (size.width * progress.coerceIn(0f, 1f))

            // Inactive slim track
            drawRoundRect(
                color = Color(0x45FFFFFF),
                topLeft = Offset(0f, cy - radius),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(radius, radius)
            )
            // Active slim track
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, cy - radius),
                size = Size(activeW, trackH),
                cornerRadius = CornerRadius(radius, radius)
            )
            // Expanding glow halo when dragging
            if (isDragging) {
                drawCircle(
                    color = Color(0x40FFFFFF),
                    radius = (thumbRadius + 4.dp).toPx(),
                    center = Offset(activeW, cy)
                )
            }
            // Crisp white thumb dot
            drawCircle(
                color = Color.White,
                radius = thumbRadius.toPx(),
                center = Offset(activeW, cy)
            )
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
