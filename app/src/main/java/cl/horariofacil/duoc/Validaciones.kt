package cl.horariofacil.duoc

/**
 * Centraliza las reglas de validación de la aplicación.
 * Si cambia una regla, se modifica aquí y las pantallas la reutilizan.
 */
object Validaciones {

    fun validarFiltrosRequeridos(
        careerOptions: List<String>,
        careerFilter: String,
        campusOptions: List<String>,
        campusFilter: String,
        semesterOptions: List<String>,
        semesterFilter: String,
        jornadaOptions: List<String>,
        jornadaFilter: String,
        yearOptions: List<String>,
        yearFilter: String,
        periodOptions: List<String>,
        periodFilter: String
    ): String? = when {
        careerOptions.size > 1 && careerFilter == "Todas" ->
            "Selecciona tu carrera antes de generar horarios."
        campusOptions.size > 1 && campusFilter == "Todas" ->
            "Selecciona una sede antes de generar horarios."
        semesterOptions.size > 1 && semesterFilter == "Todos" ->
            "Selecciona el nivel o semestre que cursarás."
        jornadaOptions.size > 1 && jornadaFilter == "Todas" ->
            "Selecciona tu jornada (diurna o vespertina)."
        yearOptions.size > 1 && yearFilter == "Todos" ->
            "Selecciona el año de la oferta."
        periodOptions.size > 1 && periodFilter == "Todos" ->
            "Selecciona el período de la oferta."
        else -> null
    }

    /** Devuelve true si la sección propuesta se cruza con alguna asignatura ya elegida. */
    fun tieneCruceConHorario(
        proposedSection: CourseSection,
        otherSections: List<CourseSection>
    ): Boolean = otherSections.any { other ->
        other.meetings.any { existing ->
            proposedSection.meetings.any { proposed -> meetingsConflict(existing, proposed) }
        }
    }
}
