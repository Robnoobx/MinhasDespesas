package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.data.repository.CardPurchaseRepository
import com.minhasdespesas.app.data.repository.ExpenseRepository
import com.minhasdespesas.app.domain.model.CardPurchase
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import com.minhasdespesas.app.util.addMonths
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

class AddCreditCardExpenseUseCase(
    private val expenseRepository: ExpenseRepository,
    private val cardPurchaseRepository: CardPurchaseRepository,
    private val cardProjectionUseCase: CardProjectionUseCase
) {
    suspend operator fun invoke(
        card: CreditCard,
        localCompra: String,
        valorTotal: BigDecimal,
        quantidadeParcelas: Int,
        diaVencimento: Int,
        costCenterId: Long?,
        startMes: Int,
        startAno: Int,
        purchaseDate: LocalDate = LocalDate.now()
    ) {
        val parcelas = quantidadeParcelas.coerceIn(1, 48)
        val clampedDueDay = diaVencimento.coerceIn(1, 31)

        cardPurchaseRepository.insert(
            CardPurchase(
                cardId = card.id,
                localCompra = localCompra.trim(),
                valorTotal = valorTotal,
                quantidadeParcelas = parcelas,
                dataCompra = purchaseDate,
                mesInicioFatura = startMes,
                anoInicioFatura = startAno,
                costCenterId = costCenterId
            )
        )

        val groupId = UUID.randomUUID().toString()
        val expenses = (0 until parcelas).map { index ->
            val (mes, ano) = addMonths(startMes, startAno, index)
            val valorParcela = cardProjectionUseCase.calculateInstallmentValue(
                total = valorTotal,
                quantidadeParcelas = parcelas,
                parcelaIndexZeroBased = index
            )
            val desc = if (parcelas > 1) {
                "${localCompra.trim()} (${index + 1}/$parcelas)"
            } else {
                localCompra.trim()
            }
            Expense(
                descricao = desc,
                valor = valorParcela,
                diaVencimento = clampedDueDay,
                formaPagamento = PaymentMethod.CARTAO_CREDITO,
                pago = false,
                dataPagamento = null,
                comprovanteUri = null,
                costCenterId = costCenterId,
                mesReferencia = mes,
                anoReferencia = ano,
                tipoRecorrencia = if (parcelas > 1) RecurrenceType.PARCELADA else RecurrenceType.UNICA,
                parcelaAtual = if (parcelas > 1) index + 1 else null,
                totalParcelas = if (parcelas > 1) parcelas else null,
                grupoRecorrenciaId = if (parcelas > 1) groupId else null,
                creditCardId = card.id
            )
        }
        expenseRepository.insertAll(expenses)
    }
}
