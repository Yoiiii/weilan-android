package com.weilan.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.weilan.app.data.CustomAppSettings
import com.weilan.app.ui.components.applyDockBackdropEffect
import com.weilan.app.ui.components.captureGlassBackdrop
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weilan.app.ui.components.LocalOpenInAppUrl
import com.weilan.app.ui.components.LocalPreferOriginalImage
import com.weilan.app.ui.theme.WeilanRadius
import com.weilan.app.ui.screens.ChatDetailScreen
import com.weilan.app.ui.screens.ComposeScreen
import com.weilan.app.ui.screens.DiscoverScreen
import com.weilan.app.ui.screens.GalleryLightboxOverlay
import com.weilan.app.ui.screens.GlobalSearchOverlayScreen
import com.weilan.app.ui.screens.HomeScreen
import com.weilan.app.ui.screens.InAppWebViewScreen
import com.weilan.app.ui.screens.InboxScreen
import com.weilan.app.ui.screens.LiveRoomScreen
import com.weilan.app.ui.screens.PostDetailScreen
import com.weilan.app.ui.screens.ProfileScreen
import com.weilan.app.ui.screens.ProfileSubPageScreen
import com.weilan.app.ui.screens.SettingsAndHubScreen
import com.weilan.app.ui.screens.SingleImageLightboxOverlay
import com.weilan.app.ui.screens.SubCommentDetailScreen
import com.weilan.app.ui.screens.UserProfileScreen
import com.weilan.app.ui.screens.VideoPlayerOverlay
import com.weilan.app.ui.screens.WeiboLoginScreen
import com.weilan.app.ui.theme.LocalWeilanColors
import kotlinx.coroutines.delay

