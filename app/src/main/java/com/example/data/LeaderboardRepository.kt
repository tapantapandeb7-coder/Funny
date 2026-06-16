package com.example.data

import kotlinx.coroutines.flow.Flow

class LeaderboardRepository(private val leaderboardDao: LeaderboardDao) {
    val topScores: Flow<List<LeaderboardEntry>> = leaderboardDao.getTopScores()

    fun getTopScoresForDifficulty(difficulty: String): Flow<List<LeaderboardEntry>> {
        return leaderboardDao.getTopScoresForDifficulty(difficulty)
    }

    suspend fun getHighScoreForDifficulty(difficulty: String): Int {
        return leaderboardDao.getHighScoreForDifficulty(difficulty) ?: 0
    }

    suspend fun saveScore(playerName: String, score: Int, difficulty: String, roundReached: Int) {
        val entry = LeaderboardEntry(
            playerName = playerName.trim().ifEmpty { "Anonymous Player" },
            score = score,
            difficulty = difficulty,
            roundReached = roundReached
        )
        leaderboardDao.insertScore(entry)
    }

    suspend fun clearAll() {
        leaderboardDao.clearLeaderboard()
    }
}
