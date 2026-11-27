package com.galit.watchapk.catalog

import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object Http {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Galaxy Watch Ultra) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36"

    /** Opens [url] as a stream; fails on any non-2xx answer. */
    fun open(url: String, cookies: String? = null, userAgent: String? = null): InputStream {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.setRequestProperty("User-Agent", userAgent ?: USER_AGENT)
        cookies?.let { conn.setRequestProperty("Cookie", it) }
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode} for $url" }
        return conn.inputStream
    }

    fun get(url: String): String = open(url).bufferedReader().use { it.readText() }
}
