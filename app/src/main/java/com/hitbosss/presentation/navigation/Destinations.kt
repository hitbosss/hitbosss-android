package com.hitbosss.presentation.navigation

import android.net.Uri
import kotlinx.coroutines.launch

/** Rutas del grafo de navegación (equivale a las Screen del AppCoordinator de iOS). */
object Routes {
    const val LAUNCH = "launch"
    const val FORCE_UPDATE = "force_update"
    const val WELCOME = "welcome"
    const val SIGN_IN = "sign_in"
    const val SIGN_UP = "sign_up"
    const val RECOVER_PASSWORD = "recover_password"
    const val COMPLETE_PROFILE = "complete_profile"
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val RECORD_HIT = "record_hit/{exercise}/{weight}"
    fun recordHit(exercise: String, weight: Double) = "record_hit/$exercise/$weight"

    // Editar/dividir vídeo tras grabar (el path del vídeo va URL-encoded por las barras).
    // context: "global" (HIT nuevo) | "edit{hitId}@{performedAt}" (editar uno subido, ver editUploadedHit).
    const val EDIT_VIDEO = "edit_video/{exercise}/{weight}/{context}/{video}"
    fun editVideo(exercise: String, weight: Double, context: String, videoPath: String) =
        "edit_video/$exercise/$weight/$context/${Uri.encode(videoPath)}"

    /**
     * Editar un HIT ya subido (desde el perfil): reusa EDIT_VIDEO con context = "edit{hitId}@{performedAt}".
     * videoPath es el fichero local ya descargado del vídeo remoto.
     */
    fun editUploadedHit(exercise: String, weight: Double, hitId: Int, performedAt: Double, videoPath: String) =
        "edit_video/$exercise/$weight/edit$hitId@$performedAt/${Uri.encode(videoPath)}"

    const val USER_PROFILE = "user_profile/{userId}"
    fun userProfile(userId: String) = "user_profile/$userId"

    const val SAVED_HITS = "saved_hits"
    const val CALCULATOR = "calculator"
    const val EDIT_PROFILE = "edit_profile"
    const val COMMUNITY_RULES = "community_rules"
    const val HIDDEN_HITS = "hidden_hits"
    const val TUTORIALS = "tutorials"
    // Tutorial enfocado a un ejercicio (desde "Cómo grabar tu HIT" del modal de subir).
    const val TUTORIALS_EXERCISE = "tutorials/{apiKey}"
    fun tutorialsExercise(apiKey: String) = "tutorials/$apiKey"
    const val PRIVACY_POLICY = "privacy_policy"

    // Detalle de evolución de Métricas. type: "weight" | "fat" | "muscle"
    const val METRIC_DETAIL = "metric_detail/{type}"
    fun metricDetail(type: String) = "metric_detail/$type"
}
