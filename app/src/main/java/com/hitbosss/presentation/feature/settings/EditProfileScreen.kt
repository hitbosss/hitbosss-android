package com.hitbosss.presentation.feature.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.Gender
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.auth.BirthDatePickerDialog
import com.hitbosss.presentation.feature.auth.UsernameStatus
import com.hitbosss.presentation.feature.auth.launchOrElse
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/**
 * Conecta Editar perfil con su ViewModel: la cámara (con su permiso: si se niega, «Necesitamos tu cámara», y al volver de
 * Ajustes con permiso se abre la cámara) y el selector de fotos del sistema, los Toast de error (el de guardar con
 * «Reintentar», Ajustes 01.8) y la salida.
 *
 * @param onBack salir sin guardar (sin cambios o «No guardar»).
 * @param onSaved guardado: vuelve al perfil.
 */
@Composable
fun EditProfileRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val saved by rememberUpdatedState(onSaved)
    val context = LocalContext.current
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val saveError = stringResource(R.string.err_save_profile)
    val retry = stringResource(R.string.ds_empty_retry)
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        viewModel.onAction(EditProfileAction.CameraResult(ok))
    }
    val noCamera = { viewModel.onAction(EditProfileAction.PhotoAppMissing(camera = true)) }
    val noGallery = { viewModel.onAction(EditProfileAction.PhotoAppMissing(camera = false)) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(
            if (granted) {
                EditProfileAction.CameraPermissionGranted
            } else {
                EditProfileAction.CameraDenied(canAskAgain = context.canAskCamera())
            },
        )
    }
    // Al volver al frente (de Ajustes del sistema) con el permiso dado: el ViewModel abre la cámara solo si
    // «Necesitamos tu cámara» sigue abierto.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && context.hasCamera()) {
                viewModel.onAction(EditProfileAction.ResumedWithCameraPermission)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onAction(EditProfileAction.PhotoPicked(uri.toString()))
    }
    val lifecycle = lifecycleOwner.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    EditProfileEvent.Leave -> back()
                    EditProfileEvent.Saved -> saved()
                    is EditProfileEvent.OpenCamera -> if (context.hasCamera()) {
                        takePicture.launchOrElse(event.target.toUri(), noCamera)
                    } else {
                        cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera)
                    }
                    EditProfileEvent.RequestCameraPermission ->
                        cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera)
                    EditProfileEvent.OpenAppSettings -> context.openAppSettings()
                    EditProfileEvent.OpenGallery ->
                        pickPhoto.launchOrElse(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly), noGallery)
                    is EditProfileEvent.ErrorToast -> {
                        val message = context.getString(event.message)
                        scope.launch { toasts.showHbToast(HbToastType.Error, message) }
                    }
                    EditProfileEvent.SaveFailed -> scope.launch {
                        if (toasts.showHbToast(HbToastType.Error, saveError, retry) == SnackbarResult.ActionPerformed) {
                            viewModel.onAction(EditProfileAction.Save)
                        }
                    }
                }
            }
        }
    }
    EditProfileScreen(state = state, onAction = viewModel::onAction)
}

private fun Context.hasCamera() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** El sistema aún puede preguntar por la cámara (si no, «Dar permiso» lleva a los ajustes de la app). */
private fun Context.canAskCamera(): Boolean =
    findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    runCatching {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * Editar perfil (settings.md SET-01.1), pasiva: Header Nav y, en un solo scroll sobre `bg/canvas`, la foto (Avatar de 56,
 * con anillo de marca si es nueva, y «Añadir foto» / «Cambiar foto» con el enlace «Eliminar foto», SET-N02), el nombre de usuario, las redes (contador «n de 4»,
 * un campo por red con la X que la quita, «Añadir red social» y la ayuda; con 4, en su lugar el aviso en línea del
 * máximo: Ajustes 04), género, fecha de nacimiento y país, el aviso de peso y altura y «Guardar
 * cambios» al final. Encima, según [EditProfileUiState]: las hojas «Foto principal» (SET-01.2), «Añadir red social»
 * (SET-01.4) y País, el selector de fecha, «¿Salir sin guardar?» (SET-01.5) y, a pantalla completa, «Necesitamos tu
 * cámara» (Ajustes 01.7). Atrás del sistema = la flecha.
 *
 * Sin dibujo: cargando (Spinner), error de carga (Error State del DS con «Reintentar») y guardando (el botón gira).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    state: EditProfileUiState,
    onAction: (EditProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    // Solo intercepta el atrás cuando hay algo que decidir; si no, el sistema sale (y conserva el atrás predictivo).
    BackHandler(enabled = state.interceptsBack) { onAction(EditProfileAction.Back) }
    Box(modifier.fillMaxSize()) {
        EditProfileContent(
            state,
            onAction,
            // Con el aviso de la cámara encima, el formulario no lo lee TalkBack.
            if (state.cameraPermission) Modifier.clearAndSetSemantics {} else Modifier,
        )
        if (state.cameraPermission) CameraPermission(onAction)
    }

    when (state.sheet) {
        EditProfileSheet.Photo -> PhotoSheet(onAction)
        EditProfileSheet.Social -> SocialSheet(state.addedPlatforms, onAction)
        EditProfileSheet.Country -> CountrySheet(state, onAction)
        null -> Unit
    }
    if (state.datePicker) {
        BirthDatePickerDialog(
            selected = state.form.birthDate,
            today = state.today,
            onSelect = { onAction(EditProfileAction.BirthDateSelected(it)) },
            onDismiss = { onAction(EditProfileAction.CloseDatePicker) },
        )
    }
    if (state.leaveDialog) {
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.settings_edit_leave_title),
            message = stringResource(R.string.settings_edit_leave_message),
            confirmText = stringResource(R.string.settings_edit_leave_confirm),
            onConfirm = { onAction(EditProfileAction.ConfirmLeave) },
            onDismissRequest = { onAction(EditProfileAction.DismissLeave) },
        )
    }
}

