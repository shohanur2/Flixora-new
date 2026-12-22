package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {
    private val timeRegex = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})"""
    )
    private val tagRegex = Regex("""<[^>]+>|\{[^}]+\}""")

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun loadCues(url: String, headers: Map<String, String> = emptyMap()): List<SubtitleCue> =
        withContext(Dispatchers.IO) {
            if (url.isBlank()) return@withContext emptyList()
            runCatching {
                val reqBuilder = Request.Builder().url(url).get()
                headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
                val raw = http.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    resp.body?.string().orEmpty()
                }
                parse(raw)
            }.getOrDefault(emptyList())
        }

    fun parse(raw: String): List<SubtitleCue> {
        val cleaned = raw.replace("\r\n", "\n").replace("\r", "\n").removePrefix("\uFEFF")
        val blocks = cleaned.split(Regex("""\n{2,}"""))
        val cues = mutableListOf<SubtitleCue>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timingIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timingIdx < 0) continue
            val match = timeRegex.find(lines[timingIdx]) ?: continue
            val start = toMs(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
            val end = toMs(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
            val text = lines.drop(timingIdx + 1)
                .joinToString("\n")
                .replace(tagRegex, "")
                .trim()
            if (text.isNotEmpty() && end > start) {
                cues.add(SubtitleCue(start, end, text))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun toMs(hStr: String, mStr: String, sStr: String, msStr: String): Long {
        val h = hStr.trimEnd(':').toLongOrNull() ?: 0L
        val m = mStr.toLongOrNull() ?: 0L
        val s = sStr.toLongOrNull() ?: 0L
        val ms = msStr.toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }
}
