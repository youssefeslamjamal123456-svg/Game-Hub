package com.example.games.dots

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.GameTopBar
import com.example.ui.components.VictoryOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

private const val BOXES = 4 // 4x4 boxes = 5x5 dots

data class EdgeKey(val isHorizontal: Boolean, val row: Int, val col: Int)

data class DotsUiState(
    val seats: List<PlayerSeat> = emptyList(),
    val hEdges: List<List<Int>> = List(BOXES + 1) { List(BOXES) { -1 } }, // owner index or -1
    val vEdges: List<List<Int>> = List(BOXES) { List(BOXES + 1) { -1 } },
    val boxOwners: List<List<Int>> = List(BOXES) { List(BOXES) { -1 } },
    val currentTurn: Int = 0,
    val message: String = "وصّل خط بين نقطتين!",
    val winnerIndex: Int? = null,
    val isDraw: Boolean = false
)

class DotsBoxesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DotsUiState())
    val uiState: StateFlow<DotsUiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = DotsUiState(
            seats = seats,
            message = "دور ${seats.first().name}: ارسم خط!"
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun drawEdge(edge: EdgeKey) {
        val s = _uiState.value
        if (s.winnerIndex != null || s.isDraw) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        if (!isEdgeFree(s, edge)) return
        applyEdge(gameToken, edge)
    }

    private fun isEdgeFree(s: DotsUiState, e: EdgeKey): Boolean =
        if (e.isHorizontal) {
            e.row in 0..BOXES && e.col in 0 until BOXES && s.hEdges[e.row][e.col] == -1
        } else {
            e.row in 0 until BOXES && e.col in 0..BOXES && s.vEdges[e.row][e.col] == -1
        }

    private fun applyEdge(token: Int, e: EdgeKey) {
        if (token != gameToken) return
        val s = _uiState.value
        val turn = s.currentTurn
        val h = s.hEdges.map { it.toMutableList() }
        val v = s.vEdges.map { it.toMutableList() }
        val boxes = s.boxOwners.map { it.toMutableList() }

        if (e.isHorizontal) h[e.row][e.col] = turn else v[e.row][e.col] = turn

        var scored = 0
        for (r in 0 until BOXES) {
            for (c in 0 until BOXES) {
                if (boxes[r][c] == -1 && h[r][c] != -1 && h[r + 1][c] != -1 && v[r][c] != -1 && v[r][c + 1] != -1) {
                    boxes[r][c] = turn
                    scored++
                }
            }
        }

        if (scored > 0) SoundEngine.playCoin() else SoundEngine.playStep()

        val allFilled = boxes.all { row -> row.all { it != -1 } }
        if (allFilled) {
            val counts = s.seats.indices.map { idx -> boxes.sumOf { row -> row.count { it == idx } } }
            val maxScore = counts.maxOrNull() ?: 0
            val winners = counts.indices.filter { counts[it] == maxScore }
            SoundEngine.playWinFanfare()
            if (winners.size == 1) {
                val w = winners.first()
                if (!s.seats[w].isCpu) onWinRecorded?.invoke()
                _uiState.update {
                    it.copy(
                        hEdges = h,
                        vEdges = v,
                        boxOwners = boxes,
                        winnerIndex = w,
                        message = "${s.seats[w].name} كسب بـ $maxScore مربع!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        hEdges = h,
                        vEdges = v,
                        boxOwners = boxes,
                        isDraw = true,
                        message = "تعادل بـ $maxScore مربع!"
                    )
                }
            }
            return
        }

        val nextTurn = if (scored > 0) turn else (turn + 1) % s.seats.size
        val msg = if (scored > 0) {
            "${s.seats[turn].name} قفل ${scored} مربع! العب تاني 🔥"
        } else {
            "دور ${s.seats[nextTurn].name}"
        }
        _uiState.update {
            it.copy(
                hEdges = h,
                vEdges = v,
                boxOwners = boxes,
                currentTurn = nextTurn,
                message = msg
            )
        }
        scheduleCpuIfNeeded(token)
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || s.isDraw) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (!seat.isCpu) return
        viewModelScope.launch {
            delay(360L)
            if (token != gameToken) return@launch
            val move = chooseAiEdge(_uiState.value)
            if (move != null) applyEdge(token, move)
        }
    }

    private fun chooseAiEdge(s: DotsUiState): EdgeKey? {
        val free = buildList {
            for (r in 0..BOXES) for (c in 0 until BOXES) if (s.hEdges[r][c] == -1) add(EdgeKey(true, r, c))
            for (r in 0 until BOXES) for (c in 0..BOXES) if (s.vEdges[r][c] == -1) add(EdgeKey(false, r, c))
        }
        if (free.isEmpty()) return null
        if (difficulty == Difficulty.EASY) return free.random()

        // 1. Complete any box with 3 sides drawn
        val completing = free.filter { closesBox(s, it) }
        if (completing.isNotEmpty()) return completing.random()

        if (difficulty == Difficulty.MEDIUM && Random.nextInt(3) == 0) return free.random()

        // 2. Prefer edges that do NOT give opponent a 3-sided box
        val safe = free.filter { !createsThirdSide(s, it) }
        return if (safe.isNotEmpty()) safe.random() else free.random()
    }

    private fun boxEdgeCount(s: DotsUiState, r: Int, c: Int): Int {
        var cnt = 0
        if (s.hEdges[r][c] != -1) cnt++
        if (s.hEdges[r + 1][c] != -1) cnt++
        if (s.vEdges[r][c] != -1) cnt++
        if (s.vEdges[r][c + 1] != -1) cnt++
        return cnt
    }

    private fun adjacentBoxes(e: EdgeKey): List<Pair<Int, Int>> =
        if (e.isHorizontal) {
            listOfNotNull(
                if (e.row > 0) (e.row - 1) to e.col else null,
                if (e.row < BOXES) e.row to e.col else null
            )
        } else {
            listOfNotNull(
                if (e.col > 0) e.row to (e.col - 1) else null,
                if (e.col < BOXES) e.row to e.col else null
            )
        }

    private fun closesBox(s: DotsUiState, e: EdgeKey): Boolean =
        adjacentBoxes(e).any { (r, c) -> boxEdgeCount(s, r, c) == 3 }

    private fun createsThirdSide(s: DotsUiState, e: EdgeKey): Boolean =
        adjacentBoxes(e).any { (r, c) -> boxEdgeCount(s, r, c) == 2 }
}

