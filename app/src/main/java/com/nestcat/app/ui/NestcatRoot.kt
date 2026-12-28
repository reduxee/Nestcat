package com.nestcat.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nestcat.app.ui.calendar.CalendarScreen
import com.nestcat.app.ui.components.NestcatBottomBar
import com.nestcat.app.ui.editor.EditorScreen
import com.nestcat.app.ui.home.HomeScreen
import com.nestcat.app.ui.journal.JournalScreen
import com.nestcat.app.ui.profile.ProfileScreen
import com.nestcat.app.util.DateUtils

object EditorRoute {
    const val pattern = "editor?dateKey={dateKey}&entryId={entryId}"
    fun create(dateKey: String, entryId: Long = -1L): String =
        "editor?dateKey=$dateKey&entryId=$entryId"
}

/** 页面顺序,用于判断切换方向(首页→手账→日历→我的→编辑器) */
private fun routeIndex(route: String?): Int = when (route) {
    "home" -> 0
    "journal" -> 1
    "calendar" -> 2
    "profile" -> 3
    EditorRoute.pattern -> 4
    else -> -1
}

@Composable
fun NestcatRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // 「我的」页里的二级页(素材/备份/关于)激活时隐藏底部 Dock
    var profileSubPageActive by remember { mutableStateOf(false) }
    val showBottomBar = currentRoute != EditorRoute.pattern &&
        !(currentRoute == "profile" && profileSubPageActive)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NestcatBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAdd = {
                        navController.navigate(EditorRoute.create(DateUtils.todayKey()))
                    }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
            enterTransition = {
                // 顺序切换:新页面从右边滑进来;往回切:从左边滑进来
                val forward = routeIndex(targetState.destination.route) >=
                    routeIndex(initialState.destination.route)
                if (forward) {
                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it } +
                        fadeIn(tween(220))
                } else {
                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it } +
                        fadeIn(tween(220))
                }
            },
            exitTransition = {
                val forward = routeIndex(targetState.destination.route) >=
                    routeIndex(initialState.destination.route)
                if (forward) {
                    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it } +
                        fadeOut(tween(180))
                } else {
                    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it } +
                        fadeOut(tween(180))
                }
            }
        ) {
            composable("home") { HomeScreen(navController) }
            composable("journal") { JournalScreen(navController) }
            composable("calendar") { CalendarScreen(navController) }
            composable("profile") {
                ProfileScreen(onSubPageActiveChange = { profileSubPageActive = it })
            }
            composable(
                route = EditorRoute.pattern,
                arguments = listOf(
                    navArgument("dateKey") {
                        type = NavType.StringType
                        defaultValue = DateUtils.todayKey()
                    },
                    navArgument("entryId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val dateKey = entry.arguments?.getString("dateKey") ?: DateUtils.todayKey()
                val entryId = entry.arguments?.getLong("entryId") ?: -1L
                EditorScreen(navController = navController, dateKey = dateKey, entryId = entryId)
            }
        }
    }
}
