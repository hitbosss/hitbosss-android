package com.hitbosss.presentation.feature.settings

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId

/**
 * Contenido de la guía de un ejercicio (SET-07.2): descripción, viñetas de técnica y de cómo grabarlo (recursos es/en),
 * vídeo tutorial y umbrales ([tutorialThresholds]). Sentadilla y Snatch llevan el texto del Figma; el resto, el de la
 * 3.x repartido en esas tres partes (Pregunta 15).
 */
data class ExerciseGuide(
    val exercise: ExerciseId,
    @StringRes val description: Int,
    @ArrayRes val technique: Int,
    @ArrayRes val recording: Int,
    val videoUrl: String,
) {
    val thresholds: ThresholdTable get() = tutorialThresholds.getValue(exercise)

    companion object {
        /** Los ejercicios de la guía, en el orden del catálogo (sin `official` ni StreetHit, B3). */
        val all: List<ExerciseGuide> = listOf(
            ExerciseGuide(
                ExerciseId.Squat,
                R.string.settings_guide_squat_description,
                R.array.settings_guide_squat_technique,
                R.array.settings_guide_squat_recording,
                "$VIDEO_BASE/HIT_Sentadilla.mp4",
            ),
            ExerciseGuide(
                ExerciseId.BenchPress,
                R.string.settings_guide_bench_description,
                R.array.settings_guide_bench_technique,
                R.array.settings_guide_bench_recording,
                "$VIDEO_BASE/HIT_PressBanca.mp4",
            ),
            ExerciseGuide(
                ExerciseId.Deadlift,
                R.string.settings_guide_deadlift_description,
                R.array.settings_guide_deadlift_technique,
                R.array.settings_guide_deadlift_recording,
                "$VIDEO_BASE/HIT_PesoMuerto.mp4",
            ),
            ExerciseGuide(
                ExerciseId.SumoDeadlift,
                R.string.settings_guide_sumo_description,
                R.array.settings_guide_sumo_technique,
                R.array.settings_guide_sumo_recording,
                "$VIDEO_BASE/Hit_PesoMuertoSumo.mp4",
            ),
            ExerciseGuide(
                ExerciseId.Snatch,
                R.string.settings_guide_snatch_description,
                R.array.settings_guide_snatch_technique,
                // El Figma pone en Snatch el mismo «Cómo grabar» que en Sentadilla.
                R.array.settings_guide_squat_recording,
                "$VIDEO_BASE/CF_Snatch.mp4",
            ),
            ExerciseGuide(
                ExerciseId.Clean,
                R.string.settings_guide_clean_description,
                R.array.settings_guide_clean_technique,
                R.array.settings_guide_clean_recording,
                "$VIDEO_BASE/CF_Clean.mp4",
            ),
            ExerciseGuide(
                ExerciseId.CleanAndJerk,
                R.string.settings_guide_clean_jerk_description,
                R.array.settings_guide_clean_jerk_technique,
                R.array.settings_guide_clean_jerk_recording,
                "$VIDEO_BASE/CF_CleanAndJerk.mp4",
            ),
        )

        /** La guía de un `apiName` de ejercicio; uno sin guía (`official`, desconocido) cae en Sentadilla. */
        fun of(apiKey: String): ExerciseGuide =
            all.firstOrNull { it.exercise == ExerciseId.fromApi(apiKey) } ?: all.first()

        /** Vídeos de la 3.x (pasarán por la CDN cuando exista, API·P20). */
        private const val VIDEO_BASE = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/video_tutoriales"
    }
}