@Composable
fun DotsBoxesScreen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: DotsBoxesViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GameTopBar(
                title = GameType.DOTS_BOXES.titleAr,
                rulesText = GameType.DOTS_BOXES.rulesAr,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onBack = onBack
            )

            // Player score cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.seats.forEachIndexed { idx, seat ->
                    val score = state.boxOwners.sumOf { row -> row.count { it == idx } }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (idx == state.currentTurn) seat.color.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = if (idx == state.currentTurn) {
                            androidx.compose.foundation.BorderStroke(2.dp, seat.color)
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CartoonAvatar(seat.avatar, seat.color, size = 24.dp, isActive = idx == state.currentTurn)
                            Text(
                                text = "$score",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = seat.color
                            )
                        }
                    }
                }
            }

            // Interactive Canvas Dots & Boxes Board
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF17123B))
                            .border(3.dp, Color(0x55FFFFFF), RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("dots_boxes_canvas")
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        val pad = size.width * 0.08f
                                        val span = size.width - pad * 2f
                                        val step = span / BOXES
                                        var bestEdge: EdgeKey? = null
                                        var bestDist = step * 0.42f

                                        for (r in 0..BOXES) {
                                            for (c in 0 until BOXES) {
                                                val mx = pad + (c + 0.5f) * step
                                                val my = pad + r * step
                                                val d = kotlin.math.hypot(offset.x - mx, offset.y - my)
                                                if (d < bestDist && abs(offset.y - my) < step * 0.35f) {
                                                    bestDist = d
                                                    bestEdge = EdgeKey(true, r, c)
                                                }
                                            }
                                        }
                                        for (r in 0 until BOXES) {
                                            for (c in 0..BOXES) {
                                                val mx = pad + c * step
                                                val my = pad + (r + 0.5f) * step
                                                val d = kotlin.math.hypot(offset.x - mx, offset.y - my)
                                                if (d < bestDist && abs(offset.x - mx) < step * 0.35f) {
                                                    bestDist = d
                                                    bestEdge = EdgeKey(false, r, c)
                                                }
                                            }
                                        }
                                        bestEdge?.let {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.drawEdge(it)
                                        }
                                    }
                                }
                        ) {
                            val pad = size.width * 0.08f
                            val span = size.width - pad * 2f
                            val step = span / BOXES

                            // Filled boxes
                            for (r in 0 until BOXES) {
                                for (c in 0 until BOXES) {
                                    val owner = state.boxOwners[r][c]
                                    if (owner >= 0) {
                                        drawRect(
                                            color = state.seats[owner].color.copy(alpha = 0.42f),
                                            topLeft = Offset(pad + c * step + 6f, pad + r * step + 6f),
                                            size = Size(step - 12f, step - 12f)
                                        )
                                    }
                                }
                            }

                            // Horizontal edges
                            for (r in 0..BOXES) {
                                for (c in 0 until BOXES) {
                                    val owner = state.hEdges[r][c]
                                    val start = Offset(pad + c * step, pad + r * step)
                                    val end = Offset(pad + (c + 1) * step, pad + r * step)
                                    drawLine(
                                        color = if (owner >= 0) state.seats[owner].color else Color(0x28FFFFFF),
                                        start = start,
                                        end = end,
                                        strokeWidth = if (owner >= 0) 13f else 6f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }

                            // Vertical edges
                            for (r in 0 until BOXES) {
                                for (c in 0..BOXES) {
                                    val owner = state.vEdges[r][c]
                                    val start = Offset(pad + c * step, pad + r * step)
                                    val end = Offset(pad + c * step, pad + (r + 1) * step)
                                    drawLine(
                                        color = if (owner >= 0) state.seats[owner].color else Color(0x28FFFFFF),
                                        start = start,
                                        end = end,
                                        strokeWidth = if (owner >= 0) 13f else 6f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }

                            // Corner dots
                            for (r in 0..BOXES) {
                                for (c in 0..BOXES) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = 12f,
                                        center = Offset(pad + c * step, pad + r * step)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = state.message,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (state.winnerIndex != null || state.isDraw) {
            val title = if (state.isDraw) {
                "تعادل في المربعات! 🤝"
            } else {
                val winner = state.seats[state.winnerIndex!!]
                if (winner.name == "أنت") "كسبت النقاط والمربعات! 🎉" else "${winner.name} كسب!"
            }
            VictoryOverlay(
                winnerTitle = title,
                subtitle = state.message,
                onPlayAgain = { viewModel.startNewGame(seats, difficulty, onWinRecorded) },
                onExit = onBack
            )
        }
    }
}
