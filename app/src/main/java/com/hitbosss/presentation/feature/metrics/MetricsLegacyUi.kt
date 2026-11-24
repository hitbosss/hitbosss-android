package com.hitbosss.presentation.feature.metrics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.presentation.designsystem.components.HitPopup
import com.hitbosss.presentation.designsystem.theme.Gray100
import com.hitbosss.presentation.designsystem.theme.Gray200
import com.hitbosss.presentation.designsystem.theme.Gray300
import com.hitbosss.presentation.designsystem.theme.Gray400
import com.hitbosss.presentation.designsystem.theme.Gray500
import com.hitbosss.presentation.designsystem.theme.Gray800
import com.hitbosss.presentation.designsystem.theme.HitbosssType
import com.hitbosss.presentation.designsystem.theme.Error500
import com.hitbosss.presentation.designsystem.theme.Primary500
import com.hitbosss.presentation.designsystem.theme.Secondary800
import com.hitbosss.presentation.designsystem.theme.Success500
import androidx.compose.ui.graphics.Color
import com.hitbosss.domain.model.GoalHistoryEntry
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Piezas de la 3.x que sigue usando Fuerza (StrengthMetricsScreen) hasta que F7.6/F7.7 la rehagan (A4): la tarjeta de
// objetivo con su historial, la hoja de un valor y el formato de cifras viejo. Físico ya no las usa (F7.2).

/**
 * Objetivo (M3). Barra de color por métrica, progreso derivado, y "Historial de objetivos" desplegable
 * (con check de cumplido y borrado por pulsación larga). Reutilizado en Fuerza con history vacío.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GoalCard(
    title: String,
    goal: MetricGoal?,
    unit: String,
    onAdd: () -> Unit,
    history: List<GoalHistoryEntry> = emptyList(),
    barColor: Color = Primary500,
    showHistory: Boolean = false,
    onExpand: () -> Unit = {},
    onDelete: (Long) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<GoalHistoryEntry?>(null) }

    MetricsCard {
        // Cabecera común
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = HitbosssType.titleGroup, color = Gray800, modifier = Modifier.weight(1f))
            Icon(
                Icons.Filled.Add,
                stringResource(R.string.metrics_goal_add_title),
                tint = Gray500,
                modifier = Modifier.size(20.dp).clickable(onClick = onAdd)
            )
        }

        Spacer(Modifier.height(12.dp))

        // CONTENEDOR COMÚN CON BORDE Y ESTILO
        // Esto garantiza que la caja sea idéntica en ambos casos
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, Gray400, RoundedCornerShape(8.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (goal == null) {
                // --- CASO SIN OBJETIVO ---
                Text(
                    stringResource(R.string.metrics_goal_empty),
                    style = HitbosssType.bodyDefaultEmphasis,
                    color = Gray800,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.metrics_goal_empty_subtitle),
                    style = HitbosssType.bodySmallRegular,
                    color = Gray500,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp)) // Espacio interno ajustado

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.metrics_progress),
                        style = HitbosssType.bodySmallRegular,
                        color = Gray500,
                        modifier = Modifier.weight(1f)
                    )
                    Text("-%", style = HitbosssType.bodySmallEmphasis, color = Gray800)
                }

                Spacer(Modifier.height(6.dp))

                // Barra gris vacía (mismo alto y forma que la base del otro caso)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Gray300)
                )

            } else {
                // --- CASO CON OBJETIVO ---
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                    Text(formatNum(goal.currentValue), style = HitbosssType.titleSection, color = Gray800)
                    Text(
                        " /${formatNum(goal.targetValue)} $unit",
                        style = HitbosssType.bodyDefaultRegular,
                        color = Gray500,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                val progress = goal.progress.toFloat().coerceIn(0f, 1f)

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.metrics_progress),
                        style = HitbosssType.bodySmallRegular,
                        color = Gray500,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${(progress * 100).toInt()}%", style = HitbosssType.bodySmallEmphasis, color = Gray800)
                }

                Spacer(Modifier.height(6.dp))

                val reached = progress >= 1f
                // Barra de progreso con fondo gris y relleno de color
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Gray300)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (reached) Success500 else barColor)
                    )
                }

                val remaining = kotlin.math.abs(goal.targetValue - goal.currentValue)

                if (reached) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = Success500, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.metrics_goal_reached),
                            style = HitbosssType.bodySmallEmphasis,
                            color = Success500,
                        )
                    }
                } else if (remaining > 0.01 && goal.currentValue > 0) {
                    Spacer(Modifier.height(8.dp))
                    val remainingRes = if (goal.targetValue > goal.currentValue)
                        R.string.metrics_goal_remaining_up
                    else R.string.metrics_goal_remaining_down

                    Text(
                        stringResource(remainingRes, "${formatNum(remaining)} $unit"),
                        style = HitbosssType.bodySmallRegular,
                        color = Success500,
                    )
                }
            }
        }

        // Historial de objetivos (fuera de la caja con borde, como elemento separado)
        if (showHistory) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Gray300))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded; if (expanded) onExpand() }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.metrics_goal_history),
                    style = HitbosssType.bodyDefaultEmphasis,
                    color = Gray800,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    null,
                    tint = Gray500,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (expanded) {
                if (history.isEmpty()) {
                    Text(
                        stringResource(R.string.metrics_goal_history_empty),
                        style = HitbosssType.bodySmallRegular,
                        color = Gray500,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else {
                    history.forEach { entry ->
                        GoalHistoryRow(entry, unit, onDelete = { pendingDelete = entry })
                    }
                }
            }
        }
    }

    pendingDelete?.let { entry ->
        HitPopup(
            title = stringResource(R.string.metrics_goal_delete_title),
            message = stringResource(R.string.metrics_goal_delete_msg),
            confirmText = stringResource(R.string.common_delete),
            cancelText = stringResource(R.string.common_cancel),
            onConfirm = { entry.id?.let(onDelete); pendingDelete = null },
            onCancel = { pendingDelete = null },
            onDismissRequest = { pendingDelete = null },
        )
    }
}

/** Fila del historial: check de cumplido + "Objetivo: X kg" + fecha. Menú ⋮ → Eliminar (con confirmación). */
@Composable
private fun GoalHistoryRow(entry: GoalHistoryEntry, unit: String, onDelete: () -> Unit) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es")) }
    val date = java.time.Instant.ofEpochSecond(entry.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt)
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GoalCheck(entry.reached)
        Spacer(Modifier.width(10.dp))
        Text(
            "${stringResource(R.string.metrics_goal)}: ${formatNum(entry.targetValue)} $unit",
            style = HitbosssType.bodyDefaultRegular, color = Gray800, modifier = Modifier.weight(1f),
        )
        Text(date, style = HitbosssType.bodySmallRegular, color = Gray500)
        Spacer(Modifier.width(4.dp))
        Box {
            Icon(
                Icons.Filled.MoreVert, stringResource(R.string.common_options), tint = Gray500,
                modifier = Modifier.size(20.dp).clickable { menuOpen = true },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.common_delete), color = Error500) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

