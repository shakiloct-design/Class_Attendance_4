package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EmployeeExportRow
import com.example.data.SiteEntity
import com.example.ui.ExportUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrfDropdownField
import com.example.ui.components.TrfTopBar
import com.example.ui.theme.ActionEmerald
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.EmeraldWash
import com.example.ui.theme.RobotoMonoFamily
import com.example.ui.theme.SundayTint
import com.example.util.CalendarUtils

@Composable
fun ExportExcelScreen(
    sites: List<SiteEntity>,
    state: ExportUiState,
    onSelectSite: (Long) -> Unit,
    onSelectMonthYear: (month: Int, year: Int) -> Unit,
    onExportAndShare: () -> Unit,
    onGoToAddSite: () -> Unit,
    onBack: () -> Unit,
    showTopBarBack: Boolean = true
) {
    BackHandler(enabled = showTopBarBack) { onBack() }

    val selectedSite = sites.firstOrNull { it.id == state.selectedSiteId }
    val monthOptions = remember { (1..12).toList() }
    val yearOptions = remember { CalendarUtils.yearOptions() }
    val fileName = remember(selectedSite, state.selectedMonth, state.selectedYear) {
        selectedSite?.let {
            CalendarUtils.formatExcelFileName(it.name, state.selectedMonth, state.selectedYear)
        } ?: "SchoolAttendance_Class_${CalendarUtils.monthName(state.selectedMonth)}_${state.selectedYear}.xlsx"
    }
    val savedCount = remember(state.previewRows) {
        state.previewRows.count { it.hasSavedRecord }
    }

    Scaffold(
        topBar = {
            TrfTopBar(
                title = stringResource(R.string.option_export_excel),
                subtitle = stringResource(R.string.company_short),
                showBack = showTopBarBack,
                onBack = onBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (sites.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Domain,
                        message = stringResource(R.string.prereq_sites_missing),
                        modifier = Modifier.widthIn(max = 680.dp),
                        action = {
                            Button(onClick = onGoToAddSite) {
                                Text(stringResource(R.string.option_add_site))
                            }
                        }
                    )
                }
                return@LazyColumn
            }

            // Selection Card: 1. Site, 2. Month, 3. Year
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TrfDropdownField(
                            label = "1. ${stringResource(R.string.select_site_label)}",
                            selectedItem = selectedSite,
                            items = sites,
                            itemLabel = { it.name },
                            onItemSelected = { onSelectSite(it.id) },
                            leadingIcon = Icons.Filled.Domain,
                            testTag = "export_site_dropdown"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TrfDropdownField(
                                label = "2. ${stringResource(R.string.select_month_label)}",
                                selectedItem = state.selectedMonth,
                                items = monthOptions,
                                itemLabel = { CalendarUtils.monthName(it) },
                                onItemSelected = { onSelectMonthYear(it, state.selectedYear) },
                                modifier = Modifier.weight(1.3f),
                                testTag = "export_month_dropdown"
                            )
                            TrfDropdownField(
                                label = "3. ${stringResource(R.string.select_year_label)}",
                                selectedItem = state.selectedYear,
                                items = yearOptions,
                                itemLabel = { it.toString() },
                                onItemSelected = { onSelectMonthYear(state.selectedMonth, it) },
                                modifier = Modifier.weight(0.9f),
                                testTag = "export_year_dropdown"
                            )
                        }
                    }
                }
            }

            // Output File Info + Export Button
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldWash.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = EmeraldText,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.export_file_name_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldText.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = fileName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = RobotoMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldText,
                                    modifier = Modifier.testTag("export_file_name_text")
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${state.previewRows.size} names  •  $savedCount with saved attendance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldText.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Button(
                            onClick = onExportAndShare,
                            enabled = !state.isExporting && state.previewRows.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionEmerald
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("export_excel_button")
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "4. ${stringResource(R.string.export_excel_button)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Opens Android Share menu with the real .xlsx Excel attachment so you can pick WhatsApp and send directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Excel Sheet Preview matching the user's reference image
            item {
                if (state.isLoadingPreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (state.previewRows.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.TableChart,
                        message = stringResource(R.string.export_error_no_employees),
                        modifier = Modifier.widthIn(max = 680.dp)
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.export_preview_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scroll sideways to check all 31 date columns, Total Present & Fee Deposit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            ExcelPreviewTable(
                                siteName = selectedSite?.name.orEmpty(),
                                year = state.selectedYear,
                                month = state.selectedMonth,
                                rows = state.previewRows
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.export_legend_sunday),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExcelPreviewTable(
    siteName: String,
    year: Int,
    month: Int,
    rows: List<EmployeeExportRow>
) {
    val hScroll = rememberScrollState()
    val daysInMonth = CalendarUtils.daysInMonth(year, month)
    val monthUpper = CalendarUtils.monthName(month).uppercase()

    val headerGrey = Color(0xFFD9D9D9)
    val weekdayGrey = Color(0xFFEFEFEF)
    val borderColor = Color(0xFF333333)
    val textColor = Color(0xFF111111)

    val wSNo = 38.dp
    val wName = 128.dp
    val wDes = 80.dp
    val wDay = 28.dp
    val wDuty = 58.dp
    val wAdv = 72.dp
    val totalWidth = wSNo + wName + wDes + (wDay * 31) + wDuty + wAdv

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(hScroll)
            .border(1.dp, borderColor)
    ) {
        // Title Banner
        Box(
            modifier = Modifier
                .width(totalWidth)
                .background(Color(0xFFEAEAEA))
                .border(0.5.dp, borderColor)
                .padding(vertical = 6.dp, horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "CLASS: ${siteName.uppercase()}   |   $monthUpper $year",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        // Header Row matching reference image
        Row(modifier = Modifier.height(34.dp)) {
            PreviewCell("S.\nNo", wSNo, headerGrey, borderColor, textColor, bold = true)
            PreviewCell("NAME OF EMP.", wName, headerGrey, borderColor, textColor, bold = true)
            PreviewCell("Des.", wDes, headerGrey, borderColor, textColor, bold = true)
            for (d in 1..31) {
                val isSun = CalendarUtils.isSunday(year, month, d)
                PreviewCell(
                    text = d.toString(),
                    width = wDay,
                    bg = if (isSun) headerGrey else weekdayGrey,
                    border = borderColor,
                    textColor = textColor,
                    bold = true
                )
            }
            PreviewCell("Total\nPresent", wDuty, headerGrey, borderColor, textColor, bold = true)
            PreviewCell("FEE\nDEPOSIT", wAdv, headerGrey, borderColor, textColor, bold = true)
        }

        // Student / Staff Data Rows
        rows.forEach { row ->
            val totalPresent = CalendarUtils.computeTotalPresent(row.dailyHours, daysInMonth)
            Row(modifier = Modifier.height(26.dp)) {
                PreviewCell(row.serialNo.toString(), wSNo, Color.White, borderColor, textColor)
                PreviewCell(
                    row.employeeName,
                    wName,
                    Color.White,
                    borderColor,
                    textColor,
                    alignStart = true
                )
                PreviewCell(row.designation, wDes, Color.White, borderColor, textColor)
                for (d in 1..31) {
                    val cellText = if (d > daysInMonth) "" else row.dailyHours[d].orEmpty().uppercase()
                    PreviewCell(cellText, wDay, Color.White, borderColor, textColor)
                }
                PreviewCell(
                    CalendarUtils.formatTotalPresent(totalPresent),
                    wDuty,
                    Color.White,
                    borderColor,
                    textColor
                )
                PreviewCell(row.advanceAmount, wAdv, Color.White, borderColor, textColor)
            }
        }
    }
}

@Composable
private fun PreviewCell(
    text: String,
    width: Dp,
    bg: Color,
    border: Color,
    textColor: Color,
    bold: Boolean = false,
    alignStart: Boolean = false
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxSize()
            .background(bg)
            .border(0.5.dp, border)
            .padding(horizontal = if (alignStart) 5.dp else 1.dp),
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontFamily = if (bold) null else RobotoMonoFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
