package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.data.repository.CardPurchaseRepository
import com.minhasdespesas.app.data.repository.CategoryRepository
import com.minhasdespesas.app.data.repository.CreditCardRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import com.minhasdespesas.app.util.addMonths
import java.math.BigDecimal

class SyncCardInvoicesUseCase(
    private val creditCardRepository: CreditCardRepository,
    private val cardPurchaseRepository: CardPurchaseRepository,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val cardProjectionUseCase: CardProjectionUseCase
) {
    suspend fun syncCard(cardId: Long) {
        val card = creditCardRepository.getById(cardId) ?: return
        val purchases = cardPurchaseRepository.getByCard(cardId)
        val categories = categoryRepository.getAll()
        val cardCategory = categories.firstOrNull { it.name.equals("Cartões", ignoreCase = true) }
            ?: categories.firstOrNull()

        val monthsWithPurchases = mutableSetOf<Pair<Int, Int>>()
        for (purchase in purchases) {
            for (i in 0 until purchase.quantidadeParcelas) {
                monthsWithPurchases.add(
                    addMonths(purchase.mesInicioFatura, purchase.anoInicioFatura, i)
                )
            }
        }

        val existingInvoices = expenseRepository.getByCard(cardId)
        val existingByMonth = existingInvoices.associateBy { it.mesReferencia to it.anoReferencia }

        // Remove invoices for months that no longer have any purchases
        for (existing in existingInvoices) {
            val key = existing.mesReferencia to existing.anoReferencia
            if (key !in monthsWithPurchases) {
                expenseRepository.delete(existing)
            }
        }

        // Upsert consolidated invoice expense for each month
        for ((mes, ano) in monthsWithPurchases) {
            val invoiceTotal = cardProjectionUseCase.getMonthlyInvoiceTotal(purchases, mes, ano)
            val existing = existingByMonth[mes to ano]
            if (invoiceTotal.compareTo(BigDecimal.ZERO) <= 0) {
                if (existing != null) expenseRepository.delete(existing)
                continue
            }

            val descricao = "Fatura ${card.nome}"
            if (existing != null) {
                expenseRepository.update(
                    existing.copy(
                        descricao = descricao,
                        valor = invoiceTotal,
                        costCenterId = cardCategory?.id
                    )
                )
            } else {
                expenseRepository.insert(
                    Expense(
                        descricao = descricao,
                        valor = invoiceTotal,
                        diaVencimento = 5,
                        formaPagamento = PaymentMethod.CARTAO_CREDITO,
                        pago = false,
                        dataPagamento = null,
                        comprovanteUri = null,
                        costCenterId = cardCategory?.id,
                        mesReferencia = mes,
                        anoReferencia = ano,
                        tipoRecorrencia = RecurrenceType.UNICA,
                        creditCardId = card.id
                    )
                )
            }
        }
    }

    suspend fun syncAllCards() {
        creditCardRepository.getAll().forEach { syncCard(it.id) }
    }
}
