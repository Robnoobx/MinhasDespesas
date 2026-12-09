package com.minhasdespesas.app.di

import android.content.Context
import com.minhasdespesas.app.data.local.AppDatabase
import com.minhasdespesas.app.data.local.SettingsDataStore
import com.minhasdespesas.app.data.repository.CardPurchaseRepository
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.CreditCardRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.data.repository.IncomeRepository
import com.minhasdespesas.app.domain.usecase.AddCreditCardExpenseUseCase
import com.minhasdespesas.app.domain.usecase.AddExpenseUseCase
import com.minhasdespesas.app.domain.usecase.AddIncomeUseCase
import com.minhasdespesas.app.domain.usecase.BackupAndExportUseCase
import com.minhasdespesas.app.domain.usecase.CardProjectionUseCase
import com.minhasdespesas.app.domain.usecase.DeleteCategoryUseCase
import com.minhasdespesas.app.domain.usecase.SyncCardInvoicesUseCase

class AppContainer(context: Context) {

    val database: AppDatabase = AppDatabase.create(context)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(context)

    val categoryRepository = CategoryRepository(database.categoryDao())
    val incomeRepository = IncomeRepository(database.incomeDao())
    val expenseRepository = ExpenseRepository(database.expenseDao())
    val creditCardRepository = CreditCardRepository(database.creditCardDao())
    val cardPurchaseRepository = CardPurchaseRepository(database.cardPurchaseDao())

    val cardProjectionUseCase = CardProjectionUseCase()
    val addExpenseUseCase = AddExpenseUseCase(expenseRepository)
    val addIncomeUseCase = AddIncomeUseCase(incomeRepository)
    val addCreditCardExpenseUseCase = AddCreditCardExpenseUseCase(
        expenseRepository = expenseRepository,
        cardPurchaseRepository = cardPurchaseRepository,
        cardProjectionUseCase = cardProjectionUseCase
    )
    val deleteCategoryUseCase = DeleteCategoryUseCase(
        categoryRepository = categoryRepository,
        expenseRepository = expenseRepository
    )
    val syncCardInvoicesUseCase = SyncCardInvoicesUseCase(
        creditCardRepository = creditCardRepository,
        cardPurchaseRepository = cardPurchaseRepository,
        expenseRepository = expenseRepository,
        categoryRepository = categoryRepository,
        cardProjectionUseCase = cardProjectionUseCase
    )
    val backupAndExportUseCase = BackupAndExportUseCase(
        context = context,
        database = database,
        categoryRepository = categoryRepository,
        incomeRepository = incomeRepository,
        expenseRepository = expenseRepository,
        creditCardRepository = creditCardRepository,
        cardPurchaseRepository = cardPurchaseRepository
    )
}
