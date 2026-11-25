package com.hitbosss.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** La aceptación de los términos se recuerda por cuenta y sobrevive a otra instancia (otro arranque). */
@RunWith(AndroidJUnit4::class)
class TermsRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `una cuenta sin aceptar no los tiene y al aceptarlos los tiene solo ella`() {
        val terms = TermsRepositoryImpl(context)
        assertFalse(terms.isAccepted("uid-a"))

        terms.accept("uid-a")

        assertTrue(terms.isAccepted("uid-a"))
        assertFalse(terms.isAccepted("uid-b"))
        assertTrue(TermsRepositoryImpl(context).isAccepted("uid-a"))
    }

    @Test
    fun `olvidar una cuenta borra solo lo suyo`() {
        val terms = TermsRepositoryImpl(context)
        terms.accept("uid-a")
        terms.accept("uid-b")

        terms.forget("uid-a")

        assertFalse(TermsRepositoryImpl(context).isAccepted("uid-a"))
        assertTrue(TermsRepositoryImpl(context).isAccepted("uid-b"))
    }
}
