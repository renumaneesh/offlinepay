package com.offlinepay.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.offlinepay.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions WHERE pending = 1 AND deferred = 0 ORDER BY id DESC LIMIT 1")
    suspend fun latestPending(): TransactionEntity?

    @Query("""SELECT EXISTS(SELECT 1 FROM transactions WHERE payeeId = :payeeId
        AND amount = :amount AND (pending = 1 OR (userConfirmed = 1 AND COALESCE(confirmedAt, timestamp) >= :since)))""")
    suspend fun hasDuplicate(payeeId: String, amount: Double, since: Long): Boolean

    @Query("UPDATE transactions SET deferred = 1 WHERE id = :id AND pending = 1")
    suspend fun defer(id: Long)

    @Query("UPDATE transactions SET pending = 0, confirmedAt = :confirmedAt, userConfirmed = :paid WHERE id = :id AND pending = 1")
    suspend fun resolve(id: Long, paid: Boolean, confirmedAt: Long?): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentTransactions(limit: Int): List<TransactionEntity>

    @Query("SELECT AVG(amount) FROM transactions WHERE userConfirmed = 1")
    suspend fun getAverageAmount(): Double?

    @Query("SELECT COUNT(*) FROM transactions WHERE timestamp >= :sinceTimestamp AND userConfirmed = 1")
    suspend fun getTransactionCountSince(sinceTimestamp: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE payeeId = :payeeId AND userConfirmed = 1")
    suspend fun getTransactionCountForPayee(payeeId: String): Int

    @Query("UPDATE transactions SET refId = :refId WHERE id = :id")
    suspend fun updateRefId(id: Long, refId: String)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}
