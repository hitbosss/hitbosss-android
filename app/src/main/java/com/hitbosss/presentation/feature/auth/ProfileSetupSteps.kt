package com.hitbosss.presentation.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatFeetInches
import com.hitbosss.core.format.formatHeightMeters
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.BodyWeight
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.components.hbRipple
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.settings.CountryData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Lo que pinta la tarjeta en el paso actual (los textos y cifras ya formateados en el idioma de la app). */
@Composable
internal fun ProfileSetupUiState.cardContent(): CompetitorCardContent {
    val locale = hbResourceLocale()
    return CompetitorCardContent(
        username = username,
        photo = photo,
        // Desde el nombre libre (06.4) y mientras no hay foto.
        addPhotoBadge = step != ProfileSetupStep.Username || usernameAvailable,
        countryCode = countryCode,
        gender = gender?.let { stringResource(it.labelRes) },
        weight = weight?.let { CompetitorCardValue(formatCount(it.value, locale), it.unit.symbol) },
        height = height?.let {
            if (it.unit == HeightUnit.Cm) {
                CompetitorCardValue(formatHeightMeters(it.value, locale), stringResource(R.string.auth_profile_card_meters))
            } else {
                CompetitorCardValue(formatFeetInches(it.value))
            }
        },
        age = age?.let { CompetitorCardValue(formatCount(it, locale), pluralStringResource(R.plurals.auth_profile_card_years, it)) },
        highlight = when (step) {
            ProfileSetupStep.Gender -> CompetitorCardField.Gender
            ProfileSetupStep.BirthDate -> CompetitorCardField.Age
            ProfileSetupStep.Height -> CompetitorCardField.Height
            ProfileSetupStep.Weight -> CompetitorCardField.Weight
            else -> null
        },
        compact = step == ProfileSetupStep.Country && countryChosen,
    )
}

private val Gender.labelRes: Int
    get() = when (this) {
        Gender.Male -> R.string.common_male
        Gender.Female -> R.string.common_female
    }

/** El botón «Continuar» anclado de los pasos (B45: activo solo con el dato del paso). */
@Composable
private fun ContinueButton(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit) {
    HbButton(
        text = stringResource(R.string.common_continue),
        onClick = { onAction(ProfileSetupAction.Continue) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ProfileSetupTags.CONTINUE),
        enabled = state.canContinue,
        loading = state.saving,
    )
}

// LOG-06.5 — Foto

/**
 * Foto (LOG-06.5, x2560): «Hacer una foto» (cámara del sistema) y «Elegir de la galería» (selector de fotos) en dos filas
 * de 56 a 16 entre ellas y, abajo, «Ahora no» (Button Link) o, si ya hay foto (se volvió atrás desde el país), «Continuar».
 * Mientras se prepara la foto elegida, las filas no responden y el botón de abajo gira.
 */
@Composable
internal fun PhotoStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_photo_overline),
        title = stringResource(R.string.auth_profile_photo_title),
        subtitle = stringResource(R.string.auth_profile_photo_subtitle),
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        bottom = {
            if (state.photo != null) {
                ContinueButton(state, onAction)
            } else {
                HbButton(
                    text = stringResource(R.string.auth_profile_photo_skip),
                    onClick = { onAction(ProfileSetupAction.SkipPhoto) },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag(ProfileSetupTags.SKIP_PHOTO),
                    type = HbButtonType.Link,
                    loading = state.preparingPhoto,
                )
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            PhotoOptionRow(
                icon = HbIcons.Cameraswitch,
                label = stringResource(R.string.auth_profile_photo_camera),
                enabled = !state.preparingPhoto,
                onClick = { onAction(ProfileSetupAction.TakePhoto) },
            )
            PhotoOptionRow(
                icon = HbIcons.ImageFill,
                label = stringResource(R.string.auth_profile_photo_gallery),
                enabled = !state.preparingPhoto,
                onClick = { onAction(ProfileSetupAction.ChoosePhoto) },
            )
        }
    }
}

