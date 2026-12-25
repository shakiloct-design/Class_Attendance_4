package com.example.data

import com.example.util.CalendarUtils
import kotlinx.coroutines.flow.Flow

sealed interface SaveResult {
    data class Success(val id: Long = 0) : SaveResult
    data class Error(val message: String) : SaveResult
}

data class LoadedAttendance(
    val daysMap: Map<Int, String>,
    val advanceAmount: String,
    val isExistingRecord: Boolean
)

class AttendanceRepository(
    private val siteDao: SiteDao,
    private val designationDao: DesignationDao,
    private val employeeDao: EmployeeDao,
    private val attendanceDao: AttendanceDao
) {
    private val classNamePattern = Regex("^(?:[1-9]|1[0-2])-[A-Z]$")

    /** Classes are intentionally limited to the school format 1-A through 12-Z. */
    private fun normaliseAndValidateClassName(name: String): Result<String> {
        val formatted = name.trim().uppercase()
        return if (classNamePattern.matches(formatted)) {
            Result.success(formatted)
        } else {
            Result.failure(IllegalArgumentException("Use class format like 5-A, 7-B or 12-E."))
        }
    }

    val sitesWithCounts: Flow<List<SiteWithCount>> = siteDao.observeSitesWithCounts()
    val allSites: Flow<List<SiteEntity>> = siteDao.observeAllSites()
    val designationsWithCounts: Flow<List<DesignationWithCount>> =
        designationDao.observeDesignationsWithCounts()
    val allDesignations: Flow<List<DesignationEntity>> =
        designationDao.observeAllDesignations()
    val allEmployees: Flow<List<EmployeeWithDetails>> =
        employeeDao.observeAllEmployeesWithDetails()

    fun employeesForSite(siteId: Long): Flow<List<EmployeeWithDetails>> =
        employeeDao.observeEmployeesBySite(siteId)

    fun observeSavedEmployeeIdsForMonth(year: Int, month: Int): Flow<List<Long>> =
        attendanceDao.observeSavedEmployeeIdsForMonth(year, month)

    /**
     * Ensures the 4 fixed school designations (Student, Monitor, Head Boy, Head Girl)
     * exist in the database without deleting any previously saved records.
     */
    suspend fun ensureFixedDesignations() {
        val defaults = CalendarUtils.FIXED_DESIGNATIONS.map { DesignationEntity(name = it) }
        designationDao.insertAllIgnore(defaults)
    }

    suspend fun addSite(name: String): SaveResult {
        val trimmed = normaliseAndValidateClassName(name).getOrElse {
            return SaveResult.Error(it.message ?: "Use class format like 5-A, 7-B or 12-E.")
        }
        if (siteDao.findByName(trimmed) != null) {
            return SaveResult.Error("This class name already exists.")
        }
        val id = siteDao.insert(SiteEntity(name = trimmed))
        return SaveResult.Success(id)
    }

    suspend fun updateSite(id: Long, newName: String): SaveResult {
        val trimmed = normaliseAndValidateClassName(newName).getOrElse {
            return SaveResult.Error(it.message ?: "Use class format like 5-A, 7-B or 12-E.")
        }
        val duplicate = siteDao.findByName(trimmed)
        if (duplicate != null && duplicate.id != id) {
            return SaveResult.Error("This class name already exists.")
        }
        siteDao.update(SiteEntity(id = id, name = trimmed))
        return SaveResult.Success(id)
    }

    suspend fun addDesignation(name: String): SaveResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return SaveResult.Error("Please enter a designation name.")
        if (designationDao.findByName(trimmed) != null) {
            return SaveResult.Error("This designation already exists.")
        }
        val id = designationDao.insert(DesignationEntity(name = trimmed))
        return SaveResult.Success(id)
    }

    suspend fun updateDesignation(id: Long, newName: String): SaveResult {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return SaveResult.Error("Please enter a designation name.")
        val duplicate = designationDao.findByName(trimmed)
        if (duplicate != null && duplicate.id != id) {
            return SaveResult.Error("This designation already exists.")
        }
        designationDao.update(DesignationEntity(id = id, name = trimmed))
        return SaveResult.Success(id)
    }

    suspend fun addEmployee(siteId: Long?, name: String, designationId: Long?): SaveResult {
        if (siteId == null) return SaveResult.Error("Please select a class.")
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return SaveResult.Error("Please enter employee name.")
        if (designationId == null) return SaveResult.Error("Please select a designation.")
        val id = employeeDao.insert(
            EmployeeEntity(
                siteId = siteId,
                name = trimmed,
                designationId = designationId
            )
        )
        return SaveResult.Success(id)
    }

    suspend fun updateEmployee(
        id: Long,
        siteId: Long?,
        name: String,
        designationId: Long?
    ): SaveResult {
        if (siteId == null) return SaveResult.Error("Please select a class.")
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return SaveResult.Error("Please enter employee name.")
        if (designationId == null) return SaveResult.Error("Please select a designation.")
        employeeDao.update(
            EmployeeEntity(
                id = id,
                siteId = siteId,
                name = trimmed,
                designationId = designationId
            )
        )
        return SaveResult.Success(id)
    }

    /**
     * Loads attendance for (employeeId, year, month).
     * - If a saved record exists: returns the EXACT saved values without overwriting.
     * - If NO saved record exists: fills all valid calendar dates with "P".
     */
    suspend fun loadAttendance(employeeId: Long, year: Int, month: Int): LoadedAttendance {
        val existing = attendanceDao.getRecordWithDays(employeeId, year, month)
        val totalDays = CalendarUtils.daysInMonth(year, month)
        return if (existing != null) {
            val savedMap = mutableMapOf<Int, String>()
            for (d in 1..totalDays) {
                savedMap[d] = ""
            }
            for (dayEntity in existing.days) {
                if (dayEntity.day in 1..totalDays) {
                    savedMap[dayEntity.day] = dayEntity.hoursText
                }
            }
            LoadedAttendance(
                daysMap = savedMap,
                advanceAmount = existing.record.advanceAmount,
                isExistingRecord = true
            )
        } else {
            LoadedAttendance(
                daysMap = CalendarUtils.defaultPresentMap(year, month),
                advanceAmount = "",
                isExistingRecord = false
            )
        }
    }

    suspend fun saveAttendance(
        siteId: Long,
        employeeId: Long,
        year: Int,
        month: Int,
        advanceAmount: String,
        daysMap: Map<Int, String>
    ): SaveResult {
        val totalDays = CalendarUtils.daysInMonth(year, month)
        val validDays = (1..totalDays).associateWith { day ->
            daysMap[day].orEmpty().trim()
        }
        val cleanAdvance = advanceAmount.trim()
        if (cleanAdvance.isNotEmpty() && CalendarUtils.parseAdvanceOrNull(cleanAdvance) == null) {
            return SaveResult.Error("Please enter a valid amount.")
        }
        val recordId = attendanceDao.saveMonthlyAttendance(
            siteId = siteId,
            employeeId = employeeId,
            year = year,
            month = month,
            advanceAmount = cleanAdvance,
            daysMap = validDays
        )
        return SaveResult.Success(recordId)
    }

    suspend fun getExportRowsForSiteMonth(
        siteId: Long,
        year: Int,
        month: Int
    ): List<EmployeeExportRow> {
        val employees = employeeDao.getEmployeesBySiteOnce(siteId)
        if (employees.isEmpty()) return emptyList()
        val empIds = employees.map { it.id }
        val recordsByEmpId = attendanceDao.getRecordsForEmployees(empIds, year, month)
            .associateBy { it.record.employeeId }
        val totalDays = CalendarUtils.daysInMonth(year, month)

        return employees.mapIndexed { index, emp ->
            val rec = recordsByEmpId[emp.id]
            val daysMap = if (rec != null) {
                val map = mutableMapOf<Int, String>()
                for (dayEntity in rec.days) {
                    if (dayEntity.day in 1..totalDays) {
                        map[dayEntity.day] = dayEntity.hoursText
                    }
                }
                map
            } else {
                emptyMap()
            }
            EmployeeExportRow(
                serialNo = index + 1,
                employeeName = emp.name.uppercase(),
                designation = CalendarUtils.designationShortForm(emp.designationName),
                dailyHours = daysMap,
                advanceAmount = rec?.record?.advanceAmount.orEmpty(),
                hasSavedRecord = rec != null
            )
        }
    }
}
