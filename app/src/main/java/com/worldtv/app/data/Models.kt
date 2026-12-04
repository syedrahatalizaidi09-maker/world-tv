package com.worldtv.app.data

data class Country(
    val code: String,   // "PK"
    val name: String,   // "Pakistan"
    val flag: String    // "🇵🇰"
)

data class Channel(
    val name: String,
    val url: String,
    val logo: String,
    val category: String,
    val countryCode: String,
    val userAgent: String? = null,
    val referrer: String? = null
)

/** Channel chal raha hai ya nahi. */
enum class Health { CHECKING, ONLINE, OFFLINE }

/** Channels kahan se load hon: kisi mulk se ya kisi category se. */
sealed interface Source {
    val key: String

    data class ByCountry(val code: String) : Source {
        override val key: String get() = "country_$code"
    }

    data class ByCategory(val id: String) : Source {
        override val key: String get() = "category_$id"
    }

    companion object {
        fun fromRoute(type: String, id: String): Source =
            if (type == "category") ByCategory(id) else ByCountry(id)
    }
}

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val data: T) : Load<T>
    data class Error(val message: String) : Load<Nothing>
}

/** Country code se jhanda (🇵🇰). */
fun flagOf(code: String): String {
    val c = if (code.equals("UK", ignoreCase = true)) "GB" else code.uppercase()
    if (c.length != 2 || !c.all { it in 'A'..'Z' }) return "🌐"
    val first = c[0].code - 'A'.code + 0x1F1E6
    val second = c[1].code - 'A'.code + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}
