package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class FlixoraAuthState(
    val mode: String, // "guest" or "signed_in"
    val email: String = "",
    val username: String = ""
) {
    val isSignedIn: Boolean get() = mode == "signed_in"
    val displayName: String
        get() = when {
            username.isNotBlank() -> username
            email.isNotBlank() -> email.substringBefore('@')
            else -> "Guest Viewer"
        }
}

object FlixoraAuthRepository {
    private const val BASE_URL = "https://vxqqmilgmfrdcndorhvz.supabase.co"
    private const val API_KEY = "sb_publishable_tHcvf0zW4xXg3YaklK2rwg_9FePm6MN"

    fun currentState(context: Context): FlixoraAuthState? {
        val stored = FlixoraSecureStore.read(context) ?: return null
        return when (stored.optString("mode")) {
            "guest" -> FlixoraAuthState("guest")
            "signed_in" -> FlixoraAuthState(
                mode = "signed_in",
                email = stored.optString("email"),
                username = stored.optString("username")
            )
            else -> null
        }
    }

    fun continueAsGuest(context: Context): FlixoraAuthState {
        FlixoraSecureStore.write(context, JSONObject().put("mode", "guest"))
        return FlixoraAuthState("guest")
    }

    fun logout(context: Context) {
        FlixoraSecureStore.clear(context)
    }

    suspend fun login(
        context: Context,
        email: String,
        password: String
    ): Result<FlixoraAuthState> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
            val resp = request("POST", "/auth/v1/token?grant_type=password", payload)
            val user = resp.optJSONObject("user") ?: JSONObject()
            val meta = user.optJSONObject("user_metadata") ?: JSONObject()
            val username = meta.optString("username")
                .ifBlank { meta.optString("full_name") }
                .ifBlank { email.trim().substringBefore('@') }
            val session = JSONObject()
                .put("mode", "signed_in")
                .put("email", user.optString("email", email.trim()))
                .put("username", username)
                .put("access_token", resp.optString("access_token"))
                .put("refresh_token", resp.optString("refresh_token"))
                .put("user_id", user.optString("id"))
            FlixoraSecureStore.write(context, session)
            FlixoraAuthState("signed_in", session.optString("email"), username)
        }
    }

    suspend fun signUp(
        email: String,
        password: String,
        username: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", JSONObject().put("username", username.trim()))
            request("POST", "/auth/v1/signup", payload)
            Unit
        }
    }

    suspend fun verifySignupOtp(
        context: Context,
        email: String,
        token: String
    ): Result<FlixoraAuthState> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("type", "signup")
                .put("email", email.trim())
                .put("token", token.trim())
            val resp = request("POST", "/auth/v1/verify", payload)
            val user = resp.optJSONObject("user") ?: JSONObject()
            val meta = user.optJSONObject("user_metadata") ?: JSONObject()
            val username = meta.optString("username").ifBlank { email.trim().substringBefore('@') }
            val session = JSONObject()
                .put("mode", "signed_in")
                .put("email", user.optString("email", email.trim()))
                .put("username", username)
                .put("access_token", resp.optString("access_token"))
                .put("refresh_token", resp.optString("refresh_token"))
                .put("user_id", user.optString("id"))
            FlixoraSecureStore.write(context, session)
            FlixoraAuthState("signed_in", session.optString("email"), username)
        }
    }

    suspend fun sendPasswordResetOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            request("POST", "/auth/v1/recover", JSONObject().put("email", email.trim()))
            Unit
        }
    }

    suspend fun verifyPasswordResetAndUpdate(
        email: String,
        token: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val verifyResp = request(
                "POST",
                "/auth/v1/verify",
                JSONObject()
                    .put("type", "recovery")
                    .put("email", email.trim())
                    .put("token", token.trim())
            )
            val accessToken = verifyResp.optString("access_token")
            if (accessToken.isBlank()) throw IllegalStateException("Invalid recovery code")
            request(
                "PUT",
                "/auth/v1/user",
                JSONObject().put("password", newPassword),
                bearer = accessToken
            )
            Unit
        }
    }

    suspend fun updateUsername(context: Context, newUsername: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleaned = newUsername.trim()
                require(cleaned.length >= 2) { "Name must be at least 2 characters" }
                val stored = FlixoraSecureStore.read(context)
                    ?: throw IllegalStateException("Not signed in")
                val accessToken = stored.optString("access_token")
                if (stored.optString("mode") == "signed_in" && accessToken.isNotBlank()) {
                    request(
                        "PUT",
                        "/auth/v1/user",
                        JSONObject().put("data", JSONObject().put("username", cleaned)),
                        bearer = accessToken
                    )
                }
                stored.put("username", cleaned)
                FlixoraSecureStore.write(context, stored)
                cleaned
            }
        }

    private fun request(
        method: String,
        path: String,
        body: JSONObject,
        bearer: String? = null
    ): JSONObject {
        val conn = URL("$BASE_URL$path").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("apikey", API_KEY)
            if (!bearer.isNullOrBlank()) {
                conn.setRequestProperty("Authorization", "Bearer $bearer")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (code !in 200..299) {
                val msg = json.optString("msg")
                    .ifBlank { json.optString("error_description") }
                    .ifBlank { json.optString("message") }
                    .ifBlank { "Request failed ($code)" }
                throw IllegalStateException(msg)
            }
            return json
        } finally {
            conn.disconnect()
        }
    }
}

private object FlixoraSecureStore {
    private const val PREFS = "flixora_secure_auth"
    private const val DATA_KEY = "session_blob"
    private const val ALIAS = "flixora_auth_aes_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    fun write(context: Context, json: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val enc = Base64.encodeToString(
            cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(DATA_KEY, "$iv:$enc")
            .apply()
    }

    fun read(context: Context): JSONObject? {
        val blob = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(DATA_KEY, null) ?: return null
        return runCatching {
            val parts = blob.split(':', limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            JSONObject(String(cipher.doFinal(data), Charsets.UTF_8))
        }.getOrNull()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
