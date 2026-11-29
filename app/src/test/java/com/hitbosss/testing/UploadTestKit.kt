package com.hitbosss.testing

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.core.upload.ExportedVideo
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.PendingLoad
import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.core.upload.PendingTrim
import com.hitbosss.core.upload.PendingVideo
import com.hitbosss.core.upload.UploadPipeline
import com.hitbosss.core.upload.VideoExporter
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import okhttp3.OkHttpClient
import java.io.File

/** Piezas comunes de los tests de la subida (worker, scheduler, pantallas de la 3.x que encolan). */
object UploadTestKit {
    const val ID = "6F1C2B9E-4D7A-4C21-9E3B-7A0D5C8F1E42"
    const val UID = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A"
    val FINAL_BYTES = ByteArray(150_000) { (it % 13).toByte() }

    /**
     * [UploadPipeline] contra [apiBaseUrl] (`…/api/`, un MockWebServer) con [s3] como cliente del `PUT`, la sesión de
     * [UID] y un export que copia la grabación.
     */
    fun pipeline(
        store: PendingHitStore,
        apiBaseUrl: String,
        s3: OkHttpClient = NetworkModule.s3OkHttpClient(),
    ): UploadPipeline {
        val json = NetworkModule.provideJson()
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            MaintenanceInterceptor(MaintenanceMonitor()),
        )
        return UploadPipeline(
            store = store,
            api = NetworkModule.hitbosssApiV2(apiBaseUrl, json, client),
            json = json,
            s3 = s3,
            exporter = CopyExporter,
            auth = SessionOf(UID),
            refresh = RefreshCoordinator(),
        ).apply { videoNotReceivedDelayMs = 1 }
    }

    /** Ya exportado (`video.mp4` = [FINAL_BYTES]) en [state]. */
    fun prepared(state: PendingHitState, hitId: Int? = null) = PendingHit(
        clientHitId = ID,
        uid = UID,
        sport = "powerlifting",
        exercise = "squat",
        unit = "metric",
        load = listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 132.5)),
        performedAt = 1699999000L,
        segments = PendingSegments(0.0, 3.0, 3.0),
        video = PendingVideo("video/mp4", FINAL_BYTES.size.toLong(), 7.5),
        state = state,
        hitId = hitId,
        createdAt = 1700000000L,
    )

    fun finalVideo(dir: File): File = File(dir, "final-${System.nanoTime()}.mp4").apply { writeBytes(FINAL_BYTES) }

    private object CopyExporter : VideoExporter {
        override suspend fun export(source: File, trim: PendingTrim?, output: File): ExportedVideo {
            source.copyTo(output, overwrite = true)
            return ExportedVideo(7.5)
        }
    }

    private class SessionOf(private val uid: String) : AuthRepository {
        override fun currentUser() = AuthUser(uid, null, null, null)
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun verifyPasswordResetCode(code: String) = error("no")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }
}
