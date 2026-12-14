package com.dayglass.app.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dayglass.app.DayglassApplication
import com.dayglass.app.ui.screens.calendar.CalendarViewModel
import com.dayglass.app.ui.screens.expenses.ExpensesViewModel
import com.dayglass.app.ui.screens.goals.GoalsViewModel
import com.dayglass.app.ui.screens.home.HomeViewModel
import com.dayglass.app.ui.screens.ideas.IdeasViewModel
import com.dayglass.app.ui.screens.progress.ProgressViewModel
import com.dayglass.app.ui.screens.search.SearchViewModel
import com.dayglass.app.ui.screens.settings.SettingsViewModel

class DayglassViewModelFactory(private val app: DayglassApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(app, app.repository, app.preferencesRepository) as T
            modelClass.isAssignableFrom(GoalsViewModel::class.java) ->
                GoalsViewModel(app, app.repository, app.preferencesRepository) as T
            modelClass.isAssignableFrom(CalendarViewModel::class.java) ->
                CalendarViewModel(app, app.repository, app.preferencesRepository) as T
            modelClass.isAssignableFrom(IdeasViewModel::class.java) ->
                IdeasViewModel(app.repository) as T
            modelClass.isAssignableFrom(ProgressViewModel::class.java) ->
                ProgressViewModel(app.repository, app.preferencesRepository) as T
            modelClass.isAssignableFrom(SearchViewModel::class.java) ->
                SearchViewModel(app.repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app, app.repository, app.preferencesRepository, app.backupManager) as T
            modelClass.isAssignableFrom(ExpensesViewModel::class.java) ->
                ExpensesViewModel(app, app.repository, app.preferencesRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
