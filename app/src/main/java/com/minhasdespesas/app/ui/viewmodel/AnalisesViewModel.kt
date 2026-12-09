package com.minhasdespesas.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.data.repository.IncomeRepository
import com.minhasdespesas.app.domain.model.CategorySpending
import com.minhasdespesas.app.domain.model.MonthlyComparison
import com.minhasdespesas.app.util.addMonths
import com.minhasdespesas.app.util.shortMonthNamePtBr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

data class AnalisesUiState(
    val mes: Int = LocalDate.now().monthValue,
    val ano: Int = LocalDate.now().year,
    val sixMonthHistory: List<MonthlyComparison> = emptyList(),
    val categoryBreakdown: List<CategorySpending> = emptyList(),
    val totalMonthExpenses: BigDecimal = BigDecimal.ZERO
)

class AnalisesViewModel(
    private val categoryRepository: CategoryRepository,
    private val incomeRepository: IncomeRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalisesUiState())
    val uiState: StateFlow<AnalisesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun previousMonth() {
        val (m, y) = addMonths(_uiState.value.mes, _uiState.value.ano, -1)
        loadForPeriod(m, y)
    }

    fun nextMonth() {
        val (m, y) = addMonths(_uiState.value.mes, _uiState.value.ano, 1)
        loadForPeriod(m, y)
    }

    fun refresh() {
        loadForPeriod(_uiState.value.mes, _uiState.value.ano)
    }

    private fun loadForPeriod(mes: Int, ano: Int) {
        viewModelScope.launch {
            val history = (-5..0).map { offset ->
                val (m, y) = addMonths(mes, ano, offset)
                val incomes = incomeRepository.getByMonth(m, y)
                val expenses = expenseRepository.getByMonth(m, y)
                val totalRec = incomes.fold(BigDecimal.ZERO) { acc, i -> acc.add(i.valor) }
                val totalDesp = expenses.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.valor) }
                MonthlyComparison(
                    mes = m,
                    ano = y,
                    label = "${shortMonthNamePtBr(m)}/${y % 100}",
                    receitas = totalRec,
                    despesas = totalDesp
                )
            }

            val monthExpenses = expenseRepository.getByMonthWithCategory(mes, ano)
            val totalMonth = monthExpenses.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.expense.valor) }
            val categories = categoryRepository.getAll().associateBy { it.id }

            val grouped = monthExpenses
                .groupBy { it.category?.id ?: -1L }
                .map { (catId, list) ->
                    val cat = categories[catId] ?: com.minhasdespesas.app.domain.model.Category(
                        id = -1L,
                        name = "Sem centro de custo",
                        colorHex = 0xFF9CA3AF,
                        iconName = "category"
                    )
                    val sum = list.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.expense.valor) }
                    val pct = if (totalMonth > BigDecimal.ZERO) {
                        (sum.toFloat() / totalMonth.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    CategorySpending(category = cat, total = sum, percentage = pct)
                }
                .sortedByDescending { it.total }

            _uiState.value = AnalisesUiState(
                mes = mes,
                ano = ano,
                sixMonthHistory = history,
                categoryBreakdown = grouped,
                totalMonthExpenses = totalMonth
            )
        }
    }
}
