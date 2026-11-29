package com.hitbosss.core.di

import com.hitbosss.BuildConfig
import com.hitbosss.core.dev.FakeS3Interceptor
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.Environment
import com.hitbosss.core.network.NullBodyConverterFactory
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.data.remote.HitbosssApiV2
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        maintenanceInterceptor: MaintenanceInterceptor,
    ): OkHttpClient = apiOkHttpClient(authInterceptor, tokenAuthenticator, maintenanceInterceptor = maintenanceInterceptor)

    /**
     * El OkHttp del API (v1 y v2): token en cada petición ([AuthInterceptor]) y, ante un 401, token nuevo y una
     * repetición ([TokenAuthenticator], A9). Un 503 `MAINTENANCE` pone la app en mantenimiento
     * ([MaintenanceInterceptor], el primero: ve la respuesta final, también la de una repetición). [logger] se sustituye
     * en los tests para leer lo que se loguea.
     */
    fun apiOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        logger: HttpLoggingInterceptor.Logger = HttpLoggingInterceptor.Logger.DEFAULT,
        maintenanceInterceptor: MaintenanceInterceptor? = null,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor(logger).apply {
            // HEADERS (no BODY): loguear el cuerpo lee el RequestBody entero, lo que en la subida del
            // vídeo provocaba que se "escribiera" dos veces (log + envío real) → el % saltaba 100→0→sube.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.HEADERS
            else HttpLoggingInterceptor.Level.NONE
            // Nunca el token en logcat (staging es debuggable y apunta a PRE; 00-decisions §3.5).
            redactHeader("Authorization")
        }
        return OkHttpClient.Builder()
            .apply { maintenanceInterceptor?.let(::addInterceptor) }
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            // Timeouts pensados para subir vídeos por redes lentas: los 10s por defecto de
            // write/read abortaban la subida entera al primer parón (SocketTimeoutException)
            // aunque la conexión siguiera viva. Son límites por operación de I/O (no totales):
            // una subida sana de minutos no se corta; una red muerta falla en ≤60s → HITS guardados.
            .connectTimeout(java.time.Duration.ofSeconds(15))
            .writeTimeout(java.time.Duration.ofSeconds(60))
            .readTimeout(java.time.Duration.ofSeconds(60))
            .build()
    }

    @Provides
    @Singleton
    fun provideHitbosssApi(json: Json, client: OkHttpClient): HitbosssApi = hitbosssApi(Environment.baseUrl, json, client)

    /**
     * Monta la v1 sobre [apiBaseUrl] (`…/api/`); separado del `@Provides` para probarlo contra MockWebServer. Lleva
     * [NullBodyConverterFactory] para los `200 null` (objetivos sin activo).
     */
    fun hitbosssApi(apiBaseUrl: String, json: Json, client: OkHttpClient): HitbosssApi =
        Retrofit.Builder()
            .baseUrl(apiBaseUrl)
            .client(client)
            .addConverterFactory(NullBodyConverterFactory)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)

    /** API v2 (A7): mismo OkHttp y `Json` que v1, base `<API_BASE_URL>v2/`. */
    @Provides
    @Singleton
    fun provideHitbosssApiV2(json: Json, client: OkHttpClient): HitbosssApiV2 =
        hitbosssApiV2(Environment.baseUrl, json, client)

    /** Monta la v2 sobre [apiBaseUrl] (`…/api/`); separado del `@Provides` para probarlo contra MockWebServer. */
    fun hitbosssApiV2(apiBaseUrl: String, json: Json, client: OkHttpClient): HitbosssApiV2 =
        Retrofit.Builder()
            .baseUrl(apiBaseUrl + "v2/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApiV2::class.java)

    /**
     * Cliente del `PUT` a la URL firmada de S3 (lo usa la subida, F5). **Sin** [AuthInterceptor] (S3 rechaza un
     * `Authorization` además de la firma) ni cabeceras propias, **sin** [TokenAuthenticator] (un 401/403 de S3 es
     * de la firma, no de la sesión) y **sin** logging (la URL lleva la firma: no se loguea). Escritura de hasta
     * 5 min por operación de I/O para vídeos grandes en redes lentas.
     *
     * Con `DEV_HOOKS` (debug, lan, qaRelease) lleva el S3 falso ([FakeS3Interceptor], A25): el `PUT` responde 200 sin
     * red. La comprobación va aquí, con la constante, para que R8 quite la rama y la clase en `release`.
     */
    @Provides
    @Singleton
    @Named("s3")
    fun provideS3OkHttpClient(): OkHttpClient {
        val builder = s3OkHttpClientBuilder()
        if (BuildConfig.DEV_HOOKS) builder.addInterceptor(FakeS3Interceptor())
        return builder.build()
    }

    /** El cliente S3 real, sin el S3 falso: lo usan los tests que hablan con un MockWebServer haciendo de S3. */
    fun s3OkHttpClient(): OkHttpClient = s3OkHttpClientBuilder().build()

    private fun s3OkHttpClientBuilder(): OkHttpClient.Builder =
        OkHttpClient.Builder()
            .connectTimeout(java.time.Duration.ofSeconds(15))
            .writeTimeout(java.time.Duration.ofMinutes(5))
            .readTimeout(java.time.Duration.ofSeconds(60))
}
