// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import android.content.ContentResolver
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Un componente dentro de una sección: su nombre del Figma (Title/M) y sus variantes debajo. */
@Composable
internal fun CatalogComponent(name: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = HbSpacing.xl)
            .testTag(CatalogTags.component(name)),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
    ) {
        HbText(
            text = name,
            style = HbTheme.type.titleM,
            modifier = Modifier
                .padding(horizontal = HbSpacing.screenHorizontal)
                .semantics { heading() },
        )
        content()
    }
}

/**
 * Una variante (o grupo de variantes) con su rótulo encima (Label/S, `content/tertiary`). Con [padded] el contenido
 * lleva el margen de pantalla; sin él va a todo el ancho (cabeceras, filas, Hero).
 */
@Composable
internal fun CatalogVariant(label: String, padded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
        HbText(
            text = label,
            style = HbTheme.type.labelS,
            modifier = Modifier.padding(horizontal = HbSpacing.screenHorizontal),
            color = HbTheme.colors.contentTertiary,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (padded) Modifier.padding(horizontal = HbSpacing.screenHorizontal) else Modifier),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            content = content,
        )
    }
}

/** Variantes en fila que saltan de línea si no caben, centradas en vertical. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CatalogRow(spacing: Dp = HbSpacing.sm, content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterVertically),
    ) { content() }
}

/** Fondo de muestra para piezas que van sobre otra superficie (`bg/surface`, `bg/brand`, cámara…). */
@Composable
internal fun CatalogSurface(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .background(color, RoundedCornerShape(HbRadius.sm))
            .padding(HbSpacing.md),
    ) { content() }
}

/**
 * «Foto» local para los componentes que cargan una URL con Coil (Avatar, Ranking Card, Tu posición, visor): el icono
 * de la app, como recurso del APK (sin red ni personas).
 */
@Composable
internal fun catalogPhotoUrl(): String {
    val context = LocalContext.current
    return remember(context) { "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${HbBrand.AppIcon}" }
}

/** Una «foto» que no existe: Coil falla sin salir del móvil (estado de error). */
internal const val CATALOG_BROKEN_PHOTO = "file:///nonexistent/catalog-photo.png"

/** «Foto» del Hero: degradado con los colores de estado del tema y un círculo de marca (sin red ni personas). */
@Composable
internal fun rememberCatalogHeroPhoto(): Painter {
    val colors = HbTheme.colors
    return remember(colors) { CatalogHeroPhoto(colors.contentInfo, colors.contentWarning, colors.bgBrand) }
}

private class CatalogHeroPhoto(private val from: Color, private val to: Color, private val spot: Color) : Painter() {
    override val intrinsicSize: Size = Size.Unspecified

    override fun DrawScope.onDraw() {
        drawRect(Brush.linearGradient(listOf(from, to), start = Offset.Zero, end = Offset(size.width, size.height)))
        drawCircle(spot, radius = size.minDimension / 3f, center = Offset(size.width * 0.7f, size.height / 2f))
    }
}
