package com.example.ui.game

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val activeProfile = DifficultyProfiles[state.difficulty] ?: DifficultyProfiles[Difficulty.NORMAL]!!
    val accentColor = Color(activeProfile.themeColorHex)

    // Deep cosmic dark space gradient
    val cosmicBackground = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0D0E15),
            Color(0xFF141624),
            Color(0xFF0A0B10)
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cosmicBackground)
                .padding(innerPadding)
        ) {
            // Semi-transparent ambient space circle glows
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.08f),
                    radius = 280.dp.toPx(),
                    center = Offset(size.width * 0.1f, size.height * 0.2f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.04f),
                    radius = 400.dp.toPx(),
                    center = Offset(size.width * 0.9f, size.height * 0.8f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
            ) {
                // Header (App Title)
                Spacer(modifier = Modifier.height(16.dp))
                HeaderSection(
                    screenState = state.screenState,
                    difficulty = state.difficulty,
                    accentColor = accentColor,
                    onBackClick = { viewModel.backToHome() }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Screen Content Router with graceful transitions
                AnimatedContent(
                    targetState = state.screenState,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith
                                fadeOut(animationSpec = tween(300))
                    },
                    modifier = Modifier.weight(1f)
                ) { screenState ->
                    when (screenState) {
                        ScreenState.HOME -> HomeScreen(
                            state = state,
                            accentColor = accentColor,
                            onDifficultySelected = { viewModel.selectDifficulty(it) },
                            onStartClick = { viewModel.startGame() },
                            onViewLeaderboard = { viewModel.viewLeaderboard() }
                        )
                        ScreenState.PRE_GAME_COUNTDOWN -> CountdownScreen(
                            timerValue = state.countdownTimer,
                            accentColor = accentColor
                        )
                        ScreenState.MEMORIZE_FLASH, ScreenState.USER_PLAYING -> MainPlayScreen(
                            state = state,
                            accentColor = accentColor,
                            profile = activeProfile,
                            onTileTap = { viewModel.handleTileTap(it) }
                        )
                        ScreenState.ROUND_RESULT -> RoundResultScreen(
                            state = state,
                            accentColor = accentColor,
                            onNextRoundClick = { viewModel.advanceToNextRound() }
                        )
                        ScreenState.GAME_OVER -> GameOverScreen(
                            state = state,
                            accentColor = accentColor,
                            onRestart = { viewModel.restartGame() },
                            onSubmit = { viewModel.submitScore(it) },
                            onHome = { viewModel.backToHome() }
                        )
                        ScreenState.LEADERBOARD -> LeaderboardScreen(
                            state = state,
                            accentColor = accentColor,
                            onDifficultySelect = { viewModel.selectDifficulty(it) },
                            onBackHome = { viewModel.backToHome() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderSection(
    screenState: ScreenState,
    difficulty: Difficulty,
    accentColor: Color,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (screenState == ScreenState.LEADERBOARD || (screenState != ScreenState.HOME && screenState != ScreenState.PRE_GAME_COUNTDOWN && screenState != ScreenState.MEMORIZE_FLASH && screenState != ScreenState.USER_PLAYING)) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        } else {
            // Standard small logo/badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "BRAIN BLITZ",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }

        // Live badge of active difficulty
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(32.dp))
                .background(accentColor.copy(alpha = 0.12f))
                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(32.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = difficulty.name,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun HomeScreen(
    state: GameUiState,
    accentColor: Color,
    onDifficultySelected: (Difficulty) -> Unit,
    onStartClick: () -> Unit,
    onViewLeaderboard: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // High fidelity game Title layout
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BRAIN",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        shadow = Shadow(color = accentColor.copy(alpha = 0.5f), offset = Offset(0f, 4f), blurRadius = 12f)
                    )
                )
                Text(
                    text = "BLITZ",
                    color = accentColor,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 8.sp,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        shadow = Shadow(color = accentColor.copy(alpha = 0.6f), offset = Offset(0f, 4f), blurRadius = 14f)
                    )
                )
            }
        }

        Text(
            text = "Ultimate visual grid-memorization neural arena.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Level Profiles Cards Setup
        Text(
            text = "SELECT DIFFICULTY",
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(12.dp))

        DifficultySelectionRow(
            selectedDifficulty = state.difficulty,
            onSelect = onDifficultySelected
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Difficulty info stats box
        val currentProfileParams = DifficultyProfiles[state.difficulty]!!
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.difficulty.name} RULES",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Points multiplier",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Score Multiplier: ${currentProfileParams.baseTileScore} pts/tile",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RuleBadge(label = "GRID SIZE", value = "${currentProfileParams.gridSize} x ${currentProfileParams.gridSize}")
                    RuleBadge(label = "START TILES", value = "${currentProfileParams.baseTiles} Active")
                    RuleBadge(label = "MAX LIVES", value = "${currentProfileParams.maxAttempts} Left")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Start Core Button
        Button(
            onClick = onStartClick,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(16.dp), ambientColor = accentColor, spotColor = accentColor)
                .testTag("start_game_button")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.Black)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ENTER NEURAL MATRIX",
                    color = Color.Black,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Leaderboard Button
        OutlinedButton(
            onClick = onViewLeaderboard,
            border = borderStroke(accentColor.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("view_leaderboard_button")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = "Leaderboard", tint = accentColor)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "GLOBAL HALL OF FAME",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        // High Score display
        Text(
            text = "YOUR BEST: ${state.localHighScore} PTS",
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun borderStroke(color: Color) = androidx.compose.foundation.BorderStroke(1.dp, color)

@Composable
fun RuleBadge(label: String, value: String) {
    Column {
        Text(text = label, color = Color.White.copy(alpha = 0.4f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(text = value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun DifficultySelectionRow(
    selectedDifficulty: Difficulty,
    onSelect: (Difficulty) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Difficulty.values().forEach { diff ->
            val isSelected = diff == selectedDifficulty
            val profile = DifficultyProfiles[diff]!!
            val profileColor = Color(profile.themeColorHex)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) profileColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) profileColor else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(diff) }
                    .testTag("difficulty_${diff.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = diff.name,
                        color = if (isSelected) profileColor else Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "${profile.gridSize}x${profile.gridSize} grid",
                        color = Color.White.copy(alpha = 0.35f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CountdownScreen(
    timerValue: Int,
    accentColor: Color
) {
    // Dynamic spring pulse size based on countdown value
    val scale = remember { Animatable(0.5f) }
    LaunchedEffect(timerValue) {
        scale.snapTo(0.3f)
        scale.animateTo(
            targetValue = 1.2f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(scale.value)
                    .background(accentColor.copy(alpha = 0.1f), CircleShape)
                    .border(2.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = timerValue.toString(),
                    color = Color.White,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(color = accentColor, blurRadius = 24f)
                    )
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "READY YOUR SENSES...",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MainPlayScreen(
    state: GameUiState,
    accentColor: Color,
    profile: DifficultyProfile,
    onTileTap: (Int) -> Unit
) {
    val screenState = state.screenState
    val isMemorizing = screenState == ScreenState.MEMORIZE_FLASH

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status Row (Lives & Scores)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Score Display
            Column {
                Text(
                    text = "SCORE",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = String.format("%06d", state.currentScore),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            // Round Multiplier display
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ROUND",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Card(
                    colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "R${state.currentRound} (x${state.multiplier})",
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Life Icons Display
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "LIVES LEFT",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..state.maxLives) {
                        val active = i <= state.livesRemaining
                        Icon(
                            imageVector = if (active) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Life heart",
                            tint = if (active) Color(0xFFFF2D55) else Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Phase Title with visual indicators
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isMemorizing) accentColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isMemorizing) "MEMORIZE TARGET TILES!" else "RECALL ALL ${state.targetTiles.size} PATTERN TILES!",
                color = if (isMemorizing) Color.White else accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
        }

        // Progress bar for flash expiration
        Spacer(modifier = Modifier.height(12.dp))
        if (isMemorizing) {
            LinearProgressIndicator(
                progress = { state.flashProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accentColor,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
        } else {
            // Neutral spacer to avoid jarring UI height leaps
            Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // The game Grid layout
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val gridSize = profile.gridSize
            val density = LocalFocusManager.current

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.widthIn(max = 380.dp)
            ) {
                for (row in 0 until gridSize) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until gridSize) {
                            val tileIndex = row * gridSize + col

                            val isTarget = state.targetTiles.contains(tileIndex)
                            val isCorrect = state.correctTaps.contains(tileIndex)
                            val isWrong = state.wrongTaps.contains(tileIndex)

                            TileItem(
                                index = tileIndex,
                                isMemorizeState = isMemorizing,
                                isTarget = isTarget,
                                isCorrectTapped = isCorrect,
                                isWrongTapped = isWrong,
                                accentColor = accentColor,
                                onClick = { onTileTap(tileIndex) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun TileItem(
    index: Int,
    isMemorizeState: Boolean,
    isTarget: Boolean,
    isCorrectTapped: Boolean,
    isWrongTapped: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTapped = isCorrectTapped || isWrongTapped

    // Tap scale bouncy animations
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    // Control background visual state dynamically
    val tileColor = when {
        isMemorizeState && isTarget -> accentColor
        isCorrectTapped -> accentColor
        isWrongTapped -> Color(0xFFFF3D00)
        else -> Color.White.copy(alpha = 0.04f)
    }

    val glowColor = when {
        isMemorizeState && isTarget -> accentColor.copy(alpha = 0.4f)
        isCorrectTapped -> accentColor.copy(alpha = 0.4f)
        isWrongTapped -> Color(0xFFFF3D00).copy(alpha = 0.4f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale.value)
            .clip(RoundedCornerShape(12.dp))
            .background(tileColor)
            .border(
                width = if (isTapped || (isMemorizeState && isTarget)) 2.dp else 1.dp,
                color = when {
                    isMemorizeState && isTarget -> accentColor
                    isCorrectTapped -> accentColor
                    isWrongTapped -> Color(0xFFFF3D00)
                    else -> Color.White.copy(alpha = 0.08f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                enabled = !isMemorizeState && !isTapped,
                onClick = {
                    onClick()
                }
            )
            .testTag("tile_$index"),
        contentAlignment = Alignment.Center
    ) {
        // Overlay symbols for feedback
        AnimatedVisibility(
            visible = isCorrectTapped,
            enter = scaleIn() + fadeIn()
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Correct",
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }

        AnimatedVisibility(
            visible = isWrongTapped,
            enter = scaleIn() + fadeIn()
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Incorrect",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun RoundResultScreen(
    state: GameUiState,
    accentColor: Color,
    onNextRoundClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // High fidelity checkmark icon ring
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(accentColor.copy(alpha = 0.1f), CircleShape)
                .border(2.dp, accentColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Success",
                tint = accentColor,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "ROUND ${state.currentRound} CLEARED",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = state.feedbackMessage,
            color = accentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TOTAL SCORE", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${state.currentScore} PTS", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("NEXT MULTIPLIER", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("x${state.currentRound + 1}", color = accentColor, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onNextRoundClick,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("next_round_button")
        ) {
            Text(
                text = "COMMENCE ROUND ${state.currentRound + 1}",
                color = Color.Black,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun GameOverScreen(
    state: GameUiState,
    accentColor: Color,
    onRestart: () -> Unit,
    onSubmit: (String) -> Unit,
    onHome: () -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasSubmitted by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        // Visual indicator (skull/gameover symbol)
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(Color(0xFFFF3D00).copy(alpha = 0.1f), CircleShape)
                .border(2.dp, Color(0xFFFF3D00), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Game Over",
                tint = Color(0xFFFF3D00),
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "MATRIX OVERLOAD",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Neural sync lost at Round ${state.currentRound}",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // High score or Score breakdown Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.isNewHighScore) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "New High Score", tint = accentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "NEW PERSONAL RECORD!",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Text(
                    text = "FINAL SCORE",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "${state.currentScore}",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Save high score form
        if (!hasSubmitted) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accentColor.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SUBMIT TO LEADERBOARD",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { if (it.length <= 15) playerName = it },
                        placeholder = { Text("Enter your hacker handle...", color = Color.White.copy(alpha = 0.3f), fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = accentColor
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            keyboardController?.hide()
                        }),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_name_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (playerName.isNotBlank()) {
                                onSubmit(playerName)
                                hasSubmitted = true
                            }
                        },
                        enabled = playerName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_score_button")
                    ) {
                        Text(
                            text = "PUBLISH RECORD",
                            color = Color.Black,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Score saved to High Scores!",
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onHome,
                border = borderStroke(Color.White.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("home_button")
            ) {
                Text("MAIN MENU", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(52.dp)
                    .testTag("restart_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TRY AGAIN", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun LeaderboardScreen(
    state: GameUiState,
    accentColor: Color,
    onDifficultySelect: (Difficulty) -> Unit,
    onBackHome: () -> Unit
) {
    // Show only the scores matching the current active difficulty tab
    val currentScores = state.leaderboardEntries.filter { it.difficulty == state.difficulty.name }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "HALL OF FAME",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = "Are you quick enough to reign supreme?",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Tab selection for difficulties
        TabSelectionLeaderboard(
            selectedDifficulty = state.difficulty,
            onSelect = onDifficultySelect
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Score records list
        if (currentScores.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Empty leaderboard",
                        tint = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Grid is quiet... No scores yet",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Be the first to leave your initials!",
                        color = accentColor.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(currentScores) { index, entry ->
                    LeaderboardRow(index = index, entry = entry, accentColor = accentColor)
                }
            }
        }

        VerticalDivider(modifier = Modifier.height(8.dp), color = Color.Transparent)

        // Large CTA Back home Button
        OutlinedButton(
            onClick = onBackHome,
            border = borderStroke(accentColor.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("leaderboard_back_home")
        ) {
            Text(
                text = "DISMISS BOARD",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TabSelectionLeaderboard(
    selectedDifficulty: Difficulty,
    onSelect: (Difficulty) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
    ) {
        Difficulty.values().forEach { diff ->
            val isSelected = diff == selectedDifficulty
            val profile = DifficultyProfiles[diff]!!
            val profileColor = Color(profile.themeColorHex)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) profileColor.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable { onSelect(diff) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = diff.name,
                    color = if (isSelected) profileColor else Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun LeaderboardRow(
    index: Int,
    entry: LeaderboardEntry,
    accentColor: Color
) {
    val rank = index + 1
    val isTop3 = rank <= 3
    val rankBadgeColor = when (rank) {
        1 -> Color(0xFFFFD700) // Gold
        2 -> Color(0xFFC0C0C0) // Silver
        3 -> Color(0xFFCD7F32) // Bronze
        else -> Color.Transparent
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (rank == 1) 1.dp else 0.5.dp,
                color = if (rank == 1) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank Number / Badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isTop3) rankBadgeColor else Color.White.copy(alpha = 0.04f))
                    .border(1.dp, if (isTop3) rankBadgeColor else Color.White.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    color = if (isTop3) Color.Black else Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Player Initials / Handle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.playerName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Round ${entry.roundReached}",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp
                )
            }

            // High Score
            Text(
                text = "${entry.score} pts",
                color = if (rank == 1) accentColor else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
