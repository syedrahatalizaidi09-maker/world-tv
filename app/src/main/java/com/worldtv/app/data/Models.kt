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

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val data: T) : Load<T>
    data class Error(val message: String) : Load<Nothing>
}
