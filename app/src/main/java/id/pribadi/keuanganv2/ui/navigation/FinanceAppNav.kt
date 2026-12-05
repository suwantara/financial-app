package id.pribadi.keuanganv2.ui.navigation

import android.content.Intent
import android.content.Context
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.ui.home.WelcomeScreen
import kotlinx.coroutines.flow.first
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import id.pribadi.keuanganv2.ui.settings.CurrencyRatesScreen
import id.pribadi.keuanganv2.ui.settings.CsvExportScreen
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.wallet.WalletFormScreen
import id.pribadi.keuanganv2.ui.wallet.WalletFormViewModel
import id.pribadi.keuanganv2.ui.wallet.WalletScreen
import id.pribadi.keuanganv2.ui.wallet.WalletViewModel
import id.pribadi.keuanganv2.ui.home.HomeScreen
import id.pribadi.keuanganv2.ui.planning.CategoryBudgetsScreen
import id.pribadi.keuanganv2.ui.planning.PlanningHomeScreen
import id.pribadi.keuanganv2.ui.planning.SavingsGoalsScreen
import id.pribadi.keuanganv2.ui.planning.RecurringScreen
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
    TabDestination("history", "Transaksi", Icons.Outlined.Receipt, Icons.Filled.Receipt),
    TabDestination("planning", "Anggaran", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    TabDestination("analytics", "Analitik", Icons.Outlined.BarChart, Icons.Filled.BarChart),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceApp(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    deepLink: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    sharedInvoice: Pair<Uri, Boolean>? = null,
    onSharedInvoiceConsumed: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val appearance = remember(app) { app.getSharedPreferences("appearance", Context.MODE_PRIVATE) }
    var showWelcome by rememberSaveable { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(app, deepLink, sharedInvoice) {
        if (showWelcome == null) {
            val returningUser = appearance.getBoolean("welcome_seen", false)
            showWelcome = !returningUser && deepLink == null && sharedInvoice == null && runCatching {
                val database = app.database
                database.transactionDao().count() == 0 &&
                    database.subscriptionDao().count() == 0 &&
                    database.walletAccountDao().getAll().size <= 1 &&
                    database.loanDao().observeAll().first().isEmpty()
            }.getOrDefault(false)
            if (showWelcome == false) appearance.edit().putBoolean("welcome_seen", true).apply()
        }
    }
    when (showWelcome) {
        null -> return
        true -> if (deepLink == null && sharedInvoice == null) {
            WelcomeScreen {
                appearance.edit().putBoolean("welcome_seen", true).apply()
                showWelcome = false
            }
            return
        }
        false -> Unit
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isTabRoute = isTabDestination(currentRoute)
    var quickEntry by rememberSaveable { mutableStateOf(false) }
    var quickEntryType by rememberSaveable { mutableStateOf<String?>(null) }

    // Deep link dari widget/intent: tangani sekali lalu tandai sudah dipakai.
    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            navController.handleDeepLink(Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)))
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(sharedInvoice) {
        if (sharedInvoice != null) { quickEntryType = null; quickEntry = true }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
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
                Column {
                    HorizontalDivider(thickness = 1.dp, color = id.pribadi.keuanganv2.ui.theme.FinanceColors.Line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(id.pribadi.keuanganv2.ui.theme.FinanceColors.Canvas)
                            .navigationBarsPadding()
                            .heightIn(min = 64.dp)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            if (index == 2) {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    FloatingActionButton(
                                        onClick = { quickEntryType = null; quickEntry = true },
                                        shape = CircleShape,
                                        modifier = Modifier.size(48.dp),
                                        containerColor = id.pribadi.keuanganv2.ui.theme.FinanceColors.BalanceSurface,
                                        contentColor = id.pribadi.keuanganv2.ui.theme.FinanceColors.BalanceInk,
                                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Catat transaksi")
                                    }
                                }
                            }
                            val selected = currentRoute == tab.route
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Tab) {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.filled else tab.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = if (selected) {
                                        id.pribadi.keuanganv2.ui.theme.FinanceColors.Accent
                                    } else {
                                        id.pribadi.keuanganv2.ui.theme.FinanceColors.Muted
                                    },
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        id.pribadi.keuanganv2.ui.theme.FinanceColors.Ink
                                    } else {
                                        id.pribadi.keuanganv2.ui.theme.FinanceColors.Muted
                                    },
                                    maxLines = 1,
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    Modifier
                                        .size(3.dp)
                                        .background(
                                            if (selected) {
                                                id.pribadi.keuanganv2.ui.theme.FinanceColors.Accent
                                            } else {
                                                androidx.compose.ui.graphics.Color.Transparent
                                            },
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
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
                        onAddTransaction = { type -> quickEntryType = type; quickEntry = true },
                        onOpenTransaction = { id -> navController.navigate("transaction/$id") },
                        onPaySubscription = { id -> navController.navigate("subscription/$id/pay") },
                        onSeeAllHistory = { navController.navigate("history") { launchSingleTop = true } },
                        onOpenWallets = { navController.navigate("wallet") },
                        onOpenSettings = { navController.navigate("settings") },
                    )
                }
            }
            composable("history") {
                OpaqueScreen {
                    HistoryScreen(
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = HistoryViewModel.Factory),
                        onBack = null,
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
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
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
                    AnalyticsScreen(viewModel = viewModel, onOpenSettings = { navController.navigate("settings") })
                }
            }
            composable("planning") {
                OpaqueScreen {
                    PlanningHomeScreen(onOpen = { route -> navController.navigate(route) })
                }
            }
            composable("budgets") {
                OpaqueScreen {
                    CategoryBudgetsScreen(
                        onBack = { navController.popBackStack() },
                        onGlobalBudget = { navController.navigate("settings/budget") },
                    )
                }
            }
            composable("goals") {
                OpaqueScreen { SavingsGoalsScreen(onBack = { navController.popBackStack() }) }
            }
            composable("recurring") {
                OpaqueScreen { RecurringScreen(
                        onBack = { navController.popBackStack() },
                        onAdd = { navController.navigate("transaction/new?type=expense") },
                    ) }
            }
            composable("subscriptions") {
                OpaqueScreen {
                    SubscriptionsScreen(
                        onCreate = { navController.navigate("subscription/new") },
                        onEdit = { id -> navController.navigate("subscription/$id/edit") },
                        onPay = { id -> navController.navigate("subscription/$id/pay") },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = SubscriptionsViewModel.Factory),
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            composable("settings") {
                OpaqueScreen {
                    SettingsScreen(
                        isDarkTheme = isDarkTheme,
                        onThemeChange = onThemeChange,
                        onOpen = { route -> navController.navigate(route) },
                        onBack = { navController.popBackStack() },
                    )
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
            composable("settings/rates") {
                OpaqueScreen {
                    CurrencyRatesScreen(onBack = { navController.popBackStack() })
                }
            }
            composable("loans") {
                OpaqueScreen {
                    LoansScreen(
                        onCreate = { navController.navigate("loan/new") },
                        onEdit = { id -> navController.navigate("loan/$id/edit") },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = LoansViewModel.Factory),
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
                        viewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                            key = walletId,
                            factory = WalletFormViewModel.factory(app, walletId = walletId, onSaved = { navController.popBackStack() }),
                        ),
                    )
                }
            }
        }
    }
    if (quickEntry) {
        val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
                as id.pribadi.keuanganv2.KeuanganApplication
        val close = { quickEntry = false; quickEntryType = null }
        val owner = androidx.compose.runtime.remember {
            object : androidx.lifecycle.ViewModelStoreOwner {
                override val viewModelStore = androidx.lifecycle.ViewModelStore()
            }
        }
        androidx.compose.runtime.DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
        val form: TransactionFormViewModel = viewModel(
            viewModelStoreOwner = owner,
            factory = TransactionFormViewModel.factory(app, null, quickEntryType, close),
        )
        val busy by form.isBusy.collectAsState()
        LaunchedEffect(sharedInvoice) {
            sharedInvoice?.let { (uri, pdf) ->
                form.scanSharedInvoice(uri, pdf)
                onSharedInvoiceConsumed()
            }
        }
        ModalBottomSheet(onDismissRequest = { if (!busy) close() }) {
            Box(Modifier.fillMaxWidth()) {
                TransactionFormScreen(null, null, close, form)
            }
        }
    }
}
