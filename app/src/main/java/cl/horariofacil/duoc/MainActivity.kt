package cl.horariofacil.duoc

import android.net.Uri
import android.content.Intent
import android.provider.OpenableColumns
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.activity.compose.setContent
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val state = ViewModelProvider(this)[HorarioViewModel::class.java]
        setContent { HorarioFacilApp(state) }
    }
}

data class HorarioUiState(
    val fileName: String? = null,
    val sections: List<CourseSection> = emptyList(),
    val selectedCodes: Set<String> = emptySet(),
    val schedules: List<Schedule> = emptyList(),
    val selectedSchedule: Schedule? = null,
    val editingSection: CourseSection? = null,
    val careerFilter: String = "Todas",
    val campusFilter: String = "Todas",
    val semesterFilter: String = "Todos",
    val planFilter: String = "Todos",
    val jornadaFilter: String = "Todas",
    val yearFilter: String = "Todos",
    val periodFilter: String = "Todos",
    val status: String = "Importa el Excel de oferta académica para comenzar.",
    val loading: Boolean = false
)

/** El ViewModel mantiene un único UiState inmutable y lo actualiza con copy(). */
class HorarioViewModel : ViewModel() {
    var uiState by mutableStateOf(HorarioUiState())
        private set

    var fileName: String? get() = uiState.fileName
        set(value) { uiState = uiState.copy(fileName = value) }
    var sections: List<CourseSection> get() = uiState.sections
        set(value) { uiState = uiState.copy(sections = value) }
    var selectedCodes: Set<String> get() = uiState.selectedCodes
        set(value) { uiState = uiState.copy(selectedCodes = value) }
    var schedules: List<Schedule> get() = uiState.schedules
        set(value) { uiState = uiState.copy(schedules = value) }
    var selectedSchedule: Schedule? get() = uiState.selectedSchedule
        set(value) { uiState = uiState.copy(selectedSchedule = value) }
    var editingSection: CourseSection? get() = uiState.editingSection
        set(value) { uiState = uiState.copy(editingSection = value) }
    var careerFilter: String get() = uiState.careerFilter
        set(value) { uiState = uiState.copy(careerFilter = value) }
    var campusFilter: String get() = uiState.campusFilter
        set(value) { uiState = uiState.copy(campusFilter = value) }
    var semesterFilter: String get() = uiState.semesterFilter
        set(value) { uiState = uiState.copy(semesterFilter = value) }
    var planFilter: String get() = uiState.planFilter
        set(value) { uiState = uiState.copy(planFilter = value) }
    var jornadaFilter: String get() = uiState.jornadaFilter
        set(value) { uiState = uiState.copy(jornadaFilter = value) }
    var yearFilter: String get() = uiState.yearFilter
        set(value) { uiState = uiState.copy(yearFilter = value) }
    var periodFilter: String get() = uiState.periodFilter
        set(value) { uiState = uiState.copy(periodFilter = value) }
    var status: String get() = uiState.status
        set(value) { uiState = uiState.copy(status = value) }
    var loading: Boolean get() = uiState.loading
        set(value) { uiState = uiState.copy(loading = value) }