@Composable
fun WeilanApp(viewModel: WeilanViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalWeilanColors.current
    val context = LocalContext.current

    // Auto-dismiss toast
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(1800)
            viewModel.clearToast()
        }
    }

    // Predictive Back handling for overlays, sub-pages, search state & non-home tabs
    BackHandler(
        enabled = state.loginScreenOpen ||
            state.activeWebPage != null ||
            state.composeOpen ||
            state.activeRepostPostId != null ||
            state.activeLiveRoom != null ||
            state.standaloneImage != null ||
            state.lightbox != null ||
            state.activeVideoPostId != null ||
            state.activeUserProfile != null ||
            state.isLoadingUserProfile ||
            state.activeSubComment != null ||
            state.activeDetailPostId != null ||
            state.activeChatId != null ||
            state.activeProfileSubPage != null ||
            state.activeSettingsPage != null ||
            state.searchOverlayOpen ||
            state.currentTab != MainTab.HOME
    ) {
        when {
            state.loginScreenOpen -> viewModel.closeLoginScreen()
            state.activeWebPage != null -> viewModel.closeInAppWeb()
            state.composeOpen -> viewModel.setComposeOpen(false)
            state.activeRepostPostId != null -> viewModel.closeRepostSheet()
            state.activeLiveRoom != null -> viewModel.closeLiveRoom()
            state.standaloneImage != null -> viewModel.closeStandaloneImage()
            state.lightbox != null -> viewModel.closeLightbox()
            state.activeVideoPostId != null -> viewModel.closeVideo()
            state.activeUserProfile != null || state.isLoadingUserProfile -> viewModel.closeUserProfile()
            state.activeSubComment != null -> viewModel.closeSubCommentSheet()
            state.activeDetailPostId != null -> viewModel.closeDetail()
            state.activeChatId != null -> viewModel.closeChat()
            state.activeProfileSubPage != null -> viewModel.closeProfileSubPage()
            state.activeSettingsPage != null -> viewModel.closeSettingsPage()
            state.searchOverlayOpen -> {
                if (state.searchResults != null || state.searchQuery.isNotBlank()) viewModel.clearSearch()
                else viewModel.closeSearchOverlay()
            }
            state.currentTab != MainTab.HOME -> viewModel.selectTab(MainTab.HOME)
        }
    }

    val pushEnter = slideInHorizontally(
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
    ) { it } + fadeIn(tween(200))
    val pushExit = slideOutHorizontally(animationSpec = tween(220)) { it } + fadeOut(tween(180))

    val imageZoomEnter = scaleIn(
        initialScale = 0.84f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    ) + fadeIn(tween(200))
    val imageZoomExit = scaleOut(
        targetScale = 0.88f,
        animationSpec = tween(170)
    ) + fadeOut(tween(170))

    CompositionLocalProvider(
        LocalOpenInAppUrl provides { url, title ->
            if (state.customSettings.useInAppBrowser) {
                viewModel.openInAppWeb(url, title)
            } else {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                }
            }
        },
        LocalPreferOriginalImage provides state.wifiOriginalImage
    ) {
    val backdropLayer = rememberGraphicsLayer()
    var backdropOrigin by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        // 1. Primary 4-Tab Content captured into backdropLayer for real-time Liquid/Frosted Glass refraction
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { backdropOrigin = it.positionInRoot() }
                .captureGlassBackdrop(backdropLayer)
        ) {
            AnimatedContent(
                targetState = state.currentTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally(tween(240)) { if (forward) it / 8 else -it / 8 } + fadeIn(tween(220))
                    val exit = slideOutHorizontally(tween(180)) { if (forward) -it / 10 else it / 10 } + fadeOut(tween(160))
                    enter togetherWith exit
                },
                label = "mainTabTransition"
            ) { tab ->
                when (tab) {
                    MainTab.HOME -> HomeScreen(state, viewModel)
                    MainTab.DISCOVER -> DiscoverScreen(state, viewModel)
                    MainTab.INBOX -> InboxScreen(state, viewModel)
                    MainTab.PROFILE -> ProfileScreen(state, viewModel)
                }
            }
        }

        // 2. Floating Compose Squircle FAB (honors fabAction & fabOnLeft)
        val fabAction = state.customSettings.fabAction
        val showFab = state.currentTab == MainTab.HOME &&
            fabAction != "隐藏按钮" &&
            !state.dockHiddenByScroll &&
            state.activeDetailPostId == null &&
            state.activeVideoPostId == null &&
            !state.searchOverlayOpen &&
            state.activeSettingsPage == null
        AnimatedVisibility(
            visible = showFab,
            enter = scaleIn(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(180)),
            exit = scaleOut(tween(150)) + fadeOut(tween(150)),
            modifier = Modifier
                .align(if (state.customSettings.fabOnLeft) Alignment.BottomStart else Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    start = if (state.customSettings.fabOnLeft) 18.dp else 0.dp,
                    end = if (state.customSettings.fabOnLeft) 0.dp else 18.dp,
                    bottom = 92.dp
                )
        ) {
            FloatingActionButton(
                onClick = {
                    when (fabAction) {
                        "刷新时间线" -> viewModel.refreshTimeline()
                        "回到顶部" -> viewModel.selectTab(MainTab.HOME)
                        else -> viewModel.setComposeOpen(true)
                    }
                },
                shape = WeilanRadius.PillShape,
                containerColor = colors.accent,
                contentColor = colors.accentOn,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier.size(54.dp)
            ) {
                Icon(
                    imageVector = if (state.customSettings.dockIconStyle == "filled") {
                        Icons.Rounded.Edit
                    } else {
                        HtmlOutlineIcons.EditPen
                    },
                    contentDescription = fabAction,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 3. Floating Glass Pill Bottom Navigation Dock (honors hideDockOnScroll)
        AnimatedVisibility(
            visible = !state.dockHiddenByScroll,
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            FloatingPillDock(
                currentTab = state.currentTab,
                hasUnreadInbox = state.hasUnreadInbox,
                settings = state.customSettings,
                backdropLayer = backdropLayer,
                backdropOriginInRoot = backdropOrigin,
                onSelectTab = { viewModel.selectTab(it) }
            )
        }

        // 3.2 Dedicated Global Search & Hot Search Board Slide-Over Screen
        AnimatedVisibility(
            visible = state.searchOverlayOpen,
            enter = pushEnter,
            exit = pushExit
        ) {
            GlobalSearchOverlayScreen(state = state, viewModel = viewModel)
        }

        // 3.4 Settings Center & Feature Hub Slide-Over Screen
        AnimatedVisibility(
            visible = state.activeSettingsPage != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            state.activeSettingsPage?.let { page ->
                SettingsAndHubScreen(page = page, state = state, viewModel = viewModel)
            }
        }

        // 3.5 Profile Sub-Page (Following / Followers / My Posts)
        AnimatedVisibility(
            visible = state.activeProfileSubPage != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            state.activeProfileSubPage?.let { page ->
                ProfileSubPageScreen(page = page, state = state, viewModel = viewModel)
            }
        }

        // 4. Post Detail Slide-Over Screen
        val detailPost = state.activeDetailPostId?.let { id -> state.findPostById(id) }
        AnimatedVisibility(
            visible = detailPost != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            detailPost?.let { post ->
                PostDetailScreen(
                    post = post,
                    detailTab = state.detailTab,
                    onDetailTabChange = { viewModel.selectDetailTab(it) },
                    reposts = state.detailReposts,
                    likes = state.detailLikes,
                    isLoadingComments = state.isLoadingComments,
                    isLoadingReposts = state.isLoadingReposts,
                    isLoadingLikes = state.isLoadingLikes,
                    commentSort = state.commentSort,
                    showSubCommentsPreview = state.customSettings.showSubCommentsPreview,
                    onSortChange = { viewModel.setCommentSort(it) },
                    onBack = { viewModel.closeDetail() },
                    onAuthorClick = { viewModel.handleAvatarClick(post.authorUid, post.author, post.isLive, post.liveRoomUrl) },
                    onQuoteClick = { post.quote?.let { viewModel.openQuoteDetail(it) } },
                    onUserClick = { uid -> viewModel.openUserProfile(uid) },
                    onExpandText = { viewModel.expandLongText(post.id, isQuote = false) },
                    onExpandQuoteText = { viewModel.expandLongText(post.id, isQuote = true) },
                    onImageClick = { idx -> viewModel.openLightbox(post.id, idx) },
                    onQuoteImageClick = { idx -> viewModel.openLightbox(post.id, idx, isQuoteMedia = true) },
                    onVideoClick = { viewModel.openVideo(post.id) },
                    onCommentLike = { cId -> viewModel.toggleCommentLike(post.id, cId) },
                    onOpenSubComments = { cId -> viewModel.openSubCommentSheet(post.id, cId) },
                    onSendComment = { txt, target -> viewModel.addComment(post.id, txt, target) },
                    onShareClick = {
                        val shareUrl = "https://m.weibo.cn/detail/${post.rawMid}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("weibo_url", shareUrl))
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${post.author}：${post.text.take(60)} $shareUrl")
                        }
                        context.startActivity(Intent.createChooser(intent, "分享微博"))
                        viewModel.showToast("已复制微博链接")
                    }
                )
            }
        }

        // 4.5 Any User Profile Page (Above PostDetail so clicking avatar inside a post is never obscured)
        AnimatedVisibility(
            visible = state.activeUserProfile != null || state.isLoadingUserProfile,
            enter = pushEnter,
            exit = pushExit
        ) {
            UserProfileScreen(state = state, viewModel = viewModel)
        }

        // 5. DM Chat Slide-Over Screen
        val activeChat = state.activeChatId?.let { id -> state.chats.find { it.id == id } }
        AnimatedVisibility(
            visible = activeChat != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            activeChat?.let { chat ->
                ChatDetailScreen(
                    chat = chat,
                    onBack = { viewModel.closeChat() },
                    onSend = { msg -> viewModel.sendChatMessage(chat.id, msg) }
                )
            }
        }

        // 6. Fullscreen Video Player Overlay
        val videoPost = state.activeVideoPostId?.let { id -> state.findPostById(id) }
        AnimatedVisibility(
            visible = videoPost != null,
            enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
        ) {
            videoPost?.let { post ->
                VideoPlayerOverlay(
                    post = post,
                    cookie = state.session.cookie,
                    preferredQualityMode = state.customSettings.videoQualityMode,
                    onClose = { viewModel.closeVideo() },
                    onLikeClick = { viewModel.toggleLike(post.id) },
                    onCommentClick = {
                        viewModel.closeVideo()
                        viewModel.openDetail(post.id)
                    },
                    onRefreshUrl = { viewModel.refreshVideoUrl(post.id) },
                    onOpenWebFallback = { url, title ->
                        viewModel.closeVideo()
                        viewModel.openInAppWeb(url, title)
                    }
                )
            }
        }

        // 7. EXIF Gallery Lightbox Overlay with Zoom-In Spring Transition
        val lb = state.lightbox
        val lbPost = lb?.let { l -> state.findPostById(l.postId) }
        AnimatedVisibility(
            visible = lb != null && lbPost != null,
            enter = imageZoomEnter,
            exit = imageZoomExit
        ) {
            if (lb != null && lbPost != null) {
                GalleryLightboxOverlay(
                    post = lbPost,
                    initialIndex = lb.index,
                    isQuoteMedia = lb.isQuoteMedia,
                    onIndexChanged = { idx -> viewModel.setLightboxIndex(idx) },
                    onSaveOriginal = { viewModel.saveCurrentLightboxImage() },
                    onClose = { viewModel.closeLightbox() }
                )
            }
        }

        // 7.2 Standalone Avatar / Cover Image Lightbox with Zoom-In Spring Transition
        AnimatedVisibility(
            visible = state.standaloneImage != null,
            enter = imageZoomEnter,
            exit = imageZoomExit
        ) {
            state.standaloneImage?.let { img ->
                SingleImageLightboxOverlay(
                    url = img.url,
                    title = img.title,
                    subtitle = img.subtitle,
                    onSaveOriginal = { viewModel.saveStandaloneImage() },
                    onClose = { viewModel.closeStandaloneImage() }
                )
            }
        }

        // 7.3 Live Room Overlay
        AnimatedVisibility(
            visible = state.activeLiveRoom != null,
            enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
        ) {
            state.activeLiveRoom?.let { live ->
                LiveRoomScreen(
                    title = live.title,
                    liveUrl = live.url,
                    cookie = state.session.cookie,
                    onClose = { viewModel.closeLiveRoom() }
                )
            }
        }

        // 7.4 In-App WebView Overlay
        AnimatedVisibility(
            visible = state.activeWebPage != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            state.activeWebPage?.let { page ->
                InAppWebViewScreen(
                    url = page.url,
                    initialTitle = page.title,
                    cookie = state.session.cookie,
                    onClose = { viewModel.closeInAppWeb() }
                )
            }
        }

        // 8. Full-Screen Sub-Comment Reply Detail Page (回复详情页)
        val activeSubPair = state.activeSubComment
        val activeSubCommentObj = activeSubPair?.let { (postId, commentId) ->
            state.findPostById(postId)?.comments?.find { it.id == commentId }
        }
        AnimatedVisibility(
            visible = activeSubPair != null && activeSubCommentObj != null,
            enter = pushEnter,
            exit = pushExit
        ) {
            if (activeSubPair != null && activeSubCommentObj != null) {
                val (postId, commentId) = activeSubPair
                SubCommentDetailScreen(
                    comment = activeSubCommentObj,
                    isLoading = state.isLoadingSubComments,
                    onBack = { viewModel.closeSubCommentSheet() },
                    onLikeParent = { viewModel.toggleCommentLike(postId, commentId) },
                    onLikeReply = { replyId -> viewModel.toggleSubCommentLike(postId, commentId, replyId) },
                    onSendReply = { txt, targetAuthor -> viewModel.addSubCommentReply(postId, commentId, txt, targetAuthor) },
                    onRepostReply = { reply -> viewModel.repostSubComment(postId, reply) },
                    onReportReply = { replyId -> viewModel.reportSubComment(postId, commentId, replyId) },
                    onShowToast = { msg -> viewModel.showToast(msg) }
                )
            }
        }

        // 9. Fullscreen Compose Screen
        AnimatedVisibility(
            visible = state.composeOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            ComposeScreen(
                state = state,
                viewModel = viewModel,
                onClose = { viewModel.setComposeOpen(false) }
            )
        }

        // 9.2 Embedded Weibo WebView Login Screen (Above ComposeScreen for multi-account add)
        AnimatedVisibility(
            visible = state.loginScreenOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            WeiboLoginScreen(
                onLoginCaptured = { cookie -> viewModel.onLoginCookieCaptured(cookie) },
                onClose = { viewModel.closeLoginScreen() }
            )
        }

        // 9.5 Post More Actions Bottom Sheet (···)
        val menuPost = state.activeMenuPostId?.let { id -> state.findPostById(id) }
        if (menuPost != null) {
            PostMoreActionSheet(
                post = menuPost,
                onDismiss = { viewModel.closePostMenu() },
                onToggleBookmark = {
                    viewModel.toggleBookmark(menuPost.id)
                    viewModel.closePostMenu()
                },
                onBlockAuthor = {
                    viewModel.addBlockedKeyword(menuPost.author)
                    viewModel.closePostMenu()
                },
                onUnfollow = { viewModel.unfollowAuthor(menuPost) },
                onReportHide = { viewModel.hidePost(menuPost.id, "已提交反馈并隐藏该条微博") },
                onCopied = {
                    viewModel.closePostMenu()
                    viewModel.showToast("已复制微博正文")
                }
            )
        }

        // 9.6 Repost Bottom Sheet (带转发语真实转发)
        val repostTarget = state.activeRepostPostId?.let { id -> state.findPostById(id) }
        if (repostTarget != null) {
            RepostModalSheet(
                post = repostTarget,
                onDismiss = { viewModel.closeRepostSheet() },
                onSubmit = { comment -> viewModel.submitRepost(repostTarget.id, comment) }
            )
        }

        // 10. Floating Toast Pill
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp)
        ) {
            state.toastMessage?.let { msg ->
                Surface(
                    shape = CircleShape,
                    color = colors.textPrimary,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = msg,
                        color = colors.canvas,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
    }
}

@Composable
fun FloatingPillDock(
    currentTab: MainTab,
    hasUnreadInbox: Boolean,
    settings: CustomAppSettings = CustomAppSettings(),
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWeilanColors.current
    val prefs = com.weilan.app.ui.theme.LocalWeilanPrefs.current
    val density = LocalDensity.current
    val heightDp = settings.dockHeightDp.coerceIn(48f, 72f)
    val radiusDp = settings.dockCornerRadiusDp.coerceIn(12f, 36f)
    val dockShape = RoundedCornerShape(radiusDp.dp)

    val opacity = settings.dockOpacity.coerceIn(0f, 1f)
    val refraction = settings.dockRefractionStrength.coerceIn(0f, 1f)
    val rimWidthDp = settings.dockRefractionWidthDp.coerceIn(0.5f, 4.0f)
    val dispersion = settings.dockDispersion.coerceIn(0f, 1f)
    val highlight = settings.dockHighlight.coerceIn(0f, 1f)
    val shadow = settings.dockShadow.coerceIn(0f, 1f)

    var dockPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var dockSizePx by remember { mutableStateOf(IntSize.Zero) }

    // Tint overlay alpha on top of real sampled backdrop
    val tintColor = when (settings.dockMaterial) {
        "liquid" -> {
            // Ultra-crystalline translucent tint so real refracted feed shines through
            val a = (opacity * 0.62f).coerceIn(0.03f, 0.70f)
            if (prefs.isDark) Color(0xFF0E111A).copy(alpha = a) else Color.White.copy(alpha = a)
        }
        "frosted" -> {
            val a = (0.18f + opacity * 0.64f).coerceIn(0.12f, 0.88f)
            if (prefs.isDark) Color(0xFF171B24).copy(alpha = a) else Color(0xFFF8FAFC).copy(alpha = a)
        }
        else -> {
            val a = (0.35f + opacity * 0.60f).coerceIn(0.20f, 0.96f)
            colors.dockBg.copy(alpha = a)
        }
    }

    val borderBrush = when (settings.dockMaterial) {
        "liquid" -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.45f + highlight * 0.50f).coerceAtMost(0.96f)),
                Color(0xFF38BDF8).copy(alpha = (dispersion * 0.36f).coerceIn(0f, 0.48f)),
                Color(0xFFE879F9).copy(alpha = (dispersion * 0.28f).coerceIn(0f, 0.40f)),
                Color.White.copy(alpha = (0.22f + refraction * 0.42f).coerceAtMost(0.75f))
            )
        )
        "frosted" -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (prefs.isDark) 0.14f + highlight * 0.24f else 0.65f + highlight * 0.30f),
                Color.White.copy(alpha = if (prefs.isDark) 0.05f else 0.20f)
            )
        )
        else -> Brush.verticalGradient(
            colors = if (prefs.isDark) {
                listOf(Color.White.copy(alpha = 0.12f + highlight * 0.18f), Color(0x0DFFFFFF))
            } else {
                listOf(Color.White.copy(alpha = 0.65f + highlight * 0.30f), Color(0x180F172A))
            }
        )
    }

    val effectiveBorderWidth = when (settings.dockMaterial) {
        "liquid" -> (0.7f + rimWidthDp * 0.42f).dp
        else -> 1.dp
    }

    val useFilled = settings.dockIconStyle == "filled"
    val homeIcon = if (useFilled) Icons.Rounded.Home else HtmlOutlineIcons.Home
    val inboxIcon = if (useFilled) Icons.Rounded.Notifications else HtmlOutlineIcons.Bell
    val hotIcon = if (useFilled) Icons.Rounded.Whatshot else HtmlOutlineIcons.Flame
    val profileIcon = if (useFilled) Icons.Rounded.Person else HtmlOutlineIcons.User

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .onGloballyPositioned { coords ->
                dockPosInRoot = coords.positionInRoot()
                dockSizePx = coords.size
            },
        shape = dockShape,
        color = Color.Transparent,
        border = BorderStroke(effectiveBorderWidth, borderBrush),
        shadowElevation = (shadow * 22f).dp
    ) {
        Box(modifier = Modifier.fillMaxSize().clip(dockShape)) {
            // Layer 1: Live GPU-refracted / blurred backdrop sampled directly from underlying UI
            if (backdropLayer != null && dockSizePx.width > 0 && dockSizePx.height > 0) {
                val radiusPx = with(density) { radiusDp.dp.toPx() }
                val rimWidthPx = with(density) { rimWidthDp.dp.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .applyDockBackdropEffect(
                            material = settings.dockMaterial,
                            widthPx = dockSizePx.width.toFloat(),
                            heightPx = dockSizePx.height.toFloat(),
                            cornerRadiusPx = radiusPx,
                            rimWidthPx = rimWidthPx,
                            refractionStrength = refraction,
                            dispersionStrength = dispersion,
                            highlightStrength = highlight
                        )
                        .drawBehind {
                            translate(
                                left = -(dockPosInRoot.x - backdropOriginInRoot.x),
                                top = -(dockPosInRoot.y - backdropOriginInRoot.y)
                            ) {
                                drawLayer(backdropLayer)
                            }
                        }
                )
            }

            // Layer 2: Translucent glass tint + subtle specular highlight sheen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintColor)
                    .drawWithContent {
                        val cr = CornerRadius(radiusDp.dp.toPx(), radiusDp.dp.toPx())
                        if (settings.dockMaterial == "liquid") {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = highlight * if (prefs.isDark) 0.18f else 0.45f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = refraction * if (prefs.isDark) 0.10f else 0.18f)
                                    )
                                ),
                                cornerRadius = cr
                            )
                        } else {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = highlight * if (prefs.isDark) 0.10f else 0.34f),
                                        Color.Transparent
                                    )
                                ),
                                cornerRadius = cr
                            )
                        }
                        drawContent()
                    }
            ) {
                // Layer 3: Crisp Dock Navigation Icons
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockNavItem(homeIcon, "首页", currentTab == MainTab.HOME, false) { onSelectTab(MainTab.HOME) }
                    DockNavItem(inboxIcon, "消息", currentTab == MainTab.INBOX, hasUnreadInbox) { onSelectTab(MainTab.INBOX) }
                    DockNavItem(hotIcon, "热门", currentTab == MainTab.DISCOVER, false) { onSelectTab(MainTab.DISCOVER) }
                    DockNavItem(profileIcon, "我的", currentTab == MainTab.PROFILE, false) { onSelectTab(MainTab.PROFILE) }
                }
            }
        }
    }
}

