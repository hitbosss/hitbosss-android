package com.hitbosss.core.network

import com.hitbosss.BuildConfig


object Environment {
    const val API_VERSION = "2"
    val baseUrl: String = BuildConfig.API_BASE_URL
    val name: String = BuildConfig.ENV_NAME

    /** `<api>/deeplink/` de [apiBaseUrl] (la del buildType ya acaba en `/api/`: sin duplicarlo). */
    fun deeplinkBaseUrl(apiBaseUrl: String = baseUrl): String = apiBaseUrl.trimEnd('/') + "/deeplink/"
}
