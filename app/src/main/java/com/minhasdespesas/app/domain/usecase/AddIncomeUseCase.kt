package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.data.repository.IncomeRepository
import com.minhasdespesas.app.domain.model.Income
import com.minhasdespesas.app.util.addMonths

class AddIncomeUseCase(
    private val incomeRepository: IncomeRepository
) {
    suspend operator fun invoke(income: Income) {
        if (!income.recorrente) {
            incomeRepository.insert(income)
        } else {
            val occurrences = (0 until 12).map { offset ->
                val (mes, ano) = addMonths(income.mesReferencia, income.anoReferencia, offset)
                income.copy(
                    id = 0,
                    mesReferencia = mes,
                    anoReferencia = ano
                )
            }
            incomeRepository.insertAll(occurrences)
        }
    }
}