@Composable
private fun EditProfileContent(state: EditProfileUiState, onAction: (EditProfileAction) -> Unit, modifier: Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas),
    ) {
        HbHeader(
            title = stringResource(R.string.settings_edit_profile),
            type = HbHeaderType.Nav,
            onBack = { onAction(EditProfileAction.Back) },
        )
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HbSpinner(size = HbSpinnerSize.L)
            }
            state.original == null -> state.loadError?.let { error ->
                HbErrorState(error = error, onRetry = { onAction(EditProfileAction.RetryLoad) })
            }
            else -> EditProfileForm(state, onAction)
        }
    }
}

/**
 * «Necesitamos tu cámara» (Ajustes 01.7): encima de todo Editar perfil, en `bg/canvas`, el Empty State Permiso centrado
 * (como la de Grabar Hit, con su mensaje). Coge los toques para que no lleguen al formulario de debajo. Es un panel con
 * título: TalkBack anuncia «Necesitamos tu cámara» al aparecer.
 */
@Composable
private fun CameraPermission(onAction: (EditProfileAction) -> Unit) {
    val title = stringResource(R.string.upload_camera_permission_title)
    Box(
        Modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .pointerInput(Unit) {}
            .semantics { paneTitle = title }
            .verticalScroll(rememberScrollState())
            .testTag(EDIT_PROFILE_CAMERA_PERMISSION_TAG),
        contentAlignment = Alignment.Center,
    ) {
        HbEmptyState(
            type = HbEmptyStateType.Permission,
            title = title,
            message = stringResource(R.string.settings_edit_camera_message),
            primaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_grant)) {
                onAction(EditProfileAction.GrantCameraPermission)
            },
            secondaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_not_now)) {
                onAction(EditProfileAction.DismissCameraPermission)
            },
        )
    }
}

