package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard")
data class LeaderboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val score: Int,
    val difficulty: String, // "EASY", "NORMAL", "HARD"
    val roundReached: Int,
    val timestamp: Long = System.currentTimeMillis()
)
