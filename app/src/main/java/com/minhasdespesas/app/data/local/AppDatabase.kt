package com.minhasdespesas.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.minhasdespesas.app.data.local.dao.CardPurchaseDao
import com.minhasdespesas.app.data.local.dao.CategoryDao
import com.minhasdespesas.app.data.local.dao.CreditCardDao
import com.minhasdespesas.app.data.local.dao.ExpenseDao
import com.minhasdespesas.app.data.local.dao.IncomeDao
import com.minhasdespesas.app.data.local.entity.CardPurchaseEntity
import com.minhasdespesas.app.data.local.entity.CategoryEntity
import com.minhasdespesas.app.data.local.entity.CreditCardEntity
import com.minhasdespesas.app.data.local.entity.ExpenseEntity
import com.minhasdespesas.app.data.local.entity.IncomeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        IncomeEntity::class,
        ExpenseEntity::class,
        CreditCardEntity::class,
        CardPurchaseEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun incomeDao(): IncomeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun cardPurchaseDao(): CardPurchaseDao

    companion object {
        const val DATABASE_NAME = "minhas_despesas.db"

        fun create(context: Context): AppDatabase {
            lateinit var instance: AppDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            instance.categoryDao().insertAll(defaultCategories())
                            instance.creditCardDao().insertAll(defaultCreditCards())
                        }
                    }
                })
                .build()
            return instance
        }

        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(name = "Casa", colorHex = 0xFF1E88E5, iconName = "home"),
            CategoryEntity(name = "Sítio", colorHex = 0xFF43A047, iconName = "nature"),
            CategoryEntity(name = "Veículo", colorHex = 0xFFFB8C00, iconName = "directions_car"),
            CategoryEntity(name = "Saúde/Esporte", colorHex = 0xFFE53935, iconName = "favorite"),
            CategoryEntity(name = "Empréstimos", colorHex = 0xFF8E24AA, iconName = "account_balance"),
            CategoryEntity(name = "Alimentação", colorHex = 0xFFFDD835, iconName = "restaurant")
        )

        fun defaultCreditCards(): List<CreditCardEntity> = listOf(
            CreditCardEntity(nome = "Nubank"),
            CreditCardEntity(nome = "Mastercard"),
            CreditCardEntity(nome = "Visa"),
            CreditCardEntity(nome = "Hipercard"),
            CreditCardEntity(nome = "Itaú"),
            CreditCardEntity(nome = "Bradesco"),
            CreditCardEntity(nome = "Santander"),
            CreditCardEntity(nome = "Inter"),
            CreditCardEntity(nome = "C6 Bank"),
            CreditCardEntity(nome = "Caixa"),
            CreditCardEntity(nome = "Banco do Brasil")
        )
    }
}
