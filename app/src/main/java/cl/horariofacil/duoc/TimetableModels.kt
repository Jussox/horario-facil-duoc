package cl.horariofacil.duoc

data class Meeting(val day: Int, val start: Int, val end: Int, val room: String = "", val teacher: String = "")
data class CourseSection(
    val code: String,
    val name: String,
    val section: String,
    val semester: String,
    val meetings: List<Meeting>,
    val career: String = "",
    val campus: String = "",
    val plan: String = "",
    val jornada: String = "",
    val year: String = "",
    val period: String = "",
    val subjectType: String = ""
) {
    val courseKey: String get() = listOf(code, name, career, campus, plan, jornada, year, period, semester).joinToString("|")
    val key: String get() = "$courseKey-$section"
}
data class Schedule(val sections: List<CourseSection>) {
    val daysWithClasses: Int get() = sections.flatMap { it.meetings }.filter { it.day in 1..7 }.map { it.day }.distinct().size
    val firstClass: Int get() = sections.flatMap { it.meetings }.filter { it.day in 1..7 }.minOfOrNull { it.start } ?: 0
    val lastClass: Int get() = sections.flatMap { it.meetings }.filter { it.day in 1..7 }.maxOfOrNull { it.end } ?: 0
}
fun meetingsConflict(a: Meeting, b: Meeting): Boolean = a.day == b.day && a.start < b.end && b.start < a.end
fun Schedule.hasConflicts(): Boolean {
    val all = sections.flatMap { s -> s.meetings.map { s.key to it } }
    for (i in all.indices) for (j in i + 1 until all.size)
        if (all[i].first != all[j].first && meetingsConflict(all[i].second, all[j].second)) return true
    return false
}
