package com.hitbosss.presentation.feature.hit

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.PendingTrim
import com.hitbosss.core.upload.VideoExporter
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.core.video.VideoTrimmer
import com.hitbosss.domain.usecase.EditHitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

data class EditVideoUiState(
    val frames: List<Bitmap> = emptyList(),
    val isPreparing: Boolean = false,   // recortando/exportando (overlay "Preparando HIT…")
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val editSuccess: Boolean = false,   // edición de un HIT ya subido completada
    val error: String? = null,
    val downloadSuccess: Boolean = false,
    val downloadError: Boolean = false,
)

/**
 * "Divide el vídeo en dos partes" de la 3.x, solo para **editar un HIT ya subido** (desde el perfil de la 3.x, hasta
 * que lo sustituya su área): genera las miniaturas, recorta y exporta con las piezas de `core/video` (las mismas que la
 * subida 4.0) y envía el nuevo performedAt (y el vídeo si se recorta). La subida de Hits nuevos es Revisar Hit (F5.5).
 */
@HiltViewModel
class EditVideoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val editHitUseCase: EditHitUseCase,
    private val refreshCoordinator: RefreshCoordinator,
    private val exporter: VideoExporter,
    private val trimmer: VideoTrimmer,
    private val inspector: VideoInspector,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val videoPath: String = savedStateHandle.get<String>("video").orEmpty()

    // Contexto: "edit{hitId}@{performedAt}" (editar uno subido).
    private val uploadContext: String = savedStateHandle.get<String>("context").orEmpty()

    private val remoteHitId: Int? = uploadContext.removePrefix("edit").substringBefore('@').toIntOrNull()

    /** El performedAt actual del HIT: preposiciona el pin. */
    val initialPinSec: Double = uploadContext.substringAfter('@', "0").toDoubleOrNull() ?: 0.0

    private var uploadJob: Job? = null

    private val _state = MutableStateFlow(EditVideoUiState())
    val state: StateFlow<EditVideoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val frames = withContext(Dispatchers.IO) {
                inspector.frames(File(videoPath), FRAME_COUNT, FRAME_W, FRAME_H)
            }
            _state.update { it.copy(frames = frames) }
        }
    }

    /**
     * Edita un HIT ya subido (1:1 con iOS): si no se recorta el vídeo, solo se envía el nuevo
     * performedAt; si se recorta, se exporta el vídeo recortado y se envía también.
     */
    fun editHit(startSec: Double, endSec: Double, pinSec: Double, durationSec: Double) {
        if (_state.value.isUploading || _state.value.isPreparing) return
        val hitId = remoteHitId ?: run {
            _state.update { it.copy(error = context.getString(R.string.err_identify_hit)) }
            return
        }
        val performedAt = (pinSec - startSec).coerceAtLeast(0.0)
        val isTrimmed = startSec > TRIM_EPSILON || endSec < durationSec - TRIM_EPSILON
        uploadJob = viewModelScope.launch {
            _state.update { it.copy(isPreparing = true, error = null) }
            val videoFile: File? = if (isTrimmed) {
                val out = File(context.cacheDir, "edit_${System.currentTimeMillis()}.mp4")
                try {
                    exporter.export(File(videoPath), PendingTrim(startSec, endSec), out)
                    out
                } catch (e: IOException) {
                    _state.update { it.copy(isPreparing = false, error = context.getString(R.string.err_edit_hit)) }
                    return@launch
                }
            } else {
                null
            }
            _state.update { it.copy(isPreparing = false, isUploading = true, progress = 0f) }
            var lastPct = -1
            editHitUseCase(
                hitId = hitId,
                performedAt = performedAt,
                videoFile = videoFile,
                onProgress = { p ->
                    val pct = (p * 100).toInt()
                    if (pct != lastPct) { lastPct = pct; _state.update { it.copy(progress = p) } }
                },
            ).onSuccess {
                // Editar un HIT afecta a ranking + perfil.
                refreshCoordinator.onHitUploaded()
                _state.update { it.copy(isUploading = false, progress = 1f, editSuccess = true) }
            }.onFailure {
                _state.update { it.copy(isUploading = false, error = context.getString(R.string.err_edit_hit)) }
            }
            videoFile?.delete()
        }
    }

    /** Cancelar la edición en curso: no se envía nada. */
    fun cancelUpload() {
        uploadJob?.cancel()
        _state.update { it.copy(isUploading = false, isPreparing = false, progress = 0f) }
    }

    fun clearError() = _state.update { it.copy(error = null) }
    fun clearDownloadSuccess() = _state.update { it.copy(downloadSuccess = false) }
    fun clearDownloadError() = _state.update { it.copy(downloadError = false) }

    /** Descarga a la galería el vídeo recortado [start, end] (icono descargar, igual que iOS). */
    fun download(startSec: Double, endSec: Double) {
        if (_state.value.isPreparing || _state.value.isUploading) return
        viewModelScope.launch {
            _state.update { it.copy(isPreparing = true) }
            val out = File(context.cacheDir, "download_${System.currentTimeMillis()}.mp4")
            val ok = try {
                trimmer.trim(File(videoPath), startSec, endSec, out)
                withContext(Dispatchers.IO) { saveToGallery(out) }
            } catch (e: IOException) {
                false
            } finally {
                out.delete()
            }
            _state.update { it.copy(isPreparing = false, downloadSuccess = ok, downloadError = !ok) }
        }
    }

    private fun saveToGallery(file: File): Boolean = runCatching {
        val name = "HitBosss_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, name)
                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "Movies/HitBosss")
                put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MOVIES)
            val dst = File(dir, name)
            file.copyTo(dst, overwrite = true)
            android.media.MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), arrayOf("video/mp4"), null)
            true
        }
    }.getOrDefault(false)

    private companion object {
        const val FRAME_COUNT = 8

        /** Menos de esto en un extremo no cuenta como recorte (s). */
        const val TRIM_EPSILON = 0.05
        const val FRAME_W = 120
        const val FRAME_H = 200
    }
}
