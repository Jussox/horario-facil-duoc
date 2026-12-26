package cl.horariofacil.duoc

import android.content.Context
import android.net.Uri
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.util.Locale

data class ExcelReadResult(val sections: List<CourseSection>, val warnings: List<String>)

object ExcelScheduleReader {
    // Formato del Excel de referencia Duoc UC 2021.
    // Columnas relevantes: Sigla, Asignatura, Sección, Horario, Sala, Docente, Día.
    private val aliases = mapOf(
        "code" to listOf("sigla", "codigo", "código", "cod ramo", "cod. ramo", "cod asignatura"),
        "name" to listOf("asignatura", "ramo", "nombre asignatura", "nombre ramo", "curso"),
        "section" to listOf("seccion", "sección", "paralelo"),
        "semester" to listOf("nivel", "semestre"),
        "day" to listOf("dia", "día"),
        "time" to listOf("horario", "bloque horario"),
        "start" to listOf("inicio", "hora inicio", "desde", "hora desde"),
        "end" to listOf("termino", "término", "fin", "hora fin", "hasta", "hora hasta"),
        "room" to listOf("sala", "aula"),
        "teacher" to listOf("docente", "profesor", "profesora")
    )

    fun read(context: Context, uri: Uri): ExcelReadResult {
        val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir el archivo.")
        input.use { stream ->
            WorkbookFactory.create(stream).use { workbook ->
                val formatter = DataFormatter(Locale("es", "CL"))
                val grouped = linkedMapOf<String, MutableList<Meeting>>()
                val details = linkedMapOf<String, Triple<String, String, String>>()
                var headerFound = false
                for (sheet in workbook) {
                    for (r in 0..minOf(sheet.lastRowNum, 40)) {
                        val row = sheet.getRow(r) ?: continue
                        val found = mutableMapOf<String, Int>()
                        for (c in 0 until row.lastCellNum.coerceAtLeast(0)) {
                            val cell = normalize(formatter.formatCellValue(row.getCell(c)))
                            aliases.forEach { (key, names) ->
                                if (names.any { normalize(it) == cell }) found.putIfAbsent(key, c)
                            }
                        }
                        val hasTime = found.containsKey("time") || (found.containsKey("start") && found.containsKey("end"))
                        if (!found.containsKey("day") || !hasTime ||
                            (!found.containsKey("code") && !found.containsKey("name"))) continue
                        headerFound = true

                        for (ri in r + 1..sheet.lastRowNum) {
                            val data = sheet.getRow(ri) ?: continue
                            fun v(k: String) = found[k]?.let { formatter.formatCellValue(data.getCell(it)).trim() }.orEmpty()
                            val code = v("code").ifBlank { v("name") }
                            if (code.isBlank()) continue
                            val name = v("name").ifBlank { code }
                            val section = v("section").ifBlank { "Única" }
                            val day = parseDay(v("day")) ?: continue
                            val range = if (found.containsKey("time")) parseTimeRange(v("time")) else {
                                val start = parseMinutes(v("start"))
                                val end = parseMinutes(v("end"))
                                if (start != null && end != null && end > start) start to end else null
                            } ?: continue
                            val key = "$code|$section"
                            grouped.getOrPut(key) { mutableListOf() }.add(Meeting(day, range.first, range.second, v("room"), v("teacher")))
                            details[key] = Triple(code, name, v("semester"))
                        }
                        if (grouped.isNotEmpty()) break
                    }
                    if (grouped.isNotEmpty()) break
                }
                if (!headerFound) error("No encontré los encabezados Sigla, Asignatura, Sección, Horario y Día del Excel Duoc.")
                if (grouped.isEmpty()) error("Encontré los encabezados del Excel, pero no pude interpretar sus filas de horarios. Necesito revisar cómo vienen escritos los días y las horas.")
                val sections = grouped.map { (key, meetings) ->
                    val d = details.getValue(key)
                    CourseSection(d.first, d.second, key.substringAfter('|'), d.third, meetings.distinct())
                }
                return ExcelReadResult(sections, emptyList())
            }
        }
    }

    private fun normalize(s: String) = s.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9áéíóúñ ]"), "").trim()

    private fun parseDay(raw: String): Int? {
        val value = normalize(raw)
        return when {
            value.startsWith("lun") -> 1
            value.startsWith("mar") -> 2
            (value.startsWith("mie") || value.startsWith("mié")) -> 3
            value.startsWith("jue") -> 4
            value.startsWith("vie") -> 5
            (value.startsWith("sab") || value.startsWith("sáb")) -> 6
            value.startsWith("dom") -> 7
            value.contains("online") || value.contains("linea") || value.contains("línea") -> 8
            else -> raw.toIntOrNull()?.takeIf { it in 1..7 }
        }
    }

    private fun parseTimeRange(raw: String): Pair<Int, Int>? {
        val matches = Regex("(\\d{1,2})[:.](\\d{2})").findAll(raw).toList()
        if (matches.size < 2) return null
        val start = parseMinutes(matches[0].value) ?: return null
        val end = parseMinutes(matches[1].value) ?: return null
        return if (end > start) start to end else null
    }

    private fun parseMinutes(raw: String): Int? {
        val m = Regex("(\\d{1,2})[:.](\\d{2})").find(raw) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }
}
