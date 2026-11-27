package com.galit.watchapk.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkPureSearchTest {

    private val html: String by lazy {
        javaClass.classLoader!!.getResourceAsStream("apkpure_search.html")!!
            .bufferedReader().use { it.readText() }
    }

    @Test
    fun parsesYouTubeFromSavedSearchPage() {
        val results = ApkPureSearch.parse(html)

        assertTrue("expected at least one result", results.isNotEmpty())
        val youtube = results.first { it.packageName == "com.google.android.youtube" }
        assertEquals("YouTube", youtube.name)
        assertEquals("Google LLC", youtube.developer)
        assertEquals("21.47.483", youtube.version)
        assertEquals("1561317016", youtube.versionCode)
        assertEquals(158093269L, youtube.fileSizeBytes)
        assertEquals("https://apkpure.com/youtube-app/com.google.android.youtube", youtube.pageUrl)
        assertTrue(youtube.iconUrl.startsWith("https://image-eo.winudf.com/"))
    }

    @Test
    fun parsesTikTokFromSavedSearchPage() {
        val tiktokHtml = javaClass.classLoader!!.getResourceAsStream("apkpure_tiktok_search.html")!!
            .bufferedReader().use { it.readText() }
        val results = ApkPureSearch.parse(tiktokHtml)

        val tiktok = results.single { it.packageName == "com.zhiliaoapp.musically" }
        assertEquals("TikTok", tiktok.name)
        assertEquals("TikTok Pte. Ltd.", tiktok.developer)
        assertEquals("48.0.3", tiktok.version)
        assertEquals(487945327L, tiktok.fileSizeBytes)
        assertEquals("https://apkpure.com/tiktok-app/com.zhiliaoapp.musically", tiktok.pageUrl)
    }

    @Test
    fun packageNamesAreUnique() {
        val results = ApkPureSearch.parse(html)
        assertEquals(results.size, results.map { it.packageName }.toSet().size)
    }

    @Test
    fun emptyPageGivesNoResults() {
        assertTrue(ApkPureSearch.parse("<html></html>").isEmpty())
    }
}
