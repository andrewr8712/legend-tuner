package dev.legendtuner.app.data

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * TICKET-0019: a ~20 MB config used to kill the process with OutOfMemoryError. These tests
 * pin the guard so it cannot be removed silently — the failure they describe is a crash, so
 * nothing else in the suite would notice.
 */
class DocumentSizeTest {

    @Test
    fun readsAFileThatFits() {
        val data = ByteArray(1024) { 7 }
        val out = ByteArrayInputStream(data).readBounded(limit = 1024)
        assertEquals(1024, out.size)
        assertTrue(out.all { it == 7.toByte() })
    }

    @Test
    fun refusesInsteadOfGrowingPastTheLimit() {
        val data = ByteArray(4096) { 1 }
        try {
            ByteArrayInputStream(data).readBounded(limit = 1024)
            fail("expected DocumentTooLargeException")
        } catch (e: DocumentTooLargeException) {
            val message = e.message.orEmpty()
            assertTrue("the message should name the size it saw: $message", message.contains("4 KB"))
            assertTrue("the message should name the limit: $message", message.contains("1 KB"))
        }
    }

    @Test
    fun parserRefusesAnOversizedArray() {
        // Covers callers that hand bytes straight to the parser (backups, the raw-XML buffer)
        // and never go through a bounded read.
        try {
            ConfigDocument.parse(ByteArray(2048) { 32 }, maxBytes = 1024)
            fail("expected DocumentTooLargeException")
        } catch (expected: DocumentTooLargeException) {
            assertTrue(expected.bytes >= 2048)
        }
    }

    @Test
    fun describesSizesInReadableUnits() {
        assertEquals("512 bytes", DocumentSize.describe(512))
        assertEquals("1 KB", DocumentSize.describe(1024))
        assertEquals("10.0 MB", DocumentSize.describe(10L * 1024 * 1024))
    }
}
