package com.weilan.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.weilan.app.data.ArtScene
import com.weilan.app.data.InlineLink
import com.weilan.app.data.MediaArt
import com.weilan.app.data.QuotePost
import com.weilan.app.data.VerifiedBadgeType
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.LocalWeilanPrefs
import com.weilan.app.ui.theme.WeilanRadius

private val TOPIC_OR_MENTION_REGEX = Regex("(#[^#\\n]{1,40}#|@[\\u4e00-\\u9fa5A-Za-z0-9_\\-]{1,30})")
private val RAW_URL_REGEX = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+")

val LocalOpenInAppUrl = staticCompositionLocalOf<(String, String) -> Unit> { { _, _ -> } }
val LocalPreferOriginalImage = staticCompositionLocalOf { true }

@Composable
fun WeiboNetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center
) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            .addHeader("Referer", "https://m.weibo.cn/")
            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier
    )
}

@Composable
fun GradientAvatar(
    char: String,
    startColor: Color,
    endColor: Color,
    size: Dp = 38.dp,
    cornerRadius: Dp? = null,
    avatarUrl: String? = null,
    isLive: Boolean = false
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val shape = when {
        cornerRadius != null -> RoundedCornerShape(cornerRadius)
        prefs.avatarShapeSquare -> WeilanRadius.InnerShape
        else -> WeilanRadius.PillShape
    }
    val liveBrush = Brush.linearGradient(listOf(Color(0xFFFF2D55), Color(0xFFFF6B35)))

    Box(contentAlignment = Alignment.Center) {
        if (isLive) {
            val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
            val ringScale by infiniteTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = 1.16f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "liveRingScale"
            )
            Box(
                modifier = Modifier
                    .size(size + 5.dp)
                    .scale(ringScale)
                    .border(2.dp, liveBrush, shape)
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .let {
                    if (isLive) it.border(1.8.dp, liveBrush, shape)
                    else it.border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, shape)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = char,
                color = Color.White,
                fontSize = (size.value * 0.38f).sp,
                fontWeight = FontWeight.Bold
            )
            if (!avatarUrl.isNullOrBlank()) {
                WeiboNetworkImage(
                    url = avatarUrl,
                    contentDescription = char,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (isLive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clip(WeilanRadius.MicroShape)
                    .background(liveBrush)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "直播中",
                    color = Color.White,
                    fontSize = 7.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun UserBadgesRow(
    verifiedBadge: VerifiedBadgeType,
    vipLevel: Int,
    isSvip: Boolean
) {
    if (verifiedBadge != VerifiedBadgeType.NONE) {
        val badgeColor = when (verifiedBadge) {
            VerifiedBadgeType.RED_V -> Color(0xFFEF4444)
            VerifiedBadgeType.BLUE_V -> Color(0xFF2563EB)
            VerifiedBadgeType.YELLOW_V -> Color(0xFFF59E0B)
            VerifiedBadgeType.NONE -> Color.Transparent
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "认证标识",
            tint = badgeColor,
            modifier = Modifier.size(14.5.dp)
        )
    }
    if (vipLevel > 0) {
        val bgColor = if (isSvip) Color(0x26EF4444) else Color(0x26F59E0B)
        val txtColor = if (isSvip) Color(0xFFEF4444) else Color(0xFFD97706)
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(WeilanRadius.MicroShape)
                .background(bgColor)
                .padding(horizontal = 4.5.dp, vertical = 0.5.dp)
        ) {
            Text(
                text = if (isSvip) "SVIP$vipLevel" else "VIP$vipLevel",
                color = txtColor,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun RichWeiboText(
    text: String,
    inlineLinks: List<InlineLink> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val openInAppUrl = LocalOpenInAppUrl.current

    // Collect non-overlapping token spans (inlineLinks, raw URLs, #topic#, @mention)
    data class SpanToken(val start: Int, val end: Int, val url: String?)

    val tokens = mutableListOf<SpanToken>()
    fun tryAdd(start: Int, end: Int, url: String?) {
        if (start >= end) return
        if (tokens.none { start < it.end && end > it.start }) {
            tokens += SpanToken(start, end, url)
        }
    }

    // 1. Extracted HTML links (e.g. "网页链接", "xxx的微博视频", "查看图片")
    for (link in inlineLinks) {
        if (link.label.isBlank()) continue
        var searchFrom = 0
        while (searchFrom < text.length) {
            val idx = text.indexOf(link.label, searchFrom)
            if (idx < 0) break
            tryAdd(idx, idx + link.label.length, link.url)
            searchFrom = idx + link.label.length
        }
    }
    // 2. Raw https:// URLs in text
    for (m in RAW_URL_REGEX.findAll(text)) {
        tryAdd(m.range.first, m.range.last + 1, m.value)
    }
    // 3. #Topic# & @Mention
    for (m in TOPIC_OR_MENTION_REGEX.findAll(text)) {
        tryAdd(m.range.first, m.range.last + 1, null)
    }
    tokens.sortBy { it.start }

    val linkStyle = TextLinkStyles(
        style = SpanStyle(
            color = colors.accentText,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline
        )
    )

    val annotated = buildAnnotatedString {
        var lastIndex = 0
        for (tok in tokens) {
            if (tok.start > lastIndex) {
                append(text.substring(lastIndex, tok.start))
            }
            val slice = text.substring(tok.start, tok.end)
            if (tok.url != null) {
                val targetUrl = tok.url
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "URL",
                        styles = linkStyle,
                        linkInteractionListener = {
                            openInAppUrl(targetUrl, slice)
                        }
                    )
                ) {
                    append(slice)
                }
            } else {
                withStyle(SpanStyle(color = colors.accentText, fontWeight = FontWeight.Medium)) {
                    append(slice)
                }
            }
            lastIndex = tok.end
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }

    Text(
        text = annotated,
        color = colors.textPrimary,
        fontSize = prefs.effectiveBodySize,
        lineHeight = prefs.effectiveLineHeight,
        modifier = modifier
    )
}

@Composable
fun MediaArtTile(
    art: MediaArt,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
    preferLarge: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    useNeutralBg: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val useOriginal = preferLarge || LocalPreferOriginalImage.current
    val targetUrl = if (useOriginal) (art.largeImageUrl ?: art.imageUrl) else (art.imageUrl ?: art.largeImageUrl)
    Box(
        modifier = modifier
            .let {
                if (useNeutralBg) it.background(colors.surface2)
                else it.background(Brush.linearGradient(listOf(art.startColor, art.midColor, art.endColor)))
            }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    ) {
        if (!targetUrl.isNullOrBlank()) {
            WeiboNetworkImage(
                url = targetUrl,
                contentDescription = art.title,
                contentScale = contentScale,
                alignment = alignment,
                modifier = Modifier.fillMaxSize()
            )
            if (prefs.isDark && prefs.dimImageInDark) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)))
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (art.scene) {
                ArtScene.SUNSET -> {
                    drawCircle(
                        color = Color(0xDDFEF08A),
                        radius = minOf(w, h) * 0.16f,
                        center = Offset(w * 0.72f, h * 0.34f)
                    )
                    val path = Path().apply {
                        moveTo(0f, h * 0.66f)
                        quadraticTo(w * 0.35f, h * 0.56f, w * 0.65f, h * 0.68f)
                        lineTo(w, h * 0.62f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path, color = Color(0x880F172A))
                }
                ArtScene.WAVE -> {
                    drawCircle(
                        color = Color(0xAAE0F2FE),
                        radius = minOf(w, h) * 0.08f,
                        center = Offset(w * 0.28f, h * 0.28f)
                    )
                    val path = Path().apply {
                        moveTo(0f, h * 0.68f)
                        quadraticTo(w * 0.5f, h * 0.50f, w, h * 0.65f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path, color = Color(0x75020617))
                }
                ArtScene.CITY -> {
                    drawRect(Color(0x880F172A), Offset(w * 0.10f, h * 0.45f), androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.55f))
                    drawRect(Color(0x990F172A), Offset(w * 0.28f, h * 0.30f), androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.70f))
                    drawRect(Color(0x800F172A), Offset(w * 0.50f, h * 0.52f), androidx.compose.ui.geometry.Size(w * 0.16f, h * 0.48f))
                    drawRect(Color(0x900F172A), Offset(w * 0.70f, h * 0.38f), androidx.compose.ui.geometry.Size(w * 0.20f, h * 0.62f))
                }
                ArtScene.MOUNTAIN -> {
                    val p1 = Path().apply {
                        moveTo(0f, h)
                        lineTo(w * 0.35f, h * 0.40f)
                        lineTo(w * 0.72f, h)
                        close()
                    }
                    val p2 = Path().apply {
                        moveTo(w * 0.38f, h)
                        lineTo(w * 0.74f, h * 0.32f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(p1, color = Color(0x88042F2E))
                    drawPath(p2, color = Color(0x770F172A))
                }
                ArtScene.ARCH -> {
                    val beam = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.65f, 0f)
                        lineTo(w * 0.38f, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(beam, color = Color(0x28FFFFFF))
                    drawRect(Color(0x3809090B), Offset(w * 0.72f, h * 0.16f), androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.84f))
                }
            }
        }
        }
        if (showBadge && art.badge.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(WeilanRadius.MicroShape)
                    .background(Color(0x80000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = art.badge,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

@Composable
fun BentoMediaGrid(
    mediaArts: List<MediaArt>,
    onImageClick: (Int) -> Unit
) {
    if (mediaArts.isEmpty()) return
    val colors = LocalWeilanColors.current
    val singleShape = WeilanRadius.InnerShape
    val tileShape = WeilanRadius.MicroShape
    when {
        mediaArts.size == 1 -> {
            val art = mediaArts[0]
            if (art.isLongImage) {
                MediaArtTile(
                    art = art,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    useNeutralBg = true,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(270.dp)
                        .clip(singleShape)
                        .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, singleShape),
                    onClick = { onImageClick(0) }
                )
            } else {
                val hasGeo = art.width > 0 && art.height > 0
                val ratio = if (hasGeo) art.width.toFloat() / art.height.toFloat() else 0f
                val singleModifier = when {
                    hasGeo && ratio >= 1f -> Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio.coerceIn(1f, 2.5f))
                    hasGeo && ratio < 1f -> Modifier
                        .fillMaxWidth(if (ratio < 0.72f) 0.72f else 0.85f)
                        .aspectRatio(ratio.coerceIn(0.45f, 1f))
                    else -> Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 340.dp)
                }
                MediaArtTile(
                    art = art,
                    contentScale = ContentScale.Fit,
                    useNeutralBg = true,
                    modifier = singleModifier
                        .clip(singleShape)
                        .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, singleShape),
                    onClick = { onImageClick(0) }
                )
            }
        }
        mediaArts.size == 2 || mediaArts.size == 4 -> {
            val rows = mediaArts.chunked(2)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEachIndexed { cIdx, art ->
                            val index = rIdx * 2 + cIdx
                            MediaArtTile(
                                art = art,
                                contentScale = ContentScale.Crop,
                                alignment = if (art.isLongImage) Alignment.TopCenter else Alignment.Center,
                                useNeutralBg = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(if (mediaArts.size == 2) 0.95f else 1.15f)
                                    .clip(tileShape)
                                    .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, tileShape),
                                onClick = { onImageClick(index) }
                            )
                        }
                    }
                }
            }
        }
        else -> {
            val rows = mediaArts.take(9).chunked(3)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEachIndexed { cIdx, art ->
                            val index = rIdx * 3 + cIdx
                            MediaArtTile(
                                art = art,
                                contentScale = ContentScale.Crop,
                                alignment = if (art.isLongImage) Alignment.TopCenter else Alignment.Center,
                                useNeutralBg = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(tileShape)
                                    .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, tileShape),
                                onClick = { onImageClick(index) }
                            )
                        }
                        repeat(3 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuotePostBlock(
    quote: QuotePost,
    onQuoteClick: () -> Unit = {},
    onImageClick: (Int) -> Unit,
    onExpandClick: () -> Unit = {},
    onVideoClick: () -> Unit = {}
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    // Subtle, light tonal background — clearly distinct without looking heavy gray
    val quoteBg = if (prefs.isDark) Color(0xFF161920) else Color(0xFFF7F8FA)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WeilanRadius.InnerShape)
            .background(quoteBg)
            .border(0.8.dp, colors.border, WeilanRadius.InnerShape)
            .clickable(onClick = onQuoteClick)
            .animateContentSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(quote.author, color = colors.accentText, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(quote.displayTime(), color = colors.textTertiary, fontSize = 11.sp)
        }

        if (quote.text.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RichWeiboText(text = quote.text, inlineLinks = quote.inlineLinks)
                if (quote.isLongText && !quote.isExpanded) {
                    Text(
                        text = "查看全文",
                        color = colors.accentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(WeilanRadius.MicroShape)
                            .clickable(onClick = onExpandClick)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    )
                }
            }
        }

        if (quote.mediaArts.isNotEmpty()) {
            BentoMediaGrid(mediaArts = quote.mediaArts, onImageClick = onImageClick)
        }

        quote.videoMeta?.let { video ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .clip(WeilanRadius.InnerShape)
                    .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, WeilanRadius.InnerShape)
                    .background(Brush.linearGradient(listOf(video.startColor, video.endColor)))
                    .clickable(onClick = onVideoClick)
            ) {
                if (!video.coverUrl.isNullOrBlank()) {
                    WeiboNetworkImage(
                        url = video.coverUrl,
                        contentDescription = video.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x78000000))
                        .border(1.dp, Color(0x44FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, "播放视频", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA6000000))))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = video.title,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(video.duration, color = Color.White, fontSize = 10.5.sp)
                }
            }
        }
    }
}

