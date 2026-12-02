package com.hitbosss.presentation.designsystem.icons

import androidx.annotation.DrawableRes
import com.hitbosss.R

/**
 * Iconos de la 4.0 (foundations.md §4): Material Symbols Sharp como vector drawables de 24 dp generados con
 * `.claude/tools/symbols.py` (A14), más el aplauso propio. Se pintan con `painterResource(HbIcons.Search)` y se tiñen
 * siempre con un token `content/…` (`HbTheme.colors.contentPrimary`…).
 *
 * El nombre es el del símbolo; `Fill` = relleno (FILL 1), sin sufijo = contorno o icono sin relleno. Cada uno es el
 * glifo que dibuja el Figma: los de contorno marcados `o48` usan el dibujo del tamaño óptico 48 (trazo fino), como
 * el Figma; el resto, el de 24. `account_circle` y `calendar_today` van rellenos porque así los dibuja el Figma.
 */
object HbIcons {
    @DrawableRes val Search = R.drawable.ic_ms_search_o48
    @DrawableRes val Add = R.drawable.ic_ms_add_o48
    @DrawableRes val ChevronForward = R.drawable.ic_ms_chevron_forward_o48
    @DrawableRes val ChevronBackward = R.drawable.ic_ms_chevron_backward_o48
    @DrawableRes val ArrowBack = R.drawable.ic_ms_arrow_back_o48
    @DrawableRes val ArrowForward = R.drawable.ic_ms_arrow_forward_o48
    @DrawableRes val ArrowDownward = R.drawable.ic_ms_arrow_downward
    @DrawableRes val ArrowUpward = R.drawable.ic_ms_arrow_upward

    /** El gesto de los tutoriales («Tutorial · Gesto»): mano y flechas con el dibujo de 24 (trazo grueso, como el Figma). */
    @DrawableRes val PanToolAlt = R.drawable.ic_ms_pan_tool_alt
    @DrawableRes val ArrowBack24 = R.drawable.ic_ms_arrow_back
    @DrawableRes val ArrowForward24 = R.drawable.ic_ms_arrow_forward

    @DrawableRes val KeyboardArrowDown = R.drawable.ic_ms_keyboard_arrow_down_o48
    @DrawableRes val KeyboardArrowUp = R.drawable.ic_ms_keyboard_arrow_up_o48
    @DrawableRes val NotificationsFill = R.drawable.ic_ms_notifications_fill
    @DrawableRes val Close = R.drawable.ic_ms_close_o48
    @DrawableRes val Check = R.drawable.ic_ms_check_o48

    /** «Nombre disponible» de la ficha (LOG-06.4): el Figma lo dibuja con el tamaño óptico 24 (trazo de 1,33 a 16 dp). */
    @DrawableRes val CheckCircle = R.drawable.ic_ms_check_circle

    /** Contorno: el Figma solo dibuja [PersonFill] (P9); se deja para estados no seleccionados. */
    @DrawableRes val Person = R.drawable.ic_ms_person
    @DrawableRes val PersonFill = R.drawable.ic_ms_person_fill
    @DrawableRes val Error = R.drawable.ic_ms_error_o48
    @DrawableRes val ScheduleFill = R.drawable.ic_ms_schedule_fill
    @DrawableRes val MoreVert = R.drawable.ic_ms_more_vert_o48
    @DrawableRes val MoreHoriz = R.drawable.ic_ms_more_horiz_o48
    @DrawableRes val SwapVert = R.drawable.ic_ms_swap_vert_o48
    @DrawableRes val Star = R.drawable.ic_ms_star_o48
    @DrawableRes val StarFill = R.drawable.ic_ms_star_fill
    @DrawableRes val Stars = R.drawable.ic_ms_stars_o48
    @DrawableRes val SettingsFill = R.drawable.ic_ms_settings_fill
    @DrawableRes val ShareFill = R.drawable.ic_ms_share_fill
    @DrawableRes val Favorite = R.drawable.ic_ms_favorite_o48

    /** Aplauso (icono propio, contorno): el mismo dibujo en rojo cuando el usuario ha aplaudido (P11). */
    @DrawableRes val Clap = R.drawable.ic_hb_clap
    @DrawableRes val EditFill = R.drawable.ic_ms_edit_fill
    @DrawableRes val DeleteFill = R.drawable.ic_ms_delete_fill

    /** «Archivar» y «Mostrar en el perfil» del menú de un Hit propio (Perfil · Flujo 11, rellenos como en el Figma). */
    @DrawableRes val ArchiveFill = R.drawable.ic_ms_archive_fill
    @DrawableRes val UnarchiveFill = R.drawable.ic_ms_unarchive_fill
    @DrawableRes val Menu = R.drawable.ic_ms_menu_o48
    @DrawableRes val VideocamFill = R.drawable.ic_ms_videocam_fill
    @DrawableRes val Cameraswitch = R.drawable.ic_ms_cameraswitch
    @DrawableRes val PlayArrow = R.drawable.ic_ms_play_arrow_o48
    @DrawableRes val PlayArrowFill = R.drawable.ic_ms_play_arrow_fill

    /** «Peso» de Ver Hit: disco con lupa (icono propio del Figma, relleno). */
    @DrawableRes val WeightCheck = R.drawable.ic_hb_weight_check
    @DrawableRes val Upload = R.drawable.ic_ms_upload

