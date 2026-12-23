package com.rentbox.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "storages")
data class Storage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String,
    val tenantName: String,
    val tenantPhone: String,
    val monthlyAmount: Double,
    val payDay: Int
)

@Entity(
    tableName = "payments",
    uniqueIndices = [UniqueIndex(value = ["storageId", "year", "month"])]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val storageId: Long,
    val year: Int,
    val month: Int,
    val amount: Double,
    val date: Long
)

@Dao
interface Dao {
    @Query("SELECT * FROM storages ORDER BY name")
    fun storages(): Flow<List<Storage>>

    @Query("SELECT * FROM payments WHERE year = :y AND month = :m")
    fun monthPayments(y: Int, m: Int): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY date DESC LIMIT 20")
    fun recent(): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY date ASC")
    suspend fun allPayments(): List<Payment>

    @Query(
        "SELECT * FROM storages s WHERE s.payDay <= :day AND NOT EXISTS " +
        "(SELECT 1 FROM payments p WHERE p.storageId = s.id AND p.year = :y AND p.month = :m)"
    )
    suspend fun dueStorages(day: Int, y: Int, m: Int): List<Storage>

    @Insert
    suspend fun insertStorage(s: Storage): Long

    @Update
    suspend fun updateStorage(s: Storage)

    @Delete
    suspend fun deleteStorage(s: Storage)

    @Insert
    suspend fun insertPayment(p: Payment)

    @Query("DELETE FROM payments WHERE storageId = :sid AND year = :y AND month = :m")
    suspend fun deletePayment(sid: Long, y: Int, m: Int)
}

@Database(entities = [Storage::class, Payment::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): Dao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rentbox.db"
                ).build().also { instance = it }
            }
    }
}
