package com.dayglass.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dayglass.app.ui.DayglassViewModelFactory
import com.dayglass.app.ui.screens.calendar.CalendarScreen
import com.dayglass.app.ui.screens.calendar.CalendarViewModel
import com.dayglass.app.ui.screens.components.EventEditorSheet
import com.dayglass.app.ui.screens.components.ExpenseEditorSheet
import com.dayglass.app.ui.screens.expenses.ExpensesScreen
import com.dayglass.app.ui.screens.expenses.ExpensesViewModel
import com.dayglass.app.ui.screens.components.GoalEditorSheet
import com.dayglass.app.ui.screens.components.IdeaEditorSheet
import com.dayglass.app.ui.screens.components.NoteEditorSheet
import com.dayglass.app.ui.screens.components.QuickCaptureSheet
import com.dayglass.app.ui.screens.components.QuickCaptureType
import com.dayglass.app.ui.screens.components.TaskEditorSheet
import com.dayglass.app.ui.screens.goals.GoalDetailScreen
import com.dayglass.app.ui.screens.goals.GoalsScreen
import com.dayglass.app.ui.screens.goals.GoalsViewModel
import com.dayglass.app.ui.screens.home.HomeScreen
import com.dayglass.app.ui.screens.home.HomeViewModel
import com.dayglass.app.ui.screens.ideas.IdeasScreen
import com.dayglass.app.ui.screens.ideas.IdeasViewModel
import com.dayglass.app.ui.screens.progress.ProgressScreen
import com.dayglass.app.ui.screens.progress.ProgressViewModel
import com.dayglass.app.ui.screens.search.SearchScreen
import com.dayglass.app.ui.screens.search.SearchViewModel
import com.dayglass.app.ui.screens.settings.SettingsScreen
import com.dayglass.app.ui.screens.settings.SettingsViewModel
import com.dayglass.app.ui.theme.DayglassRadii
import com.dayglass.app.ui.theme.DayglassSpacing
import com.dayglass.app.ui.theme.LiquidGlassBackground
import com.dayglass.app.ui.theme.LocalDayglassPalette
import com.dayglass.app.ui.theme.neumorphicShadow
import java.time.LocalDate

