package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbCountryLabel
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbLevel
import com.hitbosss.presentation.designsystem.components.HbLevelLabel
import com.hitbosss.presentation.designsystem.components.HbRankingCard
import com.hitbosss.presentation.designsystem.components.HbRankingCardType
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.HbYourPosition
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Componentes de ranking (F1.9) con la disposición de sus fichas del Figma, para `/figma-check`
 * (`Design System/ranking/…`). La foto del Figma es el damero de «sin imagen» (en Tu posición, una persona): aquí, la
 * foto sintética de [hbTestImageLoader].
 * - Hoja `Ranking Card` (422 × 745): Gold, Silver, Bronze y Default en (16, 16 + 81·i), 362 de ancho; Default con 5 y 6
 *   cifras en (16, 340) y (16, 421) (el Figma escribe «4» a 14 y 12; aquí 10000 y 100000); Mi en (16, 502 + 81·i), 390.
 * - `Ficha · Ranking Card`, sección 04: tarjetas Light / Dark en X 80 / 812, Y 2207, W 708 H 455; filas en (25, 57 + 77·i).
 * - Hoja `Tu posición` (390 × 245): zona Inicial en (24, 24) y Fija en (24, 130), 342 de ancho.
 * - `Ficha · Tu posición`, sección 04: tarjetas en X 80 / 812, Y 1640, W 708 H 267; zonas en (25, 57) y (25, 151).
 * - Hoja `Ranking Card/País` (690 × 652): las 201 banderas con su código, rejilla de 55 × 36 desde (20, 20,5).
 * - `Ficha · Ranking Card/País`, sección 04 (oscuro): tarjeta X 812 Y 1650 W 708 H 91.
 * - Hoja `Ranking Card/Nivel` (121 × 141): los 5 niveles en X 16, líneas base 25 + 25·i; la ficha, sección 04 (oscuro):
 *   tarjeta X 812 Y 1439 W 708 H 91.
 * - Estados sin dibujo: lista con foco, sin foto, sin país ni nivel, nombre largo, orden HitPoints, libras, letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbRankingScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun cardSheetLight() = capture(422, 745) { CardSheet() }

    @Test @Config(qualifiers = WIDE_DARK)
    fun cardSheetDark() = capture(422, 745) { CardSheet() }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun cardThemeLight() = capture(708, 455) { CardTheme("Light") }

    @Test @Config(qualifiers = WIDE_DARK)
    fun cardThemeDark() = capture(708, 455) { CardTheme("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun cardListLight() = capture(390, 420) { CardList() }

    @Test @Config(qualifiers = DARK)
    fun cardListDark() = capture(390, 420) { CardList() }

    @Test @Config(qualifiers = LIGHT)
    fun cardListFocusedLight() = capture(390, 420) { CardList(focusedRow = 2) }

    @Test @Config(qualifiers = DARK)
    fun cardListFocusedDark() = capture(390, 420) { CardList(focusedRow = 2) }

    @Test @Config(qualifiers = LIGHT)
    fun cardCasesLight() = capture(390, 360) { CardCases() }

    @Test @Config(qualifiers = DARK)
    fun cardCasesDark() = capture(390, 360) { CardCases() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 560) { HbFontScale(2f) { LargeFont() } }

    @Test @Config(qualifiers = LIGHT)
    fun yourPositionSheetLight() = capture(390, 245) { YourPositionSheet() }

    @Test @Config(qualifiers = DARK)
    fun yourPositionSheetDark() = capture(390, 245) { YourPositionSheet() }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun yourPositionThemeLight() = capture(708, 267) { YourPositionTheme("Light") }

    @Test @Config(qualifiers = WIDE_DARK)
    fun yourPositionThemeDark() = capture(708, 267) { YourPositionTheme("Dark") }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun countrySheetLight() = capture(690, 652) { CountrySheet() }

    @Test @Config(qualifiers = WIDE_DARK)
    fun countrySheetDark() = capture(690, 652) { CountrySheet() }

    @Test @Config(qualifiers = WIDE_DARK)
    fun countryThemeDark() = capture(708, 91) { CountryTheme() }

    @Test @Config(qualifiers = LIGHT)
    fun levelSheetLight() = capture(121, 141) { LevelSheet(full = true) }

    @Test @Config(qualifiers = DARK)
    fun levelSheetDark() = capture(121, 141) { LevelSheet(full = true) }

    @Test @Config(qualifiers = WIDE_DARK)
    fun levelThemeDark() = capture(708, 91) { LevelTheme() }

    @Test @Config(qualifiers = LIGHT)
    fun levelShortLight() = capture(121, 141) { LevelSheet(full = false) }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun flagsEnlargedLight() = capture(700, 260) { FlagsEnlarged() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val WIDE_LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val WIDE_DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

/** Fila con los datos de la hoja: «USERNAME», «XXX KG», «XX HP», «ES · PRINCIPIANTE». */
@Composable
private fun SheetCard(position: Int, type: HbRankingCardType, width: Int) {
    HbRankingCard(
        position = position,
        username = "USERNAME",
        profilePicUrl = HbTestImages.PHOTO,
        countryCode = "ES",
        primaryValue = "XXX",
        primaryUnit = HbStatsUnit.KG,
        secondaryValue = "XX",
        secondaryUnit = HbStatsUnit.HP,
        onClick = {},
        modifier = Modifier.width(width.dp),
        type = type,
        level = HbLevel.Beginner,
        onAvatarClick = {},
    )
}

@Composable
private fun CardSheet() {
    val rows = listOf(
        1 to HbRankingCardType.Gold,
        2 to HbRankingCardType.Silver,
        3 to HbRankingCardType.Bronze,
        4 to HbRankingCardType.Default,
        10000 to HbRankingCardType.Default,
        100000 to HbRankingCardType.Default,
        4 to HbRankingCardType.Mine,
        10000 to HbRankingCardType.Mine,
        100000 to HbRankingCardType.Mine,
    )
    rows.forEachIndexed { i, (position, type) ->
        At(16, 16 + 81 * i) { SheetCard(position, type, if (type == HbRankingCardType.Mine) 390 else 362) }
    }
}

@Composable
private fun CardTheme(label: String) {
    Box {
        ThemeCard(708.dp, 455.dp, label)
        val rows = listOf(
            1 to HbRankingCardType.Gold,
            2 to HbRankingCardType.Silver,
            3 to HbRankingCardType.Bronze,
            4 to HbRankingCardType.Default,
            4 to HbRankingCardType.Mine,
        )
        rows.forEachIndexed { i, (position, type) ->
            At(25, 57 + 77 * i) { SheetCard(position, type, if (type == HbRankingCardType.Mine) 390 else 362) }
        }
    }
}

/** Datos de Ranking/Flujo 01 (inventados). */
private data class RankRow(val position: Int, val name: String, val country: String?, val kg: String, val hp: String)

private val FLOW_ROWS = listOf(
    RankRow(1, "RAFABRUTO", "ES", "220", "142,3"),
    RankRow(2, "LUKA_BERG", "SE", "205", "135,8"),
    RankRow(3, "KUBA_NOWAK", "PL", "197,5", "129,6"),
    RankRow(4, "OWEN_LIFTS", "GB", "190", "124,1"),
    RankRow(5, "IKER_SOLA", "ES", "185", "120,5"),
    RankRow(6, "WADE_CARTER", "US", "180", "116,2"),
)

/**
 * Lista de RNK-01.1 (contenedor de 358 con borde y radio `radius/sm`, que no es del DS): con [focusedRow], esa fila con
 * foco de teclado: el anillo se ve entero arriba y abajo (encima de las vecinas; a los lados lo recorta el contenedor).
 */
@Composable
private fun CardList(focusedRow: Int? = null) {
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        Modifier
            .padding(16.dp)
            .width(358.dp)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .padding(HbBorder.thin)
            .clip(shape),
    ) {
        FLOW_ROWS.forEachIndexed { i, row ->
            HbRankingCard(
                position = row.position,
                username = row.name,
                profilePicUrl = if (i % 2 == 0) HbTestImages.PHOTO else null,
                countryCode = row.country,
                primaryValue = row.kg,
                primaryUnit = HbStatsUnit.KG,
                secondaryValue = row.hp,
                secondaryUnit = HbStatsUnit.HP,
                onClick = {},
                onAvatarClick = {},
                interactionSource = rememberShownInteraction(if (i == focusedRow) Shown.Focused else Shown.Default),
            )
        }
    }
}

/**
 * Casos sin dibujo: tu fila (Mine) en el podio, sin país (solo nivel), país sin bandera en el Figma («XK»), nombre largo
 * con «…», orden HitPoints (cifras intercambiadas) y libras.
 */
@Composable
private fun CardCases() {
    Column(Modifier.padding(top = 16.dp).width(390.dp)) {
        HbRankingCard(2, "MARCOS_VIDAL", null, "ES", "205", HbStatsUnit.KG, "135,8", HbStatsUnit.HP, {},
            type = HbRankingCardType.Mine, level = HbLevel.Elite)
        HbRankingCard(7, "THEO_MARCHAND", null, null, "172,5", HbStatsUnit.KG, "112,4", HbStatsUnit.HP, {},
            level = HbLevel.Advanced)
        HbRankingCard(8, "NICO_FERRARI", null, "XK", "165", HbStatsUnit.KG, "109,3", HbStatsUnit.HP, {},
            level = HbLevel.Intermediate)
        HbRankingCard(9, "ALEXANDRA_SOLER_DOMINGUEZ", null, "MX", "160", HbStatsUnit.KG, "105,7", HbStatsUnit.HP, {},
            level = HbLevel.Noob)
        HbRankingCard(10, "LUCIA_MORA", null, "AR", "102,1", HbStatsUnit.HP, "155", HbStatsUnit.KG, {})
    }
}

@Composable
private fun LargeFont() {
    Column(Modifier.padding(top = 16.dp).width(390.dp)) {
        HbYourPosition(16, "MARCOS_VIDAL", null, "ES", "152,5", HbStatsUnit.KG, "90,2", HbStatsUnit.HP, pinned = true, {})
        HbRankingCard(1, "RAFABRUTO", null, "ES", "220", HbStatsUnit.KG, "142,3", HbStatsUnit.HP, {},
            level = HbLevel.Beginner)
        HbRankingCard(4, "OWEN_LIFTS", null, "GB", "190", HbStatsUnit.KG, "124,1", HbStatsUnit.HP, {},
            level = HbLevel.Intermediate)
        HbRankingCard(16, "MARCOS_VIDAL", null, "ES", "335,98", HbStatsUnit.LBS, "90,2", HbStatsUnit.HP, {},
            type = HbRankingCardType.Mine)
    }
}

@Composable
private fun SheetYourPosition(pinned: Boolean) {
    HbYourPosition(
        position = 16,
        username = "MARCOS_VIDAL",
        profilePicUrl = HbTestImages.PHOTO,
        countryCode = "ES",
        primaryValue = "152,5",
        primaryUnit = HbStatsUnit.KG,
        secondaryValue = "90,2",
        secondaryUnit = HbStatsUnit.HP,
        pinned = pinned,
        onSeeClick = {},
        modifier = Modifier.width(342.dp),
    )
}

@Composable
private fun YourPositionSheet() {
    At(24, 24) { SheetYourPosition(pinned = false) }
    At(24, 130) { SheetYourPosition(pinned = true) }
}

@Composable
private fun YourPositionTheme(label: String) {
    Box {
        ThemeCard(708.dp, 267.dp, label)
        At(25, 57) { SheetYourPosition(pinned = false) }
        At(25, 151) { SheetYourPosition(pinned = true) }
    }
}

/** Códigos de la hoja `Ranking Card/País`, en su orden (ES primero). */
private val SHEET_CODES = (
    "ES AD AE AF AG AL AM AN AO AR AT AU AW AZ BA BB BD BE BF BG BH BI BJ BN BO BR BS BT BV BW BY BZ CA CD CF CG CH CI " +
        "CL CM CN CO CR CU CV CW CY CZ DE DJ DK DM DO DZ EC EE EG ER ET FI FJ FM FR GA GB GD GE GH GM GN GQ GR GT GW GY " +
        "HK HN HR HT HU ID IE IL IN IQ IR IS IT JM JO JP KE KG KH KI KM KP KR KW KZ LA LB LC LI LK LR LS LT LU LV LY MA " +
        "MC MD ME MG MH MK ML MM MN MR MT MU MV MW MX MY MZ NA NE NG NI NL NO NP NR NZ OM PA PE PG PH PK PL PS PT PW PY " +
        "QA RO RS RU RW SA SB SC SD SE SG SI SK SL SM SN SO SR SS ST SV SX SY SZ TD TG TH TJ TL TM TN TO TR TT TV TZ UA " +
        "UG US UY UZ VA VC VE VI VN VU WS YE ZA ZM ZW"
    ).split(' ')

/**
 * Hoja `País`: bandera de 11 × 8 en (20 + 55·c, 20,5 + 36·f) y el código en su línea base (= borde inferior de la
 * bandera): la caja de Label/M (16) empieza 13,2 por encima de la línea base, en 15,3 + 36·f.
 */
@Composable
private fun CountrySheet() {
    SHEET_CODES.forEachIndexed { i, code ->
        At(20 + 55 * (i % 12), 15.3f + 36 * (i / 12)) { HbCountryLabel(code) }
    }
}

@Composable
private fun CountryTheme() {
    Box {
        ThemeCard(708.dp, 91.dp, "Dark")
        listOf(25, 68, 112, 156, 200, 244, 288, 334).zip(SHEET_CODES).forEach { (x, code) ->
            At(x, 52.8f) { HbCountryLabel(code) }
        }
    }
}

/** Hoja `Nivel`: en el orden de la hoja, líneas base en 25 + 25·i (la caja de Label/M empieza 13,2 más arriba). */
@Composable
private fun LevelSheet(full: Boolean) {
    listOf(HbLevel.Beginner, HbLevel.Elite, HbLevel.Advanced, HbLevel.Intermediate, HbLevel.Noob)
        .forEachIndexed { i, level -> At(16, 11.8f + 25 * i) { HbLevelLabel(level, full = full) } }
}

/** `Ficha · Ranking Card/Nivel`, sección 04 (oscuro): tarjeta X 812 Y 1439 W 708 H 91, niveles con la línea base en 66. */
@Composable
private fun LevelTheme() {
    Box {
        ThemeCard(708.dp, 91.dp, "Dark")
        listOf(HbLevel.Beginner, HbLevel.Elite, HbLevel.Advanced, HbLevel.Intermediate, HbLevel.Noob)
            .zip(listOf(25, 126, 174, 255, 344))
            .forEach { (level, x) -> At(x, 52.8f) { HbLevelLabel(level) } }
    }
}

/** Banderas a 5× (55 × 40) para revisar el dibujo: esquinas, filo al 10 % y las que tienen máscaras anidadas. */
@Composable
private fun FlagsEnlarged() {
    Box(Modifier.background(HbTheme.colors.bgSurface)) {
        listOf("ES", "GB", "US", "HR", "KI", "WS", "ME", "NP", "VA", "SA", "LK", "BR").forEachIndexed { i, code ->
            At(16 + 112 * (i % 6), 16 + 120 * (i / 6)) {
                val width = when (code) {
                    "VA" -> 45
                    "NP" -> 35
                    else -> 55
                }
                HbFlag(code, Modifier.size(width.dp, 40.dp))
            }
        }
    }
}
