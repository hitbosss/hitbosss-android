package com.hitbosss.data.repository

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Última página del carrusel del Ranking (F15.43): nada guardado la primera vez; lo guardado lo lee otra instancia
 * (otro arranque) y lo que no se entiende (p. ej. StreetHIT, que ya no está) no devuelve nada.
 */
@RunWith(AndroidJUnit4::class)
class RankingPageRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `sin nada guardado no hay pagina`() {
        assertNull(RankingPageRepositoryImpl(context).lastPage())
    }

    @Test
    fun `lo guardado sobrevive a otro arranque`() {
        RankingPageRepositoryImpl(context).saveLastPage(Sport.Crossfit, ExerciseId.CleanAndJerk)
        assertEquals(Sport.Crossfit to ExerciseId.CleanAndJerk, RankingPageRepositoryImpl(context).lastPage())

        RankingPageRepositoryImpl(context).saveLastPage(Sport.Powerlifting, ExerciseId.Official)
        assertEquals(Sport.Powerlifting to ExerciseId.Official, RankingPageRepositoryImpl(context).lastPage())
    }

    @Test
    fun `lo que no se entiende no devuelve pagina`() {
        val prefs = context.getSharedPreferences("hitbosss_ranking", Context.MODE_PRIVATE)
        listOf("streethit/official", "powerlifting/pullup", "squat", "").forEach { value ->
            prefs.edit { putString("last_page", value) }
            assertNull(value, RankingPageRepositoryImpl(context).lastPage())
        }
    }
}
