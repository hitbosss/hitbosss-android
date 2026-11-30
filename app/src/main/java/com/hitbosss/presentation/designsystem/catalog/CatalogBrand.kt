// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Brand e iconos (foundations.md §4–§5): logo, piezas de marca y todos los `HbIcons`. */
@Composable
internal fun CatalogBrand() {
    CatalogComponent("Logo") {
        HbLogoVariant.entries.forEach { variant ->
            CatalogVariant(variant.name) { HbLogo(variant, contentDescription = "HitBosss") }
        }
    }

    CatalogComponent("Piezas de marca") {
        CatalogVariant("Isotipo · Icono de app · Icono de app circular · Levantamiento") {
            CatalogRow {
                listOf(HbBrand.Isotipo, HbBrand.AppIcon, HbBrand.AppIconCircle).forEach { BrandPiece(it) }
                CatalogSurface(HbTheme.colors.bgBrand) { BrandPiece(HbBrand.Lift) }
            }
        }
        CatalogVariant("Icono de notificación (silueta blanca)") {
            CatalogSurface(DarkHbColors.bgCanvas) { BrandPiece(HbBrand.NotificationIcon) }
        }
    }

    CatalogComponent("HbIcons") {
        CatalogVariant("Los ${catalogIcons.size} iconos (Material Symbols Sharp y propios), en content/primary") {
            CatalogRow(spacing = HbSpacing.xs) {
                catalogIcons.forEach { (name, icon) ->
                    Column(Modifier.width(ICON_CELL), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(icon), contentDescription = null, tint = HbTheme.colors.contentPrimary)
                        HbText(
                            name,
                            HbTheme.type.labelS,
                            color = HbTheme.colors.contentSecondary,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Pieza de marca a su tamaño natural de 24 ampliada a 40 para verla (no se tiñe). */
@Composable
private fun BrandPiece(@DrawableRes drawable: Int) {
    Image(painterResource(drawable), contentDescription = null, modifier = Modifier.size(BRAND_PIECE))
}

private val BRAND_PIECE = 40.dp

/** Celda de icono + nombre: cinco por fila en 390. */
private val ICON_CELL = 64.dp

/** Todos los accesos de `HbIcons` (mismo orden que el objeto; sale de `HbIcons.kt`). */
private val catalogIcons: List<Pair<String, Int>> = listOf(
    "Search" to HbIcons.Search, "Add" to HbIcons.Add, "ChevronForward" to HbIcons.ChevronForward,
    "ChevronBackward" to HbIcons.ChevronBackward, "ArrowBack" to HbIcons.ArrowBack,
    "ArrowForward" to HbIcons.ArrowForward, "ArrowDownward" to HbIcons.ArrowDownward,
    "ArrowUpward" to HbIcons.ArrowUpward, "KeyboardArrowDown" to HbIcons.KeyboardArrowDown,
    "KeyboardArrowUp" to HbIcons.KeyboardArrowUp, "NotificationsFill" to HbIcons.NotificationsFill,
    "Close" to HbIcons.Close, "Check" to HbIcons.Check, "CheckCircle" to HbIcons.CheckCircle,
    "Person" to HbIcons.Person,
    "PersonFill" to HbIcons.PersonFill, "Error" to HbIcons.Error, "ScheduleFill" to HbIcons.ScheduleFill,
    "MoreVert" to HbIcons.MoreVert, "MoreHoriz" to HbIcons.MoreHoriz, "SwapVert" to HbIcons.SwapVert,
    "Star" to HbIcons.Star, "StarFill" to HbIcons.StarFill, "Stars" to HbIcons.Stars,
    "SettingsFill" to HbIcons.SettingsFill, "ShareFill" to HbIcons.ShareFill, "Favorite" to HbIcons.Favorite,
    "Clap" to HbIcons.Clap, "EditFill" to HbIcons.EditFill, "DeleteFill" to HbIcons.DeleteFill,
    "ArchiveFill" to HbIcons.ArchiveFill, "UnarchiveFill" to HbIcons.UnarchiveFill,
    "Menu" to HbIcons.Menu, "VideocamFill" to HbIcons.VideocamFill, "Cameraswitch" to HbIcons.Cameraswitch,
    "PlayArrow" to HbIcons.PlayArrow, "PlayArrowFill" to HbIcons.PlayArrowFill,
    "WeightCheck" to HbIcons.WeightCheck, "Upload" to HbIcons.Upload, "Groups" to HbIcons.Groups,
    "GroupsFill" to HbIcons.GroupsFill, "ImageFill" to HbIcons.ImageFill, "PhotoFill" to HbIcons.PhotoFill,
    "SendFill" to HbIcons.SendFill, "LocationOnFill" to HbIcons.LocationOnFill, "List" to HbIcons.List, "FilterList" to HbIcons.FilterList,
    "AccountCircleFill" to HbIcons.AccountCircleFill, "CheckIndeterminateSmall" to HbIcons.CheckIndeterminateSmall,
    "Remove" to HbIcons.Remove, "MicFill" to HbIcons.MicFill, "RadioButtonChecked" to HbIcons.RadioButtonChecked,
    "CheckBox" to HbIcons.CheckBox, "CheckBoxOutlineBlank" to HbIcons.CheckBoxOutlineBlank, "Wifi" to HbIcons.Wifi,
    "WifiOff" to HbIcons.WifiOff, "VideocamOffFill" to HbIcons.VideocamOffFill, "MailFill" to HbIcons.MailFill,
    "Trophy" to HbIcons.Trophy, "TrophyFill" to HbIcons.TrophyFill, "History" to HbIcons.History,
    "TrendingUp" to HbIcons.TrendingUp, "TrendingDown" to HbIcons.TrendingDown, "InfoFill" to HbIcons.InfoFill,
    "Logout" to HbIcons.Logout, "Language" to HbIcons.Language, "ContrastFill" to HbIcons.ContrastFill,
    "LockFill" to HbIcons.LockFill,
    "Gavel" to HbIcons.Gavel, "CalculateFill" to HbIcons.CalculateFill, "ForumFill" to HbIcons.ForumFill,
    "HelpFill" to HbIcons.HelpFill, "PersonAddFill" to HbIcons.PersonAddFill, "WarningFill" to HbIcons.WarningFill,
    "LightbulbFill" to HbIcons.LightbulbFill, "VisibilityFill" to HbIcons.VisibilityFill,
    "Visibility" to HbIcons.Visibility, "VisibilityOff" to HbIcons.VisibilityOff,
    "CakeFill" to HbIcons.CakeFill, "MilitaryTechFill" to HbIcons.MilitaryTechFill, "Verified" to HbIcons.Verified,
    "FlagFill" to HbIcons.FlagFill, "ChatBubbleFill" to HbIcons.ChatBubbleFill, "WeightFill" to HbIcons.WeightFill,
    "CalendarTodayFill" to HbIcons.CalendarTodayFill, "FitnessCenter" to HbIcons.FitnessCenter,
    "Leaderboard" to HbIcons.Leaderboard, "LeaderboardFill" to HbIcons.LeaderboardFill,
    "Monitoring" to HbIcons.Monitoring, "Group" to HbIcons.Group, "GroupFill" to HbIcons.GroupFill,
    "Wc" to HbIcons.Wc, "MenuBookFill" to HbIcons.MenuBookFill,
)
