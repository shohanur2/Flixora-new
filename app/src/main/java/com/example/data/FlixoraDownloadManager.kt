package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object FlixoraDownloadManager {
    private const val PREFS = "flixora_downloads"
    private const val KEY = "entries_v1"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val http: OkHttpClient = SparkBoxClient.mediaHttp.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow<List<FlixoraDownloadEntry>>(emptyList())
    val downloads: StateFlow<List<FlixoraDownloadEntry>> = _downloads.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val loaded = loadFromDisk(context)
        _downloads.value = loaded
    }

    fun startDownload(
        context: Context,
        item: FlixoraMediaItem,
        stream: FlixoraStreamLink,
        season: Int,
        episode: Int
    ): FlixoraDownloadEntry {
        init(context)
        val appContext = context.applicationContext
        val downloadId = "${item.id}_${season}_${episode}_${stream.quality}"
        val dir = File(appContext.filesDir, "flixora_downloads").apply { mkdirs() }
        val ext = when (stream.kind) {
            StreamKind.MP4 -> "mp4"
            StreamKind.HLS -> "m3u8"
            StreamKind.DASH -> "mpd"
        }
        val targetFile = File(dir, "$downloadId.$ext")
        val entry = FlixoraDownloadEntry(
            id = downloadId,
            media = item,
            season = season,
            episode = episode,
            qualityLabel = stream.qualityLabel,
            language = stream.language,
            url = stream.url,
            localPath = targetFile.absolutePath,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = stream.sizeBytes,
            status = DownloadStatus.DOWNLOADING
        )
        upsert(appContext, entry)
        jobs[downloadId]?.cancel()
        jobs[downloadId] = scope.launch {
            runCatching {
                val reqBuilder = Request.Builder().url(stream.url).get()
                val reqHeaders = stream.headers.toMutableMap()
                if (reqHeaders.keys.none { it.equals("Referer", ignoreCase = true) }) {
                    reqHeaders["Referer"] = "${SparkBoxConfig.H5_BASE}/"
                }
                if (reqHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                    reqHeaders["User-Agent"] = SparkBoxConfig.UA_DESKTOP
                }
                if (reqHeaders.keys.none { it.equals("Accept", ignoreCase = true) }) {
                    reqHeaders["Accept"] = "*/*"
                }
                reqHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
                http.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${resp.code})")
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty download body")
                    val total = body.contentLength().takeIf { it > 0 } ?: stream.sizeBytes
                    var received = 0L
                    var lastEmit = 0L
                    body.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                received += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit > 250L) {
                                    lastEmit = now
                                    val prog = if (total > 0L) (received.toFloat() / total).coerceIn(0f, 0.99f) else 0f
                                    updateEntry(downloadId) {
                                        it.copy(
                                            downloadedBytes = received,
                                            totalBytes = total,
                                            progress = prog,
                                            status = DownloadStatus.DOWNLOADING
                                        )
                                    }
                                }
                            }
                        }
                    }
                    updateAndPersist(appContext, downloadId) {
                        it.copy(
                            downloadedBytes = received,
                            totalBytes = received.coerceAtLeast(total),
                            progress = 1f,
                            status = DownloadStatus.COMPLETED,
                            error = ""
                        )
                    }
                }
            }.onFailure { err ->
                val isCancel = err is kotlinx.coroutines.CancellationException
                if (isCancel) {
                    targetFile.delete()
                    updateAndPersist(appContext, downloadId) {
                        it.copy(status = DownloadStatus.CANCELLED, error = "")
                    }
                } else {
                    targetFile.delete()
                    updateAndPersist(appContext, downloadId) {
                        it.copy(
                            status = DownloadStatus.FAILED,
                            error = err.message ?: "Download failed"
                        )
                    }
                }
            }
            jobs.remove(downloadId)
        }
        return entry
    }

    fun cancel(context: Context, id: String) {
        jobs[id]?.cancel()
        updateAndPersist(context.applicationContext, id) {
            it.copy(status = DownloadStatus.CANCELLED)
        }
    }

    fun delete(context: Context, id: String) {
        jobs[id]?.cancel()
        jobs.remove(id)
        val entry = _downloads.value.firstOrNull { it.id == id }
        if (entry != null && entry.localPath.isNotBlank()) {
            runCatching { File(entry.localPath).delete() }
        }
        val next = _downloads.value.filterNot { it.id == id }
        _downloads.value = next
        persist(context.applicationContext, next)
    }

    private fun upsert(context: Context, entry: FlixoraDownloadEntry) {
        val next = listOf(entry) + _downloads.value.filterNot { it.id == entry.id }
        _downloads.value = next
        persist(context, next)
    }

    private fun updateEntry(id: String, transform: (FlixoraDownloadEntry) -> FlixoraDownloadEntry) {
        _downloads.value = _downloads.value.map { if (it.id == id) transform(it) else it }
    }

    private fun updateAndPersist(
        context: Context,
        id: String,
        transform: (FlixoraDownloadEntry) -> FlixoraDownloadEntry
    ) {
        val next = _downloads.value.map { if (it.id == id) transform(it) else it }
        _downloads.value = next
        persist(context, next)
    }

    private fun persist(context: Context, entries: List<FlixoraDownloadEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("media", e.media.toJson())
                    .put("season", e.season)
                    .put("episode", e.episode)
                    .put("qualityLabel", e.qualityLabel)
                    .put("language", e.language)
                    .put("url", e.url)
                    .put("localPath", e.localPath)
                    .put("progress", e.progress.toDouble())
                    .put("downloadedBytes", e.downloadedBytes)
                    .put("totalBytes", e.totalBytes)
                    .put("status", e.status.name)
                    .put("error", e.error)
                    .put("createdAtMs", e.createdAtMs)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }

    private fun loadFromDisk(context: Context): List<FlixoraDownloadEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val media = o.optJSONObject("media")?.let { FlixoraMediaItem.fromJson(it) } ?: continue
                    val status = runCatching {
                        DownloadStatus.valueOf(o.optString("status", DownloadStatus.QUEUED.name))
                    }.getOrDefault(DownloadStatus.QUEUED)
                    val safeStatus = if (status == DownloadStatus.DOWNLOADING) DownloadStatus.FAILED else status
                    add(
                        FlixoraDownloadEntry(
                            id = o.optString("id"),
                            media = media,
                            season = o.optInt("season"),
                            episode = o.optInt("episode"),
                            qualityLabel = o.optString("qualityLabel", "Auto"),
                            language = o.optString("language", "Original"),
                            url = o.optString("url"),
                            localPath = o.optString("localPath"),
                            progress = o.optDouble("progress", 0.0).toFloat(),
                            downloadedBytes = o.optLong("downloadedBytes"),
                            totalBytes = o.optLong("totalBytes"),
                            status = safeStatus,
                            error = o.optString("error"),
                            createdAtMs = o.optLong("createdAtMs")
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        else -> String.format("%.0f KB", kb)
    }
}
