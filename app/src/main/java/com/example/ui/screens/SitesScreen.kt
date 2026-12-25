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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.SiteWithCount
import com.example.ui.components.CountBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TrfTopBar

@Composable
fun SitesScreen(
    sites: List<SiteWithCount>,
    onAddSite: (String, onSuccess: () -> Unit) -> Unit,
    onUpdateSite: (Long, String, onSuccess: () -> Unit) -> Unit,
    onBack: () -> Unit,
    showTopBarBack: Boolean = true
) {
    BackHandler(enabled = showTopBarBack) { onBack() }

    var newSiteName by remember { mutableStateOf("") }
    var editingSite by remember { mutableStateOf<SiteWithCount?>(null) }
    var editText by remember { mutableStateOf("") }

    // Keep the entry readable while preventing spaces/symbols or long arbitrary names.
    fun classInput(value: String) = value.uppercase().filter {
        it.isDigit() || it == '-' || it in 'A'..'Z'
    }.take(4)

    val submitNewSite = {
        onAddSite(newSiteName) {
            newSiteName = ""
        }
    }

    Scaffold(
        topBar = {
            TrfTopBar(
                title = stringResource(R.string.option_add_site),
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
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Add New Class",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newSiteName,
                            onValueChange = { newSiteName = classInput(it) },
                            label = { Text(stringResource(R.string.site_name_label)) },
                            placeholder = { Text(stringResource(R.string.site_name_hint)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Domain,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitNewSite() }),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("site_name_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = submitNewSite,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_site_submit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.add_site_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeaderRow(
                    title = stringResource(R.string.existing_sites_title),
                    countText = "${sites.size}",
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }

            if (sites.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Domain,
                        message = stringResource(R.string.no_sites_message),
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            } else {
                items(sites, key = { it.id }) { site ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("site_item_card_${site.id}"),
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
                            Icon(
                                imageVector = Icons.Filled.Domain,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = site.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                CountBadge(
                                    text = if (site.employeeCount == 1) {
                                        "1 name"
                                    } else {
                                        "${site.employeeCount} names"
                                    }
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingSite = site
                                    editText = site.name
                                },
                                modifier = Modifier.testTag("edit_site_button_${site.id}")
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

    editingSite?.let { site ->
        AlertDialog(
            onDismissRequest = { editingSite = null },
            title = { Text(stringResource(R.string.edit_site_title)) },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = classInput(it) },
                    label = { Text(stringResource(R.string.site_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_site_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSite(site.id, editText) {
                            editingSite = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_edit_site_button")
                ) {
                    Text(stringResource(R.string.action_update))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSite = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
