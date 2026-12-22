package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class ComingSoonRequestStatus(
    val requestCount: Long,
    val requested: Boolean
)

object ComingSoonRequestRepository {
    private const val SUPABASE_URL = "https://vxqqmilgmfrdcndorhvz.supabase.co"
    private const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_tHcvf0zW4xXg3YaklK2rwg_9FePm6MN"
    private const val PREFS = "flixora_coming_soon"
    private const val DEVICE_ID = "installation_id"
    private const val LOCAL_SET = "requested_ids"

    private fun installationId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        return UUID.randomUUID().toString().also {
            prefs.edit().putString(DEVICE_ID, it).apply()
        }
    }

    fun localRequestedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(LOCAL_SET, emptySet())?.toSet().orEmpty()

    private fun saveLocalRequested(context: Context, mediaId: String, requested: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getStringSet(LOCAL_SET, emptySet()).orEmpty().toMutableSet()
        if (requested) next.add(mediaId) else next.remove(mediaId)
        prefs.edit().putStringSet(LOCAL_SET, next).apply()
    }

    suspend fun getStatus(context: Context, mediaId: String): ComingSoonRequestStatus =
        call(context, mediaId, submit = false)

    suspend fun submit(context: Context, mediaId: String): ComingSoonRequestStatus =
        call(context, mediaId, submit = true).also {
            saveLocalRequested(context, mediaId, it.requested)
        }

    private suspend fun call(
        context: Context,
        mediaId: String,
        submit: Boolean
    ): ComingSoonRequestStatus = withContext(Dispatchers.IO) {
        require(mediaId.isNotBlank() && mediaId.length <= 255) { "Invalid content id" }
        val connection = URL("$SUPABASE_URL/rest/v1/rpc/coming_soon_request")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 12000
            connection.readTimeout = 12000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("apikey", SUPABASE_PUBLISHABLE_KEY)
            val body = JSONObject()
                .put("p_media_id", mediaId)
                .put("p_device_id", installationId(context))
                .put("p_submit", submit)
                .toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Could not update request count ($code)")
            }
            val json = JSONObject(response)
            ComingSoonRequestStatus(
                requestCount = json.optLong("request_count", 0L),
                requested = json.optBoolean("requested", false)
            )
        } finally {
            connection.disconnect()
        }
    }
}
