package com.example.games.snakes

import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundEngine
import com.example.model.DiceSkin
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.PlayerSeat
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.DiceMascotControlBar
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockScreenOrientation
import com.example.ui.components.VictoryOverlay
import com.example.ui.components.findActivity
import com.example.ui.components.toggleLandscapePortrait
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val LADDERS = mapOf(
    1 to 38, 4 to 14, 9 to 31, 21 to 42, 28 to 84,
    36 to 44, 51 to 67, 71 to 91, 80 to 100
)

private fun snakesForDifficulty(diff: Difficulty): Map<Int, Int> = buildMap {
    putAll(mapOf(16 to 6, 47 to 26, 49 to 11, 56 to 53, 62 to 19))
    if (diff != Difficulty.EASY) {
        putAll(mapOf(64 to 60, 87 to 24, 93 to 73, 95 to 75, 98 to 78))
    }
    if (diff == Difficulty.HARD) {
        putAll(mapOf(69 to 33, 76 to 40, 90 to 55))
    }
}

private val BOOST_TILES = setOf(12, 34, 58, 74)
private val SHIELD_TILES = setOf(18, 41, 66)

private fun cellCenterNorm(n: Int): Pair<Float, Float> {
    val idx = (n - 1).coerceIn(0, 99)
    val r = idx / 10
    val c = if (r % 2 == 1) 9 - (idx % 10) else idx % 10
    return (c * 0.1f + 0.05f) to ((9 - r) * 0.1f + 0.05f)
}

data class SnakesUiState(
    val seats: List<PlayerSeat> = emptyList(),
    val positions: List<Int> = emptyList(),
    val shields: List<Boolean> = emptyList(),
    val snakes: Map<Int, Int> = emptyMap(),
    val currentTurn: Int = 0,
    val diceValue: Int = 1,
    val isRolling: Boolean = false,
    val awaitingRoll: Boolean = true,
    val message: String = "ارمي النرد واطلع للـ 100!",
    val winnerIndex: Int? = null
)

class SnakesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SnakesUiState())
    val uiState: StateFlow<SnakesUiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = SnakesUiState(
            seats = seats,
            positions = List(seats.size) { 0 },
            shields = List(seats.size) { false },
            snakes = snakesForDifficulty(diff),
            message = "${seats.first().name}: ارمي النرد!"
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun rollDice() {
        val s = _uiState.value
        if (!s.awaitingRoll || s.isRolling || s.winnerIndex != null) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        performRoll(gameToken)
    }

    private fun performRoll(token: Int) {
        viewModelScope.launch {
            if (token != gameToken) return@launch
            val turn = _uiState.value.currentTurn
            val seat = _uiState.value.seats[turn]
            val fast = seat.isCpu

            _uiState.update { it.copy(awaitingRoll = false, isRolling = true) }
            val rolled = Random.nextInt(1, 7)
            repeat(if (fast) 6 else 10) {
                if (token != gameToken) return@launch
                _uiState.update { it.copy(diceValue = Random.nextInt(1, 7)) }
                SoundEngine.playDiceTick()
                delay(if (fast) 45L else 65L)
            }
            if (token != gameToken) return@launch
            _uiState.update { it.copy(diceValue = rolled, isRolling = false) }
            SoundEngine.playDiceLand()
            delay(180L)

            var curPos = _uiState.value.positions[turn]
            if (curPos + rolled <= 100) {
                for (step in 1..rolled) {
                    if (token != gameToken) return@launch
                    curPos++
                    updatePos(turn, curPos)
                    SoundEngine.playStep()
                    delay(if (fast) 90L else 140L)
                }
            } else {
                // Bounce back from 100 for exciting finish!
                val over = (curPos + rolled) - 100
                for (step in 1..(100 - curPos)) {
                    if (token != gameToken) return@launch
                    curPos++
                    updatePos(turn, curPos)
                    SoundEngine.playStep()
                    delay(100L)
                }
                for (back in 1..over) {
                    if (token != gameToken) return@launch
                    curPos--
                    updatePos(turn, curPos)
                    SoundEngine.playStep()
                    delay(100L)
                }
            }

            if (token != gameToken) return@launch
            var extraMsg = ""

            // Special power tiles
            if (curPos in SHIELD_TILES && !_uiState.value.shields[turn]) {
                _uiState.update { s ->
                    val sh = s.shields.toMutableList()
                    sh[turn] = true
                    s.copy(shields = sh)
                }
                SoundEngine.playBuild()
                extraMsg = "🛡️ ${seat.name} حصل على درع حماية من الثعابين!"
            } else if (curPos in BOOST_TILES && curPos + 3 <= 100) {
                curPos += 3
                updatePos(turn, curPos)
                SoundEngine.playLadder()
                extraMsg = "⚡ دفعة سرعة! +3 خطوات للأمام!"
                delay(300L)
            }

            // Ladders & Snakes
            val ladderTo = LADDERS[curPos]
            val snakeTo = _uiState.value.snakes[curPos]
            if (ladderTo != null) {
                delay(220L)
                curPos = ladderTo
                updatePos(turn, curPos)
                SoundEngine.playLadder()
                extraMsg = "🪜 سلم! ${seat.name} طلع لمربع $curPos!"
                delay(320L)
            } else if (snakeTo != null) {
                if (_uiState.value.shields[turn]) {
                    _uiState.update { s ->
                        val sh = s.shields.toMutableList()
                        sh[turn] = false
                        s.copy(shields = sh)
                    }
                    SoundEngine.playBuild()
                    extraMsg = "🛡️ الدرع صدّ الثعبان!"
                    delay(320L)
                } else {
                    delay(220L)
                    curPos = snakeTo
                    updatePos(turn, curPos)
                    SoundEngine.playSnake()
                    extraMsg = "🐍 ثعبان! ${seat.name} نزل لمربع $curPos"
                    delay(320L)
                }
            }

            if (curPos == 100) {
                SoundEngine.playWinFanfare()
                onWinRecorded?.invoke()
                _uiState.update {
                    it.copy(
                        winnerIndex = turn,
                        message = "${seat.name} وصل للـ 100!"
                    )
                }
                return@launch
            }

            if (rolled == 6) {
                _uiState.update {
                    it.copy(
                        awaitingRoll = true,
                        message = (if (extraMsg.isNotEmpty()) "$extraMsg · " else "") + "طلع 6! رمية إضافية"
                    )
                }
                scheduleCpuIfNeeded(token)
            } else {
                val next = (turn + 1) % _uiState.value.seats.size
                _uiState.update {
                    it.copy(
                        currentTurn = next,
                        awaitingRoll = true,
                        message = if (extraMsg.isNotEmpty()) "$extraMsg · دور ${it.seats[next].name}" else "دور ${it.seats[next].name}"
                    )
                }
                scheduleCpuIfNeeded(token)
            }
        }
    }

    private fun updatePos(turn: Int, pos: Int) {
        _uiState.update { s ->
            val p = s.positions.toMutableList()
            p[turn] = pos
            s.copy(positions = p)
        }
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || !s.awaitingRoll) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (!seat.isCpu) return
        viewModelScope.launch {
            delay(380L)
            if (token != gameToken) return@launch
            performRoll(token)
        }
    }
}

