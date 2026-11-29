package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.BuildConfig
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tipo del Empty State (ficha 9.04, eje Type): los que faltan contenido (Vacío, Primero, Sin resultados) llevan el
 * fantasma del contenido; los de sistema (Error, Sin conexión, Permiso, Invitado), su emblema.
 */
enum class HbEmptyStateType { Empty, First, NoResults, Error, Offline, Permission, Guest }

/** Botón del Empty State: etiqueta en frase (el estilo la pasa a mayúsculas) y acción. */
data class HbEmptyAction(val label: String, val onClick: () -> Unit)

/**
 * Pantalla sin contenido del DS (ds-navigation-feedback.md, Empty State): emblema, título, mensaje y hasta dos botones,
 * todo centrado. Mientras carga, [HbSkeleton].
 *
 * Bloque de la ficha: 24 de margen a los lados y 40 arriba y abajo (en una pantalla de 390 con su margen de 16, mide
 * 358); emblema (fantasma de 254 de ancho o emblema de sistema de 106), título Title/L a 23, mensaje Body/M/Regular
 * `content/secondary` a 8 (ancho máximo 310, el del Figma), botones de 262 × 44 a 32 y 8 entre ellos (primario arriba,
 * secundario con contorno). Los textos son de cada pantalla; los del DS (Sin conexión, Error) están en
 * [HbEmptyStateDefaults]. No se desplaza solo: si en una pantalla baja o con letra grande no cabe, el desplazamiento
 * lo pone la pantalla (así se puede meter en una lista sin anidar dos desplazamientos verticales).
 *
 * TalkBack: el emblema y el fantasma son decorativos, el título es encabezado y el mensaje se lee después.
 *
 * @param title en frase («Todavía no hay Hits»); se pinta en mayúsculas.
 * @param modifier va al bloque. Quien lo usa lo centra en su área de contenido (el DS no fija la posición).
 * @param ghost solo Vacío, Primero y Sin resultados: el que se parezca al contenido que aparecerá (Primero, por defecto
 *   Filas · Primero; los demás, Filas). Sin resultados le añade la lupa.
 * @param systemIcon solo los de sistema: `painterResource(HbIcons.X)`; por defecto `error`, `wifi_off`, `videocam_off`
 *   y `person`.
 * @param primaryAction obligatoria en Error y Sin conexión (accesibilidad de la ficha: «siempre con texto y una
 *   acción»).
 * @param secondaryAction debajo del primario, con contorno (Permiso: «Ahora no»; Invitado: «Iniciar sesión»).
 * @param showEmblem `false` quita el emblema (o el fantasma) y su hueco: el bloque empieza en el título. Lo usa
 *   «Pantalla / Bloqueo» (Login/Flujo 10), que oculta el emblema y pone el isotipo encima del bloque.
 */
@Composable
fun HbEmptyState(
    type: HbEmptyStateType,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    ghost: HbGhostContent = if (type == HbEmptyStateType.First) HbGhostContent.RowsFirst else HbGhostContent.Rows,
    systemIcon: Painter? = null,
    primaryAction: HbEmptyAction? = null,
    secondaryAction: HbEmptyAction? = null,
    showEmblem: Boolean = true,
) {
    // Solo en debug: en release, una pantalla de error sin acción se pinta sin botón en vez de tumbar la app.
    if (BuildConfig.DEBUG) {
        require(primaryAction != null || (type != HbEmptyStateType.Error && type != HbEmptyStateType.Offline)) {
            "Error y Sin conexión van siempre con una acción (ds-navigation-feedback.md, Empty State)"
        }
    }
    val colors = HbTheme.colors
    Column(
        modifier = modifier.padding(horizontal = HbSpacing.xl, vertical = HbSpacing.xl3),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showEmblem) {
            val emblem = systemEmblem(type)
            if (emblem == null) {
                HbEmptyGhost(content = ghost, showSearchBadge = type == HbEmptyStateType.NoResults)
            } else {
                SystemEmblem(icon = systemIcon ?: painterResource(emblem), error = type == HbEmptyStateType.Error)
            }
            Spacer(Modifier.height(EMBLEM_TO_TITLE))
        }
        HbText(
            text = title,
            style = HbTheme.type.titleL,
            modifier = Modifier.widthIn(max = TEXT_MAX_WIDTH).semantics { heading() },
            color = colors.contentPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(
            text = message,
            style = HbTheme.type.bodyM,
            modifier = Modifier.widthIn(max = TEXT_MAX_WIDTH),
            color = colors.contentSecondary,
            textAlign = TextAlign.Center,
        )
        if (primaryAction != null || secondaryAction != null) {
            Spacer(Modifier.height(HbSpacing.xl2))
            Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                primaryAction?.let {
                    HbButton(text = it.label, onClick = it.onClick, modifier = Modifier.width(BUTTON_WIDTH))
                }
                secondaryAction?.let {
                    HbButton(
                        text = it.label,
                        onClick = it.onClick,
                        modifier = Modifier.width(BUTTON_WIDTH),
                        type = HbButtonType.Tertiary,
                    )
                }
            }
        }
    }
}

