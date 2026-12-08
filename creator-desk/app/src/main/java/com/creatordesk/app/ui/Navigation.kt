package com.creatordesk.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.creatordesk.app.ui.calendar.CalendarScreen
import com.creatordesk.app.ui.calendar.PostEditorScreen
import com.creatordesk.app.ui.dashboard.DashboardScreen
import com.creatordesk.app.ui.hooks.HookEditorScreen
import com.creatordesk.app.ui.hooks.HooksScreen
import com.creatordesk.app.ui.ideas.IdeaEditorScreen
import com.creatordesk.app.ui.ideas.IdeasScreen
import com.creatordesk.app.ui.search.SearchScreen
import com.creatordesk.app.ui.settings.SettingsScreen
import java.time.LocalDate

object Routes {
    const val DASHBOARD = "dashboard"
    const val IDEAS = "ideas"
    const val HOOKS = "hooks"
    const val CALENDAR = "calendar"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val IDEA = "idea/{id}"
    const val HOOK = "hook/{id}?ideaId={ideaId}"
    const val POST = "post/{id}?date={date}&ideaId={ideaId}"

    const val NO_ID = -1L
    const val NO_DATE = Long.MIN_VALUE
}

/** Thin wrapper so screens don't depend on route strings. */
class AppNav(private val nav: NavHostController) {
    fun back() {
        if (nav.previousBackStackEntry != null) nav.popBackStack()
    }

    fun search() = nav.navigate(Routes.SEARCH)
    fun settings() = nav.navigate(Routes.SETTINGS)
    fun idea(id: Long = 0L) = nav.navigate("idea/$id")
    fun hook(id: Long = 0L, ideaId: Long = Routes.NO_ID) = nav.navigate("hook/$id?ideaId=$ideaId")
    fun post(id: Long = 0L, date: LocalDate? = null, ideaId: Long = Routes.NO_ID) =
        nav.navigate("post/$id?date=${date?.toEpochDay() ?: Routes.NO_DATE}&ideaId=$ideaId")

    fun tab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class Tab(val route: String, val label: String, val selectedIcon: ImageVector, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DASHBOARD, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(Routes.IDEAS, "Ideas", Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
    Tab(Routes.HOOKS, "Hooks", Icons.Filled.FormatQuote, Icons.Outlined.FormatQuote),
    Tab(Routes.CALENDAR, "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
)

@Composable
fun CreatorDeskRoot() {
    val navController = rememberNavController()
    val nav = remember(navController) { AppNav(navController) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.tab(tab.route) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(180)) },
        ) {
            composable(Routes.DASHBOARD) { DashboardScreen(nav) }
            composable(Routes.IDEAS) { IdeasScreen(nav) }
            composable(Routes.HOOKS) { HooksScreen(nav) }
            composable(Routes.CALENDAR) { CalendarScreen(nav) }
            composable(Routes.SEARCH) { SearchScreen(nav) }
            composable(Routes.SETTINGS) { SettingsScreen(nav) }
            composable(
                Routes.IDEA,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { IdeaEditorScreen(nav) }
            composable(
                Routes.HOOK,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("ideaId") { type = NavType.LongType; defaultValue = Routes.NO_ID },
                ),
            ) { HookEditorScreen(nav) }
            composable(
                Routes.POST,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("date") { type = NavType.LongType; defaultValue = Routes.NO_DATE },
                    navArgument("ideaId") { type = NavType.LongType; defaultValue = Routes.NO_ID },
                ),
            ) { PostEditorScreen(nav) }
        }
    }
}