@Composable
fun SnakesScreen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    diceSkin: DiceSkin,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: SnakesViewModel = viewModel()
) {
    BackHandler(onBack = onBack)
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalContext.current.findActivity()
    val maxPos = state.positions.maxOrNull() ?: 0

    val progressPills: @Composable (Boolean) -> Unit = { stacked ->
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.seats.forEachIndexed { idx, seat ->
                    val pos = state.positions.getOrNull(idx) ?: 0
                    val hasShield = state.shields.getOrNull(idx) == true
                    val isLeader = pos > 0 && pos == maxPos && state.seats.size > 1
                    val isActive = idx == state.currentTurn
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) seat.color.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = if (isActive) {
                            androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFACC15))
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CartoonAvatar(avatar = seat.avatar, color = seat.color, size = 22.dp)
                                Text(seat.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(
                                text = (if (isLeader) "👑 " else "") + (if (hasShield) "🛡️ " else "") + "$pos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = seat.color
                            )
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
                    val pos = state.positions.getOrNull(idx) ?: 0
                    val hasShield = state.shields.getOrNull(idx) == true
                    val isLeader = pos > 0 && pos == maxPos && state.seats.size > 1
                    val isActive = idx == state.currentTurn
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) seat.color.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.68f),
                        border = if (isActive) {
                            androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFACC15))
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CartoonAvatar(avatar = seat.avatar, color = seat.color, size = 20.dp)
                            Text(
                                text = (if (isLeader) "👑" else "") + (if (hasShield) "🛡️" else "") + "$pos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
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

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SnakesBoardView(state = state)
                }
                Column(
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 300.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameTopBar(
                            title = GameType.SNAKES.titleAr,
                            rulesText = GameType.SNAKES.rulesAr,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onBack = onBack,
                            onToggleOrientation = { activity?.toggleLandscapePortrait(true) },
                            compact = true
                        )
                        progressPills(true)
                    }
                    DiceMascotControlBar(
                        message = state.message,
                        activeSeat = state.seats.getOrNull(state.currentTurn),
                        diceValues = listOf(state.diceValue),
                        diceSkin = diceSkin,
                        isRolling = state.isRolling,
                        stacked = true,
                        canRoll = state.awaitingRoll && state.seats.getOrNull(state.currentTurn)?.isCpu == false,
                        onRoll = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.rollDice()
                        }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameTopBar(
                    title = GameType.SNAKES.titleAr,
                    rulesText = GameType.SNAKES.rulesAr,
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    onBack = onBack,
                    onToggleOrientation = { activity?.toggleLandscapePortrait(false) }
                )

                progressPills(false)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SnakesBoardView(state = state)
                }

                DiceMascotControlBar(
                    message = state.message,
                    activeSeat = state.seats.getOrNull(state.currentTurn),
                    diceValues = listOf(state.diceValue),
                    diceSkin = diceSkin,
                    isRolling = state.isRolling,
                    canRoll = state.awaitingRoll && state.seats.getOrNull(state.currentTurn)?.isCpu == false,
                    onRoll = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.rollDice()
                    }
                )
            }
        }

        state.winnerIndex?.let { wIdx ->
            val winner = state.seats[wIdx]
            VictoryOverlay(
                winnerTitle = if (winner.name == "أنت") "وصلت الـ 100 وكسبت! 🎉" else "${winner.name} وصل الـ 100!",
                onPlayAgain = { viewModel.startNewGame(seats, difficulty, onWinRecorded) },
                onExit = onBack
            )
        }
    }
}

