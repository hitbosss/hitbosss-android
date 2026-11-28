package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.material3.ripple
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.tutorial.TutorialTarget

/** Acciones de la fila superior de la cabecera (C1): las de mi ficha o las del perfil de otro. */
sealed interface HbProfileHeaderActions {
    /** Mi ficha. [onBack]: la flecha atrás cuando está apilada (`Routes.UserProfile`); `null` en la pestaña Perfil. */
    data class Own(
        val onShare: () -> Unit,
        val onEdit: () -> Unit,
        val onSettings: () -> Unit,
        val onBack: (() -> Unit)? = null,
    ) : HbProfileHeaderActions

    /**
     * Perfil de otro (Header Nav del Figma): volver, la etiqueta de la pantalla de origen ([origin], Q22; `null` = sin
     * etiqueta) y los tres puntos de «Opciones del perfil» ([onMore]; `null` = sin ellos).
     */
    data class Other(
        val onBack: () -> Unit,
        val origin: String? = null,
        val onMore: (() -> Unit)? = null,
    ) : HbProfileHeaderActions
}

/** Una cifra de la fila de datos: el valor y su unidad (`null` = sin unidad: «—», «5'11"»). */
@Immutable
data class HbProfileFigure(val value: String, val unit: String?)

/** Una red de la cabecera: su nombre (para TalkBack), su glifo y su enlace. */
@Immutable
data class HbProfileSocial(val name: String, @DrawableRes val icon: Int, val url: String)

/**
 * Lo que pinta la cabecera debajo de la fila superior: los datos del competidor, el esqueleto mientras carga (B6) o
 * nada (error sin datos: solo la fila superior, para poder ir a Ajustes).
 */
sealed interface HbProfileHeaderContent {
    /**
     * @param countryCode para la bandera y el código («ES»); sin él, no se pintan (Q8).
     * @param gender «Hombre» / «Mujer»; `null` si no tiene (Q8).
     */
    @Immutable
    data class Data(
        val username: String,
        val photoUrl: String?,
        val countryCode: String?,
        val gender: String?,
        val socials: List<HbProfileSocial>,
        val weight: HbProfileFigure,
        val height: HbProfileFigure,
        val age: HbProfileFigure,
    ) : HbProfileHeaderContent

    data object Loading : HbProfileHeaderContent
    data object None : HbProfileHeaderContent
}

/**
 * Cabecera de la ficha (profile.md C1), siempre oscura (`HbTheme(darkTheme = true)`, como las piezas de B9) y a sangre
 * bajo la barra de estado (el inset va dentro del fondo; los iconos de la barra los pone la pantalla).
 *
 * - **Fondo**: la textura con el tajo rojo del Figma («Cabecera perfil»: un recorte de `perfil-portadas` estirado a la
 *   cabecera, con el negro al 40 % encima ya aplicado en [R.drawable.im_profile_cover]).
 * - **Fila superior** (48; con la barra de estado de 40 del Figma Android, centrada a 64 del borde como el marco): en
 *   la mía, «Perfil» (Title/L) a 16 (apilada, tras la flecha atrás de la de otro) y Compartir · Editar · Ajustes (botones Ghost de 48 con los centros a 116, 72 y 28
 *   del borde, 44 entre ellos, como el Header del DS); en la de otro, volver (centro a 28), la etiqueta del origen
 *   (Label/M/SemiBold, `content/secondary`, a 60 del borde como el marco PRF-06.1) y los tres puntos (centro a 28 del borde).
 * - **Identidad** (8 debajo): Avatar XL con anillo de marca (104 con el anillo) a 12 del borde y, a 12 de él y centrado
 *   en su alto, el usuario (Display/M), bandera 22 × 16 · 8 · «ES · HOMBRE» (Label/L, `content/secondary`, 8 a cada lado del punto) y las redes
 *   (círculos de 28 en blanco al 20 % con el glifo de 16, 8 entre ellos; se tocan en 48).
 * - **Datos** (16 debajo, 20 al fondo): tres columnas iguales a 16 de los bordes con la etiqueta (Label/S/SemiBold,
 *   `content/secondary`) y, 4 debajo, la cifra (Figure/L) con la unidad (Label/M, `content/secondary`) en su línea base.
 *
 * Medidas sacadas del marco PRF-01.1 (Perfil/Flujo 01): 248 bajo la barra de estado (con la de 40, 288; el marco, 287).
 *
 * @param onOpenPhoto tocar la foto (visor PRF-08.1); `null` = no se puede tocar (sin foto no abre nada, B8).
 */
