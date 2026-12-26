package cl.horariofacil.duoc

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
