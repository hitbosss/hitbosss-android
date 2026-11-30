package com.hitbosss.presentation.feature.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.util.WilksCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lo que pinta la Calculadora de HitPoints (SET-08.1). Los pesos van en la unidad del sistema de medida del usuario y
 * los textos de los bloques, con punto decimal (la pantalla lo pinta con el separador del idioma): [manualBodyWeight] y
 * [liftedWeight] son lo que ha escrito el usuario; [profileWeight], el último peso corporal de la ficha (`null` si no
 * hay o aún no ha llegado). [exercise] solo cuenta para el nivel (F15.11, D5); empieza en Sentadilla, como iOS.
 */
data class CalculatorUiState(
    val exercise: ExerciseId = ExerciseId.Squat,
    val exerciseSheet: Boolean = false,
    val gender: Gender = Gender.Male,
    val system: MeasureSystem = MeasureSystem.Metric,
    val profileWeight: Double? = null,
    val profileLoading: Boolean = true,
    val useProfileWeight: Boolean = true,
    val manualBodyWeight: String = "",
    val liftedWeight: String = "",
) {
    /** Texto del bloque «Peso corporal»: el del perfil (bloqueado) o el escrito a mano. */
    val bodyWeightText: String
        get() = if (useProfileWeight) profileWeight?.let(::plainWeight).orEmpty() else manualBodyWeight

    /** El interruptor solo se puede encender si hay peso en la ficha (mientras llega, se deja tocar). */
    val canUseProfileWeight: Boolean
        get() = profileLoading || profileWeight != null

    /** Rango admitido de los dos pesos en la unidad del usuario (20–500 kg; en libras, 44–1102), como iOS. */
    val weightRange: ClosedFloatingPointRange<Double>
        get() = if (system == MeasureSystem.Imperial) MIN_BODY_LB..MAX_BODY_LB else MIN_BODY_KG..MAX_BODY_KG

    private val bodyWeight: Double?
        get() = parseWeightInput(bodyWeightText)

    /** Peso corporal escrito (o del perfil) fuera de rango: bloque con borde de error y aviso debajo (Validación). */
    val bodyWeightError: Boolean
        get() = bodyWeight?.let { it !in weightRange } ?: false

    /** Peso levantado escrito fuera de rango (también 0): mismo borde y aviso que el corporal (`isLiftOutOfRange` de iOS). */
    val liftedWeightError: Boolean
        get() = parseWeightInput(liftedWeight)?.let { it !in weightRange } ?: false

    /**
     * HitPoints con la fórmula de la app y del servidor ([WilksCalculator], la misma que `hitPoints()` del API, P4/P13),
     * en kg (en imperial se pasan las libras a kg antes, como la 3.x). `null` («0,00» en el marcador) con cualquiera de los
     * dos pesos vacío o fuera de rango, o si la fórmula no da un resultado positivo.
     */
    val hitPoints: Double?
        get() {
            val body = bodyWeight?.takeIf { it in weightRange } ?: return null
            val lifted = parseWeightInput(liftedWeight)?.takeIf { it in weightRange } ?: return null
            val toKg = if (system == MeasureSystem.Imperial) WilksCalculator.KG_TO_LBS else 1.0
            // El polinomio da negativos con pesos corporales altos dentro del rango (≈ 283 kg hombre, ≈ 208 kg mujer).
            return WilksCalculator.calculate(body / toKg, lifted / toKg, gender.apiName).takeIf { it > 0.0 }
        }

    /**
     * Nivel del `Tag` de la tarjeta: los [hitPoints] con los umbrales de HitPoints de [exercise] y [gender] de la tabla
     * local ([LevelTable], la del servidor), como la calculadora de iOS. `null` (sin Tag) mientras no hay resultado.
     */
    val level: Level?
        get() = hitPoints?.let {
            LevelTable.thresholds(exercise.sport ?: Sport.Powerlifting, exercise, gender, RankingOrder.HitPoints).levelOf(it)
        }

    companion object {
        const val MIN_BODY_KG = 20.0
        const val MAX_BODY_KG = 500.0

        /** 20 y 500 kg en libras, redondeados al entero (44,09 y 1102,31): el aviso dice el mismo rango que se valida. */
        const val MIN_BODY_LB = 44.0
        const val MAX_BODY_LB = 1102.0
    }
}

sealed interface CalculatorAction {
    data class SelectGender(val gender: Gender) : CalculatorAction
    data class SetUseProfileWeight(val use: Boolean) : CalculatorAction
    data class BodyWeightChanged(val text: String) : CalculatorAction
    data class LiftedWeightChanged(val text: String) : CalculatorAction
    data object OpenExercises : CalculatorAction
    data object CloseExercises : CalculatorAction
    data class SelectExercise(val exercise: ExerciseId) : CalculatorAction
}

