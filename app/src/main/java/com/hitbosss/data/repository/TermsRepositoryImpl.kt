package com.hitbosss.data.repository

import android.content.Context
import androidx.core.content.edit
import com.hitbosss.domain.repository.TermsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** En `SharedPreferences` propias (`hitbosss_terms`): una clave por cuenta de Firebase. */
class TermsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : TermsRepository {

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun isAccepted(uid: String): Boolean = prefs.getBoolean(key(uid), false)

    override fun accept(uid: String) {
        prefs.edit { putBoolean(key(uid), true) }
    }

    override fun forget(uid: String) {
        prefs.edit { remove(key(uid)) }
    }

    private fun key(uid: String) = "accepted_$uid"

    private companion object {
        const val PREFS = "hitbosss_terms"
    }
}