@Composable
fun HbProfileHeader(
    actions: HbProfileHeaderActions,
    content: HbProfileHeaderContent,
    modifier: Modifier = Modifier,
    onOpenSocial: (url: String) -> Unit = {},
    onOpenPhoto: (() -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets.statusBars,
) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        Column(
            modifier
                .fillMaxWidth()
                .background(colors.bgCanvas)
                .paint(painterResource(R.drawable.im_profile_cover), contentScale = ContentScale.FillBounds)
                .windowInsetsPadding(windowInsets),
        ) {
            TopRow(actions)
            when (content) {
                is HbProfileHeaderContent.Data -> {
                    Spacer(Modifier.height(HbSpacing.xs))
                    Identity(content, onOpenSocial, onOpenPhoto)
                    Spacer(Modifier.height(HbSpacing.md))
                    Figures(content)
                    Spacer(Modifier.height(HbSpacing.lg))
                }
                HbProfileHeaderContent.Loading -> {
                    Spacer(Modifier.height(HbSpacing.xs))
                    HeaderSkeleton()
                    Spacer(Modifier.height(HbSpacing.lg))
                }
                HbProfileHeaderContent.None -> Spacer(Modifier.height(HbSpacing.xs))
            }
        }
    }
}

@Composable
private fun TopRow(actions: HbProfileHeaderActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(TOP_ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (actions) {
            is HbProfileHeaderActions.Own -> {
                // Apilada: la flecha como en la de otro (centro a 28) y el título a 8 de ella.
                if (actions.onBack != null) {
                    Box(Modifier.padding(start = SLOT_EDGE)) {
                        ActionSlot(HbIcons.ArrowBack, stringResource(R.string.ds_header_back), actions.onBack)
                    }
                }
                HbText(
                    stringResource(R.string.profile_title),
                    HbTheme.type.titleL,
                    Modifier
                        .weight(1f)
                        .padding(start = if (actions.onBack != null) HbSpacing.xs else HbSpacing.screenHorizontal)
                        .semantics { heading() },
                    maxLines = 1,
                )
                Row(
                    Modifier.padding(end = SLOT_EDGE),
                    horizontalArrangement = Arrangement.spacedBy(ACTION_SPACING),
                ) {
                    ActionSlot(
                        HbIcons.ShareFill,
                        stringResource(R.string.profile_action_share),
                        actions.onShare,
                        Modifier.hbCoachMarkTarget(TutorialTarget.ProfileShare),
                    )
                    ActionSlot(HbIcons.EditFill, stringResource(R.string.profile_action_edit), actions.onEdit)
                    ActionSlot(HbIcons.SettingsFill, stringResource(R.string.profile_action_settings), actions.onSettings)
                }
            }
            is HbProfileHeaderActions.Other -> {
                Box(Modifier.padding(start = SLOT_EDGE)) {
                    ActionSlot(HbIcons.ArrowBack, stringResource(R.string.ds_header_back), actions.onBack)
                }
                Box(Modifier.weight(1f).padding(start = HbSpacing.xs, end = HbSpacing.xs)) {
                    if (actions.origin != null) {
                        HbText(actions.origin, HbTheme.type.labelMSemiBold, color = HbTheme.colors.contentSecondary, maxLines = 1)
                    }
                }
                if (actions.onMore != null) {
                    Box(Modifier.padding(end = SLOT_EDGE)) {
                        ActionSlot(HbIcons.MoreVert, stringResource(R.string.profile_options_title), actions.onMore)
                    }
                }
            }
        }
    }
}

