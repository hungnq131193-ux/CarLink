package com.carlink.app.update

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** A download over a link that breaks: taken up again where it stopped. */
class UpdateHttpTest {
    @get:Rule val temp = TemporaryFolder()

    private val apk = ByteArray(200_000) { (it % 251).toByte() }
    private val ranges = mutableListOf<String?>()

    /** Sends at most [perConnection] bytes, then the link breaks. */
    private fun http(perConnection: Int, resumes: Boolean = true, status: Int? = null) = UrlConnectionHttp("test", pause = {}) { url ->
        object : HttpURLConnection(URL(url)) {
            private var range: String? = null
            private val from get() = if (resumes) range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0 else 0
            override fun setRequestProperty(key: String, value: String) { if (key == "Range") range = value }
            override fun getResponseCode(): Int { ranges += range; return status ?: if (from > 0) 206 else 200 }
            override fun getContentLengthLong(): Long = (apk.size - from).toLong()
            override fun getInputStream(): InputStream {
                val part = ByteArrayInputStream(apk, from, minOf(perConnection, apk.size - from))
                val cut = from + perConnection < apk.size
                return object : InputStream() {
                    override fun read(): Int = throw UnsupportedOperationException()
                    override fun read(b: ByteArray, off: Int, len: Int): Int =
                        part.read(b, off, len).also { if (it < 0 && cut) throw IOException("connection reset") }
                }
            }
            override fun connect() = Unit
            override fun disconnect() = Unit
            override fun usingProxy() = false
        }
    }

    private fun file() = File(temp.root, "CarLink.apk")

    @Test fun aBrokenDownloadGoesOnWhereItStopped() {
        var last = 0L
        http(70_000).download("https://x/a.apk", file(), { false }) { bytes, total -> last = bytes; assertEquals(200_000L, total) }
        assertArrayEquals(apk, file().readBytes())
        assertEquals(listOf(null, "bytes=70000-", "bytes=140000-"), ranges)
        assertEquals(200_000L, last)
    }

    @Test fun aServerThatCannotContinueStartsOverAndEndsAfterAFewTries() {
        assertThrows(IOException::class.java) { http(0).download("https://x/a.apk", file(), { false }) { _, _ -> } }
        assertEquals(5, ranges.size)
        assertFalse(file().exists())
    }

    @Test fun aRefusalIsNotTriedAgain() {
        assertThrows(IOException::class.java) { http(0, status = 404).download("https://x/a.apk", file(), { false }) { _, _ -> } }
        assertEquals(1, ranges.size)
    }
}
