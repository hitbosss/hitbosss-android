package com.hitbosss.presentation.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbSocialNetwork
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkButton
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkColor
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkSize
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.hbRipple
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/** Hoja de «Comunidad y ayuda» abierta sobre Ajustes. */
enum class SettingsSheet {
    /** SET-09.1 «Soporte y ayuda». */
    Support,

    /** SET-10.1 «Feedback y comunidad». */
    Feedback,

    /** SET-11.1 «Compartir app». */
    Invite,
}

/**
 * Un acceso de «Compartir app» (SET-11.1): etiqueta, su red (el Botón red social M «Según tema»; `null` = el correo, que
 * el Figma pinta con una «@») y la app a la que va. [linkOnly] = la app no acepta texto precargado: solo el enlace.
 * Sin [packageName], el correo.
 */
enum class InviteTarget(
    @StringRes val label: Int,
    val network: HbSocialNetwork?,
    val packageName: String?,
    val linkOnly: Boolean = false,
) {
    WhatsApp(R.string.settings_invite_whatsapp, HbSocialNetwork.WhatsApp, "com.whatsapp"),
    Instagram(R.string.settings_invite_instagram, HbSocialNetwork.Instagram, "com.instagram.android", linkOnly = true),
    Facebook(R.string.settings_invite_facebook, HbSocialNetwork.Facebook, "com.facebook.katana", linkOnly = true),
    TikTok(R.string.settings_invite_tiktok, HbSocialNetwork.TikTok, "com.zhiliaoapp.musically", linkOnly = true),
    X(R.string.settings_invite_x, HbSocialNetwork.X, "com.twitter.android"),
    Mail(R.string.settings_invite_mail, null, null),
}

/**
 * La hoja [sheet] de «Comunidad y ayuda», pasiva: Sheet Header con «Cerrar», el texto gris y su contenido. [toasts] son
 * los avisos de la hoja (abajo y por encima de ella: el Toast del shell quedaría tapado, B31).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsHelpSheet(
    sheet: SettingsSheet,
    state: SettingsUiState,
    sheetState: SheetState,
    toasts: SnackbarHostState,
    onAction: (SettingsAction) -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Las acciones que dejan Ajustes por otra pantalla de la app cierran antes la hoja (con su animación).
    val closeThen: (SettingsAction) -> Unit = { action ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(action) }
    }
    HbModalSheet(
        onDismissRequest = { onAction(SettingsAction.CloseSheet) },
        title = stringResource(
            when (sheet) {
                SettingsSheet.Support -> R.string.settings_support
                SettingsSheet.Feedback -> R.string.settings_feedback
                SettingsSheet.Invite -> R.string.settings_invite_title
            },
        ),
        sheetState = sheetState,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HbSpacing.screenHorizontal)
                    .padding(bottom = HbSpacing.xl3)
                    .testTag(SETTINGS_HELP_SHEET_TAG),
            ) {
                when (sheet) {
                    SettingsSheet.Support -> SupportContent(onAction, onRules = { closeThen(SettingsAction.SupportRules) })
                    SettingsSheet.Feedback -> FeedbackContent(state.instagram, onAction)
                    SettingsSheet.Invite -> InviteContent(state.inviteCopied, onAction)
                }
            }
            HbToastHost(toasts, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** SET-09.1: escribir a soporte (con la dirección de B27 como nota) y consultar las reglas. */
@Composable
private fun SupportContent(onAction: (SettingsAction) -> Unit, onRules: () -> Unit) {
    SheetMessage(stringResource(R.string.settings_support_message))
    SettingsCard(
        listOf(
            settingsRow(
                label = stringResource(R.string.settings_support_write),
                icon = HbIcons.MailFill,
                note = SUPPORT_EMAIL,
                tag = SETTINGS_SUPPORT_WRITE_TAG,
                onClick = { onAction(SettingsAction.SupportWrite) },
            ),
            settingsRow(
                label = stringResource(R.string.settings_support_rules),
                icon = HbIcons.MenuBookFill,
                tag = SETTINGS_SUPPORT_RULES_TAG,
                onClick = onRules,
            ),
        ),
    )
}

