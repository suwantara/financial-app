package id.pribadi.keuanganv2.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SavingsGoalEntity
import id.pribadi.keuanganv2.domain.BudgetProgress
import id.pribadi.keuanganv2.domain.budgetProgress
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.parseDateInput
import id.pribadi.keuanganv2.util.parseRupiahInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
internal fun CategoryBudgetsScreen(onBack: () -> Unit, onGlobalBudget: () -> Unit) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val dao = app.database.planningDao()
    val scope = rememberCoroutineScope()
    var periodText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val period = YearMonth.parse(periodText)
    val categories by remember(app) { app.repository.observeCategories(TransactionType.EXPENSE) }
        .collectAsState(initial = emptyList())
    val progress by remember(dao, period) {
        combine(
            dao.observeBudgets(period.toString()),
            dao.observeCategorySpending(period.plusMonths(1).atDay(1).toString()),
        ) { rules, spending -> budgetProgress(period, rules, spending) }.flowOn(Dispatchers.Default)
    }.collectAsState(initial = emptyMap())
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }

    val budgeted = progress.values
    val totalLimit = budgeted.sumOf { it.available }
    val totalSpent = budgeted.sumOf { it.spent }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
    ) {
        item { SettingsSubHeader("Anggaran", onBack) }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MonthSelector(period.year, period.monthValue, onMoveMonth = { delta ->
                    periodText = period.plusMonths(delta).toString()
                })
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onGlobalBudget) {
                    Text("Batas total", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
        item { BudgetSummary(totalLimit, totalSpent) }
        item { Spacer(Modifier.height(24.dp)) }
        item {
            Text(
                "KATEGORI",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        items(categories, key = { it.id }) { category ->
            BudgetRow(category.name, progress[category.id]?.takeIf { it.available > 0 }) {
                editing = category
            }
            HorizontalDivider(color = FinanceColors.Line)
        }
        item {
            Text(
                "Ketuk kategori untuk mengatur batasnya. Aktifkan teruskan sisa agar kelebihan bulan ini menjadi tambahan bulan depan.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }

    editing?.let { category ->
        BudgetEditor(
            category,
            progress[category.id]?.base,
            onDismiss = { editing = null },
            onSave = { limit, rollover ->
                scope.launch {
                    dao.saveBudget(BudgetEntity(category.id, period.toString(), limit, rollover))
                    editing = null
                }
            },
        )
    }
}

@Composable
private fun BudgetSummary(limit: Long, spent: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "ANGGARAN BULAN INI",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.4.sp,
            color = FinanceColors.Muted,
        )
        if (limit <= 0) {
            Text(
                "Belum ada batas anggaran. Tetapkan batas pada kategori di bawah.",
                style = MaterialTheme.typography.bodyMedium,
                color = FinanceColors.Muted,
            )
            return
        }
        val remaining = limit - spent
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(formatRupiah(spent), style = MaterialTheme.typography.headlineMedium, color = FinanceColors.Ink)
            Text(
                "dari ${formatRupiah(limit)}",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        val percent = percentOf(spent, limit)
        val color = when {
            percent >= 100 -> FinanceColors.Negative
            percent >= 75 -> FinanceColors.Warning
            else -> MaterialTheme.colorScheme.primary
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(FinanceColors.SurfaceRaised, CircleShape)) {
            Box(
                Modifier
                    .fillMaxWidth(percent.coerceIn(0, 100).toFloat() / 100f)
                    .height(8.dp)
                    .background(color, CircleShape),
            )
        }
        Text(
            if (remaining < 0) "Melebihi ${formatRupiah(-remaining)}" else "Sisa ${formatRupiah(remaining)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (remaining < 0) FinanceColors.Negative else FinanceColors.Muted,
        )
    }
}

@Composable
private fun BudgetRow(name: String, budget: BudgetProgress?, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Ink,
            )
            if (budget == null) {
                Text("Belum ada batas", style = MaterialTheme.typography.labelMedium, color = FinanceColors.Muted)
            } else {
                Text(formatRupiah(budget.spent), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = FinanceColors.Ink)
                Text(" / ${formatRupiah(budget.available)}", style = MaterialTheme.typography.labelSmall, color = FinanceColors.Muted)
            }
        }
        if (budget != null) {
            val percent = percentOf(budget.spent, budget.available)
            val color = when {
                percent >= 100 -> FinanceColors.Negative
                percent >= 75 -> FinanceColors.Warning
                else -> MaterialTheme.colorScheme.primary
            }
            Box(Modifier.fillMaxWidth().height(6.dp).background(FinanceColors.SurfaceRaised, CircleShape)) {
                Box(
                    Modifier
                        .fillMaxWidth(percent.coerceIn(0, 100).toFloat() / 100f)
                        .height(6.dp)
                        .background(color, CircleShape),
                )
            }
            val remaining = budget.available - budget.spent
            val carry = if (budget.carried == 0L) "" else " · rollover ${formatRupiah(budget.carried)}"
            Text(
                (if (remaining < 0) "Melebihi ${formatRupiah(-remaining)}" else "Sisa ${formatRupiah(remaining)}") + carry,
                style = MaterialTheme.typography.labelSmall,
                color = if (remaining < 0) FinanceColors.Negative else FinanceColors.Muted,
            )
        }
    }
}

private fun percentOf(spent: Long, limit: Long): Int =
    if (limit <= 0) 0 else spent.toBigDecimal().movePointRight(2)
        .divide(limit.toBigDecimal(), 0, RoundingMode.DOWN).toInt()

@Composable
private fun BudgetEditor(
    category: CategoryEntity,
    existing: BudgetEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, Boolean) -> Unit,
) {
    var amount by rememberSaveable(category.id) { mutableStateOf(existing?.amountLimit?.let { formatAmountInput(it.toString()) }.orEmpty()) }
    var rollover by rememberSaveable(category.id) { mutableStateOf(existing?.isRollover ?: false) }
    var confirmDeactivate by rememberSaveable(category.id) { mutableStateOf(false) }
    val parsed = parseRupiahInput(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batas anggaran · ${category.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = formatAmountInput(it) },
                    label = { Text("Batas bulanan (IDR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rollover, onCheckedChange = { rollover = it })
                    Text("Teruskan sisa ke bulan berikutnya")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let { onSave(it, rollover) } }, enabled = parsed != null) { Text("Simpan") }
        },
        dismissButton = {
            if (existing != null && existing.amountLimit > 0) {
                TextButton(onClick = { confirmDeactivate = true }) { Text("Nonaktifkan") }
            } else {
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
    )
    if (confirmDeactivate) {
        AlertDialog(
            onDismissRequest = { confirmDeactivate = false },
            title = { Text("Nonaktifkan batas ${category.name}?") },
            text = { Text("Pengeluaran tetap tercatat, tetapi tidak lagi diukur terhadap batas kategori ini.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeactivate = false
                    onSave(0, false)
                }) { Text("Nonaktifkan", color = FinanceColors.Negative) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeactivate = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
internal fun SavingsGoalsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val dao = app.database.planningDao()
    val goals by remember(dao) { dao.observeGoals() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var depositing by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
    ) {
        item { SettingsSubHeader("Target tabungan", onBack) }
        item { Spacer(Modifier.height(12.dp)) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "TARGET AKTIF",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = FinanceColors.Muted,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { editing = null; showEditor = true }) {
                    Text("Buat target", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (goals.isEmpty()) {
            item {
                Text(
                    "Belum ada target tabungan. Tentukan nominal dan tanggalnya, lalu catat setoranmu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FinanceColors.Muted,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        items(goals, key = { it.id }) { goal ->
            SavingsGoalRow(
                goal = goal,
                onClick = { editing = goal; showEditor = true },
                onDeposit = { depositing = goal },
            )
            HorizontalDivider(color = FinanceColors.Line)
        }
    }

    depositing?.let { goal ->
        DepositDialog(
            goal = goal,
            onDismiss = { depositing = null },
            onDeposit = { amount ->
                scope.launch {
                    dao.saveGoal(
                        goal.copy(
                            currentAmount = (goal.currentAmount + amount)
                                .coerceAtMost(goal.targetAmount),
                        ),
                    )
                    depositing = null
                }
            },
        )
    }

    if (showEditor) {
        GoalEditor(
            goal = editing,
            onDismiss = { showEditor = false },
            onSave = { value ->
                scope.launch { dao.saveGoal(value); showEditor = false }
            },
            onDelete = { id ->
                scope.launch { dao.deleteGoal(id); showEditor = false }
            },
        )
    }
}

@Composable
private fun SavingsGoalRow(goal: SavingsGoalEntity, onClick: () -> Unit, onDeposit: () -> Unit) {
    val progressPercent = percentOf(goal.currentAmount, goal.targetAmount).coerceIn(0, 100)
    val done = goal.targetAmount > 0 && goal.currentAmount >= goal.targetAmount
    val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0)

    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                goal.name,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Ink,
            )
            Text(
                if (done) "Tercapai" else "$progressPercent%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (done) FinanceColors.Income else FinanceColors.Ink,
            )
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.padding(start = 4.dp).size(16.dp),
                tint = FinanceColors.Muted,
            )
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(formatRupiah(goal.currentAmount), style = MaterialTheme.typography.titleLarge, color = FinanceColors.Ink)
            Text(
                "dari ${formatRupiah(goal.targetAmount)}",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(FinanceColors.SurfaceRaised, CircleShape)) {
            Box(
                Modifier
                    .fillMaxWidth(progressPercent.toFloat() / 100f)
                    .height(8.dp)
                    .background(if (done) FinanceColors.Income else FinanceColors.Accent, CircleShape),
            )
        }
        val date = goal.targetDate?.let(LocalDate::parse)
        val today = LocalDate.now()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (done) "Target tercapai. Pertimbangkan target baru." else "Sisa ${formatRupiah(remaining)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (done) FinanceColors.Income else FinanceColors.Muted,
                )
                if (!done && date != null && date.isAfter(today)) {
                    val monthCount = ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(date)).coerceAtLeast(1)
                    val monthly = remaining.toBigDecimal().divide(monthCount.toBigDecimal(), 0, RoundingMode.CEILING).longValueExact()
                    Text(
                        "Target ${formatDateInput(goal.targetDate)} · saran ${formatRupiah(monthly)}/bulan",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinanceColors.Muted,
                    )
                } else {
                    goal.targetDate?.let {
                        Text(
                            "Target ${formatDateInput(it)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinanceColors.Muted,
                        )
                    }
                }
            }
            if (!done) {
                TextButton(
                    onClick = onDeposit,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Setor", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

@Composable
private fun DepositDialog(
    goal: SavingsGoalEntity,
    onDismiss: () -> Unit,
    onDeposit: (Long) -> Unit,
) {
    var input by rememberSaveable(goal.id) { mutableStateOf("") }
    val (field, onFieldChange) = rememberMaskedField(
        value = input,
        onValueChange = { input = it },
        mask = ::formatAmountInput,
    )
    val amount = parseRupiahInput(input)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setor ke ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = field,
                    onValueChange = onFieldChange,
                    label = { Text("Nominal setoran (IDR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Sisa ${formatRupiah((goal.targetAmount - goal.currentAmount).coerceAtLeast(0))} menuju target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinanceColors.Muted,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let(onDeposit) },
                enabled = amount != null && amount > 0,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
            ) { Text("Setor", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun GoalEditor(
    goal: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(goal?.name.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(goal?.targetAmount?.let { formatAmountInput(it.toString()) }.orEmpty()) }
    var saved by rememberSaveable { mutableStateOf(goal?.currentAmount?.let { formatAmountInput(it.toString()) }.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(goal?.targetDate?.let(::formatDateInput).orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val (targetField, onTargetFieldChange) = rememberMaskedField(
        value = target,
        onValueChange = { target = it },
        mask = ::formatAmountInput,
    )
    val (savedField, onSavedFieldChange) = rememberMaskedField(
        value = saved,
        onValueChange = { saved = it },
        mask = ::formatAmountInput,
    )
    val (dateField, onDateFieldChange) = rememberMaskedField(
        value = date,
        onValueChange = { date = it },
        mask = ::formatDateTyping,
    )

    val amount = parseRupiahInput(target)
    val current = if (saved.isBlank() || saved.filter(Char::isDigit) == "0") 0L else parseRupiahInput(saved)
    val targetDate = parseDateInput(date)
    val valid = name.isNotBlank() && amount != null && amount > 0 && current != null &&
        (date.isBlank() || targetDate != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (goal == null) "Target baru" else "Ubah target",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (goal == null) "Tentukan tujuan dan tanggalnya." else goal.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinanceColors.Muted,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama target") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetField,
                    onValueChange = onTargetFieldChange,
                    label = { Text("Target (IDR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = savedField,
                    onValueChange = onSavedFieldChange,
                    label = { Text("Sudah terkumpul (IDR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (amount != null && amount > 0) {
                    val filled = (current ?: 0L).coerceIn(0, amount)
                    val percent = percentOf(filled, amount)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${formatRupiah(filled)} dari ${formatRupiah(amount)}",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                color = FinanceColors.Muted,
                            )
                            Text(
                                "$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FinanceColors.Ink,
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).background(FinanceColors.SurfaceRaised, CircleShape)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(percent.coerceIn(0, 100).toFloat() / 100f)
                                    .height(6.dp)
                                    .background(FinanceColors.Accent, CircleShape),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = dateField,
                    onValueChange = onDateFieldChange,
                    label = { Text("Target tanggal (DD/MM/YYYY)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (amount != null && current != null) {
                        onSave(
                            SavingsGoalEntity(
                                goal?.id ?: createId("goal"),
                                name.trim(),
                                amount,
                                current,
                                targetDate,
                            ),
                        )
                    }
                },
                enabled = valid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
            ) { Text("Simpan", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (goal != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Hapus", color = FinanceColors.Negative)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
    )
    if (confirmDelete && goal != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus target ${goal.name}?") },
            confirmButton = { TextButton(onClick = { onDelete(goal.id) }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}
