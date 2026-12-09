package com.weilan.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.weilan.app.BuildConfig
import com.weilan.app.data.CustomAppSettings
import com.weilan.app.data.VerifiedBadgeType
import com.weilan.app.data.WeiboPost
import com.weilan.app.data.formatEpochRelativeTime
import com.weilan.app.ui.FloatingPillDock
import com.weilan.app.ui.MainTab
import com.weilan.app.ui.WeilanUiState
import com.weilan.app.ui.WeilanViewModel
import com.weilan.app.ui.components.GradientAvatar
import com.weilan.app.ui.components.WeiboPostCard
import com.weilan.app.ui.components.captureGlassBackdrop
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.LocalWeilanColors
import com.weilan.app.ui.theme.LocalWeilanPrefs
import com.weilan.app.ui.theme.WeilanRadius
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndHubScreen(
    page: String,
    state: WeilanUiState,
    viewModel: WeilanViewModel
) {
    val colors = LocalWeilanColors.current
    val prefs = LocalWeilanPrefs.current
    val custom = state.customSettings
    val context = LocalContext.current

    var showKeywordsDialog by remember { mutableStateOf(false) }
    var showBlockedUsersDialog by remember { mutableStateOf(false) }
    var showCustomTailDialog by remember { mutableStateOf(false) }
    var scanInputText by remember { mutableStateOf("") }

    // Draft state for "appearance" & "dockStyle": only applied & persisted when user clicks "保存"
    var draftCustom by remember(page, state.customSettings) { mutableStateOf(state.customSettings) }
    var draftLayoutStyle by remember(page, prefs.layoutStyle) { mutableStateOf(prefs.layoutStyle) }

    fun handleScanResult(rawInput: String) {
        val raw = rawInput.trim()
        if (raw.isEmpty()) {
            viewModel.showToast("未识别到有效内容")
            return
        }
        val uidMatch = Regex("weibo\\.(?:com|cn)/(?:u|profile)/(\\d+)").find(raw)
        when {
            uidMatch != null -> {
                val uid = uidMatch.groupValues[1]
                viewModel.closeAllSettings()
                viewModel.openUserProfile(uid)
            }
            raw.all { it.isDigit() } -> {
                viewModel.closeAllSettings()
                viewModel.openUserProfile(raw)
            }
            raw.startsWith("http://") || raw.startsWith("https://") -> {
                viewModel.openInAppWeb(raw, "扫码直达")
            }
            else -> {
                viewModel.closeAllSettings()
                viewModel.openSearchOverlay()
                viewModel.executeSearch(raw)
            }
        }
    }

    val qrScannerLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (!contents.isNullOrBlank()) {
            scanInputText = contents
            handleScanResult(contents)
        }
    }

    val pageTitle = when (page) {
        "main" -> "设置中心"
        "appearance" -> "外观与微博样式"
        "dockStyle" -> "Dock 栏样式"
        "nightMode" -> "夜间模式"
        "reading" -> "阅读与交互"
        "media" -> "媒体与省流"
        "privacy" -> "内容净化与隐私"
        "notify" -> "通知与触感"
        "general" -> "通用与关于"
        "hub:myActivity" -> "我的评论和赞"
        "hub:favorites" -> "我的收藏"
        "hub:supertopic" -> "超话社区"
        "hub:nearby" -> "附近的微博"
        "hub:history" -> "浏览历史"
        "hub:scan" -> "扫一扫"
        "hub:drafts" -> "草稿箱"
        else -> "设置"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Frosted Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.glass)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .clickable { viewModel.closeSettingsPage() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "返回",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = pageTitle,
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (page) {
                    "appearance" -> {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable {
                                    viewModel.setLayoutStyle(draftLayoutStyle)
                                    viewModel.updateCustomSettings { cur ->
                                        cur.copy(
                                            postFontSizeSp = draftCustom.postFontSizeSp,
                                            postLineHeightExtraSp = draftCustom.postLineHeightExtraSp,
                                            avatarShapeSquare = draftCustom.avatarShapeSquare,
                                            showActionButtons = draftCustom.showActionButtons,
                                            showBookmarkButton = draftCustom.showBookmarkButton,
                                            nameFollowAccent = draftCustom.nameFollowAccent,
                                            leftIndentBody = draftCustom.leftIndentBody
                                        )
                                    }
                                    viewModel.showToast("微博样式已保存")
                                    viewModel.closeSettingsPage()
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "保存",
                                color = colors.accentOn,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    "dockStyle" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.surface2)
                                    .clickable {
                                        val def = CustomAppSettings()
                                        draftCustom = draftCustom.copy(
                                            dockIconStyle = def.dockIconStyle,
                                            dockMaterial = def.dockMaterial,
                                            dockOpacity = def.dockOpacity,
                                            dockRefractionStrength = def.dockRefractionStrength,
                                            dockRefractionWidthDp = def.dockRefractionWidthDp,
                                            dockDispersion = def.dockDispersion,
                                            dockHighlight = def.dockHighlight,
                                            dockShadow = def.dockShadow,
                                            dockHeightDp = def.dockHeightDp,
                                            dockCornerRadiusDp = def.dockCornerRadiusDp
                                        )
                                        viewModel.showToast("已恢复默认预览，点击保存生效")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "恢复默认",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.accent)
                                    .clickable {
                                        viewModel.updateCustomSettings { cur ->
                                            cur.copy(
                                                dockIconStyle = draftCustom.dockIconStyle,
                                                dockMaterial = draftCustom.dockMaterial,
                                                dockOpacity = draftCustom.dockOpacity,
                                                dockRefractionStrength = draftCustom.dockRefractionStrength,
                                                dockRefractionWidthDp = draftCustom.dockRefractionWidthDp,
                                                dockDispersion = draftCustom.dockDispersion,
                                                dockHighlight = draftCustom.dockHighlight,
                                                dockShadow = draftCustom.dockShadow,
                                                dockHeightDp = draftCustom.dockHeightDp,
                                                dockCornerRadiusDp = draftCustom.dockCornerRadiusDp
                                            )
                                        }
                                        viewModel.showToast("Dock 栏样式已保存")
                                        viewModel.closeSettingsPage()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "保存",
                                    color = colors.accentOn,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    "hub:history" -> if (state.browseHistory.isNotEmpty()) {
                        Text(
                            text = "清空",
                            color = colors.accentText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(WeilanRadius.TagShape)
                                .clickable { viewModel.clearBrowseHistory() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    "main" -> Unit
                    else -> if (!page.startsWith("hub:")) {
                        Text(
                            text = "完成",
                            color = colors.accentText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(WeilanRadius.TagShape)
                                .clickable { viewModel.closeAllSettings() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Pinned Real WeiboPostCard Live Preview for Appearance Settings (100% identical to real feed)
        if (page == "appearance") {
            var previewLiked by remember { mutableStateOf(true) }
            var previewBookmarked by remember { mutableStateOf(false) }
            val previewPost = remember(custom.customTail, previewLiked, previewBookmarked) {
                WeiboPost(
                    id = -1L,
                    rawMid = "preview",
                    authorUid = "",
                    author = "微澜体验官",
                    avatarChar = "澜",
                    avatarStart = Color(0xFFF59E0B),
                    avatarEnd = Color(0xFFF97316),
                    verified = true,
                    verifiedBadge = VerifiedBadgeType.RED_V,
                    vipLevel = 6,
                    isSvip = true,
                    time = "刚刚",
                    source = custom.customTail.ifBlank { "Weilan Android" },
                    text = "拖动下方滑块或切换开关，字号、行距、头像形状与卡片风格会实时生效并自动本地保存。 #微澜客户端# @Weilan",
                    likes = if (previewLiked) 96 else 95,
                    reposts = 12,
                    commentsCount = 28,
                    liked = previewLiked,
                    bookmarked = previewBookmarked
                )
            }
            val previewPrefs = prefs.copy(
                layoutStyle = draftLayoutStyle,
                postFontSizeSp = draftCustom.postFontSizeSp,
                postLineHeightExtraSp = draftCustom.postLineHeightExtraSp,
                avatarShapeSquare = draftCustom.avatarShapeSquare,
                showActionButtons = draftCustom.showActionButtons,
                showBookmarkButton = draftCustom.showBookmarkButton,
                nameFollowAccent = draftCustom.nameFollowAccent,
                leftIndentBody = draftCustom.leftIndentBody
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(top = 6.dp, bottom = 4.dp)
            ) {
                CompositionLocalProvider(LocalWeilanPrefs provides previewPrefs) {
                    WeiboPostCard(
                        post = previewPost,
                        onPostClick = {},
                        onImageClick = {},
                        onVideoClick = {},
                        onLikeClick = { previewLiked = !previewLiked },
                        onRepostClick = { viewModel.showToast("预览卡片：点击转发") },
                        onBookmarkClick = { previewBookmarked = !previewBookmarked },
                        onMoreClick = {},
                        requireLongPressLike = custom.longPressLike,
                        onLongPressHint = { viewModel.showToast("已开启防误触：请长按点赞") }
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Pinned Real FloatingPillDock Live Preview Stage (captures real underlying text & media for true AGSL refraction)
        if (page == "dockStyle") {
            var previewTab by remember { mutableStateOf(MainTab.HOME) }
            val previewBackdropLayer = rememberGraphicsLayer()
            var previewBackdropOrigin by remember { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                contentAlignment = Alignment.Center
            ) {
                // Captured high-contrast mini feed content behind Dock so real optical refraction & dispersion are immediately visible
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { previewBackdropOrigin = it.positionInRoot() }
                        .captureGlassBackdrop(previewBackdropLayer)
                        .background(
                            Brush.linearGradient(
                                colors = if (prefs.isDark) {
                                    listOf(Color(0xFF0B1120), Color(0xFF1E1B4B), Color(0xFF0F2942))
                                } else {
                                    listOf(Color(0xFFE0F2FE), Color(0xFFFCE7F3), Color(0xFFFEF3C7))
                                }
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("微澜液态玻璃实时折射预览", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("#LiquidGlass# 观察边缘折射畸变、色散与透明度", color = colors.accentText, fontSize = 11.5.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(WeilanRadius.InnerShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFFB923C))))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(WeilanRadius.InnerShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8))))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(WeilanRadius.InnerShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFE879F9))))
                            )
                        }
                    }
                }

                FloatingPillDock(
                    currentTab = previewTab,
                    hasUnreadInbox = true,
                    settings = draftCustom,
                    backdropLayer = previewBackdropLayer,
                    backdropOriginInRoot = previewBackdropOrigin,
                    onSelectTab = { previewTab = it },
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
            HorizontalDivider(thickness = 0.7.dp, color = colors.border)
        }

        // Page Body (Feed-like hub pages use exact HomeScreen spacing with zero double padding!)
        val isFeedStyleListPage = page == "hub:favorites" || page == "hub:history"
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = if (isFeedStyleListPage) {
                PaddingValues(top = 8.dp, bottom = 42.dp)
            } else {
                PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 42.dp)
            },
            verticalArrangement = if (isFeedStyleListPage) Arrangement.Top else Arrangement.spacedBy(12.dp)
        ) {
            when (page) {
                "main" -> {
                    item {
                        SettingsSectionCard(title = "体验与视觉") {
                            SettingsNavRow(
                                title = "外观与微博样式",
                                subtitle = "实时预览 · 字号行距 · 卡片/极简流 · 头像与元素",
                                onClick = { viewModel.openSettingsPage("appearance") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "Dock 栏样式",
                                subtitle = "线性/扁平图标 · 磨砂/液态玻璃 · 折射/色散/光影/高度圆角",
                                onClick = { viewModel.openSettingsPage("dockStyle") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "夜间模式",
                                subtitle = "OLED 纯黑 · 跟随系统深色 · 夜间柔化图片",
                                onClick = { viewModel.openSettingsPage("nightMode") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "阅读与交互",
                                subtitle = "预读加载 · 长按防误触点赞 · 楼中楼排序 · 底栏隐藏",
                                onClick = { viewModel.openSettingsPage("reading") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "媒体与省流",
                                subtitle = "图片画质(${custom.imageQualityMode}) · 自动播放 · 清理缓存",
                                onClick = { viewModel.openSettingsPage("media") }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "净化与系统") {
                            SettingsNavRow(
                                title = "内容净化与隐私",
                                subtitle = "关键词屏蔽(${state.blockedKeywords.size}) · 黑名单(${state.blockedUsers.size}) · 隐藏热搜",
                                onClick = { viewModel.openSettingsPage("privacy") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "通知与触感",
                                subtitle = "特别关注提醒 · 静音模式 · 触觉振动反馈",
                                onClick = { viewModel.openSettingsPage("notify") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "通用与关于",
                                subtitle = "语言 · 内置浏览器 · 微博尾巴 · V${BuildConfig.VERSION_NAME}",
                                onClick = { viewModel.openSettingsPage("general") }
                            )
                        }
                    }
                }

                "appearance" -> {
                    item {
                        SettingsSectionCard(title = "字号与版式（点击右上角「保存」生效）") {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("正文字号", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${draftCustom.postFontSizeSp.roundToInt()} sp", color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = draftCustom.postFontSizeSp,
                                    onValueChange = { v -> draftCustom = draftCustom.copy(postFontSizeSp = v) },
                                    valueRange = 12f..19f,
                                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                )
                            }
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("正文行距增量", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("+${draftCustom.postLineHeightExtraSp.roundToInt()}", color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = draftCustom.postLineHeightExtraSp,
                                    onValueChange = { v -> draftCustom = draftCustom.copy(postLineHeightExtraSp = v) },
                                    valueRange = 0f..10f,
                                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                )
                            }
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "卡片风格（关闭切换极简分割线）",
                                subtitle = "同步作用于首页、热门流与评论区",
                                checked = draftLayoutStyle == FeedLayoutStyle.CARD,
                                onCheckedChange = {
                                    draftLayoutStyle = if (it) FeedLayoutStyle.CARD else FeedLayoutStyle.DIVIDER
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "头像形状",
                                subtitle = if (draftCustom.avatarShapeSquare) "圆角方形 (8dp)" else "标准圆形",
                                onClick = {
                                    draftCustom = draftCustom.copy(avatarShapeSquare = !draftCustom.avatarShapeSquare)
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "显示底部互动按钮",
                                subtitle = "微博正文下方显示转发、评论、点赞操作栏",
                                checked = draftCustom.showActionButtons,
                                onCheckedChange = { v -> draftCustom = draftCustom.copy(showActionButtons = v) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "同时显示收藏按钮",
                                subtitle = "在互动栏右侧显示快捷收藏图标",
                                checked = draftCustom.showBookmarkButton,
                                onCheckedChange = { v -> draftCustom = draftCustom.copy(showBookmarkButton = v) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "昵称跟随主题色",
                                subtitle = "使用当前 Material You 强调色高亮博主昵称",
                                checked = draftCustom.nameFollowAccent,
                                onCheckedChange = { v -> draftCustom = draftCustom.copy(nameFollowAccent = v) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "正文与头像左侧对齐留白",
                                subtitle = "正文与媒体区缩进至昵称左缘，提升视觉对齐感",
                                checked = draftCustom.leftIndentBody,
                                onCheckedChange = { v -> draftCustom = draftCustom.copy(leftIndentBody = v) }
                            )
                        }
                    }
                }

                "dockStyle" -> {
                    item {
                        SettingsSectionCard(title = "图标与材质风格") {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("图标风格", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(WeilanRadius.InnerShape)
                                        .background(colors.surface2)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("outline" to "线性图标", "filled" to "扁平图标").forEach { (id, label) ->
                                        val selected = draftCustom.dockIconStyle == id
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(WeilanRadius.TagShape)
                                                .background(if (selected) colors.surface else Color.Transparent)
                                                .clickable { draftCustom = draftCustom.copy(dockIconStyle = id) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Text("Dock 材质", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(WeilanRadius.InnerShape)
                                        .background(colors.surface2)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("classic" to "经典悬浮", "frosted" to "磨砂玻璃", "liquid" to "液态玻璃").forEach { (id, label) ->
                                        val selected = draftCustom.dockMaterial == id
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(WeilanRadius.TagShape)
                                                .background(if (selected) colors.surface else Color.Transparent)
                                                .clickable { draftCustom = draftCustom.copy(dockMaterial = id) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) colors.textPrimary else colors.textSecondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "透明度与光影") {
                            SettingsSliderRow(
                                title = "底栏不透明度",
                                valueLabel = "${(draftCustom.dockOpacity * 100).roundToInt()}%",
                                value = draftCustom.dockOpacity,
                                valueRange = 0f..1f,
                                onValueChange = { draftCustom = draftCustom.copy(dockOpacity = it) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSliderRow(
                                title = "高光强度",
                                valueLabel = "${(draftCustom.dockHighlight * 100).roundToInt()}%",
                                value = draftCustom.dockHighlight,
                                valueRange = 0f..1f,
                                onValueChange = { draftCustom = draftCustom.copy(dockHighlight = it) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSliderRow(
                                title = "阴影强度",
                                valueLabel = "${(draftCustom.dockShadow * 100).roundToInt()}%",
                                value = draftCustom.dockShadow,
                                valueRange = 0f..1f,
                                onValueChange = { draftCustom = draftCustom.copy(dockShadow = it) }
                            )
                        }
                    }

                    if (draftCustom.dockMaterial == "liquid") {
                        item {
                            SettingsSectionCard(title = "液态玻璃折射与色散") {
                                SettingsSliderRow(
                                    title = "边缘折射强度",
                                    valueLabel = "${(draftCustom.dockRefractionStrength * 100).roundToInt()}%",
                                    value = draftCustom.dockRefractionStrength,
                                    valueRange = 0f..1f,
                                    onValueChange = { draftCustom = draftCustom.copy(dockRefractionStrength = it) }
                                )
                                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                                SettingsSliderRow(
                                    title = "折射边缘宽度",
                                    valueLabel = "${"%.1f".format(draftCustom.dockRefractionWidthDp)} dp",
                                    value = draftCustom.dockRefractionWidthDp,
                                    valueRange = 0.5f..4.0f,
                                    onValueChange = { draftCustom = draftCustom.copy(dockRefractionWidthDp = it) }
                                )
                                HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                                SettingsSliderRow(
                                    title = "色散强度",
                                    valueLabel = "${(draftCustom.dockDispersion * 100).roundToInt()}%",
                                    value = draftCustom.dockDispersion,
                                    valueRange = 0f..1f,
                                    onValueChange = { draftCustom = draftCustom.copy(dockDispersion = it) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "尺寸与圆角") {
                            SettingsSliderRow(
                                title = "Dock 高度",
                                valueLabel = "${draftCustom.dockHeightDp.roundToInt()} dp",
                                value = draftCustom.dockHeightDp,
                                valueRange = 48f..72f,
                                onValueChange = { draftCustom = draftCustom.copy(dockHeightDp = it) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSliderRow(
                                title = "Dock 圆角",
                                valueLabel = "${draftCustom.dockCornerRadiusDp.roundToInt()} dp",
                                value = draftCustom.dockCornerRadiusDp,
                                valueRange = 12f..36f,
                                onValueChange = { draftCustom = draftCustom.copy(dockCornerRadiusDp = it) }
                            )
                        }
                    }
                }

                "nightMode" -> {
                    item {
                        SettingsSectionCard(title = "夜间模式") {
                            SettingsSwitchRow(
                                title = "夜间模式（OLED 纯黑）",
                                subtitle = "立即切换纯黑深色 / 瓷白浅色",
                                checked = prefs.isDark,
                                onCheckedChange = { viewModel.setDarkTheme(it) }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "跟随系统深色模式",
                                subtitle = "自动适配 Android 系统夜间设置",
                                checked = custom.nightFollowSystem,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(nightFollowSystem = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "夜间模式柔化图片亮度",
                                subtitle = "暗光环境下略微压暗缩略图以减少刺眼",
                                checked = custom.dimImageInDark,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(dimImageInDark = v) } }
                            )
                        }
                    }
                }

                "reading" -> {
                    item {
                        SettingsSectionCard(title = "信息流与手势") {
                            SettingsSwitchRow(
                                title = "预读模式",
                                subtitle = "滑到底部前提前触发下一页加载，减少等待",
                                checked = custom.preloadFeed,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(preloadFeed = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "滑动时自动隐藏底栏",
                                subtitle = "下滑浏览信息流时收起悬浮 Dock，上滑立即回弹",
                                checked = custom.hideDockOnScroll,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(hideDockOnScroll = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "重复点击首页 Tab 刷新",
                                subtitle = "关闭则仅回到顶部而不主动刷新时间线",
                                checked = custom.doubleTapHomeRefresh,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(doubleTapHomeRefresh = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "冷启动自动刷新时间线",
                                subtitle = "打开应用时自动拉取最新关注微博",
                                checked = custom.launchAutoRefresh,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(launchAutoRefresh = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "点赞需长按触发",
                                subtitle = "防止单手滑动时单击误触点赞",
                                checked = custom.longPressLike,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(longPressLike = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "开启一键快转",
                                subtitle = "关闭则点击转发直接弹出编辑转发语窗口",
                                checked = custom.enableFastRepost,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(enableFastRepost = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            val fabOptions = listOf("发微博", "刷新时间线", "回到顶部", "隐藏按钮")
                            SettingsNavRow(
                                title = "首页 FAB 快捷功能",
                                subtitle = custom.fabAction,
                                onClick = {
                                    val next = fabOptions[(fabOptions.indexOf(custom.fabAction) + 1) % fabOptions.size]
                                    viewModel.updateCustomSettings { it.copy(fabAction = next) }
                                    viewModel.showToast("FAB 功能已切换为：$next")
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "FAB 按钮移至左侧",
                                subtitle = "方便左手单手握持操作",
                                checked = custom.fabOnLeft,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(fabOnLeft = v) } }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "评论与看图交互") {
                            SettingsSwitchRow(
                                title = "评论楼中楼预览",
                                subtitle = "在正文评论区直接展示前 2 条楼中楼回复",
                                checked = custom.showSubCommentsPreview,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(showSubCommentsPreview = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "评论默认按时间排序",
                                subtitle = "关闭则默认按热度排序",
                                checked = custom.subCommentByTime,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(subCommentByTime = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "看图器单击/下拉返回",
                                subtitle = "符合原生相册直觉的看图退出手势",
                                checked = custom.tapDragImageBack,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(tapDragImageBack = v) } }
                            )
                        }
                    }
                }

                "media" -> {
                    item {
                        SettingsSectionCard(title = "画质与流量") {
                            val imgOpts = listOf("自动", "Wi-Fi 原图", "始终省流标清", "始终原图")
                            SettingsNavRow(
                                title = "微博图片加载质量",
                                subtitle = custom.imageQualityMode,
                                onClick = {
                                    val next = imgOpts[(imgOpts.indexOf(custom.imageQualityMode) + 1) % imgOpts.size]
                                    viewModel.updateCustomSettings { it.copy(imageQualityMode = next) }
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            val autoOpts = listOf("从不", "仅 Wi-Fi", "始终自动播放")
                            SettingsNavRow(
                                title = "自动播放视频与动图",
                                subtitle = custom.autoPlayVideoMode,
                                onClick = {
                                    val next = autoOpts[(autoOpts.indexOf(custom.autoPlayVideoMode) + 1) % autoOpts.size]
                                    viewModel.updateCustomSettings { it.copy(autoPlayVideoMode = next) }
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            val qOpts = listOf("标清", "高清 720P", "超清 1080P")
                            SettingsNavRow(
                                title = "视频默认清晰度",
                                subtitle = custom.videoQualityMode,
                                onClick = {
                                    val next = qOpts[(qOpts.indexOf(custom.videoQualityMode) + 1) % qOpts.size]
                                    viewModel.updateCustomSettings { it.copy(videoQualityMode = next) }
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "保存图片默认保存原图",
                                subtitle = "下载无损原始分辨率图片至相册",
                                checked = custom.saveOriginalImage,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(saveOriginalImage = v) } }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "存储与缓存") {
                            SettingsNavRow(
                                title = "图片保存路径",
                                subtitle = "/Pictures/Weilan",
                                onClick = { viewModel.showToast("当前保存目录：/Pictures/Weilan") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "清除图片与本地缓存",
                                subtitle = "释放 Coil 图片磁盘缓存与本地时间线缓存",
                                onClick = { viewModel.clearImageCache() }
                            )
                        }
                    }
                }

                "privacy" -> {
                    item {
                        SettingsSectionCard(title = "信息流净化") {
                            SettingsNavRow(
                                title = "关键词屏蔽",
                                subtitle = if (state.blockedKeywords.isEmpty()) "未设置屏蔽词"
                                else "${state.blockedKeywords.joinToString("、")} (${state.blockedKeywords.size} 条)",
                                onClick = { showKeywordsDialog = true }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "黑名单管理",
                                subtitle = if (state.blockedUsers.isEmpty()) "当前黑名单为空"
                                else "已屏蔽 ${state.blockedUsers.size} 位用户",
                                onClick = { showBlockedUsersDialog = true }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "隐藏热门搜索榜",
                                subtitle = "搜索页仅保留搜索框与搜索历史，免受热搜打扰",
                                checked = custom.hideHotSearchBoard,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(hideHotSearchBoard = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "消息页折叠订阅类私信",
                                subtitle = "自动归档营销号与订阅类消息",
                                checked = custom.muteSubscriptionDm,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(muteSubscriptionDm = v) } }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "隐私偏好") {
                            SettingsSwitchRow(
                                title = "记录搜索历史",
                                subtitle = "关闭后搜索关键词不会写入本地历史记录",
                                checked = custom.recordHotSearchHistory,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(recordHotSearchHistory = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "清空浏览历史",
                                subtitle = "当前已记录 ${state.browseHistory.size} 条本地浏览足迹",
                                onClick = { viewModel.clearBrowseHistory() }
                            )
                        }
                    }
                }

                "notify" -> {
                    item {
                        SettingsSectionCard(title = "消息提醒") {
                            SettingsSwitchRow(
                                title = "特别关注发博提醒",
                                subtitle = "优先提示特别关注博主的最新动态",
                                checked = custom.specialFollowNotify,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(specialFollowNotify = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "系统通知通道管理",
                                subtitle = "跳转 Android 系统设置调整铃声、横幅与角标",
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        context.startActivity(intent)
                                    }.onFailure {
                                        viewModel.showToast("无法打开系统通知设置")
                                    }
                                }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "声音与触觉") {
                            SettingsSwitchRow(
                                title = "应用内静音模式",
                                subtitle = "关闭刷新与交互提示音",
                                checked = custom.muteAppSounds,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(muteAppSounds = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "轻触觉振动反馈",
                                subtitle = "发布微博、评论与点赞时提供细腻震感",
                                checked = custom.hapticFeedback,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(hapticFeedback = v) } }
                            )
                        }
                    }
                }

                "general" -> {
                    item {
                        SettingsSectionCard(title = "常规") {
                            val langs = listOf("跟随系统", "简体中文", "繁體中文", "English")
                            SettingsNavRow(
                                title = "显示语言",
                                subtitle = custom.language,
                                onClick = {
                                    val next = langs[(langs.indexOf(custom.language) + 1) % langs.size]
                                    viewModel.updateCustomSettings { it.copy(language = next) }
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsSwitchRow(
                                title = "使用内置浏览器",
                                subtitle = "外链与头条文章优先在微澜内打开",
                                checked = custom.useInAppBrowser,
                                onCheckedChange = { v -> viewModel.updateCustomSettings { it.copy(useInAppBrowser = v) } }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "自定义微博尾巴显示",
                                subtitle = custom.customTail,
                                onClick = { showCustomTailDialog = true }
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(title = "关于微澜") {
                            SettingsNavRow(
                                title = "当前版本",
                                subtitle = "Weilan V${BuildConfig.VERSION_NAME} · Material You 极简客户端",
                                onClick = { viewModel.showToast("当前已是最新版本 V${BuildConfig.VERSION_NAME}") }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "开源仓库",
                                subtitle = "github.com/Yoiiii/weilan-android",
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Yoiiii/weilan-android"))
                                    )
                                }
                            )
                        }
                    }
                }

                // --- Feature Hub Pages (我的常用 8 大功能) ---
                "hub:myActivity" -> {
                    val itemsList = state.notifications.filter { it.type == "评论" || it.type == "赞" || it.type == "@我" }
                    if (itemsList.isEmpty()) {
                        item {
                            EmptyHubPlaceholder("暂无评论和赞记录", "收到新的评论、赞或 @我 互动后会同步显示在这里")
                        }
                    } else {
                        items(itemsList, key = { "act_${it.id}" }) { n ->
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    GradientAvatar(
                                        char = n.avatarChar,
                                        startColor = n.avatarStart,
                                        endColor = n.avatarEnd,
                                        size = 38.dp,
                                        avatarUrl = n.avatarUrl
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(n.user, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(n.time, color = colors.textTertiary, fontSize = 11.sp)
                                        }
                                        Text(n.text, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                "hub:favorites" -> {
                    if (state.isLoadingFavorites) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                            }
                        }
                    } else if (state.favoritesPosts.isEmpty()) {
                        item {
                            EmptyHubPlaceholder("暂无收藏微博", "点击微博右下角收藏图标，内容将保存在这里")
                        }
                    } else {
                        items(state.favoritesPosts, key = { "fav_${it.id}" }) { post ->
                            WeiboPostCard(
                                post = post,
                                onPostClick = { viewModel.openDetail(post.id) },
                                onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
                                onAvatarClick = { viewModel.handleAvatarClick(post.authorUid, post.author, post.isLive, post.liveRoomUrl) },
                                onImageClick = { idx -> viewModel.openLightbox(post.id, idx) },
                                onQuoteImageClick = { idx -> viewModel.openLightbox(post.id, idx, isQuoteMedia = true) },
                                onVideoClick = { viewModel.openVideo(post.id) },
                                onExpandText = { viewModel.expandLongText(post.id, isQuote = false) },
                                onExpandQuoteText = { viewModel.expandLongText(post.id, isQuote = true) },
                                onLikeClick = { viewModel.toggleLike(post.id) },
                                onRepostClick = { viewModel.repost(post.id) },
                                onBookmarkClick = { viewModel.toggleBookmark(post.id) },
                                onMoreClick = { viewModel.openPostMenu(post.id) }
                            )
                        }
                    }
                }

                "hub:supertopic" -> {
                    item {
                        SettingsSectionCard(title = "超话社区") {
                            SettingsNavRow(
                                title = "我关注的超话",
                                subtitle = "查看已关注超话与一键每日签到",
                                onClick = {
                                    viewModel.openInAppWeb("https://m.weibo.cn/p/100803_-_page_my_follow_super", "我关注的超话")
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "超话广场",
                                subtitle = "探索数码、摄影、游戏、体育等热门超话社区",
                                onClick = {
                                    viewModel.openInAppWeb("https://m.weibo.cn/p/100803", "超话广场")
                                }
                            )
                        }
                    }
                }

                "hub:nearby" -> {
                    item {
                        SettingsSectionCard(title = "同城与附近") {
                            SettingsNavRow(
                                title = "附近的微博广场",
                                subtitle = "浏览同城热点与周边新鲜动态",
                                onClick = {
                                    viewModel.openInAppWeb("https://m.weibo.cn/p/102803_ctg1_600059_-_ctg1_600059", "附近的微博")
                                }
                            )
                            HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                            SettingsNavRow(
                                title = "同城热门搜索",
                                subtitle = "快速检索本地热门话题",
                                onClick = {
                                    viewModel.closeAllSettings()
                                    viewModel.openSearchOverlay()
                                }
                            )
                        }
                    }
                }

                "hub:history" -> {
                    val isCard = prefs.layoutStyle == FeedLayoutStyle.CARD
                    if (state.browseHistory.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                EmptyHubPlaceholder("暂无浏览历史", "打开任意微博详情页后会自动记录本地浏览足迹")
                            }
                        }
                    } else {
                        items(state.browseHistory, key = { "hist_${it.postId}_${it.viewedAtEpoch}" }) { item ->
                            val rowBody: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (state.findPostById(item.postId) != null) {
                                                viewModel.closeAllSettings()
                                                viewModel.openDetail(item.postId)
                                            } else {
                                                viewModel.openInAppWeb("https://m.weibo.cn/detail/${item.rawMid}", "${item.author}的微博")
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(item.author, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(formatEpochRelativeTime(item.viewedAtEpoch, "刚刚"), color = colors.textTertiary, fontSize = 11.sp)
                                    }
                                    Text(
                                        text = item.snippet,
                                        color = colors.textSecondary,
                                        fontSize = prefs.effectiveBodySize,
                                        lineHeight = prefs.effectiveLineHeight,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
                                ) {
                                    rowBody()
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                                    rowBody()
                                    HorizontalDivider(thickness = 0.7.dp, color = colors.divider)
                                }
                            }
                        }
                    }
                }

                "hub:scan" -> {
                    item {
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(WeilanRadius.CardShape)
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = "扫一扫",
                                        tint = colors.accent,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Text("相机扫一扫", color = colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "扫描微博个人二维码、微博链接二维码或任意条码",
                                    color = colors.textTertiary,
                                    fontSize = 12.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(WeilanRadius.PillShape)
                                        .background(colors.accent)
                                        .clickable {
                                            val opts = ScanOptions().apply {
                                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                                setPrompt("将微博二维码放入取景框内自动识别")
                                                setBeepEnabled(false)
                                                setBarcodeImageEnabled(false)
                                                setOrientationLocked(false)
                                            }
                                            qrScannerLauncher.launch(opts)
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("开启相机扫码", color = colors.accentOn, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = WeilanRadius.CardShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("或手动粘贴链接 / UID 直达", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                BasicTextField(
                                    value = scanInputText,
                                    onValueChange = { scanInputText = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(WeilanRadius.InnerShape)
                                        .background(colors.surface2)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    decorationBox = { inner ->
                                        if (scanInputText.isEmpty()) {
                                            Text("https://weibo.com/... 或输入博主 UID", color = colors.textTertiary, fontSize = 12.5.sp)
                                        }
                                        inner()
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(WeilanRadius.PillShape)
                                        .background(colors.surface2)
                                        .clickable { handleScanResult(scanInputText) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("识别打开", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                "hub:drafts" -> {
                    if (state.drafts.isEmpty()) {
                        item {
                            EmptyHubPlaceholder("草稿箱为空", "在发微博页面点击「存草稿」即可把未写完的内容保存在本地")
                        }
                    } else {
                        items(state.drafts, key = { "draft_${it.id}" }) { draft ->
                            Surface(
                                shape = WeilanRadius.CardShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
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
                                        Text(
                                            text = "保存于 ${formatEpochRelativeTime(draft.savedAtEpoch, "刚刚")}",
                                            color = colors.textTertiary,
                                            fontSize = 11.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                text = "继续编辑",
                                                color = colors.accentText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable { viewModel.resumeDraft(draft) }
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "删除草稿",
                                                tint = colors.textTertiary,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { viewModel.deleteDraft(draft.id) }
                                            )
                                        }
                                    }
                                    Text(
                                        text = draft.text,
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Blocked Keywords Manager Dialog
    if (showKeywordsDialog) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showKeywordsDialog = false },
            containerColor = colors.surface,
            title = { Text("关键词屏蔽管理", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .weight(1f)
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.surface2)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            decorationBox = { inner ->
                                if (input.isEmpty()) Text("输入屏蔽词…", color = colors.textTertiary, fontSize = 12.5.sp)
                                inner()
                            }
                        )
                        Box(
                            modifier = Modifier
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.accent)
                                .clickable {
                                    if (input.isNotBlank()) {
                                        viewModel.addBlockedKeyword(input)
                                        input = ""
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("添加", color = colors.accentOn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.blockedKeywords.forEach { kw ->
                            Row(
                                modifier = Modifier
                                    .clip(WeilanRadius.TagShape)
                                    .background(colors.surface2)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(kw, color = colors.textPrimary, fontSize = 12.sp)
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "删除",
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(13.dp).clickable { viewModel.removeBlockedKeyword(kw) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeywordsDialog = false }) {
                    Text("完成", color = colors.accentText)
                }
            }
        )
    }

    // Blocked Users Manager Dialog
    if (showBlockedUsersDialog) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBlockedUsersDialog = false },
            containerColor = colors.surface,
            title = { Text("黑名单管理", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .weight(1f)
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.surface2)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            decorationBox = { inner ->
                                if (input.isEmpty()) Text("输入博主昵称拉黑…", color = colors.textTertiary, fontSize = 12.5.sp)
                                inner()
                            }
                        )
                        Box(
                            modifier = Modifier
                                .clip(WeilanRadius.InnerShape)
                                .background(colors.accent)
                                .clickable {
                                    if (input.isNotBlank()) {
                                        viewModel.addBlockedUser(input)
                                        input = ""
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("拉黑", color = colors.accentOn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (state.blockedUsers.isEmpty()) {
                        Text("当前没有被拉黑的用户", color = colors.textTertiary, fontSize = 12.sp)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.blockedUsers.forEach { user ->
                                Row(
                                    modifier = Modifier
                                        .clip(WeilanRadius.TagShape)
                                        .background(colors.surface2)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(user, color = colors.textPrimary, fontSize = 12.sp)
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "移除",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(13.dp).clickable { viewModel.removeBlockedUser(user) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedUsersDialog = false }) {
                    Text("完成", color = colors.accentText)
                }
            }
        )
    }

    // Custom Tail Dialog
    if (showCustomTailDialog) {
        var tailInput by remember { mutableStateOf(custom.customTail) }
        AlertDialog(
            onDismissRequest = { showCustomTailDialog = false },
            containerColor = colors.surface,
            title = { Text("自定义微博尾巴", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                BasicTextField(
                    value = tailInput,
                    onValueChange = { tailInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(WeilanRadius.InnerShape)
                        .background(colors.surface2)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateCustomSettings { it.copy(customTail = tailInput.trim().ifBlank { "Weilan Android" }) }
                    showCustomTailDialog = false
                }) {
                    Text("保存", color = colors.accentText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTailDialog = false }) {
                    Text("取消", color = colors.textTertiary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalWeilanColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = colors.accentText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = WeilanRadius.CardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.textTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalWeilanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.textTertiary, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.surface2
            )
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalWeilanColors.current
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(valueLabel, color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
        )
    }
}

@Composable
private fun EmptyHubPlaceholder(title: String, desc: String) {
    val colors = LocalWeilanColors.current
    Surface(
        shape = WeilanRadius.CardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 36.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = colors.textTertiary, fontSize = 12.sp)
        }
    }
}
