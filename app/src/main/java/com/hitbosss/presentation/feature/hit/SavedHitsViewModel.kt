package com.hitbosss.presentation.feature.hit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.upload.LegacyUploadBridge
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.domain.model.Exercise
import com.hitbosss.domain.model.SavedHit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class SavedHitsUiState(
    val hits: List<SavedHit> = emptyList(),
    val selectedId: String? = null,
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val error: Boolean = false,
    val deleteTarget: SavedHit? = null,
)

/**
 * Pantalla "HITS guardados" (3.x): lista, borra y sube los HITs guardados localmente. Desde F5.2b, «Subir»
 * pasa el HIT a Hits pendientes (4.0) y lo encola en WorkManager ([LegacyUploadBridge]); aquí solo se ve el
 * progreso de la subida en curso. La sustituye «Hits pendientes» (F5.7).
 */
@HiltViewModel
class SavedHitsViewModel @Inject constructor(
    private val store: SavedHitStore,
    private val legacyUpload: LegacyUploadBridge,
) : ViewModel() {

    private val _state = MutableStateFlow(SavedHitsUiState())
    val state: StateFlow<SavedHitsUiState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            legacyUpload.runningProgress.collect { progress ->
                _state.update { it.copy(isUploading = progress != null, progress = progress ?: 0f) }
            }
        }
    }

    fun load() {
        val hits = store.getAll().sortedByDescending { it.createdAt }
        _state.update { it.copy(hits = hits, selectedId = it.selectedId?.takeIf { id -> hits.any { h -> h.id == id } }) }
    }

    fun select(id: String) = _state.update { it.copy(selectedId = if (it.selectedId == id) null else id) }

    /** URI del vídeo local guardado (para "Ver HIT"), o null si no existe el fichero. */
    fun videoUri(hit: SavedHit): String? =
        store.videoFile(hit).takeIf { it.exists() }?.let { android.net.Uri.fromFile(it).toString() }

    fun showError() = _state.update { it.copy(error = true) }

    fun askDelete(hit: SavedHit) = _state.update { it.copy(deleteTarget = hit) }
    fun dismissDelete() = _state.update { it.copy(deleteTarget = null) }
    fun confirmDelete() {
        _state.value.deleteTarget?.let { store.delete(it.id) }
        _state.update { it.copy(deleteTarget = null) }
        load()
    }

    fun uploadSelected() {
        val hit = _state.value.hits.firstOrNull { it.id == _state.value.selectedId } ?: return
        viewModelScope.launch {
            val queued = withContext(Dispatchers.IO) { runCatching { legacyUpload.uploadSaved(hit) } }
            // Encolado: sale de esta lista (está en Hits pendientes); si no se pudo, sigue aquí.
            load()
            _state.update { it.copy(selectedId = null, error = queued.isFailure) }
        }
    }

    fun dismissError() = _state.update { it.copy(error = false) }

    fun exerciseTitle(apiValue: String): String =
        Exercise.entries.firstOrNull { it.apiValue.equals(apiValue, true) }?.title ?: apiValue
}
