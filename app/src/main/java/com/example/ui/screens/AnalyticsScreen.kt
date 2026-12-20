package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.EmptyHisabCard
import com.example.ui.components.HisabCard
import com.example.ui.components.PaymentSplitBar
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.HisabUiState
import com.example.util.DateUtils
import com.example.util.InrFormatter
import java.util.Locale

@Composable
fun AnalyticsScreen(
    state: HisabUiState,
    onAddExpense: () -> Unit,
    onLoadSample: () -> Unit,
    onFilterByCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.monthExpenses.isEmpty()) {
            item {
                EmptyHisabCard(
                    onAddExpense = onAddExpense,
                    onLoadSample = onLoadSample,
                    title = "No analytics for ${DateUtils.formatShortMonthYear(state.selectedYearMonth)}",
                    subtitle = "Add an expense in this month or load sample data to unlock spending charts."
                )
            }
            return@LazyColumn
        }

        // Top KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HisabCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column {
                        Text(
                            text = "TOTAL SPENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = InrFormatter.format(state.monthTotal, showDecimalsIfNeeded = false),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.monthExpenses.size} transactions",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val topCat = state.categoryBreakdown.firstOrNull()
                HisabCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column {
                        Text(
                            text = "TOP CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = topCat?.category?.name ?: "-",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (topCat != null) {
                                "${InrFormatter.format(topCat.total, showDecimalsIfNeeded = false)} (${topCat.percentage.toInt()}%)"
                            } else "-",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = Color((topCat?.category?.colorHex ?: 0xFF64748BL).toInt())
                        )
                    }
                }
            }
        }

        // Donut Chart Full
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CategoryDonutChart(
                        slices = state.categoryBreakdown,
                        totalAmount = state.monthTotal,
                        showFullLegend = true
                    )
                }
            }
        }

        // Daily Spending Bar Chart
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Daily Spending Trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any day bar to inspect exact spend",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )
                    DailyTrendBarChart(points = state.dailyTrend)
                }
            }
        }

        // Payment Split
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

        // Ranked Category Breakdown List
        item {
            HisabCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "All Categories Ranked",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap a category to filter the Timeline",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.mutedText
                    )

                    state.categoryBreakdown.forEach { slice ->
                        val catColor = Color(slice.category.colorHex.toInt())
                        Surface(
                            onClick = { onFilterByCategory(slice.category.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ranked_category_${slice.category.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(category = slice.category, size = 38.dp, iconSize = 18.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = slice.category.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = InrFormatter.format(slice.total, showDecimalsIfNeeded = false),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(extras.subtleSurface)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((slice.percentage / 100f).coerceIn(0.02f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(catColor)
                                        )
                                    }
                                    Text(
                                        text = "${slice.count} ${if (slice.count == 1) "entry" else "entries"} • ${String.format(Locale.ENGLISH, "%.1f", slice.percentage)}%",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = extras.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
