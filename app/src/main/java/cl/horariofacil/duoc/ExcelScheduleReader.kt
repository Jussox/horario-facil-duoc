package cl.horariofacil.duoc

import android.content.Context
import android.net.Uri
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.util.Locale

data class ExcelReadResult(val sections: List<CourseSection>, val warnings: List<String>)

object ExcelScheduleReader {
    private val aliases = mapOf(
        "code" to listOf("sigla", "codigo", "código", "cod ramo", "cod asignatura"),
        "name" to listOf("asignatura", "ramo", "nombre asignatura", "nombre ramo", "curso"),
        "section" to listOf("seccion", "sección", "paralelo"),
        "semester" to listOf("nivel", "semestre"),
        "day" to listOf("dia", "día", "dias", "días"),
        "time" to listOf("horario", "bloque horario", "hora"),
        "start" to listOf("inicio", "hora inicio", "desde", "hora desde"),
        "end" to listOf("termino", "término", "fin", "hora fin", "hasta", "hora hasta"),
        "room" to listOf("sala", "aula"),
        "teacher" to listOf("docente", "profesor", "profesora"),
        "career" to listOf("carrera", "programa"),
        "campus" to listOf("sede", "campus"),
        "plan" to listOf("plan", "plan de estudios"),
        "jornada" to listOf("jornada"),
        "year" to listOf("año", "ano"),
        "period" to listOf("periodo", "período"),
        "subjectType" to listOf("tipo asignatura", "tipo de asignatura")
    )

    private data class CourseInfo(
        val code: String, val name: String, val section: String, val semester: String,
        val career: String, val campus: String, val plan: String, val jornada: String,
        val year: String, val period: String, val subjectType: String
    )

