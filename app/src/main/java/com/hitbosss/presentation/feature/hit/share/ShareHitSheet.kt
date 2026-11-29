package com.hitbosss.presentation.feature.hit.share

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.hitbosss.R
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.share.SHARE_DESTINATION_WIDTH
import com.hitbosss.presentation.feature.share.ShareDestination
import kotlin.math.absoluteValue

/**
 * Hoja «Compartir Hit» (Sharering · Flujo 15, 15.2–15.6), pasiva: Sheet Header «Compartir Hit» + «Cerrar» y, con 8
 * arriba, 16 a los lados, 32 abajo y 16 entre bloques: Segmented «Vídeo» · «Imagen», el carrusel de formatos de la
 * pestaña (256 de alto, recortado al ancho del contenido; el del centro entero y los vecinos al 50 %, separados 12),
 * nombre (Title/S) y descripción (Body/S `content/secondary`) del formato, Page Indicator, los cinco destinos repartidos
 * a lo ancho y «Copiar enlace» (Secondary L con el icono de compartir). [toasts] son los avisos de la hoja, abajo.
 *
 * Los destinos van desactivados mientras no se pueda compartir ([ShareHitSheet.canShare]: leyendo el Hit o preparando
 * una imagen).
 *
 * @param videoPreviews las vistas previas de los formatos de vídeo ([rememberShareHitVideoPreviews]); `null` mientras
 *   se pintan (Skeleton).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareHitSheet(
    sheet: ShareHitSheet,
    toasts: SnackbarHostState,
    onAction: (ShareHitAction) -> Unit,
    videoPreviews: Map<ShareHitVideoFormat, ImageBitmap>? = null,
) {
    HbModalSheet(
        onDismissRequest = { onAction(ShareHitAction.Close) },
        title = stringResource(R.string.hit_share_sheet_title),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag(SHARE_HIT_SHEET_TAG),
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = HbSpacing.screenHorizontal)
                    // Los 8 de arriba ya los pone el Sheet Header del DS.
                    .padding(bottom = HbSpacing.xl2),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
            ) {
                HbSegmentedControl(
                    items = listOf(stringResource(R.string.hit_share_tab_video), stringResource(R.string.hit_share_tab_image)),
                    selectedIndex = sheet.tab.ordinal,
                    onSelect = { onAction(ShareHitAction.SelectTab(ShareHitTab.entries[it])) },
                    modifier = Modifier.testTag("hit_share_tabs"),
                )
                // Un carrusel por pestaña: al volver a una, empieza en su formato.
                key(sheet.tab) {
                    FormatCarousel(sheet, onAction, videoPreviews)
                }
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // El Figma recorta el título a su altura de mayúsculas (11): la línea de 20 sobresale sin ocupar sitio.
                    Box(Modifier.fillMaxWidth().height(FORMAT_TITLE_HEIGHT), contentAlignment = Alignment.Center) {
                        HbText(
                            stringResource(sheet.format.title),
                            HbTheme.type.titleS,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(unbounded = true),
                        )
                    }
                    HbText(
                        stringResource(sheet.format.description),
                        HbTheme.type.bodyS,
                        color = HbTheme.colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HbPageIndicator(
                    pageCount = sheet.formats.size,
                    currentPage = sheet.page,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ShareHitDestination.entries.forEach { destination ->
                        ShareDestination(
                            icon = destination.icon,
                            label = stringResource(destination.label),
                            onClick = { onAction(ShareHitAction.ShareTo(destination)) },
                            enabled = sheet.canShare,
                            modifier = Modifier
                                .size(SHARE_DESTINATION_WIDTH, DESTINATION_HEIGHT)
                                .testTag("hit_share_${destination.name.lowercase()}"),
                        )
                    }
                }
                HbButton(
                    text = stringResource(R.string.hit_share_copy_link),
                    onClick = { onAction(ShareHitAction.CopyLink) },
                    type = HbButtonType.Secondary,
                    leadingIcon = painterResource(HbIcons.ShareFill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hit_share_copy_link"),
                )
            }
            HbToastHost(toasts, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/**
 * El carrusel de la pestaña abierta: teselas del tamaño de cada formato (Vídeo 144 × 256; Imagen 192 de ancho),
 * centradas en vertical, radio 16 y borde `border/default`. Las vecinas bajan al 50 % según se alejan del centro.
 */
@Composable
private fun FormatCarousel(
    sheet: ShareHitSheet,
    onAction: (ShareHitAction) -> Unit,
    videoPreviews: Map<ShareHitVideoFormat, ImageBitmap>?,
) {
    val formats = sheet.formats
    val pager = rememberPagerState(initialPage = sheet.page) { formats.size }
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { currentOnAction(ShareHitAction.SelectPage(it)) }
    }
    val tileWidth = formats.first().tileWidth
    val formatNames = formats.map { stringResource(it.title) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(CAROUSEL_HEIGHT)) {
        val side = ((maxWidth - tileWidth) / 2).coerceAtLeast(0.dp)
        HorizontalPager(
            state = pager,
            pageSize = PageSize.Fixed(tileWidth),
            contentPadding = PaddingValues(horizontal = side),
            pageSpacing = CAROUSEL_GAP,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hit_share_carousel"),
        ) { page ->
            val format = formats[page]
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(format.tileWidth, format.tileHeight)
                        .graphicsLayer {
                            val distance = (pager.currentPage - page + pager.currentPageOffsetFraction).absoluteValue
                            alpha = lerp(1f, NEIGHBOR_ALPHA, distance.coerceIn(0f, 1f))
                        }
                        .clip(TileShape)
                        .border(HbBorder.thin, HbTheme.colors.borderDefault, TileShape)
                        .semantics { contentDescription = formatNames[page] },
                ) {
                    ShareHitFormatPreview(format, sheet.hit, sheet.rankingTotal, videoPreviews)
                }
            }
        }
    }
}