@Composable
private fun EditProfileForm(state: EditProfileUiState, onAction: (EditProfileAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(top = HbSpacing.xs, bottom = HbSpacing.xl2)
            .navigationBarsPadding()
            .testTag(EDIT_PROFILE_LIST_TAG),
    ) {
        SectionTitle(stringResource(R.string.settings_edit_photo_section))
        Spacer(Modifier.height(HbSpacing.sm))
        PhotoRow(state, onAction)

        SectionGap()
        SectionTitle(stringResource(R.string.settings_edit_profile_section))
        Spacer(Modifier.height(HbSpacing.md))
        UsernameField(state, onAction)

        SectionGap()
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.settings_edit_social_section), Modifier.weight(1f))
            HbText(
                stringResource(R.string.settings_edit_social_count, state.socialCount, MAX_SOCIALS),
                HbTheme.type.labelSSemiBold,
                color = HbTheme.colors.contentTertiary,
                modifier = Modifier.testTag(EDIT_PROFILE_SOCIAL_COUNT_TAG),
            )
        }
        SocialFields(state, onAction)
        if (state.canAddSocial) {
            // Sin redes, del título al botón 12 (Ajustes 04.1); tras el último campo, 16.
            val gap = if (state.socialCount == 0) HbSpacing.sm else HbSpacing.md
            Spacer(Modifier.height(gap - BUTTON_TOUCH_INSET))
            HbButton(
                text = stringResource(R.string.settings_edit_social_add),
                onClick = { onAction(EditProfileAction.OpenSocialSheet) },
                type = HbButtonType.Tertiary,
                size = HbButtonSize.M,
                leadingIcon = painterResource(HbIcons.Add),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(EDIT_PROFILE_ADD_SOCIAL_TAG),
            )
            Spacer(Modifier.height(HbSpacing.sm - BUTTON_TOUCH_INSET))
            HbText(
                stringResource(
                    if (state.socialCount == 0) R.string.settings_edit_social_help_empty else R.string.settings_edit_social_help,
                    MAX_SOCIALS,
                ),
                HbTheme.type.bodyS,
                color = HbTheme.colors.contentTertiary,
            )
        } else {
            // Con el tope (Ajustes 04.5) ni botón ni ayuda: el aviso en línea dice qué hacer.
            Spacer(Modifier.height(HbSpacing.sm))
            HbAlert(
                type = HbAlertType.Info,
                title = stringResource(R.string.settings_edit_social_limit_title, MAX_SOCIALS),
                message = stringResource(R.string.settings_edit_social_limit_message),
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag(EDIT_PROFILE_SOCIAL_LIMIT_TAG),
            )
        }

        SectionGap()
        SectionTitle(stringResource(R.string.settings_edit_personal_section))
        Spacer(Modifier.height(HbSpacing.md))
        FieldLabel(stringResource(R.string.settings_edit_gender))
        Spacer(Modifier.height(HbSpacing.xs))
        HbSegmentedControl(
            items = listOf(stringResource(R.string.common_male), stringResource(R.string.common_female)),
            // Sin género guardado (cuentas antiguas) se ve Hombre, como la 3.x; no se envía hasta que se toque.
            selectedIndex = if (state.form.gender == Gender.Female) 1 else 0,
            onSelect = { onAction(EditProfileAction.GenderSelected(if (it == 1) Gender.Female else Gender.Male)) },
            modifier = Modifier.testTag(EDIT_PROFILE_GENDER_TAG),
        )
        Spacer(Modifier.height(HbSpacing.md))
        val pattern = stringResource(R.string.settings_edit_birth_pattern)
        val birth = remember(state.form.birthDate, pattern) {
            state.form.birthDate?.format(DateTimeFormatter.ofPattern(pattern)).orEmpty()
        }
        PickerField(
            label = stringResource(R.string.settings_edit_birth),
            value = birth,
            trailing = null,
            onClick = { onAction(EditProfileAction.OpenDatePicker) },
            tag = EDIT_PROFILE_BIRTH_TAG,
        )
        Spacer(Modifier.height(HbSpacing.md))
        val locale = hbResourceLocale()
        PickerField(
            label = stringResource(R.string.settings_edit_country),
            value = remember(state.form.countryCode, locale) { CountryData.label(state.form.countryCode, locale) },
            trailing = HbIcons.KeyboardArrowDown,
            onClick = { onAction(EditProfileAction.OpenCountrySheet) },
            tag = EDIT_PROFILE_COUNTRY_TAG,
        )

        Spacer(Modifier.height(INFO_GAP))
        HbAlert(
            type = HbAlertType.Info,
            title = stringResource(R.string.settings_edit_info_title),
            message = stringResource(R.string.settings_edit_info_message),
        )
        Spacer(Modifier.height(INFO_GAP))
        HbButton(
            text = stringResource(R.string.settings_edit_save),
            onClick = { onAction(EditProfileAction.Save) },
            loading = state.saving,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(EDIT_PROFILE_SAVE_TAG),
        )
    }
}

/** Título de grupo (Label/S/SemiBold `content/tertiary`, sin caja: el Figma no pinta la ficha Section Header). */
@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    HbText(
        text,
        HbTheme.type.labelSSemiBold,
        color = HbTheme.colors.contentTertiary,
        modifier = modifier.semantics { heading() },
    )
}

/** Etiqueta de campo sin Text Field (la del género), como la del DS: Label/S SemiBold `content/secondary`. */
@Composable
private fun FieldLabel(text: String) {
    HbText(text, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary)
}

@Composable
private fun ColumnScope.SectionGap() = Spacer(Modifier.height(HbSpacing.xl2))

/**
 * «Perfil / Fila de foto» (Ajustes 01–02): Avatar de 56 (anillo de marca con una foto nueva sin guardar), «Tu foto» y su
 * nota, y a la derecha el botón de la hoja. Con foto, debajo de «Cambiar foto» y a 4, el enlace rojo «Eliminar foto»
 * (Link S en `content/error`, centrado bajo el botón); la fila mide entonces lo que los dos botones (60) y el avatar y el
 * texto bajan para quedar centrados con ellos, como en el Figma.
 */
