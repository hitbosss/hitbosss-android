package com.hitbosss.presentation.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.upload.LegacyUploadBridge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Progreso (0–1) de la subida en curso para el banner de la 3.x, `null` si no hay ninguna. Hasta F5.6. */
@HiltViewModel
class UploadBannerViewModel @Inject constructor(
    legacyUpload: LegacyUploadBridge,
) : ViewModel() {
    val progress: StateFlow<Float?> =
        legacyUpload.runningProgress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
