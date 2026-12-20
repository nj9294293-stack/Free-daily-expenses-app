package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.model.PaymentMode
import com.example.ui.components.EmptyHisabCard
import com.example.ui.components.ExpenseRowItem
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.DateRangeFilter
import com.example.ui.viewmodel.DayGroup
import com.example.ui.viewmodel.HisabUiState
import com.example.util.InrFormatter

@Composable
fun TimelineScreen(
    state: HisabUiState,
    expandedDates: Set<String>?,
    onSearchChange: (String) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onSelectPaymentFilter: (PaymentMode?) -> Unit,
    onSelectDateRange: (DateRangeFilter) -> Unit,
    onClearFilters: () -> Unit,
    onToggleDateExpanded: (String, List<DayGroup>) -> Unit,
    onExpandAll: (List<DayGroup>) -> Unit,
    onCollapseAll: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onAddExpense: () -> Unit,
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    val filters = state.timelineFilters
    val hasActiveFilter = filters.searchQuery.isNotBlank() ||
        filters.selectedCategoryId != null ||
        filters.selectedPaymentMode != null ||
        filters.dateRange != DateRangeFilter.THIS_MONTH

    val resolvedExpanded = expandedDates ?: if (filters.searchQuery.isNotBlank()) {
        state.timelineGroups.map { it.dateIso }.toSet()
    } else {
        state.timelineGroups.take(2).map { it.dateIso }.toSet()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Instant Search Bar
        item {
            OutlinedTextField(
                value = filters.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        stringResource(R.string.hint_search),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = extras.mutedText
                    )
                },
                trailingIcon = {
                    if (filters.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = extras.mutedText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extras.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timeline_search_input")
            )
        }

        // Date Range & Payment Filter Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DateRangeFilter.entries.forEach { range ->
                        val selected = filters.dateRange == range
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectDateRange(range) },
                            label = { Text(range.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("date_filter_${range.name}")
                        )
                    }
                }

                // Payment Modes + Categories filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMode.entries.forEach { mode ->
                        val selected = filters.selectedPaymentMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPaymentFilter(mode) },
                            label = { Text(mode.shortLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = null,
                                    tint = if (selected) mode.color else extras.mutedText,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mode.color.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("mode_filter_${mode.id}")
                        )
                    }
                    state.categories.forEach { cat ->
                        val selected = filters.selectedCategoryId == cat.id
                        val color = Color(cat.colorHex.toInt())
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategoryFilter(cat.id) },
                            label = { Text(cat.name.substringBefore(" ")) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("cat_filter_${cat.id}")
                        )
                    }
                }
            }
        }

        // Filtered Summary Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = InrFormatter.format(state.timelineFilteredTotal),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "• ${state.timelineFilteredCount} ${if (state.timelineFilteredCount == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = extras.mutedText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasActiveFilter) {
                        TextButton(onClick = onClearFilters, modifier = Modifier.testTag("clear_filters_button")) {
                            Text("Reset")
                        }
                    }
                    if (state.timelineGroups.isNotEmpty()) {
                        val allExpanded = state.timelineGroups.all { resolvedExpanded.contains(it.dateIso) }
                        TextButton(
                            onClick = {
                                if (allExpanded) onCollapseAll() else onExpandAll(state.timelineGroups)
                            }
                        ) {
                            Text(if (allExpanded) "Collapse" else "Expand")
                        }
                    }
                }
            }
        }

        if (state.timelineGroups.isEmpty()) {
            item {
                if (!state.hasAnyExpenses) {
                    EmptyHisabCard(
                        onAddExpense = onAddExpense,
                        onLoadSample = onLoadSample
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extras.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching entries",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try adjusting your search or filter chips.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.mutedText
                            )
                            if (hasActiveFilter) {
                                TextButton(onClick = onClearFilters) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(items = state.timelineGroups, key = { it.dateIso }) { group ->
                val isExpanded = resolvedExpanded.contains(group.dateIso)
                DayAccordionCard(
                    group = group,
                    isExpanded = isExpanded,
                    categoryMap = state.categoryMap,
                    onToggle = { onToggleDateExpanded(group.dateIso, state.timelineGroups) },
                    onEdit = onEditExpense,
                    onDuplicate = onDuplicateExpense,
                    onDelete = onDeleteExpense
                )
            }
        }
    }
}

@Composable
private fun DayAccordionCard(
    group: DayGroup,
    isExpanded: Boolean,
    categoryMap: Map<String, com.example.data.local.CategoryEntity>,
    onToggle: () -> Unit,
    onEdit: (ExpenseEntity) -> Unit,
    onDuplicate: (ExpenseEntity) -> Unit,
    onDelete: (ExpenseEntity) -> Unit
) {
    val extras = HisabThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (extras.isDark) 0.dp else 1.dp,
        shadowElevation = if (extras.isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else extras.cardBorder)
    ) {
        Column {
            // Accordion Header
            Surface(
                onClick = onToggle,
                color = if (isExpanded) extras.emeraldSoft.copy(alpha = 0.55f) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_header_${group.dateIso}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else extras.subtleSurface
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = if (isExpanded) MaterialTheme.colorScheme.primary else extras.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${group.expenses.size} ${if (group.expenses.size == 1) "transaction" else "transactions"}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = extras.mutedText
                            )
                        }
                    }

                    Text(
                        text = InrFormatter.format(group.total),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = if (isExpanded) extras.emeraldStrong else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Expandable Entries
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    group.expenses.forEachIndexed { idx, expense ->
                        ExpenseRowItem(
                            expense = expense,
                            category = categoryMap[expense.categoryId],
                            onEdit = { onEdit(expense) },
                            onDuplicate = { onDuplicate(expense) },
                            onDelete = { onDelete(expense) },
                            showQuickActions = true
                        )
                        if (idx < group.expenses.lastIndex) {
                            HorizontalDivider(
                                color = extras.cardBorder,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
