package com.minhasdespesas.app.util

import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.ExpenseDueStatus
import com.minhasdespesas.app.domain.model.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class FormattersTest {

    @Test
    fun `parseBigDecimalInput handles brazilian and dot formats`() {
        assertEquals(BigDecimal("1234.56"), parseBigDecimalInput("R$ 1.234,56"))
        assertEquals(BigDecimal("99.90"), parseBigDecimalInput("99,90"))
        assertEquals(BigDecimal("50.25"), parseBigDecimalInput("50.25"))
    }

    @Test
    fun `resolveDueDate clamps day 31 in february`() {
        assertEquals(LocalDate.of(2026, 2, 28), resolveDueDate(2, 2026, 31))
        assertEquals(LocalDate.of(2024, 2, 29), resolveDueDate(2, 2024, 31))
    }

    @Test
    fun `computeExpenseDueStatus classifies paid overdue due soon and upcoming`() {
        val today = LocalDate.of(2026, 12, 10)
        val base = Expense(
            descricao = "Conta",
            valor = BigDecimal("100.00"),
            diaVencimento = 10,
            formaPagamento = PaymentMethod.PIX,
            costCenterId = 1,
            mesReferencia = 12,
            anoReferencia = 2026
        )

        assertEquals(ExpenseDueStatus.PAID, computeExpenseDueStatus(base.copy(pago = true), today))
        assertEquals(ExpenseDueStatus.OVERDUE, computeExpenseDueStatus(base.copy(diaVencimento = 9), today))
        assertEquals(ExpenseDueStatus.DUE_SOON, computeExpenseDueStatus(base.copy(diaVencimento = 12), today))
        assertEquals(ExpenseDueStatus.UPCOMING, computeExpenseDueStatus(base.copy(diaVencimento = 20), today))
    }
}
