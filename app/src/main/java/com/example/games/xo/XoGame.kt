package com.example.games.xo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.components.VictoryOverlay
import com.example.ui.components.findActivity
import com.example.ui.components.toggleLandscapePortrait
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private val WIN_LINES = listOf(
    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
    listOf(0, 4, 8), listOf(2, 4, 6)
)

data class XoUiState(
    val seats: List<PlayerSeat> = emptyList(),
    val board: List<String> = List(9) { "" },
    val xQueue: List<Int> = emptyList(),
    val oQueue: List<Int> = emptyList(),
    val isInfinityMode: Boolean = false,
    val currentTurn: Int = 0,
    val scores: List<Int> = listOf(0, 0, 0), // X, O, Draws
    val winLine: List<Int>? = null,
    val roundWinner: Int? = null,
    val isDraw: Boolean = false,
    val roundNumber: Int = 0,
    val lastWinner: Int? = null,
    val winStreak: Int = 0
)

class XoViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(XoUiState())
    val uiState: StateFlow<XoUiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = XoUiState(
            seats = seats.take(2),
            isInfinityMode = _uiState.value.isInfinityMode
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun setInfinityMode(enabled: Boolean) {
        if (_uiState.value.isInfinityMode == enabled) return
        gameToken++
        _uiState.update {
            XoUiState(
                seats = it.seats,
                isInfinityMode = enabled,
                scores = it.scores
            )
        }
        scheduleCpuIfNeeded(gameToken)
    }

    fun playCell(index: Int) {
        val s = _uiState.value
        if (s.winLine != null || s.isDraw || s.board[index].isNotEmpty()) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        applyMove(gameToken, index)
    }

    fun resetScores() {
        gameToken++
        _uiState.update {
            XoUiState(
                seats = it.seats,
                isInfinityMode = it.isInfinityMode
            )
        }
        scheduleCpuIfNeeded(gameToken)
    }

    fun nextRound() {
        val s = _uiState.value
        val nextRoundNum = s.roundNumber + 1
        _uiState.update {
            it.copy(
                board = List(9) { "" },
                xQueue = emptyList(),
                oQueue = emptyList(),
                currentTurn = nextRoundNum % 2,
                winLine = null,
                roundWinner = null,
                isDraw = false,
                roundNumber = nextRoundNum
            )
        }
        scheduleCpuIfNeeded(gameToken)
    }

    private fun applyMove(token: Int, index: Int) {
        if (token != gameToken) return
        val s = _uiState.value
        val mark = if (s.currentTurn == 0) "X" else "O"
        val newBoard = s.board.toMutableList()
        var newXQueue = s.xQueue
        var newOQueue = s.oQueue

        if (s.isInfinityMode) {
            if (mark == "X") {
                val q = newXQueue.toMutableList()
                if (q.size >= 3) {
                    val removed = q.removeAt(0)
                    newBoard[removed] = ""
                }
                q.add(index)
                newXQueue = q
            } else {
                val q = newOQueue.toMutableList()
                if (q.size >= 3) {
                    val removed = q.removeAt(0)
                    newBoard[removed] = ""
                }
                q.add(index)
                newOQueue = q
            }
        }

        newBoard[index] = mark
        SoundEngine.playStep()

        val wl = findWinLine(newBoard)
        if (wl != null) {
            val scores = s.scores.toMutableList()
            scores[s.currentTurn]++
            SoundEngine.playWinFanfare()
            if (s.currentTurn == 0 || !s.seats[s.currentTurn].isCpu) {
                onWinRecorded?.invoke()
            }
            val nextStreak = if (s.lastWinner == s.currentTurn) s.winStreak + 1 else 1
            _uiState.update {
                it.copy(
                    board = newBoard,
                    xQueue = newXQueue,
                    oQueue = newOQueue,
                    scores = scores,
                    winLine = wl,
                    roundWinner = s.currentTurn,
                    lastWinner = s.currentTurn,
                    winStreak = nextStreak
                )
            }
            return
        }

        if (!s.isInfinityMode && newBoard.none { it.isEmpty() }) {
            val scores = s.scores.toMutableList()
            scores[2]++
            SoundEngine.playAlert()
            _uiState.update {
                it.copy(
                    board = newBoard,
                    xQueue = newXQueue,
                    oQueue = newOQueue,
                    scores = scores,
                    isDraw = true,
                    lastWinner = null,
                    winStreak = 0
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                board = newBoard,
                xQueue = newXQueue,
                oQueue = newOQueue,
                currentTurn = it.currentTurn xor 1
            )
        }
        scheduleCpuIfNeeded(token)
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winLine != null || s.isDraw) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (!seat.isCpu) return
        viewModelScope.launch {
            delay(360L)
            if (token != gameToken) return@launch
            val choice = computeAiMove(_uiState.value)
            if (choice >= 0) applyMove(token, choice)
        }
    }

    private fun computeAiMove(s: XoUiState): Int {
        val free = s.board.indices.filter { s.board[it].isEmpty() }
        if (free.isEmpty()) return -1
        val me = if (s.currentTurn == 0) "X" else "O"
        val opp = if (me == "X") "O" else "X"

        if (difficulty == Difficulty.EASY || (difficulty == Difficulty.MEDIUM && Random.nextInt(4) == 0)) {
            return free.random()
        }
        // Check immediate win or block
        for (target in listOf(me, opp)) {
            for (idx in free) {
                val test = s.board.toMutableList()
                if (s.isInfinityMode) {
                    val q = if (target == "X") s.xQueue else s.oQueue
                    if (q.size >= 3) test[q.first()] = ""
                }
                test[idx] = target
                if (findWinLine(test) != null) return idx
            }
        }
        if (difficulty == Difficulty.MEDIUM || s.isInfinityMode) {
            return if (s.board[4].isEmpty()) 4 else free.random()
        }
        // Minimax for classic 3x3 Hard
        var bestScore = -999
        var bestMoves = mutableListOf<Int>()
        val temp = s.board.toMutableList()
        for (idx in free) {
            temp[idx] = me
            val sc = minimax(temp, opp, me)
            temp[idx] = ""
            if (sc > bestScore) {
                bestScore = sc
                bestMoves = mutableListOf(idx)
            } else if (sc == bestScore) {
                bestMoves.add(idx)
            }
        }
        return bestMoves.random()
    }

    private fun minimax(b: MutableList<String>, turnMark: String, aiMark: String): Int {
        val wl = findWinLine(b)
        if (wl != null) return if (b[wl[0]] == aiMark) 10 else -10
        val free = b.indices.filter { b[it].isEmpty() }
        if (free.isEmpty()) return 0
        var best = if (turnMark == aiMark) -99 else 99
        val next = if (turnMark == "X") "O" else "X"
        for (i in free) {
            b[i] = turnMark
            val score = minimax(b, next, aiMark)
            b[i] = ""
            best = if (turnMark == aiMark) maxOf(best, score) else minOf(best, score)
        }
        return best
    }

    private fun findWinLine(b: List<String>): List<Int>? =
        WIN_LINES.firstOrNull { l -> b[l[0]].isNotEmpty() && b[l[0]] == b[l[1]] && b[l[0]] == b[l[2]] }
}