/** SET-10.1: correo de feedback y mensaje de Instagram (solo con la cuenta de HitBosss definida). */
@Composable
private fun FeedbackContent(instagram: Boolean, onAction: (SettingsAction) -> Unit) {
    SheetMessage(stringResource(R.string.settings_feedback_message))
    SettingsCard(
        buildList {
            add(
                settingsRow(
                    label = stringResource(R.string.settings_feedback_mail),
                    icon = HbIcons.MailFill,
                    tag = SETTINGS_FEEDBACK_MAIL_TAG,
                    onClick = { onAction(SettingsAction.FeedbackMail) },
                ),
            )
            if (instagram) {
                add(
                    settingsRow(
                        label = stringResource(R.string.settings_feedback_instagram),
                        icon = HbIcons.SendFill,
                        tag = SETTINGS_FEEDBACK_INSTAGRAM_TAG,
                        onClick = { onAction(SettingsAction.FeedbackInstagram) },
                    ),
                )
            }
        },
    )
}

/**
 * SET-11.1: los seis accesos (Botón red social M «Según tema»; el correo, círculo `bg/subtle` de 48 con la «@» en
 * Label/M/Bold; la etiqueta Label/S `content/secondary` 8 debajo; repartidos a lo ancho) y, 16 debajo, el enlace en un campo con borde y radio 12 con «Copiar» (Button
 * Secondary S) a la derecha; tras copiar, «Enlace copiado» con el check (como Compartir perfil).
 */
@Composable
private fun InviteContent(copied: Boolean, onAction: (SettingsAction) -> Unit) {
    SheetMessage(stringResource(R.string.settings_invite_message), gap = HbSpacing.md)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        InviteTarget.entries.forEach { target ->
            InviteTargetItem(target, onClick = { onAction(SettingsAction.InviteShare(target)) })
        }
    }
    Spacer(Modifier.height(HbSpacing.md))
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    val linkLabel = stringResource(R.string.settings_invite_link_label)
    Row(
        Modifier
            .fillMaxWidth()
            .height(INVITE_FIELD_HEIGHT)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(start = HbSpacing.md, end = HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(
            text = INVITE_LINK_DISPLAY,
            style = HbTheme.type.bodyM,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "$linkLabel, $INVITE_LINK_DISPLAY" },
        )
        Spacer(Modifier.width(HbSpacing.xs))
        HbButton(
            text = stringResource(if (copied) R.string.profile_share_copied else R.string.settings_invite_copy),
            onClick = { onAction(SettingsAction.InviteCopy) },
            type = HbButtonType.Secondary,
            size = HbButtonSize.S,
            leadingIcon = if (copied) painterResource(HbIcons.CheckCircle) else null,
            modifier = Modifier.testTag(SETTINGS_INVITE_COPY_TAG),
        )
    }
}