@Composable
private fun PhotoRow(state: EditProfileUiState, onAction: (EditProfileAction) -> Unit) {
    val colors = HbTheme.colors
    val avatar = HbAvatarSize.L.diameter
    val actionsHeight = if (state.hasPhoto) HbButtonSize.S.height * 2 + HbSpacing.xs2 else avatar
    val avatarTop = ((actionsHeight - avatar) / 2).coerceAtLeast(HbSpacing.none)
    // Avatar y título alineados arriba (Figma); los botones, centrados en el alto de la fila.
    Row(verticalAlignment = Alignment.Top) {
        HbAvatar(
            username = state.form.username.ifBlank { state.original?.username.orEmpty() },
            photoUrl = state.shownPhoto,
            size = HbAvatarSize.L,
            ring = if (state.newPhoto != null) HbAvatarRing.Brand else HbAvatarRing.None,
            ringGapColor = colors.bgCanvas,
            modifier = Modifier.padding(top = avatarTop),
        )
        Spacer(Modifier.width(HbSpacing.md))
        Column(
            Modifier
                .weight(1f)
                .padding(top = avatarTop),
        ) {
            HbText(stringResource(R.string.settings_edit_photo_title), HbTheme.type.bodyMSemiBold)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(
                stringResource(R.string.settings_edit_photo_note),
                HbTheme.type.bodyS,
                color = colors.contentSecondary,
            )
        }
        Spacer(Modifier.width(HbSpacing.md))
        Box(Modifier.height(actionsHeight), contentAlignment = Alignment.Center) {
            // Los botones S reservan 48 de alto para el toque: el hueco visible entre los dos es 4.
            val touchInset = (LocalMinimumInteractiveComponentSize.current - HbButtonSize.S.height) / 2
            Column(
                Modifier.wrapContentHeight(unbounded = true),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2 - touchInset * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HbButton(
                    text = stringResource(if (state.hasPhoto) R.string.settings_edit_photo_change else R.string.settings_edit_photo_add),
                    onClick = { onAction(EditProfileAction.OpenPhotoSheet) },
                    type = HbButtonType.Tertiary,
                    size = HbButtonSize.S,
                    loading = state.preparingPhoto,
                    modifier = Modifier.testTag(EDIT_PROFILE_PHOTO_TAG),
                )
                if (state.hasPhoto) {
                    HbButton(
                        text = stringResource(R.string.settings_edit_photo_remove),
                        onClick = { onAction(EditProfileAction.RemovePhoto) },
                        type = HbButtonType.Link,
                        size = HbButtonSize.S,
                        contentColor = colors.contentError,
                        modifier = Modifier.testTag(EDIT_PROFILE_REMOVE_PHOTO_TAG),
                    )
                }
            }
        }
    }
}

/** Nombre de usuario: error de formato (copy de `USERNAME_INVALID`), cogido o sin comprobar en lugar de la ayuda. */
@Composable
private fun UsernameField(state: EditProfileUiState, onAction: (EditProfileAction) -> Unit) {
    val error = when (state.usernameStatus) {
        UsernameStatus.Invalid -> stringResource(R.string.err_username_invalid)
        UsernameStatus.Taken -> stringResource(R.string.auth_profile_username_taken)
        UsernameStatus.Failed -> state.usernameFailure ?: stringResource(R.string.auth_profile_username_check_failed)
        else -> null
    }
    HbTextField(
        value = state.form.username,
        onValueChange = { onAction(EditProfileAction.UsernameChanged(it)) },
        label = stringResource(R.string.settings_edit_username),
        helperText = stringResource(R.string.settings_edit_username_help),
        errorText = error,
        keyboardOptions = PLAIN_KEYBOARD,
        modifier = Modifier.testTag(EDIT_PROFILE_USERNAME_TAG),
    )
}

/** Un campo por red añadida (etiqueta con el nombre, «@» delante del usuario y la X que la quita). */
@Composable
private fun SocialFields(state: EditProfileUiState, onAction: (EditProfileAction) -> Unit) {
    val requesters = remember { SocialPlatform.entries.associateWith { FocusRequester() } }
    state.form.socials.forEachIndexed { index, social ->
        val name = stringResource(social.platform.label)
        // Del título «Redes sociales» a la primera etiqueta, 12 (medido); entre redes, 16.
        Spacer(Modifier.height(if (index == 0) HbSpacing.sm else HbSpacing.md))
        HbTextField(
            value = social.username,
            onValueChange = { onAction(EditProfileAction.SocialChanged(social.platform, it)) },
            label = name,
            placeholder = stringResource(R.string.settings_edit_social_placeholder, name),
            trailingIcon = painterResource(HbIcons.Close),
            trailingIconContentDescription = stringResource(R.string.settings_edit_social_remove, name),
            onTrailingIconClick = { onAction(EditProfileAction.RemoveSocial(social.platform)) },
            keyboardOptions = PLAIN_KEYBOARD,
            visualTransformation = AtPrefixTransformation,
            modifier = Modifier
                .focusRequester(requesters.getValue(social.platform))
                .testTag(socialFieldTag(social.platform)),
        )
    }
    val focus = state.focusSocial
    LaunchedEffect(focus) {
        if (focus != null) {
            runCatching { requesters.getValue(focus).requestFocus() }
            onAction(EditProfileAction.SocialFocused)
        }
    }
}

