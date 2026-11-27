package com.galit.watchapk.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class ApkVerifierTest {

    @get:Rule
    val tmp = TemporaryFolder()

    // SHA-256 of "abc" (FIPS 180 test vector)
    private val abcSha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    @Test
    fun sha256OfBytesMatchesKnownVector() {
        assertEquals(abcSha, ApkVerifier.sha256Hex("abc".toByteArray()))
    }

    @Test
    fun sha256OfFileMatchesBytes() {
        val f = tmp.newFile("a.apk")
        f.writeText("abc")
        assertEquals(abcSha, ApkVerifier.sha256Hex(f))
    }

    @Test
    fun checksumMatchesIgnoresCaseAndSpaces() {
        val f = tmp.newFile("a.apk")
        f.writeText("abc")
        assertTrue(ApkVerifier.checksumMatches(f, "  ${abcSha.uppercase()} "))
    }

    @Test
    fun checksumMismatchIsRejected() {
        val f = tmp.newFile("a.apk")
        f.writeText("abd")
        assertFalse(ApkVerifier.checksumMatches(f, abcSha))
    }

    @Test
    fun signerMatchesWhenAnyCertificateHasExpectedDigest() {
        val certA = "cert-a".toByteArray()
        val certB = "cert-b".toByteArray()
        val expected = ApkVerifier.sha256Hex(certB)
        assertTrue(ApkVerifier.signerMatches(listOf(certA, certB), expected))
        assertTrue(ApkVerifier.signerMatches(listOf(certB), expected.uppercase()))
    }

    @Test
    fun signerMismatchIsRejected() {
        val expected = ApkVerifier.sha256Hex("trusted".toByteArray())
        assertFalse(ApkVerifier.signerMatches(listOf("resigned".toByteArray()), expected))
        assertFalse(ApkVerifier.signerMatches(emptyList(), expected))
    }

    @Test
    fun downloadWritesFileAndVerifiesChecksum() {
        val payload = "abc".toByteArray()
        val dest = File(tmp.root, "app.apk")
        ApkDownloader.download("https://example.test/app.apk", dest) { ByteArrayInputStream(payload) }

        assertTrue(dest.exists())
        assertEquals("abc", dest.readText())
        assertFalse(File(tmp.root, "app.apk.part").exists())
        assertTrue(ApkVerifier.checksumMatches(dest, abcSha))
    }

    @Test
    fun failedDownloadLeavesNoFileAtDestination() {
        val dest = File(tmp.root, "app.apk")
        val failing: (String) -> java.io.InputStream = { throw java.io.IOException("network down") }
        try {
            ApkDownloader.download("https://example.test/app.apk", dest, failing)
        } catch (_: java.io.IOException) {
        }
        assertFalse(dest.exists())
    }
}
