package id.pribadi.keuanganv2.domain

import id.pribadi.keuanganv2.data.local.dao.MonthlyCategoryExpense
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import java.time.YearMonth

internal data class BudgetProgress(
    val base: BudgetEntity,
    val carried: Long,
    val spent: Long,
) {
    val available: Long get() = base.amountLimit + carried
}

/** Compute carry from the ledger, so retries and corrections do not apply it twice. */
internal fun budgetProgress(
    period: YearMonth,
    budgets: List<BudgetEntity>,
    expenses: List<MonthlyCategoryExpense>,
): Map<String, BudgetProgress> {
    val spending = expenses.associate { (it.category_id to it.period) to it.spent }
    return budgets.groupBy { it.categoryId }.mapValues { (categoryId, rules) ->
        val byMonth = rules.associateBy { YearMonth.parse(it.period) }
        val first = byMonth.keys.min()
        var month = first
        var active = byMonth.getValue(first)
        var remaining = 0L
        while (month < period) {
            active = byMonth[month] ?: active
            val available = active.amountLimit + remaining.coerceAtMost(Long.MAX_VALUE - active.amountLimit)
            val spent = spending[categoryId to month.toString()] ?: 0L
            remaining = if (active.isRollover && active.amountLimit > 0) (available - spent).coerceAtLeast(0) else 0
            month = month.plusMonths(1)
        }
        active = byMonth[period] ?: active
        BudgetProgress(
            base = active,
            carried = if (active.amountLimit == 0L || !active.isRollover) 0 else remaining.coerceAtMost(Long.MAX_VALUE - active.amountLimit),
            spent = spending[categoryId to period.toString()] ?: 0L,
        )
    }
}
