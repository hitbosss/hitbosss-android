package com.hitbosss.core.upload

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Almacén de los Hits que aún no ha publicado el servidor (A10): `filesDir/pending/<clientHitId>/{video.mp4,
 * meta.json}` (nunca `cacheDir`, que el sistema vacía). El `meta.json` se escribe siempre en un temporal y se
 * renombra encima (atómico): un proceso que muere a mitad deja un temporal huérfano, nunca un `meta` roto.
 * Nada aquí borra un vídeo salvo [deleteVideo]/[delete], que solo llaman la publicación y el «Borrar» del usuario.
 */
@Singleton
class PendingHitStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val root = File(context.filesDir, DIR)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    private val changes = MutableStateFlow(0L)

    /** Unix s; se cambia en los tests. */
    internal var clock: () -> Long = { System.currentTimeMillis() / 1000 }

    fun dir(clientHitId: String): File = File(root, clientHitId)

    fun videoFile(clientHitId: String): File = File(dir(clientHitId), VIDEO)

    /**
     * Guarda un Hit nuevo moviendo [video] dentro del almacén (sin ventana de pérdida: ver [moveVideo]) y después su
     * `meta`. Si ya existía, se sobrescribe el `meta` y se conserva el vídeo que hubiera si [video] no existe.
     */
    @Synchronized
    @Throws(IOException::class)
    fun create(hit: PendingHit, video: File) {
        val dest = videoFile(hit.clientHitId)
        dest.parentFile?.mkdirs()
        if (video.exists()) moveVideo(video, dest)
        else if (!dest.exists()) throw IOException("No hay vídeo para ${hit.clientHitId}")
        writeMeta(hit)
        changes.update { it + 1 }
    }

    /** Escribe (o reescribe) el `meta` de un Hit que ya está en el almacén. */
    @Synchronized
    @Throws(IOException::class)
    fun save(hit: PendingHit) {
        writeMeta(hit.copy(updatedAt = clock()))
        changes.update { it + 1 }
    }

    /** Aplica [transform] al `meta` y lo guarda. `null` si el Hit no existe. */
    @Synchronized
    @Throws(IOException::class)
    fun update(clientHitId: String, transform: (PendingHit) -> PendingHit): PendingHit? {
        val current = get(clientHitId) ?: return null
        val next = transform(current).copy(clientHitId = clientHitId, uid = current.uid, updatedAt = clock())
        writeMeta(next)
        changes.update { it + 1 }
        return next
    }

    @Synchronized
    fun get(clientHitId: String): PendingHit? = readMeta(dir(clientHitId))

    /** Los Hits de [uid], el más reciente primero. Los de otra cuenta no salen nunca. */
    @Synchronized
    fun list(uid: String): List<PendingHit> =
        (root.listFiles { f -> f.isDirectory } ?: emptyArray())
            .mapNotNull { readMeta(it) }
            .filter { it.uid == uid }
            .sortedByDescending { it.createdAt }

    /** [list] que se vuelve a emitir con cada escritura. */
    fun observe(uid: String): Flow<List<PendingHit>> =
        changes.map { list(uid) }.distinctUntilChanged().flowOn(Dispatchers.IO)

    /** Borra solo el vídeo (Hit publicado: el `meta` se queda hasta que el usuario ve «Hit publicado»). */
    @Synchronized
    fun deleteVideo(clientHitId: String) {
        videoFile(clientHitId).delete()
        changes.update { it + 1 }
    }

    /** Borra vídeo y `meta` (publicado y visto, o «Borrar» del usuario). */
    @Synchronized
    fun delete(clientHitId: String) {
        dir(clientHitId).deleteRecursively()
        changes.update { it + 1 }
    }

    private fun readMeta(dir: File): PendingHit? {
        val meta = File(dir, META)
        if (!meta.exists()) return null
        // Un `meta` ilegible no se borra (el vídeo sigue ahí); simplemente no se lista.
        return runCatching { json.decodeFromString(PendingHit.serializer(), meta.readText()) }.getOrNull()
    }

    private fun writeMeta(hit: PendingHit) {
        val dir = dir(hit.clientHitId).apply { mkdirs() }
        val tmp = File(dir, META_TMP)
        FileOutputStream(tmp).use { out ->
            out.write(json.encodeToString(PendingHit.serializer(), hit).toByteArray())
            out.fd.sync()
        }
        Files.move(
            tmp.toPath(),
            File(dir, META).toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    companion object {
        const val DIR = "pending"
        const val VIDEO = "video.mp4"
        const val META = "meta.json"
        private const val META_TMP = "meta.json.tmp"
        private const val VIDEO_TMP = "video.mp4.tmp"

        /**
         * Mueve un vídeo con `rename` (atómico en el mismo sistema de ficheros, que es el caso de `filesDir`). Si el
         * sistema no lo permite, copia a un temporal junto al destino, lo renombra y **solo entonces** borra el
         * original: en ningún instante deja de haber un vídeo completo.
         */
        @Throws(IOException::class)
        fun moveVideo(source: File, dest: File) {
            dest.parentFile?.mkdirs()
            if (source.renameTo(dest)) return
            val tmp = File(dest.parentFile, VIDEO_TMP)
            FileOutputStream(tmp).use { out ->
                source.inputStream().use { it.copyTo(out) }
                out.fd.sync()
            }
            if (tmp.length() != source.length()) {
                tmp.delete()
                throw IOException("Copia incompleta de ${source.name}")
            }
            Files.move(tmp.toPath(), dest.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            source.delete()
        }
    }
}
