package com.example.excel

import com.example.data.EmployeeExportRow
import com.example.util.CalendarUtils
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Zero-dependency, standards-compliant OOXML (.xlsx) generator for
 * School Attendance monthly register layout.
 *
 * Works reliably on all Android API levels (24+) with no Apache POI / StAX issues.
 */
object ExcelGenerator {

    const val MIME_TYPE_XLSX =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private const val TOTAL_COLUMNS = 36 // A..AJ
    private const val COL_S_NO = 1       // A
    private const val COL_NAME = 2       // B
    private const val COL_DES = 3        // C
    private const val COL_DAY_START = 4  // D (Day 1)
    private const val COL_DAY_END = 34   // AH (Day 31)
    private const val COL_DUTY_DAYS = 35 // AI
    private const val COL_ADVANCE = 36   // AJ

    private const val ROW_TITLE = 1
    private const val ROW_SPACER = 2
    private const val ROW_HEADER = 3
    private const val ROW_DATA_START = 4

    fun generateToFile(
        outputFile: File,
        siteName: String,
        year: Int,
        month: Int,
        rows: List<EmployeeExportRow>
    ): File {
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            BufferedOutputStream(fos).use { bos ->
                generateToStream(bos, siteName, year, month, rows)
            }
        }
        return outputFile
    }

    fun generateToStream(
        outputStream: OutputStream,
        siteName: String,
        year: Int,
        month: Int,
        rows: List<EmployeeExportRow>
    ) {
        val monthName = CalendarUtils.monthName(month)
        val sheetName = buildSafeSheetName("$monthName $year")
        val sharedStrings = SharedStringTable()
        val sheetXml = buildSheetXml(siteName, year, month, rows, sharedStrings)
        val nowIso = isoTimestampUtc()

        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml())
            writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zip, "docProps/core.xml", buildCorePropsXml(siteName, monthName, year, nowIso))
            writeZipEntry(zip, "docProps/app.xml", buildAppPropsXml(sheetName))
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheetName))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            writeZipEntry(zip, "xl/sharedStrings.xml", sharedStrings.toXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zip.putNextEntry(entry)
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(
        siteName: String,
        year: Int,
        month: Int,
        rows: List<EmployeeExportRow>,
        sst: SharedStringTable
    ): String {
        val daysInMonth = CalendarUtils.daysInMonth(year, month)
        val monthUpper = CalendarUtils.monthName(month).uppercase(Locale.US)
        val siteClean = siteName.trim().uppercase(Locale.US)
        val lastColRef = columnLetter(TOTAL_COLUMNS)
        val lastRowNum = ROW_DATA_START + rows.size // includes Totals row
        val lastDataRowNum = if (rows.isEmpty()) ROW_DATA_START else ROW_DATA_START + rows.size - 1

        val sb = StringBuilder(16384)
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append(
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">"""
        )

        // Dimension
        sb.append("""<dimension ref="A1:${lastColRef}$lastRowNum"/>""")

        // Sheet view with freeze panes below header row (row 3) and after Des. (col C)
        sb.append("""<sheetViews><sheetView tabSelected="1" workbookViewId="0">""")
        sb.append("""<pane xSplit="3" ySplit="3" topLeftCell="D4" activePane="bottomRight" state="frozen"/>""")
        sb.append("""</sheetView></sheetViews>""")

        sb.append("""<sheetFormatPr defaultRowHeight="21"/>""")

        // Column widths matching reference image proportions
        sb.append("<cols>")
        sb.append("""<col min="1" max="1" width="6.2" customWidth="1"/>""")     // S. No
        sb.append("""<col min="2" max="2" width="24.5" customWidth="1"/>""")    // NAME OF EMP.
        sb.append("""<col min="3" max="3" width="15.0" customWidth="1"/>""")    // Des.
        sb.append("""<col min="4" max="34" width="4.8" customWidth="1"/>""")    // 1..31
        sb.append("""<col min="35" max="35" width="9.8" customWidth="1"/>""")   // Duty Days
        sb.append("""<col min="36" max="36" width="12.5" customWidth="1"/>""")  // ADVANCE
        sb.append("</cols>")

        sb.append("<sheetData>")

        // Row 1: Class Code & Month/Year only (no company/firm name)
        sb.append("""<row r="$ROW_TITLE" ht="28" customHeight="1">""")
        val titleText = "CLASS: $siteClean   |   $monthUpper $year"
        val titleIdx = sst.add(titleText)
        appendStringCell(sb, colRef(1, ROW_TITLE), titleIdx, style = 1)
        for (c in 2..TOTAL_COLUMNS) {
            appendBlankCell(sb, colRef(c, ROW_TITLE), style = 1)
        }
        sb.append("</row>")

        // Row 2: Thin spacer row
        sb.append("""<row r="$ROW_SPACER" ht="8" customHeight="1"/>""")

        // Row 4: Table Column Headers (exact match to reference image)
        sb.append("""<row r="$ROW_HEADER" ht="34" customHeight="1">""")
        appendStringCell(sb, colRef(COL_S_NO, ROW_HEADER), sst.add("S.\nNo"), style = 3)
        appendStringCell(sb, colRef(COL_NAME, ROW_HEADER), sst.add("NAME OF EMP."), style = 3)
        appendStringCell(sb, colRef(COL_DES, ROW_HEADER), sst.add("Des."), style = 3)

        for (day in 1..31) {
            val colIdx = COL_DAY_START + (day - 1)
            val isSun = CalendarUtils.isSunday(year, month, day)
            val style = if (isSun) 4 else 5
            appendNumericCell(sb, colRef(colIdx, ROW_HEADER), day.toString(), style = style)
        }

        appendStringCell(sb, colRef(COL_DUTY_DAYS, ROW_HEADER), sst.add("Total\nPresent"), style = 3)
        appendStringCell(sb, colRef(COL_ADVANCE, ROW_HEADER), sst.add("FEE\nDEPOSIT"), style = 3)
        sb.append("</row>")

        // Student / Staff Data Rows
        var grandTotalDutyDays = 0.0
        var grandTotalAdvance = 0.0

        rows.forEachIndexed { idx, row ->
            val r = ROW_DATA_START + idx
            sb.append("""<row r="$r" ht="24" customHeight="1">""")

            // S. No
            appendNumericCell(sb, colRef(COL_S_NO, r), row.serialNo.toString(), style = 7)
            // NAME OF EMP.
            appendStringCell(sb, colRef(COL_NAME, r), sst.add(row.employeeName), style = 6)
            // Des. (short form STU / MON / HB / HG)
            appendStringCell(sb, colRef(COL_DES, r), sst.add(row.designation), style = 7)

            // Days 1..31
            var totalPresent = 0.0
            for (day in 1..31) {
                val colIdx = COL_DAY_START + (day - 1)
                val ref = colRef(colIdx, r)
                if (day > daysInMonth) {
                    // Invalid calendar date stays blank
                    appendBlankCell(sb, ref, style = 7)
                } else {
                    val raw = row.dailyHours[day].orEmpty().trim()
                    if (raw.isNotEmpty()) {
                        totalPresent += CalendarUtils.attendancePresentWeight(raw)
                        appendStringCell(sb, ref, sst.add(raw.uppercase(Locale.US)), style = 7)
                    } else {
                        appendBlankCell(sb, ref, style = 7)
                    }
                }
            }

            grandTotalDutyDays += totalPresent

            // Total Present formula (COUNTIF counts P=1, H=0.5, HD=0.5) + exact cached value
            val startRef = colRef(COL_DAY_START, r)
            val endRef = colRef(COL_DAY_END, r)
            val presentFormula =
                "COUNTIF($startRef:$endRef,&quot;P&quot;)+(COUNTIF($startRef:$endRef,&quot;H&quot;)+COUNTIF($startRef:$endRef,&quot;HD&quot;))*0.5"
            appendFormulaNumericCell(
                sb = sb,
                ref = colRef(COL_DUTY_DAYS, r),
                formula = presentFormula,
                cachedValue = CalendarUtils.formatTotalPresent(totalPresent),
                style = 8
            )

            // Fee Deposit
            val advNum = CalendarUtils.parseAdvanceOrNull(row.advanceAmount)
            if (advNum != null) {
                grandTotalAdvance += advNum
                appendNumericCell(sb, colRef(COL_ADVANCE, r), formatXmlNumber(advNum), style = 7)
            } else {
                appendBlankCell(sb, colRef(COL_ADVANCE, r), style = 7)
            }

            sb.append("</row>")
        }

        // Bottom Totals row
        val totalsRow = ROW_DATA_START + rows.size
        sb.append("""<row r="$totalsRow" ht="24" customHeight="1">""")
        for (c in 1 until COL_DAY_START) {
            if (c == COL_NAME) {
                appendStringCell(sb, colRef(c, totalsRow), sst.add("TOTAL"), style = 9)
            } else {
                appendBlankCell(sb, colRef(c, totalsRow), style = 9)
            }
        }
        for (c in COL_DAY_START..COL_DAY_END) {
            appendBlankCell(sb, colRef(c, totalsRow), style = 9)
        }
        if (rows.isNotEmpty()) {
            val dutyRange = "${colRef(COL_DUTY_DAYS, ROW_DATA_START)}:${colRef(COL_DUTY_DAYS, lastDataRowNum)}"
            appendFormulaNumericCell(
                sb = sb,
                ref = colRef(COL_DUTY_DAYS, totalsRow),
                formula = "SUM($dutyRange)",
                cachedValue = String.format(Locale.US, "%.4f", grandTotalDutyDays),
                style = 10
            )
            val advRange = "${colRef(COL_ADVANCE, ROW_DATA_START)}:${colRef(COL_ADVANCE, lastDataRowNum)}"
            appendFormulaNumericCell(
                sb = sb,
                ref = colRef(COL_ADVANCE, totalsRow),
                formula = "SUM($advRange)",
                cachedValue = formatXmlNumber(grandTotalAdvance),
                style = 11
            )
        } else {
            appendNumericCell(sb, colRef(COL_DUTY_DAYS, totalsRow), "0", style = 10)
            appendNumericCell(sb, colRef(COL_ADVANCE, totalsRow), "0", style = 11)
        }
        sb.append("</row>")

        sb.append("</sheetData>")

        // Merged cells for Class & Month title banner
        sb.append("""<mergeCells count="1">""")
        sb.append("""<mergeCell ref="A$ROW_TITLE:${lastColRef}$ROW_TITLE"/>""")
        sb.append("</mergeCells>")

        // Page margins & Landscape fit-to-1-page-wide setup for clean printing/PDF viewing
        sb.append(
            """<pageMargins left="0.25" right="0.25" top="0.4" bottom="0.4" header="0.2" footer="0.2"/>"""
        )
        sb.append(
            """<pageSetup paperSize="9" orientation="landscape" fitToWidth="1" fitToHeight="0"/>"""
        )
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun appendStringCell(sb: StringBuilder, ref: String, sharedIndex: Int, style: Int) {
        sb.append("""<c r="$ref" s="$style" t="s"><v>$sharedIndex</v></c>""")
    }

    private fun appendNumericCell(sb: StringBuilder, ref: String, numericText: String, style: Int) {
        sb.append("""<c r="$ref" s="$style"><v>$numericText</v></c>""")
    }

    private fun appendFormulaNumericCell(
        sb: StringBuilder,
        ref: String,
        formula: String,
        cachedValue: String,
        style: Int
    ) {
        sb.append("""<c r="$ref" s="$style"><f>$formula</f><v>$cachedValue</v></c>""")
    }

    private fun appendBlankCell(sb: StringBuilder, ref: String, style: Int) {
        sb.append("""<c r="$ref" s="$style"/>""")
    }

    private fun formatXmlNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }

    private fun colRef(colIndex1Based: Int, rowIndex1Based: Int): String {
        return "${columnLetter(colIndex1Based)}$rowIndex1Based"
    }

    fun columnLetter(colIndex1Based: Int): String {
        var n = colIndex1Based
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun buildSafeSheetName(raw: String): String {
        val cleaned = raw
            .replace(Regex("""[\\/?*\[\]:]"""), " ")
            .trim()
            .ifEmpty { "Attendance" }
        return if (cleaned.length > 31) cleaned.substring(0, 31) else cleaned
    }

    private fun isoTimestampUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\n', '\r', '\t' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private class SharedStringTable {
        private val indexMap = LinkedHashMap<String, Int>()
        private val items = mutableListOf<String>()
        private var totalCount = 0

        fun add(text: String): Int {
            totalCount++
            val existing = indexMap[text]
            if (existing != null) return existing
            val idx = items.size
            items.add(text)
            indexMap[text] = idx
            return idx
        }

        fun toXml(): String {
            val sb = StringBuilder(items.size * 32 + 160)
            sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sb.append(
                """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                    """count="$totalCount" uniqueCount="${items.size}">"""
            )
            for (item in items) {
                val escaped = escapeXml(item)
                val needsPreserve = item.startsWith(" ") || item.endsWith(" ") || item.contains('\n')
                if (needsPreserve) {
                    sb.append("""<si><t xml:space="preserve">$escaped</t></si>""")
                } else {
                    sb.append("""<si><t>$escaped</t></si>""")
                }
            }
            sb.append("</sst>")
            return sb.toString()
        }
    }

    private fun buildContentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
  <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
  <Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
</Types>"""

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

    private fun buildCorePropsXml(
        siteName: String,
        monthName: String,
        year: Int,
        nowIso: String
    ): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
  xmlns:dc="http://purl.org/dc/elements/1.1/"
  xmlns:dcterms="http://purl.org/dc/terms/"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>${escapeXml("$siteName Attendance - $monthName $year")}</dc:title>
  <dc:creator>School Attendance</dc:creator>
  <dcterms:created xsi:type="dcterms:W3CDTF">$nowIso</dcterms:created>
  <dcterms:modified xsi:type="dcterms:W3CDTF">$nowIso</dcterms:modified>
</cp:coreProperties>"""

    private fun buildAppPropsXml(sheetName: String): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"
  xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
  <Application>School Attendance</Application>
  <HeadingPairs>
    <vt:vector size="2" baseType="variant">
      <vt:variant><vt:lpstr>Worksheets</vt:lpstr></vt:variant>
      <vt:variant><vt:i4>1</vt:i4></vt:variant>
    </vt:vector>
  </HeadingPairs>
  <TitlesOfParts>
    <vt:vector size="1" baseType="lpstr">
      <vt:lpstr>${escapeXml(sheetName)}</vt:lpstr>
    </vt:vector>
  </TitlesOfParts>
</Properties>"""

    private fun buildWorkbookXml(sheetName: String): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
  xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
  <calcPr fullCalcOnLoad="1"/>
</workbook>"""

    private fun buildWorkbookRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>"""

    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="0.0"/>
  </numFmts>
  <fonts count="5">
    <font><sz val="11"/><color rgb="FF000000"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF000000"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF000000"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF000000"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF111827"/><name val="Calibri"/></font>
  </fonts>
  <fills count="6">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEAEAEA"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD9D9D9"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEFEFEF"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF3F4F6"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FF000000"/></left>
      <right style="thin"><color rgb="FF000000"/></right>
      <top style="thin"><color rgb="FF000000"/></top>
      <bottom style="thin"><color rgb="FF000000"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="12">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="4" fillId="5" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
  <cellStyles count="1">
    <cellStyle name="Normal" xfId="0" builtinId="0"/>
  </cellStyles>
</styleSheet>"""
}
