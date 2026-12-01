package id.pribadi.keuanganv2.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.navigation.navDeepLink
import id.pribadi.keuanganv2.ui.analytics.AnalyticsScreen
import id.pribadi.keuanganv2.ui.analytics.AnalyticsViewModel
import id.pribadi.keuanganv2.ui.history.HistoryScreen
import id.pribadi.keuanganv2.ui.history.HistoryViewModel
import id.pribadi.keuanganv2.ui.loans.LoanFormScreen
import id.pribadi.keuanganv2.ui.loans.LoanFormViewModel
import id.pribadi.keuanganv2.ui.loans.LoansScreen
import id.pribadi.keuanganv2.ui.loans.LoansViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionsViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionsScreen
import id.pribadi.keuanganv2.ui.subscription.SubscriptionFormScreen
import id.pribadi.keuanganv2.ui.subscription.SubscriptionFormViewModel
import id.pribadi.keuanganv2.ui.subscription.SubscriptionPaymentScreen
import id.pribadi.keuanganv2.ui.settings.SettingsScreen
import id.pribadi.keuanganv2.ui.settings.AppLockSettingsScreen
import id.pribadi.keuanganv2.ui.settings.ReminderSettingsScreen
import id.pribadi.keuanganv2.ui.settings.CategorySettingsScreen
import id.pribadi.keuanganv2.ui.settings.BudgetSettingsScreen
import id.pribadi.keuanganv2.ui.settings.CsvExportScreen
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

/** Kecepatan gerak navigasi: cukup cepat tanpa terasa terburu-buru. */
private const val NAV_MS = 300
private const val TAB_MS = 200

/** Tab adalah level sejajar; route lain masuk/keluar sebagai tumpukan. */
private fun isTabDestination(route: String?): Boolean = tabs.any { it.route == route }

/**
 * Setiap destinasi menggambar latarnya sendiri. Selama transisi slide, dua
 * layar digambar berbarengan; tanpa latar opake, isi kedua layar saling
 * tembus dan terlihat seperti tampilan ganda. Latar memakai warna scheme
 * gelap aplikasi, sama dengan containerColor Scaffold di belakangnya.
 */
@Composable
private fun OpaqueScreen(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        content()
    }
}

