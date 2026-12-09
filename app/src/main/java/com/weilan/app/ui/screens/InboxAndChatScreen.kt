package com.weilan.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.data.ChatThread
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.UserBadgesRow
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.WeilanRadius

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    var searchQuery by remember { mutableStateOf("") }
    val trimmedQuery = searchQuery.trim()
    val tightStyle = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))

    val showChats = state.inboxFilter == "全部" || state.inboxFilter == "私信"
    val filteredChats = remember(state.chats, trimmedQuery, state.customSettings.muteSubscriptionDm) {
        val base = if (state.customSettings.muteSubscriptionDm) {
            val mutedKeywords = listOf("订阅", "未关注人", "微博任务", "微博会员", "官方通知", "活动")
            state.chats.filterNot { c -> mutedKeywords.any { kw -> c.user.contains(kw, ignoreCase = true) } }
        } else {
            state.chats
        }
        if (trimmedQuery.isEmpty()) base
        else base.filter { c ->
            c.user.contains(trimmedQuery, ignoreCase = true) ||
                c.messages.any { it.text.contains(trimmedQuery, ignoreCase = true) }
        }
    }
    val filteredNotifs = remember(state.notifications, state.inboxFilter, trimmedQuery) {
        val byType = when (state.inboxFilter) {
            "私信" -> emptyList()
            "全部" -> state.notifications
            else -> state.notifications.filter { it.type == state.inboxFilter }
        }
        if (trimmedQuery.isEmpty()) byType
        else byType.filter { n ->
            n.user.contains(trimmedQuery, ignoreCase = true) ||
                n.text.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val mentionUnread = state.notifications.count { it.type == "@我" && it.unread }
    val commentUnread = state.notifications.count { it.type == "评论" && it.unread }
    val likeUnread = state.notifications.count { it.type == "赞" && it.unread }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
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
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("消息与私信", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .clickable { viewModel.markAllRead() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = "全部已读",
                        tint = colors.accentText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        if (!state.isLoggedIn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("登录后查看真实消息与私信", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("支持同步 @我、评论、赞以及私信对话列表", color = colors.textTertiary, fontSize = 12.5.sp)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable { viewModel.openLoginScreen() }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text("登录微博账号", color = colors.accentOn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            return
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshingInbox,
            onRefresh = { viewModel.refreshInbox() },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp)
            ) {
                // 1. Pill Search Bar
                item(key = "inbox-search") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WeilanRadius.CardHorizontalMargin)
                            .height(38.dp)
                            .clip(WeilanRadius.PillShape)
                            .background(colors.surface2)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索消息",
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp, lineHeight = 18.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "搜索私信联系人或互动消息…",
                                            color = colors.textTertiary,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除搜索",
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // 2. Top Aggregation Entry Card (12dp rounded card matching site-wide cards)
                item(key = "inbox-agg-card") {
                    Surface(
                        shape = WeilanRadius.CardShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WeilanRadius.CardHorizontalMargin)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InboxAggEntry(
                                icon = Icons.Rounded.AlternateEmail,
                                label = "@我",
                                tint = Color(0xFF0EA5E9),
                                unreadCount = mentionUnread,
                                selected = state.inboxFilter == "@我",
                                modifier = Modifier.weight(1f)
                            ) {
                                viewModel.selectInboxFilter(if (state.inboxFilter == "@我") "全部" else "@我")
                            }
                            InboxAggEntry(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                label = "评论",
                                tint = Color(0xFF8B5CF6),
                                unreadCount = commentUnread,
                                selected = state.inboxFilter == "评论",
                                modifier = Modifier.weight(1f)
                            ) {
                                viewModel.selectInboxFilter(if (state.inboxFilter == "评论") "全部" else "评论")
                            }
                            InboxAggEntry(
                                icon = Icons.Rounded.Favorite,
                                label = "赞",
                                tint = Color(0xFFF43F5E),
                                unreadCount = likeUnread,
                                selected = state.inboxFilter == "赞",
                                modifier = Modifier.weight(1f)
                            ) {
                                viewModel.selectInboxFilter(if (state.inboxFilter == "赞") "全部" else "赞")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // 3. Full-Bleed Minimalist DM List (无外层卡片圆角, 70dp 行高, 分割线左对齐昵称)
                if (showChats && filteredChats.isNotEmpty()) {
                    item(key = "dm-header") {
                        Text(
                            text = if (trimmedQuery.isNotEmpty()) "私信会话（${filteredChats.size}）" else "私信会话",
                            color = colors.textTertiary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 14.dp, bottom = 6.dp)
                        )
                        HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                    }
                    itemsIndexed(filteredChats, key = { _, c -> c.id }) { idx, chat ->
                        val lastMsg = chat.messages.lastOrNull()?.text ?: ""
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .clickable { viewModel.openChat(chat.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GradientAvatar(
                                    char = chat.avatarChar,
                                    startColor = chat.avatarStart,
                                    endColor = chat.avatarEnd,
                                    size = 44.dp,
                                    avatarUrl = chat.avatarUrl,
                                    isLive = chat.isLive
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = chat.user,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = tightStyle,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            UserBadgesRow(chat.verifiedBadge, chat.vipLevel, chat.isSvip)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = chat.lastTime,
                                            color = colors.textTertiary,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            style = tightStyle
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lastMsg,
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp,
                                            lineHeight = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = tightStyle,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (chat.unread > 0) {
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                                    .padding(horizontal = 6.5.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${chat.unread}",
                                                    color = colors.accentOn,
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    style = tightStyle
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < filteredChats.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 70.dp),
                                    thickness = 0.6.dp,
                                    color = colors.divider
                                )
                            } else {
                                HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                            }
                        }
                    }
                    item(key = "dm-spacer") { Spacer(Modifier.height(14.dp)) }
                }

                // 4. Interaction Notifications (Full-Bleed with inset divider aligned to nickname)
                if (filteredNotifs.isNotEmpty()) {
                    item(key = "notif-header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.inboxFilter == "全部") "互动通知" else "${state.inboxFilter}通知",
                                color = colors.textTertiary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (state.inboxFilter != "全部") {
                                Text(
                                    text = "查看全部",
                                    color = colors.accentText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.clickable { viewModel.selectInboxFilter("全部") }
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                    }
                    itemsIndexed(filteredNotifs, key = { _, n -> n.id }) { idx, item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box {
                                    GradientAvatar(
                                        char = item.avatarChar,
                                        startColor = item.avatarStart,
                                        endColor = item.avatarEnd,
                                        size = 40.dp,
                                        avatarUrl = item.avatarUrl,
                                        isLive = item.isLive
                                    )
                                    if (item.unread) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = item.user,
                                                color = colors.textPrimary,
                                                fontSize = 13.5.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = tightStyle,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            UserBadgesRow(item.verifiedBadge, item.vipLevel, item.isSvip)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item.time,
                                            color = colors.textTertiary,
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp,
                                            style = tightStyle
                                        )
                                    }
                                    Text(
                                        text = item.text,
                                        color = colors.textSecondary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                            if (idx < filteredNotifs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 66.dp),
                                    thickness = 0.6.dp,
                                    color = colors.divider
                                )
                            } else {
                                HorizontalDivider(thickness = 0.6.dp, color = colors.border)
                            }
                        }
                    }
                }

                if ((!showChats || filteredChats.isEmpty()) && filteredNotifs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (trimmedQuery.isNotEmpty()) "未找到与「$trimmedQuery」相关的消息" else "暂无相关消息，下拉可刷新",
                                color = colors.textTertiary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxAggEntry(
    icon: ImageVector,
    label: String,
    tint: Color,
    unreadCount: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Column(
        modifier = modifier
            .clip(WeilanRadius.InnerShape)
            .background(if (selected) colors.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }
        }
        Text(
            text = label,
            color = if (selected) colors.accentText else colors.textPrimary,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun ChatDetailScreen(
    chat: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val colors = LocalWeilanColors.current
    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .imePadding()
    ) {
        // Glass Top Bar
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
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                Spacer(Modifier.width(10.dp))
                GradientAvatar(
                    char = chat.avatarChar,
                    startColor = chat.avatarStart,
                    endColor = chat.avatarEnd,
                    size = 34.dp,
                    avatarUrl = chat.avatarUrl,
                    isLive = chat.isLive
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(chat.user, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        UserBadgesRow(chat.verifiedBadge, chat.vipLevel, chat.isSvip)
                    }
                    Text(chat.status, color = colors.textTertiary, fontSize = 10.5.sp)
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val firstTime = chat.messages.firstOrNull()?.time.orEmpty()
            if (firstTime.isNotBlank()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(firstTime, color = colors.textTertiary, fontSize = 10.5.sp)
                    }
                }
            }
            itemsIndexed(chat.messages, key = { _, m -> m.id }) { idx, msg ->
                val prevSame = idx > 0 && chat.messages[idx - 1].fromMe == msg.fromMe
                val bubbleShape = if (msg.fromMe) {
                    RoundedCornerShape(
                        topStart = WeilanRadius.Card,
                        topEnd = if (prevSame) WeilanRadius.Micro else WeilanRadius.Card,
                        bottomStart = WeilanRadius.Card,
                        bottomEnd = WeilanRadius.Micro
                    )
                } else {
                    RoundedCornerShape(
                        topStart = if (prevSame) WeilanRadius.Micro else WeilanRadius.Card,
                        topEnd = WeilanRadius.Card,
                        bottomStart = WeilanRadius.Micro,
                        bottomEnd = WeilanRadius.Card
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = bubbleShape,
                        color = if (msg.fromMe) colors.accent else colors.surface,
                        border = if (msg.fromMe) null else BorderStroke(1.dp, colors.border),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.fromMe) colors.accentOn else colors.textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = msg.time + if (msg.fromMe && msg.read) " · 已读" else "",
                        color = colors.textTertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Composer Bar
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
                    value = inputText,
                    onValueChange = { inputText = it },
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
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "发送私信给 ${chat.user}…",
                                    color = colors.textTertiary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                            if (inputText.isNotBlank()) {
                                onSend(inputText)
                                inputText = ""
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