    /** Contorno: el Figma solo dibuja [GroupsFill] (P9). */
    @DrawableRes val Groups = R.drawable.ic_ms_groups
    @DrawableRes val GroupsFill = R.drawable.ic_ms_groups_fill
    @DrawableRes val ImageFill = R.drawable.ic_ms_image_fill
    @DrawableRes val PhotoFill = R.drawable.ic_ms_photo_fill
    @DrawableRes val SendFill = R.drawable.ic_ms_send_fill
    @DrawableRes val LocationOnFill = R.drawable.ic_ms_location_on_fill
    @DrawableRes val List = R.drawable.ic_ms_list_o48

    /** Botón de filtrar de la pestaña Hits del Perfil (PRF-01.3). */
    @DrawableRes val FilterList = R.drawable.ic_ms_filter_list_o48
    @DrawableRes val AccountCircleFill = R.drawable.ic_ms_account_circle_fill
    @DrawableRes val CheckIndeterminateSmall = R.drawable.ic_ms_check_indeterminate_small_o48
    @DrawableRes val Remove = R.drawable.ic_ms_remove_o48
    @DrawableRes val MicFill = R.drawable.ic_ms_mic_fill
    @DrawableRes val RadioButtonChecked = R.drawable.ic_ms_radio_button_checked_o48
    @DrawableRes val CheckBox = R.drawable.ic_ms_check_box_o48
    @DrawableRes val CheckBoxOutlineBlank = R.drawable.ic_ms_check_box_outline_blank_o48
    @DrawableRes val Wifi = R.drawable.ic_ms_wifi_o48
    @DrawableRes val WifiOff = R.drawable.ic_ms_wifi_off_o48
    @DrawableRes val VideocamOffFill = R.drawable.ic_ms_videocam_off_fill
    @DrawableRes val MailFill = R.drawable.ic_ms_mail_fill

    /** Contorno: el Figma solo dibuja [TrophyFill] (P9). */
    @DrawableRes val Trophy = R.drawable.ic_ms_trophy
    @DrawableRes val TrophyFill = R.drawable.ic_ms_trophy_fill
    @DrawableRes val History = R.drawable.ic_ms_history
    @DrawableRes val TrendingUp = R.drawable.ic_ms_trending_up_o48
    @DrawableRes val TrendingDown = R.drawable.ic_ms_trending_down_o48
    @DrawableRes val InfoFill = R.drawable.ic_ms_info_fill
    @DrawableRes val Logout = R.drawable.ic_ms_logout
    @DrawableRes val Language = R.drawable.ic_ms_language_o48

    /** Fila «Apariencia» de Ajustes (F15.25): sin dibujo en el Figma. */
    @DrawableRes val ContrastFill = R.drawable.ic_ms_contrast_fill
    @DrawableRes val LockFill = R.drawable.ic_ms_lock_fill
    @DrawableRes val Gavel = R.drawable.ic_ms_gavel
    @DrawableRes val CalculateFill = R.drawable.ic_ms_calculate_fill
    @DrawableRes val ForumFill = R.drawable.ic_ms_forum_fill
    @DrawableRes val HelpFill = R.drawable.ic_ms_help_fill
    @DrawableRes val PersonAddFill = R.drawable.ic_ms_person_add_fill
    @DrawableRes val WarningFill = R.drawable.ic_ms_warning_fill
    @DrawableRes val LightbulbFill = R.drawable.ic_ms_lightbulb_fill
    @DrawableRes val VisibilityFill = R.drawable.ic_ms_visibility_fill

    /** El ojo de los campos de contraseña (`HbTextField(password = true)`); sin dibujo en el Figma (ds-forms P16). */
    @DrawableRes val Visibility = R.drawable.ic_ms_visibility_o48
    @DrawableRes val VisibilityOff = R.drawable.ic_ms_visibility_off_o48
    @DrawableRes val CakeFill = R.drawable.ic_ms_cake_fill
    @DrawableRes val MilitaryTechFill = R.drawable.ic_ms_military_tech_fill
    @DrawableRes val Verified = R.drawable.ic_ms_verified_o48
    @DrawableRes val FlagFill = R.drawable.ic_ms_flag_fill
    @DrawableRes val ChatBubbleFill = R.drawable.ic_ms_chat_bubble_fill
    @DrawableRes val WeightFill = R.drawable.ic_ms_weight_fill
    @DrawableRes val CalendarTodayFill = R.drawable.ic_ms_calendar_today_fill
    @DrawableRes val FitnessCenter = R.drawable.ic_ms_fitness_center

    /** Contorno: el Figma solo dibuja [LeaderboardFill] (P9). */
    @DrawableRes val Leaderboard = R.drawable.ic_ms_leaderboard
    @DrawableRes val LeaderboardFill = R.drawable.ic_ms_leaderboard_fill
    @DrawableRes val Monitoring = R.drawable.ic_ms_monitoring

    /** Contorno: el Figma solo dibuja [GroupFill] (P9). */
    @DrawableRes val Group = R.drawable.ic_ms_group
    @DrawableRes val GroupFill = R.drawable.ic_ms_group_fill
    @DrawableRes val Wc = R.drawable.ic_ms_wc
    @DrawableRes val MenuBookFill = R.drawable.ic_ms_menu_book_fill
}
