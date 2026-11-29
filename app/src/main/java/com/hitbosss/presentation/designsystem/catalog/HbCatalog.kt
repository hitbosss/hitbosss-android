// Herramienta de desarrollo (A25): los textos son rótulos y datos de ejemplo, no textos de usuario, y R8 los quita
// de release con el resto del catálogo.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Catálogo de depuración del Design System (F1.10, 01-architecture §2): todos los componentes `Hb*` con sus variantes,
 * en claro u oscuro, para revisarlos en el emulador (ripple, foco con teclado, ventanas aparte, barras del sistema).
 *
 * Solo existe con `BuildConfig.DEV_HOOKS` (A25): [open] se llama dentro de `if (BuildConfig.DEV_HOOKS …)` en
 * `MainActivity` y nada más referencia este paquete, así que R8 lo quita de `release` e `internal` (comprobado con
 * `mapping.txt` y `dexdump`).
 *
 * Se abre con un intent (builds `debug`, `lan` y `qaRelease`):
 * ```
 * adb shell am start --activity-clear-task -n com.hitbosss/.MainActivity --ez dev_ds_catalog true
 * ```
 * `--activity-clear-task` hace falta si la app ya está abierta (si no, Android lleva la tarea al frente y descarta el
 * intent). En el catálogo, atrás vuelve al índice y, en el índice, cierra la actividad.
 */
object HbCatalog {
    /** Extra booleano del intent que abre el catálogo en lugar de la app. */
    const val EXTRA_OPEN = "dev_ds_catalog"

    /**
     * Si [intent] pide el catálogo, lo pone como contenido de [activity] (a sangre, como la app) y devuelve `true`;
     * quien llama no debe montar la app. Al recrear la actividad (giro, modo oscuro del sistema) el intent sigue ahí y
     * el catálogo vuelve con su estado.
     */
    fun open(activity: ComponentActivity, intent: Intent?): Boolean {
        if (intent?.getBooleanExtra(EXTRA_OPEN, false) != true) return false
        activity.enableEdgeToEdge()
        activity.setContent { HbCatalogScreen() }
        return true
    }
}

/** Tema del catálogo: el del sistema (como la app, A5) o uno fijo para comparar sin tocar el sistema. */
internal enum class CatalogTheme(val label: String) { System("Sistema"), Light("Claro"), Dark("Oscuro") }

/** Cola de Toasts del catálogo (el host va abajo, encima de cualquier sección). */
internal val LocalCatalogToasts = staticCompositionLocalOf<SnackbarHostState> { error("Fuera del catálogo") }

/**
 * Pantalla del catálogo: cabecera (Large en el índice, Nav en una sección), selector de tema y el índice de grupos del
 * Figma o la sección abierta. El estado (tema, sección) sobrevive a recrear la actividad.
 */
