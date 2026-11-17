package com.hitbosss.testing

import java.io.File

/**
 * Ejemplos del OpenAPI v2 en `src/test/resources/openapi-v2/` (`<operationId>.<status>[.<ejemplo>].json`),
 * generados con `python3 .claude/tools/openapi_fixtures.py` (`SOURCE.md` dice de qué commit del API salen).
 */
object OpenApiFixtures {
    private const val DIR = "openapi-v2"

    fun read(name: String): String =
        requireNotNull(javaClass.classLoader!!.getResource("$DIR/$name")) {
            "Falta $DIR/$name: regenera los ejemplos con python3 .claude/tools/openapi_fixtures.py"
        }.readText()

    fun names(): List<String> =
        File(requireNotNull(javaClass.classLoader!!.getResource(DIR)).toURI())
            .list().orEmpty().filter { it.endsWith(".json") }.sorted()
}
