package io.github.suricatoaviones.spentztrackr.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.TrackingType
import io.github.suricatoaviones.spentztrackr.feature.ai.AiImportScreen
import io.github.suricatoaviones.spentztrackr.feature.ai.AiScreen
import io.github.suricatoaviones.spentztrackr.feature.ai.AiSettingsScreen
import io.github.suricatoaviones.spentztrackr.feature.ai.AiStatementScreen
import io.github.suricatoaviones.spentztrackr.feature.backup.BackupScreen
import io.github.suricatoaviones.spentztrackr.feature.cards.CardDetailScreen
import io.github.suricatoaviones.spentztrackr.feature.cards.CardFormScreen
import io.github.suricatoaviones.spentztrackr.feature.cards.CardsScreen
import io.github.suricatoaviones.spentztrackr.feature.catalog.CategoriesScreen
import io.github.suricatoaviones.spentztrackr.feature.catalog.CategoryFormScreen
import io.github.suricatoaviones.spentztrackr.feature.catalog.SourcesScreen
import io.github.suricatoaviones.spentztrackr.feature.expenses.ExpenseDetailScreen
import io.github.suricatoaviones.spentztrackr.feature.expenses.ExpenseFormScreen
import io.github.suricatoaviones.spentztrackr.feature.expenses.ExpensesScreen
import io.github.suricatoaviones.spentztrackr.feature.home.HomeScreen
import io.github.suricatoaviones.spentztrackr.feature.incomes.IncomeDetailScreen
import io.github.suricatoaviones.spentztrackr.feature.incomes.IncomeFormScreen
import io.github.suricatoaviones.spentztrackr.feature.incomes.IncomesScreen
import io.github.suricatoaviones.spentztrackr.feature.plan.RecurringFormScreen
import io.github.suricatoaviones.spentztrackr.feature.plan.RecurringScreen
import io.github.suricatoaviones.spentztrackr.feature.plan.SavingsDetailScreen
import io.github.suricatoaviones.spentztrackr.feature.plan.SavingsFormScreen
import io.github.suricatoaviones.spentztrackr.feature.plan.SavingsScreen
import io.github.suricatoaviones.spentztrackr.feature.rates.RatesScreen
import io.github.suricatoaviones.spentztrackr.feature.reports.ReportsScreen
import io.github.suricatoaviones.spentztrackr.feature.settings.SettingsScreen
import io.github.suricatoaviones.spentztrackr.widget.DeepLinkRouter
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks

/**
 * App principal tras el onboarding. La pestaña Ingresos solo aparece si el
 * usuario registra ingresos (`tracking_type` del backend, docs/04).
 */
