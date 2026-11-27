package com.galit.watchapk.install

import java.io.File
import java.security.MessageDigest

object ApkVerifier {

    /** Lower-case hex SHA-256 of the given bytes. */
    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Lower-case hex SHA-256 of a file, read in chunks. */
    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** True when the file's SHA-256 equals the expected hex (case and spaces ignored). */
    fun checksumMatches(file: File, expectedHex: String): Boolean =
        sha256Hex(file) == expectedHex.trim().lowercase()

    /**
     * True when at least one of the APK's signing certificates (raw DER bytes)
     * has the expected SHA-256 digest. Used to confirm the APK came from the
     * developer we expect, not a re-signed copy.
     */
    fun signerMatches(certificatesDer: List<ByteArray>, expectedCertSha256Hex: String): Boolean {
        val expected = expectedCertSha256Hex.replace(":", "").trim().lowercase()
        return certificatesDer.any { sha256Hex(it) == expected }
    }
}
