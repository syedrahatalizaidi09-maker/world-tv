package com.worldtv.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Pasandeeda channels phone mein save hote hain. */
class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)

    fun load(): List<Channel> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Channel(
                    name = o.optString("name"),
                    url = o.optString("url"),
                    logo = o.optString("logo"),
                    category = o.optString("category"),
                    countryCode = o.optString("country"),
                    userAgent = o.optString("ua").ifBlank { null },
                    referrer = o.optString("ref").ifBlank { null }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(channels: List<Channel>) {
        val arr = JSONArray()
        channels.forEach { c ->
            arr.put(
                JSONObject()
                    .put("name", c.name)
                    .put("url", c.url)
                    .put("logo", c.logo)
                    .put("category", c.category)
                    .put("country", c.countryCode)
                    .put("ua", c.userAgent ?: "")
                    .put("ref", c.referrer ?: "")
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "channels"
    }
}
