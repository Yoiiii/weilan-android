package com.weilan.app.data

import android.text.Html
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

data class TimelineResult(
    val posts: List<WeiboPost>,
    val nextMaxId: String?
)

data class HotSearchResult(
    val items: List<HotSearchItem>,
    val tabs: List<HotBoardTab>
)

class WeiboApiClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private fun buildRequest(url: String, cookie: String, xsrf: String = ""): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", mobileUserAgent)
            .header("Referer", "https://m.weibo.cn/")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Accept", "application/json, text/plain, */*")
        if (cookie.isNotBlank()) {
            builder.header("Cookie", cookie)
        }
        if (xsrf.isNotBlank()) {
            builder.header("X-XSRF-TOKEN", xsrf)
        }
        return builder
    }

    private fun executeJson(request: Request): JsonObject? {
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) return null
            return runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        }
    }

    /** Fetch XSRF token (st) + current logged-in user profile */
    suspend fun fetchSessionProfile(cookie: String): Result<StoredSession> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = executeJson(buildRequest("https://m.weibo.cn/api/config", cookie).get().build())
                ?: error("无法连接微博接口，请检查网络")
            val data = cfg.obj("data") ?: error("登录态解析失败")
            val isLogin = data.bool("login") ?: false
            val st = data.str("st") ?: extractCookieValue(cookie, "XSRF-TOKEN").orEmpty()
            val uid = data.str("uid").orEmpty()
            if (!isLogin || uid.isBlank()) {
                error("微博登录态未生效，请重新登录")
            }

            // Fetch profile details
            var screenName = "微博用户"
            var avatarUrl = ""
            var coverUrl = ""
            var description = ""
            var followCount = 0
            var followersCount = 0
            var statusesCount = 0

            val profileJson = executeJson(
                buildRequest("https://m.weibo.cn/api/container/getIndex?type=uid&value=$uid", cookie, st).get().build()
            )
            val userInfo = profileJson?.obj("data")?.obj("userInfo")
            if (userInfo != null) {
                screenName = userInfo.str("screen_name") ?: screenName
                avatarUrl = resolveAvatarUrl(userInfo)
                coverUrl = fixUrl(
                    userInfo.str("cover_image_phone")
                        ?: userInfo.str("cover_image")
                        ?: ""
                )
                description = userInfo.str("description").orEmpty()
                followCount = userInfo.int("follow_count") ?: 0
                followersCount = userInfo.int("followers_count") ?: 0
                statusesCount = userInfo.int("statuses_count") ?: 0
            }

            StoredSession(
                cookie = cookie,
                xsrfToken = st,
                uid = uid,
                screenName = screenName,
                avatarUrl = avatarUrl,
                coverUrl = coverUrl,
                description = description,
                followCount = followCount,
                followersCount = followersCount,
                statusesCount = statusesCount
            )
        }
    }

    /** Fetch logged-in user's real Home Friends Timeline */
    suspend fun fetchFriendsTimeline(
        cookie: String,
        xsrf: String,
        maxId: String? = null
    ): Result<TimelineResult> = withContext(Dispatchers.IO) {
        runCatching {
            val url = if (maxId.isNullOrBlank()) {
                "https://m.weibo.cn/feed/friends"
            } else {
                "https://m.weibo.cn/feed/friends?max_id=$maxId"
            }
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取关注时间线失败")
            val ok = root.int("ok") ?: 0
            if (ok != 1) error(root.str("msg") ?: "登录已过期，请重新登录")

            val data = root.obj("data") ?: error("时间线数据为空")
            val statuses = data.arr("statuses").orEmpty()
            val posts = statuses.mapNotNull { it.asObj()?.let(::parseStatusToPost) }
            val nextMaxId = data.str("max_id") ?: data.long("max_id")?.toString()
            TimelineResult(posts = posts, nextMaxId = nextMaxId)
        }
    }

    /** Fetch real-time Weibo Hot Search via weibo.com/ajax/statuses/hot_band (ad-free, reliable) with m.weibo.cn fallback */
    suspend fun fetchHotSearch(
        cookie: String = "",
        boardKey: String = "hot_all"
    ): Result<HotSearchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val ajaxReq = Request.Builder()
                .url("https://weibo.com/ajax/statuses/hot_band")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
                .header("Referer", "https://weibo.com/")
                .header("Accept", "application/json, text/plain, */*")
                .apply { if (cookie.isNotBlank()) header("Cookie", cookie) }
                .get()
                .build()

            val ajaxRoot = executeJson(ajaxReq)
            val bandList = ajaxRoot?.obj("data")?.arr("band_list")
            if (bandList != null && bandList.isNotEmpty()) {
                val entKeywords = listOf("艺人", "综艺", "剧集", "电影", "音乐", "演出", "明星", "动漫", "娱乐", "影视")
                val newsKeywords = listOf("新闻", "民生", "时政", "财经", "社会", "国际", "海外", "科技", "教育", "汽车", "互联网", "体育")

                val rawEntries = bandList.mapNotNull { el ->
                    val obj = el.asObj() ?: return@mapNotNull null
                    if ((obj.int("is_ad") ?: 0) == 1 || (obj.int("topic_ad") ?: 0) == 1) return@mapNotNull null
                    val word = obj.str("word")?.trim().orEmpty()
                    if (word.isBlank()) return@mapNotNull null
                    val num = obj.long("num") ?: obj.long("raw_hot") ?: 0L
                    val label = obj.str("label_name")?.trim().orEmpty()
                    val cat = (obj.str("category").orEmpty() + " " + obj.str("flag_desc").orEmpty()).trim()
                    QuadEntry(word, num, label, cat)
                }

                val filtered = when (boardKey) {
                    "hot_ent" -> rawEntries.filter { e -> entKeywords.any { k -> e.cat.contains(k) } }
                    "hot_news" -> rawEntries.filter { e -> newsKeywords.any { k -> e.cat.contains(k) } }
                    "hot_rising" -> rawEntries.filter { e -> e.label in listOf("新", "沸", "爆") }
                        .ifEmpty { rawEntries.take(20) }
                    else -> rawEntries
                }.ifEmpty { rawEntries }.take(25)

                val maxHeat = filtered.maxOfOrNull { it.num }?.coerceAtLeast(1L) ?: 1L
                val items = filtered.mapIndexed { idx, e ->
                    val pct = if (e.num > 0) (e.num.toFloat() / maxHeat.toFloat()).coerceIn(0.18f, 1f)
                    else (1f - idx * 0.04f).coerceIn(0.2f, 1f)
                    HotSearchItem(
                        rank = idx + 1,
                        title = e.word,
                        heat = if (e.num >= 10000) String.format("%.1f 万", e.num / 10000.0) else e.num.toString(),
                        tag = e.label,
                        percent = pct
                    )
                }
                return@runCatching HotSearchResult(items = items, tabs = emptyList())
            }

            // Fallback to m.weibo.cn mobile realtimehot
            val url = "https://m.weibo.cn/api/container/getIndex?containerid=106003type%3D25%26t%3D3%26disable_hot%3D1%26filter_type%3Drealtimehot"
            val root = executeJson(buildRequest(url, cookie).get().build())
                ?: error("获取实时热搜失败")
            val cards = root.obj("data")?.arr("cards").orEmpty()
            val items = mutableListOf<HotSearchItem>()
            var rankCounter = 1
            for (cardEl in cards) {
                val cardGroup = cardEl.asObj()?.arr("card_group") ?: continue
                for (entryEl in cardGroup) {
                    val entry = entryEl.asObj() ?: continue
                    val title = entry.str("desc")?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val extr = entry.str("desc_extr").orEmpty()
                    if (extr.isBlank() && items.isNotEmpty()) continue
                    val iconUrl = entry.str("icon").orEmpty()
                    val tag = when {
                        iconUrl.contains("boil") || iconUrl.contains("fei") -> "沸"
                        iconUrl.contains("hot") || iconUrl.contains("re") -> "热"
                        iconUrl.contains("new") || iconUrl.contains("xin") -> "新"
                        iconUrl.contains("boom") || iconUrl.contains("bao") -> "爆"
                        else -> ""
                    }
                    items += HotSearchItem(
                        rank = rankCounter++,
                        title = title,
                        heat = formatHeat(extr),
                        tag = tag,
                        percent = (1f - (rankCounter - 2) * 0.045f).coerceIn(0.2f, 1f),
                        scheme = entry.str("scheme")
                    )
                    if (items.size >= 20) break
                }
                if (items.size >= 20) break
            }
            if (items.isEmpty()) error("热搜列表为空")
            HotSearchResult(items = items, tabs = emptyList())
        }
    }

    private data class QuadEntry(val word: String, val num: Long, val label: String, val cat: String)

    /** Fetch real Weibo Hot / Algorithmic Channel Feed (推荐 / 视频 / 数码 / 体育 / 萌宠 / 财经 等) */
    suspend fun fetchHotChannelFeed(
        channel: String,
        cookie: String = "",
        xsrf: String = "",
        page: Int = 1
    ): Result<List<WeiboPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val containerId = when (channel) {
                "推荐" -> "102803"
                "视频" -> "102803_ctg1_4288_-_ctg1_4288"
                "数码" -> "102803_ctg1_5088_-_ctg1_5088"
                "体育" -> "102803_ctg1_1388_-_ctg1_1388"
                "萌宠" -> "102803_ctg1_2788_-_ctg1_2788"
                "财经" -> "102803_ctg1_4788_-_ctg1_4788"
                "影视" -> "102803_ctg1_3288_-_ctg1_3288"
                "游戏" -> "102803_ctg1_4888_-_ctg1_4888"
                "美食" -> "102803_ctg1_2688_-_ctg1_2688"
                "汽车" -> "102803_ctg1_5188_-_ctg1_5188"
                else -> "102803"
            }
            val url = "https://m.weibo.cn/api/container/getIndex?containerid=${URLEncoder.encode(containerId, "UTF-8")}&openApp=0&page=$page"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
            val cards = root?.obj("data")?.arr("cards").orEmpty()
            val posts = mutableListOf<WeiboPost>()
            for (cardEl in cards) {
                val card = cardEl.asObj() ?: continue
                val mblog = card.obj("mblog")
                if (mblog != null) {
                    parseStatusToPost(mblog)?.let { posts += it }
                    continue
                }
                val group = card.arr("card_group").orEmpty()
                for (sub in group) {
                    val subMblog = sub.asObj()?.obj("mblog") ?: continue
                    parseStatusToPost(subMblog)?.let { posts += it }
                }
            }
            if (posts.isNotEmpty()) return@runCatching posts.distinctBy { it.id }

            // Fallback: search by channel keyword so the feed is never empty
            val fallbackKeyword = if (channel == "推荐") "热门" else channel
            val searchUrl = "https://m.weibo.cn/api/container/getIndex?containerid=${
                URLEncoder.encode("100103type=1&q=$fallbackKeyword", "UTF-8")
            }&page_type=searchall&page=$page"
            val sRoot = executeJson(buildRequest(searchUrl, cookie, xsrf).get().build())
                ?: error("获取「$channel」热门微博失败")
            val sCards = sRoot.obj("data")?.arr("cards").orEmpty()
            val sPosts = mutableListOf<WeiboPost>()
            for (c in sCards) {
                val obj = c.asObj() ?: continue
                obj.obj("mblog")?.let { m -> parseStatusToPost(m)?.let { sPosts += it } }
                obj.arr("card_group").orEmpty().forEach { sub ->
                    sub.asObj()?.obj("mblog")?.let { m -> parseStatusToPost(m)?.let { sPosts += it } }
                }
            }
            sPosts.distinctBy { it.id }
        }
    }

    /** Fetch user's real Favorites (我的收藏) */
    suspend fun fetchFavorites(
        cookie: String,
        xsrf: String,
        page: Int = 1
    ): Result<List<WeiboPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val ajaxReq = Request.Builder()
                .url("https://weibo.com/ajax/favorites/all_fav?page=$page")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
                .header("Referer", "https://weibo.com/")
                .header("Accept", "application/json, text/plain, */*")
                .apply { if (cookie.isNotBlank()) header("Cookie", cookie) }
                .get()
                .build()
            val root = executeJson(ajaxReq)
            val dataList = root?.arr("data").orEmpty()
            val parsed = dataList.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val status = obj.obj("status") ?: obj
                if (status.str("id").isNullOrBlank() && status.long("id") == null) null
                else parseStatusToPost(status)?.copy(bookmarked = true)
            }
            if (parsed.isNotEmpty()) return@runCatching parsed

            // Fallback to m.weibo.cn container
            val mRoot = executeJson(buildRequest("https://m.weibo.cn/api/container/getIndex?containerid=230259&page=$page", cookie, xsrf).get().build())
            val cards = mRoot?.obj("data")?.arr("cards").orEmpty()
            val posts = mutableListOf<WeiboPost>()
            for (c in cards) {
                val obj = c.asObj() ?: continue
                obj.obj("mblog")?.let { m -> parseStatusToPost(m)?.let { posts += it.copy(bookmarked = true) } }
                obj.arr("card_group").orEmpty().forEach { sub ->
                    sub.asObj()?.obj("mblog")?.let { m -> parseStatusToPost(m)?.let { posts += it.copy(bookmarked = true) } }
                }
            }
            posts
        }
    }

    /** Fetch real threaded comments (including sub-comments) */
    suspend fun fetchComments(cookie: String, xsrf: String, postMid: String): Result<List<PostComment>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/comments/hotflow?id=$postMid&mid=$postMid&max_id_type=0"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取评论失败")
            val list = root.obj("data")?.arr("data").orEmpty()
            list.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val user = obj.obj("user")
                val author = user?.str("screen_name") ?: "微博用户"
                val avatarUrl = resolveAvatarUrl(user)
                val badge = parseVerifiedBadge(user)
                val vipLevel = user?.int("mbrank") ?: 0
                val isSvip = (user?.int("mbtype") ?: 0) >= 12
                val rawCid = obj.str("id") ?: obj.long("id")?.toString() ?: System.nanoTime().toString()
                val subList = obj.arr("comments").orEmpty().mapNotNull { subEl ->
                    val sObj = subEl.asObj() ?: return@mapNotNull null
                    parseSubComment(sObj, author)
                }
                val totalReplyCount = maxOf(obj.int("total_number") ?: 0, subList.size)
                val rawTime = obj.str("created_at").orEmpty()
                PostComment(
                    id = obj.long("id") ?: rawCid.toLongOrNull() ?: System.nanoTime(),
                    rawCid = rawCid,
                    authorUid = user?.str("id") ?: user?.long("id")?.toString().orEmpty(),
                    author = author,
                    avatarChar = author.firstOrNull()?.toString() ?: "微",
                    avatarStart = Color(0xFF4F46E5),
                    avatarEnd = Color(0xFF06B6D4),
                    avatarUrl = avatarUrl.ifBlank { null },
                    verifiedBadge = badge,
                    vipLevel = vipLevel,
                    isSvip = isSvip,
                    time = formatCreatedAt(rawTime),
                    ipLocation = obj.str("source")?.removePrefix("来自")?.trim().orEmpty().ifBlank { "微博" },
                    text = cleanHtml(obj.str("text").orEmpty()),
                    likes = obj.int("like_count") ?: 0,
                    liked = obj.bool("liked") ?: false,
                    totalReplyCount = totalReplyCount,
                    createdAtEpoch = parseCreatedAtEpoch(rawTime),
                    replies = subList
                )
            }
        }
    }

    /** Fetch full sub-comments (楼中楼回复详情) for a specific parent comment */
    suspend fun fetchSubComments(
        cookie: String,
        xsrf: String,
        cid: String,
        parentAuthor: String
    ): Result<List<SubComment>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/comments/hotFlowChild?cid=$cid&max_id=0&max_id_type=0"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取回复详情失败")
            val list = root.arr("data") ?: root.obj("data")?.arr("data").orEmpty()
            list.mapNotNull { el ->
                val sObj = el.asObj() ?: return@mapNotNull null
                parseSubComment(sObj, parentAuthor)
            }
        }
    }

    private fun parseSubComment(sObj: JsonObject, parentAuthor: String): SubComment {
        val sUser = sObj.obj("user")
        val sAuthor = sUser?.str("screen_name") ?: "微博用户"
        val sAvatar = resolveAvatarUrl(sUser)
        val rawText = cleanHtml(sObj.str("text").orEmpty())
        val replyMatch = Regex("^回复@([^:：\\s]+)[:：]\\s*").find(rawText)
        val replyTo = replyMatch?.groupValues?.getOrNull(1)?.ifBlank { parentAuthor } ?: parentAuthor
        val displayText = if (replyMatch != null) rawText.removePrefix(replyMatch.value).trim() else rawText
        val rawTime = sObj.str("created_at").orEmpty()
        return SubComment(
            id = sObj.long("id") ?: System.nanoTime(),
            author = sAuthor,
            avatarUrl = sAvatar.ifBlank { null },
            isAuthor = false,
            replyTo = replyTo,
            time = formatCreatedAt(rawTime),
            ipLocation = sObj.str("source")?.removePrefix("来自")?.trim().orEmpty(),
            text = displayText.ifBlank { rawText },
            likes = sObj.int("like_count") ?: 0,
            liked = sObj.bool("liked") ?: false,
            createdAtEpoch = parseCreatedAtEpoch(rawTime)
        )
    }

    /** Fetch real reposts list for a post */
    suspend fun fetchReposts(
        cookie: String,
        xsrf: String,
        postMid: String
    ): Result<List<PostRepostItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/api/statuses/repostTimeline?id=$postMid&page=1"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取转发列表失败")
            val list = root.obj("data")?.arr("data").orEmpty()
            list.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val user = obj.obj("user")
                val author = user?.str("screen_name") ?: "微博用户"
                val avatarUrl = resolveAvatarUrl(user)
                PostRepostItem(
                    id = obj.long("id") ?: System.nanoTime(),
                    authorUid = user?.str("id") ?: user?.long("id")?.toString().orEmpty(),
                    author = author,
                    avatarChar = author.firstOrNull()?.toString() ?: "微",
                    avatarUrl = avatarUrl.ifBlank { null },
                    verifiedBadge = parseVerifiedBadge(user),
                    vipLevel = user?.int("mbrank") ?: 0,
                    isSvip = (user?.int("mbtype") ?: 0) >= 12,
                    time = formatCreatedAt(obj.str("created_at").orEmpty()),
                    text = cleanHtml(obj.str("text").orEmpty()).ifBlank { "转发微博" }
                )
            }
        }
    }

    /** Fetch real likes (attitudes) list for a post */
    suspend fun fetchLikes(
        cookie: String,
        xsrf: String,
        postMid: String
    ): Result<List<PostLikeItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/api/attitudes/show?id=$postMid&page=1"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取点赞列表失败")
            val list = root.obj("data")?.arr("data").orEmpty()
            list.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val user = obj.obj("user")
                val author = user?.str("screen_name") ?: "微博用户"
                val avatarUrl = resolveAvatarUrl(user)
                PostLikeItem(
                    id = obj.long("id") ?: System.nanoTime(),
                    authorUid = user?.str("id") ?: user?.long("id")?.toString().orEmpty(),
                    author = author,
                    avatarChar = author.firstOrNull()?.toString() ?: "微",
                    avatarUrl = avatarUrl.ifBlank { null },
                    verifiedBadge = parseVerifiedBadge(user),
                    vipLevel = user?.int("mbrank") ?: 0,
                    isSvip = (user?.int("mbtype") ?: 0) >= 12,
                    time = formatCreatedAt(obj.str("created_at").orEmpty())
                )
            }
        }
    }

    /** Upload a photo to Weibo and return pic_id */
    suspend fun uploadPic(
        cookie: String,
        xsrf: String,
        imageBytes: ByteArray,
        fileName: String = "photo.jpg"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("type", "json")
                .addFormDataPart("st", xsrf)
                .addFormDataPart("pic", fileName, imageBytes.toRequestBody("image/jpeg".toMediaType()))
                .build()
            val req = buildRequest("https://m.weibo.cn/api/statuses/uploadPic", cookie, xsrf)
                .post(body)
                .build()
            val resp = executeJson(req) ?: error("图片上传失败")
            val picId = resp.str("pic_id") ?: resp.obj("data")?.str("pic_id")
            if (picId.isNullOrBlank()) error(resp.str("msg") ?: "图片上传未返回 pic_id")
            picId
        }
    }

    data class LongTextResult(
        val text: String,
        val inlineLinks: List<InlineLink>
    )

    /** Fetch full unabridged text + inline links for a long Weibo post */
    suspend fun fetchLongText(cookie: String, xsrf: String, mid: String): Result<LongTextResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (mid.isBlank()) error("缺少微博 ID")
            val url = "https://m.weibo.cn/statuses/extend?id=$mid"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("获取长文失败")
            val longHtml = root.obj("data")?.str("longTextContent")
            if (longHtml.isNullOrBlank()) error("未返回完整正文")
            LongTextResult(
                text = cleanHtml(longHtml),
                inlineLinks = extractInlineLinks(longHtml)
            )
        }
    }

    /** Like or unlike a Weibo status */
    suspend fun toggleLikeStatus(
        cookie: String,
        xsrf: String,
        postMid: String,
        like: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = if (like) "https://m.weibo.cn/api/attitudes/create" else "https://m.weibo.cn/api/attitudes/destroy"
            val form = FormBody.Builder()
                .add("id", postMid)
                .add("attitude", "heart")
                .add("st", xsrf)
                .build()
            val req = buildRequest(endpoint, cookie, xsrf).post(form).build()
            val resp = executeJson(req) ?: error(if (like) "点赞失败" else "取消点赞失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: if (like) "点赞失败" else "取消点赞失败")
            }
        }
    }

    /** Repost a Weibo status with optional commentary */
    suspend fun repostStatus(
        cookie: String,
        xsrf: String,
        postMid: String,
        content: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("id", postMid)
                .add("mid", postMid)
                .add("content", content.ifBlank { "转发微博" })
                .add("st", xsrf)
                .build()
            val req = buildRequest("https://m.weibo.cn/api/statuses/repost", cookie, xsrf).post(form).build()
            val resp = executeJson(req) ?: error("转发请求失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "转发失败，可能需要重新登录")
            }
        }
    }

    /** Bookmark or unbookmark a Weibo status */
    suspend fun toggleFavoriteStatus(
        cookie: String,
        xsrf: String,
        postMid: String,
        favorite: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = if (favorite) "https://m.weibo.cn/api/favorites/create" else "https://m.weibo.cn/api/favorites/destroy"
            val form = FormBody.Builder()
                .add("id", postMid)
                .add("st", xsrf)
                .build()
            val req = buildRequest(endpoint, cookie, xsrf).post(form).build()
            val resp = executeJson(req) ?: error(if (favorite) "收藏失败" else "取消收藏失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: if (favorite) "收藏失败" else "取消收藏失败")
            }
        }
    }

    /** Publish a new Weibo status with optional picIds & visibility */
    suspend fun publishStatus(
        cookie: String,
        xsrf: String,
        content: String,
        picIds: List<String> = emptyList(),
        visible: Int = 0
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val formBuilder = FormBody.Builder()
                .add("content", content)
                .add("st", xsrf)
                .add("visible", visible.toString())
            if (picIds.isNotEmpty()) {
                formBuilder.add("picId", picIds.joinToString(","))
            }
            val req = buildRequest("https://m.weibo.cn/api/statuses/update", cookie, xsrf)
                .post(formBuilder.build())
                .build()
            val resp = executeJson(req) ?: error("发博请求失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "发布失败，可能需要重新验证登录态")
            }
        }
    }

    /** Post a comment on a Weibo status */
    suspend fun createComment(cookie: String, xsrf: String, postMid: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("id", postMid)
                .add("mid", postMid)
                .add("content", content)
                .add("st", xsrf)
                .build()
            val req = buildRequest("https://m.weibo.cn/api/comments/create", cookie, xsrf)
                .post(form)
                .build()
            val resp = executeJson(req) ?: error("评论请求失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "评论发布失败")
            }
        }
    }

    /** Search Weibo posts by keyword */
    suspend fun searchStatuses(cookie: String, keyword: String): Result<List<WeiboPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode("100103type=1&q=$keyword", "UTF-8")
            val url = "https://m.weibo.cn/api/container/getIndex?containerid=$encoded&page_type=searchall"
            val root = executeJson(buildRequest(url, cookie).get().build()) ?: error("搜索失败")
            val cards = root.obj("data")?.arr("cards").orEmpty()
            val results = mutableListOf<WeiboPost>()
            for (c in cards) {
                val cObj = c.asObj() ?: continue
                cObj.obj("mblog")?.let { mblog ->
                    parseStatusToPost(mblog)?.let { results += it }
                }
                cObj.arr("card_group")?.forEach { sub ->
                    sub.asObj()?.obj("mblog")?.let { mblog ->
                        parseStatusToPost(mblog)?.let { results += it }
                    }
                }
            }
            results
        }
    }

    /** Fetch real user's own Weibo posts */
    suspend fun fetchUserStatuses(cookie: String, xsrf: String, uid: String): Result<List<WeiboPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/api/container/getIndex?type=uid&value=$uid&containerid=107603$uid"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build()) ?: error("获取本人微博失败")
            val cards = root.obj("data")?.arr("cards").orEmpty()
            cards.mapNotNull { it.asObj()?.obj("mblog")?.let(::parseStatusToPost) }
        }
    }

    /** Fetch real Following or Followers user list */
    suspend fun fetchFollowUsers(
        cookie: String,
        xsrf: String,
        uid: String,
        isFollowers: Boolean
    ): Result<List<WeiboUserItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val containerId = if (isFollowers) "231051_-_fans_-_$uid" else "231051_-_followers_-_$uid"
            val url = "https://m.weibo.cn/api/container/getIndex?containerid=$containerId"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error(if (isFollowers) "获取粉丝列表失败" else "获取关注列表失败")
            val cards = root.obj("data")?.arr("cards").orEmpty()
            val users = mutableListOf<WeiboUserItem>()
            for (cardEl in cards) {
                val card = cardEl.asObj() ?: continue
                val group = card.arr("card_group") ?: continue
                for (itemEl in group) {
                    val item = itemEl.asObj() ?: continue
                    val u = item.obj("user") ?: continue
                    val id = u.str("id") ?: u.long("id")?.toString() ?: continue
                    val name = u.str("screen_name") ?: "微博用户"
                    val (userLive, userLiveUrl) = parseLiveInfo(u, null, id)
                    users += WeiboUserItem(
                        uid = id,
                        screenName = name,
                        avatarUrl = resolveAvatarUrl(u).ifBlank { null },
                        description = item.str("desc1") ?: u.str("description").orEmpty(),
                        followersText = item.str("desc2") ?: "粉丝 ${u.int("followers_count") ?: 0}",
                        verified = u.bool("verified") ?: false,
                        verifiedBadge = parseVerifiedBadge(u),
                        vipLevel = u.int("mbrank") ?: 0,
                        isSvip = (u.int("mbtype") ?: 0) >= 12,
                        isLive = userLive,
                        liveRoomUrl = userLiveUrl
                    )
                }
            }
            users.distinctBy { it.uid }
        }
    }

    /** Fetch real Inbox notifications (@me, comments, likes) */
    suspend fun fetchInboxNotifications(cookie: String, xsrf: String): Result<List<InboxNotification>> = withContext(Dispatchers.IO) {
        runCatching {
            val list = mutableListOf<InboxNotification>()
            fun parseUserNotif(obj: JsonObject, type: String, defaultChar: String, c1: Color, c2: Color, text: String): InboxNotification {
                val user = obj.obj("user")
                val name = user?.str("screen_name") ?: "微博用户"
                val rawAvatar = resolveAvatarUrl(user)
                val (isLive, _) = parseLiveInfo(user, null, user?.str("id").orEmpty())
                return InboxNotification(
                    id = obj.long("id") ?: System.nanoTime(),
                    type = type,
                    user = name,
                    avatarChar = name.firstOrNull()?.toString() ?: defaultChar,
                    avatarStart = c1,
                    avatarEnd = c2,
                    avatarUrl = fixUrl(rawAvatar).ifBlank { null },
                    verifiedBadge = parseVerifiedBadge(user),
                    vipLevel = user?.int("mbrank") ?: 0,
                    isSvip = (user?.int("mbtype") ?: 0) >= 12,
                    isLive = isLive,
                    text = text,
                    time = formatCreatedAt(obj.str("created_at").orEmpty()),
                    unread = false
                )
            }

            // 1. Comments received
            executeJson(buildRequest("https://m.weibo.cn/message/cmt?page=1", cookie, xsrf).get().build())
                ?.obj("data")?.arr("data")?.forEach { el ->
                    val obj = el.asObj() ?: return@forEach
                    val txt = cleanHtml(obj.str("text").orEmpty()).ifBlank { "评论了你的微博" }
                    list += parseUserNotif(obj, "评论", "评", Color(0xFFEC4899), Color(0xFF8B5CF6), txt)
                }
            // 2. Mentions (@我)
            executeJson(buildRequest("https://m.weibo.cn/message/mentions?page=1", cookie, xsrf).get().build())
                ?.obj("data")?.arr("data")?.forEach { el ->
                    val obj = el.asObj() ?: return@forEach
                    val txt = cleanHtml(obj.str("text").orEmpty()).ifBlank { "在微博中提到了你" }
                    list += parseUserNotif(obj, "@我", "@", Color(0xFF0EA5E9), Color(0xFF22D3EE), txt)
                }
            // 3. Likes (赞)
            executeJson(buildRequest("https://m.weibo.cn/message/attitude?page=1", cookie, xsrf).get().build())
                ?.obj("data")?.arr("data")?.forEach { el ->
                    val obj = el.asObj() ?: return@forEach
                    val statusText = cleanHtml(obj.obj("status")?.str("text").orEmpty()).take(28)
                    val txt = if (statusText.isNotBlank()) "赞了你的微博「$statusText」" else "赞了你的微博"
                    list += parseUserNotif(obj, "赞", "赞", Color(0xFFF43F5E), Color(0xFFFB923C), txt)
                }
            list
        }
    }

    /** Fetch real Direct Message conversation list */
    suspend fun fetchDirectMessageThreads(cookie: String, xsrf: String): Result<List<ChatThread>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = executeJson(buildRequest("https://m.weibo.cn/message/msglist?page=1", cookie, xsrf).get().build())
                ?: return@runCatching emptyList()
            val arr = root.obj("data")?.arr("data") ?: root.arr("data") ?: return@runCatching emptyList()
            arr.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val user = obj.obj("user") ?: obj.obj("target_user") ?: obj.obj("sender") ?: return@mapNotNull null
                val uid = user.str("id") ?: user.long("id")?.toString() ?: return@mapNotNull null
                val name = user.str("screen_name") ?: "微博用户"
                val rawAvatar = resolveAvatarUrl(user).ifBlank { fixUrl(user.str("profile_img").orEmpty()) }
                val (isLive, _) = parseLiveInfo(user, null, uid)
                val preview = cleanHtml(obj.str("text").orEmpty()).ifBlank { "[消息]" }
                val time = formatCreatedAt(obj.str("created_at").orEmpty())
                ChatThread(
                    id = uid,
                    uid = uid,
                    user = name,
                    status = "微博私信",
                    avatarChar = name.firstOrNull()?.toString() ?: "信",
                    avatarStart = Color(0xFF4F46E5),
                    avatarEnd = Color(0xFF06B6D4),
                    avatarUrl = fixUrl(rawAvatar).ifBlank { null },
                    verifiedBadge = parseVerifiedBadge(user),
                    vipLevel = user.int("mbrank") ?: 0,
                    isSvip = (user.int("mbtype") ?: 0) >= 12,
                    isLive = isLive,
                    unread = obj.int("unread_count") ?: 0,
                    lastTime = time,
                    messages = listOf(
                        ChatMessage(
                            id = obj.long("id") ?: System.nanoTime(),
                            fromMe = false,
                            text = preview,
                            time = time
                        )
                    )
                )
            }
        }
    }

    /** Fetch full user profile detail by UID */
    suspend fun fetchUserDetail(cookie: String, xsrf: String, uid: String): Result<WeiboUserDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/api/container/getIndex?type=uid&value=$uid"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build()) ?: error("获取用户主页失败")
            val u = root.obj("data")?.obj("userInfo") ?: error("用户信息不存在")
            val genderCode = u.str("gender").orEmpty()
            val genderStr = when (genderCode) {
                "m" -> "男"
                "f" -> "女"
                else -> "保密"
            }
            val resolvedUid = u.str("id") ?: u.long("id")?.toString() ?: uid
            val (isLive, liveUrl) = parseLiveInfo(u, null, resolvedUid)
            WeiboUserDetail(
                uid = resolvedUid,
                screenName = u.str("screen_name") ?: "微博用户",
                avatarUrl = fixUrl(u.str("avatar_hd") ?: u.str("profile_image_url").orEmpty()).ifBlank { null },
                coverUrl = fixUrl(u.str("cover_image_phone") ?: u.str("cover_image").orEmpty()).ifBlank { null },
                description = u.str("description").orEmpty(),
                verifiedReason = u.str("verified_reason").orEmpty(),
                verifiedBadge = parseVerifiedBadge(u),
                vipLevel = u.int("mbrank") ?: 0,
                isSvip = (u.int("mbtype") ?: 0) >= 12,
                following = u.bool("following") ?: false,
                followCount = u.int("follow_count") ?: 0,
                followersCount = u.int("followers_count") ?: 0,
                statusesCount = u.int("statuses_count") ?: 0,
                gender = genderStr,
                location = u.str("location").orEmpty().ifBlank { "未知" },
                isLive = isLive,
                liveRoomUrl = liveUrl
            )
        }
    }

    /** Follow a Weibo user */
    suspend fun followUser(cookie: String, xsrf: String, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (uid.isBlank()) error("缺少博主 UID")
            val form = FormBody.Builder()
                .add("uid", uid)
                .add("st", xsrf)
                .build()
            val req = buildRequest("https://m.weibo.cn/api/friendships/create", cookie, xsrf)
                .post(form)
                .build()
            val resp = executeJson(req) ?: error("关注请求失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "关注失败")
            }
        }
    }

    /** Unfollow a Weibo user */
    suspend fun unfollowUser(cookie: String, xsrf: String, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (uid.isBlank()) error("缺少博主 UID")
            val form = FormBody.Builder()
                .add("uid", uid)
                .add("st", xsrf)
                .build()
            val req = buildRequest("https://m.weibo.cn/api/friendships/destory", cookie, xsrf)
                .post(form)
                .build()
            val resp = executeJson(req) ?: error("取消关注请求失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "取消关注失败")
            }
        }
    }

    /** Fetch real messages inside a DM conversation */
    suspend fun fetchChatMessages(cookie: String, xsrf: String, peerUid: String, myUid: String): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = executeJson(buildRequest("https://m.weibo.cn/message/msg?uid=$peerUid&page=1", cookie, xsrf).get().build())
                ?: error("获取私信记录失败")
            val arr = root.obj("data")?.arr("msgs") ?: root.obj("data")?.arr("data") ?: emptyList()
            arr.mapNotNull { el ->
                val obj = el.asObj() ?: return@mapNotNull null
                val senderId = obj.str("sender_id") ?: obj.long("sender_id")?.toString().orEmpty()
                ChatMessage(
                    id = obj.long("id") ?: System.nanoTime(),
                    fromMe = senderId == myUid,
                    text = cleanHtml(obj.str("text").orEmpty()),
                    time = formatCreatedAt(obj.str("created_at").orEmpty()),
                    read = true
                )
            }.reversed()
        }
    }

    /** Send a real DM message */
    suspend fun sendDirectMessage(cookie: String, xsrf: String, peerUid: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("uid", peerUid)
                .add("content", content)
                .add("st", xsrf)
                .build()
            val req = buildRequest("https://m.weibo.cn/message/send", cookie, xsrf)
                .post(form)
                .build()
            val resp = executeJson(req) ?: error("发送私信失败")
            if ((resp.int("ok") ?: 0) != 1) {
                error(resp.str("msg") ?: "私信发送失败，可能受对方隐私限制")
            }
        }
    }

    private fun parseStatusToPost(mblog: JsonObject): WeiboPost? {
        val mid = mblog.str("id") ?: mblog.str("mid") ?: return null
        val user = mblog.obj("user")
        val authorUid = user?.str("id") ?: user?.long("id")?.toString().orEmpty()
        val author = user?.str("screen_name") ?: "微博用户"
        val avatarUrl = resolveAvatarUrl(user)
        val verified = user?.bool("verified") ?: false
        val verifiedBadge = parseVerifiedBadge(user)
        val vipLevel = user?.int("mbrank") ?: 0
        val isSvip = (user?.int("mbtype") ?: 0) >= 12
        val rawHtml = mblog.str("text") ?: mblog.str("raw_text").orEmpty()
        val inlineLinks = extractInlineLinks(rawHtml)
        val rawCleanText = cleanHtml(rawHtml)
        val isLongText = (mblog.bool("isLongText") == true) || rawCleanText.endsWith("全文")
        val text = if (isLongText) stripTrailingFullTextTag(rawCleanText) else rawCleanText
        val source = cleanHtml(mblog.str("source").orEmpty()).ifBlank { "微博客户端" }
        val created = formatCreatedAt(mblog.str("created_at").orEmpty())

        // Pictures
        val pics = parseMediaArts(mblog)

        // Video or Article from page_info
        val pageInfo = mblog.obj("page_info")
        val videoMeta = parseVideoMeta(pageInfo)
        val articleCard = parseArticleCard(pageInfo)

        // Retweeted quote (full text + images + video)
        val retweet = mblog.obj("retweeted_status")
        val quote = retweet?.let { rt ->
            val rtUser = rt.obj("user")
            val rtAuthor = rtUser?.str("screen_name") ?: "原博主"
            val rtAvatarUrl = resolveAvatarUrl(rtUser).ifBlank { null }
            val rtUid = rtUser?.str("id") ?: rtUser?.long("id")?.toString().orEmpty()
            val rtMid = rt.str("id") ?: rt.str("mid").orEmpty()
            val rtRawHtml = rt.str("text") ?: rt.str("raw_text").orEmpty()
            val rtLinks = extractInlineLinks(rtRawHtml)
            val rtRawText = cleanHtml(rtRawHtml)
            val rtIsLong = (rt.bool("isLongText") == true) || rtRawText.endsWith("全文")
            val rtRawCreated = rt.str("created_at").orEmpty()
            QuotePost(
                rawMid = rtMid,
                authorUid = rtUid,
                author = "@$rtAuthor",
                avatarUrl = rtAvatarUrl,
                time = formatCreatedAt(rtRawCreated),
                createdAtEpoch = parseCreatedAtEpoch(rtRawCreated),
                text = if (rtIsLong) stripTrailingFullTextTag(rtRawText) else rtRawText,
                inlineLinks = rtLinks,
                isLongText = rtIsLong,
                mediaArts = parseMediaArts(rt),
                videoMeta = parseVideoMeta(rt.obj("page_info"))
            )
        }

        val (isLive, liveRoomUrl) = parseLiveInfo(user, pageInfo, authorUid)

        return WeiboPost(
            id = mid.toLongOrNull() ?: mid.hashCode().toLong(),
            rawMid = mid,
            authorUid = authorUid,
            author = author,
            avatarChar = author.firstOrNull()?.toString() ?: "微",
            avatarStart = Color(0xFF4F46E5),
            avatarEnd = Color(0xFF06B6D4),
            avatarUrl = avatarUrl.ifBlank { null },
            verified = verified,
            verifiedBadge = verifiedBadge,
            vipLevel = vipLevel,
            isSvip = isSvip,
            isLive = isLive,
            liveRoomUrl = liveRoomUrl,
            time = created,
            createdAtEpoch = parseCreatedAtEpoch(mblog.str("created_at").orEmpty()),
            source = source,
            text = text,
            inlineLinks = inlineLinks,
            isLongText = isLongText,
            mediaArts = pics,
            videoMeta = videoMeta,
            articleCard = articleCard,
            quote = quote,
            likes = mblog.int("attitudes_count") ?: 0,
            reposts = mblog.int("reposts_count") ?: 0,
            commentsCount = mblog.int("comments_count") ?: 0,
            liked = mblog.bool("favorited") ?: false
        )
    }

    private fun parseMediaArts(mblog: JsonObject): List<MediaArt> {
        return mblog.arr("pics").orEmpty().mapIndexedNotNull { idx, pEl ->
            val pObj = pEl.asObj() ?: return@mapIndexedNotNull null
            val smallUrl = fixUrl(pObj.str("url").orEmpty())
            val largeObj = pObj.obj("large")
            val largeUrl = fixUrl(largeObj?.str("url") ?: smallUrl)
            if (smallUrl.isBlank()) return@mapIndexedNotNull null
            val geo = largeObj?.obj("geo") ?: pObj.obj("geo")
            val w = geo?.int("width") ?: 0
            val h = geo?.int("height") ?: 0
            val badge = when {
                largeUrl.endsWith(".gif", ignoreCase = true) -> "GIF"
                h > 0 && w > 0 && h > w * 2.2 -> "长图"
                else -> ""
            }
            MediaArt(
                title = "图片 ${idx + 1}",
                exif = if (w > 0 && h > 0) "${w} × ${h} · 原图" else "高清原图",
                badge = badge,
                width = w,
                height = h,
                imageUrl = smallUrl,
                largeImageUrl = largeUrl
            )
        }
    }

    /** Refresh a post's video stream URL when cached link expired or missing */
    suspend fun fetchFreshVideoMeta(
        cookie: String,
        xsrf: String,
        rawMid: String
    ): Result<VideoMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://m.weibo.cn/statuses/show?id=$rawMid"
            val root = executeJson(buildRequest(url, cookie, xsrf).get().build())
                ?: error("无法刷新视频地址")
            val data = root.obj("data") ?: error("视频数据为空")
            val meta = parseVideoMeta(data.obj("page_info"))
                ?: parseVideoMeta(data.obj("retweeted_status")?.obj("page_info"))
                ?: error("未找到可用视频流")
            meta
        }
    }

    private fun parseVideoMeta(pageInfo: JsonObject?): VideoMeta? {
        if (pageInfo == null) return null
        val pageType = pageInfo.str("type").orEmpty()
        if (pageType != "video" && pageInfo.obj("media_info") == null && pageInfo.obj("urls") == null) return null
        val mediaInfo = pageInfo.obj("media_info")
        val urls = pageInfo.obj("urls")

        // Collect all distinct quality tiers ordered from highest to lowest
        val labeledCandidates = listOf(
            "1080P" to listOf(urls?.str("mp4_1080p_mp4"), mediaInfo?.str("mp4_1080p_mp4"), mediaInfo?.str("mp4_1080p_url")),
            "720P" to listOf(urls?.str("mp4_720p_mp4"), mediaInfo?.str("mp4_720p_mp4"), mediaInfo?.str("mp4_720p_url")),
            "高清" to listOf(urls?.str("mp4_hd_mp4"), mediaInfo?.str("mp4_hd_url"), mediaInfo?.str("stream_url_hd")),
            "标清" to listOf(urls?.str("mp4_ld_mp4"), mediaInfo?.str("mp4_sd_url"), mediaInfo?.str("stream_url"))
        )
        val seenUrls = HashSet<String>()
        val qualityOptions = mutableListOf<VideoQualityOption>()
        for ((label, rawList) in labeledCandidates) {
            val resolved = rawList
                .filterNotNull()
                .map { fixUrl(it) }
                .firstOrNull { it.startsWith("http") && seenUrls.add(it) }
            if (resolved != null) {
                qualityOptions += VideoQualityOption(label = label, url = resolved)
            }
        }
        val streamUrl = qualityOptions.firstOrNull()?.url.orEmpty()
        val pageUrl = fixUrl(
            pageInfo.str("page_url")
                ?: mediaInfo?.str("h5_url")
                ?: ""
        )
        if (streamUrl.isBlank() && pageUrl.isBlank() && pageType != "video") return null
        val coverUrl = fixUrl(pageInfo.obj("page_pic")?.str("url").orEmpty())
        val durationSec = mediaInfo?.int("duration") ?: 0
        val durationStr = if (durationSec > 0) "%02d:%02d".format(durationSec / 60, durationSec % 60) else "视频"
        return VideoMeta(
            title = pageInfo.str("title") ?: pageInfo.str("content1") ?: "微博视频",
            duration = durationStr,
            views = pageInfo.str("content2").orEmpty().ifBlank { "高清播放" },
            coverUrl = coverUrl.ifBlank { null },
            streamUrl = streamUrl.ifBlank { null },
            pageUrl = pageUrl.ifBlank { null },
            qualityUrls = qualityOptions
        )
    }

    private fun parseArticleCard(pageInfo: JsonObject?): ArticleCard? {
        if (pageInfo == null) return null
        if (pageInfo.str("type").orEmpty() != "article") return null
        return ArticleCard(
            tag = "头条文章",
            title = pageInfo.str("page_title") ?: pageInfo.str("title") ?: "查看全文",
            summary = pageInfo.str("content1").orEmpty(),
            url = pageInfo.str("page_url")
        )
    }

    private fun parseLiveInfo(user: JsonObject?, pageInfo: JsonObject?, uid: String): Pair<Boolean, String?> {
        val userLiveStatus = (user?.int("live_status") ?: 0) == 1
        val userIsLive = user?.bool("is_live") == true
        val pageType = pageInfo?.str("type").orEmpty()
        val pageIsLive = pageType.equals("live", ignoreCase = true) || pageType.equals("wblive", ignoreCase = true)
        val live = userLiveStatus || userIsLive || pageIsLive
        if (!live) return false to null

        val rawUrl = user?.str("live_url")
            ?: pageInfo?.str("page_url")
            ?: pageInfo?.obj("media_info")?.str("live_url")
            ?: if (uid.isNotBlank()) "https://m.weibo.cn/u/$uid" else "https://m.weibo.cn/"
        return true to fixUrl(rawUrl)
    }

    private fun parseVerifiedBadge(user: JsonObject?): VerifiedBadgeType {
        if (user == null) return VerifiedBadgeType.NONE
        val verified = user.bool("verified") ?: false
        if (!verified) return VerifiedBadgeType.NONE
        val vType = user.int("verified_type") ?: -1
        val vExt = user.int("verified_type_ext") ?: 0
        return when {
            vType in 1..7 -> VerifiedBadgeType.BLUE_V
            vType == 0 && vExt == 1 -> VerifiedBadgeType.RED_V
            vType == 0 -> VerifiedBadgeType.YELLOW_V
            else -> VerifiedBadgeType.YELLOW_V
        }
    }

    private fun stripTrailingFullTextTag(text: String): String {
        return text
            .replace(Regex("(\\.\\.\\.|…)?\\s*全文\\s*$"), "…")
            .trimEnd()
    }

    private fun extractInlineLinks(html: String): List<InlineLink> {
        if (html.isBlank()) return emptyList()
        val anchorRegex = Regex("<a[^>]*href=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val results = mutableListOf<InlineLink>()
        for (match in anchorRegex.findAll(html)) {
            val rawHref = match.groupValues[1].trim()
            val innerHtml = match.groupValues[2]
            val label = stripImagesAndTags(innerHtml).trim()
            if (label.isBlank() || label == "全文" || label.startsWith("#") || label.startsWith("@")) continue
            val resolvedUrl = resolveWeiboRedirectUrl(rawHref)
            if (resolvedUrl.startsWith("http://") || resolvedUrl.startsWith("https://")) {
                results += InlineLink(label = label, url = resolvedUrl)
            }
        }
        return results.distinctBy { it.label + "|" + it.url }
    }

    private fun resolveWeiboRedirectUrl(rawHref: String): String {
        val unescaped = rawHref.replace("&amp;", "&")
        val fixed = fixUrl(unescaped)
        if (fixed.contains("sinaurl?") && fixed.contains("u=")) {
            val encoded = fixed.substringAfter("u=").substringBefore("&")
            val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrNull()
            if (!decoded.isNullOrBlank() && (decoded.startsWith("http://") || decoded.startsWith("https://"))) {
                return decoded
            }
        }
        return fixed
    }

    private fun stripImagesAndTags(raw: String): String {
        val noImg = raw.replace(Regex("<img[^>]*>", RegexOption.IGNORE_CASE), "")
        return Html.fromHtml(noImg, Html.FROM_HTML_MODE_LEGACY).toString().replace("\uFFFC", "")
    }

    private fun cleanHtml(raw: String): String {
        if (raw.isBlank()) return ""
        // 1. Preserve emoji alt text from <img alt="[微笑]" ...> before stripping all other <img> icons
        val withEmojiAlt = raw.replace(
            Regex("<img[^>]*alt=[\"'](\\[[^\\]]+\\])[\"'][^>]*>", RegexOption.IGNORE_CASE)
        ) { it.groupValues[1] }
        // 2. Remove remaining <img> tags (such as url-icon) so Html.fromHtml never emits U+FFFC [OBJ]
        val noImgs = withEmojiAlt
            .replace(Regex("<img[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace("<br />", "\n")
            .replace("<br/>", "\n")
            .replace("<br>", "\n")
        val plain = Html.fromHtml(noImgs, Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace("\uFFFC", "")
            .trim()
        return replaceWeiboEmojis(plain)
    }

    private fun replaceWeiboEmojis(text: String): String {
        if (!text.contains("[")) return text
        return Regex("\\[[^\\]\\s]{1,12}\\]").replace(text) { match ->
            WEIBO_EMOJI_MAP[match.value] ?: match.value
        }
    }

    companion object {
        private val WEIBO_EMOJI_MAP = mapOf(
            "[微笑]" to "🙂", "[嘻嘻]" to "😁", "[哈哈]" to "😄", "[可爱]" to "😊",
            "[可怜]" to "🥺", "[挖鼻]" to "😏", "[吃惊]" to "😲", "[害羞]" to "😳",
            "[挤眼]" to "😉", "[闭嘴]" to "🤐", "[鄙视]" to "😒", "[爱你]" to "🥰",
            "[泪]" to "😭", "[偷笑]" to "🤭", "[亲亲]" to "😘", "[生病]" to "🤒",
            "[太开心]" to "😆", "[白眼]" to "🙄", "[右哼哼]" to "😤", "[左哼哼]" to "😤",
            "[嘘]" to "🤫", "[衰]" to "😣", "[委屈]" to "😢", "[吐]" to "🤮",
            "[哈欠]" to "🥱", "[抱抱]" to "🤗", "[怒]" to "😠", "[疑问]" to "❓",
            "[馋嘴]" to "😋", "[拜拜]" to "👋", "[思考]" to "🤔", "[汗]" to "😅",
            "[困]" to "😪", "[睡]" to "😴", "[钱]" to "💰", "[失望]" to "😞",
            "[酷]" to "😎", "[色]" to "😍", "[哼]" to "😠", "[鼓掌]" to "👏",
            "[晕]" to "😵", "[悲伤]" to "😔", "[抓狂]" to "😫", "[黑线]" to "😑",
            "[阴险]" to "😈", "[怒骂]" to "🤬", "[互粉]" to "🤝", "[心]" to "❤️",
            "[伤心]" to "💔", "[猪头]" to "🐷", "[熊猫]" to "🐼", "[兔子]" to "🐰",
            "[ok]" to "👌", "[OK]" to "👌", "[耶]" to "✌️", "[good]" to "👍",
            "[赞]" to "👍", "[来]" to "🤙", "[弱]" to "👎", "[NO]" to "🙅",
            "[草泥马]" to "🦙", "[神马]" to "🐴", "[囧]" to "😖", "[浮云]" to "☁️",
            "[给力]" to "🔥", "[围观]" to "👀", "[威武]" to "💪", "[话筒]" to "🎤",
            "[蜡烛]" to "🕯️", "[蛋糕]" to "🎂", "[doge]" to "🐶", "[喵喵]" to "🐱",
            "[二哈]" to "🐺", "[笑cry]" to "😂", "[允悲]" to "🥹", "[摊手]" to "🤷",
            "[跪了]" to "🙇", "[吃瓜]" to "🍉", "[并不简单]" to "😏", "[费解]" to "😕",
            "[憧憬]" to "🤩", "[舔屏]" to "🤤", "[坏笑]" to "😏", "[打call]" to "📣",
            "[裂开]" to "💔", "[苦涩]" to "🥲", "[破涕为笑]" to "🥲", "[哇]" to "🤩",
            "[送花花]" to "💐", "[鲜花]" to "🌹", "[玫瑰]" to "🌹", "[加油]" to "💪",
            "[握手]" to "🤝", "[作揖]" to "🙏", "[拳头]" to "✊", "[比耶]" to "✌️",
            "[太阳]" to "☀️", "[月亮]" to "🌙", "[星星]" to "⭐", "[闪电]" to "⚡",
            "[礼物]" to "🎁", "[红包]" to "🧧", "[烟花]" to "🎆", "[庆祝]" to "🎉",
            "[干杯]" to "🍻", "[咖啡]" to "☕", "[音乐]" to "🎵", "[单身狗]" to "🐕"
        )
    }

    /**
     * 优先使用微博官方裁剪后的 profile_image_url（保留 crop.x.y.w.h 裁剪区域，解决非标准头像居中偏位问题），
     * 并将 50px 小图提升为 180px 清晰度；若无则回退 avatar_large / avatar_hd。
     */
    private fun resolveAvatarUrl(user: JsonObject?): String {
        if (user == null) return ""
        val cropped = fixUrl(user.str("profile_image_url").orEmpty())
        if (cropped.isNotBlank()) {
            return cropped.replace(Regex("(\\.\\d+\\.\\d+\\.\\d+\\.\\d+)\\.50/"), "$1.180/")
        }
        val large = fixUrl(user.str("avatar_large").orEmpty())
        if (large.isNotBlank()) return large
        return fixUrl(user.str("avatar_hd").orEmpty())
    }

    private fun fixUrl(raw: String): String {
        // Only split multiple URLs (separated by ',' or ';' before another http(s):// or //),
        // NEVER split commas inside query params such as Weibo video CDN's "KID=unistore,video".
        val url = raw.split(Regex("[;,]\\s*(?=https?://|//)")).firstOrNull()?.trim().orEmpty()
        return when {
            url.startsWith("//") -> "https:$url"
            url.startsWith("http://") -> url.replaceFirst("http://", "https://")
            else -> url
        }
    }

    private fun parseCreatedAtZoned(raw: String): ZonedDateTime? {
        if (raw.isBlank()) return null
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        // 1. Standard Weibo RFC date: "Mon Dec 07 14:20:00 +0800 2026"
        runCatching {
            val fmt = DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss Z yyyy", Locale.ENGLISH)
            return ZonedDateTime.parse(raw.trim(), fmt).withZoneSameInstant(zone)
        }
        // 2. Relative Chinese strings returned by mobile API
        val trimmed = raw.trim()
        if (trimmed == "刚刚") return now
        Regex("^(\\d+)秒前$").find(trimmed)?.let {
            return now.minusSeconds(it.groupValues[1].toLong())
        }
        Regex("^(\\d+)分钟前$").find(trimmed)?.let {
            return now.minusMinutes(it.groupValues[1].toLong())
        }
        Regex("^(\\d+)小时前$").find(trimmed)?.let {
            return now.minusHours(it.groupValues[1].toLong())
        }
        Regex("^昨天\\s*(\\d{1,2}):(\\d{2})$").find(trimmed)?.let {
            val h = it.groupValues[1].toInt().coerceIn(0, 23)
            val m = it.groupValues[2].toInt().coerceIn(0, 59)
            return now.minusDays(1).withHour(h).withMinute(m).withSecond(0)
        }
        return null
    }

    private fun parseCreatedAtEpoch(raw: String): Long {
        return parseCreatedAtZoned(raw)?.toInstant()?.toEpochMilli() ?: 0L
    }

    /**
     * 逐级时间格式化：
     * - < 1 分钟：刚刚
     * - 1~59 分钟：X分钟前
     * - 当天 >= 60 分钟：今天 HH:mm
     * - 同年非今天：MM-dd
     * - 跨年：yyyy-MM-dd
     */
    private fun formatCreatedAt(raw: String): String {
        if (raw.isBlank()) return "刚刚"
        val zoned = parseCreatedAtZoned(raw)
        if (zoned != null) {
            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            val diffMin = Duration.between(zoned, now).toMinutes()
            return when {
                diffMin < 1L -> "刚刚"
                diffMin < 60L -> "${diffMin}分钟前"
                zoned.toLocalDate() == now.toLocalDate() ->
                    "今天 " + zoned.format(DateTimeFormatter.ofPattern("HH:mm"))
                zoned.year == now.year ->
                    zoned.format(DateTimeFormatter.ofPattern("MM-dd"))
                else ->
                    zoned.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            }
        }
        val trimmed = raw.trim()
        if (trimmed.length <= 16 && !trimmed.contains("+0800")) return trimmed
        val parts = trimmed.split(" ")
        return if (parts.size >= 4) "${parts[1]} ${parts[2]} ${parts[3].take(5)}" else trimmed
    }

    private fun formatHeat(raw: String): String {
        val num = raw.filter { it.isDigit() }.toLongOrNull() ?: return raw.ifBlank { "热议" }
        return if (num >= 10000) String.format("%.1f 万", num / 10000.0) else num.toString()
    }

    private fun extractCookieValue(cookie: String, key: String): String? {
        return cookie.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$key=") }
            ?.substringAfter("=")
    }

    // Safe JSON helpers
    private fun JsonElement.asObj(): JsonObject? = this as? JsonObject
    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