@Composable
private fun InviteTargetItem(target: InviteTarget, onClick: () -> Unit) {
    val colors = HbTheme.colors
    val label = stringResource(target.label)
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .testTag(inviteTargetTag(target)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val network = target.network
        if (network != null) {
            // Sin clic ni nombre propios: los lleva la columna (con la etiqueta); aquí solo el ripple.
            HbSocialNetworkButton(
                network = network,
                contentDescription = null,
                onClick = null,
                size = HbSocialNetworkSize.M,
                color = HbSocialNetworkColor.Theme,
                interactionSource = source,
            )
        } else {
            Box(
                Modifier
                    .size(INVITE_TARGET_DIAMETER)
                    .clip(CircleShape)
                    .background(colors.bgSubtle)
                    .indication(source, hbRipple(colors.contentPrimary))
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                HbText(stringResource(R.string.settings_invite_mail_mark), HbTheme.type.labelMBold, maxLines = 1)
            }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(label, HbTheme.type.labelS, color = colors.contentSecondary, maxLines = 1, softWrap = false)
    }
}

/** El texto gris bajo el Sheet Header (Body/M `content/secondary`) y [gap] hasta el contenido (12 sobre una tarjeta). */
@Composable
private fun SheetMessage(text: String, gap: Dp = HbSpacing.sm) {
    HbText(text, HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(gap))
}

// --- Salidas a otras apps (las lanza la `Route`) ---

/**
 * Correo a [address] (`ACTION_SENDTO mailto:`, SET-09.1/10.1/11.1). Sin app de correo devuelve `false` (quien llama copia
 * la dirección y lo avisa).
 */
internal fun Context.sendMail(address: String?, subject: String? = null, body: String? = null): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        address?.let { putExtra(Intent.EXTRA_EMAIL, arrayOf(it)) }
        subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        body?.let { putExtra(Intent.EXTRA_TEXT, it) }
    }
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

/** Mensaje directo de Instagram a [account] (`https://ig.me/m/…`: la app de Instagram o el navegador). */
internal fun Context.openInstagramMessage(account: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$INSTAGRAM_DM_URL$account"))) }
}

/**
 * Comparte la app por [target] (B26): `ACTION_SEND` de texto a su app ([text] o solo [link] si no admite texto) y, si no
 * está instalada, la hoja del sistema; el correo, con `mailto:` (y la hoja si no hay app de correo).
 */
internal fun Context.shareInvite(target: InviteTarget, text: String, link: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = MIME_TEXT
        putExtra(Intent.EXTRA_TEXT, if (target.linkOnly) link else text)
    }
    val direct = when (val pkg = target.packageName) {
        null -> sendMail(address = null, body = text)
        else -> try {
            startActivity(Intent(send).setPackage(pkg))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
    if (!direct) runCatching { startActivity(Intent.createChooser(send, chooserTitle)) }
}

/** Correo de soporte: el de la 3.x hasta que se confirme el del Figma («soporte@hitbosss.com», B27). */
internal const val SUPPORT_EMAIL = "help@hitbosss.com"
internal const val FEEDBACK_EMAIL = "feedback@hitbosss.com"

/** Enlace de la app que se comparte (B26; sin ruta de invitación en el API, hueco 6). */
internal const val INVITE_LINK = "https://play.google.com/store/apps/details?id=com.hitbosss"
private val INVITE_LINK_DISPLAY = INVITE_LINK.removePrefix("https://")

/**
 * Cuenta de Instagram de HitBosss para «Mensaje de Instagram» (SET-10.1). No está en el Figma ni en el API (pregunta
 * de settings.md): mientras sea `null`, la fila no se enseña.
 */
internal val INSTAGRAM_DM_ACCOUNT: String? = null
private const val INSTAGRAM_DM_URL = "https://ig.me/m/"
private const val MIME_TEXT = "text/plain"

/** Medidas del marco SET-11.1: círculo de 48 y campo del enlace de 46. */
private val INVITE_TARGET_DIAMETER = HbSpacing.xl4
private val INVITE_FIELD_HEIGHT = 46.dp

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val SETTINGS_HELP_SHEET_TAG = "settings_help_sheet"
const val SETTINGS_SUPPORT_WRITE_TAG = "settings_support_write"
const val SETTINGS_SUPPORT_RULES_TAG = "settings_support_rules"
const val SETTINGS_FEEDBACK_MAIL_TAG = "settings_feedback_mail"
const val SETTINGS_FEEDBACK_INSTAGRAM_TAG = "settings_feedback_instagram"
const val SETTINGS_INVITE_COPY_TAG = "settings_invite_copy"
fun inviteTargetTag(target: InviteTarget) = "settings_invite_${target.name}"
