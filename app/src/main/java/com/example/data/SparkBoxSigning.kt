package com.example.data

import android.util.Base64
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.TreeMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal object SparkBoxConfig {
    const val MOBILE_BASE = "https://api3.aoneroom.com"
    const val TOKEN_URL =
        "https://apig.inmoviebox.com/wefeed-mobile-bff/tab/ranking-list?tabId=0&categoryType=4516404531735022304&page=1&perPage=1"
    const val H5_BASE = "https://movie-box.co"
    const val H5_REFERER = "https://mzfi.me/"
    const val SECRET_B64 = "76iRl07s0xSN9jqmEWAt79EBJZulIQIsV64FZr2O"
    const val UA_V3 =
        "com.community.mbox.in/50020042 (Linux; U; Android 16; en_IN; sdk_gphone64_x86_64; Build/BP22.250325.006; Cronet/133.0.6876.3)"
    const val UA_V4 =
        "com.community.mbox.in/50020126 (Linux; U; Android 14; en_IN; Pixel 8; Build/UD1A.230803.041; Cronet/145.0.7582.0)"
    const val UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    const val UA_MOBILE =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"
    const val TIMEZONE = "Asia/Calcutta"
    const val GUEST_TOKEN_TTL_MS = 3_600_000L
}

internal object SparkBoxSigning {
    private val secretKey: ByteArray by lazy {
        Base64.decode(SparkBoxConfig.SECRET_B64.trim(), Base64.DEFAULT)
    }

    fun nowMs(): Long = System.currentTimeMillis()

    fun md5Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("MD5").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }

    fun clientToken(ts: Long): String {
        val reversed = ts.toString().reversed()
        return "$ts,${md5Hex(reversed.toByteArray(Charsets.UTF_8))}"
    }

    private fun decodeComponent(raw: String): String = runCatching {
        // Keep '+' literal to match Dart Uri.decodeComponent / SparkBoxCore
        URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
    }.getOrDefault(raw)

    fun canonicalQuery(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        val byName = TreeMap<String, MutableList<String>>()
        for (pair in raw.split('&')) {
            if (pair.isEmpty()) continue
            val idx = pair.indexOf('=')
            val k = if (idx >= 0) pair.substring(0, idx) else pair
            val v = if (idx >= 0) pair.substring(idx + 1) else ""
            byName.getOrPut(decodeComponent(k)) { mutableListOf() }.add(decodeComponent(v))
        }
        val out = mutableListOf<String>()
        for ((k, values) in byName) {
            for (v in values) {
                out.add("$k=$v")
            }
        }
        return out.joinToString("&")
    }

    fun canonical(
        method: String,
        accept: String,
        contentType: String,
        url: String,
        body: String?,
        ts: Long
    ): String {
        val uri = runCatching { URI(url) }.getOrNull()
        val query = canonicalQuery(uri?.rawQuery)
        var path = uri?.rawPath?.takeIf { it.isNotEmpty() } ?: "/"
        if (query.isNotEmpty()) {
            path = "$path?$query"
        }
        val bodyBytes = body?.toByteArray(Charsets.UTF_8)
        val bodyHash = if (bodyBytes != null) {
            val slice = if (bodyBytes.size > 102_400) bodyBytes.copyOf(102_400) else bodyBytes
            md5Hex(slice)
        } else {
            ""
        }
        val bodyLen = bodyBytes?.size?.toString() ?: ""
        return listOf(
            method.uppercase(),
            accept,
            contentType,
            bodyLen,
            ts.toString(),
            bodyHash,
            path
        ).joinToString("\n")
    }

    fun signature(
        method: String,
        accept: String,
        contentType: String,
        url: String,
        body: String?,
        ts: Long
    ): String {
        val canon = canonical(method, accept, contentType, url, body, ts)
        val mac = Mac.getInstance("HmacMD5")
        mac.init(SecretKeySpec(secretKey, "HmacMD5"))
        val raw = mac.doFinal(canon.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
        return "$ts|2|$encoded"
    }

    fun clientInfo(v4: Boolean, deviceId: String): String {
        return if (v4) {
            """{"package_name":"com.community.mbox.in","version_name":"4.0.02.0831.03","version_code":50020126,"os":"android","os_version":"14","install_ch":"official","device_id":"$deviceId","install_store":"official","gaid":"1b2212c1-dadf-43c3-a0c8-bd6ce48ae22d","brand":"Google","model":"Pixel 8","X-Play-Mode":"1","X-Idle-Data":"1","X-Family-Mode":"0","X-Content-Mode":"0","system_language":"en","net":"NETWORK_WIFI","region":"IN","timezone":"${SparkBoxConfig.TIMEZONE}","sp_code":""}"""
        } else {
            """{"package_name":"com.community.mbox.in","version_name":"3.0.03.0529.03","version_code":50020042,"os":"android","os_version":"16","device_id":"$deviceId","install_store":"ps","gaid":"d7578036d13336cc","brand":"google","model":"SM-S918B","system_language":"en","net":"NETWORK_WIFI","region":"IN","timezone":"${SparkBoxConfig.TIMEZONE}","sp_code":""}"""
        }
    }

    fun randomDeviceId(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val sb = StringBuilder(32)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append("0123456789abcdef"[v ushr 4])
            sb.append("0123456789abcdef"[v and 0x0F])
        }
        return sb.toString()
    }
}

internal object SparkBoxContentFilter {
    private val genreRegex = Regex(
        """\b(adult|erotic|erotica|porn|pornography|hentai|xxx|sexploitation|softcore|hardcore|18\+)\b""",
        RegexOption.IGNORE_CASE
    )
    private val titleRegex = Regex(
        """(\bxxx\b|\b18\s?\+|\berotic|\bporn|\bhentai\b|\bsex\s?(tape|scene|slave|doll|club|tour)\b|\bnude\b|\buncensored\b|\bnaked\b|\bsoftcore\b|\bsexy\b|\bhorny\b|\bseduc)""",
        RegexOption.IGNORE_CASE
    )
    private val descRegex = Regex(
        """\b(erotic|pornograph|explicit sex|sexual encounters|hardcore|softcore|nudity|adult film)\b""",
        RegexOption.IGNORE_CASE
    )

    fun isAdult(item: FlixoraMediaItem): Boolean {
        if (genreRegex.containsMatchIn(item.genre)) return true
        if (titleRegex.containsMatchIn(item.title)) return true
        if (item.description.isNotEmpty() && descRegex.containsMatchIn(item.description)) return true
        return false
    }
}
