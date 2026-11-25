package com.hitbosss.presentation.feature.settings

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lo que pinta la guía de un ejercicio (SET-07.2): su contenido, el sistema de medida (columna KG o LB) y el género de
 * la tabla de umbrales; [videoOpen] = reproductor a pantalla completa encima.
 */
data class ExerciseGuideUiState(
    val guide: ExerciseGuide,
    val system: MeasureSystem = MeasureSystem.Metric,
    val gender: Gender = Gender.Male,
    val videoOpen: Boolean = false,
) {
    /** Filas de la tabla: el nivel, el rango de peso en el sistema del usuario y el de HitPoints, como el Figma. */
    val rows: List<GuideThresholdRow>
        get() = guide.thresholds.rows(gender).map {
            GuideThresholdRow(it.level, thresholdRange(it.weight(system)), thresholdRange(it.points))
        }
}

data class GuideThresholdRow(val level: ThresholdLevel, val weight: String, val points: String)

sealed interface ExerciseGuideAction {
    data class SelectGender(val gender: Gender) : ExerciseGuideAction
    data object OpenVideo : ExerciseGuideAction
    data object CloseVideo : ExerciseGuideAction
}

/**
 * Guía de un ejercicio (SET-07.2). El contenido es estático; de la ficha (`GET personalInformation`) se toman el sistema
 * de medida (la columna de peso) y el género, que es la opción inicial del Segmented (propuesta de la spec; el Figma
 * pinta Masculino). Sin ficha (sin red, sin sesión) se queda en métrico y Masculino. Si el usuario ya ha elegido un
 * género, la ficha que llega tarde no lo cambia.
 */
@HiltViewModel
class ExerciseGuideViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    auth: AuthRepository,
    private val users: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        ExerciseGuideUiState(guide = ExerciseGuide.of(savedStateHandle.get<String>(ARG_API_KEY).orEmpty())),
    )
    val state: StateFlow<ExerciseGuideUiState> = _state.asStateFlow()

    private var genderChosen = false

    init {
        auth.currentUser()?.uid?.let { uid ->
            viewModelScope.launch {
                users.getPersonalInfo(uid)
                    .onSuccess { info ->
                        val system = MeasureSystem.fromApi(info.measurementSystem) ?: MeasureSystem.Metric
                        val gender = Gender.fromApi(info.gender)
                        _state.update {
                            it.copy(system = system, gender = if (genderChosen || gender == null) it.gender else gender)
                        }
                    }
                    .onFailure { Log.w(TAG, "Sin ficha para la guía: ${it.javaClass.simpleName}") }
            }
        }
    }

    fun onAction(action: ExerciseGuideAction) {
        when (action) {
            is ExerciseGuideAction.SelectGender -> {
                genderChosen = true
                _state.update { it.copy(gender = action.gender) }
            }
            ExerciseGuideAction.OpenVideo -> _state.update { it.copy(videoOpen = true) }
            ExerciseGuideAction.CloseVideo -> _state.update { it.copy(videoOpen = false) }
        }
    }

    private companion object {
        const val TAG = "ExerciseGuide"

        /** Argumento de [com.hitbosss.presentation.navigation.Routes.ExerciseTutorial]. */
        const val ARG_API_KEY = "apiKey"
    }
}
