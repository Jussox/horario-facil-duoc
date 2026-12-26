package cl.horariofacil.duoc

fun generateSchedules(input: List<CourseSection>, maxResults: Int): List<Schedule> {
    val groups = input.groupBy { it.courseKey }.values.map { it.distinctBy { s -> s.key } }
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
fun formatTime(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
fun dayName(day: Int) = listOf("", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo", "Online").getOrElse(day) { "Día $day" }
