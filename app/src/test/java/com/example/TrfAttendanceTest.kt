package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.AttendanceRepository
import com.example.data.EmployeeExportRow
import com.example.data.SaveResult
import com.example.excel.ExcelGenerator
import com.example.excel.ExcelShareHelper
import com.example.util.CalendarUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrfAttendanceTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: AttendanceRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AttendanceRepository(
            siteDao = db.siteDao(),
            designationDao = db.designationDao(),
            employeeDao = db.employeeDao(),
            attendanceDao = db.attendanceDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `calendar days and leap year handling are accurate`() {
        assertEquals(28, CalendarUtils.daysInMonth(2026, 2))
        assertEquals(29, CalendarUtils.daysInMonth(2024, 2))
        assertEquals(29, CalendarUtils.daysInMonth(2028, 2))
        assertEquals(30, CalendarUtils.daysInMonth(2026, 4))
        assertEquals(31, CalendarUtils.daysInMonth(2026, 12))
    }

    @Test
    fun `filename format matches SchoolAttendance_ClassName_Month_Year xlsx`() {
        assertEquals(
            "SchoolAttendance_Class_10_A_December_2026.xlsx",
            CalendarUtils.formatExcelFileName("Class 10 A", 12, 2026)
        )
        assertEquals(
            "SchoolAttendance_Grade_5_B_February_2026.xlsx",
            CalendarUtils.formatExcelFileName("Grade 5 / B", 2, 2026)
        )
    }

    @Test
    fun `fixed designations and short forms match Excel specification`() = runTest {
        repo.ensureFixedDesignations()
        val designations = repo.allDesignations.first().map { it.name }.toSet()
        assertEquals(setOf("Student", "Monitor", "Head Boy", "Head Girl"), designations)

        assertEquals("STU", CalendarUtils.designationShortForm("Student"))
        assertEquals("MON", CalendarUtils.designationShortForm("Monitor"))
        assertEquals("HB", CalendarUtils.designationShortForm("Head Boy"))
        assertEquals("HG", CalendarUtils.designationShortForm("Head Girl"))
    }

    @Test
    fun `half month fill helpers set exact ranges`() {
        val firstHalf = CalendarUtils.halfMonthPresentMap(2026, 12, firstHalf = true)
        assertEquals(31, firstHalf.size)
        assertTrue((1..15).all { firstHalf[it] == "P" })
        assertTrue((16..31).all { firstHalf[it] == "" })

        val secondHalf = CalendarUtils.halfMonthPresentMap(2026, 12, firstHalf = false)
        assertEquals(31, secondHalf.size)
        assertTrue((1..15).all { secondHalf[it] == "" })
        assertTrue((16..31).all { secondHalf[it] == "P" })

        val blank = CalendarUtils.blankMonthMap(2026, 2)
        assertEquals(28, blank.size)
        assertTrue((1..28).all { blank[it] == "" })
    }

    @Test
    fun `new month fills all valid days with P and reopening preserves saved values`() = runTest {
        repo.ensureFixedDesignations()
        val designations = repo.allDesignations.first()
        val stuId = designations.first { it.name == "Student" }.id
        val monId = designations.first { it.name == "Monitor" }.id

        val siteRes = repo.addSite("Class 1-A") as SaveResult.Success
        val empRes = repo.addEmployee(siteRes.id, "Rakesh", stuId) as SaveResult.Success
        val emp2Res = repo.addEmployee(siteRes.id, "Rahul", monId) as SaveResult.Success

        // First open of Feb 2026 (28 valid days): auto-filled with "P"
        val firstLoad = repo.loadAttendance(empRes.id, 2026, 2)
        assertFalse(firstLoad.isExistingRecord)
        assertEquals(28, firstLoad.daysMap.size)
        assertTrue((1..28).all { firstLoad.daysMap[it] == "P" })
        assertEquals(28.0, CalendarUtils.computeTotalPresent(firstLoad.daysMap, 28), 0.001)
        assertEquals("28", CalendarUtils.formatTotalPresent(28.0))

        // Edit day 4 to blank, day 5 to H, day 6 to A, day 7 to custom "CL", fee deposit to 2500
        val edited = firstLoad.daysMap.toMutableMap().apply {
            this[4] = ""
            this[5] = "H"
            this[6] = "A"
            this[7] = "CL"
        }
        val saveRes = repo.saveAttendance(
            siteId = siteRes.id,
            employeeId = empRes.id,
            year = 2026,
            month = 2,
            advanceAmount = "2500",
            daysMap = edited
        )
        assertTrue(saveRes is SaveResult.Success)

        // Saved employee IDs flow includes empRes.id and NOT emp2Res.id
        val savedIds = repo.observeSavedEmployeeIdsForMonth(2026, 2).first()
        assertTrue(savedIds.contains(empRes.id))
        assertFalse(savedIds.contains(emp2Res.id))

        // Reopen: MUST preserve exact saved values and NOT overwrite with default P
        val reopened = repo.loadAttendance(empRes.id, 2026, 2)
        assertTrue(reopened.isExistingRecord)
        assertEquals("", reopened.daysMap[4])
        assertEquals("H", reopened.daysMap[5])
        assertEquals("A", reopened.daysMap[6])
        assertEquals("CL", reopened.daysMap[7])
        assertEquals("P", reopened.daysMap[1])
        assertEquals("2500", reopened.advanceAmount)

        // Expected Total Present = (24 * 1) + 0.5 = 24.5
        assertEquals(24.5, CalendarUtils.computeTotalPresent(reopened.daysMap, 28), 0.001)
        assertEquals("24.5", CalendarUtils.formatTotalPresent(24.5))

        // Export rows apply short designation forms (STU, MON)
        val exportRows = repo.getExportRowsForSiteMonth(siteRes.id, 2026, 2)
        assertEquals(2, exportRows.size)
        assertEquals("STU", exportRows.first { it.employeeName == "RAKESH" }.designation)
        assertEquals("MON", exportRows.first { it.employeeName == "RAHUL" }.designation)
    }

    @Test
    fun `excel generator creates valid OOXML xlsx with short forms and Total Present formula`() {
        val tempFile = File(context.cacheDir, "test_export.xlsx")
        val rakeshDays = (1..28).associateWith { d ->
            when (d) {
                4, 11, 18 -> ""
                5 -> "H"
                6 -> "A"
                else -> "P"
            }
        }
        val rows = listOf(
            EmployeeExportRow(
                serialNo = 1,
                employeeName = "RAKESH",
                designation = "STU",
                dailyHours = rakeshDays,
                advanceAmount = "2500",
                hasSavedRecord = true
            ),
            EmployeeExportRow(
                serialNo = 2,
                employeeName = "RIHAN & CO",
                designation = "MON",
                dailyHours = emptyMap(),
                advanceAmount = "",
                hasSavedRecord = false
            )
        )

        ExcelGenerator.generateToFile(tempFile, "Park & Tower", 2026, 2, rows)
        assertTrue(tempFile.exists())
        assertTrue(tempFile.length() > 1000)

        val expectedEntries = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "docProps/core.xml",
            "docProps/app.xml",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/sharedStrings.xml",
            "xl/worksheets/sheet1.xml"
        )

        ZipFile(tempFile).use { zip ->
            val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            for (name in expectedEntries) {
                val entry = zip.getEntry(name)
                assertNotNull("Missing ZIP entry: $name", entry)
                zip.getInputStream(entry).use { stream ->
                    val doc = dbf.newDocumentBuilder().parse(stream)
                    assertNotNull(doc.documentElement)
                }
            }

            val sstText = zip.getInputStream(zip.getEntry("xl/sharedStrings.xml"))
                .bufferedReader(Charsets.UTF_8).readText()
            assertFalse(sstText.contains("TRUE ROOTS", ignoreCase = true))
            assertFalse(sstText.contains("TRF", ignoreCase = true))
            assertTrue(sstText.contains("CLASS: PARK &amp; TOWER   |   FEBRUARY 2026"))
            assertTrue(sstText.contains("S.\nNo"))
            assertTrue(sstText.contains("NAME OF EMP."))
            assertTrue(sstText.contains("Des."))
            assertTrue(sstText.contains("Total\nPresent"))
            assertTrue(sstText.contains("FEE\nDEPOSIT"))
            assertTrue(sstText.contains("<t>STU</t>"))
            assertTrue(sstText.contains("<t>MON</t>"))
            assertTrue(sstText.contains("<t>P</t>"))
            assertTrue(sstText.contains("<t>H</t>"))
            assertTrue(sstText.contains("<t>A</t>"))
            assertTrue(sstText.contains("RAKESH"))
            assertTrue(sstText.contains("RIHAN &amp; CO"))

            val coreXml = zip.getInputStream(zip.getEntry("docProps/core.xml"))
                .bufferedReader(Charsets.UTF_8).readText()
            assertFalse(coreXml.contains("True Roots", ignoreCase = true))
            assertTrue(coreXml.contains("<dc:creator>School Attendance</dc:creator>"))

            val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))
                .bufferedReader(Charsets.UTF_8).readText()
            // Row 4 Total Present formula (AI4) = COUNTIF(D4:AH4,"P")+(COUNTIF(D4:AH4,"H")+COUNTIF(D4:AH4,"HD"))*0.5 with cached value 23.5
            assertTrue(
                sheetXml.contains(
                    """<f>COUNTIF(D4:AH4,&quot;P&quot;)+(COUNTIF(D4:AH4,&quot;H&quot;)+COUNTIF(D4:AH4,&quot;HD&quot;))*0.5</f><v>23.5</v>"""
                )
            )
            // Row 5 (unsaved student) has 0 total present
            assertTrue(
                sheetXml.contains(
                    """<f>COUNTIF(D5:AH5,&quot;P&quot;)+(COUNTIF(D5:AH5,&quot;H&quot;)+COUNTIF(D5:AH5,&quot;HD&quot;))*0.5</f><v>0</v>"""
                )
            )
            // Invalid Feb dates 29, 30, 31 (cols AF, AG, AH) must be blank cells (no <v>)
            assertTrue(sheetXml.contains("""<c r="AF4" s="7"/>"""))
            assertTrue(sheetXml.contains("""<c r="AG4" s="7"/>"""))
            assertTrue(sheetXml.contains("""<c r="AH4" s="7"/>"""))
            // Fee Deposit 2500 present in AJ4
            assertTrue(sheetXml.contains("""<c r="AJ4" s="7"><v>2500</v></c>"""))
        }

        // Test Share Intent builder creates FileProvider URI with XLSX MIME type and read permission
        val exportFile = ExcelShareHelper.getExportFile(
            context,
            CalendarUtils.formatExcelFileName("Park Tower", 2, 2026)
        )
        tempFile.copyTo(exportFile, overwrite = true)

        val chooserIntent = ExcelShareHelper.buildShareChooserIntent(
            context = context,
            excelFile = exportFile,
            siteName = "Park Tower",
            month = 2,
            year = 2026
        )
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = chooserIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent!!.action)
        assertEquals(ExcelGenerator.MIME_TYPE_XLSX, targetIntent.type)
        assertTrue((targetIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
        @Suppress("DEPRECATION")
        val streamUri = targetIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(streamUri)
        assertEquals("content", streamUri!!.scheme)
        assertTrue(streamUri.toString().endsWith(".xlsx"))
    }

    @Test
    fun `stream export succeeds cleanly for empty student list`() {
        val out = ByteArrayOutputStream()
        ExcelGenerator.generateToStream(out, "Empty Class", 2026, 5, emptyList())
        assertTrue(out.size() > 500)
    }
}
