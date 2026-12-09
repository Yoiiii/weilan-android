package com.weilan.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.PostComment
import com.weilan.app.data.PostLikeItem
import com.weilan.app.data.PostRepostItem
import com.weilan.app.data.SubComment
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.CommentSort
import com.weilan.app.ui.PostDetailTab
import com.weilan.app.ui.components.BentoMediaGrid
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.QuotePostBlock
import com.weilan.app.ui.components.RichWeiboText
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.components.WeiboArticlePreviewCard
import com.weilan.app.ui.components.WeiboVideoPreviewCard
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.LocalWeilanPrefs
import com.weilan.app.ui.theme.WeilanRadius

@Composable
fun PostDetailScreen(
    post: WeiboPost,
    detailTab: PostDetailTab,
    onDetailTabChange: (PostDetailTab) -> Unit,
    reposts: List<PostRepostItem>,
    likes: List<PostLikeItem>,
    isLoadingComments: Boolean,
    isLoadingReposts: Boolean,
    isLoadingLikes: Boolean,
    commentSort: CommentSort,
    showSubCommentsPreview: Boolean = true,
    onSortChange: (CommentSort) -> Unit,
    onBack: () -> Unit,
    onAuthorClick: () -> Unit = {},
    onQuoteClick: () -> Unit = {},
    onUserClick: (String) -> Unit = {},
    onExpandText: () -> Unit = {},
    onExpandQuoteText: () -> Unit = {},
    onImageClick: (Int) -> Unit,
    onQuoteImageClick: (Int) -> Unit = {},
    onVideoClick: () -> Unit = {},
    onCommentLike: (Long) -> Unit,
    onOpenSubComments: (Long) -> Unit,
    onSendComment: (String, String?) -> Unit,
    onShareClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    val isCard = LocalWeilanPrefs.current.layoutStyle == FeedLayoutStyle.CARD
    var replyText by remember { mutableStateOf("") }
    var replyTargetAuthor by remember { mutableStateOf<String?>(null) }

    val sortedComments = remember(post.comments, commentSort) {
        when (commentSort) {
            CommentSort.HOT -> post.comments.sortedByDescending { it.likes }
            CommentSort.TIME -> post.comments.sortedByDescending {
                if (it.createdAtEpoch > 0L) it.createdAtEpoch else it.id
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .imePadding()
    ) {
        // Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("微博正文", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable(onClick = onShareClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Share, "分享", tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Scrollable Post + Comments
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(onClick = onAuthorClick)
                    ) {
                        GradientAvatar(
                            char = post.avatarChar,
                            startColor = post.avatarStart,
                            endColor = post.avatarEnd,
                            size = 42.dp,
                            avatarUrl = post.avatarUrl,
                            isLive = post.isLive
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(post.author, color = colors.textPrimary, fontSize = 14.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                                UserBadgesRow(post.verifiedBadge, post.vipLevel, post.isSvip)
                            }
                            Text("${post.displayTime()} · ${post.source}", color = colors.textTertiary, fontSize = 11.5.sp, lineHeight = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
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
                    if (post.mediaArts.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        BentoMediaGrid(mediaArts = post.mediaArts, onImageClick = onImageClick)
                    }
                    post.videoMeta?.let { video ->
                        Spacer(Modifier.height(12.dp))
                        WeiboVideoPreviewCard(video = video, onClick = onVideoClick, height = 200.dp)
                    }
                    post.articleCard?.let { article ->
                        Spacer(Modifier.height(12.dp))
                        WeiboArticlePreviewCard(article = article)
                    }
                    post.quote?.let { quote ->
                        Spacer(Modifier.height(12.dp))
                        QuotePostBlock(
                            quote = quote,
                            onQuoteClick = onQuoteClick,
                            onImageClick = onQuoteImageClick,
                            onExpandClick = onExpandQuoteText,
                            onVideoClick = onVideoClick
                        )
                    }
                }
                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
            }

            // Interactive Tabs: 转发 | 评论(居中) | 赞 + Sort Toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DetailTabItem(
                            label = "转发 ${post.reposts}",
                            selected = detailTab == PostDetailTab.REPOSTS,
                            onClick = { onDetailTabChange(PostDetailTab.REPOSTS) }
                        )
                        DetailTabItem(
                            label = "评论 ${post.commentsCount}",
                            selected = detailTab == PostDetailTab.COMMENTS,
                            onClick = { onDetailTabChange(PostDetailTab.COMMENTS) }
                        )
                        DetailTabItem(
                            label = "赞 ${post.likes}",
                            selected = detailTab == PostDetailTab.LIKES,
                            onClick = { onDetailTabChange(PostDetailTab.LIKES) }
                        )
                    }
                    if (detailTab == PostDetailTab.COMMENTS) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surface2)
                                .padding(2.dp)
                        ) {
                            CommentSort.entries.forEach { sort ->
                                val selected = commentSort == sort
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) colors.surface else colors.surface2)
                                        .clickable { onSortChange(sort) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = sort.label,
                                        color = if (selected) colors.textPrimary else colors.textTertiary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
            }

            when (detailTab) {
                PostDetailTab.REPOSTS -> {
                    if (isLoadingReposts && reposts.isEmpty()) {
                        item { DetailLoadingIndicator() }
                    } else if (reposts.isEmpty()) {
                        item { DetailEmptyHint("暂无转发记录") }
                    } else {
                        items(reposts, key = { it.id }) { rep ->
                            val rowBody: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (rep.authorUid.isNotBlank()) onUserClick(rep.authorUid) }
                                        .padding(horizontal = if (isCard) 12.dp else 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GradientAvatar(
                                            char = rep.avatarChar,
                                            startColor = Color(0xFF0EA5E9),
                                            endColor = Color(0xFF6366F1),
                                            size = 28.dp,
                                            avatarUrl = rep.avatarUrl
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(rep.author, color = colors.textPrimary, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                                                UserBadgesRow(rep.verifiedBadge, rep.vipLevel, rep.isSvip)
                                            }
                                            Text(rep.time, color = colors.textTertiary, fontSize = 10.sp, lineHeight = 13.sp)
                                        }
                                    }
                                    Text(rep.text, color = colors.textPrimary, fontSize = 13.5.sp, lineHeight = 20.sp)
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
                                ) { rowBody() }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                                    rowBody()
                                    HorizontalDivider(modifier = Modifier.padding(start = 50.dp), thickness = 0.6.dp, color = colors.divider)
                                }
                            }
                        }
                    }
                }
                PostDetailTab.COMMENTS -> {
                    if (isLoadingComments && sortedComments.isEmpty()) {
                        item { DetailLoadingIndicator() }
                    } else if (sortedComments.isEmpty()) {
                        item { DetailEmptyHint("暂无评论，来发第一条吧") }
                    } else {
                        items(sortedComments, key = { it.id }) { comment ->
                            CommentItemCard(
                                comment = comment,
                                showSubCommentsPreview = showSubCommentsPreview,
                                onAuthorClick = { if (comment.authorUid.isNotBlank()) onUserClick(comment.authorUid) },
                                onLike = { onCommentLike(comment.id) },
                                onReplyClick = { replyTargetAuthor = comment.author },
                                onExpandReplies = { onOpenSubComments(comment.id) }
                            )
                        }
                    }
                }
                PostDetailTab.LIKES -> {
                    if (isLoadingLikes && likes.isEmpty()) {
                        item { DetailLoadingIndicator() }
                    } else if (likes.isEmpty()) {
                        item { DetailEmptyHint("暂无点赞记录") }
                    } else {
                        items(likes, key = { it.id }) { liker ->
                            val rowBody: @Composable () -> Unit = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (liker.authorUid.isNotBlank()) onUserClick(liker.authorUid) }
                                        .padding(horizontal = if (isCard) 12.dp else 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GradientAvatar(
                                        char = liker.avatarChar,
                                        startColor = Color(0xFFF43F5E),
                                        endColor = Color(0xFFFB923C),
                                        size = 30.dp,
                                        avatarUrl = liker.avatarUrl
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(liker.author, color = colors.textPrimary, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                                            UserBadgesRow(liker.verifiedBadge, liker.vipLevel, liker.isSvip)
                                        }
                                        if (liker.time.isNotBlank()) {
                                            Text(liker.time, color = colors.textTertiary, fontSize = 10.sp, lineHeight = 13.sp)
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = colors.accent.copy(alpha = 0.85f),
                                        modifier = Modifier.size(15.dp)
                                    )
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
                                ) { rowBody() }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                                    rowBody()
                                    HorizontalDivider(modifier = Modifier.padding(start = 54.dp), thickness = 0.6.dp, color = colors.divider)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Reply Bar
        Surface(
            color = colors.surface,
            border = BorderStroke(0.7.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(horizontal = 14.dp),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (replyText.isEmpty()) {
                                Text(
                                    text = if (replyTargetAuthor != null) "回复 @$replyTargetAuthor…" else "写一条友善的评论…",
                                    color = colors.textTertiary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            if (replyText.isNotBlank()) {
                                onSendComment(replyText, replyTargetAuthor)
                                replyText = ""
                                replyTargetAuthor = null
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("发送", color = colors.accentOn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DetailTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(WeilanRadius.MicroShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.textPrimary else colors.textTertiary,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent else Color.Transparent)
        )
    }
}

@Composable
private fun DetailLoadingIndicator() {
    val colors = LocalWeilanColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.dp,
            color = colors.accent
        )
    }
}

@Composable
private fun DetailEmptyHint(text: String) {
    val colors = LocalWeilanColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = colors.textTertiary, fontSize = 12.5.sp)
    }
}

@Composable
private fun CommentItemCard(
    comment: PostComment,
    showSubCommentsPreview: Boolean = true,
    onAuthorClick: () -> Unit = {},
    onLike: () -> Unit,
    onReplyClick: () -> Unit,
    onExpandReplies: () -> Unit
) {
    val colors = LocalWeilanColors.current
    val isCard = LocalWeilanPrefs.current.layoutStyle == FeedLayoutStyle.CARD
    val tightStyle = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
    val commentBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCard) 12.dp else 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick)
                ) {
                    GradientAvatar(
                        char = comment.avatarChar,
                        startColor = comment.avatarStart,
                        endColor = comment.avatarEnd,
                        size = 28.dp,
                        avatarUrl = comment.avatarUrl
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = comment.author,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = tightStyle
                            )
                            UserBadgesRow(comment.verifiedBadge, comment.vipLevel, comment.isSvip)
                        }
                        Text(
                            text = "${comment.time} · IP属地 ${comment.ipLocation}",
                            color = colors.textTertiary,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            style = tightStyle
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onLike)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (comment.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "赞评论",
                        tint = if (comment.liked) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${comment.likes}",
                        color = if (comment.liked) colors.accent else colors.textTertiary,
                        fontSize = 11.sp,
                        style = tightStyle
                    )
                }
            }

            Text(
                text = comment.text,
                color = colors.textPrimary,
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
                modifier = Modifier.clickable(onClick = onReplyClick)
            )

            // Nested Sub-Comments (按 HTML 富文本样式：加粗作者 + 主题色 @被回复人 + 次级正文，展示前 2 条 + 末尾共 N 条回复)
            val replyTotal = maxOf(comment.totalReplyCount, comment.replies.size)
            if (replyTotal > 0 && showSubCommentsPreview) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(WeilanRadius.InnerShape)
                        .background(colors.surface2)
                        .clickable(onClick = onExpandReplies)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    comment.replies.take(2).forEach { reply ->
                        val formattedReply = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.SemiBold)) {
                                append(reply.author)
                            }
                            if (reply.isAuthor) {
                                withStyle(SpanStyle(color = colors.accentText, fontWeight = FontWeight.SemiBold)) {
                                    append(" [作者]")
                                }
                            }
                            withStyle(SpanStyle(color = colors.textTertiary)) {
                                append(" 回复 ")
                            }
                            withStyle(SpanStyle(color = colors.accentText, fontWeight = FontWeight.Medium)) {
                                append("@${reply.replyTo}")
                            }
                            withStyle(SpanStyle(color = colors.textSecondary)) {
                                append("：${reply.text}")
                            }
                        }
                        Text(
                            text = formattedReply,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                    Text(
                        text = "共 ${replyTotal} 条回复 ›",
                        color = colors.accentText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = tightStyle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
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
            commentBody()
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            commentBody()
            HorizontalDivider(
                modifier = Modifier.padding(start = 50.dp),
                thickness = 0.6.dp,
                color = colors.divider
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubCommentDetailScreen(
    comment: PostComment,
    isLoading: Boolean,
    onBack: () -> Unit,
    onLikeParent: () -> Unit,
    onLikeReply: (Long) -> Unit,
    onSendReply: (String, String) -> Unit,
    onRepostReply: (SubComment) -> Unit,
    onReportReply: (Long) -> Unit,
    onShowToast: (String) -> Unit
) {
    val colors = LocalWeilanColors.current
    val isCard = LocalWeilanPrefs.current.layoutStyle == FeedLayoutStyle.CARD
    val context = LocalContext.current
    var sortMode by remember { mutableStateOf(CommentSort.HOT) }
    var replyText by remember { mutableStateOf("") }
    var replyTargetAuthor by remember(comment.id) { mutableStateOf(comment.author) }
    var selectedReplyForMenu by remember { mutableStateOf<SubComment?>(null) }
    val focusRequester = remember { FocusRequester() }

    val sortedReplies = remember(comment.replies, sortMode) {
        when (sortMode) {
            CommentSort.HOT -> comment.replies.sortedWith(
                compareByDescending<SubComment> { it.likes }.thenByDescending { it.createdAtEpoch }
            )
            CommentSort.TIME -> comment.replies.sortedByDescending {
                if (it.createdAtEpoch > 0L) it.createdAtEpoch else it.id
            }
        }
    }
    val replyTotal = maxOf(comment.totalReplyCount, comment.replies.size)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .imePadding()
    ) {
        // Top Bar: Back + Title + Top-Right Reply Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("回复详情", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(WeilanRadius.PillShape)
                        .background(colors.accentSoft)
                        .clickable {
                            replyTargetAuthor = comment.author
                            runCatching { focusRequester.requestFocus() }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("回复", color = colors.accentText, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Scrollable Parent Comment + Replies List
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Parent OP Comment
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradientAvatar(
                                char = comment.avatarChar,
                                startColor = comment.avatarStart,
                                endColor = comment.avatarEnd,
                                size = 34.dp,
                                avatarUrl = comment.avatarUrl
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.author,
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    UserBadgesRow(comment.verifiedBadge, comment.vipLevel, comment.isSvip)
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(WeilanRadius.MicroShape)
                                            .background(colors.accentSoft)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text("楼主", color = colors.accentText, fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(
                                    text = "${comment.time} · ${comment.ipLocation}",
                                    color = colors.textTertiary,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onLikeParent)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (comment.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "赞评论",
                                tint = if (comment.liked) colors.accent else colors.textTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${comment.likes}", color = if (comment.liked) colors.accent else colors.textTertiary, fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = comment.text,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                }
                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
            }

            // Reply Count + Hot/Time Sort Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "共 ${replyTotal} 条回复",
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .padding(2.dp)
                    ) {
                        CommentSort.entries.forEach { sort ->
                            val selected = sortMode == sort
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.surface else colors.surface2)
                                    .clickable { sortMode = sort }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = sort.label,
                                    color = if (selected) colors.textPrimary else colors.textTertiary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading && sortedReplies.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent
                        )
                    }
                }
            } else if (sortedReplies.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂无回复，点击右上角来发第一条吧", color = colors.textTertiary, fontSize = 12.5.sp)
                    }
                }
            } else {
                items(sortedReplies, key = { it.id }) { reply ->
                    val replyBody: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReplyForMenu = reply }
                                .padding(horizontal = if (isCard) WeilanRadius.CardInnerPadding else 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GradientAvatar(
                                        char = reply.author.firstOrNull()?.toString() ?: "微",
                                        startColor = Color(0xFF0EA5E9),
                                        endColor = Color(0xFF6366F1),
                                        size = 28.dp,
                                        avatarUrl = reply.avatarUrl
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = reply.author,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                lineHeight = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (reply.isAuthor) {
                                                Spacer(Modifier.width(5.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(WeilanRadius.MicroShape)
                                                        .background(colors.accentSoft)
                                                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                                ) {
                                                    Text("作者", color = colors.accentText, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                        val metaLine = if (reply.ipLocation.isNotBlank()) {
                                            "${reply.time} · ${reply.ipLocation}"
                                        } else {
                                            reply.time
                                        }
                                        Text(
                                            text = metaLine,
                                            color = colors.textTertiary,
                                            fontSize = 10.sp,
                                            lineHeight = 13.sp
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onLikeReply(reply.id) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (reply.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "赞回复",
                                        tint = if (reply.liked) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${reply.likes}",
                                        color = if (reply.liked) colors.accent else colors.textTertiary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            val bodyText = if (reply.replyTo.isNotBlank() && reply.replyTo != comment.author) {
                                "回复 @${reply.replyTo}：${reply.text}"
                            } else {
                                reply.text
                            }
                            Text(
                                text = bodyText,
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                    if (isCard) {
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = WeilanRadius.CardHorizontalMargin, vertical = 4.dp)
                        ) { replyBody() }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                            replyBody()
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 50.dp),
                                thickness = 0.6.dp,
                                color = colors.divider
                            )
                        }
                    }
                }
            }
        }

        // Bottom Reply Input Bar
        Surface(
            color = colors.surface,
            border = BorderStroke(0.7.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .focusRequester(focusRequester)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .padding(horizontal = 14.dp),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (replyText.isEmpty()) {
                                Text(
                                    text = "回复 @$replyTargetAuthor…",
                                    color = colors.textTertiary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            if (replyText.isNotBlank()) {
                                onSendReply(replyText, replyTargetAuthor)
                                replyText = ""
                                replyTargetAuthor = comment.author
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("发送", color = colors.accentOn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Single Reply Action Sheet: 回复 / 转发 / 复制 / 投诉
    selectedReplyForMenu?.let { targetReply ->
        ModalBottomSheet(
            onDismissRequest = { selectedReplyForMenu = null },
            containerColor = colors.surface,
            shape = WeilanRadius.SheetTopShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${targetReply.author}：${targetReply.text.take(36)}${if (targetReply.text.length > 36) "…" else ""}",
                    color = colors.textTertiary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
                ReplyActionRow(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "回复 @${targetReply.author}"
                ) {
                    replyTargetAuthor = targetReply.author
                    selectedReplyForMenu = null
                    runCatching { focusRequester.requestFocus() }
                }
                ReplyActionRow(
                    icon = Icons.Rounded.Repeat,
                    title = "转发这条回复"
                ) {
                    selectedReplyForMenu = null
                    onRepostReply(targetReply)
                }
                ReplyActionRow(
                    icon = Icons.Rounded.ContentCopy,
                    title = "复制回复内容"
                ) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("weibo_reply", targetReply.text))
                    selectedReplyForMenu = null
                    onShowToast("已复制回复内容")
                }
                ReplyActionRow(
                    icon = Icons.Rounded.Flag,
                    title = "投诉这条回复",
                    tint = colors.accent
                ) {
                    selectedReplyForMenu = null
                    onReportReply(targetReply.id)
                }
            }
        }
    }
}

@Composable
private fun ReplyActionRow(
    icon: ImageVector,
    title: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    val resolvedTint = tint ?: colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WeilanRadius.InnerShape)
            .background(colors.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = resolvedTint, modifier = Modifier.size(19.dp))
        Text(title, color = resolvedTint, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}
