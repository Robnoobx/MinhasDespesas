package com.minhasdespesas.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.CreditCardRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.data.repository.IncomeRepository
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.ExpenseFilterStatus
import com.minhasdespesas.app.domain.model.ExpenseWithCategory
import com.minhasdespesas.app.domain.model.Income
import com.minhasdespesas.app.domain.usecase.AddCreditCardExpenseUseCase
import com.minhasdespesas.app.domain.usecase.AddExpenseUseCase
import com.minhasdespesas.app.domain.usecase.AddIncomeUseCase
import com.minhasdespesas.app.domain.usecase.CategoryDeleteAction
import com.minhasdespesas.app.domain.usecase.DeleteCategoryUseCase
import com.minhasdespesas.app.util.addMonths
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

data class PendingCategoryDelete(
    val category: Category,
    val linkedExpensesCount: Int
)

data class ResumoUiState(
    val mes: Int = LocalDate.now().monthValue,
    val ano: Int = LocalDate.now().year,
    val categories: List<Category> = emptyList(),
    val creditCards: List<CreditCard> = emptyList(),
    val incomes: List<Income> = emptyList(),
    val allExpenses: List<ExpenseWithCategory> = emptyList(),
    val filteredExpenses: List<ExpenseWithCategory> = emptyList(),
    val statusFilter: ExpenseFilterStatus = ExpenseFilterStatus.ALL,
    val selectedCategoryId: Long? = null,
    val totalReceitas: BigDecimal = BigDecimal.ZERO,
    val totalDespesas: BigDecimal = BigDecimal.ZERO,
    val totalPago: BigDecimal = BigDecimal.ZERO,
    val totalFaltaPagar: BigDecimal = BigDecimal.ZERO,
    val saldoPrevisto: BigDecimal = BigDecimal.ZERO,
    val pendingCategoryDelete: PendingCategoryDelete? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ResumoViewModel(
    private val categoryRepository: CategoryRepository,
    private val creditCardRepository: CreditCardRepository,
    private val incomeRepository: IncomeRepository,
    private val expenseRepository: ExpenseRepository,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val addIncomeUseCase: AddIncomeUseCase,
    private val addCreditCardExpenseUseCase: AddCreditCardExpenseUseCase,
    private val deleteCategoryUseCase: DeleteCategoryUseCase
) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(
        LocalDate.now().monthValue to LocalDate.now().year
    )
    private val _statusFilter = MutableStateFlow(ExpenseFilterStatus.ALL)
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    private val _pendingCategoryDelete = MutableStateFlow<PendingCategoryDelete?>(null)

    private val _incomesFlow = _selectedPeriod.flatMapLatest { (mes, ano) ->
        incomeRepository.observeByMonth(mes, ano)
    }

    private val _expensesFlow = _selectedPeriod.flatMapLatest { (mes, ano) ->
        expenseRepository.observeByMonthWithCategory(mes, ano)
    }

    private val _baseFlow = combine(
        _selectedPeriod,
        categoryRepository.observeAll(),
        creditCardRepository.observeAll(),
        _incomesFlow,
        _expensesFlow
    ) { period, categories, cards, incomes, expenses ->
        BaseData(period, categories, cards, incomes, expenses)
    }

    val uiState: StateFlow<ResumoUiState> = combine(
        _baseFlow,
        _statusFilter,
        _selectedCategoryId,
        _pendingCategoryDelete
    ) { base, statusFilter, selectedCatId, pendingDelete ->
        val period = base.period
        val categories = base.categories
        val cards = base.cards
        val incomes = base.incomes
        val expenses = base.expenses

        val filtered = expenses.filter { item ->
            val matchStatus = when (statusFilter) {
                ExpenseFilterStatus.ALL -> true
                ExpenseFilterStatus.PAID -> item.expense.pago
                ExpenseFilterStatus.UNPAID -> !item.expense.pago
            }
            val matchCategory = selectedCatId == null || item.category?.id == selectedCatId
            matchStatus && matchCategory
        }

        val totalReceitas = incomes.fold(BigDecimal.ZERO) { acc, i -> acc.add(i.valor) }
        val totalDespesas = expenses.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.expense.valor) }
        val totalPago = expenses.filter { it.expense.pago }.fold(BigDecimal.ZERO) { acc, e -> acc.add(e.expense.valor) }
        val totalFaltaPagar = totalDespesas.subtract(totalPago)
        val saldoPrevisto = totalReceitas.subtract(totalDespesas)

        ResumoUiState(
            mes = period.first,
            ano = period.second,
            categories = categories,
            creditCards = cards,
            incomes = incomes,
            allExpenses = expenses,
            filteredExpenses = filtered,
            statusFilter = statusFilter,
            selectedCategoryId = selectedCatId,
            totalReceitas = totalReceitas,
            totalDespesas = totalDespesas,
            totalPago = totalPago,
            totalFaltaPagar = totalFaltaPagar,
            saldoPrevisto = saldoPrevisto,
            pendingCategoryDelete = pendingDelete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResumoUiState()
    )

    private data class BaseData(
        val period: Pair<Int, Int>,
        val categories: List<Category>,
        val cards: List<CreditCard>,
        val incomes: List<Income>,
        val expenses: List<ExpenseWithCategory>
    )

    fun previousMonth() {
        val (m, y) = _selectedPeriod.value
        _selectedPeriod.value = addMonths(m, y, -1)
    }

    fun nextMonth() {
        val (m, y) = _selectedPeriod.value
        _selectedPeriod.value = addMonths(m, y, 1)
    }

    fun setStatusFilter(filter: ExpenseFilterStatus) {
        _statusFilter.value = filter
    }

    fun setCategoryFilter(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun toggleExpensePaid(expense: Expense, pago: Boolean) {
        viewModelScope.launch {
            expenseRepository.setPaidStatus(expense.id, pago)
        }
    }

    fun attachReceipt(expenseId: Long, uri: String) {
        viewModelScope.launch {
            expenseRepository.updateReceiptUri(expenseId, uri)
        }
    }

    fun addExpense(expense: Expense) {
        viewModelScope.launch {
            addExpenseUseCase(expense)
        }
    }

    fun addCreditCardExpense(
        card: CreditCard,
        localCompra: String,
        valorTotal: BigDecimal,
        quantidadeParcelas: Int,
        diaVencimento: Int,
        costCenterId: Long?
    ) {
        viewModelScope.launch {
            val (mes, ano) = _selectedPeriod.value
            addCreditCardExpenseUseCase(
                card = card,
                localCompra = localCompra,
                valorTotal = valorTotal,
                quantidadeParcelas = quantidadeParcelas,
                diaVencimento = diaVencimento,
                costCenterId = costCenterId,
                startMes = mes,
                startAno = ano
            )
        }
    }

    fun addCreditCard(card: CreditCard, onCreated: (CreditCard) -> Unit = {}) {
        viewModelScope.launch {
            val id = creditCardRepository.insert(card)
            onCreated(card.copy(id = id))
        }
    }

    fun deleteExpense(expense: Expense, deleteGroup: Boolean = false) {
        viewModelScope.launch {
            if (deleteGroup && !expense.grupoRecorrenciaId.isNullOrBlank()) {
                expenseRepository.deleteByRecurrenceGroup(expense.grupoRecorrenciaId)
            } else {
                expenseRepository.delete(expense)
            }
        }
    }

    fun addIncome(income: Income) {
        viewModelScope.launch {
            addIncomeUseCase(income)
        }
    }

    fun deleteIncome(income: Income) {
        viewModelScope.launch {
            incomeRepository.delete(income)
        }
    }

    fun addCategory(name: String, colorHex: Long, iconName: String = "category") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            categoryRepository.insert(
                Category(name = trimmed, colorHex = colorHex, iconName = iconName)
            )
        }
    }

    fun updateCategory(category: Category, newName: String, newColorHex: Long, newIconName: String = category.iconName) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            categoryRepository.update(
                category.copy(name = trimmed, colorHex = newColorHex, iconName = newIconName)
            )
        }
    }

    fun requestDeleteCategory(category: Category) {
        viewModelScope.launch {
            val count = deleteCategoryUseCase.getLinkedExpensesCount(category.id)
            _pendingCategoryDelete.value = PendingCategoryDelete(category, count)
        }
    }

    fun confirmDeleteCategory(action: CategoryDeleteAction) {
        val pending = _pendingCategoryDelete.value ?: return
        viewModelScope.launch {
            deleteCategoryUseCase.deleteCategory(pending.category, action)
            if (_selectedCategoryId.value == pending.category.id) {
                _selectedCategoryId.value = null
            }
            _pendingCategoryDelete.value = null
        }
    }

    fun dismissDeleteCategory() {
        _pendingCategoryDelete.value = null
    }
}
