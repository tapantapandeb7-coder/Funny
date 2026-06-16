package com.example.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameDatabase
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random

enum class ScreenState {
    HOME,
    PRE_GAME_COUNTDOWN,
    MEMORIZE_FLASH,
    USER_PLAYING,
    ROUND_RESULT,
    GAME_OVER,
    LEADERBOARD
}

enum class Difficulty {
    EASY,
    NORMAL,
    HARD
}

data class DifficultyProfile(
    val difficulty: Difficulty,
    val gridSize: Int,       // e.g. 3 for 3x3
    val baseTiles: Int,      // base number of tiles to memorize
    val maxTiles: Int,       // max upper limit on target tiles
    val maxAttempts: Int,    // allowable incorrect taps in a single round
    val baseFlashDurationMs: Long,
    val baseTileScore: Int,
    val roundBonusScore: Int,
    val themeColorHex: Long
)

// Global profiles for difficulty levels
val DifficultyProfiles = mapOf(
    Difficulty.EASY to DifficultyProfile(
        difficulty = Difficulty.EASY,
        gridSize = 3,
        baseTiles = 3,
        maxTiles = 6,
        maxAttempts = 3,
        baseFlashDurationMs = 2000L,
        baseTileScore = 15,
        roundBonusScore = 100,
        themeColorHex = 0xFF4CAF50 // Soft Green
    ),
    Difficulty.NORMAL to DifficultyProfile(
        difficulty = Difficulty.NORMAL,
        gridSize = 4,
        baseTiles = 5,
        maxTiles = 10,
        maxAttempts = 2,
        baseFlashDurationMs = 1500L,
        baseTileScore = 30,
        roundBonusScore = 250,
        themeColorHex = 0xFF2196F3 // Ice Blue
    ),
    Difficulty.HARD to DifficultyProfile(
        difficulty = Difficulty.HARD,
        gridSize = 5,
        baseTiles = 7,
        maxTiles = 15,
        maxAttempts = 1,
        baseFlashDurationMs = 1000L,
        baseTileScore = 60,
        roundBonusScore = 600,
        themeColorHex = 0xFFFF5722 // Cosmic Red-Orange
    )
)

