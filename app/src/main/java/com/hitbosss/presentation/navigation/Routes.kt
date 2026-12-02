package com.hitbosss.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Rutas tipadas de la app (A6, Navigation Compose 2.8): un `@Serializable` por destino. Las de la 3.x conservan los
 * nombres de argumento de antes porque sus ViewModels los leen del `SavedStateHandle` (`exercise`, `weight`, `userId`,
 * `type`…). Cada fase añade las suyas. Los destinos se declaran en el grafo de su área (`feature/<área>/<Área>Graph.kt`).
 */
object Routes {

    // Arranque (feature/launch)
    @Serializable data object Launch
    @Serializable data object ForceUpdate

    // Acceso y ficha (feature/auth)

    /**
     * Acceso (LOG-01.2): crear cuenta o iniciar sesión. [offline]: abierta por el splash sin sesión y sin respuesta del
     * API, en su estado «Sin conexión» (LOG-01.A) hasta que «Reintentar» consiga respuesta. Salir de la sesión vuelve aquí
     * sin la marca.
     */
    @Serializable data class Access(val offline: Boolean = false)

    /**
     * Iniciar sesión (LOG-02).
     *
     * Sesión caducada (Login/Flujo 10.4): [sessionExpired] enciende el aviso en línea «Tu sesión ha caducado» (con
     * [expiredWithGoogle], la variante de Google) con [email] escrito. [returnUid]: se abrió encima de la app (10.3) con
     * la sesión de esa cuenta; si se vuelve a entrar con ella, se vuelve a la pantalla donde estaba. Vacío: desde el
     * arranque, con Acceso debajo.
     */
    @Serializable data class SignIn(
        val email: String = "",
        val sessionExpired: Boolean = false,
        val expiredWithGoogle: Boolean = false,
        val returnUid: String = "",
    )
    @Serializable data object SignUp

    /** «Confirma tu correo» (LOG-08.2), con el correo que se había escrito en Iniciar sesión. */
    @Serializable data class RecoverPassword(val email: String = "")
    @Serializable data object CompleteProfile

    // Pestañas (B1): un grafo anidado por pestaña con su pantalla raíz. Cambiar de pestaña guarda la pila de la que se
    // deja y restaura la de la que se abre (`navigateToTab`). Entrar en la app = navegar a `RankingTab`.
    @Serializable data object RankingTab
    @Serializable data object RankingHome
    @Serializable data object ProgressTab
    @Serializable data object ProgressHome
    @Serializable data object ProfileTab
    @Serializable data object ProfileHome

    /**
     * «Evolución de {métrica}» de Físico (metrics-physical.md MTF-10.2), apilada en Progreso: [metric] = `weight`, `fat` o
     * `muscle` (la lee su ViewModel por su nombre).
     */
    @Serializable data class PhysicalEvolution(val metric: String) {
        companion object {
            const val METRIC = "metric"
        }
    }

    /**
     * «Evolución · {ejercicio}» de Fuerza (metrics-strength.md MTS-17.1), apilada en Progreso: [exercise] = `apiName` del
     * ejercicio (lo lee su ViewModel por su nombre).
     */
    @Serializable data class StrengthEvolution(val exercise: String) {
        companion object {
            const val EXERCISE = "exercise"
        }
    }

    /**
     * Perfil de otro competidor (profile.md PRF-06), apilado en la pestaña de origen. Se abre por [userId] (ranking, Ver
     * Hit, Métricas, el enlace `hitbosss://profile/<id>`). [origin]: la pantalla de la que se viene (el `name` de
     * `ProfileOrigin`, la etiqueta junto a la flecha, Q22). Lo que el origen ya sabe del competidor ([username],
     * [profilePic], [countryCode]) pinta la cabecera si la ficha no carga (H13). [fromLink]: abierta por un enlace;
     * si el perfil no está o no hay conexión, «Enlace no disponible» (F15.7). El ViewModel los lee por su nombre.
     */
    @Serializable data class UserProfile(
        val userId: String,
        val username: String? = null,
        val origin: String? = null,
        val profilePic: String? = null,
        val countryCode: String? = null,
        val fromLink: Boolean = false,
    ) {
        companion object {
            const val FROM_LINK = "fromLink"
            const val USER_ID = "userId"
            const val USERNAME = "username"
            const val ORIGIN = "origin"
            const val PROFILE_PIC = "profilePic"
            const val COUNTRY_CODE = "countryCode"
        }
    }

