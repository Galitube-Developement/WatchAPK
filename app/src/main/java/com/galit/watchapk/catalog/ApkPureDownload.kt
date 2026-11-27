package com.galit.watchapk.catalog

object ApkPureDownload {
    private val mainDownload = Regex(
        """class="btn normal-download-btn da dt-main-download-btn"[^>]*?href="([^"]+)"""",
    )
    private val directLink = Regex("""id="download_link"[^>]*?href="([^"]+)"""")

    /** The "Download APK" button on an APKPure app page, which leads to the download page. */
    fun downloadPageUrl(appPageHtml: String): String? =
        mainDownload.find(appPageHtml)?.groupValues?.get(1)?.let(::decodeEntities)

    /** The file link on the APKPure download page (may be an XAPK bundle, not a plain APK). */
    fun fileUrl(downloadPageHtml: String): String? =
        directLink.find(downloadPageHtml)?.groupValues?.get(1)?.let(::decodeEntities)

    private fun decodeEntities(s: String): String =
        s.replace("&amp;", "&").trim()
}
