package com.minhasdespesas.app.domain.model

enum class PaymentMethod(val label: String) {
    PIX("PIX"),
    BOLETO("Boleto"),
    DEBITO("Débito"),
    DINHEIRO("Dinheiro"),
    CARTAO_CREDITO("Cartão de Crédito")
}

enum class RecurrenceType(val label: String) {
    UNICA("Única"),
    FIXA_MENSAL("Fixa Mensal"),
    PARCELADA("Parcelada")
}

enum class ExpenseDueStatus {
    PAID,
    OVERDUE,
    DUE_SOON,
    UPCOMING
}

enum class ExpenseFilterStatus(val label: String) {
    ALL("Todas"),
    UNPAID("Não Pagas"),
    PAID("Pagas")
}
