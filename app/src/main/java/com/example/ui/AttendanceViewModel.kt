package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AttendanceRepository
import com.example.data.DesignationEntity
import com.example.data.EmployeeExportRow
import com.example.data.EmployeeWithDetails
import com.example.data.SaveResult
import com.example.data.SiteEntity
import com.example.data.SiteWithCount
import com.example.excel.ExcelGenerator
import com.example.excel.ExcelShareHelper
import com.example.util.CalendarUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class AppScreen(val testTag: String) {
    HOME("screen_home"),
    ADD_SITE("screen_add_site"),
    ADD_EMPLOYEE("screen_add_employee"),
    MARK_ATTENDANCE("screen_mark_attendance"),
    EXPORT_EXCEL("screen_export_excel")
}

data class AttendanceGridState(
    val selectedSiteId: Long? = null,
    val selectedEmployeeId: Long? = null,
    val selectedMonth: Int = CalendarUtils.currentMonth(),
    val selectedYear: Int = CalendarUtils.currentYear(),
    val daysMap: Map<Int, String> = emptyMap(),
    val advanceAmount: String = "",
    val isExistingRecord: Boolean = false,
    val isLoaded: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val editingDay: Int? = null,
    val isSaving: Boolean = false
)

data class ExportUiState(
    val selectedSiteId: Long? = null,
    val selectedMonth: Int = CalendarUtils.currentMonth(),
    val selectedYear: Int = CalendarUtils.currentYear(),
    val previewRows: List<EmployeeExportRow> = emptyList(),
    val isLoadingPreview: Boolean = false,
    val isExporting: Boolean = false
)

data class UiMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val isError: Boolean = false
)

class AttendanceViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    val sitesWithCounts: StateFlow<List<SiteWithCount>> = repository.sitesWithCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSites: StateFlow<List<SiteEntity>> = repository.allSites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDesignations: StateFlow<List<DesignationEntity>> =
        repository.allDesignations
            .map { list ->
                val orderMap = CalendarUtils.FIXED_DESIGNATIONS
                    .withIndex()
                    .associate { (idx, label) -> label.lowercase(Locale.US) to idx }
                list.filter { orderMap.containsKey(it.name.trim().lowercase(Locale.US)) }
                    .sortedBy { orderMap[it.name.trim().lowercase(Locale.US)] ?: Int.MAX_VALUE }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allEmployees: StateFlow<List<EmployeeWithDetails>> =
        repository.allEmployees
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _attendanceState = MutableStateFlow(AttendanceGridState())
    val attendanceState: StateFlow<AttendanceGridState> = _attendanceState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val savedEmployeeIdsForMonth: StateFlow<Set<Long>> =
        _attendanceState
            .map { it.selectedYear to it.selectedMonth }
            .distinctUntilChanged()
            .flatMapLatest { (year, month) ->
                repository.observeSavedEmployeeIdsForMonth(year, month)
                    .map { it.toSet() }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureFixedDesignations()
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
        if (screen == AppScreen.EXPORT_EXCEL) {
            val state = _exportState.value
            val siteId = state.selectedSiteId ?: allSites.value.firstOrNull()?.id
            if (siteId != null) {
                selectExportSite(siteId)
            }
        } else if (screen == AppScreen.MARK_ATTENDANCE) {
            val state = _attendanceState.value
            if (state.selectedSiteId == null) {
                val firstSite = allSites.value.firstOrNull()
                if (firstSite != null) {
                    selectAttendanceSite(firstSite.id)
                }
            } else if (state.selectedEmployeeId == null) {
                val firstEmp = allEmployees.value.firstOrNull { it.siteId == state.selectedSiteId }
                if (firstEmp != null) {
                    selectAttendanceEmployee(firstEmp.id)
                }
            }
        }
    }

    fun navigateBackHome() {
        _currentScreen.value = AppScreen.HOME
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun postMessage(text: String, isError: Boolean = false) {
        _message.value = UiMessage(text = text, isError = isError)
    }

    // ---- Sites ----

    fun addSite(name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.addSite(name)) {
                is SaveResult.Success -> {
                    postMessage("Class saved: ${name.trim()}")
                    onSuccess()
                }
                is SaveResult.Error -> postMessage(res.message, isError = true)
            }
        }
    }

    fun updateSite(id: Long, newName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repository.updateSite(id, newName)) {
                is SaveResult.Success -> {
                    postMessage("Class updated: ${newName.trim()}")
                    onSuccess()
                }
                is SaveResult.Error -> postMessage(res.message, isError = true)
            }
        }
    }

    // Fixed designations are seeded automatically on startup (Student, Monitor, Head Boy, Head Girl)

    // ---- Employees ----

    fun addEmployee(
        siteId: Long?,
        name: String,
        designationId: Long?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = repository.addEmployee(siteId, name, designationId)) {
                is SaveResult.Success -> {
                    postMessage("Student saved: ${name.trim()}")
                    onSuccess()
                }
                is SaveResult.Error -> postMessage(res.message, isError = true)
            }
        }
    }

    fun updateEmployee(
        id: Long,
        siteId: Long?,
        name: String,
        designationId: Long?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = repository.updateEmployee(id, siteId, name, designationId)) {
                is SaveResult.Success -> {
                    postMessage("Student updated: ${name.trim()}")
                    onSuccess()
                }
                is SaveResult.Error -> postMessage(res.message, isError = true)
            }
        }
    }

    // ---- Attendance ----

    fun selectAttendanceSite(siteId: Long) {
        val employeesForSite = allEmployees.value.filter { it.siteId == siteId }
        val firstEmployee = employeesForSite.firstOrNull()
        _attendanceState.update {
            it.copy(
                selectedSiteId = siteId,
                selectedEmployeeId = firstEmployee?.id,
                daysMap = emptyMap(),
                advanceAmount = "",
                isExistingRecord = false,
                isLoaded = false,
                hasUnsavedChanges = false,
                editingDay = null
            )
        }
        if (firstEmployee != null) {
            loadAttendanceRecord(
                employeeId = firstEmployee.id,
                year = _attendanceState.value.selectedYear,
                month = _attendanceState.value.selectedMonth
            )
        }
    }

    fun selectAttendanceEmployee(employeeId: Long) {
        val state = _attendanceState.value
        _attendanceState.update {
            it.copy(
                selectedEmployeeId = employeeId,
                editingDay = null
            )
        }
        loadAttendanceRecord(
            employeeId = employeeId,
            year = state.selectedYear,
            month = state.selectedMonth
        )
    }

    fun selectAttendanceMonthYear(month: Int, year: Int) {
        val state = _attendanceState.value
        _attendanceState.update {
            it.copy(
                selectedMonth = month,
                selectedYear = year,
                editingDay = null
            )
        }
        val empId = state.selectedEmployeeId
        if (empId != null) {
            loadAttendanceRecord(employeeId = empId, year = year, month = month)
        }
    }

    fun stepAttendanceMonth(delta: Int) {
        val state = _attendanceState.value
        var m = state.selectedMonth + delta
        var y = state.selectedYear
        while (m < 1) {
            m += 12
            y -= 1
        }
        while (m > 12) {
            m -= 12
            y += 1
        }
        selectAttendanceMonthYear(m, y)
    }

    private fun loadAttendanceRecord(employeeId: Long, year: Int, month: Int) {
        viewModelScope.launch {
            val loaded = repository.loadAttendance(employeeId, year, month)
            _attendanceState.update { current ->
                if (current.selectedEmployeeId == employeeId &&
                    current.selectedYear == year &&
                    current.selectedMonth == month
                ) {
                    current.copy(
                        daysMap = loaded.daysMap,
                        advanceAmount = loaded.advanceAmount,
                        isExistingRecord = loaded.isExistingRecord,
                        isLoaded = true,
                        hasUnsavedChanges = !loaded.isExistingRecord
                    )
                } else {
                    current
                }
            }
        }
    }

    fun openDayEditor(day: Int) {
        val state = _attendanceState.value
        val maxDay = CalendarUtils.daysInMonth(state.selectedYear, state.selectedMonth)
        if (day in 1..maxDay) {
            _attendanceState.update { it.copy(editingDay = day) }
        }
    }

    fun closeDayEditor() {
        _attendanceState.update { it.copy(editingDay = null) }
    }

    fun updateDayHours(day: Int, markText: String) {
        val state = _attendanceState.value
        val maxDay = CalendarUtils.daysInMonth(state.selectedYear, state.selectedMonth)
        if (day !in 1..maxDay) return
        val cleaned = markText.trim().uppercase(Locale.US)
        _attendanceState.update { current ->
            val updated = current.daysMap.toMutableMap()
            updated[day] = cleaned
            current.copy(
                daysMap = updated,
                hasUnsavedChanges = true
            )
        }
    }

    fun clearAllDays() {
        val state = _attendanceState.value
        val blankMap = CalendarUtils.blankMonthMap(state.selectedYear, state.selectedMonth)
        _attendanceState.update { current ->
            current.copy(
                daysMap = blankMap,
                hasUnsavedChanges = true,
                editingDay = null
            )
        }
    }

    fun fillAllPresent() {
        val state = _attendanceState.value
        val filledMap = CalendarUtils.defaultPresentMap(state.selectedYear, state.selectedMonth)
        _attendanceState.update { current ->
            current.copy(
                daysMap = filledMap,
                hasUnsavedChanges = true,
                editingDay = null
            )
        }
    }

    fun fillFirstHalfPresent() {
        val state = _attendanceState.value
        val filledMap = CalendarUtils.halfMonthPresentMap(
            year = state.selectedYear,
            month = state.selectedMonth,
            firstHalf = true
        )
        _attendanceState.update { current ->
            current.copy(
                daysMap = filledMap,
                hasUnsavedChanges = true,
                editingDay = null
            )
        }
    }

    fun fillSecondHalfPresent() {
        val state = _attendanceState.value
        val filledMap = CalendarUtils.halfMonthPresentMap(
            year = state.selectedYear,
            month = state.selectedMonth,
            firstHalf = false
        )
        _attendanceState.update { current ->
            current.copy(
                daysMap = filledMap,
                hasUnsavedChanges = true,
                editingDay = null
            )
        }
    }

    fun updateAdvanceAmount(amount: String) {
        // Allow digits and at most one decimal point
        val filtered = buildString {
            var hasDot = false
            for (ch in amount) {
                if (ch.isDigit()) {
                    append(ch)
                } else if (ch == '.' && !hasDot) {
                    hasDot = true
                    append(ch)
                }
            }
        }
        _attendanceState.update {
            it.copy(
                advanceAmount = filtered,
                hasUnsavedChanges = true
            )
        }
    }

    fun saveAttendance(onSaved: () -> Unit = {}) {
        val state = _attendanceState.value
        val siteId = state.selectedSiteId
        val empId = state.selectedEmployeeId
        if (siteId == null || empId == null) {
            postMessage("Please select a class and student/staff first.", isError = true)
            return
        }
        if (state.isSaving) return

        _attendanceState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val res = repository.saveAttendance(
                siteId = siteId,
                employeeId = empId,
                year = state.selectedYear,
                month = state.selectedMonth,
                advanceAmount = state.advanceAmount,
                daysMap = state.daysMap
            )
            when (res) {
                is SaveResult.Success -> {
                    val empName = allEmployees.value.firstOrNull { it.id == empId }?.name ?: "Student"
                    val mName = CalendarUtils.monthName(state.selectedMonth)
                    _attendanceState.update {
                        it.copy(
                            isSaving = false,
                            isExistingRecord = true,
                            hasUnsavedChanges = false
                        )
                    }
                    postMessage("Saved attendance for $empName ($mName ${state.selectedYear})")
                    onSaved()
                }
                is SaveResult.Error -> {
                    _attendanceState.update { it.copy(isSaving = false) }
                    postMessage(res.message, isError = true)
                }
            }
        }
    }

    // ---- Export Excel ----

    fun selectExportSite(siteId: Long) {
        _exportState.update { it.copy(selectedSiteId = siteId) }
        refreshExportPreview()
    }

    fun selectExportMonthYear(month: Int, year: Int) {
        _exportState.update { it.copy(selectedMonth = month, selectedYear = year) }
        refreshExportPreview()
    }

    fun refreshExportPreview() {
        val state = _exportState.value
        val siteId = state.selectedSiteId ?: run {
            _exportState.update { it.copy(previewRows = emptyList(), isLoadingPreview = false) }
            return
        }
        _exportState.update { it.copy(isLoadingPreview = true) }
        viewModelScope.launch {
            val rows = repository.getExportRowsForSiteMonth(
                siteId = siteId,
                year = state.selectedYear,
                month = state.selectedMonth
            )
            _exportState.update { current ->
                if (current.selectedSiteId == siteId &&
                    current.selectedYear == state.selectedYear &&
                    current.selectedMonth == state.selectedMonth
                ) {
                    current.copy(previewRows = rows, isLoadingPreview = false)
                } else {
                    current
                }
            }
        }
    }

    fun exportExcelAndShare(
        context: Context,
        onReadyToShare: (android.content.Intent) -> Unit
    ) {
        val state = _exportState.value
        val siteId = state.selectedSiteId
        if (siteId == null) {
            postMessage("Please select a class first.", isError = true)
            return
        }
        val site = allSites.value.firstOrNull { it.id == siteId }
        if (site == null) {
            postMessage("Selected class not found.", isError = true)
            return
        }
        if (state.isExporting) return

        _exportState.update { it.copy(isExporting = true) }
        viewModelScope.launch {
            try {
                val rows = repository.getExportRowsForSiteMonth(
                    siteId = siteId,
                    year = state.selectedYear,
                    month = state.selectedMonth
                )
                if (rows.isEmpty()) {
                    _exportState.update { it.copy(isExporting = false) }
                    postMessage("This class has no students to export yet.", isError = true)
                    return@launch
                }

                val fileName = CalendarUtils.formatExcelFileName(
                    siteName = site.name,
                    month = state.selectedMonth,
                    year = state.selectedYear
                )
                val outputFile: File = withContext(Dispatchers.IO) {
                    val file = ExcelShareHelper.getExportFile(context, fileName)
                    ExcelGenerator.generateToFile(
                        outputFile = file,
                        siteName = site.name,
                        year = state.selectedYear,
                        month = state.selectedMonth,
                        rows = rows
                    )
                }

                val chooserIntent = ExcelShareHelper.buildShareChooserIntent(
                    context = context,
                    excelFile = outputFile,
                    siteName = site.name,
                    month = state.selectedMonth,
                    year = state.selectedYear
                )
                _exportState.update { it.copy(isExporting = false, previewRows = rows) }
                onReadyToShare(chooserIntent)
            } catch (e: Exception) {
                _exportState.update { it.copy(isExporting = false) }
                postMessage("Could not generate Excel file: ${e.message ?: "Unknown error"}", isError = true)
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getInstance(application)
            val repo = AttendanceRepository(
                siteDao = db.siteDao(),
                designationDao = db.designationDao(),
                employeeDao = db.employeeDao(),
                attendanceDao = db.attendanceDao()
            )
            return AttendanceViewModel(repo) as T
        }
    }
}
