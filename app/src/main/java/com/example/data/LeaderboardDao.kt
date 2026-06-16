package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaderboardDao {
    @Query("SELECT * FROM leaderboard ORDER BY score DESC, timestamp DESC LIMIT 50")
    fun getTopScores(): Flow<List<LeaderboardEntry>>

    @Query("SELECT * FROM leaderboard WHERE difficulty = :difficulty ORDER BY score DESC, timestamp DESC LIMIT 10")
    fun getTopScoresForDifficulty(difficulty: String): Flow<List<LeaderboardEntry>>

    @Query("SELECT MAX(score) FROM leaderboard WHERE difficulty = :difficulty")
    suspend fun getHighScoreForDifficulty(difficulty: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(entry: LeaderboardEntry)

    @Query("DELETE FROM leaderboard")
    suspend fun clearLeaderboard()
}
