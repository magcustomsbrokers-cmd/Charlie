package com.creatordesk.app.ui.hooks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.Hook
import com.creatordesk.app.data.HookStyle
import com.creatordesk.app.data.HookWithIdea
import com.creatordesk.app.data.Idea
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class HooksState(
    val loading: Boolean = true,
    val hooks: List<HookWithIdea> = emptyList(),
    val favoritesOnly: Boolean = false,
    val style: HookStyle? = null,
    val total: Int = 0,
)

class HooksViewModel(private val repository: CreatorRepository) : ViewModel() {
    private val favoritesOnly = MutableStateFlow(false)
    private val style = MutableStateFlow<HookStyle?>(null)

    val state: StateFlow<HooksState> = combine(repository.hooks, favoritesOnly, style) { hooks, favs, selected ->
        HooksState(
            loading = false,
            hooks = hooks.filter { (!favs || it.hook.favorite) && (selected == null || it.hook.style == selected) },
            favoritesOnly = favs,
            style = selected,
            total = hooks.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HooksState())

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun setStyle(value: HookStyle?) {
        style.value = value
    }

    fun toggleFavorite(hook: Hook) {
        viewModelScope.launch { repository.toggleFavorite(hook) }
    }
}

data class HookForm(
    val text: String = "",
    val style: HookStyle = HookStyle.QUESTION,
    val ideaId: Long? = null,
    val favorite: Boolean = false,
)

/** Word count and rough speaking time, assuming about 2.5 spoken words per second. */
data class HookMetrics(val words: Int, val seconds: Int, val characters: Int) {
    companion object {
        fun of(text: String): HookMetrics {
            val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
            return HookMetrics(words, ceil(words / 2.5).toInt(), text.trim().length)
        }
    }
}

class HookEditorViewModel(
    handle: SavedStateHandle,
    private val repository: CreatorRepository,
) : ViewModel() {
    private val hookId: Long = handle.get<Long>("id") ?: 0L
    private val presetIdeaId: Long = handle.get<Long>("ideaId") ?: -1L
    val isNew: Boolean = hookId <= 0L
    private var original: Hook? = null

    var form by mutableStateOf(HookForm(ideaId = presetIdeaId.takeIf { it > 0L }))
        private set

    val canSave: Boolean get() = form.text.isNotBlank()

    val ideas: StateFlow<List<Idea>> =
        repository.ideas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (!isNew) {
            viewModelScope.launch {
                repository.getHook(hookId)?.let { hook ->
                    original = hook
                    form = HookForm(hook.text, hook.style, hook.ideaId, hook.favorite)
                }
            }
        }
    }

    fun update(transform: HookForm.() -> HookForm) {
        form = form.transform()
    }

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        viewModelScope.launch {
            val base = original ?: Hook(text = "")
            repository.saveHook(
                base.copy(text = form.text.trim(), style = form.style, ideaId = form.ideaId, favorite = form.favorite),
            )
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val hook = original ?: return
        viewModelScope.launch {
            repository.deleteHook(hook)
            onDeleted()
        }
    }
}
