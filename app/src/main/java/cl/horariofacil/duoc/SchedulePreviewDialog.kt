package cl.horariofacil.duoc

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clipToBounds
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp

private val courseColors = listOf(
    Color(0xFFDCEBFA), Color(0xFFFFE5D6), Color(0xFFE2F2E4),
    Color(0xFFF2E4FA), Color(0xFFFFF0C9), Color(0xFFDDF2F1)
)

@Composable
fun SchedulePreviewDialog(schedule: Schedule, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf<Pair<CourseSection, Meeting>?>(null) }
    val weekdays = (1..6).toList()
    val meetings = schedule.sections.flatMap { section -> section.meetings.filter { it.day in 1..6 }.map { section to it } }
    val online = schedule.sections.flatMap { section -> section.meetings.filter { it.day == 8 }.map { section to it } }
    val start = ((meetings.minOfOrNull { it.second.start } ?: 8 * 60) / 30) * 30
    val end = (((meetings.maxOfOrNull { it.second.end } ?: (start + 60)) + 29) / 30) * 30
    val pixelsPerMinute = 1.15f
    val timelineHeight = ((end - start) * pixelsPerMinute).coerceAtLeast(120f).dp
    val timeColumnWidth = 58.dp
    val dayColumnWidth = 116.dp

    // Solo la grilla recibe gestos horizontales. El encabezado sigue su mismo valor.
    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.98f).fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Vista previa", style = MaterialTheme.typography.headlineSmall)
                        Text("${schedule.daysWithClasses} días de clases · Sin cruces", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onDismiss) { Text("Cerrar") }
                }
                Spacer(Modifier.height(12.dp))

                // Hora fija. El encabezado de días se desplaza visualmente con la grilla,
                // pero no tiene un segundo horizontalScroll que compita por los gestos.
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.width(timeColumnWidth).height(42.dp),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Text("Hora", style = MaterialTheme.typography.labelSmall)
                    }
                    Box(
                        Modifier.weight(1f).height(42.dp).clipToBounds()
                    ) {
                        Row(
                            Modifier.width(dayColumnWidth * weekdays.size)
                                .graphicsLayer {
                                    translationX = -horizontalScrollState.value.toFloat()
                                }
                        ) {
                            weekdays.forEach { day ->
                                Box(
                                    Modifier.width(dayColumnWidth).height(42.dp),
                                    contentAlignment = androidx.compose.ui.Alignment.Center
                                ) {
                                    Text(dayName(day), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Un único desplazamiento vertical mueve horas y bloques juntos.
                // La columna Hora queda fuera del desplazamiento horizontal.
                Row(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(verticalScrollState)
                ) {
                    Column(Modifier.width(timeColumnWidth).height(timelineHeight)) {
                        var hour = start
                        while (hour < end) {
                            Box(
                                Modifier.height((60 * pixelsPerMinute).dp).fillMaxWidth(),
                                contentAlignment = androidx.compose.ui.Alignment.TopCenter
                            ) {
                                Text(formatTime(hour), style = MaterialTheme.typography.labelSmall)
                            }
                            hour += 60
                        }
                    }

                    Row(
                        Modifier.weight(1f).height(timelineHeight).horizontalScroll(horizontalScrollState)
                    ) {
                        weekdays.forEach { day ->
                            val dayMeetings = meetings.filter { it.second.day == day }
                            Box(
                                Modifier.width(dayColumnWidth).height(timelineHeight)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f))
                            ) {
                                var line = 0
                                while (start + line * 60 < end) {
                                    HorizontalDivider(
                                        Modifier.offset(y = (line * 60 * pixelsPerMinute).dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                    line++
                                }
                                dayMeetings.forEach { (section, meeting) ->
                                    val colorIndex = schedule.sections.indexOfFirst { it.courseKey == section.courseKey }.coerceAtLeast(0) % courseColors.size
                                    val top = ((meeting.start - start) * pixelsPerMinute).coerceAtLeast(0f)
                                    val height = ((meeting.end - meeting.start) * pixelsPerMinute).coerceAtLeast(42f)
                                    Card(
                                        onClick = { selected = section to meeting },
                                        modifier = Modifier.offset(y = top.dp).padding(horizontal = 3.dp)
                                            .width(dayColumnWidth - 6.dp).height(height.dp),
                                        colors = CardDefaults.cardColors(containerColor = courseColors[colorIndex]),
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Column(
                                            Modifier.fillMaxSize().padding(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(section.name, style = MaterialTheme.typography.labelSmall, maxLines = 3)
                                            Text("${formatTime(meeting.start)}–${formatTime(meeting.end)}", style = MaterialTheme.typography.labelSmall)
                                            if (meeting.room.isNotBlank()) Text(meeting.room, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (online.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Asignaturas en línea", style = MaterialTheme.typography.titleSmall)
                    online.forEach { (section, meeting) ->
                        TextButton(onClick = { selected = section to meeting }) {
                            Text("${section.name} · Sección ${section.section}")
                        }
                    }
                }
                Text("Toca un bloque para ver sus detalles.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    selected?.let { (section, meeting) ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(section.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Sigla: ${section.code}")
                    Text("Sección: ${section.section}")
                    Text("Día: ${dayName(meeting.day)}")
                    if (meeting.day != 8) Text("Horario: ${formatTime(meeting.start)}–${formatTime(meeting.end)}")
                    if (meeting.room.isNotBlank()) Text("Sala: ${meeting.room}")
                    if (meeting.teacher.isNotBlank()) Text("Docente: ${meeting.teacher}")
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Cerrar") } }
        )
    }
}
