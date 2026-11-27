package com.galit.watchapk.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class ApkPureDownloadTest {

    private fun resource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().use { it.readText() }

    @Test
    fun appPageGivesDownloadPageUrl() {
        val url = ApkPureDownload.downloadPageUrl(resource("apkpure_app.html"))
        assertEquals("https://apkpure.com/youtube-app/com.google.android.youtube/download", url)
    }

    @Test
    fun downloadPageGivesFileUrl() {
        val url = ApkPureDownload.fileUrl(resource("apkpure_download.html"))
        assertEquals("https://d.apkpure.com/b/XAPK/com.google.android.youtube?version=latest", url)
    }

    @Test
    fun tiktokAppPageGivesDownloadPageUrl() {
        val url = ApkPureDownload.downloadPageUrl(resource("apkpure_tiktok_app.html"))
        assertEquals("https://apkpure.com/tiktok-app/com.zhiliaoapp.musically/download", url)
    }

    @Test
    fun tiktokDownloadPageGivesApkFileUrl() {
        val url = ApkPureDownload.fileUrl(resource("apkpure_tiktok_download.html"))
        assertEquals("https://d.apkpure.com/b/APK/com.zhiliaoapp.musically?version=latest", url)
    }
}
