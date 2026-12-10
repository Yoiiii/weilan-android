package com.weilan.app.ui

import android.app.Application
import android.net.Uri
import android.webkit.CookieManager
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import com.weilan.app.data.BrowseHistoryItem
import com.weilan.app.data.ChatMessage
import com.weilan.app.data.ChatThread
import com.weilan.app.data.CustomAppSettings
import com.weilan.app.data.FeedCacheRepository
import com.weilan.app.data.HotBoardTab
import com.weilan.app.data.HotSearchItem
import com.weilan.app.data.ImageSaver
import com.weilan.app.data.InboxNotification
import com.weilan.app.data.PostComment
import com.weilan.app.data.PostDraft
import com.weilan.app.data.PostLikeItem
import com.weilan.app.data.PostRepostItem
import com.weilan.app.data.PreferencesRepository
import com.weilan.app.data.QuotePost
import com.weilan.app.data.StoredSession
import com.weilan.app.data.SubComment
import com.weilan.app.data.WeiboApiClient
import com.weilan.app.data.WeiboPost
import com.weilan.app.data.WeiboUserDetail
import com.weilan.app.data.WeiboUserItem
import com.weilan.app.ui.theme.FeedLayoutStyle
import com.weilan.app.ui.theme.FontScalePreset
import com.weilan.app.ui.theme.WeilanAccent
import com.weilan.app.ui.theme.WeilanPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab { HOME, INBOX, DISCOVER, PROFILE }
enum class FeedSegment(val label: String) { FOLLOWING("关注"), LISTS("分组"), CURATED("精选") }
enum class FeedFilter(val label: String, val desc: String) {
    ALL("全部微博", "按时间线最新"),
    ORIGINAL("仅看原创", "过滤转发内容"),
    IMAGE("仅看图片", "摄影与图集"),
    VIDEO("仅看视频", "只看视频微博")
}

enum class CommentSort(val label: String) { HOT("按热度"), TIME("按时间") }
enum class PostDetailTab { REPOSTS, COMMENTS, LIKES }
enum class ProfileSubPage(val title: String) { FOLLOWING("我的关注"), FOLLOWERS("我的粉丝"), MY_POSTS("我的微博") }

val DEFAULT_WEIBO_HOT_TABS = listOf(
    HotBoardTab("热搜榜", "hot_all"),
    HotBoardTab("文娱榜", "hot_ent"),
    HotBoardTab("要闻榜", "hot_news"),
    HotBoardTab("实时上升", "hot_rising")
)

data class LightboxState(val postId: Long, val index: Int, val isQuoteMedia: Boolean = false)
data class StandaloneImageState(val url: String, val title: String, val subtitle: String)
data class LiveRoomState(val title: String, val url: String)
data class InAppWebState(val url: String, val title: String)

data class WeilanUiState(
    val prefs: WeilanPrefs = WeilanPrefs(),
    val customSettings: CustomAppSettings = CustomAppSettings(),
    val wifiOriginalImage: Boolean = true,
    val blockedKeywords: Set<String> = setOf("广告", "推广", "抽奖"),
    val blockedUsers: Set<String> = emptySet(),
    val browseHistory: List<BrowseHistoryItem> = emptyList(),
    val drafts: List<PostDraft> = emptyList(),
    val session: StoredSession = StoredSession(),
    val savedAccounts: List<StoredSession> = emptyList(),
    val currentTab: MainTab = MainTab.HOME,
    val homeScrollToTopSignal: Int = 0,
    val pendingRestoreAnchor: Pair<Long, Int>? = null,
    val feedSegment: FeedSegment = FeedSegment.FOLLOWING,
    val feedFilter: FeedFilter = FeedFilter.ALL,
    val activeHotChannel: String = "推荐",
    val hotFeedPosts: List<WeiboPost> = emptyList(),
    val hotFeedPage: Int = 1,
    val isRefreshingHotFeed: Boolean = false,
    val isPullRefreshingHotFeed: Boolean = false,
    val isLoadingMoreHotFeed: Boolean = false,
    val searchOverlayOpen: Boolean = false,
    val activeSettingsPage: String? = null,
    val favoritesPosts: List<WeiboPost> = emptyList(),
    val isLoadingFavorites: Boolean = false,
    val composeDraftText: String = "",
    val dockHiddenByScroll: Boolean = false,
    val hotBoardTabs: List<HotBoardTab> = DEFAULT_WEIBO_HOT_TABS,
    val activeHotBoard: HotBoardTab = DEFAULT_WEIBO_HOT_TABS.first(),
    val searchQuery: String = "",
    val searchHistory: List<String> = emptyList(),
    val searchResults: List<WeiboPost>? = null,
    val isSearching: Boolean = false,
    val inboxFilter: String = "全部",
    val posts: List<WeiboPost> = emptyList(),
    val lastReadDividerBeforePostId: Long? = null,
    val nextMaxId: String? = null,
    val isRefreshingFeed: Boolean = false,
    val isPullRefreshingFeed: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val isRefreshingHot: Boolean = false,
    val isRefreshingInbox: Boolean = false,
    val hotList: List<HotSearchItem> = emptyList(),
    val notifications: List<InboxNotification> = emptyList(),
    val chats: List<ChatThread> = emptyList(),
    val activeProfileSubPage: ProfileSubPage? = null,
    val isLoadingProfileSubPage: Boolean = false,
    val profileUsers: List<WeiboUserItem> = emptyList(),
    val myPosts: List<WeiboPost> = emptyList(),
    val activeUserProfile: WeiboUserDetail? = null,
    val activeUserPosts: List<WeiboPost> = emptyList(),
    val isLoadingUserProfile: Boolean = false,
    val activeDetailPostId: Long? = null,
    val transientDetailPost: WeiboPost? = null,
    val detailTab: PostDetailTab = PostDetailTab.COMMENTS,
    val isLoadingComments: Boolean = false,
    val isLoadingSubComments: Boolean = false,
    val isLoadingReposts: Boolean = false,
    val isLoadingLikes: Boolean = false,
    val detailReposts: List<PostRepostItem> = emptyList(),
    val detailLikes: List<PostLikeItem> = emptyList(),
    val commentSort: CommentSort = CommentSort.HOT,
    val activeSubComment: Pair<Long, Long>? = null,
    val lightbox: LightboxState? = null,
    val standaloneImage: StandaloneImageState? = null,
    val activeLiveRoom: LiveRoomState? = null,
    val activeWebPage: InAppWebState? = null,
    val activeVideoPostId: Long? = null,
    val activeChatId: String? = null,
    val activeMenuPostId: Long? = null,
    val activeRepostPostId: Long? = null,
    val composeOpen: Boolean = false,
    val isPublishing: Boolean = false,
    val loginScreenOpen: Boolean = false,
    val toastMessage: String? = null
) {
    val isLoggedIn: Boolean get() = session.isLoggedIn

    val hasUnreadInbox: Boolean
        get() = notifications.any { it.unread } || chats.any { it.unread > 0 }

    fun findPostById(id: Long): WeiboPost? {
        return posts.find { it.id == id }
            ?: hotFeedPosts.find { it.id == id }
            ?: favoritesPosts.find { it.id == id }
            ?: transientDetailPost?.takeIf { it.id == id }
            ?: searchResults?.find { it.id == id }
            ?: myPosts.find { it.id == id }
            ?: activeUserPosts.find { it.id == id }
    }

    private fun applyContentFilters(source: List<WeiboPost>): List<WeiboPost> {
        var list = source
        if (blockedKeywords.isNotEmpty()) {
            list = list.filter { post ->
                blockedKeywords.none { kw ->
                    kw.isNotBlank() && (post.text.contains(kw, ignoreCase = true) ||
                        post.author.contains(kw, ignoreCase = true))
                }
            }
        }
        if (blockedUsers.isNotEmpty()) {
            list = list.filter { post -> post.author !in blockedUsers }
        }
        return list
    }

    val filteredHotPosts: List<WeiboPost>
        get() = applyContentFilters(hotFeedPosts)

    val filteredPosts: List<WeiboPost>
        get() {
            var list = applyContentFilters(posts)
            list = when (feedSegment) {
                FeedSegment.FOLLOWING -> list
                FeedSegment.LISTS -> list.take((list.size / 2).coerceAtLeast(1))
                FeedSegment.CURATED -> list.sortedByDescending { it.likes }
            }
            return when (feedFilter) {
                FeedFilter.ALL -> list
                FeedFilter.ORIGINAL -> list.filter { it.quote == null }
                FeedFilter.IMAGE -> list.filter { it.mediaArts.isNotEmpty() }
                FeedFilter.VIDEO -> list.filter { it.videoMeta != null }
            }
        }
}

class WeilanViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val feedCacheRepo = FeedCacheRepository(application.applicationContext)
    private val api = WeiboApiClient()

    private val _uiState = MutableStateFlow(WeilanUiState())
    val uiState: StateFlow<WeilanUiState> = _uiState.asStateFlow()
    private var persistedSeenPostIds: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            val stored = prefsRepo.settingsFlow.first()
            persistedSeenPostIds = stored.lastSeenPostIds
            _uiState.update {
                val initialChannels = stored.custom.hotChannels.ifEmpty { com.weilan.app.data.DEFAULT_HOT_CHANNELS }
                it.copy(
                    prefs = stored.prefs,
                    customSettings = stored.custom.copy(hotChannels = initialChannels),
                    activeHotChannel = initialChannels.first(),
                    wifiOriginalImage = stored.wifiOriginalImage,
                    blockedKeywords = stored.blockedKeywords,
                    blockedUsers = stored.blockedUsers,
                    searchHistory = stored.searchHistory,
                    browseHistory = stored.browseHistory,
                    drafts = stored.drafts,
                    commentSort = if (stored.custom.subCommentByTime) CommentSort.TIME else CommentSort.HOT,
                    session = stored.session,
                    savedAccounts = stored.savedAccounts
                )
            }
            refreshHotSearch(silent = true)
            refreshHotFeed(silent = true)
            if (stored.session.isLoggedIn) {
                var loadedCache = false
                feedCacheRepo.load()?.let { cached ->
                    loadedCache = cached.posts.isNotEmpty()
                    val restoreAnchor = if (stored.lastHomeAnchorPostId != 0L) {
                        stored.lastHomeAnchorPostId to stored.lastHomeAnchorOffset
                    } else null
                    _uiState.update {
                        if (it.posts.isEmpty()) {
                            it.copy(
                                posts = cached.posts,
                                nextMaxId = cached.nextMaxId,
                                pendingRestoreAnchor = restoreAnchor
                            )
                        } else it
                    }
                }
                if (stored.custom.launchAutoRefresh || !loadedCache) {
                    refreshTimeline(isColdStart = true)
                }
                refreshInbox(silent = true)
                api.fetchSessionProfile(stored.session.cookie).onSuccess { refreshed ->
                    prefsRepo.saveSession(refreshed)
                    _uiState.update { it.copy(session = refreshed) }
                }
            }
        }
    }

    // --- Navigation & Filters ---
    fun selectTab(tab: MainTab) {
        val current = _uiState.value
        if (tab == MainTab.HOME && current.currentTab == MainTab.HOME && current.activeDetailPostId == null) {
            _uiState.update { it.copy(homeScrollToTopSignal = it.homeScrollToTopSignal + 1) }
            if (current.customSettings.doubleTapHomeRefresh) {
                refreshTimeline()
            }
            return
        }
        _uiState.update {
            it.copy(
                currentTab = tab,
                dockHiddenByScroll = false,
                activeDetailPostId = null,
                activeChatId = null,
                activeProfileSubPage = null,
                searchOverlayOpen = false
            )
        }
        if (tab == MainTab.INBOX && current.isLoggedIn && current.notifications.isEmpty() && current.chats.isEmpty()) {
            refreshInbox(silent = true)
        }
        if (tab == MainTab.DISCOVER && current.hotFeedPosts.isEmpty() && !current.isRefreshingHotFeed) {
            refreshHotFeed(silent = false)
        }
    }

    fun selectFeedSegment(seg: FeedSegment) = _uiState.update { it.copy(feedSegment = seg) }

    fun selectFeedFilter(filter: FeedFilter) = _uiState.update {
        it.copy(feedFilter = filter, toastMessage = "已切换：${filter.label}")
    }

    fun selectHotBoardTab(board: HotBoardTab) {
        if (_uiState.value.activeHotBoard.containerId == board.containerId && _uiState.value.hotList.isNotEmpty()) return
        _uiState.update { it.copy(activeHotBoard = board, hotList = emptyList()) }
        refreshHotSearch(silent = false)
    }

    fun selectInboxFilter(filter: String) = _uiState.update { it.copy(inboxFilter = filter) }

    // --- Persistent Theme & Reading Preferences ---
    fun setDarkTheme(isDark: Boolean) {
        _uiState.update { it.copy(prefs = it.prefs.copy(isDark = isDark)) }
        viewModelScope.launch { prefsRepo.setDarkTheme(isDark) }
    }

    fun setAccent(accent: WeilanAccent) {
        _uiState.update { it.copy(prefs = it.prefs.copy(accent = accent)) }
        viewModelScope.launch { prefsRepo.setAccent(accent) }
    }

    fun setLayoutStyle(style: FeedLayoutStyle) {
        _uiState.update { it.copy(prefs = it.prefs.copy(layoutStyle = style)) }
        viewModelScope.launch { prefsRepo.setLayoutStyle(style) }
    }

    fun setFontScale(scale: FontScalePreset) {
        _uiState.update { it.copy(prefs = it.prefs.copy(fontScale = scale)) }
        viewModelScope.launch { prefsRepo.setFontScale(scale) }
    }

    fun setWifiOriginalImage(enabled: Boolean) {
        _uiState.update {
            it.copy(
                wifiOriginalImage = enabled,
                toastMessage = if (enabled) "已开启 Wi-Fi 自动原图" else "已切换为省流标清加载"
            )
        }
        viewModelScope.launch { prefsRepo.setWifiOriginalImage(enabled) }
    }

    fun addBlockedKeyword(keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        val updated = _uiState.value.blockedKeywords + kw
        _uiState.update { it.copy(blockedKeywords = updated, toastMessage = "已屏蔽关键词「$kw」") }
        viewModelScope.launch { prefsRepo.updateBlockedKeywords(updated) }
    }

    fun removeBlockedKeyword(keyword: String) {
        val updated = _uiState.value.blockedKeywords - keyword
        _uiState.update { it.copy(blockedKeywords = updated) }
        viewModelScope.launch { prefsRepo.updateBlockedKeywords(updated) }
    }

    // --- Weibo Account Login & Logout ---
    fun openLoginScreen() = _uiState.update { it.copy(loginScreenOpen = true) }

    fun openAddAccountLogin() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        _uiState.update { it.copy(loginScreenOpen = true) }
    }

    fun closeLoginScreen() = _uiState.update { it.copy(loginScreenOpen = false) }

    fun onLoginCookieCaptured(cookie: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(loginScreenOpen = false, toastMessage = "正在同步微博账号信息…") }
            val result = api.fetchSessionProfile(cookie)
            result.onSuccess { session ->
                prefsRepo.saveSession(session)
                feedCacheRepo.clear()
                _uiState.update { s ->
                    val updatedAccounts = listOf(session) + s.savedAccounts.filterNot {
                        (session.uid.isNotBlank() && it.uid == session.uid) || it.cookie == session.cookie
                    }
                    s.copy(
                        session = session,
                        savedAccounts = updatedAccounts.take(10),
                        posts = emptyList(),
                        nextMaxId = null,
                        toastMessage = "欢迎回来，${session.screenName}"
                    )
                }
                refreshTimeline()
                refreshHotSearch(silent = true)
                refreshInbox(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message ?: "登录同步失败，请重试") }
            }
        }
    }

    fun switchAccount(target: StoredSession) {
        if (target.uid == _uiState.value.session.uid && target.uid.isNotBlank()) return
        viewModelScope.launch {
            prefsRepo.saveSession(target)
            feedCacheRepo.clear()
            persistedSeenPostIds = emptySet()
            _uiState.update { s ->
                val reordered = listOf(target) + s.savedAccounts.filterNot { it.uid == target.uid }
                s.copy(
                    session = target,
                    savedAccounts = reordered,
                    posts = emptyList(),
                    lastReadDividerBeforePostId = null,
                    notifications = emptyList(),
                    chats = emptyList(),
                    profileUsers = emptyList(),
                    myPosts = emptyList(),
                    nextMaxId = null,
                    toastMessage = "已切换账号：${target.screenName}"
                )
            }
            refreshTimeline()
            refreshInbox(silent = true)
        }
    }

    fun logoutAccount(uid: String) {
        viewModelScope.launch {
            val remaining = prefsRepo.removeSavedAccount(uid)
            val isCurrent = _uiState.value.session.uid == uid
            if (!isCurrent) {
                _uiState.update { it.copy(savedAccounts = remaining, toastMessage = "已移除该账号") }
            } else if (remaining.isNotEmpty()) {
                _uiState.update { it.copy(savedAccounts = remaining) }
                switchAccount(remaining.first())
            } else {
                logout()
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val currentUid = _uiState.value.session.uid
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
            val remaining = if (currentUid.isNotBlank()) prefsRepo.removeSavedAccount(currentUid) else emptyList()
            prefsRepo.clearSession()
            feedCacheRepo.clear()
            persistedSeenPostIds = emptySet()
            _uiState.update {
                it.copy(
                    session = StoredSession(),
                    savedAccounts = remaining,
                    posts = emptyList(),
                    lastReadDividerBeforePostId = null,
                    notifications = emptyList(),
                    chats = emptyList(),
                    profileUsers = emptyList(),
                    myPosts = emptyList(),
                    activeProfileSubPage = null,
                    nextMaxId = null,
                    toastMessage = "已退出登录"
                )
            }
        }
    }

    // --- Real Timeline, Hot Search & Search ---
    fun refreshTimeline(isColdStart: Boolean = false, fromPullGesture: Boolean = false) {
        val session = _uiState.value.session
        if (!session.isLoggedIn) {
            _uiState.update {
                it.copy(
                    isRefreshingFeed = false,
                    isPullRefreshingFeed = false,
                    toastMessage = if (isColdStart) null else "请先登录微博账号"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshingFeed = true,
                    isPullRefreshingFeed = fromPullGesture,
                    loadMoreFailed = false
                )
            }
            val res = api.fetchFriendsTimeline(session.cookie, session.xsrfToken)
            res.onSuccess { data ->
                var newSeenIdsToPersist: Set<String>? = null
                var postsToCache: List<WeiboPost>? = null
                var nextMaxIdToCache: String? = null
                _uiState.update { s ->
                    val oldPosts = s.posts
                    val knownIds: Set<String> = if (oldPosts.isNotEmpty()) {
                        oldPosts.map { it.rawMid }.toSet() + persistedSeenPostIds
                    } else {
                        persistedSeenPostIds
                    }
                    val oldIds = oldPosts.map { it.id }.toSet()
                    val freshIds = data.posts.map { it.id }.toSet()
                    // 仅当新拉页与旧列表有交集时才无缝拼接；无交集说明期间新增超过一页，重置为连续时间线并更新游标，彻底避免中间微博断层缺失
                    val hasOverlap = oldPosts.isNotEmpty() && data.posts.any { it.id in oldIds }
                    val mergedPosts = if (hasOverlap) {
                        data.posts + oldPosts.filterNot { it.id in freshIds }
                    } else {
                        data.posts
                    }

                    // Count genuinely new posts above the first previously-seen post
                    val newCount = if (knownIds.isEmpty()) {
                        -1 // first ever sync
                    } else {
                        val firstKnownIdx = data.posts.indexOfFirst { it.rawMid in knownIds }
                        if (firstKnownIdx >= 0) {
                            firstKnownIdx
                        } else {
                            data.posts.count { it.rawMid !in knownIds }
                        }
                    }

                    val updatedSeen = (data.posts.take(40).map { it.rawMid } + knownIds).take(80).toSet()
                    persistedSeenPostIds = updatedSeen
                    newSeenIdsToPersist = updatedSeen
                    val resolvedNextMaxId = if (hasOverlap) {
                        s.nextMaxId ?: data.nextMaxId
                    } else {
                        data.nextMaxId
                    }
                    postsToCache = mergedPosts
                    nextMaxIdToCache = resolvedNextMaxId

                    val dividerBeforeId = when {
                        hasOverlap && newCount > 0 -> oldPosts.first().id
                        !hasOverlap -> null
                        else -> s.lastReadDividerBeforePostId
                    }

                    val toast = when {
                        newCount < 0 -> if (isColdStart) null else "已同步关注时间线"
                        newCount == 0 -> if (isColdStart) null else "已是最新，暂无新微博"
                        else -> "已更新 $newCount 条新微博"
                    }
                    s.copy(
                        posts = mergedPosts,
                        lastReadDividerBeforePostId = dividerBeforeId,
                        homeScrollToTopSignal = if (!isColdStart && (newCount != 0 || !hasOverlap)) s.homeScrollToTopSignal + 1 else s.homeScrollToTopSignal,
                        nextMaxId = resolvedNextMaxId,
                        isRefreshingFeed = false,
                        isPullRefreshingFeed = false,
                        loadMoreFailed = false,
                        toastMessage = toast
                    )
                }
                newSeenIdsToPersist?.let { prefsRepo.saveLastSeenPostIds(it) }
                postsToCache?.let { feedCacheRepo.save(it, nextMaxIdToCache) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isRefreshingFeed = false, isPullRefreshingFeed = false, toastMessage = err.message ?: "刷新失败")
                }
            }
        }
    }

    fun loadMoreTimeline() {
        val state = _uiState.value
        val maxId = state.nextMaxId
        if (!state.isLoggedIn || maxId.isNullOrBlank() || state.isLoadingMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
            val res = api.fetchFriendsTimeline(state.session.cookie, state.session.xsrfToken, maxId)
            res.onSuccess { data ->
                var postsToCache: List<WeiboPost>? = null
                _uiState.update { s ->
                    val existingIds = s.posts.map { it.id }.toSet()
                    val appended = data.posts.filterNot { it.id in existingIds }
                    val merged = s.posts + appended
                    postsToCache = merged
                    s.copy(
                        posts = merged,
                        nextMaxId = data.nextMaxId,
                        isLoadingMore = false,
                        loadMoreFailed = false
                    )
                }
                postsToCache?.let { feedCacheRepo.save(it, data.nextMaxId) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        loadMoreFailed = true,
                        toastMessage = err.message ?: "加载更多失败"
                    )
                }
            }
        }
    }

    fun refreshHotSearch(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isRefreshingHot = true) }
            val board = _uiState.value.activeHotBoard
            val res = api.fetchHotSearch(_uiState.value.session.cookie, board.containerId)
            res.onSuccess { result ->
                _uiState.update { s ->
                    val mergedTabs = if (result.tabs.size >= 2) result.tabs else s.hotBoardTabs
                    s.copy(
                        hotList = result.items,
                        hotBoardTabs = mergedTabs,
                        isRefreshingHot = false,
                        toastMessage = if (silent) s.toastMessage else "${board.title}已更新"
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isRefreshingHot = false,
                        toastMessage = if (silent) it.toastMessage else "${board.title}刷新失败"
                    )
                }
            }
        }
    }

    fun refreshInbox(silent: Boolean = false) {
        val session = _uiState.value.session
        if (!session.isLoggedIn) {
            _uiState.update { it.copy(isRefreshingInbox = false) }
            return
        }
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isRefreshingInbox = true) }
            val notifsRes = api.fetchInboxNotifications(session.cookie, session.xsrfToken)
            val chatsRes = api.fetchDirectMessageThreads(session.cookie, session.xsrfToken)
            _uiState.update {
                it.copy(
                    notifications = notifsRes.getOrDefault(it.notifications),
                    chats = chatsRes.getOrDefault(it.chats),
                    isRefreshingInbox = false,
                    toastMessage = if (silent) it.toastMessage else "消息与私信已刷新"
                )
            }
        }
    }

    // --- Profile Sub-Pages (Following / Followers / My Posts) ---
    fun openProfileSubPage(page: ProfileSubPage) {
        val session = _uiState.value.session
        if (!session.isLoggedIn) {
            openLoginScreen()
            return
        }
        _uiState.update {
            it.copy(
                activeProfileSubPage = page,
                isLoadingProfileSubPage = true,
                profileUsers = emptyList(),
                myPosts = emptyList()
            )
        }
        viewModelScope.launch {
            when (page) {
                ProfileSubPage.FOLLOWING -> {
                    val res = api.fetchFollowUsers(session.cookie, session.xsrfToken, session.uid, isFollowers = false)
                    _uiState.update {
                        it.copy(
                            profileUsers = res.getOrDefault(emptyList()),
                            isLoadingProfileSubPage = false,
                            toastMessage = res.exceptionOrNull()?.message
                        )
                    }
                }
                ProfileSubPage.FOLLOWERS -> {
                    val res = api.fetchFollowUsers(session.cookie, session.xsrfToken, session.uid, isFollowers = true)
                    _uiState.update {
                        it.copy(
                            profileUsers = res.getOrDefault(emptyList()),
                            isLoadingProfileSubPage = false,
                            toastMessage = res.exceptionOrNull()?.message
                        )
                    }
                }
                ProfileSubPage.MY_POSTS -> {
                    val res = api.fetchUserStatuses(session.cookie, session.xsrfToken, session.uid)
                    _uiState.update {
                        it.copy(
                            myPosts = res.getOrDefault(emptyList()),
                            isLoadingProfileSubPage = false,
                            toastMessage = res.exceptionOrNull()?.message
                        )
                    }
                }
            }
        }
    }

    fun closeProfileSubPage() = _uiState.update { it.copy(activeProfileSubPage = null) }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchResults = if (query.isBlank()) null else it.searchResults
            )
        }
    }

    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = null,
                isSearching = false
            )
        }
    }

    fun executeSearch(query: String = _uiState.value.searchQuery) {
        val q = query.trim()
        if (q.isEmpty()) {
            _uiState.update { it.copy(searchResults = null) }
            return
        }
        val shouldRecordHistory = _uiState.value.customSettings.recordHotSearchHistory
        val updatedHistory = if (shouldRecordHistory) {
            (listOf(q) + _uiState.value.searchHistory.filterNot { it == q }).take(15)
        } else {
            _uiState.value.searchHistory
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    searchQuery = q,
                    searchHistory = updatedHistory,
                    isSearching = true
                )
            }
            if (shouldRecordHistory) {
                launch { prefsRepo.saveSearchHistory(updatedHistory) }
            }
            val res = api.searchStatuses(_uiState.value.session.cookie, q)
            res.onSuccess { list ->
                _uiState.update { it.copy(searchResults = list, isSearching = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(isSearching = false, toastMessage = err.message ?: "搜索失败") }
            }
        }
    }

    fun removeSearchHistoryItem(keyword: String) {
        val updated = _uiState.value.searchHistory.filterNot { it == keyword }
        _uiState.update { it.copy(searchHistory = updated) }
        viewModelScope.launch { prefsRepo.saveSearchHistory(updated) }
    }

    fun clearSearchHistory() {
        if (_uiState.value.searchHistory.isEmpty()) return
        _uiState.update { it.copy(searchHistory = emptyList(), toastMessage = "已清空搜索历史") }
        viewModelScope.launch { prefsRepo.saveSearchHistory(emptyList()) }
    }

    // --- Post Interactions ---
    private fun updatePostAcrossLists(postId: Long, transform: (WeiboPost) -> WeiboPost) {
        _uiState.update { s ->
            s.copy(
                posts = s.posts.map { if (it.id == postId) transform(it) else it },
                hotFeedPosts = s.hotFeedPosts.map { if (it.id == postId) transform(it) else it },
                favoritesPosts = s.favoritesPosts.map { if (it.id == postId) transform(it) else it },
                transientDetailPost = s.transientDetailPost?.let { if (it.id == postId) transform(it) else it },
                searchResults = s.searchResults?.map { if (it.id == postId) transform(it) else it },
                myPosts = s.myPosts.map { if (it.id == postId) transform(it) else it },
                activeUserPosts = s.activeUserPosts.map { if (it.id == postId) transform(it) else it }
            )
        }
    }

    fun toggleLike(postId: Long) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        val newLiked = !post.liked
        updatePostAcrossLists(postId) { p ->
            p.copy(liked = newLiked, likes = (if (newLiked) p.likes + 1 else p.likes - 1).coerceAtLeast(0))
        }
        if (state.isLoggedIn && post.rawMid.isNotBlank()) {
            viewModelScope.launch {
                api.toggleLikeStatus(state.session.cookie, state.session.xsrfToken, post.rawMid, newLiked)
                    .onFailure { err ->
                        // Rollback optimistic update on failure
                        updatePostAcrossLists(postId) { p ->
                            p.copy(liked = !newLiked, likes = (if (newLiked) p.likes - 1 else p.likes + 1).coerceAtLeast(0))
                        }
                        showToast(err.message ?: "点赞同步失败")
                    }
            }
        }
    }

    fun repost(postId: Long) {
        val state = _uiState.value
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        _uiState.update { it.copy(activeRepostPostId = postId) }
    }

    fun closeRepostSheet() = _uiState.update { it.copy(activeRepostPostId = null) }

    fun submitRepost(postId: Long, comment: String) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        _uiState.update { it.copy(activeRepostPostId = null) }
        updatePostAcrossLists(postId) { p -> p.copy(reposts = p.reposts + 1) }
        if (state.isLoggedIn && post.rawMid.isNotBlank()) {
            viewModelScope.launch {
                api.repostStatus(state.session.cookie, state.session.xsrfToken, post.rawMid, comment.trim())
                    .onSuccess { showToast("转发成功") }
                    .onFailure { err ->
                        updatePostAcrossLists(postId) { p -> p.copy(reposts = (p.reposts - 1).coerceAtLeast(0)) }
                        showToast(err.message ?: "转发失败")
                    }
            }
        } else {
            showToast("已快转到主页")
        }
    }

    fun toggleBookmark(postId: Long) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        val saved = !post.bookmarked
        updatePostAcrossLists(postId) { p -> p.copy(bookmarked = saved) }
        if (state.isLoggedIn && post.rawMid.isNotBlank()) {
            viewModelScope.launch {
                api.toggleFavoriteStatus(state.session.cookie, state.session.xsrfToken, post.rawMid, saved)
                    .onSuccess { showToast(if (saved) "已加入收藏夹" else "已取消收藏") }
                    .onFailure { err ->
                        updatePostAcrossLists(postId) { p -> p.copy(bookmarked = !saved) }
                        showToast(err.message ?: "收藏操作失败")
                    }
            }
        } else {
            showToast(if (saved) "已加入收藏夹" else "已取消收藏")
        }
    }

    fun expandLongText(postId: Long, isQuote: Boolean = false) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        val targetMid = if (isQuote) post.quote?.rawMid.orEmpty() else post.rawMid
        if (targetMid.isBlank()) return
        viewModelScope.launch {
            val res = api.fetchLongText(state.session.cookie, state.session.xsrfToken, targetMid)
            res.onSuccess { result ->
                updatePostAcrossLists(postId) { p ->
                    if (isQuote) {
                        val mergedLinks = (p.quote?.inlineLinks.orEmpty() + result.inlineLinks).distinctBy { it.label to it.url }
                        p.copy(quote = p.quote?.copy(text = result.text, inlineLinks = mergedLinks, isExpanded = true))
                    } else {
                        val mergedLinks = (p.inlineLinks + result.inlineLinks).distinctBy { it.label to it.url }
                        p.copy(text = result.text, inlineLinks = mergedLinks, isExpanded = true)
                    }
                }
            }.onFailure { err ->
                showToast(err.message ?: "获取全文失败")
            }
        }
    }

    // --- Detail, Comments & Sub-Comments ---
    fun openQuoteDetail(quote: QuotePost) {
        val rawMid = quote.rawMid
        val quoteId = rawMid.toLongOrNull() ?: (rawMid.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        val cleanAuthor = quote.author.removePrefix("@").ifBlank { "微博用户" }
        val quotePost = WeiboPost(
            id = quoteId,
            rawMid = rawMid.ifBlank { quoteId.toString() },
            authorUid = quote.authorUid,
            author = cleanAuthor,
            avatarChar = cleanAuthor.firstOrNull()?.toString() ?: "微",
            avatarStart = Color(0xFF0EA5E9),
            avatarEnd = Color(0xFF6366F1),
            avatarUrl = quote.avatarUrl,
            verified = false,
            time = quote.time,
            createdAtEpoch = quote.createdAtEpoch,
            source = "原微博",
            text = quote.text,
            inlineLinks = quote.inlineLinks,
            isLongText = quote.isLongText,
            isExpanded = quote.isExpanded,
            mediaArts = quote.mediaArts,
            videoMeta = quote.videoMeta,
            likes = 0,
            reposts = 0,
            commentsCount = 0
        )
        _uiState.update { it.copy(transientDetailPost = quotePost) }
        openDetail(quoteId)
    }

    fun openDetail(postId: Long) {
        _uiState.update {
            it.copy(
                activeDetailPostId = postId,
                detailTab = PostDetailTab.COMMENTS,
                detailReposts = emptyList(),
                detailLikes = emptyList(),
                isLoadingReposts = false,
                isLoadingLikes = false
            )
        }
        val state = _uiState.value
        val post = state.findPostById(postId)
        if (post != null) {
            recordBrowseHistory(post)
            if (post.isLongText && !post.isExpanded) {
                expandLongText(postId, isQuote = false)
            }
            if (post.quote?.isLongText == true && !post.quote.isExpanded) {
                expandLongText(postId, isQuote = true)
            }
        }
        if (post != null && state.isLoggedIn && post.comments.isEmpty()) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingComments = true) }
                val res = api.fetchComments(state.session.cookie, state.session.xsrfToken, post.rawMid)
                res.onSuccess { fetched ->
                    _uiState.update { it.copy(isLoadingComments = false) }
                    updatePostAcrossLists(postId) { p -> p.copy(comments = fetched) }
                }.onFailure {
                    _uiState.update { it.copy(isLoadingComments = false) }
                }
            }
        }
    }

    fun selectDetailTab(tab: PostDetailTab) {
        _uiState.update { it.copy(detailTab = tab) }
        val state = _uiState.value
        val postId = state.activeDetailPostId ?: return
        val post = state.findPostById(postId) ?: return
        if (!state.isLoggedIn) return
        when (tab) {
            PostDetailTab.REPOSTS -> {
                if (state.detailReposts.isEmpty() && !state.isLoadingReposts) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingReposts = true) }
                        api.fetchReposts(state.session.cookie, state.session.xsrfToken, post.rawMid)
                            .onSuccess { list ->
                                _uiState.update { it.copy(detailReposts = list, isLoadingReposts = false) }
                            }
                            .onFailure {
                                _uiState.update { it.copy(isLoadingReposts = false) }
                            }
                    }
                }
            }
            PostDetailTab.LIKES -> {
                if (state.detailLikes.isEmpty() && !state.isLoadingLikes) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingLikes = true) }
                        api.fetchLikes(state.session.cookie, state.session.xsrfToken, post.rawMid)
                            .onSuccess { list ->
                                _uiState.update { it.copy(detailLikes = list, isLoadingLikes = false) }
                            }
                            .onFailure {
                                _uiState.update { it.copy(isLoadingLikes = false) }
                            }
                    }
                }
            }
            PostDetailTab.COMMENTS -> {
                if (post.comments.isEmpty() && !state.isLoadingComments) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isLoadingComments = true) }
                        api.fetchComments(state.session.cookie, state.session.xsrfToken, post.rawMid)
                            .onSuccess { fetched ->
                                _uiState.update { it.copy(isLoadingComments = false) }
                                updatePostAcrossLists(postId) { p -> p.copy(comments = fetched) }
                            }
                            .onFailure {
                                _uiState.update { it.copy(isLoadingComments = false) }
                            }
                    }
                }
            }
        }
    }

    fun closeDetail() = _uiState.update {
        it.copy(
            activeDetailPostId = null,
            activeSubComment = null,
            detailTab = PostDetailTab.COMMENTS,
            detailReposts = emptyList(),
            detailLikes = emptyList()
        )
    }
    fun setCommentSort(sort: CommentSort) = _uiState.update { it.copy(commentSort = sort) }

    fun toggleCommentLike(postId: Long, commentId: Long) = updatePostAcrossLists(postId) { p ->
        p.copy(
            comments = p.comments.map { c ->
                if (c.id == commentId) c.copy(liked = !c.liked, likes = if (c.liked) c.likes - 1 else c.likes + 1) else c
            }
        )
    }

    fun addComment(postId: Long, text: String, replyToAuthor: String? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val post = state.findPostById(postId)
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        if (post != null) {
            viewModelScope.launch {
                val content = if (replyToAuthor != null) "回复@$replyToAuthor:$trimmed" else trimmed
                val res = api.createComment(state.session.cookie, state.session.xsrfToken, post.rawMid, content)
                res.onFailure { err ->
                    _uiState.update { it.copy(toastMessage = err.message ?: "评论同步失败") }
                }
            }
        }
        val myName = state.session.screenName.ifBlank { "我" }
        updatePostAcrossLists(postId) { p ->
            val updatedComments = if (replyToAuthor != null) {
                p.comments.map { c ->
                    if (c.author == replyToAuthor) {
                        c.copy(
                            replies = c.replies + SubComment(
                                id = System.currentTimeMillis(),
                                author = myName,
                                isAuthor = false,
                                replyTo = replyToAuthor,
                                time = "刚刚",
                                text = trimmed
                            )
                        )
                    } else c
                }
            } else {
                listOf(
                    PostComment(
                        id = System.currentTimeMillis(),
                        author = myName,
                        avatarChar = myName.firstOrNull()?.toString() ?: "我",
                        avatarStart = Color(0xFF6366F1),
                        avatarEnd = Color(0xFFEC4899),
                        avatarUrl = state.session.avatarUrl.ifBlank { null },
                        time = "刚刚",
                        ipLocation = "本地",
                        text = trimmed,
                        likes = 0
                    )
                ) + p.comments
            }
            p.copy(comments = updatedComments, commentsCount = p.commentsCount + 1)
        }
        showToast("评论已发布")
    }

    fun openSubCommentSheet(postId: Long, commentId: Long) {
        val state = _uiState.value
        val targetComment = state.findPostById(postId)?.comments?.find { it.id == commentId }
        _uiState.update {
            it.copy(
                activeSubComment = postId to commentId,
                isLoadingSubComments = state.isLoggedIn && targetComment != null
            )
        }
        if (state.isLoggedIn && targetComment != null) {
            viewModelScope.launch {
                val res = api.fetchSubComments(
                    cookie = state.session.cookie,
                    xsrf = state.session.xsrfToken,
                    cid = targetComment.rawCid,
                    parentAuthor = targetComment.author
                )
                res.onSuccess { fetched ->
                    if (fetched.isNotEmpty()) {
                        updatePostAcrossLists(postId) { p ->
                            p.copy(
                                comments = p.comments.map { c ->
                                    if (c.id == commentId) {
                                        val existingIds = fetched.map { it.id }.toSet()
                                        val merged = fetched + c.replies.filterNot { it.id in existingIds }
                                        c.copy(
                                            replies = merged,
                                            totalReplyCount = maxOf(c.totalReplyCount, merged.size)
                                        )
                                    } else c
                                }
                            )
                        }
                    }
                }
                _uiState.update { it.copy(isLoadingSubComments = false) }
            }
        }
    }

    fun closeSubCommentSheet() = _uiState.update {
        it.copy(activeSubComment = null, isLoadingSubComments = false)
    }

    fun toggleSubCommentLike(postId: Long, commentId: Long, replyId: Long) = updatePostAcrossLists(postId) { p ->
        p.copy(
            comments = p.comments.map { c ->
                if (c.id == commentId) {
                    c.copy(
                        replies = c.replies.map { r ->
                            if (r.id == replyId) {
                                r.copy(liked = !r.liked, likes = if (r.liked) (r.likes - 1).coerceAtLeast(0) else r.likes + 1)
                            } else r
                        }
                    )
                } else c
            }
        )
    }

    fun addSubCommentReply(postId: Long, commentId: Long, text: String, replyToAuthor: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val post = state.findPostById(postId)
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        if (post != null) {
            viewModelScope.launch {
                val content = "回复@$replyToAuthor:$trimmed"
                val res = api.createComment(state.session.cookie, state.session.xsrfToken, post.rawMid, content)
                res.onFailure { err ->
                    _uiState.update { it.copy(toastMessage = err.message ?: "回复同步失败") }
                }
            }
        }
        val myName = state.session.screenName.ifBlank { "我" }
        val nowMs = System.currentTimeMillis()
        val newReply = SubComment(
            id = nowMs,
            author = myName,
            avatarUrl = state.session.avatarUrl.ifBlank { null },
            isAuthor = false,
            replyTo = replyToAuthor,
            time = "刚刚",
            ipLocation = "本地",
            text = trimmed,
            likes = 0,
            liked = false,
            createdAtEpoch = nowMs
        )
        updatePostAcrossLists(postId) { p ->
            p.copy(
                comments = p.comments.map { c ->
                    if (c.id == commentId) {
                        c.copy(
                            replies = listOf(newReply) + c.replies,
                            totalReplyCount = maxOf(c.totalReplyCount, c.replies.size) + 1
                        )
                    } else c
                },
                commentsCount = p.commentsCount + 1
            )
        }
        showToast("回复已发布")
    }

    fun repostSubComment(postId: Long, reply: SubComment) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        val quoteContent = "//@${reply.author}:${reply.text}"
        updatePostAcrossLists(postId) { it.copy(reposts = it.reposts + 1) }
        viewModelScope.launch {
            api.repostStatus(state.session.cookie, state.session.xsrfToken, post.rawMid, quoteContent)
                .onSuccess { showToast("已转发 @${reply.author} 的回复") }
                .onFailure { err ->
                    updatePostAcrossLists(postId) { it.copy(reposts = (it.reposts - 1).coerceAtLeast(0)) }
                    showToast(err.message ?: "转发失败")
                }
        }
    }

    fun reportSubComment(postId: Long, commentId: Long, replyId: Long) {
        updatePostAcrossLists(postId) { p ->
            p.copy(
                comments = p.comments.map { c ->
                    if (c.id == commentId) {
                        val remaining = c.replies.filterNot { it.id == replyId }
                        c.copy(
                            replies = remaining,
                            totalReplyCount = (c.totalReplyCount - 1).coerceAtLeast(remaining.size)
                        )
                    } else c
                }
            )
        }
        showToast("已提交投诉并隐藏该回复")
    }

    // --- Lightbox & Save Original Image ---
    fun openLightbox(postId: Long, index: Int, isQuoteMedia: Boolean = false) = _uiState.update {
        it.copy(lightbox = LightboxState(postId, index, isQuoteMedia))
    }
    fun setLightboxIndex(index: Int) = _uiState.update { s ->
        s.lightbox?.let { s.copy(lightbox = it.copy(index = index)) } ?: s
    }

    fun closeLightbox() = _uiState.update { it.copy(lightbox = null) }

    fun openStandaloneImage(url: String?, title: String, subtitle: String) {
        if (url.isNullOrBlank()) return
        _uiState.update { it.copy(standaloneImage = StandaloneImageState(url, title, subtitle)) }
    }

    fun closeStandaloneImage() = _uiState.update { it.copy(standaloneImage = null) }

    fun saveStandaloneImage() {
        val url = _uiState.value.standaloneImage?.url ?: return
        viewModelScope.launch {
            showToast("正在保存原图到相册…")
            val res = ImageSaver.saveToGallery(getApplication(), url)
            res.onSuccess { name -> showToast("已保存到 Pictures/Weilan/$name") }
                .onFailure { err -> showToast("保存失败：${err.message}") }
        }
    }

    fun saveCurrentLightboxImage() {
        val state = _uiState.value
        val lb = state.lightbox ?: return
        val post = state.findPostById(lb.postId) ?: return
        val arts = if (lb.isQuoteMedia) post.quote?.mediaArts.orEmpty() else post.mediaArts
        val art = arts.getOrNull(lb.index) ?: return
        val url = if (state.customSettings.saveOriginalImage) {
            art.largeImageUrl ?: art.imageUrl
        } else {
            art.imageUrl ?: art.largeImageUrl
        } ?: return
        viewModelScope.launch {
            showToast("正在保存原图到相册…")
            val res = ImageSaver.saveToGallery(getApplication(), url)
            res.onSuccess { name ->
                showToast("已保存到 Pictures/Weilan/$name")
            }.onFailure { err ->
                showToast("保存失败：${err.message}")
            }
        }
    }

    // --- In-App WebView ---
    fun openInAppWeb(url: String, title: String = "网页") {
        if (url.isBlank()) return
        _uiState.update { it.copy(activeWebPage = InAppWebState(url, title)) }
    }

    fun closeInAppWeb() = _uiState.update { it.copy(activeWebPage = null) }

    // --- Live Room ---
    fun openLiveRoom(title: String, url: String?) {
        if (url.isNullOrBlank()) return
        _uiState.update { it.copy(activeLiveRoom = LiveRoomState(title, url)) }
    }

    fun closeLiveRoom() = _uiState.update { it.copy(activeLiveRoom = null) }

    fun handleAvatarClick(uid: String, name: String, isLive: Boolean, liveUrl: String?) {
        if (isLive && !liveUrl.isNullOrBlank()) {
            openLiveRoom(name, liveUrl)
        } else {
            openUserProfile(uid)
        }
    }

    // --- Video ---
    private fun isVideoUrlBrokenOrExpired(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        // Old cached URLs truncated at "KID=unistore" (missing ",video")
        if (url.endsWith("KID=unistore")) return true
        val expMatch = Regex("[?&]Expires=(\\d+)").find(url)
        val expSec = expMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (expSec != null) {
            val nowSec = System.currentTimeMillis() / 1000L
            if (expSec <= nowSec + 30L) return true
        }
        return false
    }

    fun openVideo(postId: Long) {
        _uiState.update { it.copy(activeVideoPostId = postId) }
        val post = _uiState.value.findPostById(postId) ?: return
        val video = post.videoMeta ?: post.quote?.videoMeta
        if (isVideoUrlBrokenOrExpired(video?.streamUrl)) {
            refreshVideoUrl(postId)
        }
    }

    fun refreshVideoUrl(postId: Long) {
        val state = _uiState.value
        val post = state.findPostById(postId) ?: return
        val targetMid = if (post.videoMeta != null) post.rawMid else (post.quote?.rawMid?.ifBlank { post.rawMid } ?: post.rawMid)
        if (targetMid.isBlank()) return
        viewModelScope.launch {
            api.fetchFreshVideoMeta(state.session.cookie, state.session.xsrfToken, targetMid)
                .onSuccess { fresh ->
                    updatePostAcrossLists(postId) { p ->
                        if (p.videoMeta != null) {
                            p.copy(videoMeta = fresh)
                        } else if (p.quote?.videoMeta != null) {
                            p.copy(quote = p.quote.copy(videoMeta = fresh))
                        } else {
                            p.copy(videoMeta = fresh)
                        }
                    }
                }
        }
    }

    fun closeVideo() = _uiState.update { it.copy(activeVideoPostId = null) }

    // --- Inbox & DM Chat ---
    fun markAllRead() = _uiState.update { state ->
        state.copy(
            notifications = state.notifications.map { it.copy(unread = false) },
            chats = state.chats.map { it.copy(unread = 0) },
            toastMessage = "全部消息与私信已读"
        )
    }

    fun openChat(chatId: String) {
        val state = _uiState.value
        _uiState.update { s ->
            s.copy(
                activeChatId = chatId,
                chats = s.chats.map { if (it.id == chatId) it.copy(unread = 0) else it }
            )
        }
        val chat = state.chats.find { it.id == chatId } ?: return
        if (state.isLoggedIn) {
            viewModelScope.launch {
                val res = api.fetchChatMessages(state.session.cookie, state.session.xsrfToken, chat.uid, state.session.uid)
                res.onSuccess { msgs ->
                    if (msgs.isNotEmpty()) {
                        _uiState.update { s ->
                            s.copy(chats = s.chats.map { if (it.id == chatId) it.copy(messages = msgs) else it })
                        }
                    }
                }
            }
        }
    }

    fun closeChat() = _uiState.update { it.copy(activeChatId = null) }

    fun sendChatMessage(chatId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val chat = state.chats.find { it.id == chatId } ?: return
        if (state.isLoggedIn) {
            viewModelScope.launch {
                val res = api.sendDirectMessage(state.session.cookie, state.session.xsrfToken, chat.uid, trimmed)
                res.onFailure { err ->
                    showToast(err.message ?: "私信发送失败")
                }
            }
        }
        _uiState.update { s ->
            s.copy(
                chats = s.chats.map { c ->
                    if (c.id != chatId) c else c.copy(
                        lastTime = "刚刚",
                        messages = c.messages + ChatMessage(
                            id = System.currentTimeMillis(),
                            fromMe = true,
                            text = trimmed,
                            time = "刚刚",
                            read = false
                        )
                    )
                }
            )
        }
    }

    // --- Post More Actions Menu ---
    fun openPostMenu(postId: Long) = _uiState.update { it.copy(activeMenuPostId = postId) }
    fun closePostMenu() = _uiState.update { it.copy(activeMenuPostId = null) }

    fun hidePost(postId: Long, reason: String = "已隐藏该条微博") {
        _uiState.update { s ->
            s.copy(
                posts = s.posts.filterNot { it.id == postId },
                searchResults = s.searchResults?.filterNot { it.id == postId },
                activeMenuPostId = null,
                toastMessage = reason
            )
        }
    }

    fun unfollowAuthor(post: WeiboPost) {
        val state = _uiState.value
        _uiState.update { it.copy(activeMenuPostId = null) }
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        viewModelScope.launch {
            val res = api.unfollowUser(state.session.cookie, state.session.xsrfToken, post.authorUid)
            res.onSuccess {
                showToast("已取消关注 ${post.author}")
            }.onFailure { err ->
                showToast(err.message ?: "取消关注失败")
            }
        }
    }

    // --- User Profile Page (Click any Avatar) ---
    fun openUserProfile(uid: String) {
        if (uid.isBlank()) {
            showToast("无法获取该用户主页信息")
            return
        }
        val state = _uiState.value
        _uiState.update {
            it.copy(
                activeUserProfile = null,
                activeUserPosts = emptyList(),
                isLoadingUserProfile = true
            )
        }
        viewModelScope.launch {
            val detailRes = api.fetchUserDetail(state.session.cookie, state.session.xsrfToken, uid)
            val postsRes = api.fetchUserStatuses(state.session.cookie, state.session.xsrfToken, uid)
            detailRes.onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        activeUserProfile = detail,
                        activeUserPosts = postsRes.getOrDefault(emptyList()),
                        isLoadingUserProfile = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingUserProfile = false, toastMessage = err.message ?: "加载用户主页失败")
                }
            }
        }
    }

    fun closeUserProfile() = _uiState.update {
        it.copy(activeUserProfile = null, activeUserPosts = emptyList(), isLoadingUserProfile = false)
    }

    fun toggleFollowActiveUser() {
        val state = _uiState.value
        val user = state.activeUserProfile ?: return
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        val targetFollowing = !user.following
        viewModelScope.launch {
            val res = if (targetFollowing) {
                api.followUser(state.session.cookie, state.session.xsrfToken, user.uid)
            } else {
                api.unfollowUser(state.session.cookie, state.session.xsrfToken, user.uid)
            }
            res.onSuccess {
                _uiState.update { s ->
                    s.copy(
                        activeUserProfile = s.activeUserProfile?.copy(following = targetFollowing),
                        toastMessage = if (targetFollowing) "已关注 ${user.screenName}" else "已取消关注 ${user.screenName}"
                    )
                }
            }.onFailure { err ->
                showToast(err.message ?: "操作失败")
            }
        }
    }

    fun startChatWithUser(user: WeiboUserDetail) {
        val state = _uiState.value
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        val existing = state.chats.find { it.uid == user.uid }
        if (existing == null) {
            val newThread = ChatThread(
                id = user.uid,
                uid = user.uid,
                user = user.screenName,
                status = "微博私信",
                avatarChar = user.screenName.firstOrNull()?.toString() ?: "信",
                avatarStart = Color(0xFF4F46E5),
                avatarEnd = Color(0xFF06B6D4),
                avatarUrl = user.avatarUrl,
                unread = 0,
                lastTime = "刚刚",
                messages = emptyList()
            )
            _uiState.update { s -> s.copy(chats = listOf(newThread) + s.chats) }
        }
        openChat(user.uid)
    }

    // --- Compose ---
    fun setComposeOpen(open: Boolean) {
        if (open && !_uiState.value.isLoggedIn) {
            openLoginScreen()
            return
        }
        _uiState.update {
            if (!open) it.copy(composeOpen = false, composeDraftText = "")
            else it.copy(composeOpen = true)
        }
    }

    fun publishPostWithMedia(text: String, imageUris: List<Uri>, visible: Int) {
        val state = _uiState.value
        if (!state.isLoggedIn) {
            openLoginScreen()
            return
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPublishing = true) }
            val uploadedIds = mutableListOf<String>()
            val resolver = getApplication<Application>().contentResolver
            for ((idx, uri) in imageUris.withIndex()) {
                val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                if (bytes != null) {
                    val upRes = api.uploadPic(state.session.cookie, state.session.xsrfToken, bytes, "weilan_$idx.jpg")
                    upRes.onSuccess { uploadedIds += it }
                }
            }
            val finalContent = trimmed.ifBlank { "分享图片" }
            val res = api.publishStatus(
                cookie = state.session.cookie,
                xsrf = state.session.xsrfToken,
                content = finalContent,
                picIds = uploadedIds,
                visible = visible
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        composeOpen = false,
                        composeDraftText = "",
                        toastMessage = if (uploadedIds.isNotEmpty()) "已发布图文微博 (${uploadedIds.size}图)" else "已发布到微博"
                    )
                }
                refreshTimeline()
            }.onFailure { err ->
                _uiState.update { it.copy(isPublishing = false, toastMessage = err.message ?: "发布失败") }
            }
        }
    }

    // --- Hot Algorithmic Feed, Global Search Overlay, Custom Settings, History & Drafts ---
    fun selectHotChannel(channel: String) {
        if (_uiState.value.activeHotChannel == channel && _uiState.value.hotFeedPosts.isNotEmpty()) return
        _uiState.update { it.copy(activeHotChannel = channel, hotFeedPosts = emptyList(), hotFeedPage = 1) }
        refreshHotFeed(silent = false)
    }

    fun refreshHotFeed(silent: Boolean = false, fromPullGesture: Boolean = false) {
        val state = _uiState.value
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isRefreshingHotFeed = true,
                        isPullRefreshingHotFeed = fromPullGesture
                    )
                }
            }
            val res = api.fetchHotChannelFeed(
                channel = state.activeHotChannel,
                cookie = state.session.cookie,
                xsrf = state.session.xsrfToken,
                page = 1
            )
            res.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        hotFeedPosts = list,
                        hotFeedPage = 1,
                        isRefreshingHotFeed = false,
                        isPullRefreshingHotFeed = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRefreshingHotFeed = false,
                        isPullRefreshingHotFeed = false,
                        toastMessage = if (silent) it.toastMessage else (err.message ?: "热门内容加载失败")
                    )
                }
            }
        }
    }

    fun loadMoreHotFeed() {
        val state = _uiState.value
        if (state.isLoadingMoreHotFeed || state.isRefreshingHotFeed) return
        val nextPage = state.hotFeedPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreHotFeed = true) }
            val res = api.fetchHotChannelFeed(
                channel = state.activeHotChannel,
                cookie = state.session.cookie,
                xsrf = state.session.xsrfToken,
                page = nextPage
            )
            res.onSuccess { more ->
                _uiState.update { s ->
                    val existingIds = s.hotFeedPosts.map { it.id }.toHashSet()
                    val fresh = more.filterNot { it.id in existingIds }
                    s.copy(
                        hotFeedPosts = s.hotFeedPosts + fresh,
                        hotFeedPage = nextPage,
                        isLoadingMoreHotFeed = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMoreHotFeed = false) }
            }
        }
    }

    fun updateHotChannels(channels: List<String>) {
        val sanitized = channels.distinct().ifEmpty { listOf("推荐") }
        updateCustomSettings { it.copy(hotChannels = sanitized) }
        if (_uiState.value.activeHotChannel !in sanitized) {
            selectHotChannel(sanitized.first())
        }
    }

    fun openSearchOverlay() {
        _uiState.update { it.copy(searchOverlayOpen = true) }
        if (_uiState.value.hotList.isEmpty()) refreshHotSearch(silent = true)
    }

    fun closeSearchOverlay() {
        _uiState.update { it.copy(searchOverlayOpen = false, searchResults = null, searchQuery = "", isSearching = false) }
    }

    fun openSettingsPage(page: String) {
        _uiState.update { it.copy(activeSettingsPage = page) }
        if (page == "hub:favorites") loadFavorites()
    }

    fun closeSettingsPage() {
        val current = _uiState.value.activeSettingsPage
        if (current != null && current != "main" && !current.startsWith("hub:")) {
            _uiState.update { it.copy(activeSettingsPage = "main") }
        } else {
            _uiState.update { it.copy(activeSettingsPage = null) }
        }
    }

    fun closeAllSettings() {
        _uiState.update { it.copy(activeSettingsPage = null) }
    }

    fun updateCustomSettings(transform: (CustomAppSettings) -> CustomAppSettings) {
        val updated = transform(_uiState.value.customSettings)
        val syncedPreferOriginal = when (updated.imageQualityMode) {
            "始终省流标清" -> false
            else -> true
        }
        _uiState.update { s ->
            s.copy(
                customSettings = updated,
                wifiOriginalImage = syncedPreferOriginal,
                commentSort = if (updated.subCommentByTime) CommentSort.TIME else CommentSort.HOT,
                prefs = s.prefs.copy(
                    postFontSizeSp = updated.postFontSizeSp,
                    postLineHeightExtraSp = updated.postLineHeightExtraSp,
                    avatarShapeSquare = updated.avatarShapeSquare,
                    showActionButtons = updated.showActionButtons,
                    showBookmarkButton = updated.showBookmarkButton,
                    nameFollowAccent = updated.nameFollowAccent,
                    leftIndentBody = updated.leftIndentBody,
                    dimImageInDark = updated.dimImageInDark
                )
            )
        }
        viewModelScope.launch {
            prefsRepo.saveCustomSettings(updated)
            prefsRepo.setWifiOriginalImage(syncedPreferOriginal)
        }
    }

    fun loadFavorites() {
        val state = _uiState.value
        if (!state.isLoggedIn) {
            showToast("请先登录微博账号查看收藏")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFavorites = true) }
            api.fetchFavorites(state.session.cookie, state.session.xsrfToken)
                .onSuccess { list ->
                    _uiState.update { it.copy(favoritesPosts = list, isLoadingFavorites = false) }
                }
                .onFailure {
                    val localBookmarked = (state.posts + state.hotFeedPosts).filter { it.bookmarked }.distinctBy { it.id }
                    _uiState.update { it.copy(favoritesPosts = localBookmarked, isLoadingFavorites = false) }
                }
        }
    }

    fun addBlockedUser(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val updated = _uiState.value.blockedUsers + trimmed
        _uiState.update { it.copy(blockedUsers = updated, toastMessage = "已将「$trimmed」加入黑名单") }
        viewModelScope.launch { prefsRepo.updateBlockedUsers(updated) }
    }

    fun removeBlockedUser(name: String) {
        val updated = _uiState.value.blockedUsers - name
        _uiState.update { it.copy(blockedUsers = updated, toastMessage = "已移出黑名单") }
        viewModelScope.launch { prefsRepo.updateBlockedUsers(updated) }
    }

    fun recordBrowseHistory(post: WeiboPost) {
        val item = BrowseHistoryItem(
            postId = post.id,
            rawMid = post.rawMid,
            author = post.author,
            authorUid = post.authorUid,
            snippet = post.text.replace("\n", " ").take(64).ifBlank { "查看了一条微博" },
            viewedAtEpoch = System.currentTimeMillis()
        )
        val updated = (listOf(item) + _uiState.value.browseHistory.filterNot { it.postId == post.id }).take(80)
        _uiState.update { it.copy(browseHistory = updated) }
        viewModelScope.launch { prefsRepo.saveBrowseHistory(updated) }
    }

    fun clearBrowseHistory() {
        _uiState.update { it.copy(browseHistory = emptyList(), toastMessage = "已清空浏览历史") }
        viewModelScope.launch { prefsRepo.saveBrowseHistory(emptyList()) }
    }

    fun saveDraft(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val draft = PostDraft(id = System.currentTimeMillis(), text = trimmed, savedAtEpoch = System.currentTimeMillis())
        val updated = (listOf(draft) + _uiState.value.drafts).take(30)
        _uiState.update { it.copy(drafts = updated, composeDraftText = "", toastMessage = "已保存到草稿箱") }
        viewModelScope.launch { prefsRepo.saveDrafts(updated) }
    }

    fun deleteDraft(id: Long) {
        val updated = _uiState.value.drafts.filterNot { it.id == id }
        _uiState.update { it.copy(drafts = updated, toastMessage = "已删除草稿") }
        viewModelScope.launch { prefsRepo.saveDrafts(updated) }
    }

    fun resumeDraft(draft: PostDraft) {
        val updated = _uiState.value.drafts.filterNot { it.id == draft.id }
        _uiState.update {
            it.copy(
                drafts = updated,
                composeDraftText = draft.text,
                activeSettingsPage = null,
                composeOpen = true
            )
        }
        viewModelScope.launch { prefsRepo.saveDrafts(updated) }
    }

    fun clearComposeDraftText() = _uiState.update { it.copy(composeDraftText = "") }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageCache() {
        viewModelScope.launch {
            runCatching {
                val loader = getApplication<Application>().imageLoader
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                feedCacheRepo.clear()
            }
            showToast("已清理图片与本地缓存")
        }
    }

    fun setDockHiddenByScroll(hidden: Boolean) {
        if (!_uiState.value.customSettings.hideDockOnScroll) {
            if (_uiState.value.dockHiddenByScroll) _uiState.update { it.copy(dockHiddenByScroll = false) }
            return
        }
        if (_uiState.value.dockHiddenByScroll != hidden) {
            _uiState.update { it.copy(dockHiddenByScroll = hidden) }
        }
    }

    fun saveHomeScrollAnchor(postId: Long, offset: Int) {
        if (postId == 0L) return
        viewModelScope.launch {
            prefsRepo.saveHomeScrollAnchor(postId, offset)
        }
    }

    fun consumePendingRestoreAnchor() {
        if (_uiState.value.pendingRestoreAnchor != null) {
            _uiState.update { it.copy(pendingRestoreAnchor = null) }
        }
    }

    fun showToast(msg: String) = _uiState.update { it.copy(toastMessage = msg) }
    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }
}
