package com.example.ui.screens.employee

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.UiState
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeLeadsScreen(
    leadsState: UiState<List<ManagedLead>>,
    onUpdateLead: (
        lead: ManagedLead,
        newStatus: String,
        remarks: String,
        nextFollowUpDate: String,
        contactLogEntry: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("All") }
    var editingLead by remember { mutableStateOf<ManagedLead?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text("Assigned Enquiries & Leads", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                (listOf("All") + LeadStatuses.all).forEach { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text(status) }
                    )
                }
            }
        }

        when (leadsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Enquiries Unavailable",
                    message = leadsState.message
                )
            }
            is UiState.Success -> {
                val leads = leadsState.data.filter { statusFilter == "All" || it.leadStatus == statusFilter }
                if (leads.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.ContactPhone,
                            title = "No Assigned Enquiries",
                            subtitle = "Counselling leads assigned to you by Admin appear here for follow-up."
                        )
                    }
                } else {
                    items(leads, key = { it.id }) { lead ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(lead.studentName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(lead.leadStatus)
                                }
                                Text(
                                    text = "${lead.preferredCourse} • ${lead.preferredCountry}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Phone: ${lead.phone} | Intake: ${lead.intendedIntake.ifBlank { "-" }} | Budget: ${lead.budgetInr.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (lead.nextFollowUpDate.isNotBlank()) {
                                    Text("Next Follow-up: ${lead.nextFollowUpDate}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (lead.followUpRemarks.isNotBlank()) {
                                    Text("Remarks: ${lead.followUpRemarks}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (lead.contactHistory.isNotEmpty()) {
                                    Text("Recent Log: ${lead.contactHistory.last()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                }
                                OutlinedButton(onClick = { editingLead = lead }) {
                                    Text("Update Status & Follow-up")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingLead?.let { target ->
        var newStatus by remember(target.id) { mutableStateOf(target.leadStatus) }
        var statusMenuExpanded by remember { mutableStateOf(false) }
        var remarks by remember(target.id) { mutableStateOf(target.followUpRemarks) }
        var nextDate by remember(target.id) { mutableStateOf(target.nextFollowUpDate) }
        var logEntry by remember(target.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { editingLead = null },
            title = { Text("Update Lead: ${target.studentName}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ExposedDropdownMenuBox(
                        expanded = statusMenuExpanded,
                        onExpandedChange = { statusMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = newStatus,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Lead Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false }
                        ) {
                            LeadStatuses.all.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        newStatus = st
                                        statusMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(nextDate, { nextDate = it }, label = { Text("Next Follow-Up Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Follow-Up Remarks") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(logEntry, { logEntry = it }, label = { Text("Add Contact Log Entry (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateLead(target, newStatus, remarks, nextDate, logEntry)
                        editingLead = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingLead = null }) { Text("Cancel") } }
        )
    }
}