/**
 * Vista previa de [format]: los de vídeo, la de [videoPreviews] (Skeleton mientras se pinta); los de imagen, la misma
 * pieza que el PNG ([ShareHitImage]), Minimal sobre la cuadrícula de transparencia. Sin el Hit (aún leyéndolo), un
 * Skeleton.
 */
@Composable
private fun ShareHitFormatPreview(
    format: ShareHitFormat,
    hit: HitDetail?,
    rankingTotal: Int?,
    videoPreviews: Map<ShareHitVideoFormat, ImageBitmap>?,
) {
    val video = format.video
    val image = format.image
    val preview = video?.let { videoPreviews?.get(it) }
    when {
        hit == null -> HbSkeletonBlock(width = format.tileWidth, height = format.tileHeight, shape = TileShape)
        image != null -> {
            if (image == ShareHitImageFormat.Minimal) ShareHitCheckerboard(Modifier.fillMaxSize())
            ShareHitImage(image, rememberShareHitImageContent(image, hit, rankingTotal), Modifier.fillMaxSize())
        }
        preview == null -> HbSkeletonBlock(width = format.tileWidth, height = format.tileHeight, shape = TileShape)
        else -> Image(preview, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@get:StringRes
private val ShareHitFormat.title: Int
    get() = when (this) {
        ShareHitFormat.Epic -> R.string.hit_share_format_epic
        ShareHitFormat.CleanA -> R.string.hit_share_format_clean_a
        ShareHitFormat.CleanB -> R.string.hit_share_format_clean_b
        ShareHitFormat.DarkCard -> R.string.hit_share_format_dark_card
        ShareHitFormat.LightCard -> R.string.hit_share_format_light_card
        ShareHitFormat.Minimal -> R.string.hit_share_format_minimal
    }

@get:StringRes
private val ShareHitFormat.description: Int
    get() = when (this) {
        ShareHitFormat.Epic -> R.string.hit_share_format_epic_description
        ShareHitFormat.CleanA -> R.string.hit_share_format_clean_a_description
        ShareHitFormat.CleanB -> R.string.hit_share_format_clean_b_description
        ShareHitFormat.DarkCard -> R.string.hit_share_format_dark_card_description
        ShareHitFormat.LightCard -> R.string.hit_share_format_light_card_description
        ShareHitFormat.Minimal -> R.string.hit_share_format_minimal_description
    }

/** Tesela del carrusel (Compartir / Carrusel): vídeo 9:16 a 144 × 256, tarjeta 192 × 190, Minimal 192 × 212. */
private val ShareHitFormat.tileWidth: Dp
    get() = if (tab == ShareHitTab.Video) VIDEO_TILE_WIDTH else IMAGE_TILE_WIDTH

private val ShareHitFormat.tileHeight: Dp
    get() = when (this) {
        ShareHitFormat.Epic, ShareHitFormat.CleanA, ShareHitFormat.CleanB -> CAROUSEL_HEIGHT
        ShareHitFormat.DarkCard, ShareHitFormat.LightCard -> CARD_TILE_HEIGHT
        ShareHitFormat.Minimal -> MINIMAL_TILE_HEIGHT
    }

@get:DrawableRes
private val ShareHitDestination.icon: Int
    get() = when (this) {
        ShareHitDestination.Stories -> HbIcons.PhotoFill
        ShareHitDestination.TikTok -> HbIcons.VideocamFill
        ShareHitDestination.WhatsApp -> HbIcons.ChatBubbleFill
        ShareHitDestination.More -> HbIcons.MoreHoriz
        ShareHitDestination.Save -> HbIcons.ArrowDownward
    }

@get:StringRes
private val ShareHitDestination.label: Int
    get() = when (this) {
        ShareHitDestination.Stories -> R.string.hit_share_destination_stories
        ShareHitDestination.TikTok -> R.string.hit_share_destination_tiktok
        ShareHitDestination.WhatsApp -> R.string.hit_share_destination_whatsapp
        ShareHitDestination.More -> R.string.hit_share_destination_more
        ShareHitDestination.Save -> R.string.hit_share_destination_save
    }

/** Medidas de «Compartir / Carrusel» (Sharering 15.2–15.6). */
private val CAROUSEL_HEIGHT = 256.dp
private val CAROUSEL_GAP = 12.dp
private val VIDEO_TILE_WIDTH = 144.dp

/** Tesela de los formatos de vídeo (9:16): el tamaño al que se pintan sus vistas previas. */
internal val SHARE_VIDEO_TILE_WIDTH = VIDEO_TILE_WIDTH
internal val SHARE_VIDEO_TILE_HEIGHT = CAROUSEL_HEIGHT
private val IMAGE_TILE_WIDTH = 192.dp
private val CARD_TILE_HEIGHT = 190.dp
private val MINIMAL_TILE_HEIGHT = 212.dp
private val TileShape = RoundedCornerShape(HbRadius.md)
private const val NEIGHBOR_ALPHA = 0.5f

/** «Compartir / Destino» mide 64 × 88 (círculo, 8, etiqueta y 8 de aire); el título del formato, 11 (su altura de mayúsculas). */
private val DESTINATION_HEIGHT = 88.dp
private val FORMAT_TITLE_HEIGHT = 11.dp

internal const val SHARE_HIT_SHEET_TAG = "hit_share_sheet"
