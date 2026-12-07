package com.weilan.app.data

import androidx.compose.ui.graphics.Color

enum class ArtScene { SUNSET, WAVE, CITY, MOUNTAIN, ARCH }

data class MediaArt(
    val title: String,
    val exif: String,
    val badge: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val startColor: Color = Color(0xFF1E293B),
    val midColor: Color = Color(0xFF334155),
    val endColor: Color = Color(0xFF475569),
    val scene: ArtScene = ArtScene.ARCH,
    val imageUrl: String? = null,
    val largeImageUrl: String? = null
) {
    val isLongImage: Boolean
        get() = badge == "长图" || (width > 0 && height > 0 && height > width * 2.2f)
}

data class VideoMeta(
    val title: String,
    val duration: String,
    val views: String,
    val startColor: Color = Color(0xFF0F172A),
    val endColor: Color = Color(0xFF4F46E5),
    val coverUrl: String? = null,
    val streamUrl: String? = null
)

data class ArticleCard(
    val tag: String,
    val title: String,
    val summary: String,
    val url: String? = null
)

data class InlineLink(
    val label: String,
    val url: String
)

data class QuotePost(
    val rawMid: String = "",
    val authorUid: String = "",
    val author: String,
    val time: String,
    val text: String,
    val inlineLinks: List<InlineLink> = emptyList(),
    val isLongText: Boolean = false,
    val isExpanded: Boolean = false,
    val mediaArts: List<MediaArt> = emptyList(),
    val videoMeta: VideoMeta? = null
)

data class SubComment(
    val id: Long,
    val author: String,
    val avatarUrl: String? = null,
    val isAuthor: Boolean = false,
    val replyTo: String,
    val time: String,
    val ipLocation: String = "",
    val text: String,
    val likes: Int = 0,
    val liked: Boolean = false,
    val createdAtEpoch: Long = 0L
)

enum class VerifiedBadgeType { NONE, YELLOW_V, RED_V, BLUE_V }

data class PostComment(
    val id: Long,
    val rawCid: String = id.toString(),
    val authorUid: String = "",
    val author: String,
    val avatarChar: String,
    val avatarStart: Color,
    val avatarEnd: Color,
    val avatarUrl: String? = null,
    val verifiedBadge: VerifiedBadgeType = VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val time: String,
    val ipLocation: String,
    val text: String,
    val likes: Int,
    val liked: Boolean = false,
    val totalReplyCount: Int = 0,
    val createdAtEpoch: Long = 0L,
    val replies: List<SubComment> = emptyList()
)

data class PostRepostItem(
    val id: Long,
    val authorUid: String = "",
    val author: String,
    val avatarChar: String,
    val avatarUrl: String? = null,
    val verifiedBadge: VerifiedBadgeType = VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val time: String,
    val text: String
)

data class PostLikeItem(
    val id: Long,
    val authorUid: String = "",
    val author: String,
    val avatarChar: String,
    val avatarUrl: String? = null,
    val verifiedBadge: VerifiedBadgeType = VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val time: String
)

data class WeiboPost(
    val id: Long,
    val rawMid: String = id.toString(),
    val authorUid: String = "",
    val author: String,
    val avatarChar: String,
    val avatarStart: Color,
    val avatarEnd: Color,
    val avatarUrl: String? = null,
    val verified: Boolean,
    val verifiedBadge: VerifiedBadgeType = if (verified) VerifiedBadgeType.YELLOW_V else VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val isLive: Boolean = false,
    val liveRoomUrl: String? = null,
    val time: String,
    val source: String,
    val text: String,
    val inlineLinks: List<InlineLink> = emptyList(),
    val isLongText: Boolean = false,
    val isExpanded: Boolean = false,
    val mediaArts: List<MediaArt> = emptyList(),
    val videoMeta: VideoMeta? = null,
    val articleCard: ArticleCard? = null,
    val quote: QuotePost? = null,
    val likes: Int,
    val reposts: Int,
    val commentsCount: Int,
    val liked: Boolean = false,
    val bookmarked: Boolean = false,
    val comments: List<PostComment> = emptyList()
)

data class HotSearchItem(
    val rank: Int,
    val title: String,
    val heat: String,
    val tag: String,
    val percent: Float,
    val scheme: String? = null
)

data class InboxNotification(
    val id: Long,
    val type: String,
    val user: String,
    val avatarChar: String,
    val avatarStart: Color,
    val avatarEnd: Color,
    val avatarUrl: String? = null,
    val verifiedBadge: VerifiedBadgeType = VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val isLive: Boolean = false,
    val text: String,
    val time: String,
    val unread: Boolean
)

data class ChatMessage(
    val id: Long,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val read: Boolean = false
)

data class ChatThread(
    val id: String,
    val uid: String = id,
    val user: String,
    val status: String,
    val avatarChar: String,
    val avatarStart: Color,
    val avatarEnd: Color,
    val avatarUrl: String? = null,
    val verifiedBadge: VerifiedBadgeType = VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val isLive: Boolean = false,
    val unread: Int,
    val lastTime: String,
    val messages: List<ChatMessage>
)

data class HotBoardTab(
    val title: String,
    val containerId: String
)

data class WeiboUserDetail(
    val uid: String,
    val screenName: String,
    val avatarUrl: String?,
    val coverUrl: String?,
    val description: String,
    val verifiedReason: String,
    val verifiedBadge: VerifiedBadgeType,
    val vipLevel: Int,
    val isSvip: Boolean,
    val following: Boolean,
    val followCount: Int,
    val followersCount: Int,
    val statusesCount: Int,
    val gender: String,
    val location: String,
    val isLive: Boolean = false,
    val liveRoomUrl: String? = null
)

data class WeiboUserItem(
    val uid: String,
    val screenName: String,
    val avatarUrl: String?,
    val description: String,
    val followersText: String,
    val verified: Boolean,
    val verifiedBadge: VerifiedBadgeType = if (verified) VerifiedBadgeType.YELLOW_V else VerifiedBadgeType.NONE,
    val vipLevel: Int = 0,
    val isSvip: Boolean = false,
    val isLive: Boolean = false,
    val liveRoomUrl: String? = null
)