@Composable
fun WeiboVideoPreviewCard(
    video: com.weilan.app.data.VideoMeta,
    onClick: () -> Unit,
    height: Dp = 180.dp
) {
    val colors = LocalWeilanColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(WeilanRadius.InnerShape)
            .border(WeilanRadius.MediaStrokeWidth, colors.mediaStroke, WeilanRadius.InnerShape)
            .background(Brush.linearGradient(listOf(video.startColor, video.endColor)))
            .clickable(onClick = onClick)
    ) {
        if (!video.coverUrl.isNullOrBlank()) {
            WeiboNetworkImage(
                url = video.coverUrl,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0x78000000))
                .border(1.dp, Color(0x44FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "播放视频",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA6000000))))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = video.title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(WeilanRadius.MicroShape)
                    .background(Color(0x88000000))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(video.duration, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun WeiboArticlePreviewCard(
    article: com.weilan.app.data.ArticleCard
) {
    val colors = LocalWeilanColors.current
    val openInAppUrl = LocalOpenInAppUrl.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WeilanRadius.InnerShape)
            .background(colors.surface2)
            .border(1.dp, colors.border, WeilanRadius.InnerShape)
            .let { mod ->
                if (!article.url.isNullOrBlank()) {
                    mod.clickable { openInAppUrl(article.url, article.title) }
                } else mod
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(article.tag, color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(article.title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(article.summary, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeiboPostCard(
    post: WeiboPost,
    onPostClick: () -> Unit,
    onQuoteClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onExpandText: () -> Unit = {},
    onExpandQuoteText: () -> Unit = {},
    onImageClick: (Int) -> Unit,
    onQuoteImageClick: (Int) -> Unit = {},
    onVideoClick: () -> Unit,
    onLikeClick: () -> Unit,
    onRepostClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onMoreClick: () -> Unit,
    requireLongPressLike: Boolean = false,
    onLongPressHint: () -> Unit = {}
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val isCard = prefs.layoutStyle == FeedLayoutStyle.CARD

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPostClick)
                .animateContentSize()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // Author Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.clickable(onClick = onAvatarClick)) {
                        GradientAvatar(
                            char = post.avatarChar,
                            startColor = post.avatarStart,
                            endColor = post.avatarEnd,
                            size = 38.dp,
                            avatarUrl = post.avatarUrl,
                            isLive = post.isLive
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    val tightAuthorStyle = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.author,
                                color = if (prefs.nameFollowAccent) colors.accentText else colors.textPrimary,
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = tightAuthorStyle,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            UserBadgesRow(
                                verifiedBadge = post.verifiedBadge,
                                vipLevel = post.vipLevel,
                                isSvip = post.isSvip
                            )
                        }
                        Text(
                            text = "${post.displayTime()} · ${post.source}",
                            color = colors.textTertiary,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tightAuthorStyle
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "更多",
                    tint = colors.textTertiary,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoreClick)
                        .padding(4.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (prefs.leftIndentBody) 48.dp else 0.dp)
            ) {
                RichWeiboText(text = post.text, inlineLinks = post.inlineLinks)
                if (post.isLongText && !post.isExpanded) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "查看全文",
                        color = colors.accentText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(WeilanRadius.MicroShape)
                            .clickable(onClick = onExpandText)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    )
                }

                // Media Grid
                if (post.mediaArts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    BentoMediaGrid(mediaArts = post.mediaArts, onImageClick = onImageClick)
                }

                // Video Preview Card
                post.videoMeta?.let { video ->
                    Spacer(Modifier.height(10.dp))
                    WeiboVideoPreviewCard(video = video, onClick = onVideoClick)
                }

                // Deep Article Preview Card
                post.articleCard?.let { article ->
                    Spacer(Modifier.height(10.dp))
                    WeiboArticlePreviewCard(article = article)
                }

                // Tonal Nested Quote Card (full text + images + video)
                post.quote?.let { quote ->
                    Spacer(Modifier.height(10.dp))
                    QuotePostBlock(
                        quote = quote,
                        onQuoteClick = onQuoteClick,
                        onImageClick = onQuoteImageClick,
                        onExpandClick = onExpandQuoteText,
                        onVideoClick = onVideoClick
                    )
                }
            }

            if (prefs.showActionButtons) {
                Spacer(Modifier.height(12.dp))

                // Minimal Action Row
                val likeScale by animateFloatAsState(
                    targetValue = if (post.liked) 1.15f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "likeScale"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(WeilanRadius.InnerShape)
                            .clickable(onClick = onRepostClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Repeat, "转发", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${post.reposts}", color = colors.textTertiary, fontSize = 12.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(WeilanRadius.InnerShape)
                            .clickable(onClick = onPostClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, "评论", tint = colors.textTertiary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${post.commentsCount}", color = colors.textTertiary, fontSize = 12.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(WeilanRadius.InnerShape)
                            .combinedClickable(
                                onClick = {
                                    if (requireLongPressLike) onLongPressHint() else onLikeClick()
                                },
                                onLongClick = { onLikeClick() }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (post.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "赞",
                            tint = if (post.liked) colors.accent else colors.textTertiary,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(likeScale)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${post.likes}",
                            color = if (post.liked) colors.accent else colors.textTertiary,
                            fontSize = 12.sp
                        )
                    }

                    if (prefs.showBookmarkButton) {
                        Icon(
                            imageVector = if (post.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "收藏",
                            tint = if (post.bookmarked) colors.accent else colors.textTertiary,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBookmarkClick)
                                .padding(5.dp)
                        )
                    }
                }
            }
        }
    }

    if (isCard) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WeilanRadius.CardHorizontalMargin, vertical = 4.dp),
            shape = WeilanRadius.CardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            content()
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            content()
            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
        }
    }
}
