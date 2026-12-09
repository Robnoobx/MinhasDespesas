package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.RecurrenceType
import com.minhasdespesas.app.util.addMonths
import java.util.UUID

class AddExpenseUseCase(
    private val expenseRepository: ExpenseRepository
) {
    suspend operator fun invoke(expense: Expense) {
        when (expense.tipoRecorrencia) {
            RecurrenceType.UNICA -> {
                expenseRepository.insert(
                    expense.copy(
                        parcelaAtual = null,
                        totalParcelas = null,
                        grupoRecorrenciaId = null
                    )
                )
            }

            RecurrenceType.FIXA_MENSAL -> {
                val groupId = UUID.randomUUID().toString()
                val occurrences = (0 until 12).map { offset ->
                    val (mes, ano) = addMonths(expense.mesReferencia, expense.anoReferencia, offset)
                    expense.copy(
                        id = 0,
                        mesReferencia = mes,
                        anoReferencia = ano,
                        pago = if (offset == 0) expense.pago else false,
                        dataPagamento = if (offset == 0) expense.dataPagamento else null,
                        parcelaAtual = null,
                        totalParcelas = null,
                        grupoRecorrenciaId = groupId
                    )
                }
                expenseRepository.insertAll(occurrences)
            }

            RecurrenceType.PARCELADA -> {
                val total = (expense.totalParcelas ?: 1).coerceAtLeast(1)
                val startParcela = (expense.parcelaAtual ?: 1).coerceIn(1, total)
                val groupId = UUID.randomUUID().toString()
                val remainingCount = total - startParcela + 1
                val occurrences = (0 until remainingCount).map { offset ->
                    val (mes, ano) = addMonths(expense.mesReferencia, expense.anoReferencia, offset)
                    expense.copy(
                        id = 0,
                        mesReferencia = mes,
                        anoReferencia = ano,
                        pago = if (offset == 0) expense.pago else false,
                        dataPagamento = if (offset == 0) expense.dataPagamento else null,
                        parcelaAtual = startParcela + offset,
                        totalParcelas = total,
                        grupoRecorrenciaId = groupId
                    )
                }
                expenseRepository.insertAll(occurrences)
            }
        }
    }
}
