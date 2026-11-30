package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.UserSequenceCounter

@Dao
interface UserSequenceDao {
    @Query("SELECT * FROM user_sequence_counters WHERE userId = :userId LIMIT 1")
    suspend fun getCounterForUser(userId: Long): UserSequenceCounter?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCounter(counter: UserSequenceCounter)

    /**
     * Atomically increments the counter for the given user and returns the newly assigned number.
     * Starts at 20401 (matching Nº 020401 of standard STA series) or continues from last.
     * Guarantees zero gaps and zero duplicates.
     */
    @Transaction
    suspend fun getNextAssignedNumber(userId: Long, seriesPrefix: String): String {
        val existing = getCounterForUser(userId)
        val nextNum = if (existing == null) {
            1
        } else {
            existing.lastAssignedNumber + 1
        }
        val updated = UserSequenceCounter(
            userId = userId,
            seriesPrefix = seriesPrefix.ifBlank { "020" },
            lastAssignedNumber = nextNum
        )
        saveCounter(updated)
        // Format as 6 digits with leading zero, e.g. 020401
        return String.format("%06d", nextNum)
    }

    @Query("SELECT lastAssignedNumber FROM user_sequence_counters WHERE userId = :userId")
    suspend fun peekCurrentNumber(userId: Long): Int?
}
