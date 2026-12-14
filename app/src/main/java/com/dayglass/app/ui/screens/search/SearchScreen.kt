package com.dayglass.app.ui.screens.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onOpenGoalDetail: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(DayglassSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Search", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        Spacer(modifier = Modifier.height(DayglassSpacing.xs))
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text("Search goals, tasks, events, ideas, notes...") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(DayglassSpacing.xs))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
        ) {
            SearchFilter.entries.forEach { f ->
                GlassPill(
                    text = f.displayName,
                    selected = state.filter == f,
                    onClick = { viewModel.setFilter(f) }
                )
            }
        }

        Spacer(modifier = Modifier.height(DayglassSpacing.sm))

        if (state.query.isBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Type to search everything stored locally on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else if (state.results.isEmpty) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No results found for \"${state.query}\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
            ) {
                items(state.results.goals, key = { "g_${it.id}" }) { g ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenGoalDetail(g.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(g.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                if (g.description.isNotBlank()) {
                                    Text(g.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                            CategoryChip(label = "Goal", accentColor = palette.accentPurple)
                        }
                    }
                }
                items(state.results.tasks, key = { "t_${it.id}" }) { t ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                if (t.description.isNotBlank()) {
                                    Text(t.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                            CategoryChip(label = "Task", accentColor = palette.accentBlue)
                        }
                    }
                }
                items(state.results.events, key = { "e_${it.id}" }) { e ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                if (e.location.isNotBlank()) {
                                    Text(e.location, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                            CategoryChip(label = "Event", accentColor = palette.accentTeal)
                        }
                    }
                }
                items(state.results.ideas, key = { "i_${it.id}" }) { i ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(i.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                if (i.description.isNotBlank()) {
                                    Text(i.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                            CategoryChip(label = "Idea", accentColor = palette.statusWarning)
                        }
                    }
                }
                items(state.results.expenses, key = { "ex_${it.id}" }) { ex ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${java.text.NumberFormat.getCurrencyInstance().format(ex.amount)} · ${ex.category}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                            CategoryChip(label = "Expense", accentColor = palette.statusSuccess)
                        }
                    }
                }
                items(state.results.notes, key = { "n_${it.id}" }) { n ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                if (n.content.isNotBlank()) {
                                    Text(n.content, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                            CategoryChip(label = "Note", accentColor = palette.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
