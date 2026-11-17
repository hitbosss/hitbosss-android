package com.hitbosss.core.network

import com.hitbosss.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Locks the errorCode -> localized string mapping (the per-language layer of the error system). */
class ApiErrorMessagesTest {

    @Test
    fun `known codes map to their specific string`() {
        assertEquals(R.string.onboarding_username_taken, apiErrorMessageRes("USERNAME_TAKEN"))
        assertEquals(R.string.err_email_in_use, apiErrorMessageRes("EMAIL_TAKEN"))
        assertEquals(R.string.err_weight_invalid, apiErrorMessageRes("USER_WEIGHT_INVALID"))
        assertEquals(R.string.err_self_report, apiErrorMessageRes("USER_SELF_REPORT"))
        assertEquals(R.string.err_payload_too_large, apiErrorMessageRes("PAYLOAD_TOO_LARGE"))
    }

    @Test
    fun `codes in the same semantic group share a string`() {
        val forbidden = apiErrorMessageRes("FORBIDDEN")
        assertEquals(forbidden, apiErrorMessageRes("USER_FORBIDDEN_OTHER"))
        assertEquals(forbidden, apiErrorMessageRes("RANK_DELETE_FORBIDDEN"))
        assertNotEquals(forbidden, R.string.common_unexpected_error_msg)
    }

    @Test
    fun `unknown or null codes fall back to the generic message`() {
        assertEquals(R.string.common_unexpected_error_msg, apiErrorMessageRes("SOMETHING_NEW_ON_SERVER"))
        assertEquals(R.string.common_unexpected_error_msg, apiErrorMessageRes(null))
    }

    @Test
    fun `every error has a title and a body, and unknown codes get the generic pair`() {
        assertEquals(R.string.err_title_conflict, apiErrorCopy("USERNAME_TAKEN").title)
        assertEquals(R.string.err_title_session, apiErrorCopy("AUTH_INVALID").title)
        val generic = apiErrorCopy("NOPE")
        assertEquals(R.string.common_unexpected_error, generic.title)
        assertEquals(R.string.common_unexpected_error_msg, generic.message)
    }

    @Test
    fun `community, upload and metrics codes have their own copy`() {
        assertEquals(R.string.err_last_admin, apiErrorCopy("GRP_LAST_ADMIN").message)
        assertEquals(apiErrorCopy("GRP_LAST_ADMIN"), apiErrorCopy("EVT_LAST_ADMIN"))
        assertEquals(R.string.err_too_many_requests, apiErrorCopy("RATE_LIMITED").message)
        assertEquals(R.string.metrics_photo_limit, apiErrorCopy("MET_PHOTO_LIMIT_REACHED").message)
    }
}
