package com.creatordesk.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.creatordesk.app.data.AppSettings
import com.creatordesk.app.data.CreatorRepository
import com.creatordesk.app.data.Idea
import com.creatordesk.app.data.IdeaStatus
import com.creatordesk.app.data.Progress
import com.creatordesk.app.data.ScheduledPost
import com.creatordesk.app.data.SettingsStore
import com.creatordesk.app.util.firstDayOfWeek
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class DashboardState(
    val loading: Boolean = true,
    val totalIdeas: Int = 0,
    val inProduction: Int = 0,
    val hookCount: Int = 0,
    val weekPosted: Int = 0,
    val weekScheduledLeft: Int = 0,
    val weeklyGoal: Int = 3,
    val streakWeeks: Int = 0,
    val totalPosted: Int = 0,
    val pipeline: List<Pair<IdeaStatus, Int>> = emptyList(),
    val upcoming: List<ScheduledPost> = emptyList(),
    val overdue: List<ScheduledPost> = emptyList(),
    val recentIdeas: List<Idea> = emptyList(),
)

class DashboardViewModel(
    private val repository: CreatorRepository,
    settings: SettingsStore,
) : ViewModel() {

    val state: StateFlow<DashboardState> =
        combine(repository.ideas, repository.hookCount, repository.posts, settings.state) { ideas, hooks, posts, prefs ->
            buildState(ideas, hooks, posts, prefs)
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    fun setPosted(post: ScheduledPost, posted: Boolean) {
        viewModelScope.launch { repository.setPosted(post, posted) }
    }

    private fun buildState(
        ideas: List<Idea>,
        hookCount: Int,
        posts: List<ScheduledPost>,
        settings: AppSettings,
    ): DashboardState {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val firstDay = firstDayOfWeek()
        val weekStart = Progress.weekStart(today, firstDay)
        val weekEndMillis = weekStart.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val publishedDates = posts.filter { it.posted }.map { Progress.publishedDate(it, zone) }
        val pending = posts.filter { !it.posted }

        return DashboardState(
            loading = false,
            totalIdeas = ideas.size,
            inProduction = ideas.count { it.status != IdeaStatus.IDEA && it.status != IdeaStatus.PUBLISHED },
            hookCount = hookCount,
            weekPosted = Progress.countInWeek(publishedDates, weekStart),
            weekScheduledLeft = pending.count { it.scheduledAt in now until weekEndMillis },
            weeklyGoal = settings.weeklyGoal,
            streakWeeks = Progress.weeklyStreak(publishedDates, today, firstDay),
            totalPosted = publishedDates.size,
            pipeline = IdeaStatus.entries.map { status -> status to ideas.count { it.status == status } },
            upcoming = pending.filter { it.scheduledAt >= now }.take(5),
            overdue = pending.filter { it.scheduledAt < now }.takeLast(5).reversed(),
            recentIdeas = ideas.sortedByDescending { it.updatedAt }.take(3),
        )
    }
}
