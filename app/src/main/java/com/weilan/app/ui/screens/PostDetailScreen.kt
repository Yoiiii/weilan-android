package com.weilan.app.ui.screens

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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.PostComment
import com.weilan.app.data.WeiboPost
import com.weilan.app.ui.CommentSort
import com.weilan.app.ui.components.BentoMediaGrid
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.QuotePostBlock
import com.weilan.app.ui.components.RichWeiboText
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.components.WeiboArticlePreviewCard
import com.weilan.app.ui.components.WeiboVideoPreviewCard
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

@Composable
fun PostDetailScreen(
    post: WeiboPost,
    commentSort: CommentSort,
    onSortChange: (CommentSort) -> Unit,
    onBack: () -> Unit,
    onAuthorClick: () -> Unit = {},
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
    var replyText by remember { mutableStateOf("") }
    var replyTargetAuthor by remember { mutableStateOf<String?>(null) }

    val sortedComments = remember(post.comments, commentSort) {
        when (commentSort) {
            CommentSort.HOT -> post.comments.sortedByDescending { it.likes }
            CommentSort.TIME -> post.comments.sortedByDescending { it.id }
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
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(post.author, color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                UserBadgesRow(post.verifiedBadge, post.vipLevel, post.isSvip)
                            }
                            Text("${post.time} · ${post.source}", color = colors.textTertiary, fontSize = 11.5.sp)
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
                            onImageClick = onQuoteImageClick,
                            onExpandClick = onExpandQuoteText,
                            onVideoClick = onVideoClick
                        )
                    }
                }
                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
            }

            // Sticky-style Comment Header + Sort Toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("评论 ${post.commentsCount}", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("转发 ${post.reposts}", color = colors.textTertiary, fontSize = 12.5.sp)
                        Text("赞 ${post.likes}", color = colors.textTertiary, fontSize = 12.5.sp)
                    }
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

            if (sortedComments.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂无评论，来发第一条吧", color = colors.textTertiary, fontSize = 12.5.sp)
                    }
                }
            } else {
                items(sortedComments, key = { it.id }) { comment ->
                    CommentItemCard(
                        comment = comment,
                        onLike = { onCommentLike(comment.id) },
                        onReplyClick = { replyTargetAuthor = comment.author },
                        onExpandReplies = { onOpenSubComments(comment.id) }
                    )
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
private fun CommentItemCard(
    comment: PostComment,
    onLike: () -> Unit,
    onReplyClick: () -> Unit,
    onExpandReplies: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WeilanRadius.CardHorizontalMargin, vertical = 4.dp),
        shape = WeilanRadius.CardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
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
                        size = 30.dp,
                        avatarUrl = comment.avatarUrl
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(comment.author, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            UserBadgesRow(comment.verifiedBadge, comment.vipLevel, comment.isSvip)
                        }
                        Text("${comment.time} · IP属地 ${comment.ipLocation}", color = colors.textTertiary, fontSize = 10.sp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onLike)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (comment.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "赞评论",
                        tint = if (comment.liked) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("${comment.likes}", color = if (comment.liked) colors.accent else colors.textTertiary, fontSize = 11.5.sp)
                }
            }

            Text(
                text = comment.text,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                modifier = Modifier.clickable(onClick = onReplyClick)
            )

            // Nested Sub-Comments (楼中楼)
            if (comment.replies.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(WeilanRadius.InnerShape)
                        .background(colors.surface2)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    comment.replies.take(2).forEach { reply ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${reply.author}${if (reply.isAuthor) " [作者]" else ""} 回复 @${reply.replyTo}：${reply.text}",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    if (comment.replies.size > 2) {
                        Text(
                            text = "展开全部 ${comment.replies.size} 条楼中楼回复 →",
                            color = colors.accentText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable(onClick = onExpandReplies)
                                .padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubCommentModalSheet(
    comment: PostComment,
    onDismiss: () -> Unit
) {
    val colors = LocalWeilanColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = WeilanRadius.SheetTopShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("楼中楼对话 · ${comment.replies.size} 条回复", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(WeilanRadius.InnerShape)
                    .background(colors.surface2)
                    .padding(12.dp)
            ) {
                Text("${comment.author} · 楼主", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(comment.text, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 19.sp)
            }

            comment.replies.forEach { reply ->
                Surface(
                    shape = WeilanRadius.InnerShape,
                    color = colors.canvas,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = reply.author + if (reply.isAuthor) " · 作者" else "",
                                color = if (reply.isAuthor) colors.accentText else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(reply.time, color = colors.textTertiary, fontSize = 10.5.sp)
                        }
                        Text("@${reply.replyTo} ${reply.text}", color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
    }
}
