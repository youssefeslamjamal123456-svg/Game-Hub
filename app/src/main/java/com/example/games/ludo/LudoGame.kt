package com.example.games.ludo

import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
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
import com.example.model.DiceSkin
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.LudoBoardSkin
import com.example.model.LudoPieceStyle
import com.example.model.PlayerSeat
import com.example.ui.components.ArcadeButtonPalette
import com.example.ui.components.ArcadeLabelButton
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.DiceMascotControlBar
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockScreenOrientation
import com.example.ui.components.VictoryOverlay
import com.example.ui.components.findActivity
import com.example.ui.components.toggleLandscapePortrait
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.PlayerColors
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class LudoCorner(
    val startTrackIdx: Int,
    val yardOriginRow: Float,
    val yardOriginCol: Float,
    val yardSpots: List<Pair<Float, Float>>,
    val homeLane: (Int) -> Pair<Int, Int>,
    val centerTriangle: List<Pair<Float, Float>>
)

private val LUDO_TRACK: List<Pair<Int, Int>> = buildList {
    for (c in 1..5) add(6 to c)
    for (r in 5 downTo 0) add(r to 6)
    add(0 to 7); add(0 to 8)
    for (r in 1..5) add(r to 8)
    for (c in 9..14) add(6 to c)
    add(7 to 14); add(8 to 14)
    for (c in 13 downTo 9) add(8 to c)
    for (r in 9..14) add(r to 8)
    add(14 to 7); add(14 to 6)
    for (r in 13 downTo 9) add(r to 6)
    for (c in 5 downTo 0) add(8 to c)
    add(7 to 0); add(6 to 0)
}

private val LUDO_SAFE_TRACK = setOf(0, 8, 13, 21, 26, 34, 39, 47)

private val LUDO_CORNERS = listOf(
    LudoCorner(
        startTrackIdx = 0,
        yardOriginRow = 0f,
        yardOriginCol = 0f,
        yardSpots = listOf(1.5f to 1.5f, 1.5f to 3.5f, 3.5f to 1.5f, 3.5f to 3.5f),
        homeLane = { k -> 7 to (1 + k) },
        centerTriangle = listOf(6f to 6f, 6f to 9f, 7.5f to 7.5f)
    ),
    LudoCorner(
        startTrackIdx = 13,
        yardOriginRow = 0f,
        yardOriginCol = 9f,
        yardSpots = listOf(1.5f to 10.5f, 1.5f to 12.5f, 3.5f to 10.5f, 3.5f to 12.5f),
        homeLane = { k -> (1 + k) to 7 },
        centerTriangle = listOf(6f to 6f, 9f to 6f, 7.5f to 7.5f)
    ),
    LudoCorner(
        startTrackIdx = 26,
        yardOriginRow = 9f,
        yardOriginCol = 9f,
        yardSpots = listOf(10.5f to 10.5f, 10.5f to 12.5f, 12.5f to 10.5f, 12.5f to 12.5f),
        homeLane = { k -> 7 to (13 - k) },
        centerTriangle = listOf(9f to 6f, 9f to 9f, 7.5f to 7.5f)
    ),
    LudoCorner(
        startTrackIdx = 39,
        yardOriginRow = 9f,
        yardOriginCol = 0f,
        yardSpots = listOf(10.5f to 1.5f, 10.5f to 3.5f, 12.5f to 1.5f, 12.5f to 3.5f),
        homeLane = { k -> (13 - k) to 7 },
        centerTriangle = listOf(6f to 9f, 9f to 9f, 7.5f to 7.5f)
    )
)

data class LudoUiState(
    val seats: List<PlayerSeat> = emptyList(),
    val cornerIndices: List<Int> = emptyList(),
    val pieces: List<List<Int>> = emptyList(), // -1 = yard, 0..50 = track, 51..55 = home lane, 56 = home
    val currentTurn: Int = 0,
    val diceValue: Int = 6,
    val isRolling: Boolean = false,
    val awaitingRoll: Boolean = true,
    val movablePieceIds: List<Int> = emptyList(),
    val sixStreak: Int = 0,
    val message: String = "ارمي النرد للبدء!",
    val winnerIndex: Int? = null
)

class LudoViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(LudoUiState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(seats: List<PlayerSeat>, diff: Difficulty, onWin: () -> Unit) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        val corners = if (seats.size == 2) listOf(0, 2) else (0 until seats.size).toList()
        _uiState.value = LudoUiState(
            seats = seats,
            cornerIndices = corners,
            pieces = List(seats.size) { List(4) { -1 } },
            message = "${seats.first().name}: ارمي النرد!"
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun rollDice() {
        val s = _uiState.value
        if (!s.awaitingRoll || s.isRolling || s.movablePieceIds.isNotEmpty() || s.winnerIndex != null) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        performRoll(gameToken)
    }

    fun selectPiece(pieceId: Int) {
        val s = _uiState.value
        if (pieceId !in s.movablePieceIds || s.winnerIndex != null) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (seat.isCpu) return
        _uiState.update { it.copy(movablePieceIds = emptyList()) }
        viewModelScope.launch {
            movePiece(gameToken, s.currentTurn, pieceId, s.diceValue)
        }
    }

    private fun performRoll(token: Int) {
        viewModelScope.launch {
            if (token != gameToken) return@launch
            val turn = _uiState.value.currentTurn
            val seat = _uiState.value.seats[turn]
            val fast = seat.isCpu

            _uiState.update { it.copy(awaitingRoll = false, isRolling = true) }
            val rolled = Random.nextInt(1, 7)
            val ticks = if (fast) 6 else 10
            repeat(ticks) {
                if (token != gameToken) return@launch
                _uiState.update { it.copy(diceValue = Random.nextInt(1, 7)) }
                SoundEngine.playDiceTick()
                delay(if (fast) 45L else 65L)
            }
            if (token != gameToken) return@launch
            _uiState.update { it.copy(diceValue = rolled, isRolling = false) }
            SoundEngine.playDiceLand()
            delay(180L)

            val nextSixStreak = if (rolled == 6) _uiState.value.sixStreak + 1 else 0
            if (nextSixStreak >= 3) {
                _uiState.update {
                    it.copy(
                        sixStreak = 0,
                        message = "3 ستات متتالية! ضاع الدور 😅"
                    )
                }
                SoundEngine.playAlert()
                delay(750L)
                advanceTurn(token)
                return@launch
            }
            _uiState.update { it.copy(sixStreak = nextSixStreak) }

            val movable = movablePieces(_uiState.value, turn, rolled)
            if (movable.isEmpty()) {
                _uiState.update { it.copy(message = "طلع $rolled، مفيش حركة متاحة") }
                delay(650L)
                advanceTurn(token)
                return@launch
            }

            if (movable.size == 1) {
                movePiece(token, turn, movable.first(), rolled)
            } else if (seat.isCpu) {
                delay(320L)
                if (token != gameToken) return@launch
                val chosen = chooseCpuPiece(_uiState.value, turn, movable, rolled)
                movePiece(token, turn, chosen, rolled)
            } else {
                _uiState.update {
                    it.copy(
                        movablePieceIds = movable,
                        message = "طلع $rolled! اضغط على القطعة التي تريد تحريكها"
                    )
                }
            }
        }
    }

    private suspend fun movePiece(token: Int, playerIdx: Int, pieceId: Int, steps: Int) {
        if (token != gameToken) return
        val s = _uiState.value
        val fast = s.seats[playerIdx].isCpu
        val startProgress = s.pieces[playerIdx][pieceId]

        if (startProgress < 0) {
            setPieceProgress(playerIdx, pieceId, 0)
            SoundEngine.playStep()
            delay(if (fast) 130L else 210L)
        } else {
            for (step in 1..steps) {
                if (token != gameToken) return
                setPieceProgress(playerIdx, pieceId, startProgress + step)
                SoundEngine.playStep()
                delay(if (fast) 90L else 135L)
            }
        }

        if (token != gameToken) return
        val updated = _uiState.value
        val newProgress = updated.pieces[playerIdx][pieceId]
        var captured = false

        if (newProgress in 0..50) {
            val myAbs = absTrack(updated, playerIdx, newProgress)
            if (myAbs !in LUDO_SAFE_TRACK) {
                val mutablePieces = updated.pieces.map { it.toMutableList() }
                updated.seats.indices.forEach { other ->
                    if (other != playerIdx) {
                        for (k in 0..3) {
                            val op = mutablePieces[other][k]
                            if (op in 0..50 && absTrack(updated, other, op) == myAbs) {
                                mutablePieces[other][k] = -1
                                captured = true
                            }
                        }
                    }
                }
                if (captured) {
                    _uiState.update {
                        it.copy(
                            pieces = mutablePieces,
                            message = "${updated.seats[playerIdx].name} أكل قطعة! 😈 رمية إضافية!"
                        )
                    }
                    SoundEngine.playCapture()
                    delay(450L)
                }
            }
        }

        val currentState = _uiState.value
        if (currentState.pieces[playerIdx].all { it == 56 }) {
            SoundEngine.playWinFanfare()
            onWinRecorded?.invoke()
            _uiState.update {
                it.copy(
                    winnerIndex = playerIdx,
                    message = "${currentState.seats[playerIdx].name} وصّل كل قطعه للمركز!"
                )
            }
            return
        }

        val reachedGoal = newProgress == 56
        if (reachedGoal && !captured) {
            _uiState.update { it.copy(message = "قطعة وصلت المركز! 🎯 رمية إضافية!") }
            SoundEngine.playCoin()
            delay(350L)
        }

        if (steps == 6 || captured || reachedGoal) {
            _uiState.update {
                it.copy(
                    awaitingRoll = true,
                    message = if (steps == 6 && !captured && !reachedGoal) {
                        "${currentState.seats[playerIdx].name} جاب 6! العب تاني"
                    } else it.message
                )
            }
            scheduleCpuIfNeeded(token)
        } else {
            advanceTurn(token)
        }
    }

    private fun advanceTurn(token: Int) {
        if (token != gameToken) return
        val s = _uiState.value
        val next = (s.currentTurn + 1) % s.seats.size
        _uiState.update {
            it.copy(
                currentTurn = next,
                sixStreak = 0,
                awaitingRoll = true,
                movablePieceIds = emptyList(),
                message = "دور ${s.seats[next].name}"
            )
        }
        scheduleCpuIfNeeded(token)
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || !s.awaitingRoll) return
        val seat = s.seats.getOrNull(s.currentTurn) ?: return
        if (!seat.isCpu) return
        viewModelScope.launch {
            delay(400L)
            if (token != gameToken) return@launch
            performRoll(token)
        }
    }

    private fun setPieceProgress(playerIdx: Int, pieceId: Int, progress: Int) {
        _uiState.update { s ->
            val copy = s.pieces.map { it.toMutableList() }
            copy[playerIdx][pieceId] = progress
            s.copy(pieces = copy)
        }
    }

    private fun movablePieces(s: LudoUiState, playerIdx: Int, dice: Int): List<Int> =
        (0..3).filter { k ->
            val p = s.pieces[playerIdx][k]
            if (p < 0) dice == 6 else p + dice <= 56
        }

    private fun absTrack(s: LudoUiState, playerIdx: Int, progress: Int): Int =
        (LUDO_CORNERS[s.cornerIndices[playerIdx]].startTrackIdx + progress) % 52

    private fun chooseCpuPiece(s: LudoUiState, playerIdx: Int, movable: List<Int>, dice: Int): Int {
        if (difficulty == Difficulty.EASY) return movable.random()
        return movable.maxByOrNull { k ->
            val p = s.pieces[playerIdx][k]
            val q = if (p < 0) 0 else p + dice
            var score = q * 0.5
            if (p < 0) score += 55.0
            if (q == 56) score += 90.0
            if (q in 51..55 && p <= 50) score += 45.0
            if (q in 0..50) {
                val targetAbs = absTrack(s, playerIdx, q)
                if (targetAbs in LUDO_SAFE_TRACK) {
                    score += 24.0
                } else {
                    val hits = s.seats.indices.sumOf { other ->
                        if (other == playerIdx) 0 else s.pieces[other].count { op ->
                            op in 0..50 && absTrack(s, other, op) == targetAbs
                        }
                    }
                    score += hits * 110.0
                    if (difficulty == Difficulty.HARD) {
                        val threat = s.seats.indices.sumOf { other ->
                            if (other == playerIdx) 0 else s.pieces[other].count { op ->
                                if (op !in 0..50) false else {
                                    val dist = (targetAbs - absTrack(s, other, op) + 52) % 52
                                    dist in 1..6
                                }
                            }
                        }
                        score -= threat * 28.0
                    }
                }
            }
            if (difficulty == Difficulty.MEDIUM) score += Random.nextInt(12)
            score
        } ?: movable.first()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoScreen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    diceSkin: DiceSkin,
    boardSkin: LudoBoardSkin,
    pieceStyle: LudoPieceStyle,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSelectBoardSkin: (LudoBoardSkin) -> Unit,
    onSelectPieceStyle: (LudoPieceStyle) -> Unit,
    onSelectDiceSkin: (DiceSkin) -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: LudoViewModel = viewModel()
) {
    BackHandler(onBack = onBack)
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val activity = LocalContext.current.findActivity()
    var showSkinsSheet by remember { mutableStateOf(false) }

    val progressPills: @Composable (Modifier) -> Unit = { mod ->
        val maxFinished = state.seats.indices.maxOfOrNull { idx ->
            state.pieces.getOrNull(idx)?.count { it == 56 } ?: 0
        } ?: 0
        Row(
            modifier = mod,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
        ) {
            state.seats.forEachIndexed { idx, seat ->
                val finished = state.pieces.getOrNull(idx)?.count { it == 56 } ?: 0
                val isActive = idx == state.currentTurn
                val isLeader = finished > 0 && finished == maxFinished
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) seat.color.copy(alpha = 0.28f)
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    border = if (isActive) {
                        androidx.compose.foundation.BorderStroke(2.dp, WarmGold)
                    } else null
                ) {
                    Text(
                        text = (if (isActive) "◀ " else "") + (if (isLeader) "👑" else "") + "$finished/4",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = seat.color,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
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
                    LudoBoardView(
                        state = state,
                        boardSkin = boardSkin,
                        pieceStyle = pieceStyle,
                        onPieceClick = { pieceId ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectPiece(pieceId)
                        }
                    )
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
                            title = GameType.LUDO.titleAr,
                            rulesText = GameType.LUDO.rulesAr,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onBack = onBack,
                            onToggleOrientation = { activity?.toggleLandscapePortrait(true) },
                            compact = true
                        )
                        ArcadeLabelButton(
                            text = "سكنات اللودو والنرد",
                            icon = Icons.Default.Palette,
                            onClick = { showSkinsSheet = true },
                            palette = ArcadeButtonPalette.PINK,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ludo_skins_button")
                        )
                        progressPills(Modifier.fillMaxWidth())
                    }
                    DiceMascotControlBar(
                        message = state.message,
                        activeSeat = state.seats.getOrNull(state.currentTurn),
                        diceValues = listOf(state.diceValue),
                        diceSkin = diceSkin,
                        isRolling = state.isRolling,
                        stacked = true,
                        canRoll = state.awaitingRoll &&
                            state.seats.getOrNull(state.currentTurn)?.isCpu == false &&
                            state.movablePieceIds.isEmpty(),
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
                    title = GameType.LUDO.titleAr,
                    rulesText = GameType.LUDO.rulesAr,
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    onBack = onBack,
                    onToggleOrientation = { activity?.toggleLandscapePortrait(false) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArcadeLabelButton(
                        text = "سكنات اللودو",
                        icon = Icons.Default.Palette,
                        onClick = { showSkinsSheet = true },
                        palette = ArcadeButtonPalette.PINK,
                        fontSize = 14.sp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("ludo_skins_button")
                    )
                    progressPills(Modifier.weight(1f))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    LudoBoardView(
                        state = state,
                        boardSkin = boardSkin,
                        pieceStyle = pieceStyle,
                        onPieceClick = { pieceId ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectPiece(pieceId)
                        }
                    )
                }

                DiceMascotControlBar(
                    message = state.message,
                    activeSeat = state.seats.getOrNull(state.currentTurn),
                    diceValues = listOf(state.diceValue),
                    diceSkin = diceSkin,
                    isRolling = state.isRolling,
                    canRoll = state.awaitingRoll &&
                        state.seats.getOrNull(state.currentTurn)?.isCpu == false &&
                        state.movablePieceIds.isEmpty(),
                    onRoll = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.rollDice()
                    }
                )
            }
        }

        if (showSkinsSheet) {
            ModalBottomSheet(onDismissRequest = { showSkinsSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("سكن لوحة اللودو", fontFamily = LalezarFamily, fontSize = 22.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LudoBoardSkin.entries.forEach { skin ->
                            FilterChip(
                                selected = skin == boardSkin,
                                onClick = { onSelectBoardSkin(skin) },
                                label = { Text(skin.labelAr, fontSize = 12.sp) }
                            )
                        }
                    }

                    Text("شكل القطع والشخصيات", fontFamily = LalezarFamily, fontSize = 22.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LudoPieceStyle.entries.forEach { st ->
                            FilterChip(
                                selected = st == pieceStyle,
                                onClick = { onSelectPieceStyle(st) },
                                label = { Text(st.labelAr, fontSize = 12.sp) }
                            )
                        }
                    }

                    Text("سكن النرد", fontFamily = LalezarFamily, fontSize = 22.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiceSkin.entries.forEach { ds ->
                            FilterChip(
                                selected = ds == diceSkin,
                                onClick = { onSelectDiceSkin(ds) },
                                label = { Text(ds.labelAr, fontSize = 12.sp) }
                            )
                        }
                    }
                    ArcadeLabelButton(
                        text = "تم وحفظ السكن",
                        emoji = "✅",
                        onClick = { showSkinsSheet = false },
                        palette = ArcadeButtonPalette.EMERALD,
                        fontSize = 17.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.size(16.dp))
                }
            }
        }

        state.winnerIndex?.let { wIdx ->
            val winner = state.seats[wIdx]
            VictoryOverlay(
                winnerTitle = if (winner.name == "أنت") "كسبت اللودو! 🎉" else "${winner.name} كسب اللودو!",
                subtitle = "كل الـ 4 قطع وصلوا المركز!",
                onPlayAgain = { viewModel.startNewGame(seats, difficulty, onWinRecorded) },
                onExit = onBack
            )
        }
    }
}

