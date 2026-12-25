package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.EmployeeWithDetails
import com.example.data.SiteEntity
import com.example.ui.AttendanceGridState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrfDropdownField
import com.example.ui.components.TrfTopBar
import com.example.ui.theme.ActionEmerald
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberWash
import com.example.ui.theme.EmeraldText
import com.example.ui.theme.EmeraldWash
import com.example.ui.theme.RobotoMonoFamily
import com.example.ui.theme.SundayTint
import com.example.util.CalendarUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkAttendanceScreen(
    sites: List<SiteEntity>,
    allEmployees: List<EmployeeWithDetails>,
    savedEmployeeIds: Set<Long>,
    state: AttendanceGridState,
    onSelectSite: (Long) -> Unit,
    onSelectEmployee: (Long) -> Unit,
    onSelectMonthYear: (month: Int, year: Int) -> Unit,
    onStepMonth: (Int) -> Unit,
    onOpenDayEditor: (Int) -> Unit,
    onCloseDayEditor: () -> Unit,
    onUpdateDayHours: (day: Int, mark: String) -> Unit,
    onClearAllDays: () -> Unit,
    onFillAllPresent: () -> Unit,
    onFillFirstHalf: () -> Unit,
    onFillSecondHalf: () -> Unit,
    onUpdateAdvance: (String) -> Unit,
    onSaveAttendance: () -> Unit,
    onGoToAddSite: () -> Unit,
    onGoToAddEmployee: () -> Unit,
    onBack: () -> Unit,
    showTopBarBack: Boolean = true
) {
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val feeBringIntoView = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    val guardedAction: (() -> Unit) -> Unit = { action ->
        if (state.hasUnsavedChanges && state.selectedEmployeeId != null && state.isLoaded && state.isExistingRecord) {
            pendingAction = action
        } else {
            action()
        }
    }

    BackHandler(enabled = showTopBarBack) {
        guardedAction(onBack)
    }

    val selectedSite = sites.firstOrNull { it.id == state.selectedSiteId }
    val siteEmployees = remember(allEmployees, state.selectedSiteId) {
        if (state.selectedSiteId == null) emptyList()
        else allEmployees.filter { it.siteId == state.selectedSiteId }
    }
    val selectedEmployee = siteEmployees.firstOrNull { it.id == state.selectedEmployeeId }

    val daysInMonth = remember(state.selectedYear, state.selectedMonth) {
        CalendarUtils.daysInMonth(state.selectedYear, state.selectedMonth)
    }
    val weeks = remember(state.selectedYear, state.selectedMonth) {
        CalendarUtils.monthCalendarWeeks(state.selectedYear, state.selectedMonth)
    }
    val totalPresent by remember(state.daysMap, daysInMonth) {
        derivedStateOf { CalendarUtils.computeTotalPresent(state.daysMap, daysInMonth) }
    }

    val monthOptions = remember { (1..12).toList() }
    val yearOptions = remember { CalendarUtils.yearOptions() }

    Scaffold(
        topBar = {
            TrfTopBar(
                title = stringResource(R.string.option_mark_attendance),
                subtitle = stringResource(R.string.company_short),
                showBack = showTopBarBack,
                onBack = { guardedAction(onBack) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (sites.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Domain,
                        message = stringResource(R.string.prereq_sites_missing),
                        modifier = Modifier.widthIn(max = 620.dp),
                        action = {
                            Button(onClick = onGoToAddSite) {
                                Text(stringResource(R.string.option_add_site))
                            }
                        }
                    )
                }
                return@LazyColumn
            }

            // Steps 1, 2, 3: Selection Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TrfDropdownField(
                            label = "1. ${stringResource(R.string.select_site_label)}",
                            selectedItem = selectedSite,
                            items = sites,
                            itemLabel = { it.name },
                            onItemSelected = { site ->
                                if (site.id != state.selectedSiteId) {
                                    guardedAction { onSelectSite(site.id) }
                                }
                            },
                            leadingIcon = Icons.Filled.Domain,
                            testTag = "attendance_site_dropdown"
                        )

                        TrfDropdownField(
                            label = "2. ${stringResource(R.string.select_employee_label)}",
                            selectedItem = selectedEmployee,
                            items = siteEmployees,
                            itemLabel = { "${it.name} (${it.designationName})" },
                            onItemSelected = { emp ->
                                if (emp.id != state.selectedEmployeeId) {
                                    guardedAction { onSelectEmployee(emp.id) }
                                }
                            },
                            leadingIcon = Icons.Filled.Person,
                            placeholder = if (siteEmployees.isEmpty()) {
                                "No students/staff in this class"
                            } else {
                                "Tap to select student/staff"
                            },
                            enabled = siteEmployees.isNotEmpty(),
                            isItemMarked = { savedEmployeeIds.contains(it.id) },
                            testTag = "attendance_employee_dropdown"
                        )

                        // Step 3: Month & Year Header + Full-width dropdowns so text never truncates
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "3. Month & Year",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { guardedAction { onStepMonth(-1) } },
                                    modifier = Modifier.testTag("attendance_prev_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous month",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { guardedAction { onStepMonth(1) } },
                                    modifier = Modifier.testTag("attendance_next_month_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next month",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TrfDropdownField(
                                label = stringResource(R.string.select_month_label),
                                selectedItem = state.selectedMonth,
                                items = monthOptions,
                                itemLabel = { CalendarUtils.monthName(it) },
                                onItemSelected = { m ->
                                    if (m != state.selectedMonth) {
                                        guardedAction { onSelectMonthYear(m, state.selectedYear) }
                                    }
                                },
                                modifier = Modifier.weight(1.2f),
                                testTag = "attendance_month_dropdown"
                            )
                            TrfDropdownField(
                                label = stringResource(R.string.select_year_label),
                                selectedItem = state.selectedYear,
                                items = yearOptions,
                                itemLabel = { it.toString() },
                                onItemSelected = { y ->
                                    if (y != state.selectedYear) {
                                        guardedAction { onSelectMonthYear(state.selectedMonth, y) }
                                    }
                                },
                                modifier = Modifier.weight(0.95f),
                                testTag = "attendance_year_dropdown"
                            )
                        }
                    }
                }
            }

            if (siteEmployees.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Badge,
                        message = stringResource(R.string.no_employees_for_site),
                        modifier = Modifier.widthIn(max = 620.dp),
                        action = {
                            Button(onClick = onGoToAddEmployee) {
                                Text(stringResource(R.string.option_add_employee))
                            }
                        }
                    )
                }
                return@LazyColumn
            }

            if (selectedEmployee == null || !state.isLoaded) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                return@LazyColumn
            }

            // Compact Total Present summary (no yellow new-month banner, no Total Hours)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.duty_days_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.isExistingRecord) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val badgeBg = if (state.hasUnsavedChanges) AmberWash else EmeraldWash
                                val badgeFg = if (state.hasUnsavedChanges) AmberText else EmeraldText
                                val badgeIcon = if (state.hasUnsavedChanges) Icons.Filled.Info else Icons.Filled.CheckCircle
                                val badgeText = if (state.hasUnsavedChanges) {
                                    stringResource(R.string.status_unsaved_changes)
                                } else {
                                    stringResource(R.string.status_saved_record)
                                }
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = badgeIcon,
                                            contentDescription = null,
                                            tint = badgeFg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeFg,
                                            modifier = Modifier.testTag("attendance_status_badge")
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = CalendarUtils.formatTotalPresent(totalPresent),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = RobotoMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("attendance_total_present")
                        )
                    }
                }
            }

            // Monthly Attendance Grid (4 bulk buttons + clean calendar grid, no step-4 header/hint)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        // 2x2 Quick Bulk Actions
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onClearAllDays,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("make_all_blank_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ClearAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.clear_all_blank_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                OutlinedButton(
                                    onClick = onFillAllPresent,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("fill_all_present_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DoneAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.fill_all_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onFillFirstHalf,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("fill_1_to_15_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.fill_1_to_15_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                OutlinedButton(
                                    onClick = onFillSecondHalf,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("fill_16_to_31_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.fill_16_to_31_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Weekday Header Row (Sunday highlighted grey like Excel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CalendarUtils.WEEKDAY_SHORT_SUN_FIRST.forEachIndexed { idx, dayLabel ->
                                val isSun = idx == 0
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = if (isSun) SundayTint else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayLabel.take(2),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = if (isSun) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Week Rows
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            weeks.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    week.forEachIndexed { colIdx, dayNumber ->
                                        if (dayNumber == null) {
                                            // Blank / invalid calendar date slot
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(64.dp)
                                                    .background(
                                                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                            )
                                        } else {
                                            val value = state.daysMap[dayNumber].orEmpty()
                                            val isSun = colIdx == 0
                                            val isEditing = state.editingDay == dayNumber
                                            DayCell(
                                                day = dayNumber,
                                                hoursText = value,
                                                isSunday = isSun,
                                                isSelected = isEditing,
                                                onClick = { onOpenDayEditor(dayNumber) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fee Deposit + Save Attendance grouped inside BringIntoViewRequester so keyboard never hides them
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .bringIntoViewRequester(feeBringIntoView),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = stringResource(R.string.advance_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = state.advanceAmount,
                                onValueChange = onUpdateAdvance,
                                placeholder = { Text(stringResource(R.string.advance_hint)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.CurrencyRupee,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = RobotoMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusEvent { focusState ->
                                        if (focusState.isFocused) {
                                            coroutineScope.launch {
                                                delay(220)
                                                feeBringIntoView.bringIntoView()
                                            }
                                        }
                                    }
                                    .testTag("attendance_advance_input")
                            )
                        }
                    }

                    Button(
                        onClick = onSaveAttendance,
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ActionEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_attendance_button")
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.save_attendance_button),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // Quick Day Attendance Editor Sheet
    val editingDay = state.editingDay
    if (editingDay != null) {
        val currentText = state.daysMap[editingDay].orEmpty()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseDayEditor,
            sheetState = sheetState
        ) {
            DayEditorSheetContent(
                day = editingDay,
                month = state.selectedMonth,
                year = state.selectedYear,
                daysInMonth = daysInMonth,
                currentValue = currentText,
                onSetValue = { newVal -> onUpdateDayHours(editingDay, newVal) },
                onPrevDay = {
                    if (editingDay > 1) onOpenDayEditor(editingDay - 1)
                },
                onNextDay = {
                    if (editingDay < daysInMonth) onOpenDayEditor(editingDay + 1)
                },
                onClose = onCloseDayEditor
            )
        }
    }

    // Unsaved changes guard dialog
    pendingAction?.let { actionToRun ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(stringResource(R.string.unsaved_dialog_title)) },
            text = { Text(stringResource(R.string.unsaved_dialog_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingAction = null
                        onSaveAttendance()
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingAction = null }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            pendingAction = null
                            actionToRun()
                        }
                    ) {
                        Text(stringResource(R.string.action_discard))
                    }
                }
            }
        )
    }
}

@Composable
private fun DayCell(
    day: Int,
    hoursText: String,
    isSunday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val normalized = hoursText.trim().uppercase()
    val isBlank = normalized.isEmpty()
    val isPresent = normalized == "P"
    val isAbsent = normalized == "A" || normalized == "0"
    val isHalf = normalized == "H" || normalized == "HD" || normalized == "0.5"

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isAbsent -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        isHalf -> AmberWash
        isBlank && isSunday -> SundayTint.copy(alpha = 0.8f)
        isBlank -> MaterialTheme.colorScheme.surface
        isPresent && isSunday -> SundayTint.copy(alpha = 0.55f)
        isPresent -> EmeraldWash.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    }
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isAbsent -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        isHalf -> AmberText.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val valueColor = when {
        isAbsent -> MaterialTheme.colorScheme.error
        isHalf -> AmberText
        isBlank -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        isPresent -> EmeraldText
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag("attendance_day_cell_$day")
            .padding(horizontal = 3.dp, vertical = 3.dp)
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = RobotoMonoFamily,
                fontSize = 10.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopStart)
        )
        Text(
            text = if (isBlank) "–" else normalized,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = RobotoMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    normalized.length >= 4 -> 10.sp
                    normalized.length == 3 -> 12.sp
                    else -> 16.sp
                }
            ),
            maxLines = 1,
            softWrap = false,
            color = valueColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }
}