/**
 * Fila de la foto (medida en x2560): 56 de alto, `bg/subtle` con radio 16, `[16] icono 24 [16] etiqueta (Title/S) …
 * chevron 20 (content/tertiary) [16]`. El Figma la llama List Item, pero no es la ficha del DS (fondo, radio, letra e icono
 * distintos): se dibuja como la pantalla (ver Contradicciones). Toda la fila es un botón.
 */
@Composable
private fun PhotoOptionRow(@DrawableRes icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Row(
        Modifier
            .fillMaxWidth()
            .height(PHOTO_ROW_HEIGHT)
            .clip(shape)
            .background(colors.bgSubtle)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(PHOTO_ICON), tint = colors.contentPrimary)
        Spacer(Modifier.width(HbSpacing.md))
        HbText(label, HbTheme.type.titleS, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(
            painterResource(HbIcons.ChevronForward),
            contentDescription = null,
            modifier = Modifier.size(CHEVRON_SIZE),
            tint = colors.contentTertiary,
        )
    }
}

// LOG-06.6 / 06.7 / 06.8 — País

/**
 * País (LOG-06.6, x3070; 06.7 x3580; 06.8 x4090): el buscador (DS `Search Field`) y debajo la rueda de países centrada en
 * el elegido (preseleccionado por la región). Con algo escrito (06.7) se esconden el sobretítulo, el título y el subtítulo,
 * la rueda deja sitio a la lista filtrada y «Continuar» se va (el teclado ocupa lo de abajo). Tocar un país de la lista
 * cierra el teclado, vacía el buscador y centra la rueda en él, con la tarjeta compacta (06.8). «Buscar» del teclado lo
 * cierra.
 */
@Composable
internal fun CountryStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val searching = state.searchingCountry
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_country_overline),
        title = stringResource(R.string.auth_profile_country_title),
        subtitle = stringResource(R.string.auth_profile_country_subtitle),
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        showQuestion = !searching,
        bottom = if (searching) null else { { ContinueButton(state, onAction) } },
    ) {
        HbSearchField(
            query = state.countryQuery,
            onQueryChange = { onAction(ProfileSetupAction.CountryQueryChanged(it)) },
            placeholder = stringResource(R.string.auth_profile_country_search),
            modifier = Modifier.testTag(ProfileSetupTags.COUNTRY_SEARCH),
            onSearch = { focusManager.clearFocus() },
        )
        if (searching) {
            Spacer(Modifier.height(HbSpacing.md))
            if (state.countryResults.isEmpty()) {
                HbEmptyState(
                    type = HbEmptyStateType.NoResults,
                    title = stringResource(R.string.auth_profile_country_no_results_title),
                    message = stringResource(R.string.auth_profile_country_no_results_message, state.countryQuery.trim()),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                state.countryResults.forEach { country ->
                    CountryResultRow(country) {
                        focusManager.clearFocus()
                        onAction(ProfileSetupAction.CountrySelected(country.code, fromSearch = true))
                    }
                }
            }
        } else {
            Spacer(Modifier.height(SEARCH_TO_WHEEL))
            CountryWheel(state, onAction)
        }
    }
}

/**
 * La rueda de países (medida en x3070): la central (60 de alto, `bg/subtle`, borde `border/brand` de 1, radio 16) con la
 * bandera de 48 × 35, el nombre en Display/M y el código en Label/L `content/tertiary` a la derecha; dos a cada lado de
 * 36 con la bandera de 30 × 22 y el nombre en Title/L `content/tertiary` al 65 % y al 35 % (banderas incluidas).
 */
