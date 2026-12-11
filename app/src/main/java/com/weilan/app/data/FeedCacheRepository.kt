package com.weilan.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class CachedInlineLink(
    val label: String,
    val url: String
)

@Serializable
private data class CachedMediaArt(
    val title: String,
    val exif: String,
    val badge: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val startColor: Long,
    val midColor: Long,
    val endColor: Long,
    val scene: String = ArtScene.ARCH.name,
    val imageUrl: String? = null,
    val largeImageUrl: String? = null
)

@Serializable
private data class CachedVideoQualityOption(
    val label: String,
    val url: String
)

@Serializable
private data class CachedVideoMeta(
    val title: String,
    val duration: String,
    val views: String,
    val startColor: Long,
    val endColor: Long,
    val coverUrl: String? = null,
    val streamUrl: String? = null,
    val pageUrl: String? = null,
    val qualityUrls: List<CachedVideoQualityOption> = emptyList()
)

@Serializable
private data class CachedArticleCard(
    val tag: String,
    val title: String,
    val summary: String,
    val url: String? = null
)

@Serializable
private data class CachedQuotePost(
    val rawMid: String = "",
    val authorUid: String = "",
    val author: String,
    val avatarUrl: String? = null,
    val time: String,
    val createdAtEpoch: Long = 0L,
    val text: String,
    val inlineLinks: List<CachedInlineLink> = emptyList(),
    val isLongText: Boolean = false,
    val isExpanded: Boolean = false,
    val mediaArts: List<CachedMediaArt> = emptyList(),
    val videoMeta: CachedVideoMeta? = null
)

@Serializable
private data class CachedWeiboPost(
    val id: Long,
    val rawMid: String,
    val authorUid: String = "",
    val author: String,
    val avatarChar: String,
    val avatarStart: Long,
    val avatarEnd: Long,
    val avatarUrl: String? = null,
    val verified: Boolean = false,
    val verifiedBadge: String = VerifiedBadgeType.NONE.name,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val isLive: Boolean = false,
    val liveRoomUrl: String? = null,
    val time: String,
    val createdAtEpoch: Long = 0L,
    val source: String,
    val text: String,
    val inlineLinks: List<CachedInlineLink> = emptyList(),
    val isLongText: Boolean = false,
    val isExpanded: Boolean = false,
    val mediaArts: List<CachedMediaArt> = emptyList(),
    val videoMeta: CachedVideoMeta? = null,
    val articleCard: CachedArticleCard? = null,
    val quote: CachedQuotePost? = null,
    val likes: Int = 0,
    val reposts: Int = 0,
    val commentsCount: Int = 0,
    val liked: Boolean = false,
    val bookmarked: Boolean = false
)

@Serializable
private data class CachedFeedPayload(
    val posts: List<CachedWeiboPost> = emptyList(),
    val nextMaxId: String? = null,
    val savedAtMs: Long = 0L
)

data class LoadedFeedCache(
    val posts: List<WeiboPost>,
    val nextMaxId: String?
)

class FeedCacheRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val cacheFile: File
        get() = File(context.filesDir, "feed_timeline_cache.json")

    suspend fun load(): LoadedFeedCache? = withContext(Dispatchers.IO) {
        runCatching {
            val file = cacheFile
            if (!file.exists() || file.length() == 0L) return@withContext null
            val raw = file.readText(Charsets.UTF_8)
            val payload = json.decodeFromString<CachedFeedPayload>(raw)
            if (payload.posts.isEmpty()) return@withContext null
            LoadedFeedCache(
                posts = payload.posts.map { it.toModel() },
                nextMaxId = payload.nextMaxId
            )
        }.getOrNull()
    }

    suspend fun save(posts: List<WeiboPost>, nextMaxId: String?) = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = posts.take(MAX_CACHED_POSTS).map { it.toCache() }
            val payload = CachedFeedPayload(
                posts = trimmed,
                nextMaxId = nextMaxId,
                savedAtMs = System.currentTimeMillis()
            )
            val tmp = File(context.filesDir, "feed_timeline_cache.json.tmp")
            tmp.writeText(json.encodeToString(payload), Charsets.UTF_8)
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }

    private fun WeiboPost.toCache() = CachedWeiboPost(
        id = id,
        rawMid = rawMid,
        authorUid = authorUid,
        author = author,
        avatarChar = avatarChar,
        avatarStart = avatarStart.value.toLong(),
        avatarEnd = avatarEnd.value.toLong(),
        avatarUrl = avatarUrl,
        verified = verified,
        verifiedBadge = verifiedBadge.name,
        vipLevel = vipLevel,
        isSvip = isSvip,
        isLive = isLive,
        liveRoomUrl = liveRoomUrl,
        time = time,
        createdAtEpoch = createdAtEpoch,
        source = source,
        text = text,
        inlineLinks = inlineLinks.map { CachedInlineLink(it.label, it.url) },
        isLongText = isLongText,
        isExpanded = isExpanded,
        mediaArts = mediaArts.map { it.toCache() },
        videoMeta = videoMeta?.toCache(),
        articleCard = articleCard?.let { CachedArticleCard(it.tag, it.title, it.summary, it.url) },
        quote = quote?.toCache(),
        likes = likes,
        reposts = reposts,
        commentsCount = commentsCount,
        liked = liked,
        bookmarked = bookmarked
    )

    private fun CachedWeiboPost.toModel() = WeiboPost(
        id = id,
        rawMid = rawMid,
        authorUid = authorUid,
        author = author,
        avatarChar = avatarChar,
        avatarStart = Color(avatarStart.toULong()),
        avatarEnd = Color(avatarEnd.toULong()),
        avatarUrl = avatarUrl,
        verified = verified,
        verifiedBadge = runCatching { VerifiedBadgeType.valueOf(verifiedBadge) }.getOrDefault(VerifiedBadgeType.NONE),
        vipLevel = vipLevel,
        isSvip = isSvip,
        isLive = isLive,
        liveRoomUrl = liveRoomUrl,
        time = time,
        createdAtEpoch = createdAtEpoch,
        source = source,
        text = text,
        inlineLinks = inlineLinks.map { InlineLink(it.label, it.url) },
        isLongText = isLongText,
        isExpanded = isExpanded,
        mediaArts = mediaArts.map { it.toModel() },
        videoMeta = videoMeta?.toModel(),
        articleCard = articleCard?.let { ArticleCard(it.tag, it.title, it.summary, it.url) },
        quote = quote?.toModel(),
        likes = likes,
        reposts = reposts,
        commentsCount = commentsCount,
        liked = liked,
        bookmarked = bookmarked
    )

    private fun MediaArt.toCache() = CachedMediaArt(
        title = title,
        exif = exif,
        badge = badge,
        width = width,
        height = height,
        startColor = startColor.value.toLong(),
        midColor = midColor.value.toLong(),
        endColor = endColor.value.toLong(),
        scene = scene.name,
        imageUrl = imageUrl,
        largeImageUrl = largeImageUrl
    )

    private fun CachedMediaArt.toModel() = MediaArt(
        title = title,
        exif = exif,
        badge = badge,
        width = width,
        height = height,
        startColor = Color(startColor.toULong()),
        midColor = Color(midColor.toULong()),
        endColor = Color(endColor.toULong()),
        scene = runCatching { ArtScene.valueOf(scene) }.getOrDefault(ArtScene.ARCH),
        imageUrl = imageUrl,
        largeImageUrl = largeImageUrl
    )

    private fun VideoMeta.toCache() = CachedVideoMeta(
        title = title,
        duration = duration,
        views = views,
        startColor = startColor.value.toLong(),
        endColor = endColor.value.toLong(),
        coverUrl = coverUrl,
        streamUrl = streamUrl,
        pageUrl = pageUrl,
        qualityUrls = qualityUrls.map { CachedVideoQualityOption(it.label, it.url) }
    )

    private fun CachedVideoMeta.toModel() = VideoMeta(
        title = title,
        duration = duration,
        views = views,
        startColor = Color(startColor.toULong()),
        endColor = Color(endColor.toULong()),
        coverUrl = coverUrl,
        streamUrl = streamUrl,
        pageUrl = pageUrl,
        qualityUrls = qualityUrls.map { VideoQualityOption(it.label, it.url) }
    )

    private fun QuotePost.toCache() = CachedQuotePost(
        rawMid = rawMid,
        authorUid = authorUid,
        author = author,
        avatarUrl = avatarUrl,
        time = time,
        createdAtEpoch = createdAtEpoch,
        text = text,
        inlineLinks = inlineLinks.map { CachedInlineLink(it.label, it.url) },
        isLongText = isLongText,
        isExpanded = isExpanded,
        mediaArts = mediaArts.map { it.toCache() },
        videoMeta = videoMeta?.toCache()
    )

    private fun CachedQuotePost.toModel() = QuotePost(
        rawMid = rawMid,
        authorUid = authorUid,
        author = author,
        avatarUrl = avatarUrl,
        time = time,
        createdAtEpoch = createdAtEpoch,
        text = text,
        inlineLinks = inlineLinks.map { InlineLink(it.label, it.url) },
        isLongText = isLongText,
        isExpanded = isExpanded,
        mediaArts = mediaArts.map { it.toModel() },
        videoMeta = videoMeta?.toModel()
    )

    companion object {
        private const val MAX_CACHED_POSTS = 120
    }
}
