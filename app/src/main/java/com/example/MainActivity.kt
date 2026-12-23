package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.TimeFilter
import com.example.ui.AppTab
import com.example.ui.SmartHisabViewModel
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.screens.AddExpenseDialog
import com.example.ui.screens.AddOrderDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DuesScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InvoicePreviewDialog
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.SmartHisabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartHisabTheme {
                SmartHisabApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItemSpec(AppTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavItemSpec(AppTab.ORDERS, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavItemSpec(AppTab.FINANCE, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavItemSpec(AppTab.DUES, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    NavItemSpec(AppTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun SmartHisabApp(
    viewModel: SmartHisabViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showNewOrderDialog by viewModel.showNewOrderDialog.collectAsStateWithLifecycle()
    val showAddExpenseDialog by viewModel.showAddExpenseDialog.collectAsStateWithLifecycle()
    val invoicePreviewOrder by viewModel.invoicePreviewOrder.collectAsStateWithLifecycle()

    var financeFilter by remember { mutableStateOf(TimeFilter.ALL) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back button on secondary tabs returns cleanly to Dashboard
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!isWideScreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ShopLogoAvatar(
                                        logoBase64 = uiState.shopSettings.logoBase64,
                                        size = 38.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "স্মার্ট হিসাব",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = uiState.shopSettings.shopName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = EmeraldSoftBg,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "অফলাইন রেডি",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = viewModel::openNewOrderDialog,
                                        modifier = Modifier.testTag("top_bar_new_order_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddCircle,
                                            contentDescription = "নতুন অর্ডার",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = EmeraldDeep,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.labelBn,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.tab.labelBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldSoftBg,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${item.tab.route}")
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
                // Clean Left Sidebar for Desktop / Tablet screens
                if (isWideScreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                ShopLogoAvatar(logoBase64 = uiState.shopSettings.logoBase64, size = 42.dp)
                                Column {
                                    Text(
                                        text = "স্মার্ট হিসাব",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = uiState.shopSettings.shopName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(6.dp))

                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationDrawerItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.labelBn
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.tab.labelBn,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = EmeraldSoftBg,
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("sidebar_tab_${item.tab.route}")
                                )
                            }
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline)
                }

                // Centered responsive content viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(
                        targetState = currentTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp),
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onNewOrderClick = viewModel::openNewOrderDialog,
                                onAddExpenseClick = viewModel::openAddExpenseDialog,
                                onOpenDuesClick = { viewModel.selectTab(AppTab.DUES) },
                                onSeeAllOrdersClick = { viewModel.selectTab(AppTab.ORDERS) },
                                onOpenInvoice = viewModel::openInvoicePreview
                            )

                            AppTab.ORDERS -> OrdersScreen(
                                orders = uiState.orders,
                                onNewOrderClick = viewModel::openNewOrderDialog,
                                onStatusChange = viewModel::updateOrderStatus,
                                onOpenInvoice = viewModel::openInvoicePreview,
                                onDeleteOrder = viewModel::deleteOrder
                            )

                            AppTab.FINANCE -> {
                                val (incomes, expenses, filteredNet) = remember(
                                    uiState.orders,
                                    uiState.expenses,
                                    uiState.manualDues,
                                    financeFilter
                                ) {
                                    viewModel.filteredFinanceData(financeFilter)
                                }
                                FinanceScreen(
                                    selectedFilter = financeFilter,
                                    onFilterChange = { financeFilter = it },
                                    incomeEntries = incomes,
                                    expenseEntries = expenses,
                                    netProfit = filteredNet,
                                    onAddExpenseClick = viewModel::openAddExpenseDialog,
                                    onDeleteExpense = viewModel::deleteExpense
                                )
                            }

                            AppTab.DUES -> DuesScreen(
                                dueEntries = uiState.dueEntries,
                                totalDue = uiState.totalDue,
                                shopName = uiState.shopSettings.shopName,
                                onCollectPayment = viewModel::collectDuePayment,
                                onAddManualDue = viewModel::addManualDue,
                                onToast = viewModel::emitToast
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                shopSettings = uiState.shopSettings,
                                onSaveSettings = viewModel::saveShopSettings,
                                onGenerateBackupJson = viewModel::generateBackupJson,
                                onImportBackupJson = viewModel::importBackupJson,
                                onClearDemoData = viewModel::clearDemoData,
                                onRestoreDemoData = viewModel::restoreDemoData,
                                onToast = viewModel::emitToast
                            )
                        }
                    }
                }
            }
        }
    }

    // Global Modals accessible from any tab
    if (showNewOrderDialog) {
        AddOrderDialog(
            onDismiss = viewModel::closeNewOrderDialog,
            onSaveOrder = viewModel::createOrder
        )
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = viewModel::closeAddExpenseDialog,
            onSaveExpense = viewModel::addExpense
        )
    }

    invoicePreviewOrder?.let { order ->
        InvoicePreviewDialog(
            order = order,
            shop = uiState.shopSettings,
            onDismiss = viewModel::closeInvoicePreview,
            onToast = viewModel::emitToast
        )
    }
}
