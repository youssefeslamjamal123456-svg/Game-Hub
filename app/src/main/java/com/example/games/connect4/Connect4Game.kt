package com.example.games.connect4

import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.PlayerSeat
import com.example.ui.components.ArcadeButtonPalette
import com.example.ui.components.ArcadeLabelButton
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockScreenOrientation
import com.example.ui.components.VictoryOverlay
import com.example.ui.components.findActivity
import com.example.ui.components.toggleLandscapePortrait
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val ROWS = 6
private const val COLS = 7

data class Connect4UiState(
    val seats: List<PlayerSeat> = emptyList(),
    val grid: List<List<Int>> = List(ROWS) { List(COLS) { -1 } }, // -1 empty, 0 or 1
    val currentTurn: Int = 0,
    val scores: List<Int> = listOf(0, 0, 0),
    val lastMove: Pair<Int, Int>? = null,
    val winCells: Set<Pair<Int, Int>> = emptySet(),
    val winnerIndex: Int? = null,
    val isDraw: Boolean = false,
    val roundNumber: Int = 0
)

class Connect4ViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(Connect4UiState())
    val uiState: StateFlow<Connect4UiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = Connect4UiState(seats = seats.take(2))
        scheduleCpuIfNeeded(gameToken)
    }

    fun dropInColumn(col: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || s.isDraw) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        if (s.grid[0][col] != -1) return
        applyDrop(gameToken, col)
    }

    fun resetScores() {
        gameToken++
        _uiState.update { Connect4UiState(seats = it.seats) }
        scheduleCpuIfNeeded(gameToken)
    }

    fun nextRound() {
        val s = _uiState.value
        val nextRound = s.roundNumber + 1
        _uiState.update {
            it.copy(
                grid = List(ROWS) { List(COLS) { -1 } },
                currentTurn = nextRound % 2,
                lastMove = null,
                winCells = emptySet(),
                winnerIndex = null,
                isDraw = false,
                roundNumber = nextRound
            )
        }
        scheduleCpuIfNeeded(gameToken)
    }

    private fun applyDrop(token: Int, col: Int) {
        if (token != gameToken) return
        val s = _uiState.value
        val row = (ROWS - 1 downTo 0).firstOrNull { s.grid[it][col] == -1 } ?: return
        val newGrid = s.grid.map { it.toMutableList() }
        newGrid[row][col] = s.currentTurn
        SoundEngine.playStep()

        val winSet = findWin(newGrid, s.currentTurn)
        if (winSet.isNotEmpty()) {
            val sc = s.scores.toMutableList()
            sc[s.currentTurn]++
            SoundEngine.playWinFanfare()
            if (s.currentTurn == 0 || !s.seats[s.currentTurn].isCpu) {
                onWinRecorded?.invoke()
            }
            _uiState.update {
                it.copy(
                    grid = newGrid,
                    lastMove = row to col,
                    scores = sc,
                    winCells = winSet,
                    winnerIndex = s.currentTurn
                )
            }
            return
        }

        if ((0 until COLS).none { newGrid[0][it] == -1 }) {
            val sc = s.scores.toMutableList()
            sc[2]++
            SoundEngine.playAlert()
            _uiState.update { it.copy(grid = newGrid, lastMove = row to col, scores = sc, isDraw = true) }
            return
        }

        _uiState.update { it.copy(grid = newGrid, lastMove = row to col, currentTurn = it.currentTurn xor 1) }
        scheduleCpuIfNeeded(token)
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || s.isDraw) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (!seat.isCpu) return
        viewModelScope.launch {
            delay(380L)
            if (token != gameToken) return@launch
            val col = chooseAiColumn(_uiState.value)
            if (col >= 0) applyDrop(token, col)
        }
    }

    private fun chooseAiColumn(s: Connect4UiState): Int {
        val validCols = (0 until COLS).filter { s.grid[0][it] == -1 }
        if (validCols.isEmpty()) return -1
        val me = s.currentTurn
        val opp = me xor 1
        if (difficulty == Difficulty.EASY) return validCols.random()

        // Win immediately or block immediate loss
        for (target in listOf(me, opp)) {
            for (c in validCols) {
                val r = (ROWS - 1 downTo 0).first { s.grid[it][c] == -1 }
                val g = s.grid.map { it.toMutableList() }
                g[r][c] = target
                if (findWin(g, target).isNotEmpty()) return c
            }
        }
        if (difficulty == Difficulty.MEDIUM && Random.nextInt(3) == 0) return validCols.random()

        // Alpha-beta lookahead (depth 4) for Hard, depth 2 for Medium
        val depth = if (difficulty == Difficulty.HARD) 4 else 2
        val mutable = Array(ROWS) { r -> IntArray(COLS) { c -> s.grid[r][c] } }
        var bestScore = Int.MIN_VALUE
        var bestCol = validCols.sortedBy { kotlin.math.abs(it - 3) }.first()
        for (c in validCols.sortedBy { kotlin.math.abs(it - 3) }) {
            val r = (ROWS - 1 downTo 0).first { mutable[it][c] == -1 }
            mutable[r][c] = me
            val score = minimax(mutable, depth - 1, false, me, opp, Int.MIN_VALUE, Int.MAX_VALUE)
            mutable[r][c] = -1
            if (score > bestScore) {
                bestScore = score
                bestCol = c
            }
        }
        return bestCol
    }

    private fun minimax(
        b: Array<IntArray>,
        depth: Int,
        maximizing: Boolean,
        me: Int,
        opp: Int,
        alphaIn: Int,
        betaIn: Int
    ): Int {
        if (hasFour(b, me)) return 100000 + depth
        if (hasFour(b, opp)) return -100000 - depth
        val valid = (0 until COLS).filter { b[0][it] == -1 }
        if (depth == 0 || valid.isEmpty()) return evaluate(b, me, opp)

        var alpha = alphaIn
        var beta = betaIn
        if (maximizing) {
            var best = Int.MIN_VALUE
            for (c in valid) {
                val r = (ROWS - 1 downTo 0).first { b[it][c] == -1 }
                b[r][c] = me
                best = maxOf(best, minimax(b, depth - 1, false, me, opp, alpha, beta))
                b[r][c] = -1
                alpha = maxOf(alpha, best)
                if (alpha >= beta) break
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (c in valid) {
                val r = (ROWS - 1 downTo 0).first { b[it][c] == -1 }
                b[r][c] = opp
                best = minOf(best, minimax(b, depth - 1, true, me, opp, alpha, beta))
                b[r][c] = -1
                beta = minOf(beta, best)
                if (alpha >= beta) break
            }
            return best
        }
    }

    private fun evaluate(b: Array<IntArray>, me: Int, opp: Int): Int {
        var score = 0
        for (r in 0 until ROWS) {
            if (b[r][3] == me) score += 4
            if (b[r][3] == opp) score -= 4
        }
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                for ((dr, dc) in dirs) {
                    val endR = r + 3 * dr
                    val endC = c + 3 * dc
                    if (endR in 0 until ROWS && endC in 0 until COLS) {
                        var myCnt = 0; var oppCnt = 0
                        for (k in 0..3) {
                            when (b[r + k * dr][c + k * dc]) {
                                me -> myCnt++
                                opp -> oppCnt++
                            }
                        }
                        if (oppCnt == 0) score += when (myCnt) { 2 -> 6; 3 -> 25; else -> 0 }
                        if (myCnt == 0) score -= when (oppCnt) { 2 -> 6; 3 -> 28; else -> 0 }
                    }
                }
            }
        }
        return score
    }

    private fun hasFour(b: Array<IntArray>, p: Int): Boolean {
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                for ((dr, dc) in dirs) {
                    val er = r + 3 * dr; val ec = c + 3 * dc
                    if (er in 0 until ROWS && ec in 0 until COLS) {
                        if ((0..3).all { b[r + it * dr][c + it * dc] == p }) return true
                    }
                }
            }
        }
        return false
    }

    private fun findWin(g: List<List<Int>>, p: Int): Set<Pair<Int, Int>> {
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                for ((dr, dc) in dirs) {
                    val er = r + 3 * dr; val ec = c + 3 * dc
                    if (er in 0 until ROWS && ec in 0 until COLS) {
                        val cells = (0..3).map { (r + it * dr) to (c + it * dc) }
                        if (cells.all { (rr, cc) -> g[rr][cc] == p }) return cells.toSet()
                    }
                }
            }
        }
        return emptySet()
    }
}

