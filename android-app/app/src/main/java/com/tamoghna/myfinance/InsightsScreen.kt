package com.tamoghna.myfinance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class MonthFlow(val label: String, val income: Long, val spending: Long)
private data class CategorySpend(val name: String, val amountPaise: Long)
private data class AccountSpend(val name: String, val amountPaise: Long)
private data class PayeeSpend(val name: String, val category: String, val accounts: String, val amountPaise: Long, val latestDate: String)

@Composable
internal fun InsightsScreen(
    data: InsightsData?,
    busy: Boolean,
    periodMonths: Int,
    onPeriodChange: (Int) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    var selectedCategory by remember(data, periodMonths) { mutableStateOf("") }
    val start = YearMonth.now().minusMonths((periodMonths - 1).toLong()).atDay(1)
    val periodTransactions = remember(data, periodMonths) {
        data?.transactions.orEmpty().filter { tx ->
            val date = runCatching { LocalDate.parse(tx.date) }.getOrNull()
            date != null && !date.isBefore(start) && !date.isAfter(LocalDate.now())
        }
    }
    val spendRows = remember(periodTransactions) { periodTransactions.filter { it.type.equals("withdrawal", true) } }
    val incomePaise = remember(periodTransactions) { periodTransactions.filter { it.type.equals("deposit", true) }.sumOf { it.amountPaise } }
    val spendPaise = remember(spendRows) { spendRows.sumOf { it.amountPaise } }
    val flows = remember(periodTransactions, periodMonths) { monthlyFlows(periodTransactions, periodMonths) }
    val categories = remember(spendRows) {
        spendRows.groupBy { it.category.ifBlank { "Uncategorised" } }
            .map { (name, rows) -> CategorySpend(name, rows.sumOf { it.amountPaise }) }
            .sortedByDescending { it.amountPaise }
    }
    val activeCategory = categories.firstOrNull { it.name == selectedCategory }?.name ?: categories.firstOrNull()?.name.orEmpty()
    val accountSpend = remember(spendRows, activeCategory) {
        spendRows.filter { (it.category.ifBlank { "Uncategorised" }) == activeCategory }
            .groupBy { it.source.ifBlank { "Account not recorded" } }
            .map { (name, rows) -> AccountSpend(name, rows.sumOf { it.amountPaise }) }
            .sortedByDescending { it.amountPaise }
    }
    val payees = remember(spendRows) { topPayees(spendRows) }
    Box(Modifier.fillMaxSize().background(palette.background)) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(
            palette.primary.copy(alpha = if (palette.background.luminance() < 0.4f) .13f else .08f),
            palette.tertiary.copy(alpha = .05f), palette.background,
        ))))
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(Modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1, 3, 6, 12).forEach { months ->
                            val active = months == periodMonths
                            TextButton(
                                onClick = { if (!active) onPeriodChange(months) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (active) palette.primary.copy(alpha = .16f) else palette.surface.copy(alpha = .42f),
                                    contentColor = if (active) palette.primary else palette.onSurfaceVariant,
                                ),
                            ) { Text("${months}M", fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) }
                        }
                    }
                    Text("Ledger activity · INR · ${if (periodMonths == 1) "1 month" else "$periodMonths months"}", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
                }
            }
            if (data == null) {
                item { GlassPanel {
                    Text(if (busy) "Loading your insights…" else "Insights will appear here", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Activity is calculated from the transactions already recorded in Firefly.", color = palette.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPanel(Modifier.weight(1f)) {
                            Text("Money out", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
                            Text(formatInr(spendPaise), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.primary)
                            Text("${spendRows.size} payments", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                        }
                        GlassPanel(Modifier.weight(1f)) {
                            Text("Money in", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
                            Text(formatInr(incomePaise), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.primary)
                            Text("Deposits · transfers excluded", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                        }
                    }
                }
                item {
                    GlassPanel {
                        SectionTitle("Cash flow", "Monthly totals")
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            LegendDot("Money in", palette.primary)
                            LegendDot("Money out", palette.tertiary)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowChart(flows)
                    }
                }
                item {
                    GlassPanel {
                        SectionTitle("Spending by category", "Tap a category to see which account paid")
                        if (categories.isEmpty()) {
                            Text("No withdrawals in this period.", color = palette.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        } else {
                            categories.take(6).forEach { row ->
                                val chosen = row.name == activeCategory
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .background(if (chosen) palette.primary.copy(alpha = .09f) else Color.Transparent)
                                        .clickable { selectedCategory = row.name }.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(row.name, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(formatInr(row.amountPaise), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    AmountTrack(row.amountPaise, categories.first().amountPaise, palette.primary)
                                }
                            }
                        }
                        if (categories.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            SectionTitle(activeCategory, "Paid from these accounts")
                            accountSpend.forEach { row ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(row.name, Modifier.width(118.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    AmountTrack(row.amountPaise, accountSpend.firstOrNull()?.amountPaise ?: row.amountPaise, palette.secondary, Modifier.weight(1f))
                                    Text(formatInr(row.amountPaise), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                item {
                    GlassPanel {
                        SectionTitle("Who you paid", "Top payees · includes source account")
                        if (payees.isEmpty()) Text("No payees found for spending in this period.", color = palette.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        payees.forEachIndexed { index, row ->
                            if (index > 0) androidx.compose.material3.HorizontalDivider(color = palette.onSurface.copy(alpha = .08f))
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(row.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${row.category} · ${row.accounts}", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatInr(row.amountPaise), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(row.latestDate, style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item {
                    GlassPanel {
                        SectionTitle("Net worth", "Saved month-end snapshots")
                        val snapshots = data.netWorthHistory.filter { snap ->
                            runCatching { LocalDate.parse(snap.date) }.getOrNull()?.isAfter(start.minusDays(1)) == true
                        }
                        if (snapshots.size < 2) {
                            Text("More saved month-end snapshots are needed to show a trend.", color = palette.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        } else {
                            SnapshotChart(snapshots)
                            Text("Only recorded snapshots are shown; missing months are not estimated.", color = palette.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                item {
                    Text("Transfers between your own accounts are excluded from spending. Figures come from Firefly and are shown in INR.", Modifier.padding(horizontal = 4.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceVariant)
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun GlassPanel(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < .4f
    Surface(
        modifier = modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = if (dark) .20f else .82f), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = scheme.surface.copy(alpha = if (dark) .96f else .94f),
        contentColor = scheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FlowChart(flows: List<MonthFlow>) {
    val maxValue = flows.maxOfOrNull { maxOf(it.income, it.spending) }?.coerceAtLeast(1L) ?: 1L
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().height(102.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            flows.forEach { flow ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Row(Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                        Box(Modifier.width(9.dp).height((flow.income.toDouble() / maxValue * 78).toInt().coerceAtLeast(if (flow.income > 0) 3 else 0).dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(MaterialTheme.colorScheme.primary))
                        Spacer(Modifier.width(3.dp))
                        Box(Modifier.width(9.dp).height((flow.spending.toDouble() / maxValue * 78).toInt().coerceAtLeast(if (flow.spending > 0) 3 else 0).dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(MaterialTheme.colorScheme.tertiary))
                    }
                    Text(flow.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AmountTrack(amount: Long, maximum: Long, color: Color, modifier: Modifier = Modifier) {
    val fraction = if (maximum <= 0L) 0f else (amount.toDouble() / maximum).toFloat().coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .08f))) {
        Box(Modifier.fillMaxWidth(fraction).height(7.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(color, color.copy(alpha = .65f)))))
    }
}

@Composable
private fun SnapshotChart(snapshots: List<NetWorthSnapshot>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val values = snapshots.map { it.netWorthPaise }
    val low = values.minOrNull() ?: 0L
    val high = values.maxOrNull() ?: 0L
    val span = (high - low).coerceAtLeast(1L)
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(112.dp).padding(horizontal = 5.dp, vertical = 8.dp)) {
        val left = 8f
        val right = size.width - 8f
        val top = 8f
        val bottom = size.height - 8f
        val first = runCatching { LocalDate.parse(snapshots.first().date).toEpochDay() }.getOrDefault(0L)
        val last = runCatching { LocalDate.parse(snapshots.last().date).toEpochDay() }.getOrDefault(first + 1)
        val daySpan = (last - first).coerceAtLeast(1L)
        val pts = snapshots.map { snap ->
            val day = runCatching { LocalDate.parse(snap.date).toEpochDay() }.getOrDefault(first)
            val x = left + (day - first).toFloat() / daySpan * (right - left)
            val y = bottom - (snap.netWorthPaise - low).toFloat() / span.toFloat() * (bottom - top)
            androidx.compose.ui.geometry.Offset(x, y)
        }
        for (i in 0 until pts.lastIndex) drawLine(lineColor, pts[i], pts[i + 1], strokeWidth = 3.dp.toPx())
        pts.forEach { drawCircle(lineColor, radius = 4.dp.toPx(), center = it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${snapshots.first().date.take(7)} · ${formatInr(snapshots.first().netWorthPaise)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${snapshots.last().date.take(7)} · ${formatInr(snapshots.last().netWorthPaise)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun monthlyFlows(transactions: List<FinanceTransaction>, months: Int): List<MonthFlow> {
    val current = YearMonth.now()
    return (months - 1 downTo 0).map { offset ->
        val month = current.minusMonths(offset.toLong())
        var income = 0L
        var spending = 0L
        transactions.forEach { tx ->
            val date = runCatching { LocalDate.parse(tx.date) }.getOrNull() ?: return@forEach
            if (YearMonth.from(date) != month) return@forEach
            when (tx.type.lowercase(Locale.ROOT)) {
                "withdrawal" -> spending += tx.amountPaise
                "deposit" -> income += tx.amountPaise
            }
        }
        MonthFlow(month.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())), income, spending)
    }
}

private fun topPayees(rows: List<FinanceTransaction>): List<PayeeSpend> = rows
    .groupBy { it.payee.ifBlank { it.description.ifBlank { "Payee not recorded" } } }
    .map { (name, grouped) ->
        val latest = grouped.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.maxOrNull()?.toString().orEmpty()
        PayeeSpend(
            name = name,
            category = grouped.map { it.category.ifBlank { "Uncategorised" } }.distinct().let { if (it.size == 1) it.first() else "Multiple categories" },
            accounts = grouped.map { it.source.ifBlank { "Account not recorded" } }.distinct().joinToString(", "),
            amountPaise = grouped.sumOf { it.amountPaise },
            latestDate = latest,
        )
    }
    .sortedByDescending { it.amountPaise }
    .take(8)

private fun Color.luminance(): Float = (0.2126f * red + 0.7152f * green + 0.0722f * blue)
