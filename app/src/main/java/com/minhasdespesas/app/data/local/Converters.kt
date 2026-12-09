package com.minhasdespesas.app.data.local

import androidx.room.TypeConverter
import com.minhasdespesas.app.domain.model.PaymentMethod
import com.minhasdespesas.app.domain.model.RecurrenceType
import java.math.BigDecimal
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let { BigDecimal(it) }

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromPaymentMethod(method: PaymentMethod): String = method.name

    @TypeConverter
    fun toPaymentMethod(name: String): PaymentMethod = when (name) {
        "CARTAO" -> PaymentMethod.CARTAO_CREDITO
        "OUTRO" -> PaymentMethod.DINHEIRO
        else -> runCatching { PaymentMethod.valueOf(name) }.getOrDefault(PaymentMethod.DINHEIRO)
    }

    @TypeConverter
    fun fromRecurrenceType(type: RecurrenceType): String = type.name

    @TypeConverter
    fun toRecurrenceType(name: String): RecurrenceType =
        runCatching { RecurrenceType.valueOf(name) }.getOrDefault(RecurrenceType.UNICA)
}
