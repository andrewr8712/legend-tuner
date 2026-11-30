package dev.legendtuner.app.data

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale

/**
 * The size ceiling for a config file (TICKET-0019).
 *
 * A real Feral config is ~45 KB. The DOM parse in [ConfigDocument] needs roughly an order of
 * magnitude more heap than the file itself, and a ~20 MB input exhausted the heap on the
 * TB520FU and killed the process with `OutOfMemoryError` — no dialog, no message, just a dead
 * window. Measured on 2026-12-01: 15.6 MB imported fine, 22.7 MB and 92.1 MB died.
 *
 * 10 MB is ~200x the largest real config and leaves margin for a device with a smaller heap.
 * The point is not to pick a perfect number; it is that exceeding it produces a sentence
 * instead of a crash.
 */
object DocumentSize {
    const val MAX_BYTES: Long = 10L * 1024 * 1024

    fun describe(bytes: Long): String = when {
        bytes >= 1024L * 1024 -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.ROOT, "%.0f KB", bytes / 1024.0)
        else -> "$bytes bytes"
    }
}

class DocumentTooLargeException(
    val bytes: Long,
    val limit: Long = DocumentSize.MAX_BYTES
) : Exception(
    "This file is ${DocumentSize.describe(bytes)}; Config Tuner opens config files up to " +
        "${DocumentSize.describe(limit)}."
)

/**
 * Read at most [limit] bytes, refusing *before* the array can grow past it.
 *
 * `readBytes()` allocates the whole file first, so the size check has to live inside the
 * read: a 92 MB selection was enough to kill the process before any check could run.
 */
fun InputStream.readBounded(limit: Long = DocumentSize.MAX_BYTES): ByteArray {
    require(limit > 0) { "limit must be positive" }
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        total += read
        if (total > limit) throw DocumentTooLargeException(total, limit)
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
