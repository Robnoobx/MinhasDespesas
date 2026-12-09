package com.minhasdespesas.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.minhasdespesas.app.di.AppContainer

class AppViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ResumoViewModel::class.java) -> ResumoViewModel(
                categoryRepository = container.categoryRepository,
                creditCardRepository = container.creditCardRepository,
                incomeRepository = container.incomeRepository,
                expenseRepository = container.expenseRepository,
                addExpenseUseCase = container.addExpenseUseCase,
                addIncomeUseCase = container.addIncomeUseCase,
                addCreditCardExpenseUseCase = container.addCreditCardExpenseUseCase,
                deleteCategoryUseCase = container.deleteCategoryUseCase
            ) as T

            modelClass.isAssignableFrom(AnalisesViewModel::class.java) -> AnalisesViewModel(
                categoryRepository = container.categoryRepository,
                incomeRepository = container.incomeRepository,
                expenseRepository = container.expenseRepository
            ) as T

            modelClass.isAssignableFrom(AjustesViewModel::class.java) -> AjustesViewModel(
                settingsDataStore = container.settingsDataStore,
                categoryRepository = container.categoryRepository,
                backupAndExportUseCase = container.backupAndExportUseCase
            ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
