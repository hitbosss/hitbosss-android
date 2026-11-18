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
    @Serializable data object SignIn
    @Serializable data object SignUp
    @Serializable data object RecoverPassword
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

    /** Perfil de otro competidor. */
    @Serializable data class UserProfile(val userId: String)

    // Subida de la 3.x (feature/hit). El peso va como texto (los ViewModels lo leen así y lo convierten).
    @Serializable data class RecordHit(val exercise: String, val weight: String) {
        constructor(exercise: String, weight: Double) : this(exercise, weight.toString())
    }

    /**
     * Revisar el vídeo tras grabar o editar uno subido. [context]: `global` (Hit nuevo) o `edit{hitId}@{performedAt}`
     * (editar uno subido). [video]: ruta del fichero local (la ruta tipada la codifica en la URL).
     */
    @Serializable data class EditVideo(val exercise: String, val weight: String, val context: String, val video: String) {
        companion object {
            fun newHit(exercise: String, weight: String, videoPath: String) =
                EditVideo(exercise, weight, context = "global", video = videoPath)

            fun uploadedHit(exercise: String, weight: Double, hitId: Int, performedAt: Double, videoPath: String) =
                EditVideo(exercise, weight.toString(), context = "edit$hitId@$performedAt", video = videoPath)
        }
    }

    @Serializable data object SavedHits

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