@Composable
private fun CountryWheel(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit) {
    val countries = state.countries
    if (countries.isEmpty()) return
    val colors = HbTheme.colors
    val selected = countries.indexOfFirst { it.code == state.countryCode }.coerceAtLeast(0)
    val shape = RoundedCornerShape(HbRadius.md)
    ProfileSetupWheel(
        count = countries.size,
        selectedIndex = selected,
        onSelectedChange = { onAction(ProfileSetupAction.CountrySelected(countries[it].code, fromSearch = false)) },
        metrics = COUNTRY_WHEEL,
        contentDescription = stringResource(R.string.auth_profile_country_title),
        stateDescription = { countries[it].name },
        modifier = Modifier.testTag(ProfileSetupTags.COUNTRY_WHEEL),
        center = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.bgSubtle, shape)
                    .border(HbBorder.thin, colors.borderBrand, shape),
            )
        },
    ) { index, centered ->
        val country = countries[index]
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (centered) HbSpacing.md + HbBorder.thin else HbSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CountryFlag(country.code, if (centered) BIG_FLAG else SMALL_FLAG)
            Spacer(Modifier.width(HbSpacing.md))
            HbText(
                country.name,
                if (centered) HbTheme.type.displayM else HbTheme.type.titleL,
                modifier = Modifier.weight(1f),
                color = if (centered) colors.contentPrimary else colors.contentTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (centered) {
                Spacer(Modifier.width(HbSpacing.xs))
                HbText(country.code, HbTheme.type.labelL, color = colors.contentTertiary, maxLines = 1)
            }
        }
    }
}

/** Fila de la lista del buscador (LOG-06.7, x3580): 56, bandera de 32 × 23, nombre en Title/M, código y divisor. */
@Composable
private fun CountryResultRow(country: CountryData.Country, onClick: () -> Unit) {
    val colors = HbTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = RESULT_ROW_HEIGHT - HbBorder.thin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CountryFlag(country.code, RESULT_FLAG)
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
        }
        HbDivider()
    }
}

/** La bandera del país a [size] (ancho; el alto sale de 11 × 8); sin bandera en el DS, el hueco para alinear el nombre. */
@Composable
private fun CountryFlag(code: String, size: FlagSize) {
    if (HbFlags.forCode(code) != null) {
        HbFlag(code, Modifier.size(size.width, size.height))
    } else {
        Spacer(Modifier.size(size.width, size.height))
    }
}

/** Ancho y alto de una bandera. */
private class FlagSize(val width: Dp, val height: Dp)

// LOG-06.9 — Género

/**
 * Género (LOG-06.9, x4600): dos tarjetas a 8 (250 de alto, radio 16) con la foto a sangre y la palabra en Display/M
 * blanca abajo a la izquierda, a 14 del filo. Elegida: la foto en color, borde `border/brand` de 2 e insignia roja con check (28, a 12 de
 * la esquina); la otra, en blanco y negro con borde `border/default` de 1. Tocar una la elige y el paso avanza solo.
 */
