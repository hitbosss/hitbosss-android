package com.hitbosss.presentation.feature.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.media.PngImage
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.tutorial.TutorialTarget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Conecta [ProfileCardViewModel] con la hoja del cromo ([ProfileCardSheet]) de [card] (tu ficha, PRF-03): dibuja el cromo
 * a 1080 × 1920 cuando el ViewModel lo pide ([ProfileCardOffscreen]); en Android 8–9 pide el permiso de escribir en la
 * galería antes de guardar; manda el cromo a Instagram o WhatsApp si están (si no, a la hoja del sistema, B26); y abre la
 * hoja del sistema con el enlace («Más») o lo copia con háptica de éxito.
 *
 * Los avisos de la hoja («Cromo guardado en la galería», «No se pudo guardar. Reinténtalo», «Enlace copiado») salen en un
 * Toast **dentro** de la hoja, abajo (B31): el del shell quedaría tapado por ella. «Enlace copiado» solo hasta Android 12
 * (en 13+ avisa el sistema, Q20). Con el permiso denegado, el aviso de error lleva «Ajustes» (Q19).
 */
@Composable
fun ProfileCardHost(viewModel: ProfileCardViewModel, card: HbProfileCardContent?, scrim: Boolean = true) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val capture = rememberProfileCardCapture()
    val sheetToasts = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val savedMessage = stringResource(R.string.profile_card_saved_toast)
    val saveError = stringResource(R.string.profile_card_save_error)
    val settingsLabel = stringResource(R.string.profile_action_settings)
    val shareError = stringResource(R.string.common_something_wrong)
    val copiedMessage = stringResource(R.string.profile_share_copied)
    val ownText = stringResource(R.string.profile_card_share_text)
    val chooserTitle = stringResource(R.string.profile_share_chooser_title)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(if (granted) ProfileCardAction.Save else ProfileCardAction.SavePermissionDenied)
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfileCardEvent.Render -> scope.launch {
                    val image = capture.capture()?.toPngImage()
                    viewModel.onAction(ProfileCardAction.Rendered(event.export, image))
                }
                ProfileCardEvent.Saved -> {
                    view.performSuccessHaptic()
                    scope.launch { sheetToasts.showHbToast(HbToastType.Success, savedMessage) }
                }
                is ProfileCardEvent.SaveFailed -> scope.launch {
                    val result = sheetToasts.showHbToast(
                        HbToastType.Error,
                        saveError,
                        actionLabel = if (event.permissionDenied) settingsLabel else null,
                    )
                    if (result == SnackbarResult.ActionPerformed) context.openAppSettings()
                }
                is ProfileCardEvent.ShareImage -> context.shareCardImage(event, event.link?.let { ownText.format(it) })
                ProfileCardEvent.ShareFailed -> scope.launch { sheetToasts.showHbToast(HbToastType.Error, shareError) }
                is ProfileCardEvent.ShareLink -> {
                    val title = chooserTitle.format(event.username)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = MIME_TEXT
                        putExtra(Intent.EXTRA_TEXT, ownText.format(event.url))
                        putExtra(Intent.EXTRA_TITLE, title)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, title)) }
                }
                is ProfileCardEvent.CopyLink -> {
                    clipboard.setText(AnnotatedString(event.url))
                    view.performSuccessHaptic()
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { sheetToasts.showHbToast(HbToastType.Success, copiedMessage) }
                    }
                }
            }
        }
    }
    if (!state.isOpen || card == null) return
    ProfileCardOffscreen(card, capture)
    ProfileCardSheet(
        state = state,
        card = card,
        toasts = sheetToasts,
        scrim = scrim,
        onAction = { action ->
            if (action == ProfileCardAction.Save && state.save == CardSaveState.Idle && context.needsGalleryPermission()) {
                permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                viewModel.onAction(action)
            }
        },
    )
}

