package com.example.exspending.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.InsertChart
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.exspending.data.ExspendingRepository
import com.example.exspending.domain.CategoryType
import com.example.exspending.ui.components.GlassNavigationBar
import com.example.exspending.ui.components.NavigationTab
import com.example.exspending.ui.components.glassSource
import com.example.exspending.ui.components.rememberGlassBackdrop
import com.example.exspending.ui.overview.OverviewScreen
import com.example.exspending.ui.overview.OverviewViewModel
import com.example.exspending.ui.settings.CategoriesScreen
import com.example.exspending.ui.settings.CategoriesViewModel
import com.example.exspending.ui.settings.CategoryCreateScreen
import com.example.exspending.ui.settings.SettingsScreen
import com.example.exspending.ui.settings.SettingsViewModel
import com.example.exspending.ui.transactions.TransactionEditScreen
import com.example.exspending.ui.transactions.TransactionEditViewModel
import com.example.exspending.ui.transactions.TransactionsScreen
import com.example.exspending.ui.transactions.TransactionsViewModel

private object Routes {
    const val TRANSACTIONS = "transactions"
    const val OVERVIEW = "overview"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val CATEGORY_CREATE = "category_create"
    const val TX_EDIT = "tx_edit?id={id}&type={type}"

    fun txEdit(id: Long? = null, type: String? = null): String {
        val idPart = id?.toString() ?: "-1"
        val typePart = type ?: ""
        return "tx_edit?id=$idPart&type=$typePart"
    }
}

private val Tabs = listOf(
    NavigationTab(
        Routes.TRANSACTIONS, "Transactions", Icons.Filled.Payments, Icons.Outlined.Payments
    ),
    NavigationTab(
        Routes.OVERVIEW, "Overview", Icons.Filled.InsertChart, Icons.Outlined.InsertChart
    ),
    NavigationTab(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun ExspendingNav(repository: ExspendingRepository) {
    val navController = rememberNavController()
    // Remembered so the NavHost graph isn't rebuilt on every route change.
    val factory = remember(repository) { AppViewModelFactory(repository) }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val background = MaterialTheme.colorScheme.background
    val backdrop = rememberGlassBackdrop(background)

    Box(modifier = Modifier.fillMaxSize().background(background)) {
        NavHost(
            navController = navController,
            startDestination = Routes.TRANSACTIONS,
            modifier = Modifier.fillMaxSize().glassSource(backdrop)
        ) {
            composable(Routes.TRANSACTIONS) {
                val vm: TransactionsViewModel = viewModel(factory = factory)
                TransactionsScreen(
                    viewModel = vm,
                    onAddIncome = {
                        navController.navigate(Routes.txEdit(type = CategoryType.INCOME.storageValue))
                    },
                    onAddExpense = {
                        navController.navigate(Routes.txEdit(type = CategoryType.EXPENSE.storageValue))
                    },
                    onOpenTransaction = { id ->
                        navController.navigate(Routes.txEdit(id = id))
                    }
                )
            }
            composable(Routes.OVERVIEW) {
                val vm: OverviewViewModel = viewModel(factory = factory)
                OverviewScreen(viewModel = vm)
            }
            composable(
                route = Routes.TX_EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        defaultValue = "-1"
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val vm: TransactionEditViewModel = viewModel(factory = factory)
                val idArg = entry.arguments?.getString("id")?.toLongOrNull()
                val typeArg = entry.arguments?.getString("type").orEmpty()
                val createType = typeArg.takeIf { it.isNotBlank() }?.let { CategoryType.fromStorage(it) }
                TransactionEditScreen(
                    viewModel = vm,
                    transactionId = idArg?.takeIf { it > 0 },
                    createType = createType,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(
                    viewModel = vm,
                    onCategories = { navController.navigate(Routes.CATEGORIES) }
                )
            }
            composable(Routes.CATEGORIES) {
                val vm: CategoriesViewModel = viewModel(factory = factory)
                CategoriesScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onCreate = { navController.navigate(Routes.CATEGORY_CREATE) }
                )
            }
            composable(Routes.CATEGORY_CREATE) {
                val vm: CategoriesViewModel = viewModel(factory = factory)
                CategoryCreateScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Outside the glassSource, or the bar would draw itself.
        if (Tabs.any { it.route == currentRoute }) {
            GlassNavigationBar(
                tabs = Tabs,
                currentRoute = currentRoute,
                onSelect = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