/** Atajos con los textos del DS para los casos de sistema que repiten todas las pantallas. */
object HbEmptyStateDefaults {

    /**
     * «Sin conexión» · «Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.» · «Reintentar».
     *
     * @param message el texto propio de la pantalla, si el Figma le da uno (LOG-01.A, RNK-01.5); `null` = el del DS.
     */
    @Composable
    fun Offline(onRetry: () -> Unit, modifier: Modifier = Modifier, message: String? = null) {
        HbEmptyState(
            type = HbEmptyStateType.Offline,
            title = stringResource(R.string.ds_empty_offline_title),
            message = message ?: stringResource(R.string.ds_empty_offline_message),
            modifier = modifier,
            primaryAction = HbEmptyAction(stringResource(R.string.ds_empty_retry), onRetry),
        )
    }

    /**
     * «Algo ha fallado» con el mensaje de la pantalla (el del DS es el del ranking: «No hemos podido cargar el ranking.
     * Inténtalo de nuevo en unos segundos.») y «Reintentar».
     */
    @Composable
    fun Error(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
        HbEmptyState(
            type = HbEmptyStateType.Error,
            title = stringResource(R.string.ds_empty_error_title),
            message = message,
            modifier = modifier,
            primaryAction = HbEmptyAction(stringResource(R.string.ds_empty_retry), onRetry),
        )
    }
}

/** Icono del emblema de sistema por tipo (tabla de la spec); `null` = lleva fantasma. */
@DrawableRes
private fun systemEmblem(type: HbEmptyStateType): Int? = when (type) {
    HbEmptyStateType.Empty, HbEmptyStateType.First, HbEmptyStateType.NoResults -> null
    HbEmptyStateType.Error -> HbIcons.Error
    HbEmptyStateType.Offline -> HbIcons.WifiOff
    HbEmptyStateType.Permission -> HbIcons.VideocamOffFill
    HbEmptyStateType.Guest -> HbIcons.PersonFill
}

/**
 * Emblema de sistema: aro de 106 con borde 1 `border/default` y fondo transparente, disco de 80 en `bg/subtle`
 * (`bg/error-subtle` en Error) e icono de 32 en `content/primary` (`content/error` en Error).
 */
@Composable
private fun SystemEmblem(icon: Painter, error: Boolean) {
    val c = HbTheme.colors
    Box(
        modifier = Modifier.size(EMBLEM_SIZE).border(HbBorder.thin, c.borderDefault, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(EMBLEM_DISC).background(if (error) c.bgErrorSubtle else c.bgSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(EMBLEM_ICON),
                tint = if (error) c.contentError else c.contentPrimary,
            )
        }
    }
}

/**
 * Del emblema (o el fantasma) a la caja del título: 23 en la hoja y en la ficha (línea base del título a 45,3 del
 * emblema, con la caja de 28 de Title/L); la spec redondea a 24.
 */
private val EMBLEM_TO_TITLE = 23.dp

private val EMBLEM_SIZE = 106.dp
private val EMBLEM_DISC = 80.dp
private val EMBLEM_ICON = 32.dp

/** Ancho máximo de título y mensaje: 358 − 2 × 24 (el mensaje del Figma parte las líneas a ese ancho). */
private val TEXT_MAX_WIDTH = 310.dp
private val BUTTON_WIDTH = 262.dp

@Preview(name = "Claro", widthDp = 390, heightDp = 1200)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 1200, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbEmptyStatePreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(horizontal = HbSpacing.md)) {
            HbEmptyState(
                type = HbEmptyStateType.NoResults,
                title = stringResource(R.string.common_unexpected_error),
                message = stringResource(R.string.common_unexpected_error_msg),
            )
            HbEmptyStateDefaults.Offline(onRetry = {})
            HbEmptyState(
                type = HbEmptyStateType.Guest,
                title = stringResource(R.string.auth_create_account),
                message = stringResource(R.string.common_unexpected_error_msg),
                primaryAction = HbEmptyAction(stringResource(R.string.auth_create_account)) {},
                secondaryAction = HbEmptyAction(stringResource(R.string.auth_sign_in)) {},
            )
        }
    }
}
