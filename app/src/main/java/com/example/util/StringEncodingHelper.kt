package com.example.util

import android.content.Context
import java.io.*
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * CODEBOOK 5: CHARACTER ENCODING FIXES & I/O BALANCING
 * Resolves byte-to-string corruption, text encoding mismatch, and UTF-8 enforcement.
 */
object StringEncodingHelper {

    private val UTF8: Charset = StandardCharsets.UTF_8

    // =========================================================================
    // 1. STREAM ENCODING ENFORCEMENT: Enforce strict UTF-8 conversion
    // =========================================================================

    /**
     * Safely write a String to a local file, explicitly forcing UTF-8 encoding.
     * Optionally prefixes with a UTF-8 BOM (\uFEFF) for compatibility with Excel of older systems.
     */
    fun writeTextUtf8(file: File, text: String, includeBom: Boolean = false) {
        FileOutputStream(file).use { fos ->
            BufferedOutputStream(fos).use { bos ->
                if (includeBom) {
                    // Write UTF-8 Byte Order Mark (BOM): 0xEF, 0xBB, 0xBF
                    bos.write(0xEF)
                    bos.write(0xBB)
                    bos.write(0xBF)
                }
                val bytes = text.toByteArray(UTF8)
                bos.write(bytes)
                bos.flush()
            }
        }
    }

    /**
     * Safely reads text from a local file, forcing standard UTF-8 decoding.
     */
    fun readTextUtf8(file: File): String {
        return FileInputStream(file).use { fis ->
            readStreamUtf8(fis)
        }
    }

    /**
     * Safely reads text from an input stream using standard UTF-8 decoding with buffer.
     */
    fun readStreamUtf8(inputStream: InputStream): String {
        val reader = BufferedReader(InputStreamReader(inputStream, UTF8))
        return reader.use { it.readText() }
    }

    // =========================================================================
    // 2. PDF ENGINE FONT AND TEXT BINDING: Safely encode and sanitize multi-byte symbols
    // =========================================================================

    /**
     * Safely cleans and sanitizes strings to prevent misrepresentation on canvasses or PDF files.
     * Restores garbled characters like "â‚¹" to "₹".
     */
    fun sanitizeForPdf(text: String?): String {
        if (text == null) return ""
        
        // 1. Repair common UTF-8 represented as ISO-8859-1 or Windows-1252 corruption
        var cleaned = text
        if (cleaned.contains("â‚¹") || cleaned.contains("â")) {
            try {
                // If it was wrongly decoded as ISO_8859_1, convert back to bytes and re-interpret as UTF-8
                val rawBytes = cleaned.toByteArray(StandardCharsets.ISO_8859_1)
                val repaired = String(rawBytes, UTF8)
                if (repaired.contains("₹") || !repaired.contains("â")) {
                    cleaned = repaired
                }
            } catch (e: Exception) {
                // Fail-safe manual string sequence mapping
            }
        }

        // Direct substitutions for multi-byte Unicode string corruption fallback
        return cleaned
            .replace("â‚¹", "₹")
            .replace("â??", "₹")
            .replace("\u00E2\u201A\u00B9", "₹") // Unicode escaped version of â‚¹
            .replace("\u00E2\u0082\u00B9", "₹") // UTF-8 byte sequence
    }

    // =========================================================================
    // 3. CLIENT-SIDE NETWORK CONTEXT: Network Interceptor and Announcement Helper
    // =========================================================================

    /**
     * Formats headers or enforces OkHttp builder configurations to declare payload encoding clearly.
     */
    fun getUtf8JsonMediaType(): String {
        return "application/json; charset=utf-8"
    }

    /**
     * Utility method demonstrating how network interceptors ensure payloads are UTF-8.
     */
    fun configureNetworkRequest(connection: java.net.HttpURLConnection) {
        connection.setRequestProperty("Content-Type", getUtf8JsonMediaType())
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Accept-Charset", "UTF-8")
    }

    // =========================================================================
    // 4. DATABASE COLLECTION HANDLER: Local database integrity verification
    // =========================================================================

    /**
     * Ensures all text elements inserted into the SQL/Room database are checked for encoding errors 
     * before saving, preventing corrupted symbol characters from persisting.
     */
    fun prepareForDatabase(text: String?): String {
        if (text == null) return ""
        return sanitizeForPdf(text).trim()
    }
}
