package com.hitbosss.presentation.feature.metrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hitbosss.R
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.repository.ProgressPhotoRepository
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbShadow
import com.hitbosss.presentation.feature.hit.OwnHitMenuPosition

/**
 * M5 · «Fotos de progreso» (MTF-13.1/13.4, 14.1–14.3): cabecera con «+» (hoja MTF-13.2; mientras se sube una foto, un
 * spinner en su lugar), «Individual | Comparado» (solo con 2 fotos o más: con una no hay nada que comparar) y la vista
 * elegida. Sin fotos, el Empty State «Tu evolución visual» con el fantasma de Fotos dentro de la tarjeta (MTF-13.5: «la
 * sección invita»; el «+» sigue siendo la forma de subir la primera, como en Objetivos). Mantener pulsada una foto (la
 * de Individual, las dos de Comparado o una miniatura) abre su menú ([PhotoMenuPopup], D9).
 */
@Composable
internal fun PhotosCard(
    photos: PhysicalPhotos,
    system: MeasureSystem,
    view: PhotoView,
    uploading: Boolean,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val list = photos.photos
    PhysicalCardFrame(
        title = stringResource(R.string.metrics_photos_title),
        modifier = modifier,
        action = { PhotosCardAction(uploading, onAdd = { onAction(ProgressAction.OpenAddPhoto) }) },
    ) {
        if (list.isEmpty()) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.metrics_photos_empty_title),
                message = stringResource(R.string.metrics_photos_empty_message),
                ghost = HbGhostContent.Photos,
                modifier = Modifier.fillMaxWidth(),
            )
            return@PhysicalCardFrame
        }
        val comparison = view.comparison(list.size)
        if (comparison != null) {
            HbSegmentedControl(
                items = listOf(stringResource(R.string.metrics_photos_individual), stringResource(R.string.metrics_photos_compare)),
                selectedIndex = view.mode.ordinal,
                onSelect = { onAction(ProgressAction.SelectPhotoMode(PhotoMode.entries[it])) },
            )
        }
        val onLongPress = { photo: ProgressPhoto, anchor: IntRect? -> onAction(ProgressAction.OpenPhotoMenu(photo, anchor)) }
        if (view.mode == PhotoMode.Compare && comparison != null) {
            ComparedPhotos(list, comparison, onSelect = { onAction(ProgressAction.ComparePhoto(it)) }, onLongPress = onLongPress)
            PhotoStatsRow(list[comparison.second], system)
        } else {
            IndividualPhotos(list, system, onLongPress)
        }
    }
}

/** «+» (Icon Button Tertiary S como en Objetivos, zona táctil de 48 sin agrandar la cabecera) o el spinner al subir. */
@Composable
private fun PhotosCardAction(uploading: Boolean, onAdd: () -> Unit) {
    Box(Modifier.size(CARD_HEADER_HEIGHT), contentAlignment = Alignment.Center) {
        if (uploading) {
            HbSpinner(size = HbSpinnerSize.S)
        } else {
            Box(Modifier.wrapContentSize(unbounded = true)) {
                HbIconButton(
                    icon = painterResource(HbIcons.Add),
                    contentDescription = stringResource(R.string.metrics_photos_add_title),
                    onClick = onAdd,
                    type = HbButtonType.Tertiary,
                    size = HbButtonSize.S,
                )
            }
        }
    }
}

/**
 * Individual (MTF-13.1): una foto a todo el ancho de la tarjeta y 300 de alto, deslizable, de la más antigua a la más
 * reciente; abre en la más reciente (y salta a ella al subir otra, MTF-13.4). Debajo, el Page Indicator y los Stat de la
 * foto a la vista.
 */
