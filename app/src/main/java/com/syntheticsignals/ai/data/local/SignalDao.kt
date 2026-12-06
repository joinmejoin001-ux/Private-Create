package com.syntheticsignals.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalDao {

    @Query("SELECT * FROM signals ORDER BY timestampEpochMs DESC")
    fun observeAllSignals(): Flow<List<SignalEntity>>

    @Query("SELECT * FROM signals WHERE symbol = :symbol AND outcome = 'PENDING'")
    suspend fun getPendingSignalsForSymbol(symbol: String): List<SignalEntity>

    @Query("SELECT * FROM signals WHERE id = :id LIMIT 1")
    fun observeSignalById(id: Long): Flow<SignalEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: SignalEntity): Long

    @Query(
        "UPDATE signals SET outcome = :outcome, evaluatedAtEpochMs = :evaluatedAtEpochMs, evaluationNote = :note WHERE id = :id"
    )
    suspend fun updateOutcome(
        id: Long,
        outcome: String,
        evaluatedAtEpochMs: Long,
        note: String
    )

    @Query("DELETE FROM signals")
    suspend fun clearAll()
}
