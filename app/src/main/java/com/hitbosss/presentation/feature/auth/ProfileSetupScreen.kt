package com.hitbosss.presentation.feature.auth

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.USERNAME_MAX_LENGTH
import com.hitbosss.domain.model.usernameInput
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.hbToastAnchor
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.legal.LegalSheetHost
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Ficha de competición: conecta [ProfileSetupViewModel] con la pantalla, la salida a Acceso, la cámara y el selector de
 * fotos del sistema (con el permiso de cámara), los Toast de error y la hoja de los textos legales.
 *
 * @param onLeave atrás en el paso del nombre o sin aceptar los términos: a Acceso.
 * @param onRegistered ficha guardada y «Aceptar» en «¡Ficha completa!»: al Ranking.
 */
@Composable
fun ProfileSetupRoute(
    onLeave: () -> Unit,
    onRegistered: () -> Unit,
    viewModel: ProfileSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave by rememberUpdatedState(onLeave)
    val registered by rememberUpdatedState(onRegistered)
    val context = LocalContext.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    // A dónde escribe la cámara mientras se pide el permiso (sobrevive a recrear la actividad).
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        viewModel.onAction(ProfileSetupAction.CameraResult(saved))
    }
    // Sin app que atienda la cámara o el selector (móvil sin cámara: `camera.any` no es obligatoria), un Toast, no un cierre.
    val noCamera = { viewModel.onAction(ProfileSetupAction.PhotoAppMissing(camera = true)) }
    val noGallery = { viewModel.onAction(ProfileSetupAction.PhotoAppMissing(camera = false)) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = cameraTarget
        when {
            !granted -> viewModel.onAction(ProfileSetupAction.CameraDenied)
            target != null -> takePicture.launchOrElse(target.toUri(), noCamera)
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onAction(ProfileSetupAction.PhotoPicked(uri.toString()))
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    ProfileSetupEvent.Leave -> leave()
                    ProfileSetupEvent.Registered -> registered()
                    is ProfileSetupEvent.OpenCamera -> {
                        cameraTarget = event.target
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            takePicture.launchOrElse(event.target.toUri(), noCamera)
                        } else {
                            cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera)
                        }
                    }
                    ProfileSetupEvent.OpenGallery ->
                        pickPhoto.launchOrElse(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly), noGallery)
                    is ProfileSetupEvent.ShowError -> scope.launch {
                        errors.show(
                            error = event.error,
                            onRetry = if (event.retry) ({ viewModel.onAction(ProfileSetupAction.RetrySave) }) else null,
                        )
                    }
                }
            }
        }
    }
    ProfileSetupScreen(state = state, onAction = viewModel::onAction)
    LegalSheetHost(state.legalSheet, onDismiss = { viewModel.onAction(ProfileSetupAction.CloseLegal) })
}

/**
 * Lanza [input] y, si ninguna app del móvil lo atiende (`ActivityNotFoundException`: sin app de cámara, sin selector de
 * fotos), llama a [onMissing] en vez de dejar que la excepción cierre la app.
 */
internal fun <I> ActivityResultLauncher<I>.launchOrElse(input: I, onMissing: () -> Unit) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        onMissing()
    }
}

/**
 * La ficha de competición (login.md LOG-06.1–06.13): el paso en curso y, guardada, «¡Ficha completa!» encima. Sigue el
 * tema del sistema (el Figma solo la dibuja en claro; la tarjeta es siempre oscura). Atrás del sistema = la flecha (al
 * paso anterior; en el nombre, fuera).
 */
@Composable
fun ProfileSetupScreen(
    state: ProfileSetupUiState,
    onAction: (ProfileSetupAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onAction(ProfileSetupAction.Back) }
    when (state.step) {
        ProfileSetupStep.Username -> UsernameStep(state, onAction, modifier)
        ProfileSetupStep.Photo -> PhotoStep(state, onAction, modifier)
        ProfileSetupStep.Country -> CountryStep(state, onAction, modifier)
        ProfileSetupStep.Gender -> GenderStep(state, onAction, modifier)
        ProfileSetupStep.BirthDate -> BirthDateStep(state, onAction, modifier)
        ProfileSetupStep.Height -> HeightStep(state, onAction, modifier)
        ProfileSetupStep.Weight -> WeightStep(state, onAction, modifier)
    }
    if (state.completed) ProfileCompleteDialog(onEnter = { onAction(ProfileSetupAction.EnterApp) })
}