/** Círculo de estado del objetivo: verde con check si cumplido, vacío si no / activo. */
@Composable
private fun GoalCheck(reached: Boolean?) {
    if (reached == true) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Success500), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, null, tint = Gray100, modifier = Modifier.size(13.dp))
        }
    } else {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Gray300))
    }
}


/** Sheet genérico de un solo valor numérico (registro, objetivo, entrenamiento). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleValueSheet(
    title: String,
    hint: String,
    unit: String,
    buttonText: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    description: String? = null,
) {
    var value by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Gray100) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(title, style = HitbosssType.titleBody, color = Gray800)
            if (description != null) {
                Spacer(Modifier.height(6.dp))
                Text(description, style = HitbosssType.bodySmallRegular, color = Gray500)
            }
            Spacer(Modifier.height(16.dp))
            NumberField(value, { value = it }, hint, unit)
            Spacer(Modifier.height(20.dp))
            SheetButton(buttonText, enabled = value.toDoubleOrNull()?.let { it > 0 } == true && !isSaving) {
                onSave(value.toDouble())
            }
        }
    }
}



@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, unit: String, max: Double? = null) {
    Column {
        Text(label, style = HitbosssType.bodySmallEmphasis, color = Gray800, modifier = Modifier.padding(bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(8.dp)).background(Gray200)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = { new ->
                    val norm = new.replace(',', '.')
                    val parsed = norm.toDoubleOrNull()
                    // ponytail: rechaza en el input valores absurdos (500 cm / 500 kg); no puedes ni teclearlos
                    if (new.isEmpty() || (parsed != null && (max == null || parsed <= max))) onChange(norm)
                },
                singleLine = true,
                textStyle = HitbosssType.bodyLargeEmphasis.copy(color = Gray800),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            Text(unit, style = HitbosssType.bodyDefaultRegular, color = Gray500)
        }
    }
}

@Composable
private fun SheetButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Secondary800 else Gray300)
            .clickable(enabled = enabled, onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = HitbosssType.bodyLargeEmphasis, color = if (enabled) Gray100 else Gray500)
    }
}

// ============================ FOTOS DE PROGRESO ============================


/** Formato compacto: sin decimales si es entero, un decimal si no. */
fun formatNum(v: Double): String =
    if (v % 1.0 == 0.0) "${v.toInt()}" else String.format(Locale.US, "%.1f", v)
