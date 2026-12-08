package com.creatordesk.app.ui.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.Idea
import com.creatordesk.app.data.Platform
import com.creatordesk.app.data.ScheduledPost
import com.creatordesk.app.ui.Routes
import com.creatordesk.app.util.toEpochMillis
import com.creatordesk.app.util.toLocalDate
import com.creatordesk.app.util.toLocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

data class CalendarState(
    val month: YearMonth = YearMonth.now(),
    val selected: LocalDate = LocalDate.now(),
    val postsByDate: Map<LocalDate, List<ScheduledPost>> = emptyMap(),
) {
    val monthPosts: List<ScheduledPost>
        get() = postsByDate.filterKeys { YearMonth.from(it) == month }.values.flatten()
}

class CalendarViewModel(private val repository: CreatorRepository) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())
    private val selected = MutableStateFlow(LocalDate.now())

    val state: StateFlow<CalendarState> = combine(repository.posts, month, selected) { posts, m, s ->
        CalendarState(m, s, posts.groupBy { it.scheduledAt.toLocalDate() })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun previousMonth() = month.update { it.minusMonths(1) }
    fun nextMonth() = month.update { it.plusMonths(1) }

    fun select(date: LocalDate) {
        selected.value = date
        month.value = YearMonth.from(date)
    }

    fun goToToday() = select(LocalDate.now())

    fun setPosted(post: ScheduledPost, posted: Boolean) {
        viewModelScope.launch { repository.setPosted(post, posted) }
    }
}

data class PostForm(
    val title: String = "",
    val platform: Platform = Platform.YOUTUBE,
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.of(18, 0),
    val ideaId: Long? = null,
    val notes: String = "",
    val posted: Boolean = false,
)

class PostEditorViewModel(
    handle: SavedStateHandle,
    private val repository: CreatorRepository,
) : ViewModel() {
    private val postId: Long = handle.get<Long>("id") ?: 0L
    private val presetDate: Long = handle.get<Long>("date") ?: Routes.NO_DATE
    private val presetIdeaId: Long = handle.get<Long>("ideaId") ?: Routes.NO_ID
    val isNew: Boolean = postId <= 0L
    private var original: ScheduledPost? = null

    var form by mutableStateOf(
        PostForm(
            date = if (presetDate != Routes.NO_DATE) LocalDate.ofEpochDay(presetDate) else LocalDate.now(),
            ideaId = presetIdeaId.takeIf { it > 0L },
        ),
    )
        private set

    val canSave: Boolean get() = form.title.isNotBlank()

    val ideas: StateFlow<List<Idea>> =
        repository.ideas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (!isNew) {
                repository.getPost(postId)?.let { post ->
                    original = post
                    val dt = post.scheduledAt.toLocalDateTime()
                    form = PostForm(post.title, post.platform, dt.toLocalDate(), dt.toLocalTime(), post.ideaId, post.notes, post.posted)
                }
            } else {
                val ideaId = form.ideaId
                if (ideaId != null) {
                    repository.getIdea(ideaId)?.let { idea ->
                        form = form.copy(title = idea.title, platform = idea.platform)
                    }
                }
            }
        }
    }

    fun update(transform: PostForm.() -> PostForm) {
        form = form.transform()
    }

    /** Linking an idea fills in the title and platform when they haven't been set yet. */
    fun linkIdea(ideaId: Long?) {
        val idea = ideas.value.firstOrNull { it.id == ideaId }
        form = form.copy(
            ideaId = ideaId,
            title = if (form.title.isBlank() && idea != null) idea.title else form.title,
            platform = if (isNew && idea != null) idea.platform else form.platform,
        )
    }

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        viewModelScope.launch {
            val at = LocalDateTime.of(form.date, form.time).toEpochMillis()
            val base = original ?: ScheduledPost(title = "", scheduledAt = at)
            repository.savePost(
                base.copy(
                    title = form.title.trim(),
                    platform = form.platform,
                    scheduledAt = at,
                    ideaId = form.ideaId,
                    notes = form.notes.trim(),
                    posted = form.posted,
                    postedAt = if (form.posted) base.postedAt ?: System.currentTimeMillis() else null,
                ),
            )
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val post = original ?: return
        viewModelScope.launch {
            repository.deletePost(post)
            onDeleted()
        }
    }
}
