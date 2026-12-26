package cl.horariofacil.duoc

import android.content.Context
import android.net.Uri
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.util.Locale

data class ExcelReadResult(val sections: List<CourseSection>, val warnings: List<String>)

object ExcelScheduleReader {
    private val aliases = mapOf(
        "code" to listOf("codigo", "código", "cod ramo", "cod. ramo", "sigla", "cod asignatura"),
        "name" to listOf("asignatura", "ramo", "nombre asignatura", "nombre ramo", "curso"),
        "section" to listOf("seccion", "sección", "paralelo"),
        "semester" to listOf("semestre", "nivel", "periodo", "período"),
        "day" to listOf("dia", "día"),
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
                for (sheet in workbook) {
                    for (r in 0..minOf(sheet.lastRowNum, 30)) {
                        val row = sheet.getRow(r) ?: continue
                        val found = mutableMapOf<String, Int>()
                        for (c in 0 until row.lastCellNum.coerceAtLeast(0)) {
                            val cell = normalize(formatter.formatCellValue(row.getCell(c)))
                            aliases.forEach { (key, names) -> if (names.any { normalize(it) == cell }) found.putIfAbsent(key, c) }
                        }
                        if (!found.containsKey("day") || !found.containsKey("start") || !found.containsKey("end") ||
                            (!found.containsKey("code") && !found.containsKey("name"))) continue
                        for (ri in r + 1..sheet.lastRowNum) {
                            val data = sheet.getRow(ri) ?: continue
                            fun v(k: String) = found[k]?.let { formatter.formatCellValue(data.getCell(it)).trim() }.orEmpty()
                            val code = v("code").ifBlank { v("name") }
                            val name = v("name").ifBlank { code }
                            val section = v("section").ifBlank { "Única" }
                            val day = parseDay(v("day")) ?: continue
                            val start = parseMinutes(v("start")) ?: continue
                            val end = parseMinutes(v("end")) ?: continue
                            if (code.isBlank() || end <= start) continue
                            val key = "$code|$section"
                            grouped.getOrPut(key) { mutableListOf() }.add(Meeting(day, start, end, v("room"), v("teacher")))
                            details[key] = Triple(code, name, v("semester"))
                        }
                        if (grouped.isNotEmpty()) break
                    }
                    if (grouped.isNotEmpty()) break
                }
                if (grouped.isEmpty()) error("No reconocí el formato del Excel. Necesito revisar sus encabezados y estructura para adaptar el lector.")
                val sections = grouped.map { (key, meetings) ->
                    val d = details.getValue(key)
                    CourseSection(d.first, d.second, key.substringAfter('|'), d.third, meetings.distinct())
                }
                return ExcelReadResult(sections, emptyList())
            }
        }
    }
    private fun normalize(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9áéíóúñ ]"), "").trim()
    private fun parseDay(raw: String): Int? = when (normalize(raw).take(3)) {
        "lun" -> 1; "mar" -> 2; "mie", "mié" -> 3; "jue" -> 4; "vie" -> 5; "sab", "sáb" -> 6
        else -> raw.toIntOrNull()?.takeIf { it in 1..6 }
    }
    private fun parseMinutes(raw: String): Int? {
        val m = Regex("(\\d{1,2})[:.](\\d{2})").find(raw) ?: return null
        val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }
}
