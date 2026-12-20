package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.ui.components.BudgetProgressRing
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.EmptyHisabCard
import com.example.ui.components.ExpenseRowItem
import com.example.ui.components.HisabCard
import com.example.ui.components.PaymentSplitBar
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.FrequentExpenseTemplate
import com.example.ui.viewmodel.HisabUiState
import com.example.util.DateUtils
import com.example.util.InrFormatter
import kotlin.math.abs

@Composable
fun DashboardScreen(
    state: HisabUiState,
    onEditBudget: () -> Unit,
    onAddExpense: () -> Unit,
    onLoadSample: () -> Unit,
    onQuickAddTemplate: (FrequentExpenseTemplate) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onNavigateToTimeline: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Executive Hero Summary Card
        item {
            HeroSummaryCard(
                state = state,
                onEditBudget = onEditBudget
            )
        }

        // Empty state CTA when no expenses exist at all
        if (!state.hasAnyExpenses) {
            item {
                EmptyHisabCard(
                    onAddExpense = onAddExpense,
                    onLoadSample = onLoadSample
                )
            }
        } else {
            // Quick Repeat Frequent Strip
            if (state.frequentTemplates.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Quick Repeat",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = extras.mutedText
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.frequentTemplates.forEach { tpl ->
                                val cat = state.categoryMap[tpl.categoryId]
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onQuickAddTemplate(tpl)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extras.cardBorder),
                                    modifier = Modifier.testTag("quick_add_chip_${tpl.categoryId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CategoryIconBadge(category = cat, size = 30.dp, iconSize = 16.dp)
                                        Column {
                                            Text(
                                                text = tpl.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = InrFormatter.format(tpl.amount, showDecimalsIfNeeded = false),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Quick add",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity Card
            if (state.monthExpenses.isNotEmpty()) {
                item {
                    HisabCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent in ${DateUtils.formatShortMonthYear(state.selectedYearMonth)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = onNavigateToTimeline,
                                    modifier = Modifier.testTag("see_timeline_button")
                                ) {
                                    Text("Timeline")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            val recent = state.monthExpenses.take(3)
                            recent.forEachIndexed { idx, expense ->
                                ExpenseRowItem(
                                    expense = expense,
                                    category = state.categoryMap[expense.categoryId],
                                    onEdit = { onEditExpense(expense) },
                                    onDuplicate = { onDuplicateExpense(expense) },
                                    onDelete = { onDeleteExpense(expense) },
                                    showQuickActions = false
                                )
                                if (idx < recent.lastIndex) {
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

            // Category Breakdown Donut Chart Card
            item {
                HisabCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Category Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap any slice or label to inspect",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.mutedText
                                )
                            }
                            TextButton(
                                onClick = onNavigateToAnalytics,
                                modifier = Modifier.testTag("see_analytics_button")
                            ) {
                                Text("Details")
                            }
                        }
                        CategoryDonutChart(
                            slices = state.categoryBreakdown,
                            totalAmount = state.monthTotal,
                            showFullLegend = false
                        )
                    }
                }
            }

            // Daily Spending Trend Card
            item {
                HisabCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Daily Spending Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        DailyTrendBarChart(points = state.dailyTrend)
                    }
                }
            }

            // Payment Mode Split Card
            item {
                HisabCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Payment Mode Split",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PaymentSplitBar(
                            splits = state.paymentBreakdown,
                            totalAmount = state.monthTotal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    state: HisabUiState,
    onEditBudget: () -> Unit
) {
    val extras = HisabThemeExtras.colors
    val isOverBudget = state.budgetRemaining < 0.0
    val prevDelta = if (state.previousMonthTotal > 0.0) {
        ((state.monthTotal - state.previousMonthTotal) / state.previousMonthTotal * 100.0).toInt()
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(extras.heroStart, extras.heroEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateUtils.formatMonthYear(state.selectedYearMonth)} Spend",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = InrFormatter.format(state.monthTotal),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // MoM Comparison badge if available
                    if (prevDelta != null && state.monthTotal > 0.0) {
                        val isHigher = prevDelta > 0
                        val prevLabel = DateUtils.formatShortMonthYear(
                            DateUtils.shiftYearMonth(state.selectedYearMonth, -1)
                        ).substringBefore(" ")
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHigher) {
                                        Icons.AutoMirrored.Rounded.TrendingUp
                                    } else {
                                        Icons.AutoMirrored.Rounded.TrendingDown
                                    },
                                    contentDescription = null,
                                    tint = if (isHigher) Color(0xFFFDE68A) else Color(0xFF6EE7B7),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${abs(prevDelta)}% ${if (isHigher) "more" else "less"} vs $prevLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "${state.monthExpenses.size} recorded ${if (state.monthExpenses.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                BudgetProgressRing(progress = state.budgetProgress, size = 86.dp, strokeWidth = 9.dp)
            }

            // Inline Budget Row
            Surface(
                onClick = onEditBudget,
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_budget_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOverBudget) "Over Budget" else "Remaining Budget",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverBudget) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.75f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = InrFormatter.format(abs(state.budgetRemaining), showDecimalsIfNeeded = false),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = if (isOverBudget) Color(0xFFFECDD3) else Color.White
                            )
                            Text(
                                text = "of ${InrFormatter.format(state.monthBudget, showDecimalsIfNeeded = false)}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = Color.White.copy(alpha = 0.7f),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_budget),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Today's Total & Daily Average Sub-metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMiniStat(
                    label = "Today's Total",
                    value = InrFormatter.format(state.todayTotal, showDecimalsIfNeeded = false),
                    sub = "${state.todayCount} ${if (state.todayCount == 1) "entry" else "entries"}",
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = "Daily Average",
                    value = InrFormatter.format(state.dailyAverage, showDecimalsIfNeeded = false),
                    sub = "${DateUtils.elapsedDaysInMonth(state.selectedYearMonth)} days avg",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.18f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = Color(0xFF6EE7B7),
                maxLines = 1
            )
        }
    }
}