@Composable
internal fun GenderStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_gender_overline),
        title = stringResource(R.string.auth_profile_gender_title),
        subtitle = stringResource(R.string.auth_profile_gender_subtitle),
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        bottom = null,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            Gender.entries.forEach { gender ->
                GenderCard(
                    gender = gender,
                    selected = state.gender == gender,
                    onClick = { onAction(ProfileSetupAction.GenderSelected(gender)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GenderCard(gender: Gender, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    Box(
        modifier
            .height(GENDER_CARD_HEIGHT)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(
                width = if (selected) HbBorder.thick else HbBorder.thin,
                color = if (selected) colors.borderBrand else colors.borderDefault,
                shape = shape,
            )
            .testTag(ProfileSetupTags.gender(gender)),
    ) {
        Image(
            painter = painterResource(if (gender == Gender.Male) R.drawable.im_gender_male else R.drawable.im_gender_female),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            colorFilter = if (selected) null else grayscale,
        )
        // Sobre la foto (oscura en los dos temas): letra blanca (`content/on-media`).
        HbText(
            stringResource(gender.labelRes),
            HbTheme.type.displayM,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(GENDER_LABEL_INSET),
            color = HbTheme.colors.contentOnMedia,
            maxLines = 1,
        )
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(HbSpacing.sm)
                    .size(GENDER_BADGE)
                    .background(HbTheme.colors.bgBrand, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(HbIcons.Check),
                    contentDescription = null,
                    modifier = Modifier.size(GENDER_BADGE_ICON),
                    tint = HbTheme.colors.contentOnBrand,
                )
            }
        }
    }
}

// LOG-06.10 — Fecha de nacimiento

/**
 * Fecha de nacimiento (LOG-06.10, x5110): día, mes y año en tres columnas a 16 (Display/XL, subrayado `border/brand` de 2
 * a 8 y la etiqueta en Label/S `content/tertiary` a 8). Sin fecha, «—» en `content/disabled` (sin dibujo). Tocar la fila
 * abre el selector de fecha del sistema ([BirthDatePickerDialog]).
 */
@Composable
internal fun BirthDateStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    val title = stringResource(R.string.auth_profile_birth_title)
    val date = state.birthDate
    val spoken = date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(hbResourceLocale()))
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_birth_overline),
        title = title,
        subtitle = stringResource(R.string.auth_profile_birth_subtitle),
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        bottom = { ContinueButton(state, onAction) },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = null,
                    indication = hbRipple(HbTheme.colors.contentPrimary),
                    role = Role.Button,
                    onClick = { onAction(ProfileSetupAction.OpenDatePicker) },
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = title
                    if (spoken != null) stateDescription = spoken
                }
                .testTag(ProfileSetupTags.BIRTH_DATE),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            DateField(date?.dayOfMonth?.let(::twoDigits), stringResource(R.string.auth_profile_birth_day), Modifier.weight(1f))
            DateField(date?.monthValue?.let(::twoDigits), stringResource(R.string.auth_profile_birth_month), Modifier.weight(1f))
            DateField(date?.year?.toString(), stringResource(R.string.auth_profile_birth_year), Modifier.weight(1f))
        }
    }
    if (state.datePicker) {
        BirthDatePickerDialog(
            selected = state.birthDate,
            today = state.today,
            onSelect = { onAction(ProfileSetupAction.BirthDateSelected(it)) },
            onDismiss = { onAction(ProfileSetupAction.CloseDatePicker) },
        )
    }
}

