package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.domain.model.CardInstallmentDetail
import com.minhasdespesas.app.domain.model.CardPurchase
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.SimulatedInstallmentRow
import com.minhasdespesas.app.util.addMonths
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

class CardProjectionUseCase {

    fun calculateInstallmentValue(
        total: BigDecimal,
        quantidadeParcelas: Int,
        parcelaIndexZeroBased: Int
    ): BigDecimal {
        val count = quantidadeParcelas.coerceAtLeast(1)
        val base = total.divide(BigDecimal(count), 2, RoundingMode.DOWN)
        val remainder = total.subtract(base.multiply(BigDecimal(count)))
        return if (parcelaIndexZeroBased == 0) base.add(remainder) else base
    }

    fun getInstallmentsForMonth(
        purchases: List<CardPurchase>,
        categoriesById: Map<Long, Category>,
        mes: Int,
        ano: Int
    ): List<CardInstallmentDetail> {
        val targetYm = YearMonth.of(ano, mes)
        return purchases.mapNotNull { purchase ->
            val startYm = YearMonth.of(purchase.anoInicioFatura, purchase.mesInicioFatura)
            val diff = ((targetYm.year - startYm.year) * 12) + (targetYm.monthValue - startYm.monthValue)
            if (diff in 0 until purchase.quantidadeParcelas) {
                val valorParcela = calculateInstallmentValue(
                    total = purchase.valorTotal,
                    quantidadeParcelas = purchase.quantidadeParcelas,
                    parcelaIndexZeroBased = diff
                )
                CardInstallmentDetail(
                    purchase = purchase,
                    parcelaAtual = diff + 1,
                    valorParcela = valorParcela,
                    categoryName = purchase.costCenterId?.let { categoriesById[it]?.name } ?: "Sem centro de custo"
                )
            } else {
                null
            }
        }
    }

    fun getMonthlyInvoiceTotal(
        purchases: List<CardPurchase>,
        mes: Int,
        ano: Int
    ): BigDecimal {
        val targetYm = YearMonth.of(ano, mes)
        var total = BigDecimal.ZERO
        for (purchase in purchases) {
            val startYm = YearMonth.of(purchase.anoInicioFatura, purchase.mesInicioFatura)
            val diff = ((targetYm.year - startYm.year) * 12) + (targetYm.monthValue - startYm.monthValue)
            if (diff in 0 until purchase.quantidadeParcelas) {
                total = total.add(
                    calculateInstallmentValue(purchase.valorTotal, purchase.quantidadeParcelas, diff)
                )
            }
        }
        return total
    }

    fun getAnnualProjection(
        purchases: List<CardPurchase>,
        year: Int
    ): Map<Int, BigDecimal> {
        return (1..12).associateWith { month ->
            getMonthlyInvoiceTotal(purchases, month, year)
        }
    }

    fun simulatePurchase(
        existingPurchases: List<CardPurchase>,
        simulatedTotal: BigDecimal,
        quantidadeParcelas: Int,
        startMes: Int,
        startAno: Int
    ): List<SimulatedInstallmentRow> {
        val count = quantidadeParcelas.coerceAtLeast(1)
        return (0 until count).map { offset ->
            val (mes, ano) = addMonths(startMes, startAno, offset)
            val existente = getMonthlyInvoiceTotal(existingPurchases, mes, ano)
            val parcelaSimulada = calculateInstallmentValue(simulatedTotal, count, offset)
            SimulatedInstallmentRow(
                mes = mes,
                ano = ano,
                valorParcelaSimulada = parcelaSimulada,
                faturaExistente = existente,
                faturaProjetada = existente.add(parcelaSimulada)
            )
        }
    }

    fun calculateUsedLimit(
        card: CreditCard,
        purchases: List<CardPurchase>,
        paidInvoiceMonths: Set<Pair<Int, Int>>,
        currentYm: YearMonth = YearMonth.now()
    ): BigDecimal {
        var used = BigDecimal.ZERO
        for (purchase in purchases) {
            val startYm = YearMonth.of(purchase.anoInicioFatura, purchase.mesInicioFatura)
            for (i in 0 until purchase.quantidadeParcelas) {
                val ym = startYm.plusMonths(i.toLong())
                val key = ym.monthValue to ym.year
                if (!ym.isBefore(currentYm) && key !in paidInvoiceMonths) {
                    used = used.add(
                        calculateInstallmentValue(purchase.valorTotal, purchase.quantidadeParcelas, i)
                    )
                }
            }
        }
        return used
    }
}
