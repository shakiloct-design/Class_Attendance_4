package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SiteDao {
    @Query("SELECT * FROM sites ORDER BY name COLLATE NOCASE ASC")
    fun observeAllSites(): Flow<List<SiteEntity>>

    @Query(
        """
        SELECT s.id, s.name, COUNT(e.id) AS employee_count
        FROM sites s
        LEFT JOIN employees e ON e.site_id = s.id
        GROUP BY s.id
        ORDER BY s.name COLLATE NOCASE ASC
        """
    )
    fun observeSitesWithCounts(): Flow<List<SiteWithCount>>

    @Query("SELECT * FROM sites WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByName(name: String): SiteEntity?

    @Query("SELECT * FROM sites WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SiteEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(site: SiteEntity): Long

    @Update
    suspend fun update(site: SiteEntity)
}

@Dao
interface DesignationDao {
    @Query("SELECT * FROM designations ORDER BY name COLLATE NOCASE ASC")
    fun observeAllDesignations(): Flow<List<DesignationEntity>>

    @Query(
        """
        SELECT d.id, d.name, COUNT(e.id) AS employee_count
        FROM designations d
        LEFT JOIN employees e ON e.designation_id = d.id
        GROUP BY d.id
        ORDER BY d.id ASC
        """
    )
    fun observeDesignationsWithCounts(): Flow<List<DesignationWithCount>>

    @Query("SELECT COUNT(*) FROM designations")
    suspend fun count(): Int

    @Query("SELECT * FROM designations WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByName(name: String): DesignationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(designation: DesignationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(designations: List<DesignationEntity>)

    @Update
    suspend fun update(designation: DesignationEntity)
}

@Dao
interface EmployeeDao {
    @Query(
        """
        SELECT e.id, e.site_id, s.name AS site_name, e.name, e.designation_id, d.name AS designation_name
        FROM employees e
        INNER JOIN sites s ON s.id = e.site_id
        INNER JOIN designations d ON d.id = e.designation_id
        ORDER BY s.name COLLATE NOCASE ASC, e.name COLLATE NOCASE ASC
        """
    )
    fun observeAllEmployeesWithDetails(): Flow<List<EmployeeWithDetails>>

    @Query(
        """
        SELECT e.id, e.site_id, s.name AS site_name, e.name, e.designation_id, d.name AS designation_name
        FROM employees e
        INNER JOIN sites s ON s.id = e.site_id
        INNER JOIN designations d ON d.id = e.designation_id
        WHERE e.site_id = :siteId
        ORDER BY e.name COLLATE NOCASE ASC
        """
    )
    fun observeEmployeesBySite(siteId: Long): Flow<List<EmployeeWithDetails>>

    @Query(
        """
        SELECT e.id, e.site_id, s.name AS site_name, e.name, e.designation_id, d.name AS designation_name
        FROM employees e
        INNER JOIN sites s ON s.id = e.site_id
        INNER JOIN designations d ON d.id = e.designation_id
        WHERE e.site_id = :siteId
        ORDER BY e.id ASC
        """
    )
    suspend fun getEmployeesBySiteOnce(siteId: Long): List<EmployeeWithDetails>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(employee: EmployeeEntity): Long

    @Update
    suspend fun update(employee: EmployeeEntity)
}

@Dao
interface AttendanceDao {
    @Transaction
    @Query(
        """
        SELECT * FROM attendance_records
        WHERE employee_id = :employeeId AND year = :year AND month = :month
        LIMIT 1
        """
    )
    suspend fun getRecordWithDays(
        employeeId: Long,
        year: Int,
        month: Int
    ): AttendanceRecordWithDays?

    @Transaction
    @Query(
        """
        SELECT * FROM attendance_records
        WHERE year = :year AND month = :month AND employee_id IN (:employeeIds)
        """
    )
    suspend fun getRecordsForEmployees(
        employeeIds: List<Long>,
        year: Int,
        month: Int
    ): List<AttendanceRecordWithDays>

    @Query(
        """
        SELECT * FROM attendance_records
        WHERE year = :year AND month = :month AND site_id = :siteId
        """
    )
    fun observeRecordsForSiteMonth(
        siteId: Long,
        year: Int,
        month: Int
    ): Flow<List<AttendanceRecordEntity>>

    @Query(
        """
        SELECT employee_id FROM attendance_records
        WHERE year = :year AND month = :month
        """
    )
    fun observeSavedEmployeeIdsForMonth(
        year: Int,
        month: Int
    ): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecordHeader(record: AttendanceRecordEntity): Long

    @Query("SELECT id FROM attendance_records WHERE employee_id = :employeeId AND year = :year AND month = :month LIMIT 1")
    suspend fun findRecordId(employeeId: Long, year: Int, month: Int): Long?

    @Query("UPDATE attendance_records SET site_id = :siteId, advance_amount = :advanceAmount, updated_at = :updatedAt WHERE id = :recordId")
    suspend fun updateRecordHeader(recordId: Long, siteId: Long, advanceAmount: String, updatedAt: Long)

    @Query("DELETE FROM attendance_days WHERE record_id = :recordId")
    suspend fun deleteDaysForRecord(recordId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<AttendanceDayEntity>)

    @Transaction
    suspend fun saveMonthlyAttendance(
        siteId: Long,
        employeeId: Long,
        year: Int,
        month: Int,
        advanceAmount: String,
        daysMap: Map<Int, String>
    ): Long {
        val now = System.currentTimeMillis()
        val existingId = findRecordId(employeeId, year, month)
        val recordId = if (existingId != null) {
            updateRecordHeader(existingId, siteId, advanceAmount.trim(), now)
            existingId
        } else {
            upsertRecordHeader(
                AttendanceRecordEntity(
                    siteId = siteId,
                    employeeId = employeeId,
                    year = year,
                    month = month,
                    advanceAmount = advanceAmount.trim(),
                    updatedAt = now
                )
            )
        }
        deleteDaysForRecord(recordId)
        val dayEntities = daysMap.entries
            .sortedBy { it.key }
            .map { (day, hours) ->
                AttendanceDayEntity(
                    recordId = recordId,
                    day = day,
                    hoursText = hours.trim()
                )
            }
        if (dayEntities.isNotEmpty()) {
            insertDays(dayEntities)
        }
        return recordId
    }
}
