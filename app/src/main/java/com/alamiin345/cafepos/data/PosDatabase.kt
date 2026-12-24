package com.alamiin345.cafepos.data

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
import kotlinx.serialization.json.Json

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
}

@Database(entities = [CurrentOrder::class], version = 1)
@TypeConverters(Converters::class)
abstract class PosDatabase : RoomDatabase() {
    abstract fun currentOrder(): CurrentOrderDao
}
