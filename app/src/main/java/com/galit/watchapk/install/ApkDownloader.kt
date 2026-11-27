package com.galit.watchapk.install

import java.io.File
import java.io.InputStream
import java.net.URL

object ApkDownloader {

    /**
     * Streams [url] into [dest]. [open] is the connection; the default uses
     * HttpURLConnection-style streaming and tests pass their own.
     * Writes to a .part file first so a failed download never leaves a
     * half-written file at [dest].
     */
    fun download(
        url: String,
        dest: File,
        open: (String) -> InputStream = { URL(it).openStream() },
    ): File {
        val part = File(dest.parentFile, dest.name + ".part")
        open(url).use { input ->
            part.outputStream().use { output -> input.copyTo(output) }
        }
        if (dest.exists()) dest.delete()
        check(part.renameTo(dest)) { "could not move download into place: ${dest.path}" }
        return dest
    }
}