/**
 * «¡Ficha completa!» (LOG-06.13, x6640) encima del peso con la tarjeta llena: DS Dialog Default con un solo botón,
 * «Aceptar» (la flecha del Figma dice «Ver ranking»), que entra en el Ranking (LOG-06.14). Atrás y tocar fuera, igual: la
 * ficha ya está guardada y no hay otro camino.
 */
@Composable
private fun ProfileCompleteDialog(onEnter: () -> Unit) {
    HbDialog(
        type = HbDialogType.Default,
        title = stringResource(R.string.auth_profile_complete_title),
        message = stringResource(R.string.auth_profile_complete_message),
        confirmText = stringResource(R.string.common_accept),
        onConfirm = onEnter,
        onDismissRequest = onEnter,
        dismissText = null,
    )
}

/**
 * Paso del nombre de la ficha (login.md LOG-06.2–06.4; medido en Login/Flujo 06 x1030, x1540 y x2050) con el modal de
 * bienvenida (LOG-06.1, [ProfileSetupWelcome]) o, si la cuenta no aceptó los términos en este móvil, la hoja LOG-07.3
 * ([TermsSheet]) encima.
 *
 * Sin overlays, el foco va al nombre (el modal «deja 06.2 con el foco en el nombre»).
 */
@Composable
private fun UsernameStep(
    state: ProfileSetupUiState,
    onAction: (ProfileSetupAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val overlay = state.welcome || state.termsSheet
    LaunchedEffect(overlay) { if (!overlay) focusRequester.requestFocus() }
    ProfileSetupStepLayout(
        card = { CompetitorCard(state.cardContent()) },
        overline = stringResource(R.string.auth_profile_username_overline),
        title = stringResource(R.string.auth_profile_username_title),
        subtitle = stringResource(R.string.auth_profile_username_subtitle),
        onBack = { onAction(ProfileSetupAction.Back) },
        modifier = modifier,
        bottom = {
            HbButton(
                text = stringResource(R.string.common_continue),
                onClick = { onAction(ProfileSetupAction.Continue) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ProfileSetupTags.CONTINUE),
                enabled = state.canContinue,
            )
        },
    ) {
        UsernameField(
            state = state,
            onValueChange = { onAction(ProfileSetupAction.UsernameChanged(it)) },
            onDone = { onAction(ProfileSetupAction.Continue) },
            modifier = Modifier.focusRequester(focusRequester),
        )
        Spacer(Modifier.height(HbSpacing.xs))
        Row(Modifier.fillMaxWidth()) {
            UsernameStatusLine(state, Modifier.weight(1f))
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(
                stringResource(R.string.auth_profile_username_counter, state.username.length, USERNAME_MAX_LENGTH),
                HbTheme.type.bodyS,
                color = HbTheme.colors.contentTertiary,
            )
        }
    }
    if (state.welcome) {
        ProfileSetupWelcome(
            onContinue = { onAction(ProfileSetupAction.WelcomeContinue) },
            onBack = { onAction(ProfileSetupAction.Back) },
        )
    }
    if (state.termsSheet) {
        TermsSheet(
            consent = state.consent,
            onPrivacyChange = { onAction(ProfileSetupAction.PrivacyChanged(it)) },
            onTermsChange = { onAction(ProfileSetupAction.TermsChanged(it)) },
            onOpenLegal = { onAction(ProfileSetupAction.OpenLegal(it)) },
            onContinue = { onAction(ProfileSetupAction.TermsContinue) },
            onDismiss = { onAction(ProfileSetupAction.TermsClose) },
        )
    }
}

/**
 * El esqueleto común de los pasos de la ficha (login.md LOG-06, «Esqueleto común»): Header Nav «Ficha de competición»,
 * la tarjeta ([card]) a 8 de la cabecera, a 16 el sobretítulo (Label/S SemiBold, `content/brand`), a 8 el título (Display/M),
 * a 8 el subtítulo (Body/M, `content/secondary`) y a 16 el control del paso ([content]); todo con scroll. Abajo, anclado
 * encima del teclado y de la barra del sistema, [bottom] («Continuar» de 768–812 en el Figma, o el enlace del paso), con
 * los Toast de la app 30 por encima, como en Iniciar sesión. No hay indicador de pasos: el progreso se ve en la tarjeta.
 *
 * @param showQuestion `false` = sin sobretítulo, título ni subtítulo: el control va a 16 de la tarjeta (el buscador de
 *   país con algo escrito, LOG-06.7).
 * @param bottom `null` = nada anclado abajo (género, que avanza solo; el buscador con el teclado).
 */
@Composable
internal fun ProfileSetupStepLayout(
    card: @Composable () -> Unit,
    overline: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    bottom: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    showQuestion: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    HbSystemBars()
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        HbHeader(title = stringResource(R.string.auth_profile_title), type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.xs, bottom = HbSpacing.md),
        ) {
            card()
            Spacer(Modifier.height(HbSpacing.md))
            if (showQuestion) {
                HbText(overline, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentBrand)
                Spacer(Modifier.height(HbSpacing.xs))
                HbText(title, HbTheme.type.displayM, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(HbSpacing.xs))
                HbText(subtitle, HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary)
                Spacer(Modifier.height(HbSpacing.md))
            }
            content()
        }
        if (bottom != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .hbToastAnchor()
                    .padding(top = AUTH_TOAST_EXTRA_GAP)
                    .padding(horizontal = HbSpacing.screenHorizontal)
                    .padding(bottom = HbSpacing.md),
                content = bottom,
            )
        }
    }
}