sealed class TopLevelDestination(
    val route: String,
    val label: String,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector
) {
    data object Home : TopLevelDestination("home", "Home", Icons.Outlined.Home, Icons.Filled.Home)
    data object Goals : TopLevelDestination("goals", "Goals", Icons.Outlined.Flag, Icons.Filled.Flag)
    data object Calendar : TopLevelDestination("calendar", "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth)
    data object Expenses : TopLevelDestination("expenses", "Expenses", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet)
    data object Ideas : TopLevelDestination("ideas", "Ideas", Icons.Outlined.Lightbulb, Icons.Filled.Lightbulb)
    data object Progress : TopLevelDestination("progress", "Progress", Icons.Outlined.BarChart, Icons.Filled.BarChart)
}

object SecondaryRoutes {
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val GOAL_DETAIL = "goal_detail/{goalId}"
    fun goalDetail(goalId: Long) = "goal_detail/$goalId"
}

@Composable
fun DayglassAppRoot(factory: DayglassViewModelFactory) {
    val navController = rememberNavController()
    val palette = LocalDayglassPalette.current

    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val goalsViewModel: GoalsViewModel = viewModel(factory = factory)
    val calendarViewModel: CalendarViewModel = viewModel(factory = factory)
    val ideasViewModel: IdeasViewModel = viewModel(factory = factory)
    val progressViewModel: ProgressViewModel = viewModel(factory = factory)
    val searchViewModel: SearchViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
    val expensesViewModel: ExpensesViewModel = viewModel(factory = factory)

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val expensesState by expensesViewModel.uiState.collectAsStateWithLifecycle()

    val topDestinations = listOf(
        TopLevelDestination.Home,
        TopLevelDestination.Goals,
        TopLevelDestination.Calendar,
        TopLevelDestination.Expenses,
        TopLevelDestination.Ideas,
        TopLevelDestination.Progress
    )
    val topRoutes = topDestinations.map { it.route }.toSet()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in topRoutes

    var showQuickCaptureSheet by remember { mutableStateOf(false) }
    var activeCaptureEditor by remember { mutableStateOf<QuickCaptureType?>(null) }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LiquidGlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomBar) {
                    val capsuleShape = RoundedCornerShape(50)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .height(58.dp)
                            .then(
                                if (palette.isNeumorphic) {
                                    Modifier.neumorphicShadow(
                                        cornerRadius = 29.dp,
                                        lightColor = palette.neuLightShadow,
                                        darkColor = palette.neuDarkShadow,
                                        surfaceColor = palette.bottomBarBg,
                                        offset = 5.dp,
                                        blurRadius = 10.dp
                                    )
                                } else {
                                    Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = capsuleShape,
                                        ambientColor = Color.Black.copy(alpha = 0.25f),
                                        spotColor = Color.Black.copy(alpha = 0.25f)
                                    )
                                }
                            )
                            .clip(capsuleShape)
                            .background(palette.bottomBarBg)
                            .border(1.dp, palette.glassBorder, capsuleShape)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val pillColor by animateColorAsState(
                                targetValue = when {
                                    selected && palette.isDark -> Color.White.copy(alpha = 0.14f)
                                    selected -> palette.accentPurple.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                },
                                label = "navPillBg"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = when {
                                    selected && palette.isDark -> Color.White
                                    selected -> palette.accentPurple
                                    else -> palette.textMuted
                                },
                                label = "navIconTint"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(capsuleShape)
                                    .background(pillColor)
                                    .clickable(role = Role.Tab) { navigateTop(dest.route) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.filledIcon else dest.outlinedIcon,
                                    contentDescription = dest.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showBottomBar) {
                    FloatingActionButton(
                        onClick = { showQuickCaptureSheet = true },
                        shape = CircleShape,
                        containerColor = palette.accentPurple,
                        contentColor = Color.White
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Quick Capture")
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = TopLevelDestination.Home.route
                ) {
                    composable(TopLevelDestination.Home.route) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onOpenCalendar = { navigateTop(TopLevelDestination.Calendar.route) },
                            onOpenSearch = { navController.navigate(SecondaryRoutes.SEARCH) },
                            onOpenSettings = { navController.navigate(SecondaryRoutes.SETTINGS) },
                            onOpenExpenses = { navigateTop(TopLevelDestination.Expenses.route) },
                            onOpenGoalDetail = { id -> navController.navigate(SecondaryRoutes.goalDetail(id)) }
                        )
                    }
                    composable(TopLevelDestination.Goals.route) {
                        GoalsScreen(
                            viewModel = goalsViewModel,
                            onOpenGoalDetail = { id -> navController.navigate(SecondaryRoutes.goalDetail(id)) }
                        )
                    }
                    composable(TopLevelDestination.Calendar.route) {
                        CalendarScreen(
                            viewModel = calendarViewModel,
                            onOpenGoalDetail = { id -> navController.navigate(SecondaryRoutes.goalDetail(id)) }
                        )
                    }
                    composable(TopLevelDestination.Ideas.route) {
                        IdeasScreen(viewModel = ideasViewModel)
                    }
                    composable(TopLevelDestination.Progress.route) {
                        ProgressScreen(viewModel = progressViewModel)
                    }
                    composable(SecondaryRoutes.SEARCH) {
                        SearchScreen(
                            viewModel = searchViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenGoalDetail = { id -> navController.navigate(SecondaryRoutes.goalDetail(id)) }
                        )
                    }
                    composable(TopLevelDestination.Expenses.route) {
                        ExpensesScreen(viewModel = expensesViewModel)
                    }
                    composable(SecondaryRoutes.SETTINGS) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = SecondaryRoutes.GOAL_DETAIL,
                        arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                    ) { entry ->
                        val goalId = entry.arguments?.getLong("goalId") ?: -1L
                        GoalDetailScreen(
                            goalId = goalId,
                            viewModel = goalsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showQuickCaptureSheet) {
        QuickCaptureSheet(
            onDismiss = { showQuickCaptureSheet = false },
            onSelectType = { type ->
                showQuickCaptureSheet = false
                activeCaptureEditor = type
            }
        )
    }

    when (activeCaptureEditor) {
        QuickCaptureType.TASK -> TaskEditorSheet(
            initialDate = LocalDate.now(),
            goals = homeState.allGoals,
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, desc, date, mins, prio, goalId, remind ->
                homeViewModel.saveTask(null, title, desc, date, mins, prio, goalId, remind)
            }
        )
        QuickCaptureType.GOAL -> GoalEditorSheet(
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, desc, cat, status, prio, start, target, remind ->
                goalsViewModel.saveGoal(null, title, desc, cat, status, prio, start, target, enableDeadlineReminder = remind)
            }
        )
        QuickCaptureType.EVENT -> EventEditorSheet(
            initialDate = LocalDate.now(),
            goals = homeState.allGoals,
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, desc, date, start, end, cat, prio, loc, goalId, remind ->
                homeViewModel.saveEvent(title, desc, date, start, end, cat, prio, loc, goalId, remind)
            }
        )
        QuickCaptureType.IDEA -> IdeaEditorSheet(
            goals = homeState.allGoals,
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, desc, cat, tags, goalId, fav ->
                ideasViewModel.saveIdea(null, title, desc, cat, tags, goalId, fav)
            }
        )
        QuickCaptureType.EXPENSE -> ExpenseEditorSheet(
            goals = homeState.allGoals,
            accountNames = expensesState.accounts.map { it.account.name },
            categoryNames = expensesState.categories.map { it.category.name }.distinct(),
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, amt, txType, catName, date, timeMins, acc, toAcc, notes, goalId ->
                homeViewModel.saveExpense(title, amt, txType, catName, date, timeMins, acc, toAcc, notes, goalId)
            }
        )
        QuickCaptureType.NOTE -> NoteEditorSheet(
            goals = homeState.allGoals,
            onDismiss = { activeCaptureEditor = null },
            onSave = { title, content, goalId, pinned ->
                ideasViewModel.saveNote(null, title, content, goalId, pinned)
            }
        )
        null -> Unit
    }
}
