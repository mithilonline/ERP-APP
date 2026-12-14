package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.WarmApricotWash

/**
 * Helper to resolve a stored ERPNext Project ID to its user-friendly display label.
 */
fun resolveProjectDisplayName(
    projectId: String?,
    projects: List<ProjectEntity>
): String {
    if (projectId.isNullOrBlank()) return ""
    val match = projects.firstOrNull { it.name.equals(projectId, ignoreCase = true) }
    return match?.displayLabel ?: projectId
}

/**
 * Persistent top bar placing the side menu button right next to the Event/Project multi-select filter.
 * Supports "All Events" as well as single or multiple ERPNext Project selections.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventProjectTopBar(
    projects: List<ProjectEntity>,
    selectedProjectIds: Set<String>,
    isLoading: Boolean,
    onOpenMenu: () -> Unit,
    onApplyFilter: (Set<String>) -> Unit,
    onRefreshProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    val hasFilter = selectedProjectIds.isNotEmpty()
    val selectedSummary = remember(projects, selectedProjectIds) {
        when (selectedProjectIds.size) {
            0 -> "All Events"
            1 -> resolveProjectDisplayName(selectedProjectIds.first(), projects)
            else -> {
                val names = selectedProjectIds.map { resolveProjectDisplayName(it, projects) }
                "${selectedProjectIds.size} Events · ${names.joinToString(", ")}"
            }
        }
    }

    Surface(
        color = PureWhite,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Side menu button right next to the Event selection button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_side_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = PrimarySlateInk
                        )
                    }
                }

                // Multi-select Event / Project filter trigger
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasFilter) WarmApricotWash else PureWhite,
                    border = BorderStroke(
                        width = if (hasFilter) 1.5.dp else 1.dp,
                        color = if (hasFilter) BlazeOrange else CardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable {
                            if (projects.isEmpty() && !isLoading) {
                                onRefreshProjects()
                            }
                            showFilterSheet = true
                        }
                        .testTag("top_event_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (hasFilter) BlazeOrange else WarmApricotWash,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (hasFilter) Icons.Filled.FilterList else Icons.Filled.Event,
                                    contentDescription = stringResource(R.string.cd_select_event),
                                    tint = if (hasFilter) PureWhite else BlazeOrange,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EVENT FILTER · PROJECT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (hasFilter) BurntRust else SecondaryCharcoalInk
                            )
                            Text(
                                text = selectedSummary,
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimarySlateInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selectedProjectIds.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BurntRust
                            ) {
                                Text(
                                    text = "${selectedProjectIds.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_select_event),
                            tint = if (hasFilter) BlazeOrange else SecondaryCharcoalInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Refresh ERPNext Projects button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    IconButton(
                        onClick = onRefreshProjects,
                        enabled = !isLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("refresh_projects_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BlazeOrange
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_projects),
                                tint = BlazeOrange
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = CardBorder)
        }
    }

    if (showFilterSheet) {
        EventFilterBottomSheet(
            projects = projects,
            initialSelectedIds = selectedProjectIds,
            isLoading = isLoading,
            onRefreshProjects = onRefreshProjects,
            onApply = { chosen ->
                onApplyFilter(chosen)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventFilterBottomSheet(
    projects: List<ProjectEntity>,
    initialSelectedIds: Set<String>,
    isLoading: Boolean,
    onRefreshProjects: () -> Unit,
    onApply: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftSelection by remember(initialSelectedIds) {
        mutableStateOf(initialSelectedIds.toSet())
    }
    var search by remember { mutableStateOf("") }

    val filteredProjects = remember(projects, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) projects
        else projects.filter {
            it.displayLabel.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }

    val (selectedFilteredProjects, unselectedFilteredProjects) = remember(filteredProjects, draftSelection) {
        filteredProjects.partition { project ->
            draftSelection.any { it.equals(project.name, ignoreCase = true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Filter by Event (Project)",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimarySlateInk
                    )
                    Text(
                        text = "Choose All Events or pick one or multiple ERPNext Projects, then tap Select.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryCharcoalInk
                    )
                }
                IconButton(
                    onClick = onRefreshProjects,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("sheet_refresh_projects_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = BlazeOrange
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_projects),
                            tint = BlazeOrange
                        )
                    }
                }
            }

            if (projects.size > 4) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search events or project IDs") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotBlank()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // "All Events" option
            val isAllSelected = draftSelection.isEmpty()
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isAllSelected) WarmApricotWash else PureWhite,
                border = BorderStroke(
                    width = if (isAllSelected) 1.5.dp else 1.dp,
                    color = if (isAllSelected) BlazeOrange else CardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { draftSelection = emptySet() }
                    .testTag("event_filter_all_option")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(
                        selected = isAllSelected,
                        onClick = { draftSelection = emptySet() },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BlazeOrange,
                            unselectedColor = SecondaryCharcoalInk
                        )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Events",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimarySlateInk
                        )
                        Text(
                            text = "Show Sales Orders across all events and projects",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCharcoalInk
                        )
                    }
                }
            }

            HorizontalDivider(color = SoftDivider)

            // Scrollable project list constrained with weight(1f, fill = false) so the Select footer
            // stays pinned and visible on every screen height.
            if (isLoading && projects.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = BlazeOrange
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Loading ERPNext Projects…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryCharcoalInk
                    )
                }
            } else if (filteredProjects.isEmpty()) {
                Text(
                    text = if (projects.isEmpty()) {
                        "No projects loaded from ERPNext yet. Tap refresh above."
                    } else {
                        "No events match \"$search\"."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryCharcoalInk,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                val projectListState = rememberLazyListState()
                LazyColumn(
                    state = projectListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 320.dp)
                        .verticalScrollbar(projectListState),
                    contentPadding = PaddingValues(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedFilteredProjects.isNotEmpty()) {
                        item(key = "section_selected_events") {
                            Text(
                                text = "SELECTED (${selectedFilteredProjects.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = BurntRust,
                                modifier = Modifier
                                    .padding(top = 2.dp, bottom = 2.dp)
                                    .testTag("event_filter_selected_header")
                            )
                        }
                        items(selectedFilteredProjects, key = { it.name }) { project ->
                            EventProjectFilterRow(
                                project = project,
                                isChecked = true,
                                onToggle = {
                                    val existing = draftSelection.firstOrNull {
                                        it.equals(project.name, ignoreCase = true)
                                    }
                                    if (existing != null) {
                                        draftSelection = draftSelection - existing
                                    }
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                        if (unselectedFilteredProjects.isNotEmpty()) {
                            item(key = "section_other_events") {
                                Text(
                                    text = "OTHER EVENTS (${unselectedFilteredProjects.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = SecondaryCharcoalInk,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                        }
                    }

                    items(unselectedFilteredProjects, key = { it.name }) { project ->
                        EventProjectFilterRow(
                            project = project,
                            isChecked = false,
                            onToggle = {
                                draftSelection = draftSelection + project.name
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            HorizontalDivider(color = CardBorder)

            // Pinned action bar — always visible to execute the filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        draftSelection = emptySet()
                        onApply(emptySet())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("event_filter_clear_button"),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text("Reset", color = PrimarySlateInk)
                }
                Button(
                    onClick = { onApply(draftSelection) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlazeOrange,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("event_filter_apply_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val label = when (draftSelection.size) {
                        0 -> "Select All Events"
                        1 -> "Select (1 Event)"
                        else -> "Select (${draftSelection.size} Events)"
                    }
                    Text(label, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EventProjectFilterRow(
    project: ProjectEntity,
    isChecked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isChecked) WarmApricotWash else PureWhite,
        border = BorderStroke(
            width = if (isChecked) 1.5.dp else 1.dp,
            color = if (isChecked) BlazeOrange else CardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("event_filter_option_${project.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = BlazeOrange,
                    checkmarkColor = PureWhite
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.displayLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimarySlateInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    if (!project.name.equals(project.displayLabel, ignoreCase = true)) {
                        append(project.name)
                        append(" · ")
                    }
                    append(project.status)
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = SecondaryCharcoalInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Material 3 ExposedDropdownMenu field allowing the user to review or change
 * the linked ERPNext Project (Event) directly on a Sales Order during booking.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDropdownField(
    selectedProjectId: String?,
    activeTopEventId: String?,
    projects: List<ProjectEntity>,
    isLoading: Boolean,
    onSelectProject: (String?) -> Unit,
    onRefreshProjects: () -> Unit,
    modifier: Modifier = Modifier,
    fieldTestTag: String = "booking_project_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = remember(selectedProjectId, projects) {
        if (selectedProjectId.isNullOrBlank()) {
            "None (No Event / Project)"
        } else {
            val match = projects.firstOrNull { it.name.equals(selectedProjectId, ignoreCase = true) }
            if (match != null && !match.name.equals(match.displayLabel, ignoreCase = true)) {
                "${match.displayLabel} (${match.name})"
            } else {
                match?.displayLabel ?: selectedProjectId
            }
        }
    }

    val helperText = when {
        !selectedProjectId.isNullOrBlank() && selectedProjectId.equals(activeTopEventId, ignoreCase = true) ->
            "Auto-filled from top Event filter · Tap dropdown to change"
        !selectedProjectId.isNullOrBlank() ->
            "Linked to ERPNext Project · Tap dropdown to switch"
        else ->
            "Optional · Choose an Event from the ERPNext Project list"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { next ->
            if (next && projects.isEmpty() && !isLoading) {
                onRefreshProjects()
            }
            expanded = next
        },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Event / Project (ERPNext)") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Event,
                    contentDescription = null,
                    tint = if (!selectedProjectId.isNullOrBlank()) {
                        BlazeOrange
                    } else {
                        SecondaryCharcoalInk
                    }
                )
            },
            trailingIcon = {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = BlazeOrange
                    )
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            supportingText = { Text(helperText) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(fieldTestTag)
        )

        val dropdownScrollState = rememberScrollState()
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            scrollState = dropdownScrollState,
            containerColor = PureWhite,
            modifier = Modifier.verticalScrollbar(dropdownScrollState)
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "None (No Event / Project)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimarySlateInk,
                        fontWeight = if (selectedProjectId.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (selectedProjectId.isNullOrBlank()) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        tint = if (selectedProjectId.isNullOrBlank()) BlazeOrange else SecondaryCharcoalInk,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    onSelectProject(null)
                    expanded = false
                },
                modifier = Modifier.testTag("${fieldTestTag}_none")
            )

            if (projects.isEmpty() && !isLoading) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "No projects synced — tap below to refresh",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryCharcoalInk
                        )
                    },
                    enabled = false,
                    onClick = {}
                )
            } else {
                val orderedProjects = remember(projects, selectedProjectId) {
                    if (selectedProjectId.isNullOrBlank()) projects
                    else {
                        val (selected, others) = projects.partition {
                            it.name.equals(selectedProjectId, ignoreCase = true)
                        }
                        selected + others
                    }
                }
                orderedProjects.forEach { project ->
                    val isSelected = project.name.equals(selectedProjectId, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = project.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PrimarySlateInk,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = buildString {
                                    if (!project.name.equals(project.displayLabel, ignoreCase = true)) {
                                        append(project.name)
                                        append(" · ")
                                    }
                                    append(project.status)
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = SecondaryCharcoalInk
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Check else Icons.Filled.Event,
                                contentDescription = null,
                                tint = if (isSelected) BlazeOrange else BurntRust,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            onSelectProject(project.name)
                            expanded = false
                        },
                        modifier = Modifier.testTag("${fieldTestTag}_${project.name}")
                    )
                }
            }

            HorizontalDivider(color = SoftDivider)
            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isLoading) "Refreshing Projects…" else "Refresh ERPNext Projects",
                            style = MaterialTheme.typography.labelLarge,
                            color = BlazeOrange
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = BlazeOrange,
                        modifier = Modifier.size(18.dp)
                    )
                },
                enabled = !isLoading,
                onClick = { onRefreshProjects() }
            )
        }
    }
}