/**
 * Calculadora de HitPoints (SET-08.1): cálculo en vivo, sin botón. De la ficha (`GET personalInformation`) salen el
 * sistema de medida, el género (opción inicial del Segmented, sin pisar el que ya eligió el usuario) y el último peso
 * corporal, que entra bloqueado con el interruptor encendido. Sin peso en la ficha o sin ficha, el interruptor se apaga
 * para escribirlo a mano (propuesta de la spec). El ejercicio de la hoja «Elige el ejercicio» solo cambia el `Tag` de
 * nivel (F15.11).
 */
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    auth: AuthRepository,
    private val users: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CalculatorUiState())
    val state: StateFlow<CalculatorUiState> = _state.asStateFlow()

    private var genderChosen = false
    private var switchTouched = false

    init {
        val uid = auth.currentUser()?.uid
        if (uid == null) {
            onProfile(null)
        } else {
            viewModelScope.launch {
                users.getPersonalInfo(uid)
                    .onSuccess(::onProfile)
                    .onFailure {
                        Log.w(TAG, "Sin ficha para la calculadora: ${it.javaClass.simpleName}")
                        onProfile(null)
                    }
            }
        }
    }

    fun onAction(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.SelectGender -> {
                genderChosen = true
                _state.update { it.copy(gender = action.gender) }
            }
            is CalculatorAction.SetUseProfileWeight -> {
                switchTouched = true
                _state.update { s ->
                    when {
                        action.use && !s.canUseProfileWeight -> s
                        // Al apagarlo, el peso del perfil queda escrito para retocarlo («desbloquea» el bloque).
                        !action.use -> s.copy(useProfileWeight = false, manualBodyWeight = s.bodyWeightText)
                        else -> s.copy(useProfileWeight = true)
                    }
                }
            }
            is CalculatorAction.BodyWeightChanged -> _state.update { s ->
                if (s.useProfileWeight) s else s.copy(manualBodyWeight = filterWeightInput(action.text, s.manualBodyWeight))
            }
            is CalculatorAction.LiftedWeightChanged -> _state.update { s ->
                s.copy(liftedWeight = filterWeightInput(action.text, s.liftedWeight))
            }
            CalculatorAction.OpenExercises -> _state.update { it.copy(exerciseSheet = true) }
            CalculatorAction.CloseExercises -> _state.update { it.copy(exerciseSheet = false) }
            is CalculatorAction.SelectExercise -> _state.update { it.copy(exercise = action.exercise, exerciseSheet = false) }
        }
    }

    private fun onProfile(info: PersonalInfo?) {
        val system = info?.let { MeasureSystem.fromApi(it.measurementSystem) }
        val gender = info?.let { Gender.fromApi(it.gender) }
        _state.update { s ->
            val shownSystem = system ?: s.system
            val weight = info?.let { profileWeightIn(it, shownSystem) }
            val useProfile = if (switchTouched) s.useProfileWeight && weight != null else weight != null
            s.copy(
                system = shownSystem,
                gender = if (genderChosen || gender == null) s.gender else gender,
                profileWeight = weight,
                profileLoading = false,
                useProfileWeight = useProfile,
            )
        }
    }

    private companion object {
        const val TAG = "Calculator"
    }
}

/** Último peso corporal de la ficha en la unidad de [system] (2 decimales); `null` si no hay (el API da 0). */
internal fun profileWeightIn(info: PersonalInfo, system: MeasureSystem): Double? {
    val value = info.weight.value.takeIf { it > 0.0 } ?: return null
    val inLbs = info.weight.unit.equals("lbs", ignoreCase = true) || info.weight.unit.equals("lb", ignoreCase = true)
    val converted = when {
        system == MeasureSystem.Imperial && !inLbs -> value * WilksCalculator.KG_TO_LBS
        system == MeasureSystem.Metric && inLbs -> value / WilksCalculator.KG_TO_LBS
        else -> value
    }
    return BigDecimal.valueOf(converted).setScale(2, RoundingMode.HALF_UP).toDouble()
}

/** Cifra con punto y sin ceros sobrantes («60.45», «80»), el formato interno de los bloques. */
internal fun plainWeight(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** Lo escrito en un bloque como número («60,45» o «60.45»); `null` si está vacío o no es un número. */
internal fun parseWeightInput(text: String): Double? =
    text.replace(',', '.').takeIf { it.isNotEmpty() && it != "." }?.toDoubleOrNull()

/**
 * Filtra lo escrito en un bloque (teclado decimal, que en español da «,» y en otros idiomas «.»): cifras y un solo
 * separador, guardado como punto, hasta [MAX_INTEGER_DIGITS] cifras enteras y 2 decimales. Si no vale, se queda [previous].
 */
internal fun filterWeightInput(text: String, previous: String): String {
    val normalized = text.replace(',', '.')
    if (normalized.any { !it.isDigit() && it != '.' } || normalized.count { it == '.' } > 1) return previous
    val integer = normalized.substringBefore('.')
    val fraction = normalized.substringAfter('.', "")
    return if (integer.length > MAX_INTEGER_DIGITS || fraction.length > MAX_FRACTION_DIGITS) previous else normalized
}

private const val MAX_INTEGER_DIGITS = 4
private const val MAX_FRACTION_DIGITS = 2
