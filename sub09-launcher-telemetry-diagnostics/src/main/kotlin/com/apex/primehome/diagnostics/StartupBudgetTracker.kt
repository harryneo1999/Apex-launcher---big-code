package com.apex.primehome.diagnostics

data class BudgetMeasurement(
    val phase: String,
    val durationMs: Long,
    val budgetMs: Long,
    val withinBudget: Boolean
)

/**
 * Tracks cold/warm launch, widget-mounting, catalog sync, and jank phases against SLA budgets.
 */
class StartupBudgetTracker(
    private val budgetsMs: Map<String, Long> = mapOf(
        "cold_start" to 1200L,
        "warm_start" to 400L,
        "widget_attach" to 350L,
        "catalog_sync" to 500L,
        "jank_budget" to 50L
    )
) {
    private val measurements = ArrayList<BudgetMeasurement>()

    @Synchronized
    fun record(phase: String, durationMs: Long): BudgetMeasurement {
        val budget = budgetsMs[phase] ?: 1000L
        val m = BudgetMeasurement(phase, durationMs.coerceAtLeast(0L), budget, durationMs <= budget)
        measurements += m
        return m
    }

    @Synchronized fun measurements(): List<BudgetMeasurement> = measurements.toList()
    @Synchronized fun violations(): List<BudgetMeasurement> = measurements.filterNot { it.withinBudget }
}