/** Campo de solo lectura que abre un selector (fecha, país): el Text Field del DS con toda su superficie tocable. */
@Composable
private fun PickerField(label: String, value: String, trailing: Int?, onClick: () -> Unit, tag: String) {
    Box {
        HbTextField(
            value = value,
            onValueChange = {},
            label = label,
            readOnly = true,
            trailingIcon = trailing?.let { painterResource(it) },
            modifier = Modifier.hbPickerFieldBehind(),
        )
        // Encima de todo el campo (etiqueta incluida): el toque abre el selector en vez de dar el foco al texto.
        Box(
            Modifier
                .matchParentSize()
                .hbPickerClick(label, value, onClick)
                .testTag(tag),
        )
    }
}

/** La «@» delante del usuario de una red (se guarda sin ella). Vacío, sin «@» (sale el placeholder). */
private object AtPrefixTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        return TransformedText(
            AnnotatedString("@") + text,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset + 1
                override fun transformedToOriginal(offset: Int) = (offset - 1).coerceIn(0, text.length)
            },
        )
    }
}

/** Nombre y redes: sin autocorrección ni mayúscula inicial. */
private val PLAIN_KEYBOARD = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Ascii,
    imeAction = ImeAction.Next,
)

/**
 * Lo que el botón M reserva por encima y por debajo para su zona táctil de 48 (alto visible 36): se descuenta de los
 * huecos medidos en el Figma, que van desde el borde visible.
 */
private val BUTTON_TOUCH_INSET = 6.dp

/** Del país al aviso y del aviso a «Guardar cambios» (medido: 36). */
private val INFO_GAP = HbSpacing.xl2 + HbSpacing.xs2

internal const val EDIT_PROFILE_LIST_TAG = "edit_profile_list"
internal const val EDIT_PROFILE_PHOTO_TAG = "edit_profile_photo"
internal const val EDIT_PROFILE_REMOVE_PHOTO_TAG = "edit_profile_remove_photo"
internal const val EDIT_PROFILE_USERNAME_TAG = "edit_profile_username"
internal const val EDIT_PROFILE_ADD_SOCIAL_TAG = "edit_profile_add_social"
internal const val EDIT_PROFILE_GENDER_TAG = "edit_profile_gender"
internal const val EDIT_PROFILE_BIRTH_TAG = "edit_profile_birth"
internal const val EDIT_PROFILE_COUNTRY_TAG = "edit_profile_country"
internal const val EDIT_PROFILE_SAVE_TAG = "edit_profile_save"
internal const val EDIT_PROFILE_SOCIAL_COUNT_TAG = "edit_profile_social_count"
internal const val EDIT_PROFILE_SOCIAL_LIMIT_TAG = "edit_profile_social_limit"
internal const val EDIT_PROFILE_CAMERA_PERMISSION_TAG = "edit_profile_camera_permission"
internal fun socialFieldTag(platform: SocialPlatform) = "edit_profile_social_${platform.apiName}"

@Preview(name = "Claro", widthDp = 390, heightDp = 1220)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 1220, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EditProfileScreenPreview() {
    HbTheme { EditProfileScreen(state = editProfilePreviewState(), onAction = {}) }
}

/** Los datos del Figma (marcos_vidal, Instagram y TikTok, Hombre, 14/03/1999, España). */
internal fun editProfilePreviewState(): EditProfileUiState {
    val form = EditProfileForm(
        username = "marcos_vidal",
        socials = listOf(
            SocialField(SocialPlatform.Instagram, "marcos_vidal"),
            SocialField(SocialPlatform.TikTok, "marcosvidal.lifts"),
        ),
        gender = Gender.Male,
        birthDate = java.time.LocalDate.of(1999, 3, 14),
        countryCode = "ES",
    )
    return EditProfileUiState(loading = false, original = form, form = form, today = java.time.LocalDate.of(2026, 11, 25))
}
