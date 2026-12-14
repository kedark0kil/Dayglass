package com.dayglass.app.ui.screens.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette

@Composable
fun ProgressScreen(viewModel: ProgressViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DayglassSpacing.md,
            end = DayglassSpacing.md,
            top = DayglassSpacing.md,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(DayglassSpacing.md)
    ) {
        item {
            Text("Progress & Insights", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
            Text("Calculated directly from your local records.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                ProgressPeriod.entries.forEach { p ->
                    GlassPill(
                        text = p.displayName,
                        selected = state.period == p,
                        onClick = { viewModel.setPeriod(p) }
                    )
                }
            }
        }

        // Rates summary
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text("Completion Rates", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    MetricBox("Daily", "${state.dailyCompletionRate}%", palette.accentPurple, Modifier.weight(1f))
                    MetricBox("Weekly", "${state.weeklyCompletionRate}%", palette.accentBlue, Modifier.weight(1f))
                    MetricBox("Monthly", "${state.monthlyCompletionRate}%", palette.accentTeal, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                ) {
                    MetricBox("Goals Done", "${state.goalsCompleted}/${state.goalsCompleted + state.goalsActive}", palette.statusSuccess, Modifier.weight(1f))
                    MetricBox("Tasks Done", "${state.tasksCompletedTotal}/${state.tasksTotal}", palette.accentBlue, Modifier.weight(1f))
                    MetricBox("Habits", "${state.habitConsistencyPercent}%", palette.accentTeal, Modifier.weight(1f))
                }
            }
        }

        // Bar Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (state.period == ProgressPeriod.WEEKLY) "Weekly Activity" else "Monthly Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))

                if (state.chartPoints.all { it.total == 0 }) {
                    Text(
                        "Complete tasks or habits to see your activity chart.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    CompletionBarChart(points = state.chartPoints)
                }
            }
        }

        // Habit Consistency & Streaks
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Habit Consistency & Streaks", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                if (state.habitInsights.isEmpty()) {
                    Text("No active habits yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.sm)) {
                        state.habitInsights.forEach { insight ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.glassHighlight)
                                    .padding(DayglassSpacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(insight.habit.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text("${insight.consistencyPercent}%", style = MaterialTheme.typography.labelLarge, color = palette.accentTeal)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Current streak: ${insight.currentStreak}d · Best streak: ${insight.bestStreak}d",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { insight.consistencyPercent / 100f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(DayglassRadii.pill)),
                                    color = palette.accentTeal,
                                    trackColor = palette.glassBorder
                                )
                            }
                        }
                    }
                }
            }
        }

        // Goal Categories
        if (state.categoryBreakdowns.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Goals by Category", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                    Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                        state.categoryBreakdowns.forEach { cb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DayglassRadii.md))
                                    .background(palette.glassHighlight)
                                    .padding(DayglassSpacing.sm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(cb.category.displayName, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                                    Text(
                                        "${cb.activeCount} active · ${cb.completedCount} completed",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary
                                    )
                                }
                                Text(
                                    "${cb.averageProgress}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentPurple
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalDayglassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DayglassRadii.md))
            .background(palette.glassHighlight)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
}

@Composable
private fun CompletionBarChart(points: List<ChartBarPoint>) {
    val palette = LocalDayglassPalette.current
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.45f).coerceAtMost(36.dp.toPx())

            points.forEachIndexed { index, pt ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                // Track bar
                drawRoundRect(
                    color = palette.glassBorder,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Filled bar
                val filledHeight = (size.height * pt.ratio).coerceAtLeast(if (pt.completed > 0) 8f else 0f)
                if (filledHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(palette.accentPurple, palette.accentBlue)),
                        topLeft = Offset(x, size.height - filledHeight),
                        size = Size(barWidth, filledHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(pt.label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }
    }
}
