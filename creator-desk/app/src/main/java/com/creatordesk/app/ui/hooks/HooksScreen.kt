@file:OptIn(ExperimentalMaterial3Api::class)

package com.creatordesk.app.ui.hooks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.data.HookStyle
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.components.CardShape
import com.creatordesk.app.ui.components.ChoiceChips
import com.creatordesk.app.ui.components.ConfirmDeleteDialog
import com.creatordesk.app.ui.components.EditorTopBar
import com.creatordesk.app.ui.components.EmptyState
import com.creatordesk.app.ui.components.FormLabel
import com.creatordesk.app.ui.components.HookCard
import com.creatordesk.app.ui.components.IdeaPicker
import com.creatordesk.app.ui.components.TabTopBar
import kotlinx.coroutines.launch

@Composable
fun HooksScreen(
    nav: AppNav,
    viewModel: HooksViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TabTopBar("Hooks", onSearch = nav::search, onSettings = nav::settings) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.hook() },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Write hook") },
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
                        selected = state.favoritesOnly,
                        onClick = viewModel::toggleFavoritesOnly,
                        label = { Text("Favorites") },
                        leadingIcon = {
                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                        },
                    )
                }
                items(HookStyle.entries) { style ->
                    FilterChip(
                        selected = state.style == style,
                        onClick = { viewModel.setStyle(if (state.style == style) null else style) },
                        label = { Text(style.label) },
                    )
                }
            }

            when {
                state.loading -> Unit
                state.total == 0 -> EmptyState(
                    icon = Icons.Outlined.FormatQuote,
                    title = "Write your first hook",
                    message = "Hooks are the first line viewers hear. Save the good ones here and reuse them anywhere.",
                    actionLabel = "Write a hook",
                    onAction = { nav.hook() },
                )
                state.hooks.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.FormatQuote,
                    title = "No hooks match",
                    message = "Try a different filter.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.hooks, key = { it.hook.id }) { item ->
                        HookCard(
                            item = item,
                            onClick = { nav.hook(id = item.hook.id) },
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.hook.text))
                                scope.launch { snackbar.showSnackbar("Hook copied") }
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(item.hook) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HookEditorScreen(
    nav: AppNav,
    viewModel: HookEditorViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val ideas by viewModel.ideas.collectAsStateWithLifecycle()
    val metrics = HookMetrics.of(form.text)
    var confirmDelete by remember { mutableStateOf(false) }
    val onDelete: (() -> Unit)? = if (viewModel.isNew) null else { { confirmDelete = true } }

    Scaffold(
        topBar = {
            EditorTopBar(
                title = if (viewModel.isNew) "New hook" else "Edit hook",
                onBack = nav::back,
                onSave = { viewModel.save(nav::back) },
                canSave = viewModel.canSave,
                onDelete = onDelete,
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
            FormLabel("Style")
            ChoiceChips(HookStyle.entries, form.style, { it.label }, { value -> viewModel.update { copy(style = value) } })

            OutlinedTextField(
                value = form.text,
                onValueChange = { value -> viewModel.update { copy(text = value) } },
                label = { Text("Your hook") },
                placeholder = { Text("The first line your audience hears") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                supportingText = {
                    Text("${metrics.words} words · about ${metrics.seconds}s to say · ${metrics.characters} characters")
                },
                modifier = Modifier.fillMaxWidth(),
            )

            HookTip(metrics.words)

            FormLabel("Start from a template")
            form.style.templates.forEach { template ->
                OutlinedCard(
                    onClick = { viewModel.update { copy(text = template) } },
                    shape = CardShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(template, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                }
            }

            FormLabel("Link to an idea")
            IdeaPicker(ideas, form.ideaId, { value -> viewModel.update { copy(ideaId = value) } }, Modifier.fillMaxWidth())

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Favorite", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Favorites stay at the top of your list",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = form.favorite, onCheckedChange = { value -> viewModel.update { copy(favorite = value) } })
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete this hook?",
            message = "This can't be undone.",
            onConfirm = {
                confirmDelete = false
                viewModel.delete(nav::back)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun HookTip(words: Int) {
    val (message, good) = when {
        words == 0 -> "Great hooks grab attention in the first 3 seconds. Pick a style and start from a template." to false
        words <= 12 -> "Short and punchy. This fits in the first 3 seconds." to true
        else -> "Try trimming to about 12 words so it lands in the first 3 seconds." to false
    }
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (good) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (good) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.TipsAndUpdates, contentDescription = null)
            Spacer(Modifier.size(12.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