@Composable
private fun IndividualPhotos(photos: List<ProgressPhoto>, system: MeasureSystem, onLongPress: (ProgressPhoto, IntRect?) -> Unit) {
    val pagerState = rememberPagerState(initialPage = photos.lastIndex) { photos.size }
    val newest = photos.last()
    LaunchedEffect(newest.id, newest.takenAt) { pagerState.scrollToPage(photos.lastIndex) }
    val position = stringResource(R.string.ds_page_position, pagerState.currentPage + 1, photos.size)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = HbSpacing.xs,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = position },
        ) { page ->
            ProgressPhotoImage(photos[page], Modifier.fillMaxWidth().height(INDIVIDUAL_HEIGHT), onLongPress = onLongPress)
        }
        val (steps, active) = photoIndicator(pagerState.currentPage, photos.size)
        HbPageIndicator(pageCount = steps, currentPage = active)
    }
    PhotoStatsRow(photos[pagerState.currentPage.coerceIn(photos.indices)], system)
}

/**
 * Comparado (MTF-14.2, 14.3): las dos fotos lado a lado (240 de alto, 12 entre ellas; el chip a 8 del borde), la más antigua de las dos a la
 * izquierda, y la fila de miniaturas (6 caben en el ancho; con más, se desliza) con borde de selección en las dos que se
 * comparan. Tocar otra miniatura la pone a la izquierda.
 */
@Composable
private fun ComparedPhotos(
    photos: List<ProgressPhoto>,
    comparison: Pair<Int, Int>,
    onSelect: (Int) -> Unit,
    onLongPress: (ProgressPhoto, IntRect?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            val photoModifier = Modifier.weight(1f).height(COMPARED_HEIGHT)
            ProgressPhotoImage(photos[comparison.first], photoModifier, chipInset = HbSpacing.xs, onLongPress = onLongPress)
            ProgressPhotoImage(photos[comparison.second], photoModifier, chipInset = HbSpacing.xs, onLongPress = onLongPress)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val side = (maxWidth - HbSpacing.xs * (THUMBNAILS_IN_VIEW - 1)) / THUMBNAILS_IN_VIEW
            LazyRow(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                itemsIndexed(photos, key = { index, photo -> photo.id ?: -index.toLong() }) { index, photo ->
                    PhotoThumbnail(
                        photo = photo,
                        selected = index == comparison.first || index == comparison.second,
                        onClick = { onSelect(index) },
                        onLongPress = { anchor -> onLongPress(photo, anchor) },
                        modifier = Modifier.size(side),
                    )
                }
            }
        }
    }
}

/**
 * Miniatura cuadrada (radio 8); seleccionada, borde de 2 `border/focus` (el azul del Figma). Mantenerla pulsada (con
 * háptica; TalkBack: «Opciones de la foto») da sus límites en la ventana para el menú.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoThumbnail(
    photo: ProgressPhoto,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: (IntRect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(HbRadius.xs)
    val colors = HbTheme.colors
    val description = stringResource(R.string.metrics_photos_photo_of, photoDateText(photo.takenAt))
    var bounds by remember { mutableStateOf<IntRect?>(null) }
    Box(
        modifier
            .onGloballyPositioned { bounds = it.boundsInWindow().roundToIntRect() }
            .clip(shape)
            .background(colors.bgSubtle)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.metrics_photos_options),
                onLongClick = { onLongPress(bounds) },
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                this.selected = selected
            },
    ) {
        PhotoImage(photo, Modifier.matchParentSize())
        if (selected) Box(Modifier.matchParentSize().border(HbBorder.thick, colors.borderFocus, shape))
    }
}

/**
 * Una foto (recorte centrado, radio 8) con el chip de su fecha arriba a la izquierda (Tag Inverse, a [chipInset]).
 * Mantenerla pulsada (con háptica; TalkBack: «Opciones de la foto») llama a [onLongPress] con sus límites en la ventana;
 * tocarla no hace nada, así que no lleva ripple ni acción de tocar.
 */
