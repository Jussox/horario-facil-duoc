package cl.horariofacil.duoc

import android.net.Uri
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HorarioFacilApp(state: HorarioViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = state.scope
    var fileName by state::fileName
    var sections by state::sections
    var selectedCourseKeys by state::selectedCourseKeys
    var schedules by state::schedules
    var selectedSchedule by state::selectedSchedule
    var editingSection by state::editingSection
    var careerFilter by state::careerFilter
    var campusFilter by state::campusFilter
    var semesterFilter by state::semesterFilter
    var jornadaFilter by state::jornadaFilter
    var yearFilter by state::yearFilter
    var periodFilter by state::periodFilter
    var status by state::status
    var loading by state::loading
    var previewSchedule by remember { mutableStateOf<Schedule?>(null) }
    // Cada lista depende de los filtros anteriores; el plan se conserva como dato de cada ramo.
    val careerOptions = listOf("Todas") + sections.map { it.career }.filter { it.isNotBlank() }.distinct().sorted()
    val byCareer = sections.filter { careerFilter == "Todas" || it.career == careerFilter }
    val campusOptions = listOf("Todas") + byCareer.map { it.campus }.filter { it.isNotBlank() }.distinct().sorted()
    val byCampus = byCareer.filter { campusFilter == "Todas" || it.campus == campusFilter }
    val jornadaOptions = listOf("Todas") + byCampus.map { it.jornada }.filter { it.isNotBlank() }.distinct().sorted()
    val byJornada = byCampus.filter { jornadaFilter == "Todas" || it.jornada == jornadaFilter }
    val yearOptions = listOf("Todos") + byJornada.map { it.year }.filter { it.isNotBlank() }.distinct().sorted()
    val byYear = byJornada.filter { yearFilter == "Todos" || it.year == yearFilter }
    val periodOptions = listOf("Todos") + byYear.map { it.period }.filter { it.isNotBlank() }.distinct().sorted()
    val byPeriod = byYear.filter { periodFilter == "Todos" || it.period == periodFilter }
    val semesterOptions = listOf("Todos") + byPeriod.map { it.semester }.filter { it.isNotBlank() }.distinct().sorted() +
        if (byPeriod.any { it.semester.isBlank() }) listOf("Sin nivel") else emptyList()
    val filteredSections = byPeriod.filter {
        semesterFilter == "Todos" || (semesterFilter == "Sin nivel" && it.semester.isBlank()) || it.semester == semesterFilter
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            loading = true
            fileName = queryFileName(context, uri) ?: "Excel seleccionado"
            schedules = emptyList()
            selectedSchedule = null
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) { ExcelScheduleReader.read(context, uri) }
                    sections = result.sections
                    selectedCourseKeys = emptySet()
                    careerFilter = "Todas"
                    campusFilter = "Todas"
                    semesterFilter = "Todos"
                    jornadaFilter = "Todas"
                    yearFilter = "Todos"
                    periodFilter = "Todos"
                    status = "Se detectaron ${result.sections.size} secciones de ${result.sections.map { it.code }.distinct().size} asignaturas."
                } catch (e: Exception) {
                    sections = emptyList()
                    selectedCourseKeys = emptySet()
                    status = e.message ?: "No se pudo leer el Excel."
                } finally { loading = false }
            }
        }
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF174A78), secondary = androidx.compose.ui.graphics.Color(0xFF55A9D8))) {
        Scaffold(topBar = { TopAppBar(title = { Text("Horario Fácil · Duoc UC") }) }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Text("Arma tu horario sin cruces", style = MaterialTheme.typography.headlineSmall)
                    Text("Carga el Excel que te entrega Duoc, elige tus ramos y genera alternativas.")
                }
                item {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1. Archivo de oferta académica", style = MaterialTheme.typography.titleLarge)
                            Button(onClick = { picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel", "*/*")) }, modifier = Modifier.fillMaxWidth(), enabled = !loading) {
                                Text(if (loading) "Leyendo Excel…" else "Seleccionar archivo Excel")
                            }
                            fileName?.let { Text("Seleccionado: $it") }
                            if (fileName != null) OutlinedButton(onClick = {
                                fileName = null; sections = emptyList(); selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null; careerFilter = "Todas"; campusFilter = "Todas"; semesterFilter = "Todos"; jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"
                                status = "Archivo quitado. Puedes cargar otro Excel."
                            }, modifier = Modifier.fillMaxWidth()) { Text("Quitar Excel y sus datos") }
                        }
                    }
                }
                if (sections.isNotEmpty()) {
                    item { Text("2. Filtra tu oferta académica", style = MaterialTheme.typography.titleLarge) }
                    if (careerOptions.size > 1) item { FilterDropdown("Carrera", careerFilter, careerOptions) { careerFilter = it; campusFilter = "Todas"; jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"; semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                    if (campusOptions.size > 1) item { FilterDropdown("Sede", campusFilter, campusOptions) { campusFilter = it; jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"; semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                    if (jornadaOptions.size > 1) item { FilterDropdown("Jornada", jornadaFilter, jornadaOptions) { jornadaFilter = it; yearFilter = "Todos"; periodFilter = "Todos"; semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                    if (yearOptions.size > 1) item { FilterDropdown("Año", yearFilter, yearOptions) { yearFilter = it; periodFilter = "Todos"; semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                    if (periodOptions.size > 1) item { FilterDropdown("Período", periodFilter, periodOptions) { periodFilter = it; semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                    if (semesterOptions.size > 1) item { FilterDropdown("Nivel / semestre", semesterFilter, semesterOptions) { semesterFilter = it; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null } }
                        item { Text("3. Selecciona las asignaturas (${filteredSections.distinctBy { it.courseKey }.size} disponibles)", style = MaterialTheme.typography.titleLarge) }
                        items(filteredSections.distinctBy { it.courseKey }) { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Checkbox(checked = item.courseKey in selectedCourseKeys, onCheckedChange = { checked ->
                                    selectedCourseKeys = if (checked) selectedCourseKeys + item.courseKey else selectedCourseKeys - item.courseKey
                                    schedules = emptyList()
                                    selectedSchedule = null
                                })
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                                    Text("Sigla: ${item.code} · Plan: ${item.plan.ifBlank { "No informado" }}", style = MaterialTheme.typography.bodySmall)
                                    if (item.semester.isNotBlank()) Text("Nivel: ${item.semester}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item {
                            Button(onClick = {
                                val missingFilter = when {
                                    careerOptions.size > 1 && careerFilter == "Todas" -> "Selecciona tu carrera antes de generar horarios."
                                    campusOptions.size > 1 && campusFilter == "Todas" -> "Selecciona una sede antes de generar horarios."
                                    semesterOptions.size > 1 && semesterFilter == "Todos" -> "Selecciona el nivel o semestre que cursarás."
                                    jornadaOptions.size > 1 && jornadaFilter == "Todas" -> "Selecciona tu jornada (diurna o vespertina)."
                                    yearOptions.size > 1 && yearFilter == "Todos" -> "Selecciona el año de la oferta."
                                    periodOptions.size > 1 && periodFilter == "Todos" -> "Selecciona el período de la oferta."
                                    else -> null
                                }
                                if (missingFilter != null) {
                                    status = missingFilter
                                    schedules = emptyList()
                                    selectedSchedule = null
                                } else {
                                    val chosen = filteredSections.filter { it.courseKey in selectedCourseKeys }
                                    schedules = generateSchedules(chosen, 100)
                                    selectedSchedule = schedules.firstOrNull()
                                    status = if (schedules.isEmpty()) "No encontramos una combinación sin cruces. Revisa los ramos seleccionados y las secciones disponibles."
                                        else "Encontramos ${schedules.size} alternativas sin cruces."
                                }
                            }, enabled = selectedCourseKeys.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Generar horarios posibles") }
                        }
                }
                if (schedules.isNotEmpty()) {
                    item { Text("3. Tus alternativas", style = MaterialTheme.typography.titleLarge) }
                    items(schedules) { schedule ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (schedule.firstClass == 0 && schedule.lastClass == 0) "Horario completamente en línea" else "${schedule.daysWithClasses} días de clases · ${formatTime(schedule.firstClass)}–${formatTime(schedule.lastClass)}", style = MaterialTheme.typography.titleMedium)
                                schedule.sections.forEach { section ->
                                    Text("${section.name} (${section.code}) · Sección ${section.section}")
                                    section.meetings.forEach { m ->
                                        Text("   ${dayName(m.day)}" + if (m.day == 8) " · Asignatura en línea" else " · ${formatTime(m.start)}–${formatTime(m.end)}" + if (m.room.isNotBlank()) " · Sala ${m.room}" else "", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text("Sin cruces", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                OutlinedButton(onClick = { previewSchedule = schedule }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Vista previa del horario")
                                }
                                Button(onClick = { selectedSchedule = schedule }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selectedSchedule == schedule) "Horario seleccionado" else "Elegir este horario")
                                }
                            }
                        }
                    }
                }

                if (selectedSchedule != null) {
                    item { Text("4. Ajustar secciones", style = MaterialTheme.typography.titleLarge) }
                    items(selectedSchedule!!.sections) { section ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(section.name, style = MaterialTheme.typography.titleMedium)
                                Text("Sección ${section.section}")
                                OutlinedButton(onClick = { editingSection = section }) { Text("Cambiar sección") }
                            }
                        }
                    }
                }
                if (editingSection != null && selectedSchedule != null) {
                    item {
                    val target = editingSection!!
                    AlertDialog(
                        onDismissRequest = { editingSection = null },
                        title = { Text("Cambiar sección") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sections.filter { it.courseKey == target.courseKey }.forEach { option ->
                                    TextButton(onClick = {
                                        val others = selectedSchedule!!.sections.filterNot { it.courseKey == target.courseKey }
                                        val conflict = others.any { other ->
                                            other.meetings.any { a -> option.meetings.any { b -> meetingsConflict(a, b) } }
                                        }
                                        if (conflict) {
                                            status = "Esa sección tiene un cruce con otra asignatura."
                                        } else {
                                            selectedSchedule = Schedule(others + option)
                                            status = "Sección actualizada sin cruces."
                                        }
                                        editingSection = null
                                    }) {
                                        Text("Sección ${option.section} · " + option.meetings.joinToString { if (it.day == 8) "En línea" else "${dayName(it.day)} ${formatTime(it.start)}" })
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { editingSection = null }) { Text("Cerrar") } }
                    )
                    }
                }

                if (selectedSchedule != null) {
                    item { Text("5. Vista semanal", style = MaterialTheme.typography.titleLarge) }
                    item {
                        Button(onClick = {
                            val chosen = selectedSchedule!!
                            val body = buildString {
                                appendLine("Mi horario · Horario Fácil Duoc UC")
                                appendLine()
                                chosen.sections.sortedBy { it.name }.forEach { section ->
                                    appendLine("${section.name} (${section.code}) · Sección ${section.section}")
                                    section.meetings.sortedWith(compareBy<Meeting> { it.day }.thenBy { it.start }).forEach { meeting ->
                                        appendLine("  ${dayName(meeting.day)}" + if (meeting.day == 8) " · En línea" else " ${formatTime(meeting.start)}–${formatTime(meeting.end)}" +
                                            if (meeting.room.isNotBlank()) " · Sala ${meeting.room}" else "")
                                    }
                                    appendLine()
                                }
                                appendLine("Generado con Horario Fácil · Duoc UC")
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Mi horario Duoc UC")
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir horario"))
                        }, modifier = Modifier.fillMaxWidth()) { Text("Compartir horario") }
                    }
                    items((1..8).toList()) { day ->
                        val meetings = selectedSchedule!!.sections.flatMap { section ->
                            section.meetings.filter { it.day == day }.map { section to it }
                        }.sortedBy { it.second.start }
                        if (meetings.isNotEmpty()) {
                            Card {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(dayName(day), style = MaterialTheme.typography.titleMedium)
                                    meetings.forEach { (section, meeting) ->
                                        HorizontalDivider()
                                        Text(if (meeting.day == 8) "En línea / asincrónica" else "${formatTime(meeting.start)}–${formatTime(meeting.end)}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                                        Text(section.name, style = MaterialTheme.typography.bodyLarge)
                                        Text("Sección ${section.section}" +
                                            if (meeting.room.isNotBlank()) " · Sala ${meeting.room}" else "",
                                            style = MaterialTheme.typography.bodySmall)
                                        if (meeting.teacher.isNotBlank()) Text(meeting.teacher, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Text(status, style = MaterialTheme.typography.bodyMedium) }
                item { Text("Los Excel se procesan en el dispositivo. Al quitar el archivo se descartan los datos cargados; no se crea un historial.", style = MaterialTheme.typography.bodySmall) }
            }
        }
        previewSchedule?.let { schedule ->
            SchedulePreviewDialog(schedule = schedule, onDismiss = { previewSchedule = null })
        }
    }
}
