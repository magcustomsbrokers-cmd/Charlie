@file:OptIn(ExperimentalMaterial3Api::class)

package com.creatordesk.app.ui.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.data.Platform
import com.creatordesk.app.data.ScheduledPost
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.components.CardShape
import com.creatordesk.app.ui.components.ChoiceChips
import com.creatordesk.app.ui.components.ConfirmDeleteDialog
import com.creatordesk.app.ui.components.EditorTopBar
import com.creatordesk.app.ui.components.EmptyCard
import com.creatordesk.app.ui.components.FormLabel
import com.creatordesk.app.ui.components.IdeaPicker
import com.creatordesk.app.ui.components.PostRow
import com.creatordesk.app.ui.components.TabTopBar
import com.creatordesk.app.util.firstDayOfWeek
import com.creatordesk.app.util.friendly
import com.creatordesk.app.util.label
import com.creatordesk.app.util.longLabel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    nav: AppNav,
    viewModel: CalendarViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dayPosts = state.postsByDate[state.selected].orEmpty()
    val monthPosts = state.monthPosts

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TabTopBar("Calendar", onSearch = nav::search, onSettings = nav::settings) {
                IconButton(onClick = viewModel::goToToday) { Icon(Icons.Outlined.Today, contentDescription = "Go to today") }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.post(date = state.selected) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Schedule") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::previousMonth) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month") }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.month.label(), style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${monthPosts.size} planned · ${monthPosts.count { it.posted }} posted",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = viewModel::nextMonth) { Icon(Icons.Filled.ChevronRight, contentDescription = "Next month") }
                }
            }
            item { MonthGrid(state.month, state.selected, state.postsByDate, viewModel::select) }
            item {
                Text(
                    state.selected.longLabel(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (dayPosts.isEmpty()) {
                item { EmptyCard("Nothing scheduled", "Tap Schedule to plan a post for this day.") }
            } else {
                items(dayPosts, key = { it.id }) { post ->
                    PostRow(
                        post = post,
                        onClick = { nav.post(post.id) },
                        onTogglePosted = { viewModel.setPosted(post, it) },
                        showDate = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    postsByDate: Map<LocalDate, List<ScheduledPost>>,
    onSelect: (LocalDate) -> Unit,
) {
    val firstDay = remember { firstDayOfWeek() }
    val weekDays = remember(firstDay) { (0L until 7L).map { firstDay.plus(it) } }
    val today = LocalDate.now()
    val offset = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val weeks = (offset + month.lengthOfMonth() + 6) / 7

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(8.dp)) {
            Row {
                weekDays.forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    )
                }
            }
            for (week in 0 until weeks) {
                Row {
                    for (column in 0 until 7) {
                        val dayNumber = week * 7 + column - offset + 1
                        Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                            if (dayNumber in 1..month.lengthOfMonth()) {
                                val date = month.atDay(dayNumber)
                                DayCell(
                                    date = date,
                                    isSelected = date == selected,
                                    isToday = date == today,
                                    posts = postsByDate[date].orEmpty(),
                                    onClick = { onSelect(date) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    posts: List<ScheduledPost>,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        isSelected -> colors.primary
        isToday -> colors.primaryContainer
        else -> Color.Transparent
    }
    val foreground = when {
        isSelected -> colors.onPrimary
        isToday -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    Column(
        Modifier
            .padding(2.dp)
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
            color = foreground,
        )
        Spacer(Modifier.height(3.dp))
        Row(Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            posts.take(3).forEach { post ->
                val dot = when {
                    isSelected -> colors.onPrimary
                    post.posted -> colors.tertiary
                    else -> colors.secondary
                }
                Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
            }
        }
    }
}

@Composable
fun PostEditorScreen(
    nav: AppNav,
    viewModel: PostEditorViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val form = viewModel.form
    val ideas by viewModel.ideas.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val onDelete: (() -> Unit)? = if (viewModel.isNew) null else { { confirmDelete = true } }

    Scaffold(
        topBar = {
            EditorTopBar(
                title = if (viewModel.isNew) "Schedule post" else "Edit post",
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
            OutlinedTextField(
                value = form.title,
                onValueChange = { value -> viewModel.update { copy(title = value) } },
                label = { Text("Post title") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            FormLabel("Platform")
            ChoiceChips(Platform.entries, form.platform, { it.label }, { value -> viewModel.update { copy(platform = value) } })

            FormLabel("When")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(form.date.friendly())
                }
                OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(form.time.friendly())
                }
            }

            IdeaPicker(ideas, form.ideaId, viewModel::linkIdea, Modifier.fillMaxWidth())

            OutlinedTextField(
                value = form.notes,
                onValueChange = { value -> viewModel.update { copy(notes = value) } },
                label = { Text("Caption or notes") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            Card(
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Posted", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Counts toward your weekly goal and marks the linked idea as published",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = form.posted, onCheckedChange = { value -> viewModel.update { copy(posted = value) } })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.update { copy(date = date) }
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val context = LocalContext.current
        val pickerState = rememberTimePickerState(
            initialHour = form.time.hour,
            initialMinute = form.time.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pick a time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.update { copy(time = LocalTime.of(pickerState.hour, pickerState.minute)) }
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
        )
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete this post?",
            message = "It will be removed from your calendar.",
            onConfirm = {
                confirmDelete = false
                viewModel.delete(nav::back)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
