package com.creatordesk.app.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.creatordesk.app.AppContainer
import com.creatordesk.app.CreatorDeskApp
import com.creatordesk.app.ui.calendar.CalendarViewModel
import com.creatordesk.app.ui.calendar.PostEditorViewModel
import com.creatordesk.app.ui.dashboard.DashboardViewModel
import com.creatordesk.app.ui.hooks.HookEditorViewModel
import com.creatordesk.app.ui.hooks.HooksViewModel
import com.creatordesk.app.ui.ideas.IdeaEditorViewModel
import com.creatordesk.app.ui.ideas.IdeasViewModel
import com.creatordesk.app.ui.search.SearchViewModel
import com.creatordesk.app.ui.settings.SettingsViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { DashboardViewModel(container().repository, container().settings) }
        initializer { IdeasViewModel(container().repository) }
        initializer { IdeaEditorViewModel(createSavedStateHandle(), container().repository) }
        initializer { HooksViewModel(container().repository) }
        initializer { HookEditorViewModel(createSavedStateHandle(), container().repository) }
        initializer { CalendarViewModel(container().repository) }
        initializer { PostEditorViewModel(createSavedStateHandle(), container().repository) }
        initializer { SearchViewModel(container().repository) }
        initializer { SettingsViewModel(container().settings) }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CreatorDeskApp).container
