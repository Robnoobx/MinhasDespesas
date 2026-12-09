package com.minhasdespesas.app.domain.usecase

import com.minhasdespesas.app.domain.model.CardPurchase
import com.minhasdespesas.app.domain.model.CreditCard
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class CardProjectionUseCaseTest {

    private val useCase = CardProjectionUseCase()

    @Test
    fun `installments sum matches total even with rounding remainder`() {
        val total = BigDecimal("100.00")
        val parcelas = 3
        val sum = (0 until parcelas)
            .map { useCase.calculateInstallmentValue(total, parcelas, it) }
            .fold(BigDecimal.ZERO) { acc, v -> acc.add(v) }

        assertEquals(BigDecimal("100.00"), sum)
        assertEquals(BigDecimal("33.34"), useCase.calculateInstallmentValue(total, parcelas, 0))
        assertEquals(BigDecimal("33.33"), useCase.calculateInstallmentValue(total, parcelas, 1))
    }

    @Test
    fun `annual projection distributes installments across year boundary`() {
        val purchase = CardPurchase(
            id = 1,
            cardId = 1,
            localCompra = "Loja Teste",
            valorTotal = BigDecimal("300.00"),
            quantidadeParcelas = 3,
            dataCompra = LocalDate.of(2026, 11, 10),
            mesInicioFatura = 11,
            anoInicioFatura = 2026,
            costCenterId = 1
        )

        val proj2026 = useCase.getAnnualProjection(listOf(purchase), 2026)
        val proj2027 = useCase.getAnnualProjection(listOf(purchase), 2027)

        assertEquals(BigDecimal("100.00"), proj2026[11])
        assertEquals(BigDecimal("100.00"), proj2026[12])
        assertEquals(BigDecimal("100.00"), proj2027[1])
        assertEquals(0, BigDecimal.ZERO.compareTo(proj2027[2]))
    }

    @Test
    fun `used limit ignores paid invoice months`() {
        val card = CreditCard(
            id = 1,
            nome = "Nubank"
        )
        val purchase = CardPurchase(
            id = 1,
            cardId = 1,
            localCompra = "Notebook",
            valorTotal = BigDecimal("1200.00"),
            quantidadeParcelas = 4,
            dataCompra = LocalDate.of(2026, 10, 1),
            mesInicioFatura = 10,
            anoInicioFatura = 2026,
            costCenterId = 1
        )

        val used = useCase.calculateUsedLimit(
            card = card,
            purchases = listOf(purchase),
            paidInvoiceMonths = setOf(10 to 2026),
            currentYm = YearMonth.of(2026, 10)
        )

        assertEquals(BigDecimal("900.00"), used)
    }
}
