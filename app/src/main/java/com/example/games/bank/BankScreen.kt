package com.example.games.bank

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.DiceSkin
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.PlayerSeat
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.DiceMascotControlBar
import com.example.ui.components.GameTopBar
import com.example.ui.components.VictoryOverlay
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.WarmGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankScreen(
    seats: List<PlayerSeat>,
    difficulty: Difficulty,
    diceSkin: DiceSkin,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onWinRecorded: () -> Unit,
    onBack: () -> Unit,
    viewModel: BankViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(seats, difficulty) {
        viewModel.startNewGame(seats, difficulty, onWinRecorded)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val currentPlayer = state.players.getOrNull(state.currentTurn)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameTopBar(
                title = GameType.BANK.titleAr,
                rulesText = GameType.BANK.rulesAr,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onBack = onBack
            )

            // 8x8 Bank Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BankBoardView(
                    state = state,
                    onTileClick = { viewModel.inspectTile(it) },
                    onOpenManage = { viewModel.toggleManageSheet(true) }
                )
            }

            // Action chips / Prompt quick bar if human has prompt or manage button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleManageSheet(true) },
                    enabled = currentPlayer != null && !currentPlayer.seat.isCpu && !state.isMoving && !state.isRolling,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bank_manage_properties_button")
                ) {
                    Icon(Icons.Default.HomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إدارة أملاكي")
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = "🅿️ صندوق الاستراحة: ${state.restStopPot}$",
                        color = WarmGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            DiceMascotControlBar(
                message = state.eventLog,
                activeSeat = currentPlayer?.seat,
                diceValues = listOf(state.dice1, state.dice2),
                diceSkin = diceSkin,
                isRolling = state.isRolling,
                canRoll = state.awaitingRoll && currentPlayer?.seat?.isCpu == false && state.prompt == null,
                rollButtonText = "ارمي النردين",
                onRoll = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.rollDice()
                }
            )
        }

        // Interactive decision dialogs
        when (val prompt = state.prompt) {
            is BankPrompt.BuyTile -> {
                AlertDialog(
                    onDismissRequest = { viewModel.respondBuy(false) },
                    title = {
                        Text(
                            text = "${prompt.tile.icon} ${prompt.tile.nameAr}",
                            fontFamily = LalezarFamily,
                            fontSize = 24.sp
                        )
                    },
                    text = {
                        val extra = when (prompt.tile.kind) {
                            TileKind.GARAGE -> "الجراج يضاعف الإيجار كلما زادت جراجاتك، ويمنحك تنقل سريع ومكافأة 50$!"
                            TileKind.UTILITY -> "إيجار المرفق يساوي مجموع النردين × 10 (أو × 22 لو تملك المرفقين)."
                            else -> "الإيجار الأساسي ${prompt.tile.baseRent}$ (يتضاعف عند جمع كل مدن اللون)."
                        }
                        Text("السعر: ${prompt.tile.price}$\n$extra")
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.respondBuy(true) },
                            modifier = Modifier.testTag("bank_buy_confirm")
                        ) {
                            Text("اشتري (${prompt.tile.price}$)")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { viewModel.respondBuy(false) },
                            modifier = Modifier.testTag("bank_buy_skip")
                        ) {
                            Text("لا شكراً")
                        }
                    }
                )
            }

            is BankPrompt.BuildOrUpgrade -> {
                val label = if (prompt.isHotel) "فندق 🏨" else "بيت 🏠"
                AlertDialog(
                    onDismissRequest = { viewModel.respondBuild(false) },
                    title = { Text("تطوير ${prompt.tile.nameAr}", fontFamily = LalezarFamily) },
                    text = { Text("هل تريد بناء $label مقابل ${prompt.cost}$ لرفع الإيجار؟") },
                    confirmButton = {
                        Button(onClick = { viewModel.respondBuild(true) }) {
                            Text("ابني الآن")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.respondBuild(false) }) {
                            Text("لاحقاً")
                        }
                    }
                )
            }

            is BankPrompt.RestStopChoice -> {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("🅿️ الاستراحة الكبرى!", fontFamily = LalezarFamily, fontSize = 25.sp) },
                    text = {
                        Text("مبروك! ربحت ${prompt.potCollected}$ من صندوق الاستراحة!\nاختر هديتك الإضافية:")
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.respondRestStop(chooseShield = true) }) {
                            Text("🛡️ درع حماية إيجار")
                        }
                    },
                    dismissButton = {
                        OutlinedButton(onClick = { viewModel.respondRestStop(chooseShield = false) }) {
                            Text("⚡ +80$ كاش")
                        }
                    }
                )
            }

            is BankPrompt.GaragePerkChoice -> {
                AlertDialog(
                    onDismissRequest = { viewModel.respondGaragePerk(null) },
                    title = { Text("${prompt.currentGarage.icon} ${prompt.currentGarage.nameAr}", fontFamily = LalezarFamily) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("وصلت جراجك! احصل على أرباح التذاكر (+50$) أو انتقل سريعاً لجراج آخر تملكه:")
                            prompt.otherGarages.forEach { dest ->
                                Button(
                                    onClick = { viewModel.respondGaragePerk(dest.index) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${dest.icon} انتقل إلى ${dest.nameAr}")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.respondGaragePerk(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin)
                        ) {
                            Text("استلم +50$ كاش")
                        }
                    }
                )
            }

            is BankPrompt.JailDecision -> {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("🔒 أنت في السجن", fontFamily = LalezarFamily) },
                    text = { Text("اختر طريقة الخروج من السجن:") },
                    confirmButton = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (prompt.hasFreeCard) {
                                Button(
                                    onClick = { viewModel.respondJail("CARD") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("🗝️ استخدم بطاقة الإفراج")
                                }
                            }
                            if ((currentPlayer?.cash ?: 0) >= prompt.bailCost) {
                                Button(
                                    onClick = { viewModel.respondJail("BAIL") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("ادفع كفالة ${prompt.bailCost}$")
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.respondJail("ROLL") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🎲 حاول تجيب دبل")
                            }
                        }
                    }
                )
            }

            null -> Unit
        }

        // Tile Inspector Dialog
        state.inspectedTile?.let { tile ->
            val ownerIdx = state.owners[tile.index]
            val ownerName = ownerIdx?.let { state.players[it].seat.name } ?: "بدون مالك"
            AlertDialog(
                onDismissRequest = { viewModel.inspectTile(null) },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tile.colorGroup != null) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(tile.colorGroup.color)
                            )
                        }
                        Text("${tile.icon} ${tile.nameAr}", fontFamily = LalezarFamily)
                    }
                },
                text = {
                    if (tile.isOwnable) {
                        val currentRent = if (ownerIdx != null) viewModel.computeRent(state, tile, ownerIdx) else tile.baseRent
                        val status = if (state.mortgaged[tile.index]) "مرةون" else "نشط"
                        Text(
                            "المالك: $ownerName ($status)\n" +
                                "سعر الشراء: ${tile.price}$\n" +
                                "الإيجار الحالي: $currentRent$\n" +
                                if (tile.kind == TileKind.CITY) {
                                    "تكلفة البناء: ${tile.buildCost}$\nالمباني: ${state.levels[tile.index]}/5"
                                } else ""
                        )
                    } else {
                        Text(
                            when (tile.kind) {
                                TileKind.REST_STOP -> "الاستراحة الكبرى: تجمع كل الضرائب والغرامات! الرصيد الحالي: ${state.restStopPot}$"
                                TileKind.TAX -> "ضريبة بمقدار ${tile.price}$ تذهب مباشرة لصندوق الاستراحة."
                                TileKind.START -> "تحصل على +200$ عند المرور و+300$ عند الوقوف هنا."
                                TileKind.GO_TO_JAIL -> "ينقلك فوراً إلى السجن!"
                                TileKind.JAIL -> "زيارة عادية للسجن ما لم تكن مسجوناً."
                                else -> "اسحب بطاقة حظ أو فرصة قد تغير مجرى اللعب!"
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.inspectTile(null) }) {
                        Text("إغلاق")
                    }
                }
            )
        }

        // Property Management ModalBottomSheet
        if (state.showManageSheet && currentPlayer != null) {
            ModalBottomSheet(onDismissRequest = { viewModel.toggleManageSheet(false) }) {
                val ownedIndices = BANK_TILES.indices.filter { state.owners[it] == state.currentTurn }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "أملاك ${currentPlayer.seat.name} (${currentPlayer.cash}$)",
                        fontFamily = LalezarFamily,
                        fontSize = 24.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    if (ownedIndices.isEmpty()) {
                        Text(
                            text = "لا تملك أي مدن أو جراجات بعد. اشترِ عند النزول عليها!",
                            modifier = Modifier.padding(vertical = 24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.height(340.dp)
                        ) {
                            items(ownedIndices) { idx ->
                                val tile = BANK_TILES[idx]
                                val lv = state.levels[idx]
                                val isMort = state.mortgaged[idx]
                                val canBuild = viewModel.canBuildOn(state, state.currentTurn, idx) &&
                                    currentPlayer.cash >= tile.buildCost
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(tile.colorGroup?.color ?: Color(0xFF475569))
                                            )
                                            Column {
                                                Text(
                                                    text = "${tile.icon} ${tile.nameAr}",
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val tag = when {
                                                    isMort -> "مرةون"
                                                    lv == 5 -> "🏨 فندق"
                                                    lv > 0 -> "🏠".repeat(lv)
                                                    else -> "إيجار: ${viewModel.computeRent(state, tile, state.currentTurn)}$"
                                                }
                                                Text(tag, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (tile.kind == TileKind.CITY && canBuild) {
                                                Button(
                                                    onClick = { viewModel.buildHouseOnTile(idx) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(if (lv == 4) "🏨 ${tile.buildCost}$" else "+🏠 ${tile.buildCost}$", fontSize = 12.sp)
                                                }
                                            }
                                            if (lv > 0) {
                                                OutlinedButton(
                                                    onClick = { viewModel.sellHouseOnTile(idx) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text("بيع", fontSize = 12.sp)
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { viewModel.toggleMortgage(idx) },
                                                    enabled = !isMort || currentPlayer.cash >= tile.unmortgageCost,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(if (isMort) "فك ${tile.unmortgageCost}$" else "رهن +${tile.mortgageValue}$", fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Victory Screen
        state.winnerIndex?.let { wIdx ->
            val winner = state.players[wIdx]
            VictoryOverlay(
                winnerTitle = if (winner.seat.name == "أنت") "مبروك! كسبت بنك الحظ 🎉" else "${winner.seat.name} فاز ببنك الحظ!",
                subtitle = state.winnerSubtitle,
                onPlayAgain = { viewModel.startNewGame(seats, difficulty, onWinRecorded) },
                onExit = onBack
            )
        }
    }
}

@Composable
private fun BankBoardView(
    state: BankUiState,
    onTileClick: (BankTile) -> Unit,
    onOpenManage: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF3E2712))
                .border(4.dp, Color(0xFFB47B38), RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            val boardSize = maxWidth
            val cellSize = boardSize / 8f

            // Render 28 perimeter tiles
            BANK_TILES.forEach { tile ->
                val (r, c) = tileGridPos(tile.index)
                val owner = state.owners[tile.index]
                val level = state.levels[tile.index]
                val isMortgaged = state.mortgaged[tile.index]
                val borderColor = owner?.let { state.players[it].seat.color } ?: Color(0x55000000)

                Box(
                    modifier = Modifier
                        .offset(x = cellSize * c, y = cellSize * r)
                        .size(cellSize)
                        .padding(1.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                tile.kind == TileKind.REST_STOP -> Color(0xFFDCFCE7)
                                tile.kind == TileKind.GARAGE -> Color(0xFFE0F2FE)
                                isMortgaged -> Color(0xFFCBD5E1)
                                else -> Color(0xFFFFF8E6)
                            }
                        )
                        .border(
                            width = if (owner != null) 2.5.dp else 0.7.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onTileClick(tile) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (tile.colorGroup != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(cellSize * 0.24f)
                                    .background(tile.colorGroup.color)
                            )
                        } else if (tile.icon.isNotEmpty()) {
                            Text(
                                text = tile.icon,
                                fontSize = (cellSize.value * 0.3f).sp,
                                lineHeight = (cellSize.value * 0.34f).sp
                            )
                        }

                        Text(
                            text = tile.nameAr,
                            fontSize = (cellSize.value * 0.175f).coerceIn(6.5f, 10.5f).sp,
                            lineHeight = (cellSize.value * 0.20f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 1.dp)
                        )

                        if (level > 0) {
                            Text(
                                text = if (level == 5) "🏨" else "🏠".repeat(level),
                                fontSize = (cellSize.value * 0.17f).sp,
                                lineHeight = (cellSize.value * 0.18f).sp
                            )
                        } else if (tile.isOwnable) {
                            Text(
                                text = if (isMortgaged) "مرهون" else "${tile.price}$",
                                fontSize = (cellSize.value * 0.16f).coerceIn(6f, 9f).sp,
                                color = Color(0xFF475569),
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Spacer(Modifier.height(1.dp))
                        }
                    }
                }
            }

            // Center 6x6 Dashboard
            Box(
                modifier = Modifier
                    .offset(x = cellSize, y = cellSize)
                    .size(cellSize * 6f)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0F766E), Color(0xFF1E3A8A))
                        )
                    )
                    .clickable { onOpenManage() }
                    .padding(8.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "بنك الحظ · لفة ${state.round}/${state.maxRounds}",
                            fontFamily = LalezarFamily,
                            fontSize = 18.sp,
                            color = WarmGold
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            state.players.forEachIndexed { idx, p ->
                                val active = idx == state.currentTurn
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) Color(0x44FFFFFF) else Color(0x22000000),
                                    border = if (active) BorderStroke(1.dp, WarmGold) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (p.isBankrupt) 0.35f else 1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            CartoonAvatar(
                                                avatar = p.seat.avatar,
                                                color = p.seat.color,
                                                size = 20.dp
                                            )
                                            Text(
                                                text = p.seat.name +
                                                    (if (p.hasRentShield) " 🛡️" else "") +
                                                    (if (p.jailTurns > 0) " 🔒" else ""),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = if (p.isBankrupt) "مفلس" else "${p.cash}$",
                                            color = WarmGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "اضغط على أي مربع للتفاصيل",
                            fontSize = 10.sp,
                            color = Color(0xCCFFFFFF)
                        )
                    }
                }
            }

            // Animated Player Tokens over the perimeter
            val offsets = listOf(
                0.22f to 0.28f,
                0.72f to 0.28f,
                0.22f to 0.74f,
                0.72f to 0.74f
            )
            state.players.forEachIndexed { idx, p ->
                if (!p.isBankrupt) {
                    val (r, c) = tileGridPos(p.position)
                    val (ox, oy) = offsets[idx % offsets.size]
                    val tokenSize = cellSize * 0.48f
                    CartoonAvatar(
                        avatar = p.seat.avatar,
                        color = p.seat.color,
                        size = tokenSize,
                        isActive = idx == state.currentTurn,
                        modifier = Modifier.offset(
                            x = cellSize * c + cellSize * ox - tokenSize / 2,
                            y = cellSize * r + cellSize * oy - tokenSize / 2
                        )
                    )
                }
            }
        }
    }
}
