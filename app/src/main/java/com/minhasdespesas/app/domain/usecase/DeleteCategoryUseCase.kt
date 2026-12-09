package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.domain.model.Category

enum class CategoryDeleteAction {
    UNLINK_EXPENSES,
    DELETE_EXPENSES
}

class DeleteCategoryUseCase(
    private val categoryRepository: CategoryRepository,
    private val expenseRepository: ExpenseRepository
) {
    suspend fun getLinkedExpensesCount(costCenterId: Long): Int =
        expenseRepository.countByCostCenter(costCenterId)

    suspend fun deleteCategory(category: Category, action: CategoryDeleteAction) {
        val linkedCount = expenseRepository.countByCostCenter(category.id)
        if (linkedCount > 0) {
            when (action) {
                CategoryDeleteAction.UNLINK_EXPENSES -> {
                    expenseRepository.clearCostCenter(category.id)
                }
                CategoryDeleteAction.DELETE_EXPENSES -> {
                    expenseRepository.deleteByCostCenter(category.id)
                }
            }
        }
        categoryRepository.delete(category)
    }
}
