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
     * Iniciar sesión (LOG-02). [passwordChanged]: llega de cambiar la contraseña, con el aviso de LOG-08.10 encima y
     * [email], el de la cuenta, ya escrito.
     */
    @Serializable data class SignIn(val passwordChanged: Boolean = false, val email: String = "")
    @Serializable data object SignUp

    /** «Confirma tu correo» (LOG-08.2), con el correo que se había escrito en Iniciar sesión. */
    @Serializable data class RecoverPassword(val email: String = "")

    /** «Crea una nueva contraseña» (LOG-08.8): se abre con el enlace del correo de Firebase ([oobCode]; GA-LINKS). */
    @Serializable data class NewPassword(val oobCode: String) {
        /** Sin el código: cambia la contraseña de la cuenta y no debe acabar en ningún log. */
        override fun toString() = "NewPassword"
    }
    @Serializable data object CompleteProfile

    // Pestañas (B1): un grafo anidado por pestaña con su pantalla raíz. Cambiar de pestaña guarda la pila de la que se
    // deja y restaura la de la que se abre (`navigateToTab`). Entrar en la app = navegar a `RankingTab`.
    @Serializable data object RankingTab
    @Serializable data object RankingHome
    @Serializable data object ProgressTab
    @Serializable data object ProgressHome
    @Serializable data object ProfileTab
    @Serializable data object ProfileHome

    /** Detalle de Métricas: `weight` | `fat` | `muscle` (Físico) o la clave del ejercicio (Fuerza). */
    @Serializable data class MetricDetail(val type: String)

    /**
     * Perfil de otro competidor (profile.md PRF-06), apilado en la pestaña de origen. Se abre por [userId] (ranking, Ver
     * Hit) o por [username] exacto (enlace `hitbosss.app/<usuario>`, H16). [origin]: la pantalla de la que se viene (el
     * `name` de `ProfileOrigin`, la etiqueta junto a la flecha, Q22). Con [userId], lo que el origen ya sabe del
     * competidor ([username], [profilePic], [countryCode]) pinta la cabecera si la ficha no carga (H13). El ViewModel
     * los lee por su nombre.
     */
    @Serializable data class UserProfile(
        val userId: String? = null,
        val username: String? = null,
        val origin: String? = null,
        val profilePic: String? = null,
        val countryCode: String? = null,
    ) {
        companion object {
            const val USER_ID = "userId"
            const val USERNAME = "username"
            const val ORIGIN = "origin"
            const val PROFILE_PIC = "profilePic"
            const val COUNTRY_CODE = "countryCode"
        }
    }

    /**
     * Subir Hit (upload.md UPL-09.1), a pantalla completa desde el FAB de Ranking. [exercise]: `apiName` del ejercicio
     * con el que se abre (el del Ranking).
     */
    @Serializable data class UploadHit(val exercise: String)

    /**
     * Grabar el Hit en dos pasos (upload.md UPL-09.3–09.5) con lo elegido en Subir Hit: [exercise] (`apiName`), [unit]
     * (`WeightUnit.apiName`, la del desglose) y el desglose, [bar] y [plates], como texto (`Double.toString`: las rutas
     * tipadas de navigation 2.8 no llevan `Double`). El ViewModel los lee por su nombre.
     */
    @Serializable data class RecordHit(val exercise: String, val unit: String, val bar: String, val plates: String) {
        constructor(exercise: String, unit: String, bar: Double, plates: Double) :
            this(exercise, unit, bar.toString(), plates.toString())

        companion object {
            const val EXERCISE = "exercise"
            const val UNIT = "unit"
            const val BAR = "bar"
            const val PLATES = "plates"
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

    // Editar un HIT subido de la 3.x (feature/hit, desde el perfil de la 3.x). El peso va como texto (el ViewModel lo
    // lee así y lo convierte).

    /**
     * Revisar el vídeo de un HIT ya subido para editarlo. [context]: `edit{hitId}@{performedAt}`. [video]: ruta del
     * fichero local (la ruta tipada la codifica en la URL).
     */
    @Serializable data class EditVideo(val exercise: String, val weight: String, val context: String, val video: String) {
        companion object {
            fun uploadedHit(exercise: String, weight: Double, hitId: Int, performedAt: Double, videoPath: String) =
                EditVideo(exercise, weight.toString(), context = "edit$hitId@$performedAt", video = videoPath)
        }
    }

    /**
     * Hits pendientes (upload.md UPL-14.2–14.5): desde Subir Hit, Ajustes y el «Ver» de los avisos de la subida
     * (`hitbosss://savedhits`).
     */
    @Serializable data object PendingHits

    /** Ver Hit (ranking.md RNK-07.1): desde una fila del ranking, el enlace `hitbosss.app/hit/<id>` y los Hits de la 3.x. */
    @Serializable data class HitDetail(val hitId: Int)

    // Ajustes (feature/settings)
    @Serializable data object Settings
    @Serializable data object EditProfile
    @Serializable data object Calculator
    @Serializable data object CommunityRules
    @Serializable data object HiddenHits
    @Serializable data object Tutorials

    /** «Cómo grabar tu Hit» de un ejercicio (desde la hoja de subir). */
    @Serializable data class ExerciseTutorial(val apiKey: String)

    @Serializable data object PrivacyPolicy
}
