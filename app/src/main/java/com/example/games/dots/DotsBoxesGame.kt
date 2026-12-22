package com.example.games.dots

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

data class EdgeKey(val isHorizontal: Boolean, val row: Int, val col: Int)

data class DotsUiState(
    val seats: List<PlayerSeat> = emptyList(),
    val gridSize: Int = 4,
    val hEdges: List<List<Int>> = List(5) { List(4) { -1 } }, // owner index or -1
    val vEdges: List<List<Int>> = List(4) { List(5) { -1 } },
    val boxOwners: List<List<Int>> = List(4) { List(4) { -1 } },
    val lastEdge: EdgeKey? = null,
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

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit, gridSize: Int = _uiState.value.gridSize) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = DotsUiState(
            seats = seats,
            gridSize = gridSize,
            hEdges = List(gridSize + 1) { List(gridSize) { -1 } },
            vEdges = List(gridSize) { List(gridSize + 1) { -1 } },
            boxOwners = List(gridSize) { List(gridSize) { -1 } },
            message = "دور ${seats.first().name}: ارسم خط!"
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun setGridSize(size: Int) {
        val s = _uiState.value
        if (s.gridSize == size || s.seats.isEmpty()) return
        startNewGame(s.seats, difficulty, onWinRecorded ?: {}, gridSize = size)
    }

    fun restart() {
        val s = _uiState.value
        if (s.seats.isEmpty()) return
        startNewGame(s.seats, difficulty, onWinRecorded ?: {}, gridSize = s.gridSize)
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
            e.row in 0..s.gridSize && e.col in 0 until s.gridSize && s.hEdges[e.row][e.col] == -1
        } else {
            e.row in 0 until s.gridSize && e.col in 0..s.gridSize && s.vEdges[e.row][e.col] == -1
        }

    private fun applyEdge(token: Int, e: EdgeKey) {
        if (token != gameToken) return
        val s = _uiState.value
        val n = s.gridSize
        val turn = s.currentTurn
        val h = s.hEdges.map { it.toMutableList() }
        val v = s.vEdges.map { it.toMutableList() }
        val boxes = s.boxOwners.map { it.toMutableList() }

        if (e.isHorizontal) h[e.row][e.col] = turn else v[e.row][e.col] = turn

        var scored = 0
        for (r in 0 until n) {
            for (c in 0 until n) {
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
                        lastEdge = e,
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
                        lastEdge = e,
                        isDraw = true,
                        message = "تعادل بـ $maxScore مربع!"
                    )
                }
            }
            return
        }

        val nextTurn = if (scored > 0) turn else (turn + 1) % s.seats.size
        val msg = if (scored > 0) {
            "${s.seats[turn].name} قفل $scored مربع! العب تاني 🔥"
        } else {
            "دور ${s.seats[nextTurn].name}"
        }
        _uiState.update {
            it.copy(
                hEdges = h,
                vEdges = v,
                boxOwners = boxes,
                lastEdge = e,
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
        val n = s.gridSize
        val free = buildList {
            for (r in 0..n) for (c in 0 until n) if (s.hEdges[r][c] == -1) add(EdgeKey(true, r, c))
            for (r in 0 until n) for (c in 0..n) if (s.vEdges[r][c] == -1) add(EdgeKey(false, r, c))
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

    private fun adjacentBoxes(n: Int, e: EdgeKey): List<Pair<Int, Int>> =
        if (e.isHorizontal) {
            listOfNotNull(
                if (e.row > 0) (e.row - 1) to e.col else null,
                if (e.row < n) e.row to e.col else null
            )
        } else {
            listOfNotNull(
                if (e.col > 0) e.row to (e.col - 1) else null,
                if (e.col < n) e.row to e.col else null
            )
        }

    private fun closesBox(s: DotsUiState, e: EdgeKey): Boolean =
        adjacentBoxes(s.gridSize, e).any { (r, c) -> boxEdgeCount(s, r, c) == 3 }

    private fun createsThirdSide(s: DotsUiState, e: EdgeKey): Boolean =
        adjacentBoxes(s.gridSize, e).any { (r, c) -> boxEdgeCount(s, r, c) == 2 }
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
    val activity = LocalContext.current.findActivity()

    val controlsBar: @Composable (Boolean) -> Unit = { stacked ->
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ArcadeLabelButton(
                    text = "3×3 سريع",
                    onClick = { viewModel.setGridSize(3) },
                    palette = if (state.gridSize == 3) ArcadeButtonPalette.CYAN else ArcadeButtonPalette.SLATE,
                    fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadeLabelButton(
                    text = "4×4 قياسي",
                    onClick = { viewModel.setGridSize(4) },
                    palette = if (state.gridSize == 4) ArcadeButtonPalette.EMERALD else ArcadeButtonPalette.SLATE,
                    fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadeLabelButton(
                    text = "إعادة اللعب",
                    icon = Icons.Default.Refresh,
                    onClick = { viewModel.restart() },
                    palette = ArcadeButtonPalette.CORAL,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dots_restart_button")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArcadeLabelButton(
                    text = "3×3 سريع",
                    onClick = { viewModel.setGridSize(3) },
                    palette = if (state.gridSize == 3) ArcadeButtonPalette.CYAN else ArcadeButtonPalette.SLATE,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ArcadeLabelButton(
                    text = "4×4 قياسي",
                    onClick = { viewModel.setGridSize(4) },
                    palette = if (state.gridSize == 4) ArcadeButtonPalette.EMERALD else ArcadeButtonPalette.SLATE,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ArcadeLabelButton(
                    text = "إعادة",
                    icon = Icons.Default.Refresh,
                    onClick = { viewModel.restart() },
                    palette = ArcadeButtonPalette.CORAL,
                    fontSize = 14.sp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("dots_restart_button")
                )
            }
        }
    }

    val scoreCards: @Composable (Boolean) -> Unit = { stacked ->
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.seats.forEachIndexed { idx, seat ->
                    val score = state.boxOwners.sumOf { row -> row.count { it == idx } }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (idx == state.currentTurn) seat.color.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = if (idx == state.currentTurn) {
                            androidx.compose.foundation.BorderStroke(2.dp, seat.color)
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CartoonAvatar(seat.avatar, seat.color, size = 22.dp, isActive = idx == state.currentTurn)
                                Text(seat.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("$score", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = seat.color)
                        }
                    }
                }
            }
        } else {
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
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val n = state.gridSize
        val textMeasurer = rememberTextMeasurer()

        val boardCard: @Composable () -> Unit = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF1E0B42))
                        .border(3.5.dp, Color(0xFFA855F7), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("dots_boxes_canvas")
                            .pointerInput(n) {
                                detectTapGestures { offset ->
                                    val pad = size.width * 0.08f
                                    val span = size.width - pad * 2f
                                    val step = span / n
                                    var bestEdge: EdgeKey? = null
                                    var bestDist = step * 0.42f

                                    for (r in 0..n) {
                                        for (c in 0 until n) {
                                            val mx = pad + (c + 0.5f) * step
                                            val my = pad + r * step
                                            val d = kotlin.math.hypot(offset.x - mx, offset.y - my)
                                            if (d < bestDist && abs(offset.y - my) < step * 0.35f) {
                                                bestDist = d
                                                bestEdge = EdgeKey(true, r, c)
                                            }
                                        }
                                    }
                                    for (r in 0 until n) {
                                        for (c in 0..n) {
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
                        val step = span / n

                        for (r in 0 until n) {
                            for (c in 0 until n) {
                                val owner = state.boxOwners[r][c]
                                if (owner >= 0) {
                                    val seat = state.seats[owner]
                                    val left = pad + c * step
                                    val top = pad + r * step
                                    drawRect(
                                        color = seat.color.copy(alpha = 0.42f),
                                        topLeft = Offset(left + 6f, top + 6f),
                                        size = Size(step - 12f, step - 12f)
                                    )
                                    val center = Offset(left + step * 0.5f, top + step * 0.5f)
                                    drawCircle(
                                        color = seat.color.copy(alpha = 0.85f),
                                        radius = step * 0.22f,
                                        center = center
                                    )
                                    val initial = seat.name.firstOrNull()?.toString() ?: "★"
                                    val measured = textMeasurer.measure(
                                        text = initial,
                                        style = TextStyle(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            center.x - measured.size.width / 2f,
                                            center.y - measured.size.height / 2f
                                        )
                                    )
                                }
                            }
                        }

                        for (r in 0..n) {
                            for (c in 0 until n) {
                                val owner = state.hEdges[r][c]
                                val isLast = state.lastEdge == EdgeKey(true, r, c)
                                val start = Offset(pad + c * step, pad + r * step)
                                val end = Offset(pad + (c + 1) * step, pad + r * step)
                                if (isLast) {
                                    drawLine(Color.White.copy(alpha = 0.55f), start, end, strokeWidth = 24f, cap = StrokeCap.Round)
                                }
                                drawLine(
                                    color = if (owner >= 0) state.seats[owner].color else Color(0x33C084FC),
                                    start = start, end = end,
                                    strokeWidth = if (owner >= 0) 13f else 6f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        for (r in 0 until n) {
                            for (c in 0..n) {
                                val owner = state.vEdges[r][c]
                                val isLast = state.lastEdge == EdgeKey(false, r, c)
                                val start = Offset(pad + c * step, pad + r * step)
                                val end = Offset(pad + c * step, pad + (r + 1) * step)
                                if (isLast) {
                                    drawLine(Color.White.copy(alpha = 0.55f), start, end, strokeWidth = 24f, cap = StrokeCap.Round)
                                }
                                drawLine(
                                    color = if (owner >= 0) state.seats[owner].color else Color(0x33C084FC),
                                    start = start, end = end,
                                    strokeWidth = if (owner >= 0) 13f else 6f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        for (r in 0..n) {
                            for (c in 0..n) {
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
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    boardCard()
                }
                Column(
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 280.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameTopBar(
                            title = GameType.DOTS_BOXES.titleAr,
                            rulesText = GameType.DOTS_BOXES.rulesAr,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onBack = onBack,
                            onToggleOrientation = { activity?.toggleLandscapePortrait(true) },
                            compact = true
                        )
                        scoreCards(true)
                        controlsBar(true)
                    }
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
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
                    title = GameType.DOTS_BOXES.titleAr,
                    rulesText = GameType.DOTS_BOXES.rulesAr,
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    onBack = onBack,
                    onToggleOrientation = { activity?.toggleLandscapePortrait(false) }
                )
                controlsBar(false)
                scoreCards(false)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    boardCard()
                }
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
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
