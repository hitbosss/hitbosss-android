package com.hitbosss.core.video

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.FileDataSource
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.text.SubtitleParser
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * Remux compatible con iOS (A11) sobre un MP4 de verdad: `src/test/resources/video/rot90_aac_amr.mp4` (1 s, H.264
 * 128 × 72 con rotación de 90°, una pista AAC y una AMR-NB; hecho con ffmpeg: `testsrc` + `sine` + AMR en silencio,
 * `-noautorotate -display_rotation -90`, contenedor `3gp` con marca `mp42`, como los de `MediaRecorder` con AMR). El
 * resultado se vuelve a leer con `Mp4Extractor`.
 */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class IosCompatibleRemuxTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun source(): File {
        val file = tmp.newFile("source.mp4")
        javaClass.classLoader!!.getResourceAsStream("video/rot90_aac_amr.mp4")!!.use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        return file
    }

    @Test
    fun `quita la pista AMR, deja el video y el AAC y conserva la rotacion`() {
        val source = source()
        val before = read(source)
        assertEquals(listOf(MimeTypes.VIDEO_H264, MimeTypes.AUDIO_AAC, MimeTypes.AUDIO_AMR_NB), before.map { it.mime })
        assertEquals(90, before.first().rotation)
        val output = File(tmp.root, "out.mp4")

        val result = IosCompatibleRemux.remux(source, output)

        assertEquals(listOf(MimeTypes.VIDEO_H264, MimeTypes.AUDIO_AAC), result.keptMimeTypes)
        assertEquals(listOf(MimeTypes.AUDIO_AMR_NB), result.droppedMimeTypes)
        assertEquals(90, result.rotationDegrees)
        val after = read(output)
        assertEquals(listOf(MimeTypes.VIDEO_H264, MimeTypes.AUDIO_AAC), after.map { it.mime })
        assertEquals(90, after.first().rotation)
        // Las muestras pasan todas, sin recodificar.
        assertEquals(before.take(2).map { it.samples to it.bytes }, after.map { it.samples to it.bytes })
        assertEquals(before[0].keyFrames, after[0].keyFrames)
        assertEquals(before[0].width to before[0].height, after[0].width to after[0].height)
    }

    @Test
    fun `no toca el original`() {
        val source = source()
        val bytes = source.readBytes()

        IosCompatibleRemux.remux(source, File(tmp.root, "out.mp4"))

        assertTrue(bytes.contentEquals(source.readBytes()))
    }

    @Test
    fun `sin video o con un fichero que no es un mp4 lanza IOException y no deja salida`() {
        val notVideo = tmp.newFile("roto.mp4").apply { writeBytes(ByteArray(2048) { (it % 11).toByte() }) }
        val output = File(tmp.root, "out.mp4")

        try {
            IosCompatibleRemux.remux(notVideo, output)
            fail("debía lanzar")
        } catch (e: IOException) {
            // esperado
        }

        assertFalse(output.exists())
    }

    @Test
    fun `un origen que no existe lanza IOException`() {
        try {
            IosCompatibleRemux.remux(File(tmp.root, "no.mp4"), File(tmp.root, "out.mp4"))
            fail("debía lanzar")
        } catch (e: IOException) {
            // esperado
        }
    }

    private data class TrackInfo(
        val mime: String?,
        val rotation: Int,
        val width: Int,
        val height: Int,
        val samples: Int,
        val keyFrames: Int,
        val bytes: Long,
    )

    /** Lee un MP4 entero con `Mp4Extractor`: pistas (en orden), rotación y cuenta de muestras. */
    private fun read(file: File): List<TrackInfo> {
        val tracks = mutableListOf<CountingTrack>()
        val output = object : ExtractorOutput {
            override fun track(id: Int, type: Int): TrackOutput = CountingTrack().also { tracks += it }
            override fun endTracks() = Unit
            override fun seekMap(seekMap: SeekMap) = Unit
        }
        val extractor = Mp4Extractor(SubtitleParser.Factory.UNSUPPORTED)
        extractor.init(output)
        val dataSource = FileDataSource()
        val holder = PositionHolder()
        var position = 0L
        while (true) {
            val length = dataSource.open(DataSpec.Builder().setUri(Uri.fromFile(file)).setPosition(position).build())
            val input = DefaultExtractorInput(dataSource, position, position + length)
            var result = Extractor.RESULT_CONTINUE
            while (result == Extractor.RESULT_CONTINUE) result = extractor.read(input, holder)
            dataSource.close()
            if (result == Extractor.RESULT_END_OF_INPUT) break
            position = holder.position
        }
        extractor.release()
        return tracks.map {
            val f = it.format
            TrackInfo(f?.sampleMimeType, f?.rotationDegrees ?: 0, f?.width ?: 0, f?.height ?: 0, it.samples, it.keyFrames, it.bytes)
        }
    }

    private class CountingTrack : TrackOutput {
        var format: Format? = null
        var samples = 0
        var keyFrames = 0
        var bytes = 0L
        private val scratch = ByteArray(64 * 1024)

        override fun format(format: Format) {
            this.format = format
        }

        override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int {
            val read = input.read(scratch, 0, minOf(length, scratch.size))
            if (read == C.RESULT_END_OF_INPUT && allowEndOfInput) return C.RESULT_END_OF_INPUT
            return read
        }

        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
            data.skipBytes(length)
        }

        override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) {
            samples++
            bytes += size
            if (flags and C.BUFFER_FLAG_KEY_FRAME != 0) keyFrames++
        }
    }
}
