package com.alamiin345.cafepos.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.PricedOrder
import kotlinx.serialization.json.Json
import java.time.Instant

@Entity(tableName = "current_order")
data class CurrentOrder(
    val lines: List<OrderLine>,
    val coupon: String,
    @PrimaryKey val id: Int = 1,
)

@Dao
interface CurrentOrderDao {
    @Query("SELECT * FROM current_order WHERE id = 1")
    suspend fun load(): CurrentOrder?

    @Upsert
    suspend fun save(order: CurrentOrder)
}

class Converters {
    @TypeConverter
    fun linesToJson(lines: List<OrderLine>): String = Json.encodeToString(lines)

    @TypeConverter
    fun linesFromJson(json: String): List<OrderLine> = Json.decodeFromString(json)

    @TypeConverter
    fun orderToJson(order: PricedOrder): String = Json.encodeToString(order)

    @TypeConverter
    fun orderFromJson(json: String): PricedOrder = Json.decodeFromString(json)

    @TypeConverter
    fun paymentsToJson(payments: List<Payment>): String = Json.encodeToString(payments)

    @TypeConverter
    fun paymentsFromJson(json: String): List<Payment> = Json.decodeFromString(json)

    @TypeConverter
    fun cardsToJson(cards: List<CardCharge>): String = Json.encodeToString(cards)

    @TypeConverter
    fun cardsFromJson(json: String): List<CardCharge> = Json.decodeFromString(json)

    @TypeConverter
    fun instantToMillis(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun instantFromMillis(millis: Long): Instant = Instant.ofEpochMilli(millis)
}

@Database(
    entities = [CurrentOrder::class, Sale::class, Checkout::class],
    version = 4,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
@TypeConverters(Converters::class)
abstract class PosDatabase : RoomDatabase() {
    abstract fun currentOrder(): CurrentOrderDao
    abstract fun sales(): SaleDao
}
