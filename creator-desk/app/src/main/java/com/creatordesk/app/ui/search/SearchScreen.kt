@file:OptIn(ExperimentalMaterial3Api::class, FlowPreview::class, ExperimentalCoroutinesApi::class)

package com.creatordesk.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.Hook
import com.creatordesk.app.data.HookWithIdea
import com.creatordesk.app.data.Idea
import com.creatordesk.app.data.ScheduledPost
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.components.EmptyState
import com.creatordesk.app.ui.components.HookCard
import com.creatordesk.app.ui.components.IdeaCard
import com.creatordesk.app.ui.components.PostRow
import com.creatordesk.app.ui.components.SectionHeader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResults(
    val query: String = "",
    val ideas: List<Idea> = emptyList(),
    val hooks: List<HookWithIdea> = emptyList(),
    val posts: List<ScheduledPost> = emptyList(),
) {
    val isEmpty: Boolean get() = ideas.isEmpty() && hooks.isEmpty() && posts.isEmpty()
}

class SearchViewModel(private val repository: CreatorRepository) : ViewModel() {
    var query by mutableStateOf("")
        private set
    private val queryFlow = MutableStateFlow("")

    val results: StateFlow<SearchResults> = queryFlow
        .debounce(150)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isEmpty()) {
                flowOf(SearchResults())
            } else {
                combine(repository.searchIdeas(q), repository.searchHooks(q), repository.searchPosts(q)) { ideas, hooks, posts ->
                    SearchResults(q, ideas, hooks, posts)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    fun onQueryChange(value: String) {
        query = value
        queryFlow.value = value
    }

    fun toggleFavorite(hook: Hook) {
        viewModelScope.launch { repository.toggleFavorite(hook) }
    }

    fun setPosted(post: ScheduledPost, posted: Boolean) {
        viewModelScope.launch { repository.setPosted(post, posted) }
    }
}

@Composable
fun SearchScreen(
    nav: AppNav,
    viewModel: SearchViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                title = {
                    TextField(
                        value = viewModel.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = { Text("Search ideas, hooks and posts") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        trailingIcon = {
                            if (viewModel.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding).imePadding()
        when {
            viewModel.query.isBlank() -> EmptyState(
                icon = Icons.Outlined.Search,
                title = "Find anything",
                message = "Search titles, notes, tags, hooks and captions.",
                modifier = modifier,
            )
            results.query.isNotEmpty() && results.isEmpty -> EmptyState(
                icon = Icons.Outlined.SearchOff,
                title = "No results",
                message = "Nothing matches “${results.query}”.",
                modifier = modifier,
            )
            else -> LazyColumn(
                modifier = modifier,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (results.ideas.isNotEmpty()) {
                    item { SectionHeader("Ideas · ${results.ideas.size}") }
                    items(results.ideas, key = { "idea-${it.id}" }) { idea ->
                        IdeaCard(idea, onClick = { nav.idea(idea.id) })
                    }
                }
                if (results.hooks.isNotEmpty()) {
                    item { SectionHeader("Hooks · ${results.hooks.size}", Modifier.padding(top = 8.dp)) }
                    items(results.hooks, key = { "hook-${it.hook.id}" }) { item ->
                        HookCard(
                            item = item,
                            onClick = { nav.hook(id = item.hook.id) },
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.hook.text))
                                scope.launch { snackbar.showSnackbar("Hook copied") }
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(item.hook) },
                        )
                    }
                }
                if (results.posts.isNotEmpty()) {
                    item { SectionHeader("Scheduled posts · ${results.posts.size}", Modifier.padding(top = 8.dp)) }
                    items(results.posts, key = { "post-${it.id}" }) { post ->
                        PostRow(post, onClick = { nav.post(post.id) }, onTogglePosted = { viewModel.setPosted(post, it) })
                    }
                }
            }
        }
    }
}
