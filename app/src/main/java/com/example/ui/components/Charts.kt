package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisabThemeExtras
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.CategorySlice
import com.example.ui.viewmodel.DailyBarPoint
import com.example.ui.viewmodel.PaymentSplit
import com.example.util.DateUtils
import com.example.util.InrFormatter
import java.util.Locale

@Composable
fun BudgetProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "budget_ring"
    )
    val ringColor = when {
        progress >= 1.0f -> Color(0xFFFB7185)
        progress >= 0.8f -> Color(0xFFFBBF24)
        else -> Color(0xFF34D399)
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress * 100).toInt().coerceAtMost(999)}%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = Color.White
            )
            Text(
                text = if (progress > 1f) "over" else "used",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    totalAmount: Double,
    modifier: Modifier = Modifier,
    showFullLegend: Boolean = true
) {
    val extras = HisabThemeExtras.colors
    var selectedId by remember(slices) { mutableStateOf<String?>(null) }
    val activeSlice = slices.firstOrNull { it.category.id == selectedId }

    Column(modifier = modifier.fillMaxWidth()) {
        if (slices.isEmpty() || totalAmount <= 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add expenses to see category breakdown",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.mutedText
                )
            }
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val strokeBase = 20.dp.toPx()
                    var startAngle = -90f
                    val gapDegrees = if (slices.size > 1) 2.5f else 0f

                    slices.forEach { slice ->
                        val rawSweep = (slice.total / totalAmount * 360.0).toFloat()
                        val sweep = (rawSweep - gapDegrees).coerceAtLeast(1f)
                        val isHighlighted = selectedId == null || selectedId == slice.category.id
                        val sliceColor = Color(slice.category.colorHex.toInt())
                            .copy(alpha = if (isHighlighted) 1f else 0.28f)
                        val strokeW = if (selectedId == slice.category.id) strokeBase + 5.dp.toPx() else strokeBase
                        val inset = strokeBase / 2f
                        drawArc(
                            color = sliceColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokeBase, size.height - strokeBase),
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += rawSweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = activeSlice?.category?.name ?: "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Text(
                        text = InrFormatter.formatCompact(activeSlice?.total ?: totalAmount),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (activeSlice != null) {
                        Text(
                            text = "${String.format(Locale.ENGLISH, "%.0f", activeSlice.percentage)}%",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = Color(activeSlice.category.colorHex.toInt())
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val visibleSlices = if (showFullLegend) slices else slices.take(4)
                visibleSlices.forEach { slice ->
                    val isSelected = selectedId == slice.category.id
                    val dotColor = Color(slice.category.colorHex.toInt())
                    Surface(
                        onClick = {
                            selectedId = if (isSelected) null else slice.category.id
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) dotColor.copy(alpha = 0.12f) else Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = slice.category.name,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${slice.percentage.toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                                color = extras.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyTrendBarChart(
    points: List<DailyBarPoint>,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    val maxVal = points.maxOfOrNull { it.total } ?: 0.0
    var selectedDay by remember(points) { mutableStateOf<Int?>(null) }
    val activePoint = points.firstOrNull { it.day == selectedDay }
        ?: points.filter { it.total > 0.0 }.maxByOrNull { it.total }

    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedBar = extras.subtleSurface
    val highlightColor = Color(0xFFF59E0B)

    Column(modifier = modifier.fillMaxWidth()) {
        if (maxVal <= 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No daily spending data for this month",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.mutedText
                )
            }
            return@Column
        }

        if (activePoint != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedDay != null) {
                            DateUtils.formatDateGroupLabel(activePoint.dateIso)
                        } else {
                            "Peak day • ${DateUtils.formatShortDate(activePoint.dateIso)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.mutedText
                    )
                    Text(
                        text = InrFormatter.format(activePoint.total),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.emeraldSoft
                ) {
                    Text(
                        text = "${activePoint.count} ${if (activePoint.count == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                        color = extras.emeraldStrong,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Interactive bar row (tap any bar to inspect)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            points.forEach { pt ->
                val ratio = if (maxVal > 0.0) (pt.total / maxVal).toFloat() else 0f
                val isSelected = activePoint?.day == pt.day
                val barColor = when {
                    pt.total <= 0.0 -> mutedBar
                    isSelected -> highlightColor
                    else -> primaryColor.copy(alpha = 0.78f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .clickable {
                            selectedDay = if (selectedDay == pt.day) null else pt.day
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        val barH = if (pt.total <= 0.0) 4.dp.toPx() else (size.height * ratio).coerceAtLeast(8.dp.toPx())
                        val topY = size.height - barH
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1", style = MaterialTheme.typography.labelSmall.tabular(), color = extras.mutedText)
            Text("10", style = MaterialTheme.typography.labelSmall.tabular(), color = extras.mutedText)
            Text("20", style = MaterialTheme.typography.labelSmall.tabular(), color = extras.mutedText)
            Text(
                points.size.toString(),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = extras.mutedText
            )
        }
    }
}

@Composable
fun PaymentSplitBar(
    splits: List<PaymentSplit>,
    totalAmount: Double,
    modifier: Modifier = Modifier
) {
    val extras = HisabThemeExtras.colors
    val nonZero = splits.filter { it.total > 0.0 }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Segmented horizontal bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(extras.subtleSurface),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (nonZero.isNotEmpty() && totalAmount > 0.0) {
                nonZero.forEach { split ->
                    val w = (split.total / totalAmount).toFloat().coerceAtLeast(0.04f)
                    Box(
                        modifier = Modifier
                            .weight(w)
                            .height(12.dp)
                            .background(split.mode.color)
                    )
                }
            }
        }

        // Compact 2x2 grid legend
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            splits.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { split ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = extras.subtleSurface.copy(alpha = if (extras.isDark) 0.55f else 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(split.mode.color.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.material3.Icon(
                                        imageVector = split.mode.icon,
                                        contentDescription = split.mode.label,
                                        tint = split.mode.color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = split.mode.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.mutedText,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = InrFormatter.format(split.total, showDecimalsIfNeeded = false),
                                        style = MaterialTheme.typography.labelLarge.tabular(),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${split.percentage.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                                    color = split.mode.color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
