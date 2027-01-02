package com.riyadm.wakenudge.update

import es.koalasan.suite.update.SuiteUpdates
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.MessageDigest

class SuiteTransferTest {
    @Test fun copiesActualBytesAndReportsMonotonicByteProgress() {
        val bytes = ByteArray(150_000) { (it % 251).toByte() }
        val destination = ByteArrayOutputStream()
        val progress = mutableListOf<Long>()
        val digest = SuiteUpdates.copyPayload(ByteArrayInputStream(bytes), destination, bytes.size.toLong(), { false }) { progress.add(it) }
        assertArrayEquals(bytes, destination.toByteArray())
        assertEquals(MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }, digest)
        assertEquals(bytes.size.toLong(), progress.last())
        assertTrue(progress.zipWithNext().all { (a,b) -> a < b })
    }

    @Test fun rejectsShortOrOversizedPayload() {
        for (size in listOf(2L, 4L)) {
            assertThrows(IOException::class.java) {
                SuiteUpdates.copyPayload(ByteArrayInputStream(byteArrayOf(1,2,3)), ByteArrayOutputStream(), size, { false }) {}
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            SuiteUpdates.copyPayload(ByteArrayInputStream(byteArrayOf()), ByteArrayOutputStream(), SuiteUpdates.APK_LIMIT + 1, { false }) {}
        }
    }

    @Test fun cancelIsCheckedBetweenChunks() {
        val output = ByteArrayOutputStream()
        assertThrows(SuiteUpdates.TransferCancelled::class.java) {
            SuiteUpdates.copyPayload(ByteArrayInputStream(ByteArray(200_000)), output, 200_000, { output.size() > 0 }) {}
        }
        assertTrue(output.size() in 1 until 200_000)
    }

    @Test fun onlyHttpsGithubHostsAreAccepted() {
        assertTrue(SuiteUpdates.validUrl(java.net.URL("https://github.com/KoalaSan/Auriora/releases/download/v1.0.1/Auriora-1.0.1.apk")))
        assertTrue(SuiteUpdates.validUrl(java.net.URL("https://release-assets.githubusercontent.com/file")))
        assertFalse(SuiteUpdates.validUrl(java.net.URL("http://github.com/file")))
        assertFalse(SuiteUpdates.validUrl(java.net.URL("https://github.com.evil.example/file")))
        assertFalse(SuiteUpdates.validUrl(java.net.URL("https://user@github.com/file")))
    }
}
