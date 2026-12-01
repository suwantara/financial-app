package id.pribadi.keuanganv2.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.pribadi.keuanganv2.ui.analytics.AnalyticsScreen
import id.pribadi.keuanganv2.ui.analytics.AnalyticsViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionsViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionsScreen
import id.pribadi.keuanganv2.ui.subscription.SubscriptionFormScreen
import id.pribadi.keuanganv2.ui.subscription.SubscriptionFormViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionPaymentScreen
import id.pribadi.keuanganv2.ui.settings.SettingsScreen
import id.pribadi.keuanganv2.ui.settings.AppLockSettingsScreen
import id.pribadi.keuanganv2.ui.settings.ReminderSettingsScreen
import id.pribadi.keuanganv2.ui.settings.CategorySettingsScreen
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.wallet.WalletFormScreen
import id.pribadi.keuanganv2.ui.wallet.WalletFormViewModel
import id.pribadi.keuanganv2.ui.wallet.WalletScreen
import id.pribadi.keuanganv2.ui.wallet.WalletViewModel
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.ui.home.HomeScreen
import id.pribadi.keuanganv2.ui.transaction.TransactionFormScreen
import id.pribadi.keuanganv2.ui.transaction.TransactionFormViewModel

private data class TabDestination(
    val route: String,
    val label: String,
    val outlined: ImageVector,
    val filled: ImageVector,
)

private val tabs = listOf(
    TabDestination("home", "Beranda", Icons.Outlined.Home, Icons.Filled.Home),
    TabDestination("analytics", "Analitik", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    TabDestination("subscriptions", "Langganan", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    TabDestination("wallet", "Dompet", Icons.Outlined.Wallet, Icons.Filled.Wallet),
    TabDestination("settings", "Lainnya", Icons.Outlined.Settings, Icons.Filled.Settings),
)

@Composable
fun FinanceApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isTabRoute = tabs.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            // Bottom bar hanya pada layar tab; form tampil penuh tanpa bar,
            // sejalan dengan layar stack di versi React Native.
            if (isTabRoute) {
                NavigationBar {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.filled else tab.outlined,
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
                }
            }
        },
        floatingActionButton = {
            // FAB hanya di Beranda; jenis pemasukan/pengeluaran dipilih di form.
            if (currentRoute == "home") {
                FloatingActionButton(
                    onClick = { navController.navigate("transaction/new") },
                    containerColor = FinanceColors.Accent,
                    contentColor = FinanceColors.OnAccent,
                    shape = androidx.compose.foundation.shape.CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Catat transaksi",
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("home") {
                HomeScreen(
                    onAddTransaction = { type -> navController.navigate("transaction/new?type=$type") },
                    onOpenTransaction = { id -> navController.navigate("transaction/$id") },
                    onPaySubscription = { id -> navController.navigate("subscription/$id/pay") },
                )
            }
            composable(
                route = "transaction/new?type={type}",
                arguments = listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = "expense"
                    },
                ),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val fixedType = entry.arguments?.getString("type")
                TransactionFormScreen(
                    fixedType = fixedType,
                    transactionId = null,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = TransactionFormViewModel.factory(
                            application = app,
                            transactionId = null,
                            fixedType = fixedType,
                            onSaved = { navController.popBackStack() },
                        ),
                    ),
                )
            }
            composable(
                route = "transaction/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val transactionId = entry.arguments?.getString("id") ?: ""
                TransactionFormScreen(
                    fixedType = null,
                    transactionId = transactionId,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        key = transactionId,
                        factory = TransactionFormViewModel.factory(
                            application = app,
                            transactionId = transactionId,
                            fixedType = null,
                            onSaved = { navController.popBackStack() },
                        ),
                    ),
                )
            }
            composable("analytics") {
                val viewModel: AnalyticsViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel(factory = AnalyticsViewModel.Factory)
                AnalyticsScreen(viewModel = viewModel)
            }
            composable("subscriptions") {
                SubscriptionsScreen(
                    onCreate = { navController.navigate("subscription/new") },
                    onEdit = { id -> navController.navigate("subscription/$id/edit") },
                    onPay = { id -> navController.navigate("subscription/$id/pay") },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = SubscriptionsViewModel.Factory),
                )
            }
            composable("subscription/new") {
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                SubscriptionFormScreen(
                    subscriptionId = null,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = SubscriptionFormViewModel.factory(app, subscriptionId = null, onSaved = { navController.popBackStack() }),
                    ),
                )
            }
            composable(
                route = "subscription/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val subscriptionId = entry.arguments?.getString("id") ?: ""
                SubscriptionFormScreen(
                    subscriptionId = subscriptionId,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        key = subscriptionId,
                        factory = SubscriptionFormViewModel.factory(app, subscriptionId = subscriptionId, onSaved = { navController.popBackStack() }),
                    ),
                )
            }
            composable(
                route = "subscription/{id}/pay",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) {
                SubscriptionPaymentScreen(
                    subscriptionId = it.arguments?.getString("id") ?: "",
                    onFinished = { navController.popBackStack() },
                )
            }
            composable("wallet") {
                WalletScreen(
                    onCreate = { navController.navigate("wallet/new") },
                    onEdit = { id -> navController.navigate("wallet/$id/edit") },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = WalletViewModel.Factory),
                )
            }
            composable("settings") {
                SettingsScreen(onOpen = { route -> navController.navigate(route) })
            }
            composable("settings/lock") {
                AppLockSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/reminders") {
                ReminderSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/categories") {
                CategorySettingsScreen(onBack = { navController.popBackStack() })
            }
            composable("settings/backup") {
                val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
                BackupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable("wallet/new") {
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                WalletFormScreen(
                    walletId = null,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = WalletFormViewModel.factory(app, walletId = null, onSaved = { navController.popBackStack() }),
                    ),
                )
            }
            composable(
                route = "wallet/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val walletId = entry.arguments?.getString("id") ?: ""
                WalletFormScreen(
                    walletId = walletId,
                    onSaved = { navController.popBackStack() },
                    viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        key = walletId,
                        factory = WalletFormViewModel.factory(app, walletId = walletId, onSaved = { navController.popBackStack() }),
                    ),
                )
            }
        }
    }
}