@Composable
fun XoScreen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: XoViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalContext.current.findActivity()

    val modeButtons: @Composable (Boolean) -> Unit = { stacked ->
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ArcadeLabelButton(
                    text = "كلاسيك 3×3",
                    onClick = { viewModel.setInfinityMode(false) },
                    palette = if (!state.isInfinityMode) ArcadeButtonPalette.PURPLE else ArcadeButtonPalette.SLATE,
                    fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadeLabelButton(
                    text = "وضع اللانهاية",
                    emoji = "♾️",
                    onClick = { viewModel.setInfinityMode(true) },
                    palette = if (state.isInfinityMode) ArcadeButtonPalette.CYAN else ArcadeButtonPalette.SLATE,
                    fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadeLabelButton(
                    text = "تصفير النتيجة",
                    icon = Icons.Default.Refresh,
                    onClick = { viewModel.resetScores() },
                    palette = ArcadeButtonPalette.CORAL,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("xo_reset_scores_button")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeLabelButton(
                    text = "كلاسيك",
                    onClick = { viewModel.setInfinityMode(false) },
                    palette = if (!state.isInfinityMode) ArcadeButtonPalette.PURPLE else ArcadeButtonPalette.SLATE,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ArcadeLabelButton(
                    text = "لانهاية",
                    emoji = "♾️",
                    onClick = { viewModel.setInfinityMode(true) },
                    palette = if (state.isInfinityMode) ArcadeButtonPalette.CYAN else ArcadeButtonPalette.SLATE,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ArcadeLabelButton(
                    text = "تصفير",
                    icon = Icons.Default.Refresh,
                    onClick = { viewModel.resetScores() },
                    palette = ArcadeButtonPalette.CORAL,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("xo_reset_scores_button")
                )
            }
        }
    }

    val scoreboard: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val p0 = state.seats.getOrNull(0)
                val p1 = state.seats.getOrNull(1)
                if (p0 != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        CartoonAvatar(p0.avatar, p0.color, size = 26.dp, isActive = state.currentTurn == 0)
                        Text("${state.scores[0]}", fontWeight = FontWeight.Bold, color = NeonMagenta, fontSize = 16.sp)
                    }
                }
                Text(
                    text = if (state.winStreak >= 2) "🔥 ×${state.winStreak}" else "تعادل: ${state.scores[2]}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (state.winStreak >= 2) FontWeight.Bold else FontWeight.Normal,
                    color = if (state.winStreak >= 2) WarmGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (p1 != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${state.scores[1]}", fontWeight = FontWeight.Bold, color = ElectricTeal, fontSize = 16.sp)
                        CartoonAvatar(p1.avatar, p1.color, size = 26.dp, isActive = state.currentTurn == 1)
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val activeSeat = state.seats.getOrNull(state.currentTurn)

        val boardBox: @Composable () -> Unit = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (r in 0..2) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (c in 0..2) {
                                    val idx = r * 3 + c
                                    val mark = state.board[idx]
                                    val isWinningCell = state.winLine?.contains(idx) == true
                                    val willFade = state.isInfinityMode && (
                                        (mark == "X" && state.xQueue.size >= 3 && state.xQueue.first() == idx && state.currentTurn == 0) ||
                                            (mark == "O" && state.oQueue.size >= 3 && state.oQueue.first() == idx && state.currentTurn == 1)
                                        )
                                    val markScale by animateFloatAsState(
                                        targetValue = if (mark.isNotEmpty()) 1f else 0.1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "xo_scale_$idx"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isWinningCell) WarmGold.copy(alpha = 0.35f)
                                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                            )
                                            .border(
                                                BorderStroke(
                                                    2.dp,
                                                    if (isWinningCell) WarmGold
                                                    else Color(0xFF9333EA).copy(alpha = 0.45f)
                                                ),
                                                RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.playCell(idx)
                                            }
                                            .testTag("xo_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (mark.isNotEmpty()) {
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxSize(0.62f)
                                                    .scale(markScale)
                                                    .alpha(if (willFade) 0.4f else 1f)
                                            ) {
                                                val w = size.width
                                                val h = size.height
                                                if (mark == "X") {
                                                    drawLine(NeonMagenta, Offset(0f, 0f), Offset(w, h), strokeWidth = w * 0.16f, cap = StrokeCap.Round)
                                                    drawLine(NeonMagenta, Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.16f, cap = StrokeCap.Round)
                                                } else {
                                                    drawCircle(
                                                        color = ElectricTeal,
                                                        radius = w * 0.42f,
                                                        style = Stroke(width = w * 0.16f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val wl = state.winLine
                    if (wl != null && wl.size == 3) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val first = wl.first()
                            val last = wl.last()
                            val r1 = first / 3; val c1 = first % 3
                            val r2 = last / 3; val c2 = last % 3
                            val cellW = size.width / 3f
                            val cellH = size.height / 3f
                            val start = Offset((c1 + 0.5f) * cellW, (r1 + 0.5f) * cellH)
                            val end = Offset((c2 + 0.5f) * cellW, (r2 + 0.5f) * cellH)
                            drawLine(Color(0xFFA855F7).copy(alpha = 0.55f), start, end, strokeWidth = 28f, cap = StrokeCap.Round)
                            drawLine(WarmGold, start, end, strokeWidth = 14f, cap = StrokeCap.Round)
                            drawLine(Color.White, start, end, strokeWidth = 5f, cap = StrokeCap.Round)
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    boardBox()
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
                            title = GameType.XO.titleAr,
                            rulesText = GameType.XO.rulesAr,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onBack = onBack,
                            onToggleOrientation = { activity?.toggleLandscapePortrait(true) },
                            compact = true
                        )
                        scoreboard()
                        modeButtons(true)
                    }
                    Text(
                        text = if (state.isInfinityMode) {
                            "دور ${activeSeat?.name ?: ""}\nالقطعة الشفافة ستختفي قريباً!"
                        } else {
                            "دور ${activeSeat?.name ?: ""}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GameTopBar(
                    title = GameType.XO.titleAr,
                    rulesText = GameType.XO.rulesAr,
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    onBack = onBack,
                    onToggleOrientation = { activity?.toggleLandscapePortrait(false) }
                )
                modeButtons(false)
                scoreboard()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    boardBox()
                }
                Text(
                    text = if (state.isInfinityMode) {
                        "دور ${activeSeat?.name ?: ""} · القطعة الشفافة ستختفي في الحركة القادمة!"
                    } else {
                        "دور ${activeSeat?.name ?: ""}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }

        if (state.roundWinner != null || state.isDraw) {
            val title = if (state.isDraw) {
                "تعادل! 🤝"
            } else {
                val winner = state.seats[state.roundWinner!!]
                if (winner.name == "أنت") "كسبت الجولة! 🎉" else "${winner.name} كسب!"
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
