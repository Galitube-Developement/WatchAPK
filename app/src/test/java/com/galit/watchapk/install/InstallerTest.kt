package com.galit.watchapk.install

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class InstallerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun unpackKeepsOnlyApkEntriesFlat() {
        val bundle = File(tmp.root, "bundle.xapk")
        ZipOutputStream(bundle.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("base.apk")); zip.write("base".toByteArray()); zip.closeEntry()
            zip.putNextEntry(ZipEntry("split_config.arm64.apk")); zip.write("split".toByteArray()); zip.closeEntry()
            zip.putNextEntry(ZipEntry("manifest.json")); zip.write("{}".toByteArray()); zip.closeEntry()
            zip.putNextEntry(ZipEntry("../evil/escape.apk")); zip.write("x".toByteArray()); zip.closeEntry()
        }
        val out = File(tmp.root, "out").apply { mkdirs() }

        val apks = Installer.unpackApks(bundle, out).map { it.name }.sorted()

        assertEquals(listOf("base.apk", "escape.apk", "split_config.arm64.apk"), apks)
        assertEquals("base", File(out, "base.apk").readText())
    }
}
