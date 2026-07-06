package com.dd.deliveryscout.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Fase 7: historial local de pedidos evaluados. */
@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val pay: Double?,
    val miles: Double?,
    val minutes: Int?,
    val restaurant: String?,
    val multiStop: Boolean,
    val verdict: String,       // BUENO / MALO / DUDOSO
    val reasons: String,       // razones separadas por " · "
    val source: String,        // NOTIFICATION / OCR / MANUAL
    val rawText: String
)

@Dao
interface OrderDao {
    @Insert suspend fun insert(order: OrderEntity)

    @Query("SELECT * FROM orders ORDER BY timestamp DESC LIMIT 200")
    fun latest(): Flow<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders WHERE verdict = :verdict")
    fun countByVerdict(verdict: String): Flow<Int>

    @Query("SELECT AVG(pay / miles) FROM orders WHERE verdict = 'BUENO' AND miles > 0")
    fun avgGoodPerMile(): Flow<Double?>

    @Query("DELETE FROM orders") suspend fun clear()
}

@Database(entities = [OrderEntity::class], version = 1, exportSchema = false)
abstract class OrderDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile private var instance: OrderDatabase? = null
        fun get(context: Context): OrderDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrderDatabase::class.java,
                    "orders.db"
                ).build().also { instance = it }
            }
    }
}
