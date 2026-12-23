package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.ui.DailyChartPoint
import com.example.ui.SmartHisabUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FintechCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.BlueCourier
import com.example.ui.theme.BlueCourierBg
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.RoseDangerBg
import com.example.util.BengaliFormatters

@Composable
fun DashboardScreen(
    uiState: SmartHisabUiState,
    onNewOrderClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onOpenDuesClick: () -> Unit,
    onSeeAllOrdersClick: () -> Unit,
    onOpenInvoice: (Order) -> Unit,
    modifier: Modifier = Modifier
) {
    val recentOrders = remember(uiState.orders) { uiState.orders.take(5) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Emerald Hero Banner
        item(key = "hero_banner") {
            DashboardHeroHeader(
                shopName = uiState.shopSettings.shopName,
                slogan = uiState.shopSettings.slogan,
                logoBase64 = uiState.shopSettings.logoBase64,
                totalOrdersCount = uiState.orders.size
            )
        }

        // 4 Summary Stat Cards (2x2 Grid)
        item(key = "stats_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatSummaryCard(
                        title = "আজকের বিক্রি",
                        value = BengaliFormatters.formatTaka(uiState.todaySales),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = EmeraldPrimary,
                        iconBg = EmeraldSoftBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_today_sales")
                    )
                    StatSummaryCard(
                        title = "মোট খরচ",
                        value = BengaliFormatters.formatTaka(uiState.totalExpense),
                        icon = Icons.Default.MoneyOff,
                        accentColor = RoseDanger,
                        iconBg = RoseDangerBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_total_expense")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val profitColor = if (uiState.netProfit >= 0) BlueCourier else RoseDanger
                    val profitBg = if (uiState.netProfit >= 0) BlueCourierBg else RoseDangerBg
                    StatSummaryCard(
                        title = "নিট লাভ",
                        value = BengaliFormatters.formatTaka(uiState.netProfit),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = profitColor,
                        iconBg = profitBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_net_profit")
                    )
                    StatSummaryCard(
                        title = "মোট বাকি",
                        value = BengaliFormatters.formatTaka(uiState.totalDue),
                        icon = Icons.Default.WarningAmber,
                        accentColor = AmberWarning,
                        iconBg = AmberWarningBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_total_due")
                    )
                }
            }
        }

        // Quick Actions
        item(key = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "দ্রুত কাজ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "নতুন অর্ডার",
                        icon = Icons.Default.AddShoppingCart,
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White,
                        onClick = onNewOrderClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_new_order")
                    )
                    QuickActionTile(
                        label = "খরচ যোগ করুন",
                        icon = Icons.Default.Payments,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = RoseDanger,
                        borderColor = RoseDanger.copy(alpha = 0.25f),
                        onClick = onAddExpenseClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_add_expense")
                    )
                    QuickActionTile(
                        label = "বাকি তালিকা",
                        icon = Icons.Default.MenuBook,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = AmberWarning,
                        borderColor = AmberWarning.copy(alpha = 0.30f),
                        onClick = onOpenDuesClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_due_list")
                    )
                }
            }
        }

        // 7-day Sales vs Expense Bar Chart
        item(key = "chart_7_days") {
            SalesVsExpenseChartCard(points = uiState.chart7Days)
        }

        // Recent Orders Header
        item(key = "recent_orders_header") {
            SectionHeaderRow(
                title = "সাম্প্রতিক অর্ডার",
                actionLabel = "সব দেখুন",
                onActionClick = onSeeAllOrdersClick
            )
        }

        if (recentOrders.isEmpty()) {
            item(key = "recent_orders_empty") {
                EmptyStateCard(
                    icon = Icons.Default.ShoppingBag,
                    title = "এখনো কোনো অর্ডার নেই",
                    subtitle = "প্রথম অর্ডার তৈরি করতে উপরের 'নতুন অর্ডার' বাটনে ট্যাপ করুন"
                )
            }
        } else {
            items(recentOrders, key = { it.id }) { order ->
                RecentOrderCard(
                    order = order,
                    onClick = { onOpenInvoice(order) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DashboardHeroHeader(
    shopName: String,
    slogan: String,
    logoBase64: String?,
    totalOrdersCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldDeep, EmeraldDark, EmeraldPrimary)
                )
            )
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShopLogoAvatar(logoBase64 = logoBase64, size = 54.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shopName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (slogan.isNotBlank()) {
                    Text(
                        text = slogan,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "আজ ${BengaliFormatters.formatDateBn(System.currentTimeMillis())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "মোট অর্ডার: ${BengaliFormatters.formatIntBn(totalOrdersCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    FintechCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color = Color.Transparent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "quick_action_scale"
    )
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .height(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SalesVsExpenseChartCard(points: List<DailyChartPoint>) {
    var selectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val growthProgress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
        label = "bar_growth"
    )

    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.sales, it.expense) }?.coerceAtLeast(500.0) ?: 1000.0
    }
    val selectedPoint = points.getOrNull(selectedIndex)

    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_expense_chart_card"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "গত ৭ দিনের বিক্রি বনাম খরচ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selectedPoint != null) {
                        Text(
                            text = "${selectedPoint.dayLabelBn}: বিক্রি ${BengaliFormatters.formatTaka(selectedPoint.sales)} • খরচ ${BengaliFormatters.formatTaka(selectedPoint.expense)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendChip(label = "বিক্রি", color = EmeraldPrimary)
                ChartLegendChip(label = "খরচ", color = RoseDanger)
            }

            // Grouped Bar Chart Canvas
            val gridLineColor = MaterialTheme.colorScheme.outline
            val selectedBg = EmeraldSoftBg

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = points.size.coerceAtLeast(1)
                    val topPad = 8.dp.toPx()
                    val bottomPad = 6.dp.toPx()
                    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val slotWidth = size.width / count

                    // Horizontal dashed gridlines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (step in 0..3) {
                        val y = topPad + chartHeight * (step / 3f)
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (step == 3) null else dashEffect
                        )
                    }

                    val barGap = 4.dp.toPx()
                    val maxBarWidth = 14.dp.toPx()
                    val barWidth = ((slotWidth * 0.62f - barGap) / 2f).coerceIn(6.dp.toPx(), maxBarWidth)

                    points.forEachIndexed { idx, pt ->
                        val slotCenterX = slotWidth * idx + slotWidth / 2f
                        if (idx == selectedIndex) {
                            drawRoundRect(
                                color = selectedBg,
                                topLeft = Offset(slotWidth * idx + 3.dp.toPx(), topPad),
                                size = Size(slotWidth - 6.dp.toPx(), chartHeight),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }

                        val salesRatio = (pt.sales / maxVal).toFloat().coerceIn(0f, 1f) * growthProgress
                        val expenseRatio = (pt.expense / maxVal).toFloat().coerceIn(0f, 1f) * growthProgress

                        val salesH = (chartHeight * salesRatio).coerceAtLeast(if (pt.sales > 0) 4.dp.toPx() else 2.dp.toPx())
                        val expenseH = (chartHeight * expenseRatio).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 2.dp.toPx())

                        val leftBarX = slotCenterX - barGap / 2f - barWidth
                        val rightBarX = slotCenterX + barGap / 2f
                        val baseY = topPad + chartHeight

                        drawRoundRect(
                            color = EmeraldPrimary,
                            topLeft = Offset(leftBarX, baseY - salesH),
                            size = Size(barWidth, salesH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )

                        drawRoundRect(
                            color = RoseDanger.copy(alpha = 0.85f),
                            topLeft = Offset(rightBarX, baseY - expenseH),
                            size = Size(barWidth, expenseH),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }

            // Interactive Day Labels Row (>= 48dp height for touch accessibility)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) EmeraldSoftBg else Color.Transparent)
                            .clickable { selectedIndex = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pt.dayLabelBn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected || pt.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentOrderCard(
    order: Order,
    onClick: () -> Unit
) {
    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recent_order_card_${order.id}"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldSoftBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = "ইনভয়েস",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "#${order.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val summaryItem = order.items.firstOrNull()?.let { first ->
                    val extra = if (order.items.size > 1) " + আরও ${BengaliFormatters.formatIntBn(order.items.size - 1)}টি" else ""
                    "${first.productName}$extra"
                } ?: "পণ্য"
                Text(
                    text = summaryItem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrderStatusBadge(status = order.status)
                    Text(
                        text = BengaliFormatters.formatDateBn(order.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = BengaliFormatters.formatTaka(order.grandTotal),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (order.dueAmount > 0.01) {
                    Text(
                        text = "বাকি ${BengaliFormatters.formatTaka(order.dueAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RoseDanger
                    )
                } else {
                    Text(
                        text = "পরিশোধিত",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "ইনভয়েস",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
