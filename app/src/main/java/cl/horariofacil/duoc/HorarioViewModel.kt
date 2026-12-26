package cl.horariofacil.duoc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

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

