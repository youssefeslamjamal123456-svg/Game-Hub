package com.example.games.bank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.model.Difficulty
import com.example.model.PlayerSeat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class BankPlayerState(
    val seat: PlayerSeat,
    val cash: Int = 1800,
    val position: Int = 0,
    val jailTurns: Int = 0,
    val isBankrupt: Boolean = false,
    val jailFreeCards: Int = 0,
    val hasRentShield: Boolean = false
)

sealed interface BankPrompt {
    data class BuyTile(val tile: BankTile) : BankPrompt
    data class BuildOrUpgrade(val tile: BankTile, val cost: Int, val isHotel: Boolean) : BankPrompt
    data class RestStopChoice(val potCollected: Int) : BankPrompt
    data class GaragePerkChoice(val currentGarage: BankTile, val otherGarages: List<BankTile>) : BankPrompt
    data class JailDecision(val bailCost: Int, val hasFreeCard: Boolean) : BankPrompt
}

data class BankUiState(
    val players: List<BankPlayerState> = emptyList(),
    val owners: List<Int?> = List(28) { null },
    val levels: List<Int> = List(28) { 0 }, // 0..4 houses, 5 = hotel
    val mortgaged: List<Boolean> = List(28) { false },
    val currentTurn: Int = 0,
    val round: Int = 1,
    val maxRounds: Int = 35,
    val restStopPot: Int = 250,
    val dice1: Int = 1,
    val dice2: Int = 1,
    val isRolling: Boolean = false,
    val isMoving: Boolean = false,
    val awaitingRoll: Boolean = true,
    val doublesStreak: Int = 0,
    val eventLog: String = "ابدأ بـ 1800$! ارمِ النردين واجمع المدن والجراجات.",
    val prompt: BankPrompt? = null,
    val lastDrawnCard: BankCard? = null,
    val inspectedTile: BankTile? = null,
    val showManageSheet: Boolean = false,
    val winnerIndex: Int? = null,
    val winnerSubtitle: String = ""
)

class BankViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BankUiState())
    val uiState: StateFlow<BankUiState> = _uiState.asStateFlow()

    private var difficulty: Difficulty = Difficulty.MEDIUM
    private var gameToken = 0
    private var onWinRecorded: (() -> Unit)? = null

    fun startNewGame(
        seats: List<PlayerSeat>,
        diff: Difficulty,
        onWin: () -> Unit
    ) {
        gameToken++
        difficulty = diff
        onWinRecorded = onWin
        _uiState.value = BankUiState(
            players = seats.map { BankPlayerState(seat = it) },
            restStopPot = 250,
            eventLog = "البداية! كل لاعب معاه 1800$، والجايزة في الاستراحة 250$!"
        )
        scheduleCpuIfNeeded(gameToken)
    }

    fun inspectTile(tile: BankTile?) {
        _uiState.update { it.copy(inspectedTile = tile) }
    }

    fun toggleManageSheet(show: Boolean) {
        _uiState.update { it.copy(showManageSheet = show) }
    }

    fun rollDice() {
        val state = _uiState.value
        if (!state.awaitingRoll || state.isRolling || state.isMoving || state.prompt != null || state.winnerIndex != null) return
        val current = state.players.getOrNull(state.currentTurn) ?: return
        if (current.seat.isCpu) return
        executeTurnRoll(gameToken)
    }

    fun respondBuy(buy: Boolean) {
        val prompt = _uiState.value.prompt as? BankPrompt.BuyTile ?: return
        _uiState.update { it.copy(prompt = null) }
        viewModelScope.launch {
            applyBuyDecision(gameToken, prompt.tile, buy)
        }
    }

    fun respondBuild(build: Boolean) {
        val prompt = _uiState.value.prompt as? BankPrompt.BuildOrUpgrade ?: return
        _uiState.update { it.copy(prompt = null) }
        viewModelScope.launch {
            if (build) {
                performBuild(prompt.tile.index, prompt.cost, prompt.isHotel)
            }
            finishTurnOrExtraRoll(gameToken, wasDoubles = lastRollWasDoubles())
        }
    }

    fun respondRestStop(chooseShield: Boolean) {
        _uiState.update { it.copy(prompt = null) }
        val turn = _uiState.value.currentTurn
        val name = _uiState.value.players[turn].seat.name
        viewModelScope.launch {
            if (chooseShield) {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(hasRentShield = true)
                    s.copy(players = list, eventLog = "$name اختار 🛡️ درع حماية من إيجار واحد!")
                }
                SoundEngine.playBuild()
                finishTurnOrExtraRoll(gameToken, wasDoubles = lastRollWasDoubles())
            } else {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(cash = list[turn].cash + 80)
                    s.copy(players = list, eventLog = "$name أخذ ⚡ +80$ مكافأة شحن الاستراحة!")
                }
                SoundEngine.playCoin()
                finishTurnOrExtraRoll(gameToken, wasDoubles = lastRollWasDoubles())
            }
        }
    }

    fun respondGaragePerk(targetGarageIndex: Int?) {
        _uiState.update { it.copy(prompt = null) }
        val turn = _uiState.value.currentTurn
        val name = _uiState.value.players[turn].seat.name
        viewModelScope.launch {
            if (targetGarageIndex == null) {
                // Collect 50$ parking profit
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(cash = list[turn].cash + 50)
                    s.copy(players = list, eventLog = "$name ربح 50$ من تذاكر الجراج 🚗")
                }
                SoundEngine.playCoin()
            } else {
                val dest = BANK_TILES[targetGarageIndex]
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(position = targetGarageIndex)
                    s.copy(players = list, eventLog = "$name انتقل سريعاً إلى ${dest.nameAr} 🚄")
                }
                SoundEngine.playLadder()
            }
            finishTurnOrExtraRoll(gameToken, wasDoubles = lastRollWasDoubles())
        }
    }

    fun respondJail(action: String) {
        val prompt = _uiState.value.prompt as? BankPrompt.JailDecision ?: return
        _uiState.update { it.copy(prompt = null) }
        val turn = _uiState.value.currentTurn
        viewModelScope.launch {
            when (action) {
                "CARD" -> {
                    _uiState.update { s ->
                        val list = s.players.toMutableList()
                        val p = list[turn]
                        list[turn] = p.copy(jailTurns = 0, jailFreeCards = (p.jailFreeCards - 1).coerceAtLeast(0))
                        s.copy(players = list, eventLog = "${p.seat.name} استخدم بطاقة الإفراج وخرج من السجن! 🗝️")
                    }
                    SoundEngine.playBuild()
                    performAnimatedRollAndMove(gameToken, fromJailFree = true)
                }
                "BAIL" -> {
                    _uiState.update { s ->
                        val list = s.players.toMutableList()
                        val p = list[turn]
                        list[turn] = p.copy(cash = p.cash - prompt.bailCost, jailTurns = 0)
                        s.copy(
                            players = list,
                            restStopPot = s.restStopPot + prompt.bailCost,
                            eventLog = "${p.seat.name} دفع كفالة ${prompt.bailCost}$ وخرج!"
                        )
                    }
                    SoundEngine.playCoin()
                    performAnimatedRollAndMove(gameToken, fromJailFree = true)
                }
                else -> {
                    // Try rolling doubles
                    performAnimatedRollAndMove(gameToken, tryingJailDoubles = true)
                }
            }
        }
    }

    fun buildHouseOnTile(tileIndex: Int) {
        val state = _uiState.value
        val turn = state.currentTurn
        val p = state.players.getOrNull(turn) ?: return
        if (p.seat.isCpu || state.winnerIndex != null) return
        val tile = BANK_TILES[tileIndex]
        if (!canBuildOn(state, turn, tileIndex)) return
        if (p.cash < tile.buildCost) return
        performBuild(tileIndex, tile.buildCost, state.levels[tileIndex] == 4)
    }

    fun sellHouseOnTile(tileIndex: Int) {
        val state = _uiState.value
        val turn = state.currentTurn
        if (state.owners[tileIndex] != turn) return
        val lv = state.levels[tileIndex]
        if (lv <= 0) return
        val tile = BANK_TILES[tileIndex]
        val refund = tile.buildCost / 2
        _uiState.update { s ->
            val players = s.players.toMutableList()
            players[turn] = players[turn].copy(cash = players[turn].cash + refund)
            val levels = s.levels.toMutableList()
            levels[tileIndex] = lv - 1
            s.copy(
                players = players,
                levels = levels,
                eventLog = "${players[turn].seat.name} باع مبنى في ${tile.nameAr} (+$refund$)"
            )
        }
        SoundEngine.playCoin()
    }

    fun toggleMortgage(tileIndex: Int) {
        val state = _uiState.value
        val turn = state.currentTurn
        if (state.owners[tileIndex] != turn || state.levels[tileIndex] > 0) return
        val tile = BANK_TILES[tileIndex]
        val isMortgaged = state.mortgaged[tileIndex]
        val player = state.players[turn]
        if (!isMortgaged) {
            _uiState.update { s ->
                val players = s.players.toMutableList()
                players[turn] = players[turn].copy(cash = players[turn].cash + tile.mortgageValue)
                val mort = s.mortgaged.toMutableList()
                mort[tileIndex] = true
                s.copy(
                    players = players,
                    mortgaged = mort,
                    eventLog = "${player.seat.name} رهن ${tile.nameAr} (+${tile.mortgageValue}$)"
                )
            }
            SoundEngine.playCoin()
        } else if (player.cash >= tile.unmortgageCost) {
            _uiState.update { s ->
                val players = s.players.toMutableList()
                players[turn] = players[turn].copy(cash = players[turn].cash - tile.unmortgageCost)
                val mort = s.mortgaged.toMutableList()
                mort[tileIndex] = false
                s.copy(
                    players = players,
                    mortgaged = mort,
                    eventLog = "${player.seat.name} فك رهن ${tile.nameAr} (-${tile.unmortgageCost}$)"
                )
            }
            SoundEngine.playBuild()
        }
    }

    private fun performBuild(tileIndex: Int, cost: Int, isHotel: Boolean) {
        val tile = BANK_TILES[tileIndex]
        val turn = _uiState.value.currentTurn
        _uiState.update { s ->
            val players = s.players.toMutableList()
            players[turn] = players[turn].copy(cash = players[turn].cash - cost)
            val levels = s.levels.toMutableList()
            levels[tileIndex] = levels[tileIndex] + 1
            val label = if (isHotel) "فندق 🏨" else "بيت 🏠"
            s.copy(
                players = players,
                levels = levels,
                eventLog = "${players[turn].seat.name} بنى $label في ${tile.nameAr}!"
            )
        }
        SoundEngine.playBuild()
    }

    private fun lastRollWasDoubles(): Boolean {
        val s = _uiState.value
        return s.dice1 == s.dice2
    }

    private fun executeTurnRoll(token: Int) {
        val state = _uiState.value
        val turn = state.currentTurn
        val p = state.players.getOrNull(turn) ?: return
        if (p.jailTurns > 0) {
            if (p.seat.isCpu) {
                viewModelScope.launch {
                    delay(450)
                    if (token != gameToken) return@launch
                    when {
                        p.jailFreeCards > 0 -> {
                            _uiState.update { s ->
                                val list = s.players.toMutableList()
                                list[turn] = list[turn].copy(jailTurns = 0, jailFreeCards = p.jailFreeCards - 1)
                                s.copy(players = list, eventLog = "${p.seat.name} استخدم بطاقة الإفراج!")
                            }
                            performAnimatedRollAndMove(token, fromJailFree = true)
                        }
                        p.cash >= 180 -> {
                            _uiState.update { s ->
                                val list = s.players.toMutableList()
                                list[turn] = list[turn].copy(cash = p.cash - 50, jailTurns = 0)
                                s.copy(players = list, restStopPot = s.restStopPot + 50, eventLog = "${p.seat.name} دفع كفالة 50$ وخرج!")
                            }
                            performAnimatedRollAndMove(token, fromJailFree = true)
                        }
                        else -> performAnimatedRollAndMove(token, tryingJailDoubles = true)
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        awaitingRoll = false,
                        prompt = BankPrompt.JailDecision(bailCost = 50, hasFreeCard = p.jailFreeCards > 0)
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            performAnimatedRollAndMove(token)
        }
    }

    private suspend fun performAnimatedRollAndMove(
        token: Int,
        fromJailFree: Boolean = false,
        tryingJailDoubles: Boolean = false
    ) {
        if (token != gameToken) return
        val turn = _uiState.value.currentTurn
        val player = _uiState.value.players[turn]
        val fast = player.seat.isCpu

        _uiState.update { it.copy(awaitingRoll = false, isRolling = true) }
        val finalD1 = Random.nextInt(1, 7)
        val finalD2 = Random.nextInt(1, 7)
        val steps = finalD1 + finalD2
        val isDoubles = finalD1 == finalD2

        val animTicks = if (fast) 6 else 11
        repeat(animTicks) {
            if (token != gameToken) return
            _uiState.update {
                it.copy(dice1 = Random.nextInt(1, 7), dice2 = Random.nextInt(1, 7))
            }
            SoundEngine.playDiceTick()
            delay(if (fast) 45L else 65L)
        }
        if (token != gameToken) return
        _uiState.update { it.copy(dice1 = finalD1, dice2 = finalD2, isRolling = false) }
        SoundEngine.playDiceLand()
        delay(220L)

        if (tryingJailDoubles) {
            if (isDoubles) {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(jailTurns = 0)
                    s.copy(players = list, eventLog = "${player.seat.name} جاب دبل ($finalD1+$finalD2) وخرج من السجن!")
                }
            } else {
                val rem = player.jailTurns - 1
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    if (rem <= 0) {
                        val paid = 50.coerceAtMost(list[turn].cash)
                        list[turn] = list[turn].copy(cash = list[turn].cash - paid, jailTurns = 0)
                        s.copy(
                            players = list,
                            restStopPot = s.restStopPot + paid,
                            eventLog = "${player.seat.name} دفع كفالة إجبارية $paid$ وخرج!"
                        )
                    } else {
                        list[turn] = list[turn].copy(jailTurns = rem)
                        s.copy(players = list, eventLog = "${player.seat.name} مجابش دبل، باقي في السجن 🔒")
                    }
                }
                delay(700L)
                if (_uiState.value.players[turn].jailTurns > 0) {
                    advanceTurn(token)
                    return
                }
            }
        }

        val nextStreak = if (isDoubles && !fromJailFree && !tryingJailDoubles) {
            _uiState.value.doublesStreak + 1
        } else 0

        if (nextStreak >= 3) {
            _uiState.update { s ->
                val list = s.players.toMutableList()
                list[turn] = list[turn].copy(position = 7, jailTurns = 2)
                s.copy(
                    players = list,
                    doublesStreak = 0,
                    eventLog = "${player.seat.name} جاب 3 دبل ورا بعض! على السجن 👮"
                )
            }
            SoundEngine.playAlert()
            delay(850L)
            advanceTurn(token)
            return
        }

        _uiState.update { it.copy(isMoving = true, doublesStreak = nextStreak) }
        for (step in 1..steps) {
            if (token != gameToken) return
            val curPos = _uiState.value.players[turn].position
            val nextPos = (curPos + 1) % 28
            _uiState.update { s ->
                val list = s.players.toMutableList()
                val bonus = if (nextPos == 0) 200 else 0
                list[turn] = list[turn].copy(
                    position = nextPos,
                    cash = list[turn].cash + bonus
                )
                s.copy(
                    players = list,
                    eventLog = if (bonus > 0) "${player.seat.name} عدّى البداية +200$ 🏁" else s.eventLog
                )
            }
            if (nextPos == 0) SoundEngine.playCoin() else SoundEngine.playStep()
            delay(if (fast) 85L else 125L)
        }
        _uiState.update { it.copy(isMoving = false) }
        resolveLanding(token, isDoubles && !tryingJailDoubles)
    }

    private suspend fun resolveLanding(token: Int, wasDoubles: Boolean) {
        if (token != gameToken) return
        val s = _uiState.value
        val turn = s.currentTurn
        val player = s.players[turn]
        val tile = BANK_TILES[player.position]

        when (tile.kind) {
            TileKind.START -> {
                _uiState.update { st ->
                    val list = st.players.toMutableList()
                    list[turn] = list[turn].copy(cash = list[turn].cash + 100)
                    st.copy(players = list, eventLog = "${player.seat.name} وقف على ابدأ! مكافأة إضافية +100$ 🏁")
                }
                SoundEngine.playCoin()
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            TileKind.CITY, TileKind.GARAGE, TileKind.UTILITY -> {
                val ownerIdx = s.owners[tile.index]
                if (ownerIdx == null) {
                    if (player.cash >= tile.price) {
                        if (player.seat.isCpu) {
                            delay(350L)
                            if (token != gameToken) return
                            val shouldBuy = cpuShouldBuy(s, turn, tile)
                            applyBuyDecision(token, tile, shouldBuy)
                        } else {
                            _uiState.update {
                                it.copy(
                                    eventLog = "${player.seat.name} نزل على ${tile.nameAr} (${tile.price}$)",
                                    prompt = BankPrompt.BuyTile(tile)
                                )
                            }
                        }
                    } else {
                        _uiState.update { it.copy(eventLog = "${player.seat.name} معاهوش فلوس كفاية لشراء ${tile.nameAr}") }
                        finishTurnOrExtraRoll(token, wasDoubles)
                    }
                } else if (ownerIdx == turn) {
                    if (tile.kind == TileKind.GARAGE && !s.mortgaged[tile.index]) {
                        val otherOwnedGarages = BANK_TILES.filter {
                            it.kind == TileKind.GARAGE && it.index != tile.index && s.owners[it.index] == turn
                        }
                        if (player.seat.isCpu) {
                            _uiState.update { st ->
                                val list = st.players.toMutableList()
                                list[turn] = list[turn].copy(cash = list[turn].cash + 50)
                                st.copy(players = list, eventLog = "${player.seat.name} ربح 50$ من ${tile.nameAr}")
                            }
                            SoundEngine.playCoin()
                            finishTurnOrExtraRoll(token, wasDoubles)
                        } else {
                            _uiState.update {
                                it.copy(
                                    eventLog = "وصلت جراجك الخاص! اختار ميزتك:",
                                    prompt = BankPrompt.GaragePerkChoice(tile, otherOwnedGarages)
                                )
                            }
                        }
                    } else if (canBuildOn(s, turn, tile.index) && player.cash >= tile.buildCost) {
                        val isHotel = s.levels[tile.index] == 4
                        if (player.seat.isCpu) {
                            delay(300L)
                            if (token != gameToken) return
                            val reserve = if (difficulty == Difficulty.HARD) 140 else 260
                            if (player.cash - tile.buildCost >= reserve) {
                                performBuild(tile.index, tile.buildCost, isHotel)
                            }
                            finishTurnOrExtraRoll(token, wasDoubles)
                        } else {
                            _uiState.update {
                                it.copy(
                                    eventLog = "ممكن تطور ${tile.nameAr} وتزود الإيجار!",
                                    prompt = BankPrompt.BuildOrUpgrade(tile, tile.buildCost, isHotel)
                                )
                            }
                        }
                    } else {
                        _uiState.update { it.copy(eventLog = "${player.seat.name} نزل في ملكه (${tile.nameAr})") }
                        finishTurnOrExtraRoll(token, wasDoubles)
                    }
                } else {
                    // Pay rent unless mortgaged or shielded
                    if (s.mortgaged[tile.index]) {
                        _uiState.update { it.copy(eventLog = "${tile.nameAr} مرهون، مفيش إيجار اليوم!") }
                        finishTurnOrExtraRoll(token, wasDoubles)
                    } else if (player.hasRentShield) {
                        _uiState.update { st ->
                            val list = st.players.toMutableList()
                            list[turn] = list[turn].copy(hasRentShield = false)
                            st.copy(players = list, eventLog = "🛡️ ${player.seat.name} استخدم درع الحماية ومنع الإيجار!")
                        }
                        SoundEngine.playBuild()
                        finishTurnOrExtraRoll(token, wasDoubles)
                    } else {
                        val rent = computeRent(s, tile, ownerIdx)
                        val ownerName = s.players[ownerIdx].seat.name
                        _uiState.update {
                            it.copy(eventLog = "${player.seat.name} دفع إيجار $rent$ لـ $ownerName (${tile.nameAr})")
                        }
                        payAmount(from = turn, to = ownerIdx, amount = rent)
                        finishTurnOrExtraRoll(token, wasDoubles)
                    }
                }
            }

            TileKind.REST_STOP -> {
                val pot = s.restStopPot
                _uiState.update { st ->
                    val list = st.players.toMutableList()
                    list[turn] = list[turn].copy(cash = list[turn].cash + pot)
                    st.copy(
                        players = list,
                        restStopPot = 150,
                        eventLog = "🅿️ ${player.seat.name} وصل الاستراحة الكبرى وكسب $pot$!"
                    )
                }
                SoundEngine.playWinFanfare()
                if (player.seat.isCpu) {
                    delay(450L)
                    if (token != gameToken) return
                    val chooseShield = difficulty != Difficulty.EASY
                    if (chooseShield) {
                        _uiState.update { st ->
                            val list = st.players.toMutableList()
                            list[turn] = list[turn].copy(hasRentShield = true)
                            st.copy(players = list, eventLog = "${player.seat.name} فعّل 🛡️ درع الحماية من الاستراحة!")
                        }
                    } else {
                        _uiState.update { st ->
                            val list = st.players.toMutableList()
                            list[turn] = list[turn].copy(cash = list[turn].cash + 80)
                            st.copy(players = list)
                        }
                    }
                    finishTurnOrExtraRoll(token, wasDoubles)
                } else {
                    _uiState.update {
                        it.copy(prompt = BankPrompt.RestStopChoice(pot))
                    }
                }
            }

            TileKind.TAX -> {
                _uiState.update { it.copy(eventLog = "💸 ${player.seat.name} دفع ${tile.nameAr} (${tile.price}$) لصندوق الاستراحة") }
                payAmount(from = turn, to = null, amount = tile.price)
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            TileKind.GO_TO_JAIL -> {
                _uiState.update { st ->
                    val list = st.players.toMutableList()
                    list[turn] = list[turn].copy(position = 7, jailTurns = 2)
                    st.copy(players = list, doublesStreak = 0, eventLog = "👮 ${player.seat.name} راح السجن!")
                }
                SoundEngine.playAlert()
                delay(650L)
                advanceTurn(token)
            }

            TileKind.LUCK, TileKind.CHANCE -> {
                val card = BANK_CARDS.random()
                applyCard(token, card, wasDoubles)
            }

            TileKind.JAIL -> {
                _uiState.update { it.copy(eventLog = "${player.seat.name} في زيارة السجن فقط 👋") }
                finishTurnOrExtraRoll(token, wasDoubles)
            }
        }
    }

    private suspend fun applyCard(token: Int, card: BankCard, wasDoubles: Boolean) {
        val turn = _uiState.value.currentTurn
        val player = _uiState.value.players[turn]
        _uiState.update {
            it.copy(
                eventLog = "🃏 ${player.seat.name}: ${card.titleAr}",
                lastDrawnCard = card
            )
        }
        SoundEngine.playBuild()
        delay(1250L)
        if (token != gameToken) return
        _uiState.update { it.copy(lastDrawnCard = null) }

        when (val eff = card.effect) {
            is CardEffect.Cash -> {
                if (eff.amount >= 0) {
                    _uiState.update { s ->
                        val list = s.players.toMutableList()
                        list[turn] = list[turn].copy(cash = list[turn].cash + eff.amount)
                        s.copy(players = list)
                    }
                    SoundEngine.playCoin()
                } else {
                    payAmount(from = turn, to = null, amount = -eff.amount)
                }
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            CardEffect.GoToStart -> {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(position = 0, cash = list[turn].cash + 200)
                    s.copy(players = list)
                }
                SoundEngine.playCoin()
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            CardEffect.GoToJail -> {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(position = 7, jailTurns = 2)
                    s.copy(players = list, doublesStreak = 0)
                }
                SoundEngine.playAlert()
                delay(600L)
                advanceTurn(token)
            }

            CardEffect.GoToRestStop -> {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(position = 14)
                    s.copy(players = list)
                }
                resolveLanding(token, wasDoubles)
            }

            CardEffect.GoToNearestGarage -> {
                val cur = player.position
                val garages = listOf(4, 11, 18, 25)
                val target = garages.firstOrNull { it > cur } ?: garages.first()
                val passedStart = target < cur
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(
                        position = target,
                        cash = list[turn].cash + if (passedStart) 200 else 0
                    )
                    s.copy(players = list)
                }
                resolveLanding(token, wasDoubles)
            }

            CardEffect.GetOutOfJailCard -> {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    list[turn] = list[turn].copy(jailFreeCards = list[turn].jailFreeCards + 1)
                    s.copy(players = list)
                }
                SoundEngine.playBuild()
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            is CardEffect.CollectFromAll -> {
                _uiState.update { s ->
                    val list = s.players.toMutableList()
                    var total = 0
                    list.forEachIndexed { idx, p ->
                        if (idx != turn && !p.isBankrupt) {
                            val give = eff.perPlayer.coerceAtMost(p.cash)
                            list[idx] = p.copy(cash = p.cash - give)
                            total += give
                        }
                    }
                    list[turn] = list[turn].copy(cash = list[turn].cash + total)
                    s.copy(players = list)
                }
                SoundEngine.playCoin()
                finishTurnOrExtraRoll(token, wasDoubles)
            }

            is CardEffect.PropertyRepairs -> {
                val s = _uiState.value
                var cost = 0
                s.owners.forEachIndexed { idx, o ->
                    if (o == turn) {
                        val lv = s.levels[idx]
                        cost += if (lv == 5) eff.perHotel else lv * eff.perHouse
                    }
                }
                if (cost > 0) {
                    payAmount(from = turn, to = null, amount = cost)
                }
                finishTurnOrExtraRoll(token, wasDoubles)
            }
        }
    }

    private suspend fun applyBuyDecision(token: Int, tile: BankTile, buy: Boolean) {
        val turn = _uiState.value.currentTurn
        val name = _uiState.value.players[turn].seat.name
        if (buy) {
            _uiState.update { s ->
                val list = s.players.toMutableList()
                list[turn] = list[turn].copy(cash = list[turn].cash - tile.price)
                val owners = s.owners.toMutableList()
                owners[tile.index] = turn
                s.copy(
                    players = list,
                    owners = owners,
                    eventLog = "$name اشترى ${tile.nameAr} 🎉"
                )
            }
            SoundEngine.playBuild()
        } else {
            _uiState.update { it.copy(eventLog = "$name فضّل يحتفظ بالكاش") }
        }
        finishTurnOrExtraRoll(token, lastRollWasDoubles())
    }

    private fun payAmount(from: Int, to: Int?, amount: Int) {
        _uiState.update { s ->
            val list = s.players.toMutableList()
            val payer = list[from]
            if (payer.cash >= amount) {
                list[from] = payer.copy(cash = payer.cash - amount)
                if (to != null) {
                    list[to] = list[to].copy(cash = list[to].cash + amount)
                    SoundEngine.playCoin()
                    s.copy(players = list)
                } else {
                    SoundEngine.playAlert()
                    s.copy(players = list, restStopPot = s.restStopPot + amount)
                }
            } else {
                // Auto-liquidate mortgaged/houses first before bankruptcy
                var cashNow = payer.cash
                val owners = s.owners.toMutableList()
                val levels = s.levels.toMutableList()
                val mort = s.mortgaged.toMutableList()

                // Sell houses first
                for (i in BANK_TILES.indices) {
                    while (owners[i] == from && levels[i] > 0 && cashNow < amount) {
                        levels[i]--
                        cashNow += BANK_TILES[i].buildCost / 2
                    }
                }
                // Mortgage unmortgaged properties
                for (i in BANK_TILES.indices) {
                    if (owners[i] == from && !mort[i] && cashNow < amount) {
                        mort[i] = true
                        cashNow += BANK_TILES[i].mortgageValue
                    }
                }

                if (cashNow >= amount) {
                    list[from] = payer.copy(cash = cashNow - amount)
                    if (to != null) {
                        list[to] = list[to].copy(cash = list[to].cash + amount)
                        s.copy(players = list, owners = owners, levels = levels, mortgaged = mort)
                    } else {
                        s.copy(
                            players = list,
                            owners = owners,
                            levels = levels,
                            mortgaged = mort,
                            restStopPot = s.restStopPot + amount
                        )
                    }
                } else {
                    // Bankrupt!
                    for (i in BANK_TILES.indices) {
                        if (owners[i] == from) {
                            owners[i] = null
                            levels[i] = 0
                            mort[i] = false
                        }
                    }
                    list[from] = payer.copy(cash = 0, isBankrupt = true)
                    var pot = s.restStopPot
                    if (to != null) {
                        list[to] = list[to].copy(cash = list[to].cash + cashNow)
                    } else {
                        pot += cashNow
                    }
                    SoundEngine.playSnake()
                    s.copy(
                        players = list,
                        owners = owners,
                        levels = levels,
                        mortgaged = mort,
                        restStopPot = pot,
                        eventLog = "💀 ${payer.seat.name} أعلن إفلاسه!"
                    )
                }
            }
        }
    }

    private suspend fun finishTurnOrExtraRoll(token: Int, wasDoubles: Boolean) {
        if (token != gameToken) return
        val s = _uiState.value
        val activeIndices = s.players.mapIndexedNotNull { idx, p -> if (!p.isBankrupt) idx else null }
        if (activeIndices.size <= 1) {
            val winnerIdx = activeIndices.firstOrNull() ?: 0
            val winner = s.players[winnerIdx]
            SoundEngine.playWinFanfare()
            onWinRecorded?.invoke()
            _uiState.update {
                it.copy(
                    winnerIndex = winnerIdx,
                    winnerSubtitle = "الرصيد: ${winner.cash}$"
                )
            }
            return
        }

        val currentPlayer = s.players[s.currentTurn]
        if (wasDoubles && !currentPlayer.isBankrupt && currentPlayer.jailTurns == 0 && s.doublesStreak in 1..2) {
            _uiState.update {
                it.copy(
                    awaitingRoll = true,
                    eventLog = "${currentPlayer.seat.name} جاب دبل! بيلعب رمية تانية 🎲"
                )
            }
            delay(500L)
            scheduleCpuIfNeeded(token)
            return
        }

        delay(if (currentPlayer.seat.isCpu) 500L else 700L)
        advanceTurn(token)
    }

    private fun advanceTurn(token: Int) {
        if (token != gameToken) return
        val s = _uiState.value
        val n = s.players.size
        var next = s.currentTurn
        do {
            next = (next + 1) % n
        } while (s.players[next].isBankrupt)

        val newRound = if (next <= s.currentTurn) s.round + 1 else s.round
        if (newRound > s.maxRounds) {
            val richest = s.players.indices
                .filter { !s.players[it].isBankrupt }
                .maxByOrNull { netWorth(s, it) } ?: 0
            SoundEngine.playWinFanfare()
            onWinRecorded?.invoke()
            _uiState.update {
                it.copy(
                    winnerIndex = richest,
                    winnerSubtitle = "انتهت اللفات! صافي الثروة: ${netWorth(s, richest)}$"
                )
            }
            return
        }

        // CPU smart building/unmortgaging before turn ends
        _uiState.update {
            it.copy(
                currentTurn = next,
                round = newRound,
                doublesStreak = 0,
                awaitingRoll = true
            )
        }
        scheduleCpuIfNeeded(token)
    }

    private fun scheduleCpuIfNeeded(token: Int) {
        val s = _uiState.value
        if (s.winnerIndex != null || !s.awaitingRoll) return
        val current = s.players.getOrNull(s.currentTurn) ?: return
        if (!current.seat.isCpu) return
        viewModelScope.launch {
            delay(450L)
            if (token != gameToken) return@launch
            cpuManageProperties(s.currentTurn)
            executeTurnRoll(token)
        }
    }

    private fun cpuManageProperties(playerIdx: Int) {
        if (difficulty == Difficulty.EASY) return
        // Unmortgage if plenty of cash
        for (i in BANK_TILES.indices) {
            val s = _uiState.value
            val cash = s.players.getOrNull(playerIdx)?.cash ?: return
            if (s.owners[i] == playerIdx && s.mortgaged[i]) {
                val cost = BANK_TILES[i].unmortgageCost
                if (cash - cost >= 350) {
                    _uiState.update { st ->
                        val list = st.players.toMutableList()
                        list[playerIdx] = list[playerIdx].copy(cash = list[playerIdx].cash - cost)
                        val mort = st.mortgaged.toMutableList()
                        mort[i] = false
                        st.copy(players = list, mortgaged = mort)
                    }
                }
            }
        }
        // Build houses if owning full color group
        for (i in BANK_TILES.indices) {
            val currentS = _uiState.value
            if (canBuildOn(currentS, playerIdx, i)) {
                val cost = BANK_TILES[i].buildCost
                val buffer = if (difficulty == Difficulty.HARD) 200 else 350
                if (currentS.players[playerIdx].cash - cost >= buffer) {
                    performBuild(i, cost, currentS.levels[i] == 4)
                    break
                }
            }
        }
    }

    private fun cpuShouldBuy(s: BankUiState, turn: Int, tile: BankTile): Boolean {
        val cash = s.players[turn].cash
        if (difficulty == Difficulty.EASY) return Random.nextBoolean()
        if (tile.kind == TileKind.GARAGE) return cash - tile.price >= 80
        val completesSet = tile.colorGroup != null && BANK_TILES.any {
            it.colorGroup == tile.colorGroup && it.index != tile.index && s.owners[it.index] == turn
        }
        if (completesSet) return cash - tile.price >= 50
        val minKeep = if (difficulty == Difficulty.HARD) 100 else 200
        return cash - tile.price >= minKeep
    }

    fun canBuildOn(s: BankUiState, playerIdx: Int, tileIndex: Int): Boolean {
        val tile = BANK_TILES[tileIndex]
        if (tile.kind != TileKind.CITY || tile.colorGroup == null) return false
        if (s.owners[tileIndex] != playerIdx || s.mortgaged[tileIndex]) return false
        if (s.levels[tileIndex] >= 5) return false
        val groupTiles = BANK_TILES.filter { it.colorGroup == tile.colorGroup }
        return groupTiles.all { s.owners[it.index] == playerIdx && !s.mortgaged[it.index] }
    }

    fun computeRent(s: BankUiState, tile: BankTile, ownerIdx: Int): Int {
        if (s.mortgaged[tile.index]) return 0
        return when (tile.kind) {
            TileKind.GARAGE -> {
                val count = BANK_TILES.count {
                    it.kind == TileKind.GARAGE && s.owners[it.index] == ownerIdx && !s.mortgaged[it.index]
                }
                when (count) {
                    1 -> 35
                    2 -> 75
                    3 -> 140
                    else -> 240
                }
            }
            TileKind.UTILITY -> {
                val count = BANK_TILES.count {
                    it.kind == TileKind.UTILITY && s.owners[it.index] == ownerIdx && !s.mortgaged[it.index]
                }
                val mult = if (count >= 2) 22 else 10
                (s.dice1 + s.dice2) * mult
            }
            TileKind.CITY -> {
                val groupTiles = BANK_TILES.filter { it.colorGroup == tile.colorGroup }
                val ownsAll = groupTiles.all { s.owners[it.index] == ownerIdx && !s.mortgaged[it.index] }
                val lv = s.levels[tile.index]
                val mult = when {
                    lv > 0 -> 2 + lv * 2
                    ownsAll -> 2
                    else -> 1
                }
                tile.baseRent * mult
            }
            else -> 0
        }
    }

    fun netWorth(s: BankUiState, playerIdx: Int): Int {
        var total = s.players[playerIdx].cash
        s.owners.forEachIndexed { i, owner ->
            if (owner == playerIdx) {
                val tile = BANK_TILES[i]
                total += if (s.mortgaged[i]) tile.mortgageValue else tile.price
                total += s.levels[i] * tile.buildCost
            }
        }
        return total
    }
}
