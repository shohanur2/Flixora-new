package com.example.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object OfflineConnectivity {
    fun hasValidatedInternet(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun openWifiSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

object FlixoraRepository {
    private const val HOME_CACHE_PREFS = "flixora_home_cache"
    private const val HOME_CACHE_KEY = "home_sections_v1"

    private suspend fun <T> retry(attempts: Int, block: suspend () -> T): T {
        var lastError: Exception? = null
        repeat(attempts) { attempt ->
            try {
                return block()
            } catch (e: Exception) {
                lastError = e
                if (attempt + 1 < attempts) delay(350L * (attempt + 1))
            }
        }
        throw lastError ?: IllegalStateException("MovieBox request failed")
    }

    suspend fun loadCachedHome(context: Context): List<FlixoraHomeSection> =
        withContext(Dispatchers.IO) {
            val raw = context.getSharedPreferences(HOME_CACHE_PREFS, Context.MODE_PRIVATE)
                .getString(HOME_CACHE_KEY, null) ?: return@withContext emptyList()
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        val itemsArr = s.optJSONArray("items") ?: JSONArray()
                        val items = buildList {
                            for (j in 0 until itemsArr.length()) {
                                itemsArr.optJSONObject(j)?.let { FlixoraMediaItem.fromJson(it) }
                                    ?.let { add(it) }
                            }
                        }
                        if (items.isNotEmpty()) {
                            add(
                                FlixoraHomeSection(
                                    title = s.optString("title"),
                                    items = items,
                                    ranked = s.optBoolean("ranked"),
                                    isBanner = s.optBoolean("isBanner")
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

    suspend fun refreshHome(context: Context): List<FlixoraHomeSection> =
        withContext(Dispatchers.IO) {
            val sections = retry(3) { SparkBoxClient.home() }
            if (sections.isNotEmpty()) {
                val arr = JSONArray()
                sections.forEach { section ->
                    val itemsArr = JSONArray()
                    section.items.forEach { itemsArr.put(it.toJson()) }
                    arr.put(
                        JSONObject()
                            .put("title", section.title)
                            .put("ranked", section.ranked)
                            .put("isBanner", section.isBanner)
                            .put("items", itemsArr)
                    )
                }
                context.getSharedPreferences(HOME_CACHE_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(HOME_CACHE_KEY, arr.toString())
                    .apply()
            }
            sections
        }

    fun clearHomeCache(context: Context) {
        context.getSharedPreferences(HOME_CACHE_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    suspend fun suggest(query: String): List<String> = SparkBoxClient.suggest(query)
    suspend fun trending(perPage: Int = 20): List<FlixoraMediaItem> = SparkBoxClient.trending(perPage)
    suspend fun search(query: String, page: Int = 1, perPage: Int = 24): FlixoraSearchResult =
        retry(2) { SparkBoxClient.search(query, page, perPage) }

    suspend fun detailRich(item: FlixoraMediaItem): FlixoraDetailRich =
        retry(2) { SparkBoxClient.detailRich(item) }

    suspend fun playDetail(item: FlixoraMediaItem): FlixoraPlayDetail =
        retry(2) { SparkBoxClient.playDetail(item) }

    suspend fun seasons(subjectId: String): List<FlixoraSeason> = SparkBoxClient.seasons(subjectId)

    suspend fun streams(
        detail: FlixoraPlayDetail,
        dubs: List<FlixoraDub>,
        season: Int,
        episode: Int,
        isSeries: Boolean
    ): FlixoraStreamsResult = SparkBoxClient.streams(detail, dubs, season, episode, isSeries)
}

object SavedMediaRepository {
    private const val PREFS = "flixora_saved_media"
    private const val ITEMS_KEY = "items_json"

    fun load(context: Context): List<FlixoraMediaItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(ITEMS_KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { FlixoraMediaItem.fromJson(it) }?.let { add(it) }
                }
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    fun toggle(context: Context, item: FlixoraMediaItem): List<FlixoraMediaItem> {
        val current = load(context)
        val updated = if (current.any { it.id == item.id }) {
            current.filterNot { it.id == item.id }
        } else {
            listOf(item) + current
        }
        persist(context, updated)
        return updated
    }

    fun remove(context: Context, id: String): List<FlixoraMediaItem> {
        val updated = load(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, items: List<FlixoraMediaItem>) {
        val arr = JSONArray()
        items.distinctBy { it.id }.forEach { arr.put(it.toJson()) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(ITEMS_KEY, arr.toString())
            .apply()
    }
}

object WatchHistoryRepository {
    private const val PREFS = "flixora_watch_history"
    private const val KEY = "history_v1"

    fun load(context: Context): List<WatchHistoryEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val item = o.optJSONObject("item")?.let { FlixoraMediaItem.fromJson(it) } ?: continue
                    add(
                        WatchHistoryEntry(
                            item = item,
                            season = o.optInt("season", 1),
                            episode = o.optInt("episode", 1),
                            positionMs = o.optLong("positionMs", 0L),
                            durationMs = o.optLong("durationMs", 0L),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMs }.take(40)
        }.getOrDefault(emptyList())
    }

    fun upsert(context: Context, entry: WatchHistoryEntry): List<WatchHistoryEntry> {
        val updated = (listOf(entry) + load(context).filterNot { it.item.id == entry.item.id }).take(40)
        val arr = JSONArray()
        updated.forEach { h ->
            arr.put(
                JSONObject()
                    .put("item", h.item.toJson())
                    .put("season", h.season)
                    .put("episode", h.episode)
                    .put("positionMs", h.positionMs)
                    .put("durationMs", h.durationMs)
                    .put("updatedAtMs", h.updatedAtMs)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
        return updated
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

object PlaybackSettingsRepository {
    private const val PREFS = "flixora_settings"

    fun load(context: Context): FlixoraPlaybackSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val settings = FlixoraPlaybackSettings(
            autoQuality = p.getBoolean("auto_quality", true),
            preferredQuality = p.getInt("preferred_quality", 720),
            blockAdult = p.getBoolean("block_adult", true),
            subtitleSizeSp = p.getFloat("subtitle_size_sp", 16f),
            subtitleBgAlpha = p.getFloat("subtitle_bg_alpha", 0.65f),
            defaultSubtitleLang = p.getString("default_subtitle_lang", "EN") ?: "EN"
        )
        SparkBoxClient.blockAdult = settings.blockAdult
        return settings
    }

    fun save(context: Context, settings: FlixoraPlaybackSettings) {
        SparkBoxClient.blockAdult = settings.blockAdult
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("auto_quality", settings.autoQuality)
            .putInt("preferred_quality", settings.preferredQuality)
            .putBoolean("block_adult", settings.blockAdult)
            .putFloat("subtitle_size_sp", settings.subtitleSizeSp)
            .putFloat("subtitle_bg_alpha", settings.subtitleBgAlpha)
            .putString("default_subtitle_lang", settings.defaultSubtitleLang)
            .apply()
    }
}