@Composable
fun FinanceApp(
    deepLink: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isTabRoute = tabs.any { it.route == currentRoute }

    // Deep link dari widget/intent: tangani sekali lalu tandai sudah dipakai.
    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            navController.handleDeepLink(Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)))
            onDeepLinkConsumed()
        }
    }

    Scaffold(
        bottomBar = {
            // Bottom bar hanya pada layar tab; form tampil penuh tanpa bar,
            // sejalan dengan layar stack di versi React Native.
            //
            // Sengaja TIDAK memakai AnimatedVisibility di slot ini: Scaffold
            // menganimasikan innerPadding mengikuti tinggi bar, sehingga
            // NavHost menyempit/membesar per frame tepat saat transisi layar
            // berjalan, membuat layar tampak mengecil dan tersendat. Bar
            // muncul/hilang seketika saat navigasi commit; gerak halus tetap
            // ada pada transisi layar yang murni fase draw.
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
            // Muncul dengan scale agar terasa "tumbuh" dari titik tekan.
            AnimatedVisibility(
                visible = currentRoute == "home",
                enter = scaleIn(
                    initialScale = 0.8f,
                    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing),
                ) + fadeIn(tween(NAV_MS)),
                exit = scaleOut(
                    targetScale = 0.8f,
                    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing),
                ) + fadeOut(tween(NAV_MS)),
            ) {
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
            // Gaya slide ala Instagram: layar baru meluncur penuh dari kanan
            // menutupi layar lama yang bergeser sepertiga ke kiri (parallax),
            // tombol balik membalik arahnya. Gerak arah seperti ini terbaca
            // jelas sebagai "masuk ke dalam / keluar dari tumpukan". Kedua
            // layar opake lewat OpaqueScreen, jadi tidak ada konten tembus.
            // Pindah tab tetap fade karena tab itu sejajar, tanpa arah.
            enterTransition = {
                val tabToTab = isTabDestination(targetState.destination.route) &&
                    isTabDestination(initialState.destination.route)
                if (tabToTab) {
                    fadeIn(tween(TAB_MS))
                } else {
                    slideInHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { it }
                }
            },
            exitTransition = {
                val tabToTab = isTabDestination(targetState.destination.route) &&
                    isTabDestination(initialState.destination.route)
                if (tabToTab) {
                    fadeOut(tween(TAB_MS))
                } else {
                    slideOutHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { -it / 4 }
                }
            },
            popEnterTransition = {
                val tabToTab = isTabDestination(targetState.destination.route) &&
                    isTabDestination(initialState.destination.route)
                if (tabToTab) {
                    fadeIn(tween(TAB_MS))
                } else {
                    slideInHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { -it / 4 }
                }
            },
            popExitTransition = {
                val tabToTab = isTabDestination(targetState.destination.route) &&
                    isTabDestination(initialState.destination.route)
                if (tabToTab) {
                    fadeOut(tween(TAB_MS))
                } else {
                    slideOutHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { it }
                }
            },
        ) {
            composable("home") {
                OpaqueScreen {
                    HomeScreen(
                        onAddTransaction = { type -> navController.navigate("transaction/new?type=$type") },
                        onOpenTransaction = { id -> navController.navigate("transaction/$id") },
                        onPaySubscription = { id -> navController.navigate("subscription/$id/pay") },
                        onSeeAllHistory = { navController.navigate("history") },
                    )
                }
            }
            composable("history") {
                OpaqueScreen {
                    HistoryScreen(
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = HistoryViewModel.Factory),
                        onBack = { navController.popBackStack() },
                        onOpenTransaction = { id -> navController.navigate("transaction/$id") },
                    )
                }
            }
            composable(
                route = "transaction/new?type={type}",
                deepLinks = listOf(
                    navDeepLink { uriPattern = "kendali://transaction/new?type={type}" },
                ),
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
                OpaqueScreen {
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
            }
            composable(
                route = "transaction/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val transactionId = entry.arguments?.getString("id") ?: ""
                OpaqueScreen {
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
            }
            composable("analytics") {
                val viewModel: AnalyticsViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel(factory = AnalyticsViewModel.Factory)
                OpaqueScreen {
                    AnalyticsScreen(viewModel = viewModel)
                }
            }
            composable("subscriptions") {
                OpaqueScreen {
                    SubscriptionsScreen(
                        onCreate = { navController.navigate("subscription/new") },
                        onEdit = { id -> navController.navigate("subscription/$id/edit") },
                        onPay = { id -> navController.navigate("subscription/$id/pay") },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = SubscriptionsViewModel.Factory),
                    )
                }
            }
            composable("subscription/new") {
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                OpaqueScreen {
                    SubscriptionFormScreen(
                        subscriptionId = null,
                        onSaved = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            factory = SubscriptionFormViewModel.factory(app, subscriptionId = null, onSaved = { navController.popBackStack() }),
                        ),
                    )
                }
            }
            composable(
                route = "subscription/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val subscriptionId = entry.arguments?.getString("id") ?: ""
                OpaqueScreen {
                    SubscriptionFormScreen(
                        subscriptionId = subscriptionId,
                        onSaved = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            key = subscriptionId,
                            factory = SubscriptionFormViewModel.factory(app, subscriptionId = subscriptionId, onSaved = { navController.popBackStack() }),
                        ),
                    )
                }
            }
            composable(
                route = "subscription/{id}/pay",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) {
                OpaqueScreen {
                    SubscriptionPaymentScreen(
                        subscriptionId = it.arguments?.getString("id") ?: "",
                        onFinished = { navController.popBackStack() },
                    )
                }
            }
            composable("wallet") {
                OpaqueScreen {
                    WalletScreen(
                        onCreate = { navController.navigate("wallet/new") },
                        onEdit = { id -> navController.navigate("wallet/$id/edit") },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = WalletViewModel.Factory),
                    )
                }
            }
            composable("settings") {
                OpaqueScreen {
                    SettingsScreen(onOpen = { route -> navController.navigate(route) })
                }
            }
            composable("settings/lock") {
                OpaqueScreen {
                    AppLockSettingsScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("settings/reminders") {
                OpaqueScreen {
                    ReminderSettingsScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("settings/budget") {
                OpaqueScreen {
                    BudgetSettingsScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("loans") {
                OpaqueScreen {
                    LoansScreen(
                        onCreate = { navController.navigate("loan/new") },
                        onEdit = { id -> navController.navigate("loan/$id/edit") },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = LoansViewModel.Factory),
                    )
                }
            }
            composable("loan/new") {
                OpaqueScreen {
                    LoanFormScreen(
                        loanId = null,
                        onBack = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            factory = LoanFormViewModel.factory(
                                application = androidx.compose.ui.platform.LocalContext.current.applicationContext
                                    as id.pribadi.keuanganv2.KeuanganApplication,
                                loanId = null,
                                onSaved = { navController.popBackStack() },
                            ),
                        ),
                    )
                }
            }
            composable(
                route = "loan/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val loanId = entry.arguments?.getString("id") ?: ""
                OpaqueScreen {
                    LoanFormScreen(
                        loanId = loanId,
                        onBack = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            key = loanId,
                            factory = LoanFormViewModel.factory(
                                application = app,
                                loanId = loanId,
                                onSaved = { navController.popBackStack() },
                            ),
                        ),
                    )
                }
            }
            composable("settings/categories") {
                OpaqueScreen {
                    CategorySettingsScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("settings/backup") {
                val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
                OpaqueScreen {
                    BackupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
            }
            composable("settings/csv") {
                OpaqueScreen {
                    CsvExportScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("wallet/new") {
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                OpaqueScreen {
                    WalletFormScreen(
                        walletId = null,
                        onSaved = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            factory = WalletFormViewModel.factory(app, walletId = null, onSaved = { navController.popBackStack() }),
                        ),
                    )
                }
            }
            composable(
                route = "wallet/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        as id.pribadi.keuanganv2.KeuanganApplication
                val walletId = entry.arguments?.getString("id") ?: ""
                OpaqueScreen {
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
}