@Composable
private fun ProgressPhotoImage(
    photo: ProgressPhoto,
    modifier: Modifier = Modifier,
    chipInset: Dp = HbSpacing.sm,
    onLongPress: (ProgressPhoto, IntRect?) -> Unit,
) {
    val date = photoDateText(photo.takenAt)
    val description = stringResource(R.string.metrics_photos_photo_of, date)
    val optionsLabel = stringResource(R.string.metrics_photos_options)
    val haptics = LocalHapticFeedback.current
    var bounds by remember { mutableStateOf<IntRect?>(null) }
    val open by rememberUpdatedState { onLongPress(photo, bounds) }
    Box(
        modifier
            .onGloballyPositioned { bounds = it.boundsInWindow().roundToIntRect() }
            .clip(RoundedCornerShape(HbRadius.xs))
            .background(HbTheme.colors.bgSubtle)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        open()
                    },
                )
            }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                onLongClick(optionsLabel) {
                    open()
                    true
                }
            },
    ) {
        PhotoImage(photo, Modifier.matchParentSize())
        HbTag(date, Modifier.padding(chipInset), type = HbTagType.Inverse)
    }
}

/** La imagen, cacheada por `id` (la URL firmada cambia cada hora: así lo pide el contrato) y no por URL. */
@Composable
private fun PhotoImage(photo: ProgressPhoto, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val key = photo.id?.let { ProgressPhotoRepository.imageCacheKey(it) }
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(photo.photoUrl)
            .apply { if (key != null) memoryCacheKey(key).diskCacheKey(key) }
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/** Fecha del chip («28 feb 2026», el Tag la pasa a mayúsculas), con los meses cortos de Progreso. */
@Composable
private fun photoDateText(epochSeconds: Long): String {
    val date = photoDay(epochSeconds)
    val months = stringArrayResource(R.array.metrics_month_short)
    return stringResource(R.string.metrics_evolution_record_date, date.dayOfMonth, months[date.monthValue - 1], date.year)
}

/** Los tres Stat de la foto (peso, grasa en %, músculo) en cajas con borde, 8 entre ellas. */
@Composable
private fun PhotoStatsRow(photo: ProgressPhoto, system: MeasureSystem) {
    val stats = PhotoStats.of(photo)
    Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
        StatBox(stringResource(R.string.metrics_photos_weight), stats.weight, weightSymbol(system), Modifier.weight(1f))
        StatBox(
            stringResource(R.string.metrics_photos_fat),
            stats.fatPercent,
            stringResource(R.string.metrics_unit_percent),
            Modifier.weight(1f),
        )
        StatBox(stringResource(R.string.metrics_photos_muscle), stats.muscle, weightSymbol(system), Modifier.weight(1f))
    }
}

/**
 * MTF-13.2 · «Añadir foto de progreso»: Sheet Header con «Cerrar», la descripción y una tarjeta con dos filas (List
 * Item): «Hacer una foto» (cámara del sistema) y «Elegir de la galería» (selector de fotos del sistema, B23: sustituye a
 * la hoja «Galería» del Figma, MTF-13.3). Las dos con el icono de imagen, como el Figma.
 *
 * [replacing]: la misma hoja para «Reemplazar foto» (D9, sin Figma: título y descripción de iOS).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddPhotoSheet(onAction: (ProgressAction) -> Unit, replacing: Boolean = false) {
    val shape = RoundedCornerShape(HbRadius.sm)
    HbModalSheet(
        onDismissRequest = { onAction(ProgressAction.CloseSheet) },
        title = stringResource(if (replacing) R.string.metrics_photos_replace else R.string.metrics_photos_add_title),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl),
        ) {
            HbText(
                stringResource(if (replacing) R.string.metrics_photos_replace_description else R.string.metrics_photos_add_description),
                HbTheme.type.bodyM,
                color = HbTheme.colors.contentSecondary,
            )
            Column(
                Modifier
                    .padding(top = HbSpacing.md)
                    .fillMaxWidth()
                    .hbElevation(HbElevation.Flat, shape)
                    .clip(shape),
            ) {
                HbListItem(
                    label = stringResource(R.string.metrics_photos_add_camera),
                    onClick = { onAction(ProgressAction.TakePhoto) },
                    icon = painterResource(HbIcons.ImageFill),
                )
                HbListItem(
                    label = stringResource(R.string.metrics_photos_add_gallery),
                    onClick = { onAction(ProgressAction.ChoosePhoto) },
                    icon = painterResource(HbIcons.ImageFill),
                    showDivider = false,
                )
            }
        }
    }
}

/**
 * Menú de una foto (D9, sin Figma: las opciones de iOS con la tarjeta de «Menú · Hit», C10): «Reemplazar foto» (icono de
 * imagen) y «Eliminar foto» (texto e icono en `content/error`), anclado a la foto como [OwnHitMenuPosition]. Mientras se
 * sube una foto, solo «Eliminar foto» (el DS no tiene fila deshabilitada; iOS la deshabilita). Tocar fuera o atrás lo
 * cierra.
 */
