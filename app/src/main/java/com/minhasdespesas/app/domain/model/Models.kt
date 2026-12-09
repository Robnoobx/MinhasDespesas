package com.minhasdespesas.app.domain.model

import java.math.BigDecimal
import java.time.LocalDate

data class Category(
    val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val iconName: String
)

data class Income(
    val id: Long = 0,
    val descricao: String,
    val valor: BigDecimal,
    val mesReferencia: Int,
    val anoReferencia: Int,
    val recorrente: Boolean = false
)

data class Expense(
    val id: Long = 0,
    val descricao: String,
    val valor: BigDecimal,
    val diaVencimento: Int,
    val formaPagamento: PaymentMethod,
    val pago: Boolean = false,
    val dataPagamento: LocalDate? = null,
    val comprovanteUri: String? = null,
    val costCenterId: Long? = null,
    val mesReferencia: Int,
    val anoReferencia: Int,
    val tipoRecorrencia: RecurrenceType = RecurrenceType.UNICA,
    val parcelaAtual: Int? = null,
    val totalParcelas: Int? = null,
    val grupoRecorrenciaId: String? = null,
    val creditCardId: Long? = null
)

data class ExpenseWithCategory(
    val expense: Expense,
    val category: Category?
)

data class CreditCard(
    val id: Long = 0,
    val nome: String
)

data class CardPurchase(
    val id: Long = 0,
    val cardId: Long,
    val localCompra: String,
    val valorTotal: BigDecimal,
    val quantidadeParcelas: Int,
    val dataCompra: LocalDate,
    val mesInicioFatura: Int,
    val anoInicioFatura: Int,
    val costCenterId: Long? = null
)

data class CardInstallmentDetail(
    val purchase: CardPurchase,
    val parcelaAtual: Int,
    val valorParcela: BigDecimal,
    val categoryName: String
)

data class CardLimitOverview(
    val card: CreditCard,
    val usedLimit: BigDecimal,
    val availableLimit: BigDecimal,
    val currentInvoiceTotal: BigDecimal,
    val isCurrentInvoicePaid: Boolean
)

data class SimulatedInstallmentRow(
    val mes: Int,
    val ano: Int,
    val valorParcelaSimulada: BigDecimal,
    val faturaExistente: BigDecimal,
    val faturaProjetada: BigDecimal
)

data class MonthlyComparison(
    val mes: Int,
    val ano: Int,
    val label: String,
    val receitas: BigDecimal,
    val despesas: BigDecimal
)

data class CategorySpending(
    val category: Category,
    val total: BigDecimal,
    val percentage: Float
)
