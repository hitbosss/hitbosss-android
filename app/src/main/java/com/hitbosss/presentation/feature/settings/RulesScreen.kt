package com.hitbosss.presentation.feature.settings

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Etiqueta de la fila de cada bloque en Reglas de HitBosss (tests). */
fun rulesBlockRowTag(block: RulesBlock) = "rules_block_${block.name}"

/**
 * Los tres bloques de Reglas de HitBosss (SET-06.2–06.4): título, subtítulo, nota de su fila en el índice y las 7
 * normas (título y texto, dos `string-array` del mismo largo). [error] = cuadrado del número en la variante de error.
 */
enum class RulesBlock(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    @StringRes val note: Int,
    @ArrayRes val items: Int,
    @ArrayRes val texts: Int,
    val error: Boolean = false,
) {
    Norms(
        R.string.settings_rules_norms_title,
        R.string.settings_rules_norms_subtitle,
        R.string.settings_rules_norms_note,
        R.array.settings_rules_norms_items,
        R.array.settings_rules_norms_texts,
    ),
    Errors(
        R.string.settings_rules_errors_title,
        R.string.settings_rules_errors_subtitle,
        R.string.settings_rules_errors_note,
        R.array.settings_rules_errors_items,
        R.array.settings_rules_errors_texts,
        error = true,
    ),
    Tips(
        R.string.settings_rules_tips_title,
        R.string.settings_rules_tips_subtitle,
        R.string.settings_rules_tips_note,
        R.array.settings_rules_tips_items,
        R.array.settings_rules_tips_texts,
    ),
    ;

    companion object {
        /** El bloque de una ruta ([com.hitbosss.presentation.navigation.Routes.RulesBlock]); uno desconocido, Normas. */
        fun fromRoute(name: String): RulesBlock = entries.firstOrNull { it.name == name } ?: Norms
    }
}

/**
 * Reglas de HitBosss (settings.md SET-06.1), pasiva y sin datos: Header Nav, la introducción en Body/M
 * `content/secondary` y la tarjeta de Ajustes con los tres bloques, sin icono y con su nota. Cada fila abre su bloque
 * (las flechas «Siguiente bloque» del Figma son del flujo: no hay control para pasar de un bloque a otro, Pregunta 12).
 */
@Composable
fun RulesScreen(onBack: () -> Unit, onOpenBlock: (RulesBlock) -> Unit, modifier: Modifier = Modifier) {
    val rows = RulesBlock.entries.map { block ->
        settingsRow(
            label = stringResource(block.title),
            icon = null,
            note = stringResource(block.note),
            tag = rulesBlockRowTag(block),
            onClick = { onOpenBlock(block) },
        )
    }
    SettingsSubpage(title = stringResource(R.string.settings_rules), onBack = onBack, modifier = modifier) {
        HbText(
            text = stringResource(R.string.settings_rules_intro),
            style = HbTheme.type.bodyM,
            color = HbTheme.colors.contentSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        SettingsCard(rows, Modifier.padding(top = HbSpacing.md))
    }
}

/**
 * Un bloque de reglas (SET-06.2 normas, 06.3 errores, 06.4 consejos): bajo el Header Nav «Reglas de HitBosss», el
 * título en Display/M (hasta 2 líneas), el subtítulo en Body/M `content/secondary` y una tarjeta con las 7 filas
 * separadas por un divisor a todo el ancho. Cada fila: el número en un cuadrado de 32 (radio 8; `bg/subtle` y
 * `content/primary`, o `bg/error-subtle` y `content/error` en los errores) y, a 12, el título en Body/M SemiBold y el
 * texto en Body/S `content/secondary`.
 */
@Composable
fun RulesBlockScreen(block: RulesBlock, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val items = stringArrayResource(block.items)
    val texts = stringArrayResource(block.texts)
    SettingsSubpage(title = stringResource(R.string.settings_rules), onBack = onBack, modifier = modifier) {
        HbText(
            text = stringResource(block.title),
            style = HbTheme.type.displayM,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() },
        )
        HbText(
            text = stringResource(block.subtitle),
            style = HbTheme.type.bodyM,
            color = HbTheme.colors.contentSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HbSpacing.xs),
        )
        SettingsCardSurface(Modifier.padding(top = HbSpacing.md)) {
            items.forEachIndexed { index, title ->
                if (index > 0) HbDivider()
                RuleRow(number = index + 1, title = title, text = texts.getOrElse(index) { "" }, error = block.error)
            }
        }
    }
}

@Composable
private fun RuleRow(number: Int, title: String, text: String, error: Boolean) {
    val colors = HbTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(HbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
    ) {
        Box(
            Modifier
                .size(RULE_NUMBER_SIZE)
                .background(if (error) colors.bgErrorSubtle else colors.bgSubtle, RoundedCornerShape(HbRadius.xs)),
            contentAlignment = Alignment.Center,
        ) {
            HbText(
                text = number.toString(),
                style = HbTheme.type.figureS,
                color = if (error) colors.contentError else colors.contentPrimary,
            )
        }
        Column(Modifier.weight(1f)) {
            HbText(title, HbTheme.type.bodyMSemiBold)
            HbText(
                text = text,
                style = HbTheme.type.bodyS,
                color = colors.contentSecondary,
                modifier = Modifier.padding(top = HbSpacing.xs2),
            )
        }
    }
}

/**
 * Esqueleto de las subpáginas de Ajustes con fondo gris (Reglas, sus bloques y la Guía para grabar un Hit): Header Nav
 * fijo y el contenido con scroll, márgenes de 16 y 16 por encima. Como Ajustes: `bg/subtle` con tarjetas `bg/surface`;
 * en oscuro, el lienzo.
 */
@Composable
internal fun SettingsSubpage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentTag: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(if (colors.isDark) colors.bgCanvas else colors.bgSubtle),
    ) {
        HbHeader(title = title, type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(contentTag?.let { Modifier.testTag(it) } ?: Modifier)
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.md, bottom = HbSpacing.xl)
                .navigationBarsPadding(),
            content = content,
        )
    }
}

/** Lado del cuadrado del número (medido en Ajustes/F06 a escala 3). */
private val RULE_NUMBER_SIZE = 32.dp

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RulesScreenPreview() {
    HbTheme { RulesScreen(onBack = {}, onOpenBlock = {}) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RulesBlockScreenPreview() {
    HbTheme { RulesBlockScreen(RulesBlock.Errors, onBack = {}) }
}
