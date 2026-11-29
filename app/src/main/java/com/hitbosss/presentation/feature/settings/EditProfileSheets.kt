package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.components.hbRipple
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import kotlinx.coroutines.launch

/**
 * SET-01.2 «Foto principal»: tarjeta con «Elegir de la galería» y «Hacer una foto» (los dos con `image`, como el Figma).
 * Sin «Eliminar foto»: va en el enlace de la fila de foto (Petición 07, SET-N02).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoSheet(
    onAction: (EditProfileAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    HbModalSheet(
        onDismissRequest = { onAction(EditProfileAction.CloseSheet) },
        title = stringResource(R.string.settings_edit_photo_sheet),
        sheetState = sheetState,
    ) {
        val radius = HbRadius.sm
        val shape = RoundedCornerShape(radius)
        Column(
            Modifier
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl3)
                .fillMaxWidth()
                .hbElevation(HbElevation.Raised, shape)
                .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
                .testTag(EDIT_PROFILE_PHOTO_SHEET_TAG),
        ) {
            HbListItem(
                label = stringResource(R.string.auth_profile_photo_gallery),
                onClick = { onAction(EditProfileAction.ChooseGallery) },
                icon = painterResource(HbIcons.ImageFill),
                shape = RoundedCornerShape(topStart = radius, topEnd = radius),
            )
            HbListItem(
                label = stringResource(R.string.auth_profile_photo_camera),
                onClick = { onAction(EditProfileAction.TakePhoto) },
                icon = painterResource(HbIcons.ImageFill),
                showDivider = false,
                shape = RoundedCornerShape(bottomStart = radius, bottomEnd = radius),
            )
        }
    }
}

/**
 * SET-01.4 «Añadir red social»: una Option Row por red; las ya añadidas marcadas («Ya añadida») y las demás «Añadir tu
 * cuenta». Elegir una cierra la hoja y añade su campo con el foco.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SocialSheet(
    added: Set<SocialPlatform>,
    onAction: (EditProfileAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scope = rememberCoroutineScope()
    HbModalSheet(
        onDismissRequest = { onAction(EditProfileAction.CloseSheet) },
        title = stringResource(R.string.settings_edit_social_add),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                // 9 redes: en pantallas bajas no caben todas.
                .verticalScroll(rememberScrollState())
                .padding(bottom = HbSpacing.xl3)
                .selectableGroup()
                .testTag(EDIT_PROFILE_SOCIAL_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            SocialPlatform.entries.forEach { platform ->
                val isAdded = platform in added
                HbOptionRow(
                    label = stringResource(platform.label),
                    note = stringResource(if (isAdded) R.string.settings_edit_social_added else R.string.settings_edit_social_add_account),
                    selected = isAdded,
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            onAction(EditProfileAction.AddSocial(platform))
                        }
                    },
                )
            }
        }
    }
}

/**
 * Selector de país (sin dibujo en Editar perfil, settings.md Pregunta 9): hoja alta «País» con el buscador de la ficha
 * (sin tildes ni mayúsculas, por nombre o código) y la lista de países en el idioma de la app, el actual marcado. Tocar
 * uno lo elige y cierra.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CountrySheet(
    state: EditProfileUiState,
    onAction: (EditProfileAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val focusManager = LocalFocusManager.current
    val list = rememberLazyListState()
    val results = state.countryResults
    val selected = state.form.countryCode
    LaunchedEffect(state.countries.isNotEmpty()) {
        val index = state.countries.indexOfFirst { it.code == selected }
        if (index > 0) list.scrollToItem(index)
    }
    HbModalSheet(
        onDismissRequest = { onAction(EditProfileAction.CloseSheet) },
        title = stringResource(R.string.settings_edit_country),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(COUNTRY_SHEET_HEIGHT)
                .padding(horizontal = HbSpacing.screenHorizontal)
                .testTag(EDIT_PROFILE_COUNTRY_SHEET_TAG),
        ) {
            HbSearchField(
                query = state.countryQuery,
                onQueryChange = { onAction(EditProfileAction.CountryQueryChanged(it)) },
                placeholder = stringResource(R.string.auth_profile_country_search),
                onSearch = { focusManager.clearFocus() },
            )
            Spacer(Modifier.size(HbSpacing.xs))
            if (state.countries.isNotEmpty() && results.isEmpty()) {
                HbEmptyState(
                    type = HbEmptyStateType.NoResults,
                    title = stringResource(R.string.auth_profile_country_no_results_title),
                    message = stringResource(R.string.auth_profile_country_no_results_message, state.countryQuery.trim()),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LazyColumn(Modifier.weight(1f), state = list) {
                    items(results, key = { it.code }) { country ->
                        CountryRow(country, country.code == selected) {
                            focusManager.clearFocus()
                            onAction(EditProfileAction.CountrySelected(country.code))
                        }
                    }
                }
            }
        }
    }
}

/** Fila del selector (la del buscador de la ficha, LOG-06.7): 56, bandera de 32 × 23, nombre, código y, si es el suyo, check. */
@Composable
private fun CountryRow(country: CountryData.Country, selected: Boolean, onClick: () -> Unit) {
    val colors = HbTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = COUNTRY_ROW_HEIGHT - HbBorder.thin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (HbFlags.forCode(country.code) != null) {
                HbFlag(country.code, Modifier.size(FLAG_WIDTH, FLAG_HEIGHT))
            } else {
                Spacer(Modifier.size(FLAG_WIDTH, FLAG_HEIGHT))
            }
            Spacer(Modifier.width(HbSpacing.md))
            HbText(
                country.name,
                HbTheme.type.titleM,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(country.code, HbTheme.type.labelM, color = colors.contentTertiary, maxLines = 1)
            if (selected) {
                Spacer(Modifier.width(HbSpacing.xs))
                Icon(
                    painterResource(HbIcons.Check),
                    contentDescription = null,
                    modifier = Modifier.size(CHECK_SIZE),
                    tint = colors.contentPrimary,
                )
            }
        }
        HbDivider()
    }
}

/**
 * Capa tocable encima de un campo de solo lectura (fecha, país): botón con la etiqueta y el valor para TalkBack, ripple
 * y sin dar el foco al texto de debajo.
 */
@Composable
internal fun Modifier.hbPickerClick(label: String, value: String, onClick: () -> Unit): Modifier = this
    .clickable(
        interactionSource = null,
        indication = hbRipple(HbTheme.colors.contentPrimary),
        role = Role.Button,
        onClick = onClick,
    )
    .semantics(mergeDescendants = true) {
        contentDescription = label
        if (value.isNotEmpty()) stateDescription = value
        role = Role.Button
    }

/** El campo de debajo de [hbPickerClick]: ni foco ni nodo propio para TalkBack (lo dice la capa de encima). */
internal fun Modifier.hbPickerFieldBehind(): Modifier = this
    .focusProperties { canFocus = false }
    .clearAndSetSemantics {}

internal const val EDIT_PROFILE_PHOTO_SHEET_TAG = "edit_profile_photo_sheet"
internal const val EDIT_PROFILE_SOCIAL_SHEET_TAG = "edit_profile_social_sheet"
internal const val EDIT_PROFILE_COUNTRY_SHEET_TAG = "edit_profile_country_sheet"

private const val COUNTRY_SHEET_HEIGHT = 0.85f
private val COUNTRY_ROW_HEIGHT = 56.dp
private val FLAG_WIDTH = 32.dp
private val FLAG_HEIGHT = 23.dp
private val CHECK_SIZE = 20.dp
