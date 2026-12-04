package id.pribadi.keuanganv2.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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

    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsSubHeader("Anggaran kategori", onBack) }
        item {
            MonthSelector(period.year, period.monthValue, onMoveMonth = { delta ->
                periodText = period.plusMonths(delta).toString()
            })
        }
        item { TextButton(onClick = onGlobalBudget) { Text("Batas anggaran keseluruhan") } }
        items(categories, key = { it.id }) { category ->
            val budget = progress[category.id]?.takeIf { it.available > 0 }
            FinanceProgressCard(category.name, budget)
            TextButton(onClick = { editing = category }) {
                Text(if (budget == null) "Tetapkan batas" else "Ubah batas")
            }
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
private fun BudgetEditor(
    category: CategoryEntity,
    existing: BudgetEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, Boolean) -> Unit,
) {
    var amount by rememberSaveable(category.id) { mutableStateOf(existing?.amountLimit?.let { formatAmountInput(it.toString()) }.orEmpty()) }
    var rollover by rememberSaveable(category.id) { mutableStateOf(existing?.isRollover ?: false) }
    val parsed = parseRupiahInput(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(category.name) },
        text = {
            Column {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = formatAmountInput(it) },
                    label = { Text("Batas bulanan (IDR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rollover, onCheckedChange = { rollover = it })
                    Text("Teruskan sisa anggaran")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let { onSave(it, rollover) } }, enabled = parsed != null) { Text("Simpan") }
        },
        dismissButton = {
            if (existing != null && existing.amountLimit > 0) {
                TextButton(onClick = { onSave(0, false) }) { Text("Nonaktifkan") }
            } else {
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
    )
}

@Composable
private fun FinanceProgressCard(name: String, budget: BudgetProgress?) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium)
        if (budget == null) {
            Text("Batas belum ditetapkan", style = MaterialTheme.typography.labelMedium)
        } else {
            val percent = budget.spent.toBigDecimal().movePointRight(2)
                .divide(budget.available.toBigDecimal(), 0, RoundingMode.DOWN)
            val color = when {
                percent >= 100.toBigDecimal() -> FinanceColors.ExpenseMark
                percent >= 75.toBigDecimal() -> FinanceColors.Warning
                else -> MaterialTheme.colorScheme.primary
            }
            val remaining = budget.available - budget.spent
            Text(
                if (remaining < 0) "Melebihi batas ${formatRupiah(-remaining)}" else "Sisa ${formatRupiah(remaining)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            val carry = if (budget.carried == 0L) "" else " · Rollover ${formatRupiah(budget.carried)}"
            Text("Terpakai $percent%$carry", style = MaterialTheme.typography.labelMedium)
            Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
                Box(Modifier.fillMaxWidth(percent.coerceIn(0.toBigDecimal(), 100.toBigDecimal()).toFloat() / 100f)
                    .height(8.dp).background(color, CircleShape))
            }
        }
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
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsSubHeader("Target tabungan", onBack) }
        item {
            TextButton(onClick = { editing = null; showEditor = true }) { Text("Buat target") }
        }
        items(goals, key = { it.id }) { goal ->
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                Text("${formatRupiah(goal.currentAmount)} dari ${formatRupiah(goal.targetAmount)}")
                val remaining = goal.targetAmount - goal.currentAmount
                if (remaining <= 0) {
                    Text("Target tercapai", color = FinanceColors.Income)
                } else {
                    val date = goal.targetDate?.let(LocalDate::parse)
                    val today = LocalDate.now()
                    if (date != null && date.isAfter(today)) {
                        val days = ChronoUnit.DAYS.between(today, date)
                        val monthCount = ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(date)).coerceAtLeast(1)
                        val daily = remaining.toBigDecimal().divide(days.toBigDecimal(), 0, RoundingMode.CEILING).longValueExact()
                        val monthly = remaining.toBigDecimal().divide(monthCount.toBigDecimal(), 0, RoundingMode.CEILING).longValueExact()
                        Text("Saran ${formatRupiah(daily)} / hari atau ${formatRupiah(monthly)} / bulan")
                    }
                    goal.targetDate?.let { Text("Target ${formatDateInput(it)}") }
                }
                TextButton(onClick = { editing = goal; showEditor = true }) { Text("Ubah target") }
            }
        }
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
private fun GoalEditor(
    goal: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (SavingsGoalEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(goal?.name.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(goal?.targetAmount?.toString().orEmpty()) }
    var saved by rememberSaveable { mutableStateOf(goal?.currentAmount?.toString().orEmpty()) }
    var date by rememberSaveable { mutableStateOf(goal?.targetDate?.let(::formatDateInput).orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val amount = parseRupiahInput(target)
    val current = if (saved.isBlank()) 0L else saved.replace(".", "").toLongOrNull()
    val targetDate = parseDateInput(date)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (goal == null) "Target baru" else "Ubah target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama target") })
                OutlinedTextField(target, { target = formatAmountInput(it) }, label = { Text("Target (IDR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(saved, { saved = formatAmountInput(it) }, label = { Text("Sudah terkumpul (IDR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                val (dateField, onDateFieldChange) = rememberMaskedField(
                    value = date,
                    onValueChange = { date = it },
                    mask = ::formatDateTyping,
                )
                OutlinedTextField(dateField, onDateFieldChange, label = { Text("Target tanggal (DD/MM/YYYY)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && amount != null && current != null && (date.isBlank() || targetDate != null),
                onClick = {
                    if (amount != null && current != null) {
                        onSave(SavingsGoalEntity(goal?.id ?: createId("goal"), name.trim(), amount, current, targetDate))
                    }
                },
            ) { Text("Simpan") }
        },
        dismissButton = {
            if (goal == null) TextButton(onClick = onDismiss) { Text("Batal") }
            else TextButton(onClick = { confirmDelete = true }) { Text("Hapus") }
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
