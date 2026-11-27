package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.db.CalculatorModuleType
import com.example.data.db.TransactionType
import com.example.data.sms.ReminderAlarmReceiver
import com.example.ui.CustomHisabViewModel
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
import com.example.ui.screens.AddSubtractCalculatorScreen
import com.example.ui.screens.CalculatorsHubScreen
import com.example.ui.screens.CustomUnitsScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomerFormDialog
import com.example.ui.screens.CustomersListScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiscountCalculatorScreen
import com.example.ui.screens.EmiCalculatorScreen
import com.example.ui.screens.GstCalculatorScreen
import com.example.ui.screens.InterestCalculatorScreen
import com.example.ui.screens.KgPriceCalculatorScreen
import com.example.ui.screens.PercentageCalculatorScreen
import com.example.ui.screens.PinLockOverlayScreen
import com.example.ui.screens.ProfitLossCalculatorScreen
import com.example.ui.screens.ReportsHistoryScreen
import com.example.ui.screens.ReportsMainTab
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsPreviewDialog
import com.example.ui.screens.StandardCalculatorScreen
import com.example.ui.screens.UnitConverterCalculatorScreen
import com.example.ui.theme.CustomHisabTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoCanvas
import com.example.ui.theme.MonoSlate
import com.example.ui.theme.MonoSoftGrey
import com.example.ui.theme.MonoWhite

object Routes {
    const val DASHBOARD = "dashboard"
    const val CALCULATORS = "calculators"
    const val CUSTOMERS = "customers"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val CUSTOM_UNITS = "custom_units"
    const val CALC_MODULE = "calc/{moduleId}"
    const val CUSTOMER_DETAIL = "customer/{customerId}"

    fun calcModule(type: CalculatorModuleType) = "calc/${type.id}"
    fun customerDetail(id: Long) = "customer/$id"
}

class MainActivity : ComponentActivity() {

