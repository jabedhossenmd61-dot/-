package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatCompactTaka
import com.example.core.formatDateOnly
import com.example.core.formatDateTime
import com.example.core.formatTaka
import com.example.core.tr
import com.example.data.model.AccountingSummary
import com.example.data.model.BusinessProfile
import com.example.data.model.RecentTransactionUi
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.DarkGreen
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.ExpenseRoseContainer
import com.example.ui.theme.LightGreen
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldContainer
import com.example.ui.theme.PurchaseAmber
import com.example.ui.theme.PurchaseAmberContainer
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleAccentContainer
import com.example.ui.theme.SalesBlue
import com.example.ui.theme.SalesBlueContainer
import com.example.ui.theme.SecondaryGreen
import com.example.ui.viewmodel.AiInsightUiState

@Composable
fun DashboardScreen(
    profile: BusinessProfile,
    summary: AccountingSummary,
    recentTransactions: List<RecentTransactionUi>,
    aiInsightState: AiInsightUiState,
    onGenerateInsights: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val lang = profile.language
    val todayDate = formatDateOnly(System.currentTimeMillis(), lang)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting + Date Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(listOf(DarkGreen, PrimaryGreen, SecondaryGreen))
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "আজকের সারসংক্ষেপ", "Today's Summary"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = todayDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${tr(lang, "মোট পাওনা", "Receivable")}: ${formatTaka(summary.totalReceivable)}  •  ${tr(lang, "দেনা", "Payable")}: ${formatTaka(summary.totalPayable)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.clickable { onNavigate(Routes.AI_STUDIO) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_ai_1797271405640),
                                contentDescription = "AI Studio",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Studio", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4 Colorful Today Summary Cards with real image logos
        item {
            val salesPct = if (summary.totalSales > 0) "${((summary.todaySales / summary.totalSales) * 100).toInt()}%" else "0%"
            val purchPct = if (summary.totalPurchase > 0) "${((summary.todayPurchase / summary.totalPurchase) * 100).toInt()}%" else "0%"
            val profitMargin = if (summary.todaySales > 0) "${((summary.todayProfit / summary.todaySales) * 100).toInt()}%" else "0%"
            val expPct = if (summary.todaySales > 0) "${((summary.todayExpenses / summary.todaySales) * 100).toInt()}%" else "0%"

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = tr(lang, "আজকের বিক্রয়", "Today's Sales"),
                        value = formatCompactTaka(summary.todaySales),
                        subtitle = salesPct,
                        icon = Icons.Default.PointOfSale,
                        accentColor = SalesBlue,
                        containerColor = SalesBlueContainer,
                        iconRes = R.drawable.img_logo_sales_1797271382389,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.SALES) }
                    )
                    SummaryMetricCard(
                        title = tr(lang, "আজকের ক্রয়", "Today's Purchase"),
                        value = formatCompactTaka(summary.todayPurchase),
                        subtitle = purchPct,
                        icon = Icons.Default.ShoppingCart,
                        accentColor = PurchaseAmber,
                        containerColor = PurchaseAmberContainer,
                        iconRes = R.drawable.img_logo_purchase_1797271382371,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.PURCHASE) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = tr(lang, "আজকের লাভ", "Today's Profit"),
                        value = formatCompactTaka(summary.todayProfit),
                        subtitle = profitMargin,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = ProfitEmerald,
                        containerColor = ProfitEmeraldContainer,
                        iconRes = R.drawable.img_logo_reports_1797271407307,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.REPORTS) }
                    )
                    SummaryMetricCard(
                        title = tr(lang, "আজকের ব্যয়", "Today's Expenses"),
                        value = formatCompactTaka(summary.todayExpenses),
                        subtitle = expPct,
                        icon = Icons.Default.MoneyOff,
                        accentColor = ExpenseRose,
                        containerColor = ExpenseRoseContainer,
                        iconRes = R.drawable.img_logo_expense_1797271425575,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(Routes.LEDGER) }
                    )
                }
            }
        }

        // Quick Action Grid (9 Core Actions with Real 3D Image Logos)
        item {
            SectionHeader(title = tr(lang, "দ্রুত কার্যক্রম", "Quick Actions"))
            Spacer(modifier = Modifier.height(10.dp))
            val actions = listOf(
                QuickActionItem(tr(lang, "বিক্রয়", "Sales"), R.drawable.img_logo_sales_1797271382389, SalesBlueContainer, Routes.SALES, "qa_sales"),
                QuickActionItem(tr(lang, "ক্রয়", "Purchase"), R.drawable.img_logo_purchase_1797271382371, PurchaseAmberContainer, Routes.PURCHASE, "qa_purchase"),
                QuickActionItem(tr(lang, "ক্যাশ মেমো", "Cash Memo"), R.drawable.img_logo_cash_memo_1797271384115, ProfitEmeraldContainer, Routes.CASH_MEMO, "qa_cash_memo"),
                QuickActionItem(tr(lang, "লেজার", "Ledger"), R.drawable.img_logo_ledger_1797271384855, PurpleAccentContainer, Routes.LEDGER, "qa_ledger"),
                QuickActionItem(tr(lang, "রসিদ", "Receipt"), R.drawable.img_logo_receipt_1797271406326, SalesBlueContainer, Routes.RECEIPT, "qa_receipt"),
                QuickActionItem(tr(lang, "রিপোর্ট", "Reports"), R.drawable.img_logo_reports_1797271407307, ProfitEmeraldContainer, Routes.REPORTS, "qa_reports"),
                QuickActionItem(tr(lang, "স্টক", "Stock"), R.drawable.img_logo_stock_1797271405530, LightGreen, Routes.STOCK, "qa_stock"),
                QuickActionItem(tr(lang, "ক্রেতা-পার্টি", "Parties"), R.drawable.img_logo_parties_1797271424235, LightGreen, Routes.PARTIES, "qa_parties"),
                QuickActionItem(tr(lang, "AI স্টুডিও", "AI Studio"), R.drawable.img_logo_ai_1797271405640, SalesBlueContainer, Routes.AI_STUDIO, "qa_ai_studio")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            QuickActionTile(item = item, modifier = Modifier.weight(1f), onClick = { onNavigate(item.route) })
                        }
                    }
                }
            }
        }

        // AI Business Advisor Card (Firebase AI Logic)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_ai_1797271405640),
                                contentDescription = "AI Insights",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    tr(lang, "স্মার্ট AI ব্যবসা পরামর্শ", "Smart AI Business Insights"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    tr(lang, "বিক্রয়, স্টক ও লাভের রিয়েল-টাইম বিশ্লেষণ", "Real-time sales, stock & profit analysis"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onGenerateInsights,
                            modifier = Modifier.testTag("ai_insight_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_ai_1797271405640),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "বিশ্লেষণ", "Analyze"))
                        }
                    }
                    when (aiInsightState) {
                        is AiInsightUiState.Idle -> Unit
                        is AiInsightUiState.Loading -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(tr(lang, "হিসাব বিশ্লেষণ করা হচ্ছে...", "Analyzing business metrics..."), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiInsightUiState.Success -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LightGreen.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = aiInsightState.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is AiInsightUiState.Error -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = aiInsightState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Promotional Banner with generated vector art
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LightGreen),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.1f)) {
                        Text(
                            text = tr(lang, "ব্যবসা হিসাব প্রিমিয়াম", "Business Hisab Premium"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr(
                                lang,
                                "উন্নত রিপোর্ট, আনলিমিটেড ব্যাকআপ এবং AI প্রোমো স্টুডিও ব্যবহার করুন।",
                                "Unlock advanced reports, unlimited backup & AI Promo Studio."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkGreen.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onNavigate(Routes.PREMIUM) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("promo_upgrade_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo_premium_1797271425563),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr(lang, "আপগ্রেড করুন", "Upgrade"))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_promo_banner),
                        contentDescription = "Business Accounting Illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = tr(lang, "সাম্প্রতিক লেনদেন", "Recent Transactions"),
                actionText = tr(lang, "সব দেখুন", "View All"),
                onAction = { onNavigate(Routes.SALES) }
            )
        }

        if (recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = tr(lang, "এখনো কোনো লেনদেন নেই", "No transactions yet"),
                    subtitle = tr(lang, "প্রথম বিক্রয় বা ক্রয় যোগ করে আপনার হিসাব শুরু করুন।", "Add your first sale or purchase to start tracking."),
                    actionLabel = tr(lang, "+ নতুন বিক্রয়", "+ New Sale"),
                    iconRes = R.drawable.img_logo_sales_1797271382389,
                    onAction = { onNavigate(Routes.SALES) }
                )
            }
        } else {
            items(recentTransactions, key = { "${it.type}_${it.id}" }) { tx ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (tx.isPositive) LightGreen else PurchaseAmberContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (tx.isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.Default.ShoppingCart,
                                contentDescription = tx.type,
                                tint = if (tx.isPositive) PrimaryGreen else PurchaseAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${tx.partyName} • ${tx.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDateTime(tx.dateMillis, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatTaka(tx.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.isPositive) PrimaryGreen else ExpenseRose
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            StatusBadge(status = tx.status, lang = lang)
                        }
                    }
                }
            }
        }
    }
}

private data class QuickActionItem(
    val label: String,
    @DrawableRes val logoRes: Int,
    val bg: Color,
    val route: String,
    val tag: String
)

@Composable
private fun QuickActionTile(
    item: QuickActionItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(item.tag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(item.bg.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = item.logoRes),
                    contentDescription = item.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