/**
 * Hoja Compartir perfil (PRF-03.1–03.8), pasiva: Sheet Header «Compartir perfil» + «Cerrar», la vista previa del cromo
 * ([HbProfileCard], 198 × 352, bajo el Sheet Header), 16 debajo cuatro acciones a partes iguales (círculo `bg/muted` de 56 con
 * el icono y la etiqueta Label/S debajo): Stories, WhatsApp, Más y Guardar, y 26 debajo «Copiar enlace» (Secondary, con
 * el icono de compartir). «Guardar» lleva el Spinner mientras guarda (PRF-03.2, sin reaccionar a toques) y queda
 * «Guardado» en verde (`bg/success-subtle`, `content/success`) hasta cerrar la hoja (PRF-03.3); «Copiar enlace» pasa a
 * «Enlace copiado» con el check (PRF-03.5). [toasts] son los avisos de la hoja, abajo y por encima de su contenido.
 * Sin [scrim], la hoja no oscurece lo de detrás (TUT-02.4 pone su velo encima).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileCardSheet(
    state: ProfileCardUiState,
    card: HbProfileCardContent,
    toasts: SnackbarHostState,
    onAction: (ProfileCardAction) -> Unit,
    scrim: Boolean = true,
) {
    HbModalSheet(
        onDismissRequest = { onAction(ProfileCardAction.Close) },
        title = stringResource(R.string.profile_action_share),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scrim = scrim,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = HbSpacing.xl2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HbProfileCard(
                    card,
                    Modifier
                        .width(CARD_PREVIEW_WIDTH)
                        .hbCoachMarkTarget(TutorialTarget.ProfileCard)
                        .testTag("profile_card_preview"),
                )
                Spacer(Modifier.height(HbSpacing.md))
                Row(Modifier.fillMaxWidth()) {
                    CardAction(
                        icon = HbIcons.ImageFill,
                        label = stringResource(R.string.profile_card_stories),
                        onClick = { onAction(ProfileCardAction.ShareTo(CardShareApp.Stories)) },
                        modifier = Modifier.weight(1f).testTag("profile_card_stories"),
                    )
                    CardAction(
                        icon = HbIcons.ChatBubbleFill,
                        label = stringResource(R.string.profile_card_whatsapp),
                        onClick = { onAction(ProfileCardAction.ShareTo(CardShareApp.WhatsApp)) },
                        modifier = Modifier.weight(1f).testTag("profile_card_whatsapp"),
                    )
                    CardAction(
                        icon = HbIcons.MoreHoriz,
                        label = stringResource(R.string.profile_card_more),
                        onClick = { onAction(ProfileCardAction.More) },
                        modifier = Modifier.weight(1f).testTag("profile_card_more"),
                    )
                    val saved = state.save == CardSaveState.Saved
                    CardAction(
                        icon = if (saved) HbIcons.CheckCircle else HbIcons.ArrowDownward,
                        label = stringResource(if (saved) R.string.profile_card_saved else R.string.profile_card_save),
                        onClick = { onAction(ProfileCardAction.Save) },
                        modifier = Modifier.weight(1f).testTag("profile_card_save"),
                        loading = state.save == CardSaveState.Saving,
                        done = saved,
                    )
                }
                Spacer(Modifier.height(BUTTON_TOP_GAP))
                HbButton(
                    text = stringResource(if (state.linkCopied) R.string.profile_share_copied else R.string.profile_share_copy),
                    onClick = { onAction(ProfileCardAction.CopyLink) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HbSpacing.screenHorizontal)
                        .testTag("profile_card_copy"),
                    type = HbButtonType.Secondary,
                    leadingIcon = painterResource(if (state.linkCopied) HbIcons.CheckCircle else HbIcons.ShareFill),
                )
            }
            HbToastHost(toasts, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/**
 * Una salida de la hoja: círculo de 56 con el icono de 24 y la etiqueta 8 debajo. [loading] = Spinner y sin toques
 * (PRF-03.2); [done] = verde de éxito y sin toques (PRF-03.3).
 */
