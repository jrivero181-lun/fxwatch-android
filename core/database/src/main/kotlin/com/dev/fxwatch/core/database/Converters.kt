package com.dev.fxwatch.core.database

import androidx.room.TypeConverter
import java.math.BigDecimal
import java.time.LocalDate

/** Both stored as text: ISO-8601 dates sort correctly, and decimals keep their exact scale. */
internal class Converters {
    @TypeConverter
    fun localDateToText(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun textToLocalDate(text: String?): LocalDate? = text?.let(LocalDate::parse)

    @TypeConverter
    fun bigDecimalToText(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun textToBigDecimal(text: String?): BigDecimal? = text?.let(::BigDecimal)
}
