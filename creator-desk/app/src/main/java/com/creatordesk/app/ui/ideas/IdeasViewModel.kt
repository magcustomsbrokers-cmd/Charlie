package com.creatordesk.app.ui.ideas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.Hook
import com.creatordesk.app.data.Idea
import com.creatordesk.app.data.IdeaStatus
import com.creatordesk.app.data.Platform
import com.creatordesk.app.data.ScheduledPost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IdeasState(
    val loading: Boolean = true,
    val ideas: List<Idea> = emptyList(),
    val filter: IdeaStatus? = null,
    val counts: Map<IdeaStatus, Int> = emptyMap(),
    val total: Int = 0,
)

class IdeasViewModel(private val repository: CreatorRepository) : ViewModel() {
    private val filter = MutableStateFlow<IdeaStatus?>(null)

    val state: StateFlow<IdeasState> = combine(repository.ideas, filter) { ideas, selected ->
        IdeasState(
            loading = false,
            ideas = if (selected == null) ideas else ideas.filter { it.status == selected },
            filter = selected,
            counts = ideas.groupingBy { it.status }.eachCount(),
            total = ideas.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdeasState())

    fun setFilter(status: IdeaStatus?) {
        filter.value = status
    }

    fun togglePin(idea: Idea) {
        viewModelScope.launch { repository.saveIdea(idea.copy(pinned = !idea.pinned)) }
    }
}

data class IdeaForm(
    val title: String = "",
    val notes: String = "",
    val platform: Platform = Platform.YOUTUBE,
    val status: IdeaStatus = IdeaStatus.IDEA,
    val tags: String = "",
    val pinned: Boolean = false,
)

class IdeaEditorViewModel(
    handle: SavedStateHandle,
    private val repository: CreatorRepository,
) : ViewModel() {
    val ideaId: Long = handle.get<Long>("id") ?: 0L
    val isNew: Boolean = ideaId <= 0L
    private var original: Idea? = null

    var form by mutableStateOf(IdeaForm())
        private set

    val canSave: Boolean get() = form.title.isNotBlank()

    val hooks: StateFlow<List<Hook>> =
        (if (isNew) flowOf(emptyList()) else repository.hooksForIdea(ideaId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val posts: StateFlow<List<ScheduledPost>> =
        (if (isNew) flowOf(emptyList()) else repository.postsForIdea(ideaId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (!isNew) {
            viewModelScope.launch {
                repository.getIdea(ideaId)?.let { idea ->
                    original = idea
                    form = IdeaForm(idea.title, idea.notes, idea.platform, idea.status, idea.tags, idea.pinned)
                }
            }
        }
    }

    fun update(transform: IdeaForm.() -> IdeaForm) {
        form = form.transform()
    }

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        viewModelScope.launch {
            val base = original ?: Idea(title = "")
            repository.saveIdea(
                base.copy(
                    title = form.title.trim(),
                    notes = form.notes.trim(),
                    platform = form.platform,
                    status = form.status,
                    tags = form.tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.joinToString(", "),
                    pinned = form.pinned,
                ),
            )
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val idea = original ?: return
        viewModelScope.launch {
            repository.deleteIdea(idea)
            onDeleted()
        }
    }

    fun setPosted(post: ScheduledPost, posted: Boolean) {
        viewModelScope.launch {
            repository.setPosted(post, posted)
            if (posted) form = form.copy(status = IdeaStatus.PUBLISHED)
        }
    }
}
