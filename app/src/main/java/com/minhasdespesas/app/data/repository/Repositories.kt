package com.minhasdespesas.app.data.repository

import com.minhasdespesas.app.data.local.dao.CardPurchaseDao
import com.minhasdespesas.app.data.local.dao.CategoryDao
import com.minhasdespesas.app.data.local.dao.CreditCardDao
import com.minhasdespesas.app.data.local.dao.ExpenseDao
import com.minhasdespesas.app.data.local.dao.IncomeDao
import com.minhasdespesas.app.data.local.entity.CardPurchaseEntity
import com.minhasdespesas.app.data.local.entity.CategoryEntity
import com.minhasdespesas.app.data.local.entity.CreditCardEntity
import com.minhasdespesas.app.data.local.entity.ExpenseEntity
import com.minhasdespesas.app.data.local.entity.ExpenseWithCategoryRelation
import com.minhasdespesas.app.data.local.entity.IncomeEntity
import com.minhasdespesas.app.domain.model.CardPurchase
import com.minhasdespesas.app.domain.model.Category
import com.minhasdespesas.app.domain.model.CreditCard
import com.minhasdespesas.app.domain.model.Expense
import com.minhasdespesas.app.domain.model.ExpenseWithCategory
import com.minhasdespesas.app.domain.model.Income
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

// Mappers
fun CategoryEntity.toDomain() = Category(id, name, colorHex, iconName)
fun Category.toEntity() = CategoryEntity(id, name, colorHex, iconName)

fun IncomeEntity.toDomain() = Income(id, descricao, valor, mesReferencia, anoReferencia, recorrente)
fun Income.toEntity() = IncomeEntity(id, descricao, valor, mesReferencia, anoReferencia, recorrente)

fun ExpenseEntity.toDomain() = Expense(
    id = id,
    descricao = descricao,
    valor = valor,
    diaVencimento = diaVencimento,
    formaPagamento = formaPagamento,
    pago = pago,
    dataPagamento = dataPagamento,
    comprovanteUri = comprovanteUri,
    costCenterId = costCenterId,
    mesReferencia = mesReferencia,
    anoReferencia = anoReferencia,
    tipoRecorrencia = tipoRecorrencia,
    parcelaAtual = parcelaAtual,
    totalParcelas = totalParcelas,
    grupoRecorrenciaId = grupoRecorrenciaId,
    creditCardId = creditCardId
)

fun Expense.toEntity() = ExpenseEntity(
    id = id,
    descricao = descricao,
    valor = valor,
    diaVencimento = diaVencimento,
    formaPagamento = formaPagamento,
    pago = pago,
    dataPagamento = dataPagamento,
    comprovanteUri = comprovanteUri,
    costCenterId = costCenterId,
    mesReferencia = mesReferencia,
    anoReferencia = anoReferencia,
    tipoRecorrencia = tipoRecorrencia,
    parcelaAtual = parcelaAtual,
    totalParcelas = totalParcelas,
    grupoRecorrenciaId = grupoRecorrenciaId,
    creditCardId = creditCardId
)

fun ExpenseWithCategoryRelation.toDomain() = ExpenseWithCategory(
    expense = expense.toDomain(),
    category = category?.toDomain()
)

fun CreditCardEntity.toDomain() = CreditCard(
    id = id,
    nome = nome
)

fun CreditCard.toEntity() = CreditCardEntity(
    id = id,
    nome = nome
)

fun CardPurchaseEntity.toDomain() = CardPurchase(
    id = id,
    cardId = cardId,
    localCompra = localCompra,
    valorTotal = valorTotal,
    quantidadeParcelas = quantidadeParcelas,
    dataCompra = dataCompra,
    mesInicioFatura = mesInicioFatura,
    anoInicioFatura = anoInicioFatura,
    costCenterId = costCenterId
)

fun CardPurchase.toEntity() = CardPurchaseEntity(
    id = id,
    cardId = cardId,
    localCompra = localCompra,
    valorTotal = valorTotal,
    quantidadeParcelas = quantidadeParcelas,
    dataCompra = dataCompra,
    mesInicioFatura = mesInicioFatura,
    anoInicioFatura = anoInicioFatura,
    costCenterId = costCenterId
)

class CategoryRepository(private val dao: CategoryDao) {
    fun observeAll(): Flow<List<Category>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    suspend fun getAll(): List<Category> = dao.getAll().map { it.toDomain() }
    suspend fun findByName(name: String): Category? = dao.findByName(name)?.toDomain()
    suspend fun insert(category: Category): Long = dao.insert(category.toEntity())
    suspend fun insertAll(categories: List<Category>) = dao.insertAll(categories.map { it.toEntity() })
    suspend fun update(category: Category) = dao.update(category.toEntity())
    suspend fun delete(category: Category) = dao.delete(category.toEntity())
    suspend fun deleteById(id: Long) = dao.deleteById(id)
}