    private val viewModel: CustomHisabViewModel by viewModels()
    private val deepLinkCustomerId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(MonoWhite.toArgb(), MonoWhite.toArgb()),
            navigationBarStyle = SystemBarStyle.light(MonoWhite.toArgb(), MonoWhite.toArgb())
        )
        handleNotificationIntent(intent)

        setContent {
            CustomHisabTheme {
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()
                val strings = remember(prefs.language) { stringsFor(prefs.language) }

                CompositionLocalProvider(LocalAppStrings provides strings) {
                    CustomHisabRoot(
                        viewModel = viewModel,
                        deepLinkCustomerId = deepLinkCustomerId.value,
                        onDeepLinkConsumed = { deepLinkCustomerId.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val cid = intent?.getLongExtra(ReminderAlarmReceiver.EXTRA_OPEN_CUSTOMER_ID, -1L) ?: -1L
        if (cid > 0L) {
            deepLinkCustomerId.value = cid
        }
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun CustomHisabRoot(
    viewModel: CustomHisabViewModel,
    deepLinkCustomerId: Long?,
    onDeepLinkConsumed: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val calcHistory by viewModel.calculatorHistory.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val smsLogs by viewModel.smsLogs.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val smsPreview by viewModel.smsPreviewRequest.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (isLocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MonoCanvas)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            PinLockOverlayScreen(onVerifyPin = viewModel::unlockWithPin)
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(deepLinkCustomerId) {
        if (deepLinkCustomerId != null) {
            navController.navigate(Routes.customerDetail(deepLinkCustomerId))
            onDeepLinkConsumed()
        }
    }

    var showAddCustomerFromDashboard by remember { mutableStateOf(false) }
    var reportsInitialTab by remember { mutableStateOf(ReportsMainTab.REPORTS) }

    val navItems = listOf(
        NavTabItem(Routes.DASHBOARD, strings.navDashboard, Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
        NavTabItem(Routes.CALCULATORS, strings.navCalculators, Icons.Filled.Calculate, Icons.Outlined.Calculate, "nav_calculators"),
        NavTabItem(Routes.CUSTOMERS, strings.navCustomers, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_customers"),
        NavTabItem(Routes.REPORTS, strings.navReports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
        NavTabItem(Routes.SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    val topLevelRoutes = remember {
        setOf(Routes.DASHBOARD, Routes.CALCULATORS, Routes.CUSTOMERS, Routes.REPORTS, Routes.SETTINGS)
    }
    val showMainNav = currentRoute in topLevelRoutes

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoCanvas)
    ) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = MonoCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MonoBlack,
                        contentColor = MonoWhite
                    )
                }
            },
            bottomBar = {
                if (showMainNav && !useRail) {
                    Column {
                        HorizontalDivider(color = MonoBorder)
                        NavigationBar(
                            containerColor = MonoWhite,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route == Routes.REPORTS) {
                                            reportsInitialTab = ReportsMainTab.REPORTS
                                        }
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MonoWhite,
                                        selectedTextColor = MonoBlack,
                                        indicatorColor = MonoBlack,
                                        unselectedIconColor = MonoSlate,
                                        unselectedTextColor = MonoSlate
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNav && useRail) {
                    NavigationRail(
                        containerColor = MonoWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MonoWhite,
                                    selectedTextColor = MonoBlack,
                                    indicatorColor = MonoBlack,
                                    unselectedIconColor = MonoSlate,
                                    unselectedTextColor = MonoSlate
                                )
                            )
                        }
                    }
                    VerticalDivider(color = MonoBorder)
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            summary = summary,
                            preferences = prefs,
                            customers = customers,
                            recentTransactions = transactions,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onLockApp = viewModel::lockNow,
                            onOpenCalculator = { mod -> navController.navigate(Routes.calcModule(mod)) },
                            onOpenCustomer = { cid -> navController.navigate(Routes.customerDetail(cid)) },
                            onAddCustomerClick = { showAddCustomerFromDashboard = true },
                            onNavigateToCustomers = {
                                navController.navigate(Routes.CUSTOMERS) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToReports = {
                                reportsInitialTab = ReportsMainTab.REPORTS
                                navController.navigate(Routes.REPORTS) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Routes.CALCULATORS) {
                        CalculatorsHubScreen(
                            history = calcHistory,
                            onOpenModule = { mod -> navController.navigate(Routes.calcModule(mod)) },
                            onOpenAllHistory = {
                                reportsInitialTab = ReportsMainTab.CALC_HISTORY
                                navController.navigate(Routes.REPORTS) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Routes.CUSTOMERS) {
                        CustomersListScreen(
                            customers = customers,
                            onOpenCustomer = { cid -> navController.navigate(Routes.customerDetail(cid)) },
                            onAddCustomer = { name, phone, addr, opening, consent ->
                                viewModel.addCustomer(name, phone, addr, opening, consent)
                            },
                            onSendSmsToCustomer = { cust -> viewModel.openSmsPreviewForCustomer(cust) }
                        )
                    }

                    composable(Routes.REPORTS) {
                        ReportsHistoryScreen(
                            customers = customers,
                            transactions = transactions,
                            calculatorHistory = calcHistory,
                            smsLogs = smsLogs,
                            reminders = reminders,
                            auditLogs = auditLogs,
                            initialTab = reportsInitialTab,
                            onDeleteCalculatorHistory = viewModel::deleteCalculatorHistory,
                            onCancelReminder = viewModel::cancelReminder,
                            onExportReport = { format, title, subtitle, list ->
                                viewModel.exportAndShareStatement(format, title, subtitle, list)
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            preferences = prefs,
                            hasSendSmsPermission = viewModel.hasSendSmsPermission(),
                            onUpdateProfile = viewModel::updateProfile,
                            onSetLanguage = viewModel::setLanguage,
                            onUpdateSmsSettings = viewModel::updateSmsSettings,
                            onSetPin = viewModel::setPin,
                            onDisablePin = viewModel::disablePin,
                            onOpenCustomUnits = { navController.navigate(Routes.CUSTOM_UNITS) },
                            onExportBackupToUri = viewModel::exportBackupToUri,
                            onShareBackupFile = viewModel::shareBackupJsonFile,
                            onRestoreBackupFromUri = viewModel::restoreBackupFromUri
                        )
                    }

                    composable(Routes.CUSTOM_UNITS) {
                        CustomUnitsScreen(
                            units = units,
                            onBack = { navController.popBackStack() },
                            onAddUnit = viewModel::addCustomUnit,
                            onUpdateUnit = viewModel::updateCustomUnit,
                            onDeleteUnit = viewModel::deleteCustomUnit
                        )
                    }

                    composable(
                        route = Routes.CALC_MODULE,
                        arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
                    ) { backStack ->
                        val modId = backStack.arguments?.getString("moduleId") ?: CalculatorModuleType.STANDARD.id
                        val mod = CalculatorModuleType.fromId(modId)
                        val title = strings.moduleTitle(mod)

                        when (mod) {
                            CalculatorModuleType.STANDARD -> StandardCalculatorScreen(
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note)
                                }
                            )
                            CalculatorModuleType.PERCENTAGE -> PercentageCalculatorScreen(
                                history = calcHistory,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory
                            )
                            CalculatorModuleType.GST -> GstCalculatorScreen(
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note)
                                }
                            )
                            CalculatorModuleType.DISCOUNT -> DiscountCalculatorScreen(
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note)
                                }
                            )
                            CalculatorModuleType.PROFIT_LOSS -> ProfitLossCalculatorScreen(
                                history = calcHistory,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory
                            )
                            CalculatorModuleType.EMI -> EmiCalculatorScreen(
                                history = calcHistory,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory
                            )
                            CalculatorModuleType.INTEREST -> InterestCalculatorScreen(
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note)
                                }
                            )
                            CalculatorModuleType.KG_PRICE -> KgPriceCalculatorScreen(
                                units = units,
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onManageUnits = { navController.navigate(Routes.CUSTOM_UNITS) },
                                onSaveHistory = { expr, resText, resVal, prod, cust ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal, prod, cust)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note, prod, qtySum ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note, productName = prod, quantitySummary = qtySum)
                                }
                            )
                            CalculatorModuleType.UNIT_CONVERTER -> UnitConverterCalculatorScreen(
                                units = units,
                                history = calcHistory,
                                onBack = { navController.popBackStack() },
                                onManageUnits = { navController.navigate(Routes.CUSTOM_UNITS) },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory
                            )
                            CalculatorModuleType.ADD_SUBTRACT -> AddSubtractCalculatorScreen(
                                history = calcHistory,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onSaveHistory = { expr, resText, resVal ->
                                    viewModel.saveCalculatorHistory(mod, title, expr, resText, resVal)
                                },
                                onDeleteHistory = viewModel::deleteCalculatorHistory,
                                onPostToKhata = { cid, type, amt, note ->
                                    viewModel.addLedgerTransaction(cid, type, amt, note)
                                }
                            )
                        }
                    }

                    composable(
                        route = Routes.CUSTOMER_DETAIL,
                        arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                    ) { backStack ->
                        val customerId = backStack.arguments?.getLong("customerId") ?: -1L
                        val customer by viewModel.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
                        val custTxs by viewModel.observeCustomerTransactions(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val custAudits by viewModel.observeCustomerAuditLogs(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val custSms by viewModel.observeCustomerSmsLogs(customerId).collectAsStateWithLifecycle(initialValue = emptyList())

                        CustomerDetailScreen(
                            customer = customer,
                            transactions = custTxs,
                            auditLogs = custAudits,
                            smsLogs = custSms,
                            onBack = { navController.popBackStack() },
                            onUpdateCustomer = { name, phone, addr, opening, consent ->
                                viewModel.updateCustomer(customerId, name, phone, addr, opening, consent)
                            },
                            onUpdateSmsConsent = { consent ->
                                viewModel.updateCustomerSmsConsent(customerId, consent)
                            },
                            onArchiveCustomer = { viewModel.archiveCustomer(customerId) },
                            onAddTransaction = { type, amt, notes, inv, prod, ts ->
                                viewModel.addLedgerTransaction(customerId, type, amt, notes, inv, prod, timestamp = ts)
                            },
                            onEditTransaction = { txId, type, amt, notes, inv, prod, ts ->
                                viewModel.updateLedgerTransaction(txId, type, amt, notes, inv, prod, timestamp = ts)
                            },
                            onDeleteTransaction = { txId ->
                                viewModel.deleteLedgerTransaction(txId)
                            },
                            onSendSms = { evt ->
                                customer?.let { viewModel.openSmsPreviewForCustomer(it, evt) }
                            },
                            onScheduleReminder = { mins, note ->
                                customer?.let { viewModel.schedulePaymentReminder(it, mins, note) }
                            },
                            onExportStatement = { format ->
                                customer?.let { c ->
                                    viewModel.exportAndShareStatement(
                                        format = format,
                                        title = "${c.name} Statement",
                                        subtitle = "Phone: ${c.phone} • Baaki: ₹${c.currentBalance}",
                                        filteredTransactions = custTxs
                                    )
                                }
                            },
                            onShareStatementText = {
                                customer?.let { viewModel.shareCustomerSummaryText(it) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddCustomerFromDashboard) {
        CustomerFormDialog(
            onDismiss = { showAddCustomerFromDashboard = false },
            onSave = { name, phone, addr, opening, consent ->
                viewModel.addCustomer(name, phone, addr, opening, consent)
                showAddCustomerFromDashboard = false
            }
        )
    }

    smsPreview?.let { req ->
        SmsPreviewDialog(
            request = req,
            hasDirectPermission = viewModel.hasSendSmsPermission(),
            onDismiss = viewModel::dismissSmsPreview,
            onSendViaMessagesApp = { edited -> viewModel.sendSmsViaMessagesApp(req, edited) },
            onSendDirect = { edited -> viewModel.sendSmsViaDirect(req, edited) }
        )
    }
}