@Composable
private fun DateField(value: String?, label: String, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    // Las piezas no se anuncian sueltas: la fila dice la pregunta y la fecha elegida.
    Column(modifier.clearAndSetSemantics {}) {
        HbText(
            value ?: stringResource(R.string.auth_profile_card_empty),
            HbTheme.type.displayXl,
            color = if (value == null) colors.contentDisabled else colors.contentPrimary,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.height(HbSpacing.xs))
        Box(
            Modifier
                .fillMaxWidth()
                .height(HbBorder.thick)
                .background(colors.borderBrand),
        )
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(label, HbTheme.type.labelS, color = colors.contentTertiary, maxLines = 1)
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

/**
 * Selector de fecha del sistema (Material 3, calendario o escribiéndola), con los colores de la app
 * ([hbDatePickerColors]: contenedor `bg/surface` como `HbDialog`, día y año elegidos en `bg/brand`). Solo deja días
 * hasta [today] (UTC) y años de hace 100 hasta este; sin fecha ([selected] `null`), se abre en el mes de hace 25 años
 * (el valor inicial de la 3.x). Las fechas del selector son medianoches UTC, como las pide el API. Lo usan la ficha
 * (LOG-06.10) y Editar perfil (SET-01.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BirthDatePickerDialog(
    selected: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayMillis = today.toUtcMillis()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = selected?.toUtcMillis(),
        initialDisplayedMonthMillis = (selected ?: today.minusYears(DEFAULT_AGE_YEARS)).toUtcMillis(),
        yearRange = (today.year - MAX_AGE_YEARS)..today.year,
        selectableDates = remember(todayMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int) = year <= today.year
            }
        },
    )
    val colors = hbDatePickerColors()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            HbButton(
                text = stringResource(R.string.common_accept),
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) onSelect(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                },
                type = HbButtonType.Ghost,
                size = HbButtonSize.M,
                enabled = pickerState.selectedDateMillis != null,
            )
        },
        dismissButton = {
            HbButton(
                text = stringResource(R.string.common_cancel),
                onClick = onDismiss,
                type = HbButtonType.Ghost,
                size = HbButtonSize.M,
            )
        },
        colors = colors,
    ) {
        DatePicker(state = pickerState, colors = colors)
    }
}

/**
 * Colores del selector de fecha con los tokens (sin ficha en el DS): fondo `bg/surface` (el de `HbDialog`, también
 * en oscuro), textos `content/primary`/`secondary`, hoy en `content/brand` con aro `border/brand`, lo elegido en
 * `bg/brand` con `content/on-brand`, lo que no se puede elegir en `content/disabled` y, al escribirla, el campo como
 * `HbTextField` (borde `border/strong`, `border/inverse` con foco).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun hbDatePickerColors(): DatePickerColors {
    val c = HbTheme.colors
    return DatePickerDefaults.colors(
        containerColor = c.bgSurface,
        titleContentColor = c.contentSecondary,
        headlineContentColor = c.contentPrimary,
        weekdayContentColor = c.contentSecondary,
        subheadContentColor = c.contentSecondary,
        navigationContentColor = c.contentPrimary,
        yearContentColor = c.contentPrimary,
        disabledYearContentColor = c.contentDisabled,
        currentYearContentColor = c.contentBrand,
        selectedYearContentColor = c.contentOnBrand,
        disabledSelectedYearContentColor = c.contentDisabled,
        selectedYearContainerColor = c.bgBrand,
        disabledSelectedYearContainerColor = c.bgDisabled,
        dayContentColor = c.contentPrimary,
        disabledDayContentColor = c.contentDisabled,
        selectedDayContentColor = c.contentOnBrand,
        disabledSelectedDayContentColor = c.contentDisabled,
        selectedDayContainerColor = c.bgBrand,
        disabledSelectedDayContainerColor = c.bgDisabled,
        todayContentColor = c.contentBrand,
        todayDateBorderColor = c.borderBrand,
        dayInSelectionRangeContentColor = c.contentPrimary,
        dayInSelectionRangeContainerColor = c.bgBrandSubtle,
        dividerColor = c.borderDefault,
        dateTextFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.contentPrimary,
            unfocusedTextColor = c.contentPrimary,
            focusedContainerColor = c.bgSurface,
            unfocusedContainerColor = c.bgSurface,
            errorContainerColor = c.bgSurface,
            cursorColor = c.contentBrand,
            focusedBorderColor = c.borderInverse,
            unfocusedBorderColor = c.borderStrong,
            errorBorderColor = c.borderError,
            focusedLabelColor = c.contentSecondary,
            unfocusedLabelColor = c.contentSecondary,
            errorLabelColor = c.contentError,
            focusedPlaceholderColor = c.contentTertiary,
            unfocusedPlaceholderColor = c.contentTertiary,
            focusedSupportingTextColor = c.contentSecondary,
            unfocusedSupportingTextColor = c.contentSecondary,
            errorSupportingTextColor = c.contentError,
        ),
    )
}

private fun LocalDate.toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

// LOG-06.11 / 06.12 — Altura y peso

/**
 * Altura (LOG-06.11, x5620): la rueda en centímetros o en pies y pulgadas (5'11") y el selector «FT» / «CM». Cambiar de
 * unidad convierte el valor. La tarjeta pinta la altura en rojo.
 */
@Composable
internal fun HeightStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    val height = state.height ?: Height.DEFAULT
    val title = stringResource(R.string.auth_profile_height_title)
    val cmSpoken = stringResource(R.string.auth_profile_unit_cm_spoken)
    MeasureStep(
        state = state,
        onAction = onAction,
        title = title,
        subtitle = stringResource(R.string.auth_profile_height_subtitle),
        modifier = modifier,
    ) {
        MeasureWheel(
            range = Height.range(height.unit),
            value = height.value,
            unitKey = height.unit,
            label = { if (height.unit == HeightUnit.Cm) it.toString() else formatFeetInches(it) },
            spoken = { if (height.unit == HeightUnit.Cm) "$it $cmSpoken" else formatFeetInches(it) },
            title = title,
            onValue = { onAction(ProfileSetupAction.HeightChanged(it)) },
            imperialLabel = stringResource(R.string.auth_profile_unit_ft),
            imperialSpoken = stringResource(R.string.auth_profile_unit_ft_spoken),
            metricLabel = stringResource(R.string.auth_profile_unit_cm),
            metricSpoken = cmSpoken,
            imperial = height.unit == HeightUnit.Ft,
            onImperial = { onAction(ProfileSetupAction.HeightUnitChanged(if (it) HeightUnit.Ft else HeightUnit.Cm)) },
        )
    }
}

/**
 * Peso (LOG-06.12, x6130): la rueda en kilos o libras enteros y el selector «LB» / «KG», que decide el sistema de medida
 * de la ficha (B14). «Continuar» guarda la ficha.
 */
@Composable
internal fun WeightStep(state: ProfileSetupUiState, onAction: (ProfileSetupAction) -> Unit, modifier: Modifier = Modifier) {
    val weight = state.weight ?: BodyWeight.default(WeightUnit.Kg)
    val title = stringResource(R.string.auth_profile_weight_title)
    val kgSpoken = stringResource(R.string.ds_unit_kg_spoken)
    val lbSpoken = stringResource(R.string.ds_unit_lbs_spoken)
    MeasureStep(
        state = state,
        onAction = onAction,
        title = title,
        subtitle = stringResource(R.string.auth_profile_weight_subtitle),
        modifier = modifier,
    ) {
        MeasureWheel(
            range = BodyWeight.range(weight.unit),
            value = weight.value,
            unitKey = weight.unit,
            label = { it.toString() },
            spoken = { "$it ${if (weight.unit == WeightUnit.Kg) kgSpoken else lbSpoken}" },
            title = title,
            onValue = { onAction(ProfileSetupAction.WeightChanged(it)) },
            imperialLabel = stringResource(R.string.auth_profile_unit_lb),
            imperialSpoken = lbSpoken,
            metricLabel = stringResource(R.string.auth_profile_unit_kg),
            metricSpoken = kgSpoken,
            imperial = weight.unit == WeightUnit.Lbs,
            onImperial = { onAction(ProfileSetupAction.WeightUnitChanged(if (it) WeightUnit.Lbs else WeightUnit.Kg)) },
            // Guardando o con el alta hecha (falta el PATCH), el peso ya va al servidor: ni rueda ni unidad.
            enabled = !state.created && !state.saving,
        )
    }
}

@Composable
private fun MeasureStep(
    state: ProfileSetupUiState,
    onAction: (ProfileSetupAction) -> Unit,
    title: String,
    subtitle: String,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_body_overline),
        title = title,
        subtitle = subtitle,
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        bottom = { ContinueButton(state, onAction) },
    ) {
        content()
    }
}