@Composable
private fun CardAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    done: Boolean = false,
) {
    val colors = HbTheme.colors
    val enabled = !loading && !done
    val source = remember { MutableInteractionSource() }
    Column(
        modifier
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) disabled()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(ACTION_DIAMETER)
                .clip(CircleShape)
                .background(if (done) colors.bgSuccessSubtle else colors.bgMuted)
                .indication(source, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                HbSpinner()
            } else {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = if (done) colors.contentSuccess else colors.contentPrimary,
                    modifier = Modifier.size(ACTION_ICON),
                )
            }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(
            label,
            HbTheme.type.labelSSemiBold,
            color = if (done) colors.contentSuccess else colors.contentSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Dibuja el cromo a 1080 × 1920 fuera de la pantalla (no ocupa sitio ni se ve: se graba en una capa) para sacar el PNG.
 * Va en la ventana de la app, no en la hoja: así se dibuja aunque la hoja se esté abriendo o cerrando.
 */
@Composable
fun ProfileCardOffscreen(card: HbProfileCardContent, capture: ProfileCardCapture) {
    LaunchedEffect(card.photoUrl) { capture.photoReady = card.photoUrl == null }
    Box(
        Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(PROFILE_CARD_WIDTH_PX, PROFILE_CARD_HEIGHT_PX))
                layout(0, 0) { placeable.place(0, 0) }
            }
            .drawWithContent { capture.layer.record { this@drawWithContent.drawContent() } }
            .clearAndSetSemantics {},
    ) {
        HbProfileCard(card, Modifier.fillMaxSize(), export = true, onPhotoSettled = { capture.photoReady = true })
    }
}

/** La capa donde se graba el cromo de [ProfileCardOffscreen] y su foto ya cargada. */
@Stable
class ProfileCardCapture internal constructor(internal val layer: GraphicsLayer) {
    internal var photoReady by mutableStateOf(false)

    /**
     * El cromo a 1080 × 1920: espera a la foto (como mucho [PHOTO_WAIT_MS]; si no llega, sale sin ella) y a un fotograma
     * dibujado. `null` si no se pudo grabar.
     */
    suspend fun capture(): ImageBitmap? {
        withTimeoutOrNull(PHOTO_WAIT_MS) { snapshotFlow { photoReady }.first { it } }
        withFrameNanos { }
        withFrameNanos { }
        return runCatching { layer.toImageBitmap() }.getOrNull()
            ?.takeIf { it.width == PROFILE_CARD_WIDTH_PX && it.height == PROFILE_CARD_HEIGHT_PX }
    }
}

@Composable
fun rememberProfileCardCapture(): ProfileCardCapture {
    val layer = rememberGraphicsLayer()
    return remember(layer) { ProfileCardCapture(layer) }
}

/** PNG del cromo; una imagen en memoria de vídeo se copia antes a software (no se puede comprimir tal cual). */
private fun ImageBitmap.toPngImage(): PngImage {
    val source = asAndroidBitmap()
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        source
    }
    return PngImage { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out)) { "PNG" } }
}

/** El cromo a Instagram (Stories) o WhatsApp si están instaladas; si no, a la hoja del sistema (B26). */
private fun Context.shareCardImage(event: ProfileCardEvent.ShareImage, text: String?) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = MIME_PNG
        putExtra(Intent.EXTRA_STREAM, event.uri)
        text?.let { putExtra(Intent.EXTRA_TEXT, it) }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val app = when (event.app) {
        CardShareApp.Stories -> INSTAGRAM_PACKAGE
        CardShareApp.WhatsApp -> WHATSAPP_PACKAGE
    }
    try {
        startActivity(Intent(intent).setPackage(app))
    } catch (_: ActivityNotFoundException) {
        runCatching { startActivity(Intent.createChooser(intent, null)) }
    }
}

/** Android 8–9 sin el permiso de escribir en la galería (en 10+ MediaStore no lo pide). */
private fun Context.needsGalleryPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED

/** Ajustes del sistema de la app, para conceder el permiso denegado (PRF-03.4). */
private fun Context.openAppSettings() {
    runCatching {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}

private fun android.view.View.performSuccessHaptic() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK,
    )
}

/** Medidas del marco PRF-03.1: el cromo justo bajo el Sheet Header del DS, etiquetas → botón 26, 32 al final. */
private val CARD_PREVIEW_WIDTH = 198.dp
private val BUTTON_TOP_GAP = 26.dp
private val ACTION_DIAMETER = 56.dp
private val ACTION_ICON = 24.dp

/** El PNG del cromo (C8). */
internal const val PROFILE_CARD_WIDTH_PX = 1080
internal const val PROFILE_CARD_HEIGHT_PX = 1920
private const val PNG_QUALITY = 100
private const val PHOTO_WAIT_MS = 3_000L
private const val MIME_PNG = "image/png"
private const val MIME_TEXT = "text/plain"
private const val INSTAGRAM_PACKAGE = "com.instagram.android"
private const val WHATSAPP_PACKAGE = "com.whatsapp"