/**
 * 1:1 复刻 HTML 原型的 Lucide 细描边线性图标（strokeWidth = 2f, Round Cap/Join）
 */
private object HtmlOutlineIcons {
    private val stroke = SolidColor(Color.Black)

    val Home: ImageVector by lazy {
        ImageVector.Builder("WeilanHome", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 9f)
                lineTo(12f, 2f)
                lineTo(21f, 9f)
                verticalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                close()
            }
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 22f)
                verticalLineTo(12f)
                horizontalLineTo(15f)
                verticalLineTo(22f)
            }
        }.build()
    }

    val Flame: ImageVector by lazy {
        ImageVector.Builder("WeilanFlame", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, false, false, 11f, 12f)
                curveTo(11f, 10.62f, 10.5f, 10f, 10f, 9f)
                curveTo(8.928f, 6.857f, 9.776f, 4.946f, 12f, 3f)
                curveTo(12.5f, 5.5f, 14f, 7.9f, 16f, 9.5f)
                curveTo(18f, 11.1f, 19f, 13f, 19f, 15f)
                arcTo(7f, 7f, 0f, true, true, 5f, 15f)
                curveTo(5f, 13.847f, 5.433f, 12.706f, 6f, 12f)
                arcTo(2.5f, 2.5f, 0f, false, false, 8.5f, 14.5f)
                close()
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder("WeilanSearch", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 11f)
                arcToRelative(8f, 8f, 0f, true, true, -16f, 0f)
                arcToRelative(8f, 8f, 0f, true, true, 16f, 0f)
                close()
            }
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }.build()
    }

    val Bell: ImageVector by lazy {
        ImageVector.Builder("WeilanBell", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f)
                arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
                curveTo(18f, 15f, 21f, 17f, 21f, 17f)
                horizontalLineTo(3f)
                reflectiveCurveTo(6f, 15f, 6f, 8f)
                close()
            }
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.3f, 21f)
                arcToRelative(1.94f, 1.94f, 0f, false, false, 3.4f, 0f)
            }
        }.build()
    }

    val User: ImageVector by lazy {
        ImageVector.Builder("WeilanUser", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 8f)
                arcToRelative(4f, 4f, 0f, true, true, -8f, 0f)
                arcToRelative(4f, 4f, 0f, true, true, 8f, 0f)
                close()
            }
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 21f)
                arcToRelative(8f, 8f, 0f, false, false, -16f, 0f)
            }
        }.build()
    }

    val EditPen: ImageVector by lazy {
        ImageVector.Builder("WeilanEditPen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.5f, 3.5f)
                arcToRelative(2.121f, 2.121f, 0f, false, true, 3f, 3f)
                lineTo(7.5f, 19.5f)
                lineTo(3f, 21f)
                lineTo(4.5f, 16.5f)
                lineTo(17.5f, 3.5f)
                close()
            }
        }.build()
    }
}