    /**
     * Subir Hit (upload.md UPL-09.1), a pantalla completa desde el FAB de Ranking. [exercise]: `apiName` del ejercicio
     * con el que se abre (el del Ranking). Desde «Convertir en Hit» de un registro de Progreso › Fuerza (MTS-20.2,
     * Ranking F13) llega además su desglose: [unit] (`WeightUnit.apiName`), [bar] y [plates] como texto
     * (`Double.toString`) y su [trainingId] (el Hit lo sustituye al publicarse, UPL-13.1); sin ellos, Subir Hit pide el
     * del último Hit.
     */
    @Serializable data class UploadHit(
        val exercise: String,
        val unit: String? = null,
        val bar: String? = null,
        val plates: String? = null,
        val trainingId: Long? = null,
    ) {
        companion object {
            const val UNIT = "unit"
            const val BAR = "bar"
            const val PLATES = "plates"
            const val TRAINING_ID = "trainingId"
        }
    }

    /**
     * Grabar el Hit en dos pasos (upload.md UPL-09.3–09.5) con lo elegido en Subir Hit: [exercise] (`apiName`), [unit]
     * (`WeightUnit.apiName`, la del desglose) y el desglose, [bar] y [plates], como texto (`Double.toString`: las rutas
     * tipadas de navigation 2.8 no llevan `Double`). [trainingId]: el registro que se convierte en Hit (UPL-13.1), va al
     * pendiente. El ViewModel los lee por su nombre.
     */
    @Serializable data class RecordHit(
        val exercise: String,
        val unit: String,
        val bar: String,
        val plates: String,
        val trainingId: Long? = null,
    ) {
        constructor(exercise: String, unit: String, bar: Double, plates: Double, trainingId: Long? = null) :
            this(exercise, unit, bar.toString(), plates.toString(), trainingId)

        companion object {
            const val EXERCISE = "exercise"
            const val UNIT = "unit"
            const val BAR = "bar"
            const val PLATES = "plates"
            const val TRAINING_ID = "trainingId"
        }
    }

    /**
     * Revisar Hit (upload.md UPL-09.6): el borrador recién grabado ([clientHitId], ya en el almacén local con su vídeo).
     * El ViewModel lo lee por su nombre.
     */
    @Serializable data class ReviewHit(val clientHitId: String) {
        companion object {
            const val CLIENT_HIT_ID = "clientHitId"
        }
    }

    /**
     * Editar inicio de un HIT propio publicado (B5, provisional): Revisar Hit sobre el vídeo publicado, desde el ⋯ de Ver
     * Hit y de la miniatura del perfil. El ViewModel lee [hitId] por su nombre.
     */
    @Serializable data class EditHitStart(val hitId: Int) {
        companion object {
            const val HIT_ID = "hitId"
        }
    }

    /**
     * Hits pendientes (upload.md UPL-14.2–14.5): desde Subir Hit, Ajustes y el «Ver» de los avisos de la subida
     * (`hitbosss://savedhits`).
     */
    @Serializable data object PendingHits

    /**
     * Ver Hit (ranking.md RNK-07.1): desde una fila del ranking, el enlace `hitbosss://hit/<id>` y los Hits de la 3.x.
     * [fromLink]: abierto por un enlace; si el Hit no está o no hay conexión, «Enlace no disponible» (F15.7). Un enlace
     * con un id que no vale llega con [INVALID_HIT_ID]: «Enlace no disponible» sin pedir nada (F15.18).
     */
    @Serializable data class HitDetail(val hitId: Int, val fromLink: Boolean = false) {
        companion object {
            const val FROM_LINK = "fromLink"
            const val INVALID_HIT_ID = 0
        }
    }

    // Ajustes (feature/settings)
    @Serializable data object Settings
    @Serializable data object EditProfile
    @Serializable data object Calculator

    /** Hits archivados (Ajustes · Flujo 09): desde Ajustes › Competir, bajo Hits pendientes. */
    @Serializable data object ArchivedHits

    /** Reglas de HitBosss (settings.md SET-06.1) y uno de sus bloques (SET-06.2–06.4; `block` = nombre de `RulesBlock`). */
    @Serializable data object Rules
    @Serializable data class RulesBlock(val block: String)

    /** Guía para grabar un Hit (settings.md SET-07.1). */
    @Serializable data object RecordGuide

    /**
     * Guía de un ejercicio (settings.md SET-07.2; `apiKey` = `ExerciseId.apiName`): desde la Guía para grabar un Hit y
     * desde «Cómo grabar tu Hit» de Subir Hit.
     */
    @Serializable data class ExerciseTutorial(val apiKey: String)

    /** Privacidad y seguridad (settings.md SET-02.1) y sus documentos: política (SET-02.2) y términos (SET-02.3). */
    @Serializable data object Privacy
    @Serializable data object PrivacyPolicy
    @Serializable data object Terms
}
