package com.hitbosss.core.video

import android.media.MediaCodec
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4OrientationData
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
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.Muxer
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer

/**
 * Remux compatible con iOS (A11, se conserva de la 3.x): copia la pista de vídeo y las de audio AAC a un MP4 nuevo,
 * **descarta** las demás (AMR-NB del emulador y de algunos móviles, que iOS no reproduce) y conserva la rotación. No
 * recodifica: las muestras pasan tal cual.
 *
 * Con Media3 en Java puro (`Mp4Extractor` + `Mp4Muxer`, los mismos que usa Transformer), no con `MediaExtractor` /
 * `MediaMuxer` del sistema: así hace lo mismo en todos los móviles y se prueba en la JVM con un MP4 de verdad.
 * Bloqueante (ficheros): llamar desde un hilo de fondo.
 */
@OptIn(UnstableApi::class)
object IosCompatibleRemux {

    /** Lo que ha quedado en el fichero nuevo. */
    data class Result(val keptMimeTypes: List<String>, val droppedMimeTypes: List<String>, val rotationDegrees: Int)

    /**
     * Escribe en [output] el remux de [source] (que no se toca). Sin pista de vídeo o si no puede leer o escribir,
     * lanza [IOException] y borra [output].
     */
    @Throws(IOException::class)
    fun remux(source: File, output: File): Result {
        if (!source.exists()) throw IOException("No existe el vídeo de origen")
        output.delete()
        try {
            return FileOutputStream(output).use { stream ->
                val muxer = Mp4Muxer.Builder(stream).setSampleCopyEnabled(true).build()
                val sink = RemuxOutput(muxer)
                var closed = false
                try {
                    extract(source, sink)
                    if (!sink.started) throw IOException("El vídeo no tiene pista de vídeo")
                    closed = true
                    muxer.close()
                } finally {
                    if (!closed) runCatching { muxer.close() }
                }
                Result(sink.kept, sink.dropped, sink.rotation)
            }
        } catch (e: IOException) {
            output.delete()
            throw e
        } catch (e: Exception) {
            output.delete()
            throw IOException("Fallo al remuxar", e)
        }
    }

    /** Lee [source] entero con `Mp4Extractor` y manda cada pista y cada muestra a [output]. */
    private fun extract(source: File, output: ExtractorOutput) {
        val extractor: Extractor = Mp4Extractor(SubtitleParser.Factory.UNSUPPORTED)
        val dataSource = FileDataSource()
        val holder = PositionHolder()
        try {
            extractor.init(output)
            var position = 0L
            while (true) {
                val length = dataSource.open(DataSpec.Builder().setUri(Uri.fromFile(source)).setPosition(position).build())
                val input = DefaultExtractorInput(dataSource, position, if (length == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else position + length)
                var result = Extractor.RESULT_CONTINUE
                while (result == Extractor.RESULT_CONTINUE) result = extractor.read(input, holder)
                dataSource.close()
                if (result == Extractor.RESULT_END_OF_INPUT) break
                position = holder.position
            }
        } finally {
            runCatching { dataSource.close() }
            extractor.release()
        }
    }

    /** Recibe las pistas del extractor: al cerrar la lista crea las del muxer; cada muestra entera se escribe ya. */
    private class RemuxOutput(private val muxer: Muxer) : ExtractorOutput {
        private val tracks = mutableListOf<TrackSink>()
        val kept = mutableListOf<String>()
        val dropped = mutableListOf<String>()
        var rotation = 0
            private set
        var started = false
            private set

        override fun track(id: Int, type: Int): TrackOutput = TrackSink(muxer).also { tracks += it }

        override fun endTracks() {
            if (started) return
            val formats = tracks.mapNotNull { sink -> sink.format?.let { sink to it } }
            val video = formats.firstOrNull { MimeTypes.isVideo(it.second.sampleMimeType) } ?: return
            rotation = video.second.rotationDegrees.takeIf { it in VALID_ROTATIONS } ?: 0
            if (rotation != 0) muxer.addMetadataEntry(Mp4OrientationData(rotation))
            formats.forEach { (sink, format) ->
                val mime = format.sampleMimeType.orEmpty()
                if (MimeTypes.isVideo(mime) || mime == MimeTypes.AUDIO_AAC) {
                    sink.token = muxer.addTrack(format)
                    kept += mime
                } else {
                    dropped += mime
                }
            }
            started = true
        }

        override fun seekMap(seekMap: SeekMap) = Unit
    }

    /**
     * Una pista: junta los bytes de cada muestra y, cuando llega su `sampleMetadata`, la escribe en el muxer (si la
     * pista se queda). Solo guarda en memoria la muestra en curso.
     */
    private class TrackSink(private val muxer: Muxer) : TrackOutput {
        var format: Format? = null
        var token: Muxer.TrackToken? = null
        private var data = ByteArray(INITIAL_BUFFER)
        private var size = 0
        private val info = MediaCodec.BufferInfo()

        override fun format(format: Format) {
            this.format = format
        }

        override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int {
            ensure(length)
            val read = input.read(data, size, length)
            if (read == C.RESULT_END_OF_INPUT) {
                if (allowEndOfInput) return C.RESULT_END_OF_INPUT
                throw EOFException()
            }
            size += read
            return read
        }

        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
            ensure(length)
            data.readBytes(this.data, size, length)
            size += length
        }

        override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) {
            val start = this.size - offset - size
            val track = token
            if (track != null && start >= 0) {
                // Solo la marca de fotograma clave (C.BUFFER_FLAG_KEY_FRAME = MediaCodec.BUFFER_FLAG_KEY_FRAME).
                val keyFrame = if ((flags and C.BUFFER_FLAG_KEY_FRAME) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, size, timeUs, keyFrame)
                muxer.writeSampleData(track, ByteBuffer.wrap(data, start, size).slice(), info)
            }
            // Los bytes de después de esta muestra (si los hay) son de la siguiente.
            System.arraycopy(data, this.size - offset, data, 0, offset)
            this.size = offset
        }

        private fun ensure(extra: Int) {
            if (size + extra <= data.size) return
            data = data.copyOf(maxOf(data.size * 2, size + extra))
        }
    }

    private const val INITIAL_BUFFER = 256 * 1024
    private val VALID_ROTATIONS = setOf(0, 90, 180, 270)
}