class IncomeRepository(private val dao: IncomeDao) {
    fun observeByMonth(mes: Int, ano: Int): Flow<List<Income>> =
        dao.observeByMonth(mes, ano).map { list -> list.map { it.toDomain() } }

    suspend fun getByMonth(mes: Int, ano: Int): List<Income> =
        dao.getByMonth(mes, ano).map { it.toDomain() }

    suspend fun getAll(): List<Income> = dao.getAll().map { it.toDomain() }
    suspend fun insert(income: Income): Long = dao.insert(income.toEntity())
    suspend fun insertAll(incomes: List<Income>) = dao.insertAll(incomes.map { it.toEntity() })
    suspend fun update(income: Income) = dao.update(income.toEntity())
    suspend fun delete(income: Income) = dao.delete(income.toEntity())
    suspend fun deleteAll() = dao.deleteAll()
}

class ExpenseRepository(private val dao: ExpenseDao) {
    fun observeByMonthWithCategory(mes: Int, ano: Int): Flow<List<ExpenseWithCategory>> =
        dao.observeByMonthWithCategory(mes, ano).map { list -> list.map { it.toDomain() } }

    suspend fun getByMonthWithCategory(mes: Int, ano: Int): List<ExpenseWithCategory> =
        dao.getByMonthWithCategory(mes, ano).map { it.toDomain() }

    suspend fun getByMonth(mes: Int, ano: Int): List<Expense> =
        dao.getByMonth(mes, ano).map { it.toDomain() }

    suspend fun getUnpaidByMonth(mes: Int, ano: Int): List<Expense> =
        dao.getUnpaidByMonth(mes, ano).map { it.toDomain() }

    suspend fun findByCardAndMonth(cardId: Long, mes: Int, ano: Int): Expense? =
        dao.findByCardAndMonth(cardId, mes, ano)?.toDomain()

    suspend fun getByCard(cardId: Long): List<Expense> =
        dao.getByCard(cardId).map { it.toDomain() }

    suspend fun getAll(): List<Expense> = dao.getAll().map { it.toDomain() }
    suspend fun insert(expense: Expense): Long = dao.insert(expense.toEntity())
    suspend fun insertAll(expenses: List<Expense>) = dao.insertAll(expenses.map { it.toEntity() })
    suspend fun update(expense: Expense) = dao.update(expense.toEntity())

    suspend fun setPaidStatus(id: Long, pago: Boolean) {
        val dataPagamento = if (pago) LocalDate.now() else null
        dao.updatePaidStatus(id, pago, dataPagamento)
    }

    suspend fun updateReceiptUri(id: Long, uri: String?) = dao.updateReceiptUri(id, uri)
    suspend fun delete(expense: Expense) = dao.delete(expense.toEntity())
    suspend fun deleteByRecurrenceGroup(groupId: String) = dao.deleteByRecurrenceGroup(groupId)
    suspend fun countByCostCenter(costCenterId: Long): Int = dao.countByCostCenter(costCenterId)
    suspend fun clearCostCenter(costCenterId: Long) = dao.clearCostCenter(costCenterId)
    suspend fun deleteByCostCenter(costCenterId: Long) = dao.deleteByCostCenter(costCenterId)
    suspend fun deleteAll() = dao.deleteAll()
}

class CreditCardRepository(private val dao: CreditCardDao) {
    fun observeAll(): Flow<List<CreditCard>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<CreditCard> = dao.getAll().map { it.toDomain() }
    suspend fun getById(id: Long): CreditCard? = dao.getById(id)?.toDomain()
    suspend fun insert(card: CreditCard): Long = dao.insert(card.toEntity())
    suspend fun insertAll(cards: List<CreditCard>) = dao.insertAll(cards.map { it.toEntity() })
    suspend fun update(card: CreditCard) = dao.update(card.toEntity())
    suspend fun delete(card: CreditCard) = dao.delete(card.toEntity())
    suspend fun deleteAll() = dao.deleteAll()
}

class CardPurchaseRepository(private val dao: CardPurchaseDao) {
    fun observeByCard(cardId: Long): Flow<List<CardPurchase>> =
        dao.observeByCard(cardId).map { list -> list.map { it.toDomain() } }

    fun observeAll(): Flow<List<CardPurchase>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getByCard(cardId: Long): List<CardPurchase> =
        dao.getByCard(cardId).map { it.toDomain() }

    suspend fun getAll(): List<CardPurchase> = dao.getAll().map { it.toDomain() }
    suspend fun insert(purchase: CardPurchase): Long = dao.insert(purchase.toEntity())
    suspend fun insertAll(purchases: List<CardPurchase>) = dao.insertAll(purchases.map { it.toEntity() })
    suspend fun delete(purchase: CardPurchase) = dao.delete(purchase.toEntity())
    suspend fun deleteAll() = dao.deleteAll()
}