@Composable
fun MainNavHost(
    navController: NavHostController = rememberNavController(),
    viewModel: MainNavViewModel = hiltViewModel(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val trackingType = preferences?.trackingType ?: TrackingType.BOTH
    val pendingDeepLink by DeepLinkRouter.pending.collectAsStateWithLifecycle()

    // Fase 10: deep links de widgets. Si llegan antes del onboarding, esperan
    // aquí hasta que el grafo principal está compuesto.
    LaunchedEffect(pendingDeepLink) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        WidgetDeepLinks.destination(link)?.let { destination ->
            if (destination.isTab) {
                navController.navigateToTab(destination.route)
            } else {
                navController.navigate(destination.route) { launchSingleTop = true }
            }
        }
        DeepLinkRouter.consume()
    }

    val tabs =
        buildList {
            add(Tab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home))
            if (trackingType != TrackingType.INCOME) {
                add(Tab(Routes.EXPENSES, R.string.nav_expenses, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong))
            }
            if (trackingType != TrackingType.EXPENSES) {
                add(Tab(Routes.INCOMES, R.string.nav_incomes, Icons.Filled.Payments, Icons.Outlined.Payments))
            }
            add(Tab(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings))
        }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val selected =
                        currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navController.navigateToTab(tab.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onAddExpense = { navController.navigate(Routes.expenseForm()) },
                    onAddIncome = { navController.navigate(Routes.incomeForm()) },
                    onOpenExpense = { id -> navController.navigate(Routes.expenseDetail(id)) },
                    onOpenIncome = { id -> navController.navigate(Routes.incomeDetail(id)) },
                    onOpenSettings = { navController.navigateToTab(Routes.SETTINGS) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    onOpenAi = { navController.navigate(Routes.AI) },
                )
            }
            composable(Routes.EXPENSES) {
                ExpensesScreen(
                    onAddExpense = { navController.navigate(Routes.expenseForm()) },
                    onOpenExpense = { id -> navController.navigate(Routes.expenseDetail(id)) },
                )
            }
            composable(Routes.INCOMES) {
                IncomesScreen(
                    onAddIncome = { navController.navigate(Routes.incomeForm()) },
                    onOpenIncome = { id -> navController.navigate(Routes.incomeDetail(id)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onConnectServer = { navController.navigate(Routes.serverLogin(fromSettings = true)) },
                    onOpenCatalogs = { navController.navigate(Routes.CATEGORIES) },
                    onOpenSources = { navController.navigate(Routes.SOURCES) },
                    onOpenRates = { navController.navigate(Routes.RATES) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                    onOpenSavings = { navController.navigate(Routes.SAVINGS) },
                    onOpenCards = { navController.navigate(Routes.CARDS) },
                    onOpenAi = { navController.navigate(Routes.AI) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                )
            }

            composable(
                route = Routes.EXPENSE_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { entry ->
                ExpenseFormScreen(
                    editingId =
                        entry.arguments
                            ?.getString(Routes.ARG_EDITING)
                            .orEmpty()
                            .toLongOrNull(),
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.EXPENSE_DETAIL,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EXPENSE_ID) { type = NavType.LongType },
                    ),
            ) { entry ->
                ExpenseDetailScreen(
                    expenseId = entry.arguments?.getLong(Routes.ARG_EXPENSE_ID) ?: return@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { editing -> navController.navigate(Routes.expenseForm(editing)) },
                )
            }

            composable(
                route = Routes.INCOME_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { entry ->
                IncomeFormScreen(
                    editingId =
                        entry.arguments
                            ?.getString(Routes.ARG_EDITING)
                            .orEmpty()
                            .toLongOrNull(),
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.INCOME_DETAIL,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EXPENSE_ID) { type = NavType.LongType },
                    ),
            ) { entry ->
                IncomeDetailScreen(
                    incomeId = entry.arguments?.getLong(Routes.ARG_EXPENSE_ID) ?: return@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { editing -> navController.navigate(Routes.incomeForm(editing)) },
                )
            }

            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    onNewCategory = { type ->
                        navController.navigate(Routes.categoryForm(type = type.value))
                    },
                    onEditCategory = { id -> navController.navigate(Routes.categoryForm(editing = id)) },
                )
            }

            composable(
                route = Routes.CATEGORY_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument(Routes.ARG_CATEGORY_TYPE) {
                            type = NavType.StringType
                            defaultValue = "expense"
                        },
                    ),
            ) { entry ->
                val editingRaw = entry.arguments?.getString(Routes.ARG_EDITING).orEmpty()
                val typeRaw = entry.arguments?.getString(Routes.ARG_CATEGORY_TYPE).orEmpty()
                CategoryFormScreen(
                    editingId = editingRaw.toLongOrNull(),
                    defaultType = if (typeRaw == "income") CategoryType.INCOME else CategoryType.EXPENSE,
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(Routes.SOURCES) {
                SourcesScreen()
            }

            composable(Routes.RATES) {
                RatesScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.REPORTS) {
                ReportsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAiStatement = { navController.navigate(Routes.AI_STATEMENT) },
                )
            }

            composable(Routes.RECURRING) {
                RecurringScreen(
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.recurringForm()) },
                    onEdit = { id -> navController.navigate(Routes.recurringForm(id)) },
                )
            }

            composable(
                route = Routes.RECURRING_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { entry ->
                RecurringFormScreen(
                    editingId =
                        entry.arguments
                            ?.getString(Routes.ARG_EDITING)
                            .orEmpty()
                            .toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(Routes.SAVINGS) {
                SavingsScreen(
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.savingsForm()) },
                    onOpen = { id -> navController.navigate(Routes.savingsDetail(id)) },
                )
            }

            composable(
                route = Routes.SAVINGS_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { entry ->
                SavingsFormScreen(
                    editingId =
                        entry.arguments
                            ?.getString(Routes.ARG_EDITING)
                            .orEmpty()
                            .toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.SAVINGS_DETAIL,
                arguments = listOf(navArgument(Routes.ARG_EXPENSE_ID) { type = NavType.LongType }),
            ) { entry ->
                SavingsDetailScreen(
                    goalId = entry.arguments?.getLong(Routes.ARG_EXPENSE_ID) ?: return@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.savingsForm(id)) },
                )
            }

            composable(Routes.CARDS) {
                CardsScreen(
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.cardForm()) },
                    onOpen = { id -> navController.navigate(Routes.cardDetail(id)) },
                )
            }

            composable(
                route = Routes.CARD_FORM,
                arguments =
                    listOf(
                        navArgument(Routes.ARG_EDITING) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { entry ->
                CardFormScreen(
                    editingId =
                        entry.arguments
                            ?.getString(Routes.ARG_EDITING)
                            .orEmpty()
                            .toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.CARD_DETAIL,
                arguments = listOf(navArgument(Routes.ARG_EXPENSE_ID) { type = NavType.LongType }),
            ) { entry ->
                CardDetailScreen(
                    cardId = entry.arguments?.getLong(Routes.ARG_EXPENSE_ID) ?: return@composable,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.cardForm(id)) },
                )
            }

            composable(Routes.AI) {
                AiScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.AI_SETTINGS) },
                    onOpenStatement = { navController.navigate(Routes.AI_STATEMENT) },
                    onOpenImport = { navController.navigate(Routes.AI_IMPORT) },
                    onOpenExpenseForm = { navController.navigate(Routes.expenseForm()) },
                )
            }

            composable(Routes.AI_SETTINGS) {
                AiSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.AI_STATEMENT) {
                AiStatementScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.AI_SETTINGS) },
                )
            }

            composable(Routes.AI_IMPORT) {
                AiImportScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.AI_SETTINGS) },
                )
            }

            composable(Routes.BACKUP) {
                BackupScreen(onBack = { navController.popBackStack() })
            }

            serverLoginDestination(navController)
        }
    }
}

private data class Tab(
    val route: String,
    val labelRes: Int,
    val iconSelected: androidx.compose.ui.graphics.vector.ImageVector,
    val iconUnselected: androidx.compose.ui.graphics.vector.ImageVector,
)

/** Patrón estándar de tabs: singleTop + estado salvado/restaurado. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
