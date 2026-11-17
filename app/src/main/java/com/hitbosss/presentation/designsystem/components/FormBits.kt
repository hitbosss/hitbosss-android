package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.theme.Gray500
import com.hitbosss.presentation.designsystem.theme.HitbosssType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Piezas de formulario (editar perfil) y formato de fechas. */

@Composable
fun FieldLabel(text: String) =
    Text(text, style = HitbosssType.bodyDefaultEmphasis, color = Gray500, modifier = Modifier.padding(bottom = 8.dp))

@Composable
fun Counter(count: Int, max: Int) = Text(
    "$count/$max", style = HitbosssType.bodySmallRegular, color = Gray500,
    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
)

/** Fecha desde epoch en SEGUNDOS (lo que da la API, donde <=0 significa "sin fecha" → `blank`). */
fun formatEpochDate(epochSec: Long, pattern: String = "dd/MM/yyyy", blank: String = ""): String =
    if (epochSec <= 0) blank
    else SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochSec * 1000))

/** Fecha desde MILISEGUNDOS (los DatePicker de Material). Sin guarda: una fecha de nacimiento
 *  anterior a 1970 es negativa y hay que pintarla igual. */
fun formatMillisDate(millis: Long, pattern: String = "dd/MM/yyyy"): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
