package com.dayglass.app.ui.screens.ideas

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.model.IdeaCategory
import com.dayglass.app.ui.screens.components.IdeaEditorSheet
import com.dayglass.app.ui.screens.components.NoteEditorSheet
import com.dayglass.app.ui.theme.CategoryChip
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.GlassCard
import com.dayglass.app.ui.theme.GlassPill
import com.dayglass.app.ui.theme.LocalDayglassPalette

@Composable
fun IdeasScreen(viewModel: IdeasViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalDayglassPalette.current

    var creatingIdea by remember { mutableStateOf(false) }
    var editingIdea by remember { mutableStateOf<IdeaEntity?>(null) }
    var creatingNote by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Ideas & Notes", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Text("Capture freely, organize when ready.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                IconButton(
                    onClick = {
                        if (state.activeTab == IdeasTab.IDEAS) creatingIdea = true else creatingNote = true
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add", tint = palette.accentPurple)
                }
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Snackbar(
                    action = {
                        TextButton(onClick = viewModel::clearStatusMessage) { Text("OK") }
                    }
                ) {
                    Text(msg)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                IdeasTab.entries.forEach { tab ->
                    GlassPill(
                        text = tab.displayName,
                        selected = state.activeTab == tab,
                        onClick = { viewModel.setTab(tab) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearchQuery,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Search ${state.activeTab.displayName.lowercase()}...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.activeTab == IdeasTab.IDEAS) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                    ) {
                        GlassPill(
                            text = "Favourites",
                            selected = state.favoritesOnly,
                            onClick = viewModel::toggleFavoritesOnly,
                            accentColor = palette.statusWarning
                        )
                        GlassPill(
                            text = "All Categories",
                            selected = state.selectedCategory == null,
                            onClick = { viewModel.setCategory(null) }
                        )
                        IdeaCategory.entries.forEach { cat ->
                            GlassPill(
                                text = cat.displayName,
                                selected = state.selectedCategory == cat,
                                onClick = { viewModel.setCategory(cat) }
                            )
                        }
                    }

                    if (state.availableTags.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)
                        ) {
                            state.availableTags.forEach { tag ->
                                GlassPill(
                                    text = "#$tag",
                                    selected = state.selectedTag == tag,
                                    onClick = { viewModel.setTag(tag) },
                                    accentColor = palette.accentTeal
                                )
                            }
                        }
                    }
                }
            }

            if (state.ideas.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No ideas match your filters. Tap + to capture one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(state.ideas, key = { it.id }) { idea ->
                    val cat = runCatching { IdeaCategory.valueOf(idea.category) }.getOrDefault(IdeaCategory.MISCELLANEOUS)
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(idea.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                if (idea.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(idea.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.toggleFavorite(idea) }) {
                                    Icon(
                                        imageVector = if (idea.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favourite",
                                        tint = if (idea.isFavorite) palette.statusWarning else palette.textMuted
                                    )
                                }
                                IconButton(onClick = { editingIdea = idea }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit idea", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteIdea(idea) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete idea", tint = palette.statusDanger)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(DayglassSpacing.xs))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CategoryChip(label = cat.displayName, accentColor = palette.accentBlue)
                            idea.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { t ->
                                CategoryChip(label = "#$t", accentColor = palette.accentTeal)
                            }
                        }
                        Spacer(modifier = Modifier.height(DayglassSpacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(DayglassSpacing.xs)) {
                            OutlinedButton(onClick = { viewModel.convertToTask(idea) }) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                Text(" To Task")
                            }
                            OutlinedButton(onClick = { viewModel.convertToGoal(idea) }) {
                                Icon(Icons.Outlined.Flag, contentDescription = null)
                                Text(" To Goal")
                            }
                        }
                    }
                }
            }
        } else {
            if (state.notes.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No notes yet. Tap + to write a quick note.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(state.notes, key = { it.id }) { note ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (note.isPinned) {
                                        Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = palette.accentPurple)
                                    }
                                    Text(note.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                }
                                if (note.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(note.content, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingNote = note }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit note", tint = palette.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteNote(note) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete note", tint = palette.statusDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingIdea || editingIdea != null) {
        IdeaEditorSheet(
            existing = editingIdea,
            goals = state.allGoals,
            onDismiss = {
                creatingIdea = false
                editingIdea = null
            },
            onSave = { title, desc, cat, tags, goalId, fav ->
                viewModel.saveIdea(editingIdea, title, desc, cat, tags, goalId, fav)
            }
        )
    }

    if (creatingNote || editingNote != null) {
        NoteEditorSheet(
            existing = editingNote,
            goals = state.allGoals,
            onDismiss = {
                creatingNote = false
                editingNote = null
            },
            onSave = { title, content, goalId, pinned ->
                viewModel.saveNote(editingNote, title, content, goalId, pinned)
            }
        )
    }
}