@Composable
internal fun HbCatalogScreen(modifier: Modifier = Modifier) {
    var theme by rememberSaveable { mutableStateOf(CatalogTheme.System) }
    var section by rememberSaveable { mutableStateOf<CatalogSection?>(null) }
    val dark = when (theme) {
        CatalogTheme.System -> isSystemInDarkTheme()
        CatalogTheme.Light -> false
        CatalogTheme.Dark -> true
    }
    HbTheme(darkTheme = dark) {
        HbSystemBars()
        val toasts = remember { SnackbarHostState() }
        CompositionLocalProvider(LocalCatalogToasts provides toasts) {
            Box(
                modifier
                    .fillMaxSize()
                    .background(HbTheme.colors.bgCanvas)
                    .devTestTagsAsResourceId()
                    .testTag(CatalogTags.ROOT),
            ) {
                Column(Modifier.fillMaxSize()) {
                    val current = section
                    if (current == null) {
                        HbHeader(title = "Catálogo", type = HbHeaderType.Large)
                    } else {
                        BackHandler { section = null }
                        HbHeader(title = current.title, type = HbHeaderType.Nav, onBack = { section = null })
                    }
                    HbSegmentedControl(
                        items = CatalogTheme.entries.map { it.label },
                        selectedIndex = theme.ordinal,
                        onSelect = { theme = CatalogTheme.entries[it] },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HbSpacing.screenHorizontal, vertical = HbSpacing.xs)
                            .testTag(CatalogTags.THEME),
                    )
                    // Cada sección con su propio desplazamiento (al volver al índice, el índice arriba).
                    key(current) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(bottom = HbSpacing.xl4)
                                .testTag(CatalogTags.SCROLL),
                        ) {
                            if (current == null) CatalogIndex(onOpen = { section = it }) else CatalogSectionContent(current)
                        }
                    }
                }
                HbToastHost(toasts, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

/** Índice: un grupo del Figma por fila, con los componentes que lleva. */
@Composable
private fun CatalogIndex(onOpen: (CatalogSection) -> Unit) {
    CatalogSection.entries.forEach { section ->
        HbListItem(
            label = section.title,
            note = section.components,
            onClick = { onOpen(section) },
            modifier = Modifier.testTag(CatalogTags.section(section)),
            showDivider = section != CatalogSection.entries.last(),
        )
    }
}

/** Grupos del Design System en el orden del Figma (`Scope-ref/Design System/<grupo>`). */
internal enum class CatalogSection(val title: String, val components: String) {
    Buttons("Buttons", "Button, Icon Button, FAB, Botón grabar, Botón social, Botón red social"),
    ChipsAndTabs("Chips and tabs", "Chip, Segmented Control (Segment y Underline)"),
    TagsAndBadges("Tags and badges", "Tag, Badge"),
    FormControls("Form Controls", "Text Field, Search Field, Checkbox, Radio, Switch, Option Row, Exercise Selector"),
    Lists("Lists", "Avatar, List Item, Section Header, Divider, hueco de imagen"),
    Cards("Cards", "Stat, Ficha de estadísticas, Gráfica de evolución, Hero, Visor · Foto de perfil"),
    Navigation("Navigation", "Header, Sheet Header, Modal Sheet, Tab Bar, Page Indicator, Status Bar"),
    Feedback("Feedback", "Alert, Toast, Dialog, Empty State, Fantasma, Skeleton, Spinner, Progress Bar, Menú · Hit"),
    Ranking("Ranking", "Ranking Card, País, Nivel, Banderas, Tu posición"),
    Brand("Brand e iconos", "Logo, Isotipo, Icono de app, Ilustración, HbIcons"),
}

@Composable
private fun CatalogSectionContent(section: CatalogSection) {
    when (section) {
        CatalogSection.Buttons -> CatalogButtons()
        CatalogSection.ChipsAndTabs -> CatalogChipsAndTabs()
        CatalogSection.TagsAndBadges -> CatalogTagsAndBadges()
        CatalogSection.FormControls -> CatalogFormControls()
        CatalogSection.Lists -> CatalogLists()
        CatalogSection.Cards -> CatalogCards()
        CatalogSection.Navigation -> CatalogNavigation()
        CatalogSection.Feedback -> CatalogFeedback()
        CatalogSection.Ranking -> CatalogRanking()
        CatalogSection.Brand -> CatalogBrand()
    }
}

/** `testTag`s del catálogo (salen como resource-id para `emu.py --id`). */
internal object CatalogTags {
    const val ROOT = "catalog_root"
    const val THEME = "catalog_theme"
    const val SCROLL = "catalog_scroll"
    const val OPEN_DIALOG = "catalog_open_dialog"
    const val OPEN_DIALOG_DESTRUCTIVE = "catalog_open_dialog_destructive"
    const val OPEN_DIALOG_SINGLE = "catalog_open_dialog_single"
    const val OPEN_FLOATING_MENU = "catalog_open_floating_menu"
    const val OPEN_SHEET = "catalog_open_sheet"
    const val OPEN_SHEET_PLAIN = "catalog_open_sheet_plain"
    const val OPEN_VIEWER_RANKING = "catalog_open_viewer_ranking"
    const val OPEN_VIEWER_PROFILE = "catalog_open_viewer_profile"
    const val SHEET = "catalog_sheet"
    const val SHEET_CONTENT = "catalog_sheet_content"

    fun section(section: CatalogSection) = "catalog_section_${section.name}"
    fun component(name: String) = "catalog_component_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
