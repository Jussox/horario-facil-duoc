package cl.horariofacil.duoc

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Navy = Color(0xFF174A78)
private val PaleBlue = Color(0xFFEAF2F9)
private val SoftBackground = Color(0xFFF7F8FC)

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

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy,
            secondary = Color(0xFF4C91BD),
            background = SoftBackground,
            surface = Color.White,
            surfaceVariant = PaleBlue
        )
    ) {
        Scaffold(
            containerColor = SoftBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Horario Fácil", fontWeight = FontWeight.Bold)
                            Text("Duoc UC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftBackground)
                )
            }
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Arma tu horario", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Navy)
                        Text("Organiza tus asignaturas y encuentra combinaciones sin cruces.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                item {
                    SectionCard {
                        StepHeading("1", "Archivo de oferta académica", "Primero carga el Excel entregado por Duoc UC.")
                        Button(
                            onClick = { picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) { Text(if (loading) "Leyendo archivo…" else "Seleccionar archivo Excel") }
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        fileName?.let {
                            Surface(color = PaleBlue, shape = RoundedCornerShape(12.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("ARCHIVO CARGADO", style = MaterialTheme.typography.labelSmall, color = Navy, fontWeight = FontWeight.Bold)
                                        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    fileName = null; sections = emptyList(); selectedCourseKeys = emptySet()
                                    schedules = emptyList(); selectedSchedule = null
                                    careerFilter = "Todas"; campusFilter = "Todas"; semesterFilter = "Todos"
                                    jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"
                                    status = "Archivo quitado. Puedes cargar otro Excel."
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Quitar archivo") }
                        }
                    }
                }

                if (sections.isNotEmpty()) {
                    item {
                        SectionCard {
                            StepHeading("2", "Filtra la oferta", "Selecciona los datos de tu carrera y período.")
                            if (careerOptions.size > 1) FilterDropdown("Carrera", careerFilter, careerOptions) {
                                careerFilter = it; campusFilter = "Todas"; jornadaFilter = "Todas"; yearFilter = "Todos"
                                periodFilter = "Todos"; semesterFilter = "Todos"; selectedCourseKeys = emptySet()
                                schedules = emptyList(); selectedSchedule = null
                            }
                            if (campusOptions.size > 1) FilterDropdown("Sede", campusFilter, campusOptions) {
                                campusFilter = it; jornadaFilter = "Todas"; yearFilter = "Todos"; periodFilter = "Todos"
                                semesterFilter = "Todos"; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null
                            }
                            if (jornadaOptions.size > 1) FilterDropdown("Jornada", jornadaFilter, jornadaOptions) {
                                jornadaFilter = it; yearFilter = "Todos"; periodFilter = "Todos"; semesterFilter = "Todos"
                                selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null
                            }
                            if (yearOptions.size > 1) FilterDropdown("Año", yearFilter, yearOptions) {
                                yearFilter = it; periodFilter = "Todos"; semesterFilter = "Todos"
                                selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null
                            }
                            if (periodOptions.size > 1) FilterDropdown("Período", periodFilter, periodOptions) {
                                periodFilter = it; semesterFilter = "Todos"; selectedCourseKeys = emptySet()
                                schedules = emptyList(); selectedSchedule = null
                            }
                            if (semesterOptions.size > 1) FilterDropdown("Nivel / semestre", semesterFilter, semesterOptions) {
                                semesterFilter = it; selectedCourseKeys = emptySet(); schedules = emptyList(); selectedSchedule = null
                            }
                        }
                    }

                    item {
                        SectionCard {
                            StepHeading("3", "Elige tus asignaturas", "${filteredSections.distinctBy { it.courseKey }.size} asignaturas disponibles.")
                            Text("${selectedCourseKeys.size} seleccionadas", color = Navy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    items(filteredSections.distinctBy { it.courseKey }, key = { it.courseKey }) { course ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = course.courseKey in selectedCourseKeys,
                                    onCheckedChange = { checked ->
                                        selectedCourseKeys = if (checked) selectedCourseKeys + course.courseKey else selectedCourseKeys - course.courseKey
                                        schedules = emptyList(); selectedSchedule = null
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(course.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(course.code, style = MaterialTheme.typography.labelMedium, color = Navy)
                                    val extra = listOfNotNull(course.plan.takeIf { it.isNotBlank() }?.let { "Plan $it" }, course.semester.takeIf { it.isNotBlank() }?.let { "Nivel $it" }).joinToString(" · ")
                                    if (extra.isNotBlank()) Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val missingFilter = Validaciones.validarFiltrosRequeridos(
                                    careerOptions, careerFilter, campusOptions, campusFilter, semesterOptions, semesterFilter,
                                    jornadaOptions, jornadaFilter, yearOptions, yearFilter, periodOptions, periodFilter
                                )
                                if (missingFilter != null) {
                                    status = missingFilter; schedules = emptyList(); selectedSchedule = null
                                } else {
                                    val chosen = filteredSections.filter { it.courseKey in selectedCourseKeys }
                                    schedules = generateSchedules(chosen, 100)
                                    selectedSchedule = schedules.firstOrNull()
                                    status = if (schedules.isEmpty()) "No encontramos una combinación sin cruces. Revisa los ramos seleccionados y las secciones disponibles."
                                    else "Encontramos ${schedules.size} alternativas sin cruces."
                                }
                            },
                            enabled = selectedCourseKeys.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 15.dp)
                        ) { Text("Generar horarios posibles") }
                    }
                }

                if (schedules.isNotEmpty()) {
                    item {
                        SectionCard {
                            StepHeading("4", "Tus alternativas", "Elige la combinación que mejor se adapte a ti.")
                            Text("${schedules.size} horarios encontrados", color = Navy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    items(schedules) { schedule ->
                        var expanded by remember(schedule) { mutableStateOf(false) }
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    if (schedule.firstClass == 0 && schedule.lastClass == 0) "Horario en línea"
                                    else "${schedule.daysWithClasses} días de clases",
                                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (schedule.firstClass == 0 && schedule.lastClass == 0) "Sin bloques presenciales"
                                    else "${formatTime(schedule.firstClass)} – ${formatTime(schedule.lastClass)}",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color(0xFFE5F4EA), shape = RoundedCornerShape(50)) {
                                        Text("✓ Sin cruces", Modifier.padding(horizontal = 11.dp, vertical = 5.dp), color = Color(0xFF247044), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ocultar ramos" else "Ver ramos") }
                                }
                                if (expanded) {
                                    schedule.sections.forEach { section ->
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(section.name, fontWeight = FontWeight.SemiBold)
                                        Text("${section.code} · Sección ${section.section}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        section.meetings.forEach { m ->
                                            Text(
                                                "• ${dayName(m.day)}" + if (m.day == 8) " · En línea" else " · ${formatTime(m.start)}–${formatTime(m.end)}" + if (m.room.isNotBlank()) " · Sala ${m.room}" else "",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { previewSchedule = schedule }, modifier = Modifier.fillMaxWidth()) { Text("Vista previa semanal") }
                                Button(onClick = { selectedSchedule = schedule }, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (selectedSchedule == schedule) "Horario seleccionado ✓" else "Elegir este horario")
                                }
                            }
                        }
                    }
                }

                if (selectedSchedule != null) {
                    item {
                        SectionCard {
                            StepHeading("5", "Ajustar secciones", "Puedes cambiar una sección sin generar cruces.")
                        }
                    }
                    items(selectedSchedule!!.sections) { section ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(section.name, fontWeight = FontWeight.SemiBold)
                                    Text("Sección ${section.section}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { editingSection = section }) { Text("Cambiar") }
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
                                            if (Validaciones.tieneCruceConHorario(option, others)) status = "Esa sección tiene un cruce con otra asignatura."
                                            else { selectedSchedule = Schedule(others + option); status = "Sección actualizada sin cruces." }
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
                    item {
                        SectionCard {
                            StepHeading("6", "Tu horario", "Consulta tus clases por día o comparte tu combinación.")
                            Button(
                                onClick = {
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
                                        type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Mi horario Duoc UC"); putExtra(Intent.EXTRA_TEXT, body)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Compartir horario"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Compartir horario") }
                        }
                    }
                    items((1..8).toList()) { day ->
                        val dayMeetings = selectedSchedule!!.sections.flatMap { section ->
                            section.meetings.filter { it.day == day }.map { section to it }
                        }.sortedBy { it.second.start }
                        if (dayMeetings.isNotEmpty()) {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text(dayName(day), style = MaterialTheme.typography.titleMedium, color = Navy, fontWeight = FontWeight.Bold)
                                    dayMeetings.forEach { (section, meeting) ->
                                        HorizontalDivider()
                                        Text(if (meeting.day == 8) "En línea / asincrónica" else "${formatTime(meeting.start)}–${formatTime(meeting.end)}", color = Navy, style = MaterialTheme.typography.labelLarge)
                                        Text(section.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text("Sección ${section.section}" + if (meeting.room.isNotBlank()) " · Sala ${meeting.room}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (meeting.teacher.isNotBlank()) Text(meeting.teacher, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (status.isNotBlank()) item {
                    Surface(color = PaleBlue, shape = RoundedCornerShape(14.dp)) {
                        Text(status, Modifier.fillMaxWidth().padding(14.dp), color = Navy, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    Text(
                        "Tus archivos se procesan en el dispositivo. Al quitar el Excel se descartan los datos cargados.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        previewSchedule?.let { SchedulePreviewDialog(schedule = it, onDismiss = { previewSchedule = null }) }
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp), content = content)
    }
}

@Composable
private fun StepHeading(number: String, title: String, subtitle: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.Top) {
        Surface(color = PaleBlue, shape = RoundedCornerShape(10.dp)) {
            Text(number, Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = Navy, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