@Composable
private fun DockNavItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalWeilanColors.current
    val pillColor by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else Color.Transparent,
        label = "dockPillColor"
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textTertiary,
        label = "dockIconColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "dockIconScale"
    )
    Box(
        modifier = Modifier
            .width(64.dp)
            .height(44.dp)
            .clip(CircleShape)
            .background(pillColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale)
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 18.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepostModalSheet(
    post: com.weilan.app.data.WeiboPost,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val colors = LocalWeilanColors.current
    var text by remember { mutableStateOf("") }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(WeilanRadius.InnerShape)
                        .background(colors.surface2)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text("取消", color = colors.textSecondary, fontSize = 12.5.sp)
                }
                Text("转发微博", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable { onSubmit(text) }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text("转发", color = colors.accentOn, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.sp, lineHeight = 21.sp),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(WeilanRadius.InnerShape)
                    .background(colors.surface2)
                    .padding(12.dp),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = "说说分享心得…（留空直接快转）",
                                color = colors.textTertiary,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(WeilanRadius.InnerShape)
                    .background(colors.canvas)
                    .padding(10.dp)
            ) {
                Text(
                    text = "@${post.author}：${post.text.take(72)}${if (post.text.length > 72) "…" else ""}",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostMoreActionSheet(
    post: com.weilan.app.data.WeiboPost,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onBlockAuthor: () -> Unit,
    onUnfollow: () -> Unit,
    onReportHide: () -> Unit,
    onCopied: () -> Unit
) {
    val colors = LocalWeilanColors.current
    val context = LocalContext.current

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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = post.author,
                color = colors.textTertiary,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            ActionSheetRow(
                icon = if (post.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                title = if (post.bookmarked) "取消收藏" else "收藏微博",
                onClick = onToggleBookmark
            )
            ActionSheetRow(
                icon = Icons.Rounded.ContentCopy,
                title = "复制正文",
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("weibo_text", post.text))
                    onCopied()
                }
            )
            ActionSheetRow(
                icon = Icons.Rounded.Share,
                title = "分享微博链接",
                onClick = {
                    val shareUrl = "https://m.weibo.cn/detail/${post.rawMid}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${post.author}：${post.text.take(60)} $shareUrl")
                    }
                    context.startActivity(Intent.createChooser(intent, "分享微博"))
                    onDismiss()
                }
            )
            ActionSheetRow(
                icon = Icons.Rounded.Block,
                title = "屏蔽博主「${post.author}」",
                onClick = onBlockAuthor
            )
            ActionSheetRow(
                icon = Icons.Rounded.PersonRemove,
                title = "取消关注",
                onClick = onUnfollow
            )
            ActionSheetRow(
                icon = Icons.Rounded.Flag,
                title = "投诉 / 不感兴趣",
                tint = colors.accent,
                onClick = onReportHide
            )
        }
    }
}

@Composable
private fun ActionSheetRow(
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
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = resolvedTint, modifier = Modifier.size(20.dp))
        Text(title, color = resolvedTint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