/**
 * Hueco de 48 para un botón: las posiciones no dependen de la zona táctil mínima del entorno. [buttonModifier] va al
 * botón (el resaltado del tutorial, TUT-02.4).
 */
@Composable
private fun ActionSlot(@DrawableRes icon: Int, label: String, onClick: () -> Unit, buttonModifier: Modifier = Modifier) {
    Box(Modifier.requiredSize(SLOT_SIZE), contentAlignment = Alignment.Center) {
        HbIconButton(icon = painterResource(icon), contentDescription = label, onClick = onClick, modifier = buttonModifier)
    }
}

@Composable
private fun Identity(content: HbProfileHeaderContent.Data, onOpenSocial: (String) -> Unit, onOpenPhoto: (() -> Unit)?) {
    val colors = HbTheme.colors
    Row(Modifier.padding(start = AVATAR_START), verticalAlignment = Alignment.CenterVertically) {
        HbAvatar(
            username = content.username,
            photoUrl = content.photoUrl,
            size = HbAvatarSize.XL,
            ring = HbAvatarRing.Brand,
            ringGapColor = colors.bgCanvas,
            onClick = onOpenPhoto,
        )
        Spacer(Modifier.width(HbSpacing.sm))
        Column(Modifier.padding(end = HbSpacing.md)) {
            HbText(
                content.username,
                HbTheme.type.displayM,
                Modifier.semantics { heading() },
                maxLines = 1,
            )
            val parts = listOfNotNull(content.countryCode, content.gender)
            if (parts.isNotEmpty()) {
                Spacer(Modifier.height(HbSpacing.xs2))
                // «ES · HOMBRE» con 8 a cada lado del punto (medido en el marco); TalkBack lo lee de una vez.
                val separator = stringResource(R.string.profile_separator)
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = parts.joinToString(" $separator ") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
                ) {
                    if (content.countryCode != null) HbFlag(content.countryCode, Modifier.size(FLAG_WIDTH, FLAG_HEIGHT))
                    parts.forEachIndexed { index, part ->
                        if (index > 0) HbText(separator, HbTheme.type.labelL, color = colors.contentSecondary)
                        HbText(part, HbTheme.type.labelL, color = colors.contentSecondary, maxLines = 1)
                    }
                }
            }
            if (content.socials.isNotEmpty()) {
                Spacer(Modifier.height(HbSpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                    content.socials.forEach { SocialButton(it) { onOpenSocial(it.url) } }
                }
            }
        }
    }
}

/**
 * Botón de una red: círculo de 28 en blanco al 20 % con su glifo blanco de 16. Ocupa 28 en la fila; la zona táctil y
 * el nodo de accesibilidad miden 48 (desbordan centrados sin mover nada) y el ripple se queda en el círculo.
 */
@Composable
private fun SocialButton(social: HbProfileSocial, onClick: () -> Unit) {
    val colors = HbTheme.colors
    val label = stringResource(R.string.profile_social_open, social.name)
    val source = remember { MutableInteractionSource() }
    Box(Modifier.size(SOCIAL_SIZE), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .wrapContentSize(unbounded = true)
                .minimumInteractiveComponentSize()
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(SOCIAL_SIZE)
                    .clip(CircleShape)
                    .background(colors.contentPrimary.copy(alpha = SOCIAL_ALPHA))
                    .indication(source, ripple()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(social.icon),
                    contentDescription = null,
                    tint = colors.contentPrimary,
                    modifier = Modifier.size(SOCIAL_ICON_SIZE),
                )
            }
        }
    }
}

@Composable
private fun Figures(content: HbProfileHeaderContent.Data) {
    Row(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
        Figure(stringResource(R.string.profile_weight), content.weight)
        Figure(stringResource(R.string.profile_height), content.height)
        Figure(stringResource(R.string.profile_age), content.age)
    }
}

