package com.sampraneeth.tvmakeover.data

import java.net.HttpURLConnection
import java.net.URL

/**
 * Plain HTTPS GET. Addresses carry the owner's API keys, so they are never
 * logged or shown. Any failure gives null.
 */
object Http {
    private const val MAX_BYTES = 8 * 1024 * 1024

    fun text(url: String, timeoutMs: Int = 8_000, headers: Map<String, String> = emptyMap()): String? =
        bytes(url, timeoutMs, headers)?.toString(Charsets.UTF_8)

    /** HTTP status and body (null body on failure). Status 0 means no answer at all. */
    data class Answer(val status: Int, val body: String?)

    fun fetch(url: String, timeoutMs: Int = 8_000, headers: Map<String, String> = emptyMap()): Answer = runCatching {
        require(url.startsWith("https://"))
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        val code = c.responseCode
        if (code !in 200..299) {
            runCatching { c.errorStream?.use { it.readBytes() } }
            return Answer(code, null)
        }
        val text = c.inputStream.use { it.readBytes() }.takeIf { it.size <= MAX_BYTES }?.toString(Charsets.UTF_8)
        Answer(code, text)
    }.getOrDefault(Answer(0, null))

    fun bytes(url: String, timeoutMs: Int = 8_000, headers: Map<String, String> = emptyMap()): ByteArray? = runCatching {
        require(url.startsWith("https://"))
        val c = URL(url).openConnection() as HttpURLConnection
        // No disconnect(): reading each answer to the end and closing it lets the
        // connection be reused, which saves a TLS handshake per request.
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.instanceFollowRedirects = true
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (c.responseCode !in 200..299) {
            runCatching { c.errorStream?.use { it.readBytes() } }
            return null
        }
        run {
            c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_BYTES) return null
                }
                out.toByteArray()
            }
        }
    }.getOrNull()
}
