package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "sites",
    indices = [Index(value = ["name"], unique = true)]
)
data class SiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String
)

@Entity(
    tableName = "designations",
    indices = [Index(value = ["name"], unique = true)]
)
data class DesignationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String
)

@Entity(
    tableName = "employees",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["site_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = DesignationEntity::class,
            parentColumns = ["id"],
            childColumns = ["designation_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["site_id"]), Index(value = ["designation_id"])]
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "site_id") val siteId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "designation_id") val designationId: Long
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["site_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employee_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["employee_id", "year", "month"], unique = true),
        Index(value = ["site_id", "year", "month"])
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "site_id") val siteId: Long,
    @ColumnInfo(name = "employee_id") val employeeId: Long,
    @ColumnInfo(name = "year") val year: Int,
    @ColumnInfo(name = "month") val month: Int,
    @ColumnInfo(name = "advance_amount") val advanceAmount: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_days",
    primaryKeys = ["record_id", "day"],
    foreignKeys = [
        ForeignKey(
            entity = AttendanceRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["record_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["record_id"])]
)
data class AttendanceDayEntity(
    @ColumnInfo(name = "record_id") val recordId: Long,
    @ColumnInfo(name = "day") val day: Int,
    @ColumnInfo(name = "hours_text") val hoursText: String
)

data class EmployeeWithDetails(
    val id: Long,
    @ColumnInfo(name = "site_id") val siteId: Long,
    @ColumnInfo(name = "site_name") val siteName: String,
    val name: String,
    @ColumnInfo(name = "designation_id") val designationId: Long,
    @ColumnInfo(name = "designation_name") val designationName: String
)

data class SiteWithCount(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "employee_count") val employeeCount: Int
)

data class DesignationWithCount(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "employee_count") val employeeCount: Int
)

data class AttendanceRecordWithDays(
    @Embedded val record: AttendanceRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "record_id"
    )
    val days: List<AttendanceDayEntity>
)

data class EmployeeExportRow(
    val serialNo: Int,
    val employeeName: String,
    val designation: String,
    val dailyHours: Map<Int, String>,
    val advanceAmount: String,
    val hasSavedRecord: Boolean
)