@Composable
private fun LudoBoardView(
    state: LudoUiState,
    boardSkin: LudoBoardSkin,
    pieceStyle: LudoPieceStyle,
    onPieceClick: (Int) -> Unit
) {
    val pulseInf = rememberInfiniteTransition(label = "ludo_pulse")
    val pulse by pulseInf.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "pulse"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(boardSkin.boardBg)
                .border(5.dp, boardSkin.frameColor, RoundedCornerShape(16.dp))
        ) {
            val boardPx = maxWidth
            val cell = boardPx / 15f

            // Base Ludo Board Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = size.width / 15f

                val activeCornerIdx = state.cornerIndices.getOrNull(state.currentTurn)
                // 4 Corner Yards
                LUDO_CORNERS.forEachIndexed { cornerIdx, corner ->
                    val col = PlayerColors[cornerIdx]
                    val activeCorner = cornerIdx in state.cornerIndices
                    val isCurrentTurnCorner = cornerIdx == activeCornerIdx
                    drawRect(
                        color = col.copy(alpha = if (activeCorner) 1f else 0.35f),
                        topLeft = Offset(corner.yardOriginCol * c, corner.yardOriginRow * c),
                        size = Size(6f * c, 6f * c)
                    )
                    if (isCurrentTurnCorner) {
                        val pulseAlpha = 0.55f + 0.45f * ((pulse - 1f) / 0.24f).coerceIn(0f, 1f)
                        drawRect(
                            color = WarmGold.copy(alpha = pulseAlpha),
                            topLeft = Offset(corner.yardOriginCol * c + 3f, corner.yardOriginRow * c + 3f),
                            size = Size(6f * c - 6f, 6f * c - 6f),
                            style = Stroke(width = 7f)
                        )
                    }
                    drawRoundRect(
                        color = boardSkin.boardBg,
                        topLeft = Offset((corner.yardOriginCol + 0.9f) * c, (corner.yardOriginRow + 0.9f) * c),
                        size = Size(4.2f * c, 4.2f * c),
                        cornerRadius = CornerRadius(c * 0.6f, c * 0.6f)
                    )
                    corner.yardSpots.forEach { (r, cc) ->
                        drawCircle(
                            color = col.copy(alpha = 0.28f),
                            radius = c * 0.55f,
                            center = Offset(cc * c, r * c)
                        )
                    }
                }

                // 52 Main Track Cells
                LUDO_TRACK.forEachIndexed { idx, (r, cc) ->
                    val startOwner = LUDO_CORNERS.indexOfFirst { it.startTrackIdx == idx }
                    val fill = if (startOwner >= 0) PlayerColors[startOwner] else boardSkin.trackTile
                    drawRect(
                        color = fill,
                        topLeft = Offset(cc * c, r * c),
                        size = Size(c, c)
                    )
                    drawRect(
                        color = Color(0x557A6A50),
                        topLeft = Offset(cc * c, r * c),
                        size = Size(c, c),
                        style = Stroke(width = 1.2f)
                    )
                    if (idx in LUDO_SAFE_TRACK && startOwner < 0) {
                        // Draw 5-point star diamond in safe cells
                        val cx = (cc + 0.5f) * c
                        val cy = (r + 0.5f) * c
                        val sr = c * 0.3f
                        val star = Path().apply {
                            moveTo(cx, cy - sr)
                            lineTo(cx + sr * 0.35f, cy - sr * 0.35f)
                            lineTo(cx + sr, cy)
                            lineTo(cx + sr * 0.35f, cy + sr * 0.35f)
                            lineTo(cx, cy + sr)
                            lineTo(cx - sr * 0.35f, cy + sr * 0.35f)
                            lineTo(cx - sr, cy)
                            lineTo(cx - sr * 0.35f, cy - sr * 0.35f)
                            close()
                        }
                        drawPath(star, boardSkin.starColor)
                    }
                }

                // Home Stretch Lanes & Center Finish Triangles
                LUDO_CORNERS.forEachIndexed { cornerIdx, corner ->
                    val col = PlayerColors[cornerIdx]
                    for (k in 0..4) {
                        val (r, cc) = corner.homeLane(k)
                        drawRect(
                            color = col.copy(alpha = 0.78f),
                            topLeft = Offset(cc * c, r * c),
                            size = Size(c, c)
                        )
                        drawRect(
                            color = Color(0x557A6A50),
                            topLeft = Offset(cc * c, r * c),
                            size = Size(c, c),
                            style = Stroke(width = 1.2f)
                        )
                    }
                    val tri = Path().apply {
                        moveTo(corner.centerTriangle[0].second * c, corner.centerTriangle[0].first * c)
                        lineTo(corner.centerTriangle[1].second * c, corner.centerTriangle[1].first * c)
                        lineTo(corner.centerTriangle[2].second * c, corner.centerTriangle[2].first * c)
                        close()
                    }
                    drawPath(tri, col)
                }
            }

            // Centered Golden Crown over Finish Triangle
            Box(
                modifier = Modifier
                    .offset(x = cell * 6.75f, y = cell * 6.75f)
                    .size(cell * 1.5f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(cell * 1.15f)
                        .clip(CircleShape)
                        .background(Color(0x992E1065))
                        .border(1.5.dp, WarmGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "👑",
                        fontSize = (cell.value * 0.62f).coerceIn(10f, 20f).sp
                    )
                }
            }

            // Calculate grouped positions so stacked tokens spread neatly
            data class TokenPos(val playerIdx: Int, val pieceId: Int, val row: Float, val col: Float)

            val allTokens = state.seats.indices.flatMap { pIdx ->
                val corner = LUDO_CORNERS[state.cornerIndices[pIdx]]
                (0..3).map { k ->
                    val prog = state.pieces[pIdx][k]
                    val (r, c) = when {
                        prog < 0 -> corner.yardSpots[k]
                        prog == 56 -> {
                            val dr = if (k < 2) -0.25f else 0.25f
                            val dc = if (k % 2 == 0) -0.25f else 0.25f
                            (7.5f + dr) to (7.5f + dc)
                        }
                        prog <= 50 -> {
                            val absIdx = (corner.startTrackIdx + prog) % 52
                            val (tr, tc) = LUDO_TRACK[absIdx]
                            (tr + 0.5f) to (tc + 0.5f)
                        }
                        else -> {
                            val (hr, hc) = corner.homeLane(prog - 51)
                            (hr + 0.5f) to (hc + 0.5f)
                        }
                    }
                    TokenPos(pIdx, k, r, c)
                }
            }

            val grouped = allTokens.groupBy { ((it.row * 10).toInt()) to ((it.col * 10).toInt()) }
            val subOffsets = listOf(
                0f to 0f,
                -0.18f to -0.18f,
                0.18f to -0.18f,
                -0.18f to 0.18f,
                0.18f to 0.18f
            )

            grouped.values.forEach { stack ->
                val multi = stack.size > 1
                stack.forEachIndexed { stackIdx, token ->
                    val seat = state.seats[token.playerIdx]
                    val isMovable = token.playerIdx == state.currentTurn && token.pieceId in state.movablePieceIds
                    val tokenDp = if (multi) cell * 0.72f else cell * 0.92f
                    val (ox, oy) = if (multi) subOffsets[(stackIdx + 1).coerceAtMost(4)] else 0f to 0f
                    val scaleFactor = if (isMovable) pulse else 1f

                    Box(
                        modifier = Modifier
                            .offset(
                                x = cell * (token.col + ox) - (tokenDp * scaleFactor) / 2,
                                y = cell * (token.row + oy) - (tokenDp * scaleFactor) / 2
                            )
                            .size(tokenDp * scaleFactor)
                            .clip(CircleShape)
                            .then(
                                if (isMovable) {
                                    Modifier
                                        .border(2.5.dp, Color.White, CircleShape)
                                        .background(WarmGold.copy(alpha = 0.35f), CircleShape)
                                        .clickable { onPieceClick(token.pieceId) }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (pieceStyle) {
                            LudoPieceStyle.AVATARS -> {
                                CartoonAvatar(
                                    avatar = seat.avatar,
                                    color = seat.color,
                                    size = tokenDp * 0.94f
                                )
                            }
                            LudoPieceStyle.CROWNS -> {
                                LudoStyledToken(color = seat.color, symbol = "👑")
                            }
                            LudoPieceStyle.GEMS -> {
                                LudoStyledToken(color = seat.color, symbol = "💎")
                            }
                            LudoPieceStyle.CLASSIC_PAWNS -> {
                                LudoClassicPawn(color = seat.color)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoStyledToken(color: Color, symbol: String) {
    Box(
        modifier = Modifier
            .fillMaxSize(0.88f)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, fontSize = 10.sp)
    }
}

@Composable
private fun LudoClassicPawn(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize(0.86f)) {
        val w = size.width
        val h = size.height
        drawCircle(Color(0x55000000), radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.55f))
        drawCircle(color, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.48f))
        drawCircle(Color.White, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.48f), style = Stroke(width = w * 0.1f))
        drawCircle(Color.White.copy(alpha = 0.65f), radius = w * 0.15f, center = Offset(w * 0.38f, h * 0.36f))
    }
}