    fun read(context: Context, uri: Uri): ExcelReadResult {
        val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir el archivo.")
        input.use { stream ->
            WorkbookFactory.create(stream).use { workbook ->
                val formatter = DataFormatter(Locale("es", "CL"))
                val grouped = linkedMapOf<String, MutableList<Meeting>>()
                val details = linkedMapOf<String, CourseInfo>()
                var headerFound = false
                for (sheet in workbook) {
                    var headerRow = -1
                    var columns = emptyMap<String, Int>()
                    for (r in 0..minOf(sheet.lastRowNum, 80)) {
                        val row = sheet.getRow(r) ?: continue
                        val found = mutableMapOf<String, Int>()
                        for (c in 0 until row.lastCellNum.coerceAtLeast(0)) {
                            val cell = normalize(formatter.formatCellValue(row.getCell(c)))
                            aliases.forEach { (key, names) ->
                                if (names.any { normalize(it) == cell }) found.putIfAbsent(key, c)
                            }
                        }
                        val hasTime = found.containsKey("time") || (found.containsKey("start") && found.containsKey("end"))
                        if (found.containsKey("day") && hasTime && (found.containsKey("code") || found.containsKey("name"))) {
                            headerFound = true
                            headerRow = r
                            columns = found
                            break
                        }
                    }
                    if (headerRow < 0) continue

                    // Excel suele combinar celdas de carrera, sede, asignatura y sección.
                    // Conservamos el último valor no vacío para interpretar las filas combinadas.
                    val carry = mutableMapOf<Int, String>()
                    for (ri in headerRow + 1..sheet.lastRowNum) {
                        val row = sheet.getRow(ri) ?: continue
                        val rowHasAnyValue = (0 until row.lastCellNum.coerceAtLeast(0))
                            .any { formatter.formatCellValue(row.getCell(it)).isNotBlank() }
                        if (!rowHasAnyValue) {
                            carry.clear()
                            continue
                        }
                        for (col in columns.values.distinct()) {
                            val value = formatter.formatCellValue(row.getCell(col)).trim()
                            if (value.isNotBlank()) carry[col] = value
                        }
                        fun v(key: String): String = columns[key]?.let { col ->
                            val raw = formatter.formatCellValue(row.getCell(col)).trim()
                            // En la oferta Duoc, Nivel vacío significa "sin nivel"; no heredar el nivel anterior.
                            if (key == "semester" || key == "subjectType") raw else raw.ifBlank { carry[col].orEmpty() }
                        }.orEmpty()

                        val code = v("code").ifBlank { v("name") }
                        if (code.isBlank()) continue
                        val name = v("name").ifBlank { code }
                        val section = v("section").ifBlank { "Única" }
                        val days = parseDays(v("day"))
                        val ranges = if (columns.containsKey("time")) parseTimeRanges(v("time")) else {
                            val start = parseMinutes(v("start"))
                            val end = parseMinutes(v("end"))
                            if (start != null && end != null && end > start) listOf(start to end) else emptyList()
                        }
                        val effectiveRanges = if (days.contains(8) && ranges.isEmpty()) listOf(0 to 0) else ranges
                        if (days.isEmpty() || effectiveRanges.isEmpty()) continue

                        val info = CourseInfo(
                            code, name, section, v("semester"), v("career"), v("campus"), v("plan"),
                            v("jornada"), v("year"), v("period"), v("subjectType")
                        )
                        val key = listOf(info.code, info.section, info.career, info.campus, info.plan, info.jornada, info.year, info.period, info.semester).joinToString("|")
                        val meetings = grouped.getOrPut(key) { mutableListOf() }
                        days.forEach { day ->
                            ranges.forEach { range ->
                                meetings.add(Meeting(day, range.first, range.second, v("room"), v("teacher")))
                            }
                        }
                        details[key] = info
                    }
                }
                if (!headerFound) error("No encontré una fila de encabezados con Sigla/Asignatura, Día y Horario.")
                if (grouped.isEmpty()) error("Reconocí los encabezados, pero no pude interpretar días y horas. El formato de las celdas Horario/Día del Excel necesita un ajuste.")
                val sections = grouped.map { (key, meetings) ->
                    val d = details.getValue(key)
                    CourseSection(
                        code = d.code, name = d.name, section = d.section, semester = d.semester,
                        meetings = meetings.distinct(), career = d.career, campus = d.campus,
                        plan = d.plan, jornada = d.jornada, year = d.year, period = d.period,
                        subjectType = d.subjectType
                    )
                }
                return ExcelReadResult(sections, emptyList())
            }
        }
    }

    private fun normalize(s: String) = s.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9áéíóúñ ]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun parseDays(raw: String): List<Int> {
        val value = normalize(raw)
        val found = mutableListOf<Int>()
        val patterns = listOf(
            1 to Regex("\\blun(?:es)?\\b"), 2 to Regex("\\bmar(?:tes)?\\b"),
            3 to Regex("\\bmi[eé](?:rcoles)?\\b"), 4 to Regex("\\bjue(?:ves)?\\b"),
            5 to Regex("\\bvie(?:rnes)?\\b"), 6 to Regex("\\bs[aá]b(?:ado)?\\b"),
            7 to Regex("\\bdom(?:ingo)?\\b")
        )
        patterns.forEach { (day, pattern) -> if (pattern.containsMatchIn(value)) found.add(day) }
        if (found.isEmpty() && (value.contains("online") || value.contains("linea"))) found.add(8)
        if (found.isEmpty()) raw.toIntOrNull()?.takeIf { it in 1..7 }?.let { found.add(it) }
        return found
    }

    private fun parseTimeRanges(raw: String): List<Pair<Int, Int>> {
        val matches = Regex("(\\d{1,2})[:.](\\d{2})").findAll(raw).toList()
        if (matches.size < 2) return emptyList()
        val values = matches.mapNotNull { parseMinutes(it.value) }
        return values.chunked(2).mapNotNull { pair ->
            if (pair.size == 2 && pair[1] > pair[0]) pair[0] to pair[1] else null
        }
    }

    private fun parseMinutes(raw: String): Int? {
        val m = Regex("(\\d{1,2})[:.](\\d{2})").find(raw) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }
}
