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
    fun `v2 codes with their own copy (contract v2 §1)`() {
        assertEquals(
            ApiErrorCopy(R.string.err_title_load_invalid, R.string.err_load_invalid),
            apiErrorCopy("RANK_LOAD_INVALID"),
        )
        assertEquals(
            ApiErrorCopy(R.string.err_title_near_no_location, R.string.err_near_no_location),
            apiErrorCopy("RANK_NEAR_NO_LOCATION"),
        )
        assertEquals(
            ApiErrorCopy(R.string.err_title_bodyweight_required, R.string.err_bodyweight_required),
            apiErrorCopy("USER_BODYWEIGHT_REQUIRED"),
        )
        assertEquals(
            ApiErrorCopy(R.string.err_title_username_invalid, R.string.err_username_invalid),
            apiErrorCopy("USERNAME_INVALID"),
        )
    }

    @Test
    fun `the other v2 codes use the generic or the existing copy`() {
        val generic = apiErrorCopy(null)
        listOf(
            "RANK_FILTER_INVALID", "RANK_HIT_EXPIRED", "RANK_VIDEO_NOT_RECEIVED", "RANK_HIT_NOT_PENDING",
            "RANK_SELF_REPORT", "RANK_REPORT_REASON_INVALID", "USER_REPORT_REASON_INVALID",
        ).forEach { assertEquals(it, generic, apiErrorCopy(it)) }

        assertEquals(R.string.err_session_expired, apiErrorCopy("AUTH_REQUIRED").message)
        assertEquals(R.string.err_session_expired, apiErrorCopy("AUTH_INVALID").message)
        assertEquals(R.string.err_too_many_requests, apiErrorCopy("RATE_LIMITED").message)
        assertEquals(R.string.onboarding_username_taken, apiErrorCopy("USERNAME_TAKEN").message)
        assertEquals(R.string.err_not_found, apiErrorCopy("HIT_NOT_FOUND").message)
        assertEquals(R.string.err_not_found, apiErrorCopy("USER_NOT_FOUND").message)
        assertEquals(R.string.err_payload_too_large, apiErrorCopy("PAYLOAD_TOO_LARGE").message)
    }

    /**
     * The session codes keep their own copy in the mapping: it is the error reference shared with iOS and the API
     * (`gen-error-reference.js` reads these pairs). What an Android screen shows for them is decided in `toUiError`
     * (generic, F2.3; tested in `UiErrorTest`).
     */
    @Test
    fun `session codes keep the session copy in the shared reference`() {
        val session = ApiErrorCopy(R.string.err_title_session, R.string.err_session_expired)
        assertEquals(session, apiErrorCopy("AUTH_REQUIRED"))
        assertEquals(session, apiErrorCopy("AUTH_INVALID"))
    }

    @Test
    fun `social network codes of PATCH personal-info have their own copy`() {
        assertEquals(
            ApiErrorCopy(R.string.err_title_socials_limit, R.string.err_socials_limit),
            apiErrorCopy("USER_SOCIALS_LIMIT"),
        )
        assertEquals(
            ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_socials_invalid),
            apiErrorCopy("USER_SOCIALS_INVALID"),
        )
    }

    @Test
    fun `community, upload and metrics codes have their own copy`() {
        assertEquals(R.string.err_last_admin, apiErrorCopy("GRP_LAST_ADMIN").message)
        assertEquals(apiErrorCopy("GRP_LAST_ADMIN"), apiErrorCopy("EVT_LAST_ADMIN"))
        assertEquals(R.string.err_too_many_requests, apiErrorCopy("RATE_LIMITED").message)
        assertEquals(R.string.metrics_photo_limit, apiErrorCopy("MET_PHOTO_LIMIT_REACHED").message)
    }
}
