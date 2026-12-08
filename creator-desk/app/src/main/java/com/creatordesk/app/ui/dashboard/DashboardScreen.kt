@file:OptIn(ExperimentalMaterial3Api::class)

package com.creatordesk.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.data.IdeaStatus
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.Routes
import com.creatordesk.app.ui.components.CardShape
import com.creatordesk.app.ui.components.EmptyCard
import com.creatordesk.app.ui.components.IdeaCard
import com.creatordesk.app.ui.components.PostRow
import com.creatordesk.app.ui.components.SectionHeader
import com.creatordesk.app.ui.components.TabTopBar
import com.creatordesk.app.ui.components.color
import com.creatordesk.app.util.longLabel
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardScreen(
    nav: AppNav,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TabTopBar("Creator Desk", onSearch = nav::search, onSettings = nav::settings) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Greeting() }
            item { WeeklyGoalCard(state) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(Icons.Outlined.Lightbulb, state.totalIdeas, "Ideas", Modifier.weight(1f)) { nav.tab(Routes.IDEAS) }
                    StatCard(Icons.Outlined.Videocam, state.inProduction, "In production", Modifier.weight(1f)) { nav.tab(Routes.IDEAS) }
                    StatCard(Icons.Outlined.FormatQuote, state.hookCount, "Hooks", Modifier.weight(1f)) { nav.tab(Routes.HOOKS) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAction(Icons.Outlined.Lightbulb, "New idea", Modifier.weight(1f)) { nav.idea() }
                    QuickAction(Icons.Outlined.FormatQuote, "Write hook", Modifier.weight(1f)) { nav.hook() }
                    QuickAction(Icons.Outlined.EditCalendar, "Schedule", Modifier.weight(1f)) { nav.post(date = LocalDate.now()) }
                }
            }

            if (state.overdue.isNotEmpty()) {
                item { SectionHeader("Needs attention", Modifier.padding(top = 8.dp)) }
                items(state.overdue, key = { "overdue-${it.id}" }) { post ->
                    PostRow(post, onClick = { nav.post(post.id) }, onTogglePosted = { viewModel.setPosted(post, it) })
                }
            }

            item {
                SectionHeader("Up next", Modifier.padding(top = 8.dp), actionLabel = "Calendar", onAction = { nav.tab(Routes.CALENDAR) })
            }
            if (state.upcoming.isEmpty()) {
                item { EmptyCard("Nothing scheduled yet", "Plan your next post so you never miss a week.") }
            } else {
                items(state.upcoming, key = { "upcoming-${it.id}" }) { post ->
                    PostRow(post, onClick = { nav.post(post.id) }, onTogglePosted = { viewModel.setPosted(post, it) })
                }
            }

            item { SectionHeader("Content pipeline", Modifier.padding(top = 8.dp)) }
            item { PipelineCard(state.pipeline, state.totalPosted) }

            if (state.recentIdeas.isNotEmpty()) {
                item {
                    SectionHeader("Recent ideas", Modifier.padding(top = 8.dp), actionLabel = "See all", onAction = { nav.tab(Routes.IDEAS) })
                }
                items(state.recentIdeas, key = { "idea-${it.id}" }) { idea ->
                    IdeaCard(idea, onClick = { nav.idea(idea.id) })
                }
            }
        }
    }
}

@Composable
private fun Greeting() {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(
            LocalDate.now().longLabel(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("$greeting 👋", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun WeeklyGoalCard(state: DashboardState) {
    val goal = state.weeklyGoal.coerceAtLeast(1)
    val reached = state.weekPosted >= goal
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("This week", style = MaterialTheme.typography.labelLarge)
                    Text("${state.weekPosted} of $goal posts", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        when {
                            reached -> "Goal reached. Nice work!"
                            state.weekScheduledLeft > 0 -> "${goal - state.weekPosted} to go · ${state.weekScheduledLeft} scheduled"
                            else -> "${goal - state.weekPosted} to go · nothing scheduled yet"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                ) {
                    Column(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("${state.streakWeeks}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("week streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { (state.weekPosted.toFloat() / goal).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, value: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text("$value", style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier, shape = CardShape) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
private fun PipelineCard(pipeline: List<Pair<IdeaStatus, Int>>, totalPosted: Int) {
    val max = (pipeline.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            pipeline.forEach { (status, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(status.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(84.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(count.toFloat() / max)
                                .clip(RoundedCornerShape(50))
                                .background(status.color()),
                        )
                    }
                    Text(
                        "$count",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(32.dp),
                    )
                }
            }
            Text(
                "$totalPosted posts published in total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
