package com.example.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.TlsVersion
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

internal object SparkBoxClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val deviceId: String = SparkBoxSigning.randomDeviceId()

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    // Dedicated client for media CDNs (Alibaba Tengine): HTTP/1.1 + TLS 1.2 avoids OkHttp H2/TLS 1.3 handshake quirks
    val mediaHttp: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectionSpecs(
            listOf(
                ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                    .tlsVersions(TlsVersion.TLS_1_2)
                    .build(),
                ConnectionSpec.COMPATIBLE_TLS
            )
        )
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val guestMutex = Mutex()
    private var guestToken: String? = null
    private var guestTokenAtMs: Long = 0L

    private val h5Mutex = Mutex()
    private var h5GuestToken: String? = null

    @Volatile
    var blockAdult: Boolean = true

    @Volatile
    private var playV1Deprecated: Boolean = false

    private fun h5Host(): String = runCatching {
        URI(SparkBoxConfig.H5_BASE).host ?: "movie-box.co"
    }.getOrDefault("movie-box.co")

    private fun tokenFromXUser(headers: Headers): String? {
        val raw = headers["x-user"] ?: return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        return json.optString("token").takeIf { it.isNotBlank() && it != "null" }
    }

    private fun mobileHeaders(
        method: String,
        url: String,
        body: String?,
        v4: Boolean,
        token: String?,
        emptySig: Boolean = false
    ): Headers {
        val ct = if (body != null) "application/json; charset=utf-8" else "application/json"
        val ts = SparkBoxSigning.nowMs()
        val sig = if (emptySig) {
            SparkBoxSigning.signature(method, "", "", url, body, ts)
        } else {
            SparkBoxSigning.signature(method, "application/json", ct, url, body, ts)
        }
        return Headers.Builder()
            .add("user-agent", if (v4) SparkBoxConfig.UA_V4 else SparkBoxConfig.UA_V3)
            .add("accept", "application/json")
            .add("content-type", ct)
            .add("x-client-token", SparkBoxSigning.clientToken(ts))
            .add("x-tr-signature", sig)
            .add("x-client-info", SparkBoxSigning.clientInfo(v4, deviceId))
            .add("x-client-status", "0")
            .apply {
                if (!token.isNullOrBlank()) {
                    add("authorization", "Bearer $token")
                }
            }
            .build()
    }

    private fun h5Headers(token: String?, includeJsonCt: Boolean): Headers = Headers.Builder()
        .add("origin", SparkBoxConfig.H5_BASE)
        .add("referer", SparkBoxConfig.H5_REFERER)
        .add("accept", "application/json")
        .apply {
            if (includeJsonCt) add("content-type", "application/json")
        }
        .add("user-agent", SparkBoxConfig.UA_DESKTOP)
        .add("x-client-info", """{"timezone":"${SparkBoxConfig.TIMEZONE}"}""")
        .apply {
            if (!token.isNullOrBlank()) add("authorization", "Bearer $token")
        }
        .build()

    private suspend fun getGuestToken(): String? = withContext(Dispatchers.IO) {
        guestMutex.withLock {
            val now = SparkBoxSigning.nowMs()
            val cached = guestToken
            if (!cached.isNullOrBlank() && now - guestTokenAtMs < SparkBoxConfig.GUEST_TOKEN_TTL_MS) {
                return@withLock cached
            }
            val url = SparkBoxConfig.TOKEN_URL
            val req = Request.Builder()
                .url(url)
                .headers(mobileHeaders("GET", url, null, v4 = false, token = null))
                .get()
                .build()
            runCatching {
                http.newCall(req).execute().use { resp ->
                    val token = tokenFromXUser(resp.headers)
                    if (!token.isNullOrBlank()) {
                        guestToken = token
                        guestTokenAtMs = now
                    }
                    token
                }
            }.getOrNull()
        }
    }

    private suspend fun getH5Token(force: Boolean = false): String? = withContext(Dispatchers.IO) {
        h5Mutex.withLock {
            if (!force && !h5GuestToken.isNullOrBlank()) return@withLock h5GuestToken
            val url = "${SparkBoxConfig.H5_BASE}/wefeed-h5api-bff/home?host=${h5Host()}"
            val req = Request.Builder()
                .url(url)
                .headers(h5Headers(null, includeJsonCt = false))
                .get()
                .build()
            runCatching {
                http.newCall(req).execute().use { resp ->
                    val token = tokenFromXUser(resp.headers)
                    if (!token.isNullOrBlank()) {
                        h5GuestToken = token
                    }
                    token
                }
            }.getOrNull()
        }
    }

    private suspend fun h5Call(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val url = "${SparkBoxConfig.H5_BASE}$path"
            suspend fun execute(token: String?): Pair<Int, String> {
                val headers = h5Headers(token, includeJsonCt = true)
                val reqBuilder = Request.Builder().url(url).headers(headers)
                if (method == "POST") {
                    val payload = (body ?: JSONObject()).toString().toRequestBody(jsonMediaType)
                    reqBuilder.post(payload)
                } else {
                    reqBuilder.get()
                }
                return http.newCall(reqBuilder.build()).execute().use { resp ->
                    resp.code to (resp.body?.string().orEmpty())
                }
            }

            val initialToken = h5GuestToken ?: getH5Token(force = false)
            var (code, text) = execute(initialToken)
            if (code == 400 || code == 401 || code == 441) {
                h5Mutex.withLock { h5GuestToken = null }
                val fresh = getH5Token(force = true)
                val retry = execute(fresh)
                code = retry.first
                text = retry.second
            }
            if (code !in 200..299) {
                throw IllegalStateException("MovieBox H5 HTTP $code: ${text.take(140)}")
            }
            JSONObject(text)
        }

    private fun tryJson(text: String): JSONObject? =
        runCatching { JSONObject(text) }.getOrNull()

    private fun firstInt(raw: String): Int {
        val match = Regex("""\d+""").find(raw) ?: return 0
        return match.value.toIntOrNull() ?: 0
    }

    private fun readLanguage(obj: JSONObject): String {
        val raw = listOf("language", "languages", "audioLanguage", "audio_language", "lang")
            .firstNotNullOfOrNull { key ->
                if (obj.has(key) && !obj.isNull(key)) obj.opt(key) else null
            } ?: return ""
        return when (raw) {
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    val v = raw.optString(i).trim()
                    if (v.isNotBlank() && v != "null") add(v)
                }
            }.distinct().joinToString(", ")
            is JSONObject -> raw.optString("name", raw.optString("label")).trim()
            else -> raw.toString().trim().takeUnless { it == "null" }.orEmpty()
        }
    }

    private fun parseSubject(
        obj: JSONObject,
        backdropHint: String = "",
        sourceSection: String = ""
    ): FlixoraMediaItem? {
        val id = obj.optString("subjectId").trim()
        val title = obj.optString("title").trim()
        if (id.isEmpty() || title.isEmpty()) return null
        val subjectType = obj.optInt("subjectType", 1)
        val cover = obj.optJSONObject("cover")?.optString("url").orEmpty()
            .ifBlank { obj.optString("coverUrl") }
        val stills = obj.optJSONObject("stills")?.optString("url").orEmpty()
            .ifBlank { obj.optString("stillsUrl") }
        val duration = obj.optInt("duration", 0)
        val release = obj.optString("releaseDate")
            .ifBlank { obj.optString("premiereDate") }
            .ifBlank { obj.optString("releaseDateText") }
            .takeUnless { it == "null" }.orEmpty()
        val item = FlixoraMediaItem(
            id = id,
            title = title,
            isSeries = subjectType == 2,
            detailPath = obj.optString("detailPath").takeUnless { it == "null" }.orEmpty(),
            cover = cover.takeUnless { it == "null" }.orEmpty(),
            backdrop = stills.ifBlank { backdropHint }.takeUnless { it == "null" }.orEmpty(),
            rating = obj.optString("imdbRatingValue").takeUnless { it == "null" }.orEmpty(),
            year = release.take(4),
            genre = obj.optString("genre").takeUnless { it == "null" }.orEmpty(),
            country = obj.optString("countryName").takeUnless { it == "null" }.orEmpty(),
            description = obj.optString("description").takeUnless { it == "null" }.orEmpty(),
            durationMin = if (duration > 0) (duration + 59) / 60 else 0,
            subjectType = subjectType,
            language = readLanguage(obj),
            sourceSection = sourceSection,
            releaseDate = release
        )
        return if (blockAdult && SparkBoxContentFilter.isAdult(item)) null else item
    }

    private fun deepStr(obj: JSONObject, key: String, depth: Int = 3): String? {
        val direct = obj.optString(key)
        if (direct.isNotBlank() && direct != "null") return direct
        if (depth <= 0) return null
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val child = obj.optJSONObject(k) ?: continue
            val found = deepStr(child, key, depth - 1)
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private fun parseDetailUrl(detailUrl: String): Pair<String, String> {
        if (detailUrl.isBlank()) return SparkBoxConfig.H5_BASE to ""
        val origin = runCatching {
            val uri = URI(detailUrl)
            if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                "${uri.scheme}://${uri.host}"
            } else {
                SparkBoxConfig.H5_BASE
            }
        }.getOrDefault(SparkBoxConfig.H5_BASE)
        var path = detailUrl.substringBefore('?').trimEnd('/')
        if (path.contains('/')) path = path.substringAfterLast('/')
        return origin to path
    }

    suspend fun home(): List<FlixoraHomeSection> = withContext(Dispatchers.IO) {
        runCatching { homeMobile() }.getOrElse { homeH5() }.ifEmpty { homeH5() }
    }

    private suspend fun homeMobile(): List<FlixoraHomeSection> {
        val url = "${SparkBoxConfig.MOBILE_BASE}/wefeed-mobile-bff/tab-operating?page=1&tabId=0&version="
        val headers = mobileHeaders("GET", url, null, v4 = false, token = null)
            .newBuilder()
            .add("x-play-mode", "2")
            .build()
        val req = Request.Builder().url(url).headers(headers).get().build()
        val text = http.newCall(req).execute().use { it.body?.string().orEmpty() }
        val items = tryJson(text)?.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
        val sections = mutableListOf<FlixoraHomeSection>()
        for (i in 0 until items.length()) {
            val sec = items.optJSONObject(i) ?: continue
            val rawTitle = sec.optString("title").trim()
            val title = if (rawTitle.equals("banner", ignoreCase = true)) "Top Picks" else rawTitle
            if (title.isBlank()) continue
            val type = sec.optString("type")
            val media = mutableListOf<FlixoraMediaItem>()
            when (type) {
                "BANNER" -> {
                    val banners = sec.optJSONObject("banner")?.optJSONArray("banners") ?: JSONArray()
                    for (j in 0 until banners.length()) {
                        val b = banners.optJSONObject(j) ?: continue
                        val sub = b.optJSONObject("subject") ?: continue
                        val imgHint = b.optJSONObject("image")?.optString("url").orEmpty()
                        parseSubject(sub, imgHint, title)?.let { media.add(it) }
                    }
                }
                "SUBJECTS_MOVIE", "SUBJECTS_TV", "APPOINTMENT_LIST" -> {
                    val subs = sec.optJSONArray("subjects") ?: JSONArray()
                    for (j in 0 until subs.length()) {
                        val sub = subs.optJSONObject(j) ?: continue
                        parseSubject(sub, sourceSection = title)?.let { media.add(it) }
                    }
                }
                "CUSTOM" -> {
                    val customs = sec.optJSONObject("customData")?.optJSONArray("items") ?: JSONArray()
                    for (j in 0 until customs.length()) {
                        val sub = customs.optJSONObject(j)?.optJSONObject("subject") ?: continue
                        parseSubject(sub, sourceSection = title)?.let { media.add(it) }
                    }
                }
                else -> {
                    val subs = sec.optJSONArray("subjects") ?: JSONArray()
                    for (j in 0 until subs.length()) {
                        val sub = subs.optJSONObject(j) ?: continue
                        parseSubject(sub, sourceSection = title)?.let { media.add(it) }
                    }
                }
            }
            if (media.isNotEmpty()) {
                val ranked = title.contains("top", ignoreCase = true) ||
                    title.contains("rank", ignoreCase = true) ||
                    title.contains("trending", ignoreCase = true)
                sections.add(
                    FlixoraHomeSection(
                        title = title,
                        items = media.distinctBy { it.id },
                        ranked = ranked && type != "BANNER",
                        isBanner = type == "BANNER"
                    )
                )
            }
        }
        return sections
    }

    private suspend fun homeH5(): List<FlixoraHomeSection> {
        val root = h5Call("GET", "/wefeed-h5api-bff/home?host=${h5Host()}")
        val operating = root.optJSONObject("data")?.optJSONArray("operatingList") ?: JSONArray()
        val sections = mutableListOf<FlixoraHomeSection>()
        for (i in 0 until operating.length()) {
            val sec = operating.optJSONObject(i) ?: continue
            val rawTitle = sec.optString("title").trim()
            val title = if (rawTitle.equals("banner", ignoreCase = true)) "Top Picks" else rawTitle
            if (title.isBlank()) continue
            val type = sec.optString("type")
            val media = mutableListOf<FlixoraMediaItem>()
            if (type == "BANNER") {
                val banners = sec.optJSONObject("banner")?.optJSONArray("items") ?: JSONArray()
                for (j in 0 until banners.length()) {
                    val b = banners.optJSONObject(j) ?: continue
                    val sub = b.optJSONObject("subject") ?: continue
                    val img = b.optJSONObject("image")?.optString("url").orEmpty()
                    parseSubject(sub, img, title)?.let { media.add(it) }
                }
            } else {
                val subs = sec.optJSONArray("subjects") ?: JSONArray()
                for (j in 0 until subs.length()) {
                    val sub = subs.optJSONObject(j) ?: continue
                    parseSubject(sub, sourceSection = title)?.let { media.add(it) }
                }
            }
            if (media.isNotEmpty()) {
                sections.add(
                    FlixoraHomeSection(
                        title = title,
                        items = media.distinctBy { it.id },
                        ranked = title.contains("top", ignoreCase = true) && type != "BANNER",
                        isBanner = type == "BANNER"
                    )
                )
            }
        }
        return sections
    }

    suspend fun suggest(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val body = JSONObject().put("keyword", query.trim()).put("perPage", 10)
            val root = h5Call("POST", "/wefeed-h5api-bff/subject/search-suggest", body)
            val items = root.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val word = items.optJSONObject(i)?.optString("word")?.trim().orEmpty()
                    if (word.isNotEmpty() && !contains(word)) add(word)
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun trending(perPage: Int = 20): List<FlixoraMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val root = h5Call("GET", "/wefeed-h5api-bff/subject/trending?tabId=0&page=1&perPage=$perPage")
            val list = root.optJSONObject("data")?.optJSONArray("subjectList")
                ?: root.optJSONObject("data")?.optJSONArray("items")
                ?: JSONArray()
            buildList {
                for (i in 0 until list.length()) {
                    val obj = list.optJSONObject(i) ?: continue
                    parseSubject(obj, sourceSection = "Trending")?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun search(query: String, page: Int = 1, perPage: Int = 24): FlixoraSearchResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("keyword", query.trim())
                    .put("page", page)
                    .put("perPage", perPage)
                val root = h5Call("POST", "/wefeed-h5api-bff/subject/search", body)
                val data = root.optJSONObject("data")
                val arr = data?.optJSONArray("items") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        parseSubject(obj)?.let { add(it) }
                    }
                }
                val hasMore = data?.optJSONObject("pager")?.optBoolean("hasMore") ?: false
                FlixoraSearchResult(items, hasMore)
            }.getOrElse {
                val fallback = searchMobile(query, page, perPage)
                FlixoraSearchResult(fallback, false)
            }
        }

    private suspend fun searchMobile(query: String, page: Int, perPage: Int): List<FlixoraMediaItem> {
        val url = "${SparkBoxConfig.MOBILE_BASE}/wefeed-mobile-bff/subject-api/search/v2"
        val body = JSONObject()
            .put("page", page)
            .put("perPage", perPage)
            .put("keyword", query.trim())
            .toString()
        val token = getGuestToken()
        val req = Request.Builder()
            .url(url)
            .headers(mobileHeaders("POST", url, body, v4 = false, token = token))
            .post(body.toRequestBody(jsonMediaType))
            .build()
        val text = http.newCall(req).execute().use { it.body?.string().orEmpty() }
        val groups = tryJson(text)?.optJSONObject("data")?.optJSONArray("results") ?: JSONArray()
        return buildList {
            for (i in 0 until groups.length()) {
                val subs = groups.optJSONObject(i)?.optJSONArray("subjects") ?: continue
                for (j in 0 until subs.length()) {
                    val sub = subs.optJSONObject(j) ?: continue
                    parseSubject(sub)?.let { add(it) }
                }
            }
        }.distinctBy { it.id }
    }

    suspend fun detailRich(item: FlixoraMediaItem): FlixoraDetailRich = withContext(Dispatchers.IO) {
        var path = item.detailPath
        if (path.isBlank()) {
            path = runCatching { detailMobile(item.id, "").detailPath }.getOrDefault("")
        }
        if (path.isBlank()) {
            return@withContext FlixoraDetailRich(item = item)
        }
        val root = runCatching {
            h5Call("GET", "/wefeed-h5api-bff/detail?detailPath=$path")
        }.getOrNull() ?: return@withContext FlixoraDetailRich(item = item.copy(detailPath = path))
        val data = root.optJSONObject("data")
        val sub = data?.optJSONObject("subject")
            ?: return@withContext FlixoraDetailRich(item = item.copy(detailPath = path))
        val richItem = parseSubject(sub, item.backdrop, item.sourceSection)
            ?.copy(detailPath = path)
            ?: item.copy(detailPath = path)
        val dubsArr = sub.optJSONArray("dubs") ?: JSONArray()
        val dubs = buildList {
            for (i in 0 until dubsArr.length()) {
                val d = dubsArr.optJSONObject(i) ?: continue
                val sid = d.optString("subjectId").trim()
                if (sid.isEmpty()) continue
                add(
                    FlixoraDub(
                        name = d.optString("lanName").ifBlank { "Dub" },
                        subjectId = sid,
                        detailPath = d.optString("detailPath")
                    )
                )
            }
        }
        val starsArr = data.optJSONArray("stars") ?: sub.optJSONArray("stars") ?: JSONArray()
        val cast = buildList {
            for (i in 0 until starsArr.length()) {
                val st = starsArr.optJSONObject(i) ?: continue
                val name = st.optString("name").trim()
                if (name.isEmpty()) continue
                add(
                    FlixoraCastMember(
                        name = name,
                        role = st.optString("character").ifBlank { st.optString("role") },
                        avatar = st.optString("avatarUrl").ifBlank { st.optString("avatar") }
                    )
                )
            }
        }.take(16)
        val resourceSeasons = if (richItem.subjectType == 1) {
            emptyList()
        } else {
            parseSeasonsArray(
                data.optJSONObject("resource")?.optJSONArray("seasons")
                    ?: sub.optJSONArray("seasons")
            )
        }
        val finalItem = when {
            richItem.subjectType == 1 -> richItem.copy(isSeries = false)
            resourceSeasons.isNotEmpty() && !richItem.isSeries -> richItem.copy(isSeries = true, subjectType = 2)
            else -> richItem
        }
        FlixoraDetailRich(item = finalItem, dubs = dubs, cast = cast, seasons = resourceSeasons)
    }

    private fun parseSeasonsArray(arr: JSONArray?): List<FlixoraSeason> {
        if (arr == null || arr.length() == 0) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val se = o.optInt("se", -1)
                if (se < 0) continue
                val allEp = o.optString("allEp")
                    .split(',', ';', ' ')
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it > 0 }
                    .distinct()
                    .sorted()
                val maxEp = o.optInt("maxEp", 0)
                val resMaxEp = o.optJSONArray("resolutions")?.let { resArr ->
                    var best = 0
                    for (j in 0 until resArr.length()) {
                        val epNum = resArr.optJSONObject(j)?.optInt("epNum", 0) ?: 0
                        if (epNum > best) best = epNum
                    }
                    best
                } ?: 0
                val effectiveMax = maxOf(maxEp, resMaxEp)
                // MovieBox returns {"se":0,"maxEp":0,"resolutions":[{"epNum":1}]} for movies — ignore movie stubs
                if (se == 0 && allEp.size <= 1 && maxEp <= 1 && effectiveMax <= 1) continue
                val episodes = when {
                    allEp.isNotEmpty() -> allEp
                    effectiveMax > 0 -> (1..effectiveMax).toList()
                    else -> listOf(1)
                }
                add(FlixoraSeason(se = se, episodes = episodes))
            }
        }.sortedBy { it.se }
    }

    suspend fun playDetail(item: FlixoraMediaItem): FlixoraPlayDetail = withContext(Dispatchers.IO) {
        if (item.detailPath.isNotBlank()) {
            return@withContext FlixoraPlayDetail(
                id = item.id,
                title = item.title,
                detailPath = item.detailPath,
                h5Base = SparkBoxConfig.H5_BASE,
                h5Token = getH5Token(false)
            )
        }
        detailMobile(item.id, "")
    }

    private suspend fun detailMobile(id: String, pathHint: String): FlixoraPlayDetail {
        val url = "${SparkBoxConfig.MOBILE_BASE}/wefeed-mobile-bff/subject-api/get?subjectId=$id"
        var xUser: String?
        var root: JSONObject?
        val req1 = Request.Builder()
            .url(url)
            .headers(mobileHeaders("GET", url, null, v4 = true, token = null))
            .get()
            .build()
        http.newCall(req1).execute().use { resp ->
            xUser = tokenFromXUser(resp.headers)
            root = tryJson(resp.body?.string().orEmpty())
        }
        val hasDetailUrl = root?.optJSONObject("data")?.let { deepStr(it, "detailUrl", 3) }.orEmpty().isNotBlank()
        if (!hasDetailUrl) {
            val token = getGuestToken()
            val req2 = Request.Builder()
                .url(url)
                .headers(
                    mobileHeaders("GET", url, null, v4 = false, token = token)
                        .newBuilder().add("x-play-mode", "2").build()
                )
                .get()
                .build()
            runCatching {
                http.newCall(req2).execute().use { resp ->
                    val r2 = tryJson(resp.body?.string().orEmpty())
                    if (r2?.optJSONObject("data") != null) {
                        xUser = tokenFromXUser(resp.headers) ?: xUser
                        root = r2
                    }
                }
            }
        }
        val data = root?.optJSONObject("data")
            ?: throw IllegalStateException("MovieBox detail unavailable")
        val subject = data.optJSONObject("subject") ?: data
        val detailUrl = deepStr(data, "detailUrl", 3).orEmpty()
        var (origin, path) = parseDetailUrl(detailUrl)
        if (path.isBlank()) path = deepStr(data, "detailPath", 3).orEmpty()
        if (path.isBlank()) path = pathHint
        val h5Token = xUser ?: guestToken ?: getGuestToken() ?: getH5Token(false)
        return FlixoraPlayDetail(
            id = id,
            title = subject.optString("title"),
            detailPath = path,
            h5Base = origin,
            h5Token = h5Token
        )
    }

    suspend fun seasons(subjectId: String): List<FlixoraSeason> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${SparkBoxConfig.MOBILE_BASE}/wefeed-mobile-bff/subject-api/season-info?subjectId=$subjectId"
            val token = getGuestToken()
            val req = Request.Builder()
                .url(url)
                .headers(mobileHeaders("GET", url, null, v4 = false, token = token))
                .get()
                .build()
            val text = http.newCall(req).execute().use { it.body?.string().orEmpty() }
            val root = tryJson(text) ?: return@withContext emptyList()
            val arr = root.optJSONObject("data")?.optJSONArray("seasons")
                ?: root.optJSONArray("seasons")
            parseSeasonsArray(arr)
        }.getOrDefault(emptyList())
    }

    suspend fun streams(
        detail: FlixoraPlayDetail,
        dubs: List<FlixoraDub>,
        season: Int,
        episode: Int,
        isSeries: Boolean
    ): FlixoraStreamsResult = withContext(Dispatchers.IO) {
        val attempts = if (isSeries) {
            listOf(season.coerceAtLeast(1) to episode.coerceAtLeast(1))
        } else {
            listOf(0 to 0, 1 to 1)
        }
        val allLinks = mutableListOf<FlixoraStreamLink>()
        val allSubs = mutableListOf<FlixoraSubtitleLink>()
        val captionKeys = mutableListOf<Pair<String, String>>()
        var lastNote = ""
        var resolvedSe = attempts.first().first
        var resolvedEp = attempts.first().second

        // Fetch Original first (and retry (1,1) for movies if (0,0) returns empty)
        for ((trySe, tryEp) in attempts) {
            val orig = playOnce(detail, "Original", detail.id, detail.detailPath, trySe, tryEp)
            allLinks.addAll(orig.links)
            orig.subtitles.forEach { sub ->
                if (allSubs.none { it.url == sub.url }) allSubs.add(sub)
            }
            orig.captionKey?.let { captionKeys.add(it) }
            if (orig.note.isNotBlank()) lastNote = orig.note
            if (orig.links.isNotEmpty()) {
                resolvedSe = trySe
                resolvedEp = tryEp
                break
            }
        }

        // Fetch up to 2 dubs only if Original had no links or sparingly
        val dubTargets = dubs.filter { it.subjectId != detail.id && it.detailPath.isNotBlank() }
            .take(if (allLinks.isEmpty()) 3 else 2)
        for (dub in dubTargets) {
            val res = playOnce(detail, dub.name, dub.subjectId, dub.detailPath, resolvedSe, resolvedEp)
            allLinks.addAll(res.links)
            res.subtitles.forEach { sub ->
                if (allSubs.none { it.url == sub.url }) allSubs.add(sub)
            }
            if (res.captionKey != null && captionKeys.isEmpty()) captionKeys.add(res.captionKey)
            if (res.note.isNotBlank() && lastNote.isBlank()) lastNote = res.note
        }

        // Fetch external MovieBox captions only if inline captions are missing
        if (allSubs.isEmpty()) {
            captionKeys.distinct().take(1).forEach { (sid, streamId) ->
                fetchCaptions(sid, streamId, resolvedEp).forEach { sub ->
                    if (allSubs.none { it.url == sub.url }) allSubs.add(sub)
                }
            }
        }

        val sorted = allLinks.distinctBy { it.url }.sortedWith(
            compareBy<FlixoraStreamLink> { if (it.language.equals("Original", ignoreCase = true)) 0 else 1 }
                .thenByDescending { it.quality }
                .thenBy {
                    when (it.kind) {
                        StreamKind.HLS -> 0
                        StreamKind.DASH -> 1
                        StreamKind.MP4 -> 2
                    }
                }
        )
        FlixoraStreamsResult(links = sorted, subtitles = allSubs, note = lastNote)
    }

    private data class PlayAttemptResult(
        val links: List<FlixoraStreamLink>,
        val subtitles: List<FlixoraSubtitleLink>,
        val captionKey: Pair<String, String>?,
        val note: String
    )

    private fun parsePlayPayload(
        data: JSONObject?,
        detail: FlixoraPlayDetail,
        langName: String,
        sid: String,
        referer: String,
        se: Int,
        ep: Int,
        links: MutableList<FlixoraStreamLink>,
        subs: MutableList<FlixoraSubtitleLink>
    ): Pair<String, String>? {
        if (data == null) return null
        for (key in listOf("captions", "subtitles", "subtitleList")) {
            val arr = data.optJSONArray(key) ?: continue
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val u = c.optString("url").ifBlank { c.optString("subtitleUrl") }.trim()
                if (u.isBlank() || u == "null" || subs.any { it.url == u }) continue
                val lan = c.optString("lanName")
                    .ifBlank { c.optString("lan") }
                    .ifBlank { c.optString("language") }
                    .ifBlank { "Sub" }
                subs.add(FlixoraSubtitleLink(language = lan, url = u, label = lan))
            }
        }
        var firstStreamId = ""
        val buckets = listOf(
            "dash" to StreamKind.DASH,
            "hls" to StreamKind.HLS,
            "streams" to null,
            "downloads" to StreamKind.MP4
        )
        for ((key, fixed) in buckets) {
            val arr = data.optJSONArray(key) ?: continue
            for (i in 0 until arr.length()) {
                val st = arr.optJSONObject(i) ?: continue
                val rawStreamUrl = st.optString("url").trim()
                if (rawStreamUrl.isBlank() || rawStreamUrl == "null" || !rawStreamUrl.startsWith("http")) continue
                val streamUrl = if (rawStreamUrl.startsWith("http://") && rawStreamUrl.contains("hakunaymatata.com", ignoreCase = true)) {
                    "https://" + rawStreamUrl.removePrefix("http://")
                } else {
                    rawStreamUrl
                }
                if (st.optBoolean("vipLocked", false) && key == "downloads") continue
                if (firstStreamId.isBlank()) firstStreamId = st.optString("id")
                val fmt = st.optString("format").lowercase()
                val kind = fixed ?: when {
                    fmt.contains("dash") || streamUrl.contains(".mpd") -> StreamKind.DASH
                    fmt.contains("hls") || streamUrl.contains(".m3u8") -> StreamKind.HLS
                    else -> StreamKind.MP4
                }
                val q = firstInt(st.optString("resolutions").ifBlank { st.optString("resolution") })
                val cookie = st.optString("signCookie")
                val signKey = st.optString("signHeaderKey").ifBlank { "X-MB-Token" }
                val streamHeaders = linkedMapOf<String, String>()
                if (kind == StreamKind.MP4) {
                    // Use whitelisted movie-box.co Referer without Origin (non-whitelisted origins trigger HTTP 429 on bcdnw CDN)
                    streamHeaders["Referer"] = "${SparkBoxConfig.H5_BASE}/"
                    streamHeaders["User-Agent"] = SparkBoxConfig.UA_DESKTOP
                    streamHeaders["Accept"] = "*/*"
                    streamHeaders["Accept-Language"] = "en-US,en;q=0.9"
                } else {
                    streamHeaders["Origin"] = SparkBoxConfig.H5_BASE
                    streamHeaders["Referer"] = "${SparkBoxConfig.H5_BASE}/"
                    streamHeaders["User-Agent"] = SparkBoxConfig.UA_MOBILE
                    streamHeaders["Accept"] = "*/*"
                    if (cookie.isNotBlank()) streamHeaders[signKey] = cookie
                }
                val sizeBytes = st.optString("size").toLongOrNull() ?: st.optLong("size", 0L)
                val label = "$langName · ${if (q > 0) "${q}p" else "Auto"} · ${kind.wireName.uppercase()}"
                if (links.none { it.url == streamUrl }) {
                    links.add(
                        FlixoraStreamLink(
                            label = label,
                            language = langName,
                            quality = q,
                            url = streamUrl,
                            kind = kind,
                            headers = streamHeaders,
                            sizeBytes = sizeBytes
                        )
                    )
                }
            }
        }
        return if (links.isNotEmpty()) {
            sid to firstStreamId.ifBlank { "$sid|$se|$ep" }
        } else null
    }

    private suspend fun playOnce(
        detail: FlixoraPlayDetail,
        langName: String,
        sid: String,
        path: String,
        se: Int,
        ep: Int
    ): PlayAttemptResult {
        val encodedPath = Uri.encode(path)
        val referer = "${detail.h5Base}/movies/$path?id=$sid&type=/movie/detail&detailSe=&detailEp=&lang=en"
        val links = mutableListOf<FlixoraStreamLink>()
        val subs = mutableListOf<FlixoraSubtitleLink>()
        var capKey: Pair<String, String>? = null
        var lastNote = ""

        val token = detail.h5Token ?: getH5Token(false)
        fun buildHeaders(userAgent: String, bearer: String?): Headers = Headers.Builder()
            .add("user-agent", userAgent)
            .add("origin", detail.h5Base)
            .add("referer", referer)
            .add("accept", "application/json")
            .add("x-client-info", """{"timezone":"${SparkBoxConfig.TIMEZONE}"}""")
            .add("x-request-lang", "en")
            .add("x-vip-restrict", "0")
            .add("x-no-high-risk-restrict", "0")
            .add("x-source", "")
            .apply {
                if (!bearer.isNullOrBlank()) {
                    add("authorization", "Bearer $bearer")
                }
            }
            .build()

        suspend fun fetchUrl(url: String, userAgent: String): Pair<Int, String> {
            val req = Request.Builder().url(url).headers(buildHeaders(userAgent, token)).get().build()
            var result = http.newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string().orEmpty())
            }
            if (result.first == 401 || result.first == 441) {
                val freshToken = getH5Token(force = true)
                val retryReq = Request.Builder().url(url).headers(buildHeaders(userAgent, freshToken)).get().build()
                result = http.newCall(retryReq).execute().use { resp ->
                    resp.code to (resp.body?.string().orEmpty())
                }
            }
            return result
        }

        // 1) Try legacy H5 subject/play unless upstream already returned PLAY_V2_REQUIRED
        if (!playV1Deprecated) {
            runCatching {
                val playUrl = "${detail.h5Base}/wefeed-h5api-bff/subject/play" +
                    "?subjectId=$sid&se=$se&ep=$ep&detailPath=$encodedPath" +
                    "&streamSignType=1&supportCodecs%5Bhevc%5D=1&supportCodecs%5Bh264%5D=1"
                val (code, text) = fetchUrl(playUrl, SparkBoxConfig.UA_MOBILE)
                if (code == 403 && text.contains("PLAY_V2_REQUIRED", ignoreCase = true)) {
                    playV1Deprecated = true
                    lastNote = "PLAY_V2_REQUIRED"
                } else {
                    val data = tryJson(text)?.optJSONObject("data")
                    capKey = parsePlayPayload(data, detail, langName, sid, referer, se, ep, links, subs)
                    if (links.isEmpty()) {
                        lastNote = "HTTP $code: ${text.take(120)}"
                    }
                }
            }.onFailure {
                lastNote = it.message.orEmpty()
            }
        }

        // 2) Primary active fallback: H5 subject/download across active mirrors (returns full-length signed MP4s + captions)
        if (links.isEmpty()) {
            val mirrors = listOf(detail.h5Base, "https://h5.inmoviebox.com", "https://mzfi.me").distinct()
            for (base in mirrors) {
                if (links.isNotEmpty()) break
                runCatching {
                    val dlUrl = "$base/wefeed-h5api-bff/subject/download" +
                        "?subjectId=$sid&se=$se&ep=$ep&detailPath=$encodedPath"
                    val mirrorReq = Request.Builder()
                        .url(dlUrl)
                        .headers(
                            buildHeaders(SparkBoxConfig.UA_DESKTOP, token).newBuilder()
                                .set("origin", base)
                                .set("referer", "$base/movies/$path?id=$sid&type=/movie/detail&detailSe=&detailEp=&lang=en")
                                .build()
                        )
                        .get()
                        .build()
                    val (code, text) = http.newCall(mirrorReq).execute().use { resp ->
                        resp.code to (resp.body?.string().orEmpty())
                    }
                    val data = tryJson(text)?.optJSONObject("data")
                    val parsedKey = parsePlayPayload(data, detail, langName, sid, "$base/", se, ep, links, subs)
                    if (capKey == null) capKey = parsedKey
                    if (links.isEmpty()) {
                        lastNote = if (data?.optBoolean("hasResource") == false) {
                            "No stream available for this title yet."
                        } else {
                            "HTTP $code: ${text.take(120)}"
                        }
                    }
                }.onFailure {
                    lastNote = it.message.orEmpty()
                }
            }
        }

        return PlayAttemptResult(links, subs, capKey, if (links.isEmpty()) lastNote else "")
    }

    private suspend fun mobileGetJson(path: String): JSONObject? {
        val url = "${SparkBoxConfig.MOBILE_BASE}$path"
        val token = getGuestToken() ?: return null
        for (emptySig in listOf(true, false)) {
            val req = Request.Builder()
                .url(url)
                .headers(mobileHeaders("GET", url, null, v4 = true, token = token, emptySig = emptySig))
                .get()
                .build()
            val parsed = runCatching {
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else tryJson(resp.body?.string().orEmpty())
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private suspend fun fetchCaptions(
        sid: String,
        streamId: String,
        episode: Int
    ): List<FlixoraSubtitleLink> {
        val out = mutableListOf<FlixoraSubtitleLink>()
        val paths = if (!streamId.contains('|')) {
            listOf(
                "/wefeed-mobile-bff/subject-api/get-stream-captions?subjectId=$sid&streamId=$streamId",
                "/wefeed-mobile-bff/subject-api/get-ext-captions?subjectId=$sid&resourceId=$streamId&episode=$episode"
            )
        } else {
            emptyList()
        }
        for (path in paths) {
            val root = mobileGetJson(path) ?: continue
            val data = root.optJSONObject("data") ?: continue
            val arr = data.optJSONArray("captions") ?: data.optJSONArray("extCaptions") ?: continue
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val u = c.optString("url")
                if (u.isBlank() || out.any { it.url == u }) continue
                val lan = c.optString("lanName").ifBlank { c.optString("lan") }.ifBlank { "Sub" }
                out.add(FlixoraSubtitleLink(language = lan, url = u, label = lan))
            }
        }
        return out
    }
}
