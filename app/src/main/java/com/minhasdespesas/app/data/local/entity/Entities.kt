package com.minhasdespesas.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import java.math.BigDecimal
import java.time.LocalDate

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val iconName: String
)

@Entity(
    tableName = "incomes",
    indices = [Index("mesReferencia", "anoReferencia")]
)
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val descricao: String,
    val valor: BigDecimal,
    val mesReferencia: Int,
    val anoReferencia: Int,
    val recorrente: Boolean = false
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["costCenterId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("costCenterId"),
        Index("mesReferencia", "anoReferencia"),
        Index("grupoRecorrenciaId"),
        Index("creditCardId")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "credit_cards")
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String
)

@Entity(
    tableName = "card_purchases",
    foreignKeys = [
        ForeignKey(
            entity = CreditCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["costCenterId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("cardId"),
        Index("costCenterId")
    ]
)
data class CardPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val localCompra: String,
    val valorTotal: BigDecimal,
    val quantidadeParcelas: Int,
    val dataCompra: LocalDate,
    val mesInicioFatura: Int,
    val anoInicioFatura: Int,
    val costCenterId: Long? = null
)

data class ExpenseWithCategoryRelation(
    @Embedded val expense: ExpenseEntity,
    @Relation(
        parentColumn = "costCenterId",
        entityColumn = "id"
    )
    val category: CategoryEntity?
)

data class CategoryWithExpensesRelation(
    @Embedded val category: CategoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "costCenterId"
    )
    val expenses: List<ExpenseEntity>
)

data class CreditCardWithPurchasesRelation(
    @Embedded val card: CreditCardEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cardId"
    )
    val purchases: List<CardPurchaseEntity>
)
