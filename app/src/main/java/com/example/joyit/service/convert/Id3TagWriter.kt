package com.example.joyit.service.convert

import java.io.ByteArrayOutputStream

/**
 * Writes an ID3v2.3 metadata header (UTF-16 text frames + JPEG APIC cover art)
 * so exported MP3 files display title, artist, album, and cover art across system players.
 */
object Id3TagWriter {

    fun buildTag(
        title: String,
        artist: String?,
        album: String?,
        coverJpeg: ByteArray?,
    ): ByteArray {
        val frames = ByteArrayOutputStream()
        writeTextFrame(frames, "TIT2", title)
        artist?.takeIf { it.isNotBlank() }?.let { writeTextFrame(frames, "TPE1", it) }
        album?.takeIf { it.isNotBlank() }?.let { writeTextFrame(frames, "TALB", it) }
        coverJpeg?.takeIf { it.isNotEmpty() }?.let { writeApicFrame(frames, it) }

        val frameBytes = frames.toByteArray()
        if (frameBytes.isEmpty()) return ByteArray(0)

        val size = frameBytes.size
        val out = ByteArrayOutputStream(10 + size)
        // ID3v2.3 header
        out.write('I'.code)
        out.write('D'.code)
        out.write('3'.code)
        out.write(0x03) // major version 3
        out.write(0x00) // revision 0
        out.write(0x00) // flags
        // 28-bit syncsafe integer size
        out.write((size ushr 21) and 0x7F)
        out.write((size ushr 14) and 0x7F)
        out.write((size ushr 7) and 0x7F)
        out.write(size and 0x7F)
        out.write(frameBytes)
        return out.toByteArray()
    }

    private fun writeTextFrame(out: ByteArrayOutputStream, frameId: String, text: String) {
        if (text.isBlank()) return
        val utf16 = text.toByteArray(Charsets.UTF_16LE)
        // 1 byte encoding (0x01 = UTF-16 with BOM) + 2 byte LE BOM + text bytes
        val payloadSize = 1 + 2 + utf16.size
        writeFrameHeader(out, frameId, payloadSize)
        out.write(0x01)
        out.write(0xFF)
        out.write(0xFE)
        out.write(utf16)
    }

    private fun writeApicFrame(out: ByteArrayOutputStream, jpegBytes: ByteArray) {
        val mime = "image/jpeg".toByteArray(Charsets.ISO_8859_1)
        // encoding(1) + mime + null(1) + picType(1) + descNull(1) + image bytes
        val payloadSize = 1 + mime.size + 1 + 1 + 1 + jpegBytes.size
        writeFrameHeader(out, "APIC", payloadSize)
        out.write(0x00) // ISO-8859-1
        out.write(mime)
        out.write(0x00) // mime terminator
        out.write(0x03) // Cover (front)
        out.write(0x00) // empty description terminator
        out.write(jpegBytes)
    }

    private fun writeFrameHeader(out: ByteArrayOutputStream, frameId: String, payloadSize: Int) {
        require(frameId.length == 4) { "Invalid ID3 frame id: $frameId" }
        for (i in 0 until 4) {
            out.write(frameId[i].code)
        }
        // ID3v2.3 uses standard 32-bit big-endian frame sizes
        out.write((payloadSize ushr 24) and 0xFF)
        out.write((payloadSize ushr 16) and 0xFF)
        out.write((payloadSize ushr 8) and 0xFF)
        out.write(payloadSize and 0xFF)
        // Flags
        out.write(0x00)
        out.write(0x00)
    }
}