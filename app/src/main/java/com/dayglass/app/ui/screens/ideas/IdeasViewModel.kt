package com.dayglass.app.ui.screens.ideas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.local.entity.GoalEntity
import com.dayglass.app.data.local.entity.IdeaEntity
import com.dayglass.app.data.local.entity.NoteEntity
import com.dayglass.app.data.model.IdeaCategory
import com.dayglass.app.data.repository.DayglassRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class IdeasTab(val displayName: String) {
    IDEAS("Ideas"),
    NOTES("Notes")
}

data class IdeasUiState(
    val activeTab: IdeasTab = IdeasTab.IDEAS,
    val searchQuery: String = "",
    val selectedCategory: IdeaCategory? = null,
    val selectedTag: String? = null,
    val favoritesOnly: Boolean = false,
    val ideas: List<IdeaEntity> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val allGoals: List<GoalEntity> = emptyList(),
    val statusMessage: String? = null
)

class IdeasViewModel(private val repository: DayglassRepository) : ViewModel() {

    private val activeTab = MutableStateFlow(IdeasTab.IDEAS)
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<IdeaCategory?>(null)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<IdeasUiState> = combine(
        activeTab,
        searchQuery,
        selectedCategory,
        selectedTag,
        favoritesOnly,
        repository.observeAllIdeas(),
        repository.observeAllNotes(),
        repository.observeAllGoalsWithDetails(),
        statusMessage
    ) { values ->
        val tab = values[0] as IdeasTab
        val query = values[1] as String
        val cat = values[2] as IdeaCategory?
        val tag = values[3] as String?
        val favOnly = values[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val allIdeas = values[5] as List<IdeaEntity>
        @Suppress("UNCHECKED_CAST")
        val allNotes = values[6] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val goalsWithDetails = values[7] as List<com.dayglass.app.data.local.dao.GoalWithDetails>
        val msg = values[8] as String?

        val tags = allIdeas.flatMap { idea ->
            idea.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }.distinct().sorted()

        val q = query.trim().lowercase()
        val filteredIdeas = allIdeas.filter { idea ->
            val matchesQuery = q.isBlank() ||
                idea.title.lowercase().contains(q) ||
                idea.description.lowercase().contains(q) ||
                idea.tags.lowercase().contains(q)
            val matchesCat = cat == null || idea.category == cat.name
            val matchesTag = tag == null || idea.tags.split(",").map { it.trim() }.contains(tag)
            val matchesFav = !favOnly || idea.isFavorite
            matchesQuery && matchesCat && matchesTag && matchesFav
        }

        val filteredNotes = allNotes.filter { note ->
            q.isBlank() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q)
        }

        IdeasUiState(
            activeTab = tab,
            searchQuery = query,
            selectedCategory = cat,
            selectedTag = tag,
            favoritesOnly = favOnly,
            ideas = filteredIdeas,
            availableTags = tags,
            notes = filteredNotes,
            allGoals = goalsWithDetails.map { it.goal },
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IdeasUiState()
    )

    fun setTab(tab: IdeasTab) {
        activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategory(category: IdeaCategory?) {
        selectedCategory.value = category
    }

    fun setTag(tag: String?) {
        selectedTag.value = if (selectedTag.value == tag) null else tag
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun saveIdea(
        existing: IdeaEntity? = null,
        title: String,
        description: String,
        category: IdeaCategory,
        tags: String,
        goalId: Long?,
        isFavorite: Boolean
    ) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val entity = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                tags = tags.trim(),
                goalId = goalId,
                isFavorite = isFavorite,
                updatedAtMillis = now
            ) ?: IdeaEntity(
                title = title.trim(),
                description = description.trim(),
                category = category.name,
                tags = tags.trim(),
                goalId = goalId,
                isFavorite = isFavorite,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            repository.saveIdea(entity)
        }
    }

    fun toggleFavorite(idea: IdeaEntity) {
        viewModelScope.launch { repository.toggleIdeaFavorite(idea) }
    }

    fun deleteIdea(idea: IdeaEntity) {
        viewModelScope.launch { repository.deleteIdea(idea) }
    }

    fun convertToTask(idea: IdeaEntity) {
        viewModelScope.launch {
            repository.convertIdeaToTask(idea)
            statusMessage.value = "Converted \"${idea.title}\" to a task for today"
        }
    }

    fun convertToGoal(idea: IdeaEntity) {
        viewModelScope.launch {
            repository.convertIdeaToGoal(idea)
            statusMessage.value = "Converted \"${idea.title}\" to an active goal"
        }
    }

    fun saveNote(
        existing: NoteEntity? = null,
        title: String,
        content: String,
        goalId: Long?,
        isPinned: Boolean
    ) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val entity = existing?.copy(
                title = title.trim(),
                content = content.trim(),
                goalId = goalId,
                isPinned = isPinned,
                updatedAtMillis = now
            ) ?: NoteEntity(
                title = title.trim(),
                content = content.trim(),
                goalId = goalId,
                isPinned = isPinned,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            repository.saveNote(entity)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }
}