data class GameUiState(
    val screenState: ScreenState = ScreenState.HOME,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val currentRound: Int = 1,
    val currentScore: Int = 0,
    val multiplier: Int = 1,
    val flashProgress: Float = 0f, 
    val tilesCount: Int = 16, 
    val targetTiles: Set<Int> = emptySet(),
    val correctTaps: Set<Int> = emptySet(),
    val wrongTaps: Set<Int> = emptySet(),
    val livesRemaining: Int = 2,
    val maxLives: Int = 2,
    val localHighScore: Int = 0,
    val isNewHighScore: Boolean = false,
    val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
    val feedbackMessage: String = "",
    val countdownTimer: Int = 3
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LeaderboardRepository
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var flashJob: Job? = null
    private var timerJob: Job? = null

    init {
        val database = GameDatabase.getDatabase(application)
        repository = LeaderboardRepository(database.leaderboardDao())

        // Sync leaderboard elements reactively
        _uiState.onEach { state ->
            // Reload local high score whenever difficulty changes
            viewModelScope.launch {
                val high = repository.getHighScoreForDifficulty(state.difficulty.name)
                if (high != state.localHighScore) {
                    _uiState.value = _uiState.value.copy(localHighScore = high)
                }
            }
        }.launchIn(viewModelScope)

        // Observe leaderboard updates
        viewModelScope.launch {
            repository.topScores.collect { entries ->
                _uiState.value = _uiState.value.copy(leaderboardEntries = entries)
            }
        }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        val profile = DifficultyProfiles[difficulty] ?: return
        viewModelScope.launch {
            val high = repository.getHighScoreForDifficulty(difficulty.name)
            _uiState.value = GameUiState(
                difficulty = difficulty,
                screenState = ScreenState.HOME,
                localHighScore = high,
                tilesCount = profile.gridSize * profile.gridSize,
                livesRemaining = profile.maxAttempts,
                maxLives = profile.maxAttempts
            )
        }
    }

    fun viewLeaderboard() {
        _uiState.value = _uiState.value.copy(screenState = ScreenState.LEADERBOARD)
    }

    fun backToHome() {
        resetGameStates()
        _uiState.value = _uiState.value.copy(screenState = ScreenState.HOME)
    }

    private fun resetGameStates() {
        flashJob?.cancel()
        timerJob?.cancel()
    }

    fun startGame() {
        resetGameStates()
        val currentDiff = _uiState.value.difficulty
        val profile = DifficultyProfiles[currentDiff] ?: return

        _uiState.value = _uiState.value.copy(
            screenState = ScreenState.PRE_GAME_COUNTDOWN,
            currentRound = 1,
            currentScore = 0,
            multiplier = 1,
            correctTaps = emptySet(),
            wrongTaps = emptySet(),
            livesRemaining = profile.maxAttempts,
            maxLives = profile.maxAttempts,
            countdownTimer = 3
        )

        startPreGameCountdown()
    }

    private fun startPreGameCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var counter = 3
            while (counter > 0) {
                _uiState.value = _uiState.value.copy(countdownTimer = counter)
                delay(800L)
                counter--
            }
            startFlashMemorizePhase()
        }
    }

    private fun startFlashMemorizePhase() {
        val state = _uiState.value
        val profile = DifficultyProfiles[state.difficulty] ?: return

        // Calculate count of target tiles based on round
        val targetCount = minOf(
            profile.baseTiles + (state.currentRound - 1),
            profile.maxTiles
        )
        val gridSize = profile.gridSize
        val totalCells = gridSize * gridSize

        // Pick distinct target indices randomly
        val targets = mutableSetOf<Int>()
        while (targets.size < targetCount) {
            targets.add(Random.nextInt(totalCells))
        }

        _uiState.value = _uiState.value.copy(
            screenState = ScreenState.MEMORIZE_FLASH,
            targetTiles = targets,
            correctTaps = emptySet(),
            wrongTaps = emptySet(),
            livesRemaining = profile.maxAttempts,
            flashProgress = 1.0f
        )

        // Make flash slightly faster with each round (decrease flash memory window by 3% each round, min 50% base duration)
        val factor = max(0.5, 1.0 - (state.currentRound - 1) * 0.03)
        val flashDuration = (profile.baseFlashDurationMs * factor).toLong()

        flashJob?.cancel()
        flashJob = viewModelScope.launch {
            val totalSteps = 20
            val stepTime = flashDuration / totalSteps
            for (i in totalSteps downTo 0) {
                _uiState.value = _uiState.value.copy(flashProgress = i.toFloat() / totalSteps)
                delay(stepTime)
            }
            _uiState.value = _uiState.value.copy(
                screenState = ScreenState.USER_PLAYING,
                flashProgress = 0.0f
            )
        }
    }

    fun handleTileTap(index: Int) {
        val state = _uiState.value
        if (state.screenState != ScreenState.USER_PLAYING) return
        
        // Prevent tapping already tapped indices
        if (state.correctTaps.contains(index) || state.wrongTaps.contains(index)) return

        val profile = DifficultyProfiles[state.difficulty] ?: return

        if (state.targetTiles.contains(index)) {
            // Correct guess
            val newCorrect = state.correctTaps + index
            val pointsEarned = profile.baseTileScore * state.multiplier
            val newScore = state.currentScore + pointsEarned

            if (newCorrect.size == state.targetTiles.size) {
                // Perfect round!
                val roundBonus = profile.roundBonusScore * state.multiplier
                val finalRoundScore = newScore + roundBonus

                _uiState.value = state.copy(
                    correctTaps = newCorrect,
                    currentScore = finalRoundScore,
                    screenState = ScreenState.ROUND_RESULT,
                    feedbackMessage = "Perfect Memory! +$roundBonus Clear Bonus!"
                )
            } else {
                // Still tiles to find
                _uiState.value = state.copy(
                    correctTaps = newCorrect,
                    currentScore = newScore
                )
            }
        } else {
            // Incorrect guess
            val newWrong = state.wrongTaps + index
            val remaining = state.livesRemaining - 1

            if (remaining <= 0) {
                // Game Over!
                val isHighScore = state.currentScore > state.localHighScore
                _uiState.value = state.copy(
                    wrongTaps = newWrong,
                    livesRemaining = 0,
                    screenState = ScreenState.GAME_OVER,
                    isNewHighScore = isHighScore,
                    feedbackMessage = "Oops! You hit a mismatch tiles."
                )
            } else {
                // Lives left
                _uiState.value = state.copy(
                    wrongTaps = newWrong,
                    livesRemaining = remaining
                )
            }
        }
    }

    fun advanceToNextRound() {
        val state = _uiState.value
        if (state.screenState != ScreenState.ROUND_RESULT) return

        val nextRound = state.currentRound + 1
        val nextMultiplier = nextRound

        _uiState.value = state.copy(
            screenState = ScreenState.PRE_GAME_COUNTDOWN,
            currentRound = nextRound,
            multiplier = nextMultiplier,
            correctTaps = emptySet(),
            wrongTaps = emptySet(),
            countdownTimer = 3
        )

        startPreGameCountdown()
    }

    fun restartGame() {
        startGame()
    }

    fun submitScore(playerName: String) {
        val state = _uiState.value
        if (state.screenState != ScreenState.GAME_OVER) return

        viewModelScope.launch {
            repository.saveScore(
                playerName = playerName,
                score = state.currentScore,
                difficulty = state.difficulty.name,
                roundReached = state.currentRound
            )
            // Refresh local High Score state
            val newHigh = repository.getHighScoreForDifficulty(state.difficulty.name)
            
            _uiState.value = _uiState.value.copy(
                localHighScore = newHigh,
                screenState = ScreenState.LEADERBOARD
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        resetGameStates()
    }
}
