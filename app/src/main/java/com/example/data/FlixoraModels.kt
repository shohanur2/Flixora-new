package com.example.data

import org.json.JSONObject

data class FlixoraMediaItem(
    val id: String,
    val title: String,
    val isSeries: Boolean = false,
    val detailPath: String = "",
    val cover: String = "",
    val backdrop: String = "",
    val rating: String = "",
    val year: String = "",
    val genre: String = "",
    val country: String = "",
    val description: String = "",
    val durationMin: Int = 0,
    val subjectType: Int = 1,
    val language: String = "",
    val sourceSection: String = "",
    val releaseDate: String = ""
) {
    val typeLabel: String
        get() = when {
            genre.contains("anime", ignoreCase = true) -> if (isSeries || subjectType == 2) "ANIME SERIES" else "ANIME"
            isSeries || subjectType == 2 -> "SERIES"
            subjectType == 6 -> "VIDEO"
            genre.contains("drama", ignoreCase = true) -> "DRAMA"
            else -> "MOVIE"
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("isSeries", isSeries)
        put("detailPath", detailPath)
        put("cover", cover)
        put("backdrop", backdrop)
        put("rating", rating)
        put("year", year)
        put("genre", genre)
        put("country", country)
        put("description", description)
        put("durationMin", durationMin)
        put("subjectType", subjectType)
        put("language", language)
        put("sourceSection", sourceSection)
        put("releaseDate", releaseDate)
    }

    companion object {
        fun fromJson(json: JSONObject): FlixoraMediaItem? {
            val id = json.optString("id").trim()
            val title = json.optString("title").trim()
            if (id.isEmpty() || title.isEmpty()) return null
            return FlixoraMediaItem(
                id = id,
                title = title,
                isSeries = json.optBoolean("isSeries"),
                detailPath = json.optString("detailPath"),
                cover = json.optString("cover"),
                backdrop = json.optString("backdrop"),
                rating = json.optString("rating"),
                year = json.optString("year"),
                genre = json.optString("genre"),
                country = json.optString("country"),
                description = json.optString("description"),
                durationMin = json.optInt("durationMin"),
                subjectType = json.optInt("subjectType", if (json.optBoolean("isSeries")) 2 else 1),
                language = json.optString("language"),
                sourceSection = json.optString("sourceSection"),
                releaseDate = json.optString("releaseDate")
            )
        }
    }
}

data class FlixoraHomeSection(
    val title: String,
    val items: List<FlixoraMediaItem>,
    val ranked: Boolean = false,
    val isBanner: Boolean = false
)

data class FlixoraSearchResult(
    val items: List<FlixoraMediaItem>,
    val hasMore: Boolean
)

data class FlixoraDub(
    val name: String,
    val subjectId: String,
    val detailPath: String
)

data class FlixoraCastMember(
    val name: String,
    val role: String = "",
    val avatar: String = ""
)

data class FlixoraDetailRich(
    val item: FlixoraMediaItem,
    val dubs: List<FlixoraDub> = emptyList(),
    val cast: List<FlixoraCastMember> = emptyList(),
    val seasons: List<FlixoraSeason> = emptyList()
)

data class FlixoraPlayDetail(
    val id: String,
    val title: String,
    val detailPath: String,
    val h5Base: String,
    val h5Token: String?,
    val note: String = ""
)

data class FlixoraSeason(
    val se: Int,
    val episodes: List<Int>
)

enum class StreamKind(val wireName: String) {
    DASH("dash"),
    HLS("hls"),
    MP4("mp4")
}

data class FlixoraStreamLink(
    val label: String,
    val language: String,
    val quality: Int,
    val url: String,
    val kind: StreamKind,
    val headers: Map<String, String> = emptyMap(),
    val sizeBytes: Long = 0L
) {
    val qualityLabel: String
        get() = if (quality > 0) "${quality}p" else "Auto"
}

data class FlixoraSubtitleLink(
    val language: String,
    val url: String,
    val label: String = "",
    val source: String = "MovieBox"
)

data class FlixoraStreamsResult(
    val links: List<FlixoraStreamLink>,
    val subtitles: List<FlixoraSubtitleLink>,
    val note: String = ""
)

data class WatchHistoryEntry(
    val item: FlixoraMediaItem,
    val season: Int = 1,
    val episode: Int = 1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED
}

data class FlixoraDownloadEntry(
    val id: String,
    val media: FlixoraMediaItem,
    val season: Int = 0,
    val episode: Int = 0,
    val qualityLabel: String = "Auto",
    val language: String = "Original",
    val url: String = "",
    val localPath: String = "",
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class FlixoraPlaybackSettings(
    val autoQuality: Boolean = true,
    val preferredQuality: Int = 720,
    val blockAdult: Boolean = true,
    val subtitleSizeSp: Float = 16f,
    val subtitleBgAlpha: Float = 0.65f,
    val defaultSubtitleLang: String = "EN"
)

enum class FlixoraTab(val index: Int, val label: String) {
    HOME(0, "Home"),
    BROWSE(1, "OTT"),
    LIBRARY(2, "Library"),
    DOWNLOADS(3, "Downloads"),
    PROFILE(4, "Profile")
}

sealed interface FlixoraRoute {
    data object Home : FlixoraRoute
    data object Browse : FlixoraRoute
    data object Library : FlixoraRoute
    data object Downloads : FlixoraRoute
    data object Profile : FlixoraRoute
    data object Search : FlixoraRoute
    data object ComingSoon : FlixoraRoute
    data class Player(
        val item: FlixoraMediaItem,
        val initialLocalPath: String? = null,
        val initialSeason: Int = 1,
        val initialEpisode: Int = 1
    ) : FlixoraRoute
}
