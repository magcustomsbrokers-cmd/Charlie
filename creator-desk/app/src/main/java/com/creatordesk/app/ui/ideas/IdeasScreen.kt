@file:OptIn(ExperimentalMaterial3Api::class)

package com.creatordesk.app.ui.ideas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.data.IdeaStatus
import com.creatordesk.app.data.Platform
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.components.ChoiceChips
import com.creatordesk.app.ui.components.ConfirmDeleteDialog
import com.creatordesk.app.ui.components.EditorTopBar
import com.creatordesk.app.ui.components.EmptyState
import com.creatordesk.app.ui.components.FormLabel
import com.creatordesk.app.ui.components.IdeaCard
import com.creatordesk.app.ui.components.PostRow
import com.creatordesk.app.ui.components.SectionHeader
import com.creatordesk.app.ui.components.TabTopBar
import java.time.LocalDate

@Composable
fun IdeasScreen(
    nav: AppNav,
    viewModel: IdeasViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TabTopBar("Ideas", onSearch = nav::search, onSettings = nav::settings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.idea() },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New idea") },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = state.filter == null,
                        onClick = { viewModel.setFilter(null) },
                        label = { Text("All · ${state.total}") },
                    )
                }
                items(IdeaStatus.entries) { status ->
                    FilterChip(
                        selected = state.filter == status,
                        onClick = { viewModel.setFilter(if (state.filter == status) null else status) },
                        label = { Text("${status.label} · ${state.counts[status] ?: 0}") },
                    )
                }
            }

            when {
                state.loading -> Unit
                state.total == 0 -> EmptyState(
                    icon = Icons.Outlined.Lightbulb,
                    title = "Capture your first idea",
                    message = "Jot down every video, post or series idea here, then move it through scripting, filming and editing.",
                    actionLabel = "Add an idea",
                    onAction = { nav.idea() },
                )
                state.ideas.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Lightbulb,
                    title = "Nothing in ${state.filter?.label ?: "this stage"}",
                    message = "Ideas you move to this stage will show up here.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.ideas, key = { it.id }) { idea ->
                        IdeaCard(
                            idea = idea,
                            onClick = { nav.idea(idea.id) },
                            onTogglePin = { viewModel.togglePin(idea) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IdeaEditorScreen(
    nav: AppNav,
    viewModel: IdeaEditorViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val hooks by viewModel.hooks.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    val onDelete: (() -> Unit)? = if (viewModel.isNew) null else { { confirmDelete = true } }

    Scaffold(
        topBar = {
            EditorTopBar(
                title = if (viewModel.isNew) "New idea" else "Edit idea",
                onBack = nav::back,
                onSave = { viewModel.save(nav::back) },
                canSave = viewModel.canSave,
                onDelete = onDelete,
                actions = {
                    IconButton(onClick = { viewModel.update { copy(pinned = !pinned) } }) {
                        Icon(
                            if (form.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (form.pinned) "Unpin" else "Pin",
                            tint = if (form.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = form.title,
                onValueChange = { value -> viewModel.update { copy(title = value) } },
                label = { Text("Title") },
                placeholder = { Text("e.g. 5 editing tricks nobody uses") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.notes,
                onValueChange = { value -> viewModel.update { copy(notes = value) } },
                label = { Text("Notes, outline or script") },
                minLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FormLabel("Platform")
            ChoiceChips(Platform.entries, form.platform, { it.label }, { value -> viewModel.update { copy(platform = value) } })
            FormLabel("Stage")
            ChoiceChips(IdeaStatus.entries, form.status, { it.label }, { value -> viewModel.update { copy(status = value) } })
            OutlinedTextField(
                value = form.tags,
                onValueChange = { value -> viewModel.update { copy(tags = value) } },
                label = { Text("Tags") },
                placeholder = { Text("tutorial, gear, series") },
                supportingText = { Text("Separate tags with commas") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (viewModel.isNew) {
                Text(
                    "Save this idea to write hooks for it and put it on the calendar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                HorizontalDivider()
                SectionHeader("Hooks", actionLabel = "Write a hook", onAction = { nav.hook(ideaId = viewModel.ideaId) })
                if (hooks.isEmpty()) {
                    Text(
                        "No hooks yet. A strong opening line is half the video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                hooks.forEach { hook ->
                    OutlinedCard(onClick = { nav.hook(id = hook.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text("“${hook.text}”", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                    }
                }
                SectionHeader(
                    "Schedule",
                    actionLabel = "Schedule post",
                    onAction = { nav.post(date = LocalDate.now(), ideaId = viewModel.ideaId) },
                )
                if (posts.isEmpty()) {
                    Text(
                        "Not on the calendar yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                posts.forEach { post ->
                    PostRow(post, onClick = { nav.post(post.id) }, onTogglePosted = { viewModel.setPosted(post, it) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete this idea?",
            message = "Its hooks and scheduled posts are kept, but they won't be linked to it anymore.",
            onConfirm = {
                confirmDelete = false
                viewModel.delete(nav::back)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