@Composable
fun Connect4Screen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: Connect4ViewModel = viewModel()
) {
    BackHandler(onBack = onBack)
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalContext.current.findActivity()
    val p0Color = NeonMagenta
    val p1Color = WarmGold

    val boardContent: @Composable () -> Unit = {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .aspectRatio(7f / 6f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF6D28D9), Color(0xFF4C1D95), Color(0xFF2E1065))
                        )
                    )
                    .border(4.dp, Color(0xFFC084FC), RoundedCornerShape(18.dp))
                    .padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until COLS) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.dropInColumn(c)
                                }
                                .testTag("connect4_col_$c"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (r in 0 until ROWS) {
                                val cell = state.grid[r][c]
                                val isWin = (r to c) in state.winCells
                                val isLast = state.lastMove == (r to c)
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    val rad = size.minDimension * 0.44f
                                    val discColor = when (cell) {
                                        0 -> p0Color
                                        1 -> p1Color
                                        else -> Color(0xFF14072B)
                                    }
                                    drawCircle(discColor, radius = rad, center = center)
                                    if (cell >= 0) {
                                        drawCircle(
                                            Color.White.copy(alpha = 0.28f),
                                            radius = rad * 0.65f,
                                            center = Offset(center.x - rad * 0.14f, center.y - rad * 0.14f)
                                        )
                                    }
                                    if (isLast && !isWin) {
                                        drawCircle(
                                            Color.White.copy(alpha = 0.92f),
                                            radius = rad * 0.92f,
                                            center = center,
                                            style = Stroke(width = 4.5f)
                                        )
                                        drawCircle(
                                            Color.White,
                                            radius = rad * 0.18f,
                                            center = center
                                        )
                                    }
                                    if (isWin) {
                                        drawCircle(
                                            WarmGold,
                                            radius = rad * 1.02f,
                                            center = center,
                                            style = Stroke(width = 7f)
                                        )
                                        drawCircle(
                                            Color.White,
                                            radius = rad * 0.85f,
                                            center = center,
                                            style = Stroke(width = 3.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val scoreboard: @Composable (Boolean) -> Unit = { stacked ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            val p0 = state.seats.getOrNull(0)
            val p1 = state.seats.getOrNull(1)
            if (stacked) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (p0 != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CartoonAvatar(p0.avatar, p0Color, size = 26.dp, isActive = state.currentTurn == 0)
                                Text(p0.name, fontWeight = FontWeight.Bold, color = p0Color)
                            }
                            Text("${state.scores[0]}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = p0Color)
                        }
                    }
                    if (p1 != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CartoonAvatar(p1.avatar, p1Color, size = 26.dp, isActive = state.currentTurn == 1)
                                Text(p1.name, fontWeight = FontWeight.Bold, color = p1Color)
                            }
                            Text("${state.scores[1]}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = p1Color)
                        }
                    }
                    Text("تعادل: ${state.scores[2]}", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (p0 != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CartoonAvatar(p0.avatar, p0Color, size = 28.dp, isActive = state.currentTurn == 0)
                            Text("${p0.name}: ${state.scores[0]}", fontWeight = FontWeight.Bold, color = p0Color)
                        }
                    }
                    Text("تعادل: ${state.scores[2]}")
                    if (p1 != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${p1.name}: ${state.scores[1]}", fontWeight = FontWeight.Bold, color = p1Color)
                            CartoonAvatar(p1.avatar, p1Color, size = 28.dp, isActive = state.currentTurn == 1)
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val active = state.seats.getOrNull(state.currentTurn)

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    boardContent()
                }
                Column(
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 280.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameTopBar(
                            title = GameType.CONNECT4.titleAr,
                            rulesText = GameType.CONNECT4.rulesAr,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onBack = onBack,
                            onToggleOrientation = { activity?.toggleLandscapePortrait(true) },
                            compact = true
                        )
                        scoreboard(true)
                        ArcadeLabelButton(
                            text = "تصفير النتيجة",
                            icon = Icons.Default.Refresh,
                            onClick = { viewModel.resetScores() },
                            palette = ArcadeButtonPalette.CORAL,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("connect4_reset_scores_button")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "دور ${active?.name ?: ""}\nاضغط على العمود لإسقاط القرص",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GameTopBar(
                    title = GameType.CONNECT4.titleAr,
                    rulesText = GameType.CONNECT4.rulesAr,
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    onBack = onBack,
                    onToggleOrientation = { activity?.toggleLandscapePortrait(false) }
                )

                scoreboard(false)

                ArcadeLabelButton(
                    text = "تصفير النتيجة",
                    icon = Icons.Default.Refresh,
                    onClick = { viewModel.resetScores() },
                    palette = ArcadeButtonPalette.CORAL,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("connect4_reset_scores_button")
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    boardContent()
                }

                Text(
                    text = "دور ${active?.name ?: ""} — اضغط على العمود لإسقاط القرص",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }

        if (state.winnerIndex != null || state.isDraw) {
            val title = if (state.isDraw) {
                "تعادل! 🤝"
            } else {
                val winner = state.seats[state.winnerIndex!!]
                if (winner.name == "أنت") "عملت 4 في صف وكسبت! 🎉" else "${winner.name} كسب!"
            }
            VictoryOverlay(
                winnerTitle = title,
                subtitle = "النتيجة: ${state.scores[0]} - ${state.scores[1]}",
                onPlayAgain = { viewModel.nextRound() },
                onExit = onBack
            )
        }
    }
}
