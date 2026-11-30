package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Comportamiento de los componentes de listas del DS (F1.6a): avatar, fila, encabezado de grupo y divisor. Con gráficos
 * nativos para que el texto mida de verdad. Las fotos salen de [hbTestImageLoader] (sin red).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbListsTest {

    @get:Rule
    val compose = createComposeRule()

    /** Datos que el avatar ha pedido al `ImageLoader` de prueba. */
    private val requested = mutableListOf<Any?>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext(), requested))

    @After
    fun resetCoil() = Coil.reset()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private val hasNoDescription = SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)

    @Test
    fun `el avatar decorativo no se anuncia ni se toca y mide su diametro`() {
        compose.setContent {
            HbTheme { HbAvatar("marcos_vidal", photoUrl = null, size = HbAvatarSize.M, modifier = Modifier.testTag("a")) }
        }

        compose.onNodeWithTag("a")
            .assert(hasNoDescription)
            .assert(!hasClickAction())
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun `con anillo el avatar mide 8 mas que su diametro`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbAvatar("a", null, HbAvatarSize.M, Modifier.testTag("m"), ring = HbAvatarRing.Brand)
                    HbAvatar("a", null, HbAvatarSize.XL, Modifier.testTag("xl"), ring = HbAvatarRing.Gold)
                    HbAvatar("a", null, HbAvatarSize.S, Modifier.testTag("s"))
                }
            }
        }

        compose.onNodeWithTag("m").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("xl").assertWidthIsEqualTo(104.dp)
        compose.onNodeWithTag("s").assertWidthIsEqualTo(32.dp)
    }

    @Test
    fun `el anillo por puesto es oro, plata, bronce y marca para el resto`() {
        assertEquals(HbAvatarRing.Gold, HbAvatarRing.forRank(1))
        assertEquals(HbAvatarRing.Silver, HbAvatarRing.forRank(2))
        assertEquals(HbAvatarRing.Bronze, HbAvatarRing.forRank(3))
        assertEquals(HbAvatarRing.Brand, HbAvatarRing.forRank(4))
        assertEquals(HbAvatarRing.Brand, HbAvatarRing.forRank(120))
        assertEquals(HbAvatarRing.None, HbAvatarRing.forRank(null))
    }

    @Test
    fun `el avatar con descripcion se anuncia como imagen`() {
        compose.setContent {
            HbTheme { HbAvatar("marcos_vidal", null, HbAvatarSize.L, contentDescription = "marcos_vidal") }
        }

        compose.onNodeWithContentDescription("marcos_vidal").assert(hasRole(Role.Image)).assert(!hasClickAction())
    }

    @Test
    fun `el avatar clicable es un boton con la etiqueta ver foto, avisa al tocarlo y se toca en 48`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("layout")) {
                        HbAvatar("marcos_vidal", HbTestImages.PHOTO, HbAvatarSize.M, onClick = { clicks++ })
                    }
                    HbAvatar("iker_sola", HbTestImages.PHOTO, HbAvatarSize.S, contentDescription = "iker_sola", onClick = {})
                }
            }
        }

        compose.onNodeWithContentDescription("Ver foto de marcos_vidal")
            .assert(hasRole(Role.Button))
            .assertTouchWidthIsEqualTo(48.dp)
            .performClick()
        compose.onNodeWithTag("layout").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithContentDescription("iker_sola").assert(hasRole(Role.Button)).assertTouchHeightIsEqualTo(48.dp)
        assertEquals(1, clicks)
    }

    @Test
    fun `sin foto el avatar ignora el onClick, no se toca ni anuncia ver foto`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("null")) { HbAvatar("marcos_vidal", null, HbAvatarSize.M, onClick = { clicks++ }) }
                    Box(Modifier.testTag("blank")) { HbAvatar("iker_sola", " ", HbAvatarSize.M, onClick = { clicks++ }) }
                }
            }
        }

        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
        listOf("null", "blank").forEach { tag -> compose.onNodeWithTag(tag).assertHeightIsEqualTo(40.dp).performClick() }
        compose.onNodeWithContentDescription("Ver foto de marcos_vidal").assertDoesNotExist()
        compose.onNodeWithContentDescription("Ver foto de iker_sola").assertDoesNotExist()
        assertEquals(0, clicks)
    }

    @Test
    fun `el avatar solo pide la foto si hay url`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbAvatar("marcos_vidal", HbTestImages.PHOTO, HbAvatarSize.M)
                    HbAvatar("iker_sola", null, HbAvatarSize.M)
                    HbAvatar("laser", "  ", HbAvatarSize.M)
                }
            }
        }
        compose.waitForIdle()

        assertEquals(listOf<Any?>(HbTestImages.PHOTO), requested)
    }

    @Test
    fun `la fila avisa al tocarla y lee juntos la etiqueta, la nota y el valor`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbListItem(
                        label = "Editar perfil",
                        onClick = { clicks++ },
                        icon = painterResource(HbIcons.EditFill),
                        note = "Foto, usuario, redes y datos personales",
                    )
                    HbListItem("Idioma", onClick = { clicks++ }, icon = painterResource(HbIcons.Language), value = "Español")
                }
            }
        }

        compose.onNodeWithText("Editar perfil")
            .assert(hasText("Foto, usuario, redes y datos personales"))
            .assert(hasRole(Role.Button))
            .assert(hasNoDescription)
            .performClick()
        compose.onNodeWithText("Idioma").assert(hasText("Español")).performClick()
        assertEquals(2, clicks)
    }

    @Test
    fun `la fila mide 56 con y sin nota`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbListItem("Editar perfil", {}, Modifier.testTag("note"), note = "Foto, usuario, redes y datos personales")
                    HbListItem("Cerrar sesión", {}, Modifier.testTag("plain"), showChevron = false)
                }
            }
        }

        compose.onNodeWithTag("note").assertHeightIsEqualTo(56.dp).assertWidthIsEqualTo(390.dp)
        compose.onNodeWithTag("plain").assertHeightIsEqualTo(56.dp)
    }

    @Test
    fun `la fila sin onClick no se toca pero se lee entera`() {
        compose.setContent {
            HbTheme { HbListItem("Versión", onClick = null, value = "4.0.0", showChevron = false) }
        }

        compose.onNodeWithText("Versión").assert(hasText("4.0.0")).assert(!hasClickAction())
    }

    @Test
    fun `lo que se da en la semantica del trailing se lee con la fila`() {
        compose.setContent {
            HbTheme {
                HbListItem(
                    label = "Hits pendientes",
                    onClick = {},
                    trailing = {
                        Box(Modifier.semantics { contentDescription = "3" }) { HbBadge(HbBadgeValue.Count(3)) }
                    },
                )
            }
        }

        compose.onNodeWithText("Hits pendientes").assert(hasContentDescription("3"))
    }

    @Test
    fun `el encabezado se anuncia como encabezado con el titulo y la meta, mide 40 y no se toca`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbSectionHeaderType.entries.forEach { type ->
                        HbSectionHeader("Élite", Modifier.testTag(type.name), type = type, meta = "105–109 kg")
                    }
                }
            }
        }

        HbSectionHeaderType.entries.forEach { type ->
            compose.onNodeWithTag(type.name)
                .assert(isHeading())
                .assert(hasText("ÉLITE"))
                .assert(hasText("105–109 KG"))
                .assert(!hasClickAction())
                .assertHeightIsEqualTo(40.dp)
                .assertWidthIsEqualTo(390.dp)
        }
    }

    /**
     * Intrínsecas del encabezado (F15.38): con `IntrinsicSize.Max` mide lo que título y meta en fila (lo mismo que sin
     * límite de ancho, en un scroll horizontal) y 40 de alto; con `IntrinsicSize.Min`, lo que pide la mayor de las dos,
     * con la meta bajo el título (más alto que 40). Sin límite de ancho no falla.
     */
    @Test
    fun `el encabezado con meta tiene intrinsecas y aguanta un ancho sin limite`() {
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.width(IntrinsicSize.Max)) {
                        HbSectionHeader("Élite", Modifier.testTag("max"), type = HbSectionHeaderType.Band, meta = "105–109 kg")
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        HbSectionHeader("Élite", Modifier.testTag("free"), type = HbSectionHeaderType.Band, meta = "105–109 kg")
                    }
                    Box(Modifier.width(IntrinsicSize.Min)) {
                        HbSectionHeader("Élite", Modifier.testTag("min"), type = HbSectionHeaderType.Band, meta = "105–109 kg")
                    }
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        HbSectionHeader("Élite", Modifier.width(390.dp).testTag("row"), type = HbSectionHeaderType.Band, meta = "105–109 kg")
                    }
                }
            }
        }

        val max = compose.onNodeWithTag("max").fetchSemanticsNode().size
        val free = compose.onNodeWithTag("free").fetchSemanticsNode().size
        val min = compose.onNodeWithTag("min").fetchSemanticsNode().size
        assertEquals(max, free)
        assertTrue(min.width < max.width)
        assertTrue(min.height > max.height)
        compose.onNodeWithTag("max").assertHeightIsEqualTo(40.dp)
        compose.onNodeWithTag("row").assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun `el hueco de imagen ocupa lo que le dan y no se anuncia`() {
        compose.setContent { HbTheme { HbImagePlaceholder(Modifier.testTag("p").size(324.dp, 120.dp)) } }

        compose.onNodeWithTag("p").assertWidthIsEqualTo(324.dp).assertHeightIsEqualTo(120.dp)
        val config = compose.onNodeWithTag("p").fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsProperties.ContentDescription))
    }

    @Test
    fun `el divisor mide 1 de grueso, ocupa el largo disponible y no se anuncia`() {
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.width(200.dp)) { HbDivider(Modifier.testTag("h")) }
                    Box(Modifier.height(40.dp)) { HbDivider(Modifier.testTag("v"), HbDividerOrientation.Vertical) }
                }
            }
        }

        compose.onNodeWithTag("h").assertHeightIsEqualTo(1.dp).assertWidthIsEqualTo(200.dp)
        compose.onNodeWithTag("v").assertWidthIsEqualTo(1.dp).assertHeightIsEqualTo(40.dp)
        val config = compose.onNodeWithTag("h").fetchSemanticsNode().config
        assertFalse(config.contains(SemanticsProperties.ContentDescription))
        assertFalse(config.contains(SemanticsProperties.Text))
    }
}