    val scope = viewModelScope
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HorarioFacilApp(state: HorarioViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = state.scope
    var fileName by state::fileName
    var sections by state::sections
    var selectedCodes by state::selectedCodes
    var schedules by state::schedules
    var selectedSchedule by state::selectedSchedule
    var editingSection by state::editingSection
    var careerFilter by state::careerFilter
    var campusFilter by state::campusFilter
    var semesterFilter by state::semesterFilter
    var planFilter by state::planFilter
    var jornadaFilter by state::jornadaFilter
    var yearFilter by state::yearFilter
    var periodFilter by state::periodFilter
    var status by state::status
    var loading by state::loading
    val careerOptions = listOf("Todas") + sections.map { it.career }.filter { it.isNotBlank() }.distinct().sorted()
    val campusOptions = listOf("Todas") + sections.map { it.campus }.filter { it.isNotBlank() }.distinct().sorted()
    val semesterOptions = listOf("Todos") + sections.map { it.semester }.filter { it.isNotBlank() }.distinct().sorted() + if (sections.any { it.semester.isBlank() }) listOf("Sin nivel") else emptyList()
    val planOptions = listOf("Todos") + sections.map { it.plan }.filter { it.isNotBlank() }.distinct().sorted()
    val jornadaOptions = listOf("Todas") + sections.map { it.jornada }.filter { it.isNotBlank() }.distinct().sorted()
    val yearOptions = listOf("Todos") + sections.map { it.year }.filter { it.isNotBlank() }.distinct().sorted()
    val periodOptions = listOf("Todos") + sections.map { it.period }.filter { it.isNotBlank() }.distinct().sorted()
    val filteredSections = sections.filter {
        (careerFilter == "Todas" || it.career == careerFilter) &&
        (campusFilter == "Todas" || it.campus == campusFilter) &&
        (semesterFilter == "Todos" || (semesterFilter == "Sin nivel" && it.semester.isBlank()) || it.semester == semesterFilter) &&
        (planFilter == "Todos" || it.plan == planFilter) &&
        (jornadaFilter == "Todas" || it.jornada == jornadaFilter) &&
        (yearFilter == "Todos" || it.year == yearFilter) &&
        (periodFilter == "Todos" || it.period == periodFilter)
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
                    selectedCodes = result.sections.map { it.code }.toSet()
                    careerFilter = "Todas"
                    campusFilter = "Todas"
                    semesterFilter = "Todos"
                    planFilter = "Todos"
                    jornadaFilter = "Todas"
                    yearFilter = "Todos"
                    periodFilter = "Todos"
                    status = "Se detectaron ${result.sections.size} secciones de ${result.sections.map { it.code }.distinct().size} asignaturas."
                } catch (e: Exception) {
                    sections = emptyList()
                    selectedCodes = emptySet()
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
                                fileName = null; sections = emptyList(); selectedCodes = emptySet(); schedules = emptyList(); selectedSchedule = null; careerFilter = "Todas"; campusFilter = "Todas"; semesterFilter = "Todos"; planFilter = "Todos"; jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"
                                status = "Archivo quitado. Puedes cargar otro Excel."
                            }, modifier = Modifier.fillMaxWidth()) { Text("Quitar Excel y sus datos") }
                        }
                    }
                }
                if (sections.isNotEmpty()) {
                    item { Text("2. Filtra tu oferta académica", style = MaterialTheme.typography.titleLarge) }
                    if (careerOptions.size > 1) item { FilterDropdown("Carrera", careerFilter, careerOptions) { careerFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (campusOptions.size > 1) item { FilterDropdown("Sede", campusFilter, campusOptions) { campusFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (semesterOptions.size > 1) item { FilterDropdown("Nivel / semestre", semesterFilter, semesterOptions) { semesterFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (planOptions.size > 1) item { FilterDropdown("Plan de estudios", planFilter, planOptions) { planFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (jornadaOptions.size > 1) item { FilterDropdown("Jornada", jornadaFilter, jornadaOptions) { jornadaFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (yearOptions.size > 1) item { FilterDropdown("Año", yearFilter, yearOptions) { yearFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (periodOptions.size > 1) item { FilterDropdown("Período", periodFilter, periodOptions) { periodFilter = it; schedules = emptyList(); selectedSchedule = null } }
                    if (planOptions.size > 1 && planFilter == "Todos") {
                        item {
                            Text(
                                "Selecciona un plan de estudios para ver únicamente sus asignaturas. Si dejas «Todos», se mezclarán ramos de planes distintos.",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        item { Text("3. Selecciona las asignaturas (${filteredSections.map { it.code }.distinct().size} disponibles)", style = MaterialTheme.typography.titleLarge) }
                        items(filteredSections.map { it.code to it.name }.distinctBy { it.first }) { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Checkbox(checked = item.first in selectedCodes, onCheckedChange = { checked ->
                                    selectedCodes = if (checked) selectedCodes + item.first else selectedCodes - item.first
                                    schedules = emptyList()
                                    selectedSchedule = null
                                })
                                Column(Modifier.weight(1f)) {
                                    Text(item.second, style = MaterialTheme.typography.bodyLarge)
                                    Text(item.first, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        item {
                            Button(onClick = {
                                val missingFilter = when {
                                    careerOptions.size > 1 && careerFilter == "Todas" -> "Selecciona tu carrera antes de generar horarios."
                                    campusOptions.size > 1 && campusFilter == "Todas" -> "Selecciona una sede antes de generar horarios."
                                    semesterOptions.size > 1 && semesterFilter == "Todos" -> "Selecciona el nivel o semestre que cursarás."
                                    planOptions.size > 1 && planFilter == "Todos" -> "Selecciona tu plan de estudios."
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
                                    val chosen = filteredSections.filter { it.code in selectedCodes }
                                    schedules = generateSchedules(chosen, 100)
                                    selectedSchedule = schedules.firstOrNull()
                                    status = if (schedules.isEmpty()) "No encontramos una combinación sin cruces. Revisa los ramos seleccionados y las secciones disponibles."
                                        else "Encontramos ${schedules.size} alternativas sin cruces."
                                }
                            }, enabled = selectedCodes.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Generar horarios posibles") }
                        }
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
                                Button(onClick = { selectedSchedule = schedule }, modifier = Modifier.fillMaxWidth()) { Text(if (selectedSchedule == schedule) "Horario seleccionado" else "Elegir este horario") }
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
                                sections.filter { it.code == target.code }.forEach { option ->
                                    TextButton(onClick = {
                                        val others = selectedSchedule!!.sections.filterNot { it.code == target.code }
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
    }
}

private fun generateSchedules(input: List<CourseSection>, maxResults: Int): List<Schedule> {
    val groups = input.groupBy { it.code }.values.map { it.distinctBy { s -> s.key } }
    if (groups.isEmpty()) return emptyList()
    val ordered = groups.sortedBy { it.size }
    val results = mutableListOf<Schedule>()
    val candidateLimit = (maxResults * 30).coerceAtLeast(maxResults)
    fun search(index: Int, chosen: MutableList<CourseSection>) {
        if (results.size >= candidateLimit) return
        if (index == ordered.size) { results.add(Schedule(chosen.toList())); return }
        for (option in ordered[index]) {
            val conflict = chosen.any { existing -> existing.meetings.any { a -> option.meetings.any { b -> meetingsConflict(a, b) } } }
            if (!conflict) {
                chosen.add(option); search(index + 1, chosen); chosen.removeAt(chosen.lastIndex)
            }
            if (results.size >= candidateLimit) return
        }
    }
    search(0, mutableListOf())
    return results.sortedWith(compareBy<Schedule> { it.daysWithClasses }
        .thenBy { it.lastClass - it.firstClass }
        .thenBy { it.firstClass }).take(maxResults)
}
private fun formatTime(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
private fun dayName(day: Int) = listOf("", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo", "Online").getOrElse(day) { "Día $day" }


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
            }
        }
    }
}

private fun queryFileName(context: android.content.Context, uri: Uri): String? {
    return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: uri.lastPathSegment?.substringAfterLast('/')
}