/**
 * El campo del nombre (LOG-06.2–06.4): grande y sin caja, Display/L en mayúsculas por estilo (el valor no cambia, B11),
 * cursor `content/brand` y subrayado de 2 a 8 del texto: `border/brand`, o `border/error` con el texto en `content/error`
 * cuando el nombre es el problema (06.3 y formato). El placeholder «tu_usuario» en `content/disabled` va detrás del cursor,
 * como en 06.2. Teclado sin sugerencias; «Hecho» = «Continuar».
 */
@Composable
private fun UsernameField(
    state: ProfileSetupUiState,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val type = HbTheme.type
    val label = stringResource(R.string.auth_profile_username_title)
    val errorText = usernameStatusText(state).takeIf { state.nameError }
    // Como el `BasicTextField` de `String`, pero con el cursor al final del nombre que ya había (al volver al paso o
    // tras recrear la pantalla); el texto siempre es el del estado (el ViewModel filtra lo que no vale).
    var field by remember { mutableStateOf(TextFieldValue(state.username, TextRange(state.username.length))) }
    BasicTextField(
        value = field.copy(text = state.username),
        onValueChange = {
            // Un carácter rechazado no mueve el cursor: se queda la selección de antes.
            if (it.text != state.username && usernameInput(it.text) == state.username) return@BasicTextField
            field = it
            if (it.text != state.username) onValueChange(it.text)
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag(ProfileSetupTags.USERNAME)
            .semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            },
        textStyle = type.displayL.style.copy(color = if (state.nameError) colors.contentError else colors.contentPrimary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                if (state.canContinue) onDone() else defaultKeyboardAction(ImeAction.Done)
            },
        ),
        singleLine = true,
        visualTransformation = UppercaseTransformation,
        cursorBrush = SolidColor(colors.contentBrand),
        decorationBox = { innerTextField ->
            Column {
                Box(contentAlignment = Alignment.CenterStart) {
                    if (state.username.isEmpty()) {
                        HbText(
                            stringResource(R.string.auth_profile_username_placeholder),
                            type.displayL,
                            modifier = Modifier.padding(start = PLACEHOLDER_INSET),
                            color = colors.contentDisabled,
                            maxLines = 1,
                        )
                    }
                    Box(Modifier.fieldLineBox(type.displayL.style.lineHeight)) { innerTextField() }
                }
                Spacer(Modifier.height(HbSpacing.xs))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HbBorder.thick)
                        .background(if (state.nameError) colors.borderError else colors.borderBrand),
                )
            }
        },
    )
}

/**
 * La línea bajo el campo: la ayuda (`content/tertiary`) o, con icono de 16 a 4 del texto (Body/S SemiBold), «Nombre
 * disponible» (`check_circle`, `content/success`) o el error (`error`, `content/error`): ya existe, formato no válido (el
 * copy del contrato de `USERNAME_INVALID`) o no se pudo comprobar. Se anuncia sola (región viva).
 */
