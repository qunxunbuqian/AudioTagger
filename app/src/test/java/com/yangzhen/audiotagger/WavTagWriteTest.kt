package com.yangzhen.audiotagger

import com.yangzhen.audiotagger.audio.MusicTagWriter
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WavTagWriteTest {

    @Test
    fun writesArtistAlbumTitleAndCoverToWav() {
        MusicTagWriter.configureLogging()
        val file = File.createTempFile("audiotagger-wav-", ".wav").apply { deleteOnExit() }
        writeSilentWav(file)

        val cover = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val outcome = MusicTagWriter.write(
            file = file,
            artist = "测试歌手",
            album = "测试专辑",
            title = "测试歌名",
            coverJpeg = cover,
            writeTitle = true,
            writeAlbum = true,
            skipIfDone = false,
        )

        assertEquals(MusicTagWriter.Status.SUCCESS, outcome.status)
        val tag = AudioFileIO.read(file).tag
        assertEquals("测试歌手", tag.getFirst(FieldKey.ARTIST))
        assertEquals("测试歌手", tag.getFirst(FieldKey.ALBUM_ARTIST))
        assertEquals("测试专辑", tag.getFirst(FieldKey.ALBUM))
        assertEquals("测试歌名", tag.getFirst(FieldKey.TITLE))
        assertNotNull(tag.getFirstArtwork())

        val bytes = file.readBytes()
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.ISO_8859_1))
        assertEquals("WAVE", String(bytes, 8, 4, Charsets.ISO_8859_1))
        val info = String(bytes, Charsets.ISO_8859_1)
        assertTrue(info.contains("IART"))
        assertTrue(info.contains("IPRD"))
        assertTrue(info.contains("INAM"))
    }

    @Test
    fun keepsExistingAlbumAndTitleWhenWritingThemIsDisabled() {
        MusicTagWriter.configureLogging()
        val file = File.createTempFile("audiotagger-wav-info-", ".wav").apply { deleteOnExit() }
        writeSilentWav(
            file,
            mapOf(
                "IART" to "原歌手",
                "IPRD" to "原专辑",
                "INAM" to "原歌名",
            ),
        )

        val outcome = MusicTagWriter.write(
            file = file,
            artist = "新歌手",
            album = "新专辑",
            title = "新歌名",
            coverJpeg = null,
            writeTitle = false,
            writeAlbum = false,
            skipIfDone = false,
        )

        assertEquals(outcome.message, MusicTagWriter.Status.SUCCESS, outcome.status)
        val tag = AudioFileIO.read(file).tag
        assertEquals("新歌手", tag.getFirst(FieldKey.ARTIST))
        assertEquals("原专辑", tag.getFirst(FieldKey.ALBUM))
        assertEquals("原歌名", tag.getFirst(FieldKey.TITLE))
        val info = String(file.readBytes(), Charsets.UTF_8)
        assertTrue(info.contains("原专辑"))
        assertTrue(info.contains("原歌名"))
    }

    @Test
    fun writesInfoOnlyWavAndSyncsBothHeaderSets() {
        MusicTagWriter.configureLogging()
        val file = File.createTempFile("audiotagger-wav-sync-", ".wav").apply { deleteOnExit() }
        writeSilentWav(file, mapOf("IART" to "原歌手"))

        val outcome = MusicTagWriter.write(
            file = file,
            artist = "同步歌手",
            album = "同步专辑",
            title = "同步歌名",
            coverJpeg = null,
            writeTitle = true,
            writeAlbum = true,
            skipIfDone = false,
        )

        assertEquals(MusicTagWriter.Status.SUCCESS, outcome.status)
        val tag = AudioFileIO.read(file).tag
        assertEquals("同步歌手", tag.getFirst(FieldKey.ARTIST))
        assertEquals("同步专辑", tag.getFirst(FieldKey.ALBUM))
        assertEquals("同步歌名", tag.getFirst(FieldKey.TITLE))
        val info = String(file.readBytes(), Charsets.ISO_8859_1)
        assertTrue(info.contains("IART"))
        assertTrue(info.contains("IPRD"))
        assertTrue(info.contains("INAM"))
    }

    private fun writeSilentWav(file: File, info: Map<String, String> = emptyMap()) {
        val sampleRate = 44_100
        val channels = 1
        val bitsPerSample = 16
        val dataSize = sampleRate * 2 / 20
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8

        val infoItems = info.map { (id, value) ->
            val bytes = value.toByteArray(Charsets.UTF_8) + byteArrayOf(0)
            Triple(id, bytes, bytes.size % 2)
        }
        val infoSize = if (infoItems.isEmpty()) 0 else 4 + infoItems.sumOf { 8 + it.second.size + it.third }

        file.outputStream().buffered().use { out ->
            fun ascii(value: String) = out.write(value.toByteArray(Charsets.US_ASCII))
            fun le16(value: Int) {
                out.write(value and 0xFF)
                out.write((value ushr 8) and 0xFF)
            }
            fun le32(value: Int) {
                out.write(value and 0xFF)
                out.write((value ushr 8) and 0xFF)
                out.write((value ushr 16) and 0xFF)
                out.write((value ushr 24) and 0xFF)
            }

            ascii("RIFF")
            val infoChunkSize = if (infoSize > 0) 8 + infoSize else 0
            le32(4 + 8 + 16 + infoChunkSize + 8 + dataSize)
            ascii("WAVE")
            ascii("fmt ")
            le32(16)
            le16(1)
            le16(channels)
            le32(sampleRate)
            le32(byteRate)
            le16(blockAlign)
            le16(bitsPerSample)
            if (infoItems.isNotEmpty()) {
                ascii("LIST")
                le32(infoSize)
                ascii("INFO")
                for ((id, bytes, padding) in infoItems) {
                    ascii(id)
                    le32(bytes.size)
                    out.write(bytes)
                    if (padding > 0) out.write(0)
                }
            }
            ascii("data")
            le32(dataSize)
            repeat(dataSize) { out.write(0) }
        }
    }
}