package com.galit.watchapk.catalog

data class AppResult(
    val packageName: String,
    val name: String,
    val developer: String,
    val version: String,
    val versionCode: String,
    val fileSizeBytes: Long,
    val pageUrl: String,
    val iconUrl: String,
)

object ApkPureSearch {
    private val blockStart = Regex("""data-dt-app="([^"]+)"""")
    private val pageUrl = Regex("""href="(https://apkpure\.com/[^"]+)"""")
    private val name = Regex("""class="p1">\s*([^<]+?)\s*</p>""")
    private val developer = Regex("""class="p2">\s*([^<]+?)\s*</p>""")
    private val icon = Regex("""class="icon"[^>]*?src="([^"]+)"""")
    private val version = Regex("""data-dt-version="([^"]+)"""")
    private val versionCode = Regex("""data-dt-versioncode="([^"]+)"""")
    private val fileSize = Regex("""data-dt-filesize="(\d+)"""")

    /** Parses APKPure's search page into app results, one per package name. */
    fun parse(html: String): List<AppResult> {
        val starts = blockStart.findAll(html).toList()
        val seen = mutableSetOf<String>()
        val results = mutableListOf<AppResult>()
        for ((i, match) in starts.withIndex()) {
            val end = if (i + 1 < starts.size) starts[i + 1].range.first else html.length
            val block = html.substring(match.range.first, end)
            val pkg = match.groupValues[1]
            if (!seen.add(pkg)) continue
            results += AppResult(
                packageName = pkg,
                name = block.field(name) ?: continue,
                developer = block.field(developer).orEmpty(),
                version = block.field(version).orEmpty(),
                versionCode = block.field(versionCode).orEmpty(),
                fileSizeBytes = block.field(fileSize)?.toLongOrNull() ?: 0L,
                pageUrl = block.field(pageUrl).orEmpty(),
                iconUrl = block.field(icon).orEmpty(),
            )
        }
        return results
    }

    private fun String.field(regex: Regex): String? =
        regex.find(this)?.groupValues?.get(1)?.let(::decodeEntities)

    private fun decodeEntities(s: String): String =
        s.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
}