@Composable
private fun DayEditorSheetContent(
    day: Int,
    month: Int,
    year: Int,
    daysInMonth: Int,
    currentValue: String,
    onSetValue: (String) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onClose: () -> Unit
) {
    var customInput by remember(day, currentValue) { mutableStateOf(currentValue) }
    LaunchedEffect(day, currentValue) {
        customInput = currentValue
    }

    val weekdayIdx = CalendarUtils.dayOfWeekIndex(year, month, day)
    val weekdayName = CalendarUtils.WEEKDAY_SHORT_SUN_FIRST[weekdayIdx]
    val normalizedCurrent = currentValue.trim().uppercase()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.edit_day_title, day),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$weekdayName, ${CalendarUtils.monthName(month)} $year",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.action_close))
            }
        }

        // One-tap presets: P, A, H, Blank
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresetButton(
                title = "P",
                subtitle = "Present",
                selected = normalizedCurrent == "P",
                onClick = { onSetValue("P") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("preset_present")
            )
            PresetButton(
                title = "A",
                subtitle = "Absent",
                selected = normalizedCurrent == "A",
                onClick = { onSetValue("A") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("preset_absent")
            )
            PresetButton(
                title = "H",
                subtitle = "Half Day",
                selected = normalizedCurrent == "H" || normalizedCurrent == "HD",
                onClick = { onSetValue("H") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("preset_half")
            )
            PresetButton(
                title = "–",
                subtitle = "Blank",
                selected = normalizedCurrent.isBlank(),
                onClick = { onSetValue("") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("preset_blank")
            )
        }

        // Custom Alphanumeric Entry Row (full keyboard)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { raw ->
                    customInput = raw.take(6).uppercase()
                },
                label = { Text(stringResource(R.string.custom_hours_label)) },
                placeholder = { Text("e.g. P, A, H, L, CL") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                textStyle = TextStyle(
                    fontFamily = RobotoMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_entry_input")
            )
            Button(
                onClick = { onSetValue(customInput.trim()) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("apply_custom_entry_button")
            ) {
                Text("Set")
            }
        }

        // Easy date-to-date navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrevDay,
                enabled = day > 1,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_prev_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.prev_day))
            }
            Button(
                onClick = onNextDay,
                enabled = day < daysInMonth,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("editor_next_day_button")
            ) {
                Text(stringResource(R.string.next_day))
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PresetButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 0.dp else 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RobotoMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
