package com.minhasdespesas.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.minhasdespesas.app.data.local.entity.CardPurchaseEntity
import com.minhasdespesas.app.data.local.entity.CategoryEntity
import com.minhasdespesas.app.data.local.entity.CreditCardEntity
import com.minhasdespesas.app.data.local.entity.CreditCardWithPurchasesRelation
import com.minhasdespesas.app.data.local.entity.ExpenseEntity
import com.minhasdespesas.app.data.local.entity.ExpenseWithCategoryRelation
import com.minhasdespesas.app.data.local.entity.IncomeEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes WHERE mesReferencia = :mes AND anoReferencia = :ano ORDER BY id DESC")
    fun observeByMonth(mes: Int, ano: Int): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE mesReferencia = :mes AND anoReferencia = :ano")
    suspend fun getByMonth(mes: Int, ano: Int): List<IncomeEntity>

    @Query("SELECT * FROM incomes")
    suspend fun getAll(): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(income: IncomeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(incomes: List<IncomeEntity>)

    @Update
    suspend fun update(income: IncomeEntity)

    @Delete
    suspend fun delete(income: IncomeEntity)

    @Query("DELETE FROM incomes")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Transaction
    @Query(
        "SELECT * FROM expenses WHERE mesReferencia = :mes AND anoReferencia = :ano " +
            "ORDER BY diaVencimento ASC, id ASC"
    )
    fun observeByMonthWithCategory(mes: Int, ano: Int): Flow<List<ExpenseWithCategoryRelation>>

    @Transaction
    @Query(
        "SELECT * FROM expenses WHERE mesReferencia = :mes AND anoReferencia = :ano " +
            "ORDER BY diaVencimento ASC, id ASC"
    )
    suspend fun getByMonthWithCategory(mes: Int, ano: Int): List<ExpenseWithCategoryRelation>

    @Query("SELECT * FROM expenses WHERE mesReferencia = :mes AND anoReferencia = :ano")
    suspend fun getByMonth(mes: Int, ano: Int): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE pago = 0 AND mesReferencia = :mes AND anoReferencia = :ano")
    suspend fun getUnpaidByMonth(mes: Int, ano: Int): List<ExpenseEntity>

    @Query(
        "SELECT * FROM expenses WHERE creditCardId = :cardId " +
            "AND mesReferencia = :mes AND anoReferencia = :ano LIMIT 1"
    )
    suspend fun findByCardAndMonth(cardId: Long, mes: Int, ano: Int): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE creditCardId = :cardId")
    suspend fun getByCard(cardId: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getAll(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("UPDATE expenses SET pago = :pago, dataPagamento = :dataPagamento WHERE id = :id")
    suspend fun updatePaidStatus(id: Long, pago: Boolean, dataPagamento: LocalDate?)

    @Query("UPDATE expenses SET comprovanteUri = :uri WHERE id = :id")
    suspend fun updateReceiptUri(id: Long, uri: String?)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE grupoRecorrenciaId = :groupId")
    suspend fun deleteByRecurrenceGroup(groupId: String)

    @Query("SELECT COUNT(*) FROM expenses WHERE costCenterId = :costCenterId")
    suspend fun countByCostCenter(costCenterId: Long): Int

    @Query("UPDATE expenses SET costCenterId = NULL WHERE costCenterId = :costCenterId")
    suspend fun clearCostCenter(costCenterId: Long)

    @Query("DELETE FROM expenses WHERE costCenterId = :costCenterId")
    suspend fun deleteByCostCenter(costCenterId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface CreditCardDao {
    @Query("SELECT * FROM credit_cards ORDER BY nome ASC")
    fun observeAll(): Flow<List<CreditCardEntity>>

    @Transaction
    @Query("SELECT * FROM credit_cards ORDER BY nome ASC")
    fun observeAllWithPurchases(): Flow<List<CreditCardWithPurchasesRelation>>

    @Query("SELECT * FROM credit_cards ORDER BY nome ASC")
    suspend fun getAll(): List<CreditCardEntity>

    @Query("SELECT * FROM credit_cards WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CreditCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CreditCardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CreditCardEntity>)

    @Update
    suspend fun update(card: CreditCardEntity)

    @Delete
    suspend fun delete(card: CreditCardEntity)

    @Query("DELETE FROM credit_cards")
    suspend fun deleteAll()
}

@Dao
interface CardPurchaseDao {
    @Query("SELECT * FROM card_purchases WHERE cardId = :cardId ORDER BY dataCompra DESC, id DESC")
    fun observeByCard(cardId: Long): Flow<List<CardPurchaseEntity>>

    @Query("SELECT * FROM card_purchases ORDER BY dataCompra DESC, id DESC")
    fun observeAll(): Flow<List<CardPurchaseEntity>>

    @Query("SELECT * FROM card_purchases WHERE cardId = :cardId")
    suspend fun getByCard(cardId: Long): List<CardPurchaseEntity>

    @Query("SELECT * FROM card_purchases")
    suspend fun getAll(): List<CardPurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(purchase: CardPurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(purchases: List<CardPurchaseEntity>)

    @Delete
    suspend fun delete(purchase: CardPurchaseEntity)

    @Query("DELETE FROM card_purchases")
    suspend fun deleteAll()
}
