package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DesignationEntity
import com.example.data.EmployeeWithDetails
import com.example.data.SiteEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TrfDropdownField
import com.example.ui.components.TrfTopBar

@Composable
fun EmployeesScreen(
    sites: List<SiteEntity>,
    designations: List<DesignationEntity>,
    employees: List<EmployeeWithDetails>,
    onAddEmployee: (siteId: Long?, name: String, designationId: Long?, onSuccess: () -> Unit) -> Unit,
    onUpdateEmployee: (
        id: Long,
        siteId: Long?,
        name: String,
        designationId: Long?,
        onSuccess: () -> Unit
    ) -> Unit,
    onGoToAddSite: () -> Unit,
    onBack: () -> Unit,
    showTopBarBack: Boolean = true
) {
    BackHandler(enabled = showTopBarBack) { onBack() }

    var selectedSiteId by remember { mutableStateOf<Long?>(null) }
    var selectedDesignationId by remember { mutableStateOf<Long?>(null) }
    var employeeName by remember { mutableStateOf("") }
    var filterSiteId by remember { mutableStateOf<Long?>(null) } // null = All Sites

    var editingEmployee by remember { mutableStateOf<EmployeeWithDetails?>(null) }
    var editName by remember { mutableStateOf("") }
    var editSiteId by remember { mutableStateOf<Long?>(null) }
    var editDesignationId by remember { mutableStateOf<Long?>(null) }

    // Default dropdown selections when data becomes available
    LaunchedEffect(sites) {
        if (selectedSiteId == null || sites.none { it.id == selectedSiteId }) {
            selectedSiteId = sites.firstOrNull()?.id
        }
    }
    LaunchedEffect(designations) {
        if (selectedDesignationId == null || designations.none { it.id == selectedDesignationId }) {
            selectedDesignationId = designations.firstOrNull()?.id
        }
    }

    val selectedSite = sites.firstOrNull { it.id == selectedSiteId }
    val selectedDesignation = designations.firstOrNull { it.id == selectedDesignationId }
    val filteredEmployees = remember(employees, filterSiteId) {
        if (filterSiteId == null) employees else employees.filter { it.siteId == filterSiteId }
    }

    Scaffold(
        topBar = {
            TrfTopBar(
                title = stringResource(R.string.option_add_employee),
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
                        modifier = Modifier.widthIn(max = 600.dp),
                        action = {
                            Button(onClick = onGoToAddSite) {
                                Text(stringResource(R.string.option_add_site))
                            }
                        }
                    )
                }
            } else {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Add New Student",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TrfDropdownField(
                                label = stringResource(R.string.select_site_label),
                                selectedItem = selectedSite,
                                items = sites,
                                itemLabel = { it.name },
                                onItemSelected = { selectedSiteId = it.id },
                                leadingIcon = Icons.Filled.Domain,
                                testTag = "employee_site_dropdown"
                            )
                            OutlinedTextField(
                                value = employeeName,
                                onValueChange = { employeeName = it },
                                label = { Text(stringResource(R.string.employee_name_label)) },
                                placeholder = { Text(stringResource(R.string.employee_name_hint)) },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("employee_name_input")
                            )
                            TrfDropdownField(
                                label = stringResource(R.string.select_designation_label),
                                selectedItem = selectedDesignation,
                                items = designations,
                                itemLabel = { it.name },
                                onItemSelected = { selectedDesignationId = it.id },
                                leadingIcon = Icons.Filled.Badge,
                                testTag = "employee_designation_dropdown"
                            )
                            Button(
                                onClick = {
                                    onAddEmployee(
                                        selectedSiteId,
                                        employeeName,
                                        selectedDesignationId
                                    ) {
                                        employeeName = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_employee_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.save_employee_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeaderRow(
                    title = stringResource(R.string.existing_employees_title),
                    countText = "${filteredEmployees.size}",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }

            if (sites.size > 1 && employees.isNotEmpty()) {
                item {
                    val filterOptions = listOf<SiteEntity?>(null) + sites
                    val currentFilter = sites.firstOrNull { it.id == filterSiteId }
                    TrfDropdownField(
                        label = "Filter by Class",
                        selectedItem = currentFilter,
                        items = filterOptions,
                        itemLabel = { it?.name ?: "All Classes" },
                        onItemSelected = { filterSiteId = it?.id },
                        leadingIcon = Icons.Filled.Domain,
                        modifier = Modifier.widthIn(max = 600.dp),
                        testTag = "employee_filter_site_dropdown"
                    )
                }
            }

            if (filteredEmployees.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Person,
                        message = stringResource(R.string.no_employees_message),
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            } else {
                items(filteredEmployees, key = { it.id }) { emp ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("employee_item_card_${emp.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = emp.name.trim().take(1).uppercase().ifEmpty { "?" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emp.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${emp.designationName}  •  ${emp.siteName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingEmployee = emp
                                    editName = emp.name
                                    editSiteId = emp.siteId
                                    editDesignationId = emp.designationId
                                },
                                modifier = Modifier.testTag("edit_employee_button_${emp.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingEmployee?.let { emp ->
        AlertDialog(
            onDismissRequest = { editingEmployee = null },
            title = { Text(stringResource(R.string.edit_employee_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(stringResource(R.string.employee_name_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_employee_name_input")
                    )
                    TrfDropdownField(
                        label = stringResource(R.string.select_site_label),
                        selectedItem = sites.firstOrNull { it.id == editSiteId },
                        items = sites,
                        itemLabel = { it.name },
                        onItemSelected = { editSiteId = it.id },
                        testTag = "edit_employee_site_dropdown"
                    )
                    TrfDropdownField(
                        label = stringResource(R.string.select_designation_label),
                        selectedItem = designations.firstOrNull { it.id == editDesignationId },
                        items = designations,
                        itemLabel = { it.name },
                        onItemSelected = { editDesignationId = it.id },
                        testTag = "edit_employee_designation_dropdown"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateEmployee(
                            emp.id,
                            editSiteId,
                            editName,
                            editDesignationId
                        ) {
                            editingEmployee = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_edit_employee_button")
                ) {
                    Text(stringResource(R.string.action_update))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editingEmployee = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