@Composable
private fun SnakesBoardView(state: SnakesUiState) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .border(6.dp, Color(0xFF6D28D9), RoundedCornerShape(16.dp))
        ) {
            val boardSize = maxWidth
            val cell = boardSize / 10f

            // 10x10 Grid
            for (r in 9 downTo 0) {
                for (c in 0..9) {
                    val n = if (r % 2 == 1) r * 10 + (10 - c) else r * 10 + c + 1
                    val visualRow = 9 - r
                    val bg = when {
                        n == 1 -> Color(0xFFFDE047)
                        n == 100 -> Color(0xFF4ADE80)
                        n in BOOST_TILES -> Color(0xFF7DD3FC)
                        n in SHIELD_TILES -> Color(0xFFD8B4FE)
                        (r + c) % 2 == 1 -> Color(0xFFC4B5FD)
                        else -> Color(0xFFF5F3FF)
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = cell * c, y = cell * visualRow)
                            .size(cell)
                            .background(bg)
                            .padding(2.dp)
                    ) {
                        val label = when {
                            n == 1 -> "ابدأ"
                            n == 100 -> "🏆"
                            n in BOOST_TILES -> "⚡$n"
                            n in SHIELD_TILES -> "🛡️$n"
                            else -> "$n"
                        }
                        Text(
                            text = label,
                            fontSize = (cell.value * 0.23f).coerceIn(7f, 11f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155)
                        )
                    }
                }
            }

            // Custom Canvas for Ladders & Snakes
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Ladders
                LADDERS.forEach { (from, to) ->
                    val (x1n, y1n) = cellCenterNorm(from)
                    val (x2n, y2n) = cellCenterNorm(to)
                    val x1 = x1n * w
                    val y1 = y1n * h
                    val x2 = x2n * w
                    val y2 = y2n * h
                    val dx = y2 - y1
                    val dy = x1 - x2
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val ox = dx / len * (w * 0.017f)
                    val oy = dy / len * (w * 0.017f)

                    drawLine(Color(0xFF7A4A1D), Offset(x1 - ox, y1 - oy), Offset(x2 - ox, y2 - oy), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF7A4A1D), Offset(x1 + ox, y1 + oy), Offset(x2 + ox, y2 + oy), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
                    val rungs = (hypot(x2 - x1, y2 - y1) / (w * 0.045f)).toInt().coerceAtLeast(3)
                    for (i in 1 until rungs) {
                        val t = i.toFloat() / rungs
                        val mx = x1 + (x2 - x1) * t
                        val my = y1 + (y2 - y1) * t
                        drawLine(Color(0xFFC98D46), Offset(mx - ox, my - oy), Offset(mx + ox, my + oy), strokeWidth = w * 0.009f, cap = StrokeCap.Round)
                    }
                }

                // Snakes
                val snakeColors = listOf(
                    Color(0xFFE4572E), Color(0xFF2A9D8F), Color(0xFF9B5DE5),
                    Color(0xFFD62839), Color(0xFF3A86FF), Color(0xFF6A994E)
                )
                state.snakes.entries.forEachIndexed { idx, (head, tail) ->
                    val col = snakeColors[idx % snakeColors.size]
                    val sign = if (idx % 2 == 0) 1f else -1f
                    val (x1n, y1n) = cellCenterNorm(head)
                    val (x2n, y2n) = cellCenterNorm(tail)
                    val x1 = x1n * w; val y1 = y1n * h
                    val x2 = x2n * w; val y2 = y2n * h
                    val dx = x2 - x1; val dy = y2 - y1
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val px = -dy / len * (w * 0.07f) * sign
                    val py = dx / len * (w * 0.07f) * sign
                    val c1x = x1 + dx * 0.3f + px; val c1y = y1 + dy * 0.3f + py
                    val c2x = x1 + dx * 0.7f - px; val c2y = y1 + dy * 0.7f - py

                    val path = Path().apply {
                        moveTo(x1, y1)
                        cubicTo(c1x, c1y, c2x, c2y, x2, y2)
                    }
                    drawPath(path, col, style = Stroke(width = w * 0.026f, cap = StrokeCap.Round))
                    drawPath(
                        path,
                        Color.White.copy(alpha = 0.55f),
                        style = Stroke(
                            width = w * 0.01f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.01f, w * 0.022f))
                        )
                    )
                    // Snake head + eyes
                    drawCircle(col, radius = w * 0.024f, center = Offset(x1, y1))
                    val angle = atan2(c1y - y1, c1x - x1)
                    val nx = -sin(angle) * w * 0.01f
                    val ny = cos(angle) * w * 0.01f
                    drawCircle(Color.White, radius = w * 0.006f, center = Offset(x1 + nx, y1 + ny))
                    drawCircle(Color.White, radius = w * 0.006f, center = Offset(x1 - nx, y1 - ny))
                }
            }

            // Player tokens
            val offsets = listOf(-0.18f to -0.15f, 0.18f to -0.15f, -0.18f to 0.18f, 0.18f to 0.18f)
            state.seats.forEachIndexed { idx, seat ->
                val pos = state.positions.getOrNull(idx) ?: 0
                val (nx, ny) = cellCenterNorm(pos.coerceAtLeast(1))
                val (ox, oy) = offsets[idx % offsets.size]
                val tokenSize = cell * 0.72f
                CartoonAvatar(
                    avatar = seat.avatar,
                    color = seat.color,
                    size = tokenSize,
                    isActive = idx == state.currentTurn,
                    modifier = Modifier.offset(
                        x = boardSize * nx + cell * ox - tokenSize / 2,
                        y = boardSize * ny + cell * oy - tokenSize / 2
                    )
                )
            }
        }
    }
}