@Composable
internal fun PhotoMenuPopup(menu: PhotoMenu, uploading: Boolean, onAction: (ProgressAction) -> Unit) {
    val density = LocalDensity.current
    val position = remember(menu.anchor, density) { OwnHitMenuPosition(menu.anchor, density) }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = { onAction(ProgressAction.ClosePhotoMenu) },
        properties = PopupProperties(focusable = true),
    ) {
        val appear = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = appear,
            enter = fadeIn(tween(HbMotion.durationFastMs)) +
                scaleIn(tween(HbMotion.durationFastMs), initialScale = MENU_INITIAL_SCALE, transformOrigin = TransformOrigin(0f, 0f)),
        ) {
            PhotoMenuCard(uploading, onAction)
        }
    }
}

/** La tarjeta del menú: 220 de ancho, `bg/surface`, borde `border/default`, radio 12, sombra Floating (C10). */
@Composable
internal fun PhotoMenuCard(uploading: Boolean, onAction: (ProgressAction) -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        Modifier
            .width(PHOTO_MENU_WIDTH)
            .hbShadow(HbElevation.Floating, shape)
            .background(colors.bgSurface, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbBorder.thin)
            .padding(vertical = HbSpacing.xs),
    ) {
        if (!uploading) {
            HbListItem(
                label = stringResource(R.string.metrics_photos_replace),
                onClick = { onAction(ProgressAction.ReplacePhoto) },
                icon = painterResource(HbIcons.ImageFill),
                showChevron = false,
                showDivider = false,
            )
        }
        HbListItem(
            label = stringResource(R.string.metrics_photos_delete),
            onClick = { onAction(ProgressAction.AskDeletePhoto) },
            icon = painterResource(HbIcons.DeleteFill),
            type = HbListItemType.Destructive,
            iconTint = colors.contentError,
            showChevron = false,
            showDivider = false,
        )
    }
}

/** «¿Eliminar esta foto?» (D9, textos de iOS): Dialog Destructive con la fecha de la foto. */
@Composable
internal fun DeletePhotoDialog(photo: ProgressPhoto, onAction: (ProgressAction) -> Unit) {
    HbDialog(
        type = HbDialogType.Destructive,
        title = stringResource(R.string.metrics_photos_delete_title),
        message = stringResource(R.string.metrics_photos_delete_message, photoDateText(photo.takenAt)),
        confirmText = stringResource(R.string.common_delete),
        onConfirm = { onAction(ProgressAction.ConfirmDeletePhoto) },
        onDismissRequest = { onAction(ProgressAction.DismissDeletePhoto) },
    )
}

/** Medidas de M5 (MTF-13.1, 14.2): foto de Individual, fotos de Comparado y miniaturas que caben a la vista. */
private val INDIVIDUAL_HEIGHT = 300.dp
private val COMPARED_HEIGHT = 240.dp
private const val THUMBNAILS_IN_VIEW = 6

/** Medidas de la tarjeta de «Menú · Hit» (C10). */
private val PHOTO_MENU_WIDTH = 220.dp
private const val MENU_INITIAL_SCALE = 0.9f
