package com.hitbosss.presentation.feature.report

import com.hitbosss.domain.model.ReportReason

/**
 * Lo que lleva la hoja de denuncia ([ReportReasonSheet]) de un Hit o de un perfil: el motivo elegido (ninguno al
 * abrirla), el comentario opcional de «Otro motivo» (Q28; se conserva si se cambia de motivo, pero solo se envía con
 * «Otro motivo») y si se está enviando.
 */
data class ReportFormState(val reason: ReportReason? = null, val comment: String = "", val sending: Boolean = false) {
    /** Lo que se envía como `comment`: con «Otro motivo» y texto, sin espacios en los extremos; si no, nada. */
    val commentToSend: String?
        get() = comment.trim().takeIf { reason == ReportReason.Other && it.isNotEmpty() }

    /** Elegir un motivo (no mientras se envía). */
    fun select(reason: ReportReason): ReportFormState = if (sending) this else copy(reason = reason)

    /** El comentario escrito, cortado en [ReportReason.COMMENT_MAX_LENGTH] (no mientras se envía). */
    fun withComment(text: String): ReportFormState =
        if (sending) this else copy(comment = text.take(ReportReason.COMMENT_MAX_LENGTH))
}