/** Etiqueta y cifra con su unidad: un nodo para TalkBack («Peso: 92,4 kg»). */
@Composable
private fun RowScope.Figure(label: String, figure: HbProfileFigure) {
    val colors = HbTheme.colors
    val spoken = listOfNotNull(figure.value, figure.unit).joinToString(" ")
    Column(
        Modifier
            .weight(1f)
            .clearAndSetSemantics { contentDescription = "$label: $spoken" },
    ) {
        HbText(label, HbTheme.type.labelSSemiBold, color = colors.contentSecondary, maxLines = 1)
        Spacer(Modifier.height(HbSpacing.xs2))
        Row {
            HbText(figure.value, HbTheme.type.figureL, Modifier.alignByBaseline(), maxLines = 1)
            if (figure.unit != null) {
                Spacer(Modifier.width(HbSpacing.xs2))
                HbText(figure.unit, HbTheme.type.labelM, Modifier.alignByBaseline(), color = colors.contentSecondary, maxLines = 1)
            }
        }
    }
}

/** Esqueleto de la identidad y los datos (B6), con el brillo del DS; TalkBack lee un «Cargando». */
@Composable
private fun HeaderSkeleton() {
    val loading = stringResource(R.string.ds_loading)
    Column(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = loading }
            .hbShimmer(),
    ) {
        Row(Modifier.padding(start = AVATAR_START), verticalAlignment = Alignment.CenterVertically) {
            HbSkeletonBlock(AVATAR_OUTER, AVATAR_OUTER, shape = CircleShape)
            Spacer(Modifier.width(HbSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                HbSkeletonBlock(SKELETON_NAME_WIDTH, SKELETON_NAME_HEIGHT)
                HbSkeletonBlock(SKELETON_LINE_WIDTH, SKELETON_LINE_HEIGHT)
            }
        }
        Spacer(Modifier.height(HbSpacing.md))
        Row(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
            repeat(FIGURE_COLUMNS) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                    HbSkeletonBlock(SKELETON_LABEL_WIDTH, SKELETON_LINE_HEIGHT)
                    HbSkeletonBlock(SKELETON_FIGURE_WIDTH, SKELETON_FIGURE_HEIGHT)
                }
            }
        }
    }
}

/** Medidas del marco PRF-01.1 (no son tokens: son de esta cabecera). */
private val TOP_ROW_HEIGHT = 48.dp
private val SLOT_SIZE = 48.dp
private val SLOT_EDGE = 4.dp
private val ACTION_SPACING = (-4).dp
private val AVATAR_START = 12.dp
private val AVATAR_OUTER = 104.dp
private val FLAG_WIDTH = 22.dp
private val FLAG_HEIGHT = 16.dp
private val SOCIAL_SIZE = 28.dp
private val SOCIAL_ICON_SIZE = 16.dp
private const val SOCIAL_ALPHA = 0.2f
private const val FIGURE_COLUMNS = 3
private val SKELETON_NAME_WIDTH = 180.dp
private val SKELETON_NAME_HEIGHT = 28.dp
private val SKELETON_LINE_WIDTH = 120.dp
private val SKELETON_LINE_HEIGHT = 12.dp
private val SKELETON_LABEL_WIDTH = 48.dp
private val SKELETON_FIGURE_WIDTH = 72.dp
private val SKELETON_FIGURE_HEIGHT = 28.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProfileHeaderPreview() {
    HbTheme {
        Column {
            HbProfileHeader(
                actions = HbProfileHeaderActions.Own({}, {}, {}),
                content = HbProfileHeaderContent.Data(
                    username = "marcos_vidal",
                    photoUrl = null,
                    countryCode = "ES",
                    gender = stringResource(R.string.profile_gender_male),
                    socials = listOf(HbProfileSocial(stringResource(R.string.profile_social_instagram), R.drawable.ic_social_instagram, "")),
                    weight = HbProfileFigure("92,4", "kg"),
                    height = HbProfileFigure("1,83", stringResource(R.string.profile_height_meters)),
                    age = HbProfileFigure("27", pluralStringResource(R.plurals.profile_age_years, 27)),
                ),
                windowInsets = WindowInsets(0),
            )
            HbProfileHeader(HbProfileHeaderActions.Other(onBack = {}, origin = stringResource(R.string.profile_origin_ranking), onMore = {}), HbProfileHeaderContent.Loading, windowInsets = WindowInsets(0))
        }
    }
}
