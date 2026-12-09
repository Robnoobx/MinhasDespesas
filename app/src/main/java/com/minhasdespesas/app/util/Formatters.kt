package com.minhasdespesas.app.util

import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.ExpenseDueStatus
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val ptBrLocale = Locale("pt", "BR")
private val currencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(ptBrLocale)
private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBrLocale)

private val monthNames = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private val shortMonthNames = listOf(
    "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
    "Jul", "Ago", "Set", "Out", "Nov", "Dez"
)

fun formatCurrency(amount: BigDecimal): String = currencyFormatter.format(amount)

fun formatDateBr(date: LocalDate): String = date.format(dateFormatter)

fun monthNamePtBr(month: Int): String = monthNames.getOrElse(month - 1) { "" }

fun shortMonthNamePtBr(month: Int): String = shortMonthNames.getOrElse(month - 1) { "" }

fun addMonths(mes: Int, ano: Int, offset: Int): Pair<Int, Int> {
    val ym = YearMonth.of(ano, mes).plusMonths(offset.toLong())
    return ym.monthValue to ym.year
}

fun resolveDueDate(mes: Int, ano: Int, diaVencimento: Int): LocalDate {
    val ym = YearMonth.of(ano, mes)
    val clampedDay = diaVencimento.coerceIn(1, ym.lengthOfMonth())
    return LocalDate.of(ano, mes, clampedDay)
}

fun computeExpenseDueStatus(
    expense: Expense,
    today: LocalDate = LocalDate.now()
): ExpenseDueStatus {
    if (expense.pago) return ExpenseDueStatus.PAID
    val dueDate = resolveDueDate(expense.mesReferencia, expense.anoReferencia, expense.diaVencimento)
    val daysUntilDue = ChronoUnit.DAYS.between(today, dueDate)
    return when {
        daysUntilDue < 0 -> ExpenseDueStatus.OVERDUE
        daysUntilDue <= 3 -> ExpenseDueStatus.DUE_SOON
        else -> ExpenseDueStatus.UPCOMING
    }
}

fun parseBigDecimalInput(raw: String): BigDecimal? {
    val cleaned = raw.trim()
        .replace("R$", "")
        .replace(" ", "")
    if (cleaned.isEmpty()) return null
    val normalized = if (cleaned.contains(",")) {
        cleaned.replace(".", "").replace(",", ".")
    } else {
        cleaned
    }
    return normalized.toBigDecimalOrNull()
}