@Composable
private fun UsernameStatusLine(state: ProfileSetupUiState, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    val text = usernameStatusText(state)
    // Un solo nodo que no cambia (región viva) con el texto de cada estado dentro.
    Box(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        when (state.status) {
            UsernameStatus.Editing, UsernameStatus.Checking ->
                HbText(text, HbTheme.type.bodyS, color = colors.contentTertiary)
            UsernameStatus.Available -> StatusWithIcon(HbIcons.CheckCircle, text, colors.contentSuccess)
            UsernameStatus.Taken, UsernameStatus.Invalid, UsernameStatus.Failed ->
                StatusWithIcon(HbIcons.Error, text, colors.contentError)
        }
    }
}

@Composable
private fun usernameStatusText(state: ProfileSetupUiState): String = when (state.status) {
    UsernameStatus.Editing, UsernameStatus.Checking -> stringResource(R.string.auth_profile_username_hint)
    UsernameStatus.Available -> stringResource(R.string.auth_profile_username_available)
    UsernameStatus.Taken -> stringResource(R.string.auth_profile_username_taken)
    UsernameStatus.Invalid -> stringResource(R.string.err_username_invalid)
    UsernameStatus.Failed -> state.failureMessage ?: stringResource(R.string.auth_profile_username_check_failed)
}

@Composable
private fun StatusWithIcon(@DrawableRes icon: Int, text: String, color: Color) {
    val style = HbTheme.type.bodySSemiBold
    // El icono va centrado en la primera línea (con la letra grande o dos líneas no se queda arriba).
    val firstLine = with(LocalDensity.current) { style.style.lineHeight.toDp() }
    Row {
        Box(Modifier.height(firstLine), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(STATUS_ICON), tint = color)
        }
        Spacer(Modifier.width(HbSpacing.xs2))
        HbText(text, style, color = color)
    }
}

/**
 * El texto del campo en la caja de su línea ([lineHeight], 40), como [HbText] y el Figma: un `BasicTextField` mide siempre
 * la altura natural de la fuente (Saira, 1,574 em: 56,7 a 36 sp, con el cursor de ese alto) aunque el estilo pida 40. Se
 * informa la línea, se sube la mitad del sobrante (la línea base queda donde el Figma) y se recorta a la caja: el cursor
 * mide la línea (el Figma lo dibuja de 38). Solo admite `[A-Za-z0-9._]` en mayúsculas: ningún carácter sale de la línea.
 */
private fun Modifier.fieldLineBox(lineHeight: TextUnit): Modifier = clipToBounds().layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val box = lineHeight.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, box) { placeable.place(0, -(placeable.height - box) / 2) }
}

/** Mayúsculas por estilo sin tocar el valor (solo `[A-Za-z0-9._]`: misma longitud). */
private object UppercaseTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(AnnotatedString(text.text.uppercase(Locale.ROOT)), OffsetMapping.Identity)
}

/** 06.2: el placeholder empieza detrás del cursor (2) con 4 de aire (medido: el cursor en 16–18 y el texto en 23). */
private val PLACEHOLDER_INSET = HbBorder.thick + HbSpacing.xs2
private val STATUS_ICON = 16.dp

/** `testTag` (pruebas y `emu.py --id` en las builds con `DEV_HOOKS`). */
internal object ProfileSetupTags {
    const val USERNAME = "profile_setup_username"
    const val CONTINUE = "profile_setup_continue"
    const val WELCOME_CONTINUE = "profile_setup_welcome_continue"
    const val SKIP_PHOTO = "profile_setup_skip_photo"
    const val COUNTRY_SEARCH = "profile_setup_country_search"
    const val COUNTRY_WHEEL = "profile_setup_country_wheel"
    const val BIRTH_DATE = "profile_setup_birth_date"
    const val MEASURE_WHEEL = "profile_setup_measure_wheel"

    fun gender(gender: Gender) = "profile_setup_gender_${gender.apiName}"

    fun unit(label: String) = "profile_setup_unit_${label.lowercase(Locale.ROOT)}"
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfileSetupScreenPreview() {
    HbTheme {
        ProfileSetupScreen(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available), onAction = {})
    }
}
