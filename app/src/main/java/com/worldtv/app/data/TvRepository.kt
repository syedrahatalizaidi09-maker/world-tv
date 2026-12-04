package com.worldtv.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Free aur public channels ki list iptv-org project se:
 * https://github.com/iptv-org/iptv
 */
class TvRepository {

    suspend fun fetchCountries(): List<Country> = withContext(Dispatchers.IO) {
        val json = JSONArray(httpGet(COUNTRIES_URL))
        val list = ArrayList<Country>(json.length())
        for (i in 0 until json.length()) {
            val o = json.getJSONObject(i)
            list += Country(
                code = o.optString("code"),
                name = o.optString("name"),
                flag = o.optString("flag")
            )
        }
        list.filter { it.code.isNotBlank() }.sortedBy { it.name }
    }

    suspend fun fetchChannels(source: Source): List<Channel> = withContext(Dispatchers.IO) {
        when (source) {
            is Source.ByCountry -> parseM3u(
                httpGet(COUNTRY_PLAYLIST.format(source.code.lowercase(Locale.ROOT))),
                defaultCountry = source.code
            )
            is Source.ByCategory -> parseM3u(
                httpGet(CATEGORY_PLAYLIST.format(source.id.lowercase(Locale.ROOT))),
                defaultCountry = ""
            )
        }
    }

    /** Stream ka link khul raha hai ya nahi (jaldi check). */
    suspend fun isStreamAlive(channel: Channel): Boolean = withContext(Dispatchers.IO) {
        var c: HttpURLConnection? = null
        try {
            c = URL(channel.url).openConnection() as HttpURLConnection
            c.connectTimeout = 7_000
            c.readTimeout = 7_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", channel.userAgent ?: BROWSER_UA)
            channel.referrer?.let { c.setRequestProperty("Referer", it) }
            val code = c.responseCode
            if (code in 300..399) return@withContext true   // http -> https redirect
            if (code !in 200..299) return@withContext false
            val buf = ByteArray(256)
            c.inputStream.use { it.read(buf) } > 0
        } catch (e: Exception) {
            false
        } finally {
            c?.disconnect()
        }
    }

    private fun httpGet(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "WorldTV/1.0 (Android)")
        try {
            val code = c.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return ""
            if (code !in 200..299) throw IOException("Server error $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    companion object {
        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

        private const val COUNTRIES_URL = "https://iptv-org.github.io/api/countries.json"
        private const val COUNTRY_PLAYLIST = "https://iptv-org.github.io/iptv/countries/%s.m3u"
        private const val CATEGORY_PLAYLIST = "https://iptv-org.github.io/iptv/categories/%s.m3u"

        private val ATTR = Regex("""([\w-]+)="([^"]*)"""")

        /** "ARYNews.pk@SD" -> "PK" */
        private fun countryFromTvgId(tvgId: String): String {
            val code = tvgId.substringBefore('@').substringAfterLast('.', "")
            return if (code.length == 2 && code.all { it.isLetter() }) code.uppercase(Locale.ROOT) else ""
        }

        /** M3U playlist ko channels ki list mein badalta hai. */
        fun parseM3u(text: String, defaultCountry: String): List<Channel> {
            val out = ArrayList<Channel>()
            var name: String? = null
            var logo = ""
            var category = ""
            var country = ""
            var userAgent: String? = null
            var referrer: String? = null

            text.lineSequence().forEach { raw ->
                val line = raw.trim()
                when {
                    line.startsWith("#EXTINF", ignoreCase = true) -> {
                        val attrs = ATTR.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                        val commaAfterAttrs = line.indexOf(',', line.lastIndexOf('"').coerceAtLeast(0))
                        name = if (commaAfterAttrs >= 0) line.substring(commaAfterAttrs + 1).trim() else "Channel"
                        logo = attrs["tvg-logo"].orEmpty()
                        category = attrs["group-title"].orEmpty()
                            .split(';').firstOrNull().orEmpty()
                            .ifBlank { "Other" }
                            .let { if (it.equals("Undefined", true)) "Other" else it }
                        country = countryFromTvgId(attrs["tvg-id"].orEmpty()).ifBlank { defaultCountry.uppercase(Locale.ROOT) }
                        userAgent = attrs["user-agent"] ?: attrs["http-user-agent"]
                        referrer = attrs["http-referrer"] ?: attrs["referrer"]
                    }
                    line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true) ->
                        userAgent = line.substringAfter("=")
                    line.startsWith("#EXTVLCOPT:http-referrer=", ignoreCase = true) ->
                        referrer = line.substringAfter("=")
                    line.isNotEmpty() && !line.startsWith("#") -> {
                        val n = name
                        val adult = category.equals("XXX", true)
                        if (n != null && !adult && (line.startsWith("http://") || line.startsWith("https://"))) {
                            out += Channel(
                                name = n.ifBlank { "Channel" },
                                url = line,
                                logo = logo,
                                category = category,
                                countryCode = country,
                                userAgent = userAgent,
                                referrer = referrer
                            )
                        }
                        name = null
                        userAgent = null
                        referrer = null
                    }
                }
            }
            return out.distinctBy { it.url }
        }
    }
}