/**
 * La rueda numérica y su selector de unidad (medidos en x5620): la rueda a lo ancho que queda, con la central (56,
 * `bg/subtle`, radio 12) en Figure/XL y las vecinas (44) en Figure/M `content/tertiary`, al 100 % y al 35 %; a 12, el
 * selector de 46 de ancho con la unidad imperial arriba y la métrica abajo (como el Figma), a 4 una de otra: la elegida
 * en una cápsula `bg/subtle` de 40 (Title/M), la otra en Title/S `content/tertiary`. Al cambiar de unidad la rueda se vuelve a crear en
 * el valor convertido (sin recorrer la otra escala). [enabled] `false` = ni la rueda ni la unidad responden (mismo aspecto).
 */
@Composable
private fun MeasureWheel(
    range: IntRange,
    value: Int,
    unitKey: Any,
    label: (Int) -> String,
    spoken: (Int) -> String,
    title: String,
    onValue: (Int) -> Unit,
    imperialLabel: String,
    imperialSpoken: String,
    metricLabel: String,
    metricSpoken: String,
    imperial: Boolean,
    onImperial: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = HbTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        key(unitKey) {
            ProfileSetupWheel(
                count = range.count(),
                selectedIndex = (value - range.first).coerceIn(0, range.count() - 1),
                onSelectedChange = { onValue(range.first + it) },
                metrics = NUMBER_WHEEL,
                contentDescription = title,
                stateDescription = { spoken(range.first + it) },
                modifier = Modifier
                    .weight(1f)
                    .testTag(ProfileSetupTags.MEASURE_WHEEL),
                enabled = enabled,
                center = { Box(Modifier.fillMaxSize().background(colors.bgSubtle, RoundedCornerShape(HbRadius.sm))) },
            ) { index, centered ->
                HbText(
                    label(range.first + index),
                    if (centered) HbTheme.type.figureXl else HbTheme.type.figureM,
                    color = if (centered) colors.contentPrimary else colors.contentTertiary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.width(HbSpacing.sm))
        Column(
            Modifier
                .width(UNIT_WIDTH)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UnitOption(imperialLabel, imperialSpoken, selected = imperial, enabled = enabled, onClick = { onImperial(true) })
            UnitOption(metricLabel, metricSpoken, selected = !imperial, enabled = enabled, onClick = { onImperial(false) })
        }
    }
}

@Composable
private fun UnitOption(label: String, spoken: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Box(
        Modifier
            .fillMaxWidth()
            // Mínimos: con la letra grande la opción crece en vez de recortar su unidad.
            .heightIn(min = if (selected) UNIT_SELECTED_HEIGHT else UNIT_HEIGHT)
            .clip(shape)
            .then(if (selected) Modifier.background(colors.bgSubtle) else Modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = spoken }
            .testTag(ProfileSetupTags.unit(label)),
        contentAlignment = Alignment.Center,
    ) {
        HbText(
            label,
            if (selected) HbTheme.type.titleM else HbTheme.type.titleS,
            color = if (selected) colors.contentPrimary else colors.contentTertiary,
            maxLines = 1,
        )
    }
}

// Medidas de Login/Flujo 06 (sin ficha del DS).
private val PHOTO_ROW_HEIGHT = 56.dp
private val PHOTO_ICON = 24.dp
private val CHEVRON_SIZE = 20.dp

/** Del buscador (48 en el Figma, 56 en la ficha del DS) a la rueda. */
private val SEARCH_TO_WHEEL = 14.dp
private val RESULT_ROW_HEIGHT = 56.dp
private val SMALL_FLAG = FlagSize(30.dp, 22.dp)
private val BIG_FLAG = FlagSize(48.dp, 35.dp)
private val RESULT_FLAG = FlagSize(32.dp, 23.dp)
private val COUNTRY_WHEEL = WheelMetrics(
    rowHeight = 36.dp,
    centerHeight = 60.dp,
    centerGap = 2.dp,
    nearAlpha = 0.65f,
    farAlpha = 0.35f,
)

private val GENDER_CARD_HEIGHT = 250.dp
private val GENDER_BADGE = 28.dp
private val GENDER_BADGE_ICON = 20.dp

/** La palabra, a 12 por dentro del borde de 2 (medido: 14 del filo de la tarjeta a la izquierda y abajo). */
private val GENDER_LABEL_INSET = HbSpacing.sm + HbBorder.thick

private val NUMBER_WHEEL = WheelMetrics(
    rowHeight = 44.dp,
    centerHeight = 56.dp,
    centerGap = 2.dp,
    nearAlpha = 1f,
    farAlpha = 0.35f,
)
private val UNIT_WIDTH = 46.dp
/** La no elegida mide su línea (Title/S, 20) y queda a 4 de la cápsula (medido: «FT» centrada 34 por encima de «CM»). */
private val UNIT_HEIGHT = 20.dp
private val UNIT_SELECTED_HEIGHT = 40.dp

/** Sin fecha, el selector se abre en el mes de hace 25 años; deja elegir hasta 100 años atrás. */
private const val DEFAULT_AGE_YEARS = 25L
private const val MAX_AGE_YEARS = 100
private const val MILLIS_PER_DAY = 86_400_000L
