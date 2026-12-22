package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.model.AvatarStyle
import com.example.model.DiceSkin
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.LudoBoardSkin
import com.example.model.LudoPieceStyle
import com.example.model.OpponentMode
import com.example.ui.components.ArcadeButton
import com.example.ui.components.ArcadeButtonPalette
import com.example.ui.components.ArcadeCircleIconButton
import com.example.ui.components.ArcadeLabelButton
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.GraphicalDie
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.PlayerColors
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay

private enum class GameCategory(val labelAr: String) {
    ALL("الكل (6)"),
    BOARD("لوحة ونرد"),
    BRAIN("ذكاء وتحدي")
}

private fun gameCategory(type: GameType): GameCategory = when (type) {
    GameType.BANK, GameType.LUDO, GameType.SNAKES -> GameCategory.BOARD
    GameType.XO, GameType.CONNECT4, GameType.DOTS_BOXES -> GameCategory.BRAIN
}

private fun gameGradient(type: GameType): List<Color> = when (type) {
    GameType.BANK -> listOf(Color(0xFF6D28D9), Color(0xFF9333EA), Color(0xFFDB2777))
    GameType.LUDO -> listOf(Color(0xFF9333EA), Color(0xFFE11D48), Color(0xFFF59E0B))
    GameType.SNAKES -> listOf(Color(0xFF5B21B6), Color(0xFF0D9488), Color(0xFF10B981))
    GameType.XO -> listOf(Color(0xFF4C1D95), Color(0xFF6366F1), Color(0xFF0EA5E9))
    GameType.CONNECT4 -> listOf(Color(0xFF7E22CE), Color(0xFFD97706), Color(0xFFEF4444))
    GameType.DOTS_BOXES -> listOf(Color(0xFF581C87), Color(0xFF7C3AED), Color(0xFF2563EB))
}

private fun gameBadge(type: GameType): String? = when (type) {
    GameType.BANK -> "جراج واستراحة"
    GameType.LUDO -> "سكنات ملكية"
    GameType.CONNECT4 -> "جديد"
    GameType.DOTS_BOXES -> "جديد"
    GameType.XO -> "وضع لانهاية"
    else -> null
}

private fun prefersLandscape(type: GameType): Boolean = when (type) {
    GameType.BANK, GameType.LUDO, GameType.SNAKES, GameType.CONNECT4 -> true
    else -> false
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    prefs: AppPreferences,
    isDark: Boolean,
    mode: OpponentMode,
    playerCount: Int,
    difficulty: Difficulty,
    onModeChange: (OpponentMode) -> Unit,
    onPlayerCountChange: (Int) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit,
    onToggleMute: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectDiceSkin: (DiceSkin) -> Unit,
    onSelectAvatar: (AvatarStyle) -> Unit,
    onSelectLudoBoardSkin: (LudoBoardSkin) -> Unit,
    onSelectLudoPieceStyle: (LudoPieceStyle) -> Unit,
    onStartGame: (GameType) -> Unit
) {
    var showWardrobe by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(GameCategory.ALL) }
    var cardsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60)
        cardsVisible = true
    }

    val totalWins = prefs.winsByGame.values.sum()
    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == GameCategory.ALL) GameType.entries
        else GameType.entries.filter { gameCategory(it) == selectedCategory }
    }

    val floatAnim = rememberInfiniteTransition(label = "hub_float")
    val floatY by floatAnim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2100), RepeatMode.Reverse),
        label = "floatY"
    )

    val purpleChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = Color.White,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        labelColor = MaterialTheme.colorScheme.onSurface
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Action Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            shadowElevation = 4.dp,
                            modifier = Modifier.clickable { showWardrobe = true }
                        ) {
                            CartoonAvatar(
                                avatar = prefs.playerAvatar,
                                color = PlayerColors[0],
                                size = 44.dp,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "لمة ألعاب",
                                fontFamily = LalezarFamily,
                                fontSize = 36.sp,
                                lineHeight = 38.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = WarmGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "انتصاراتك: $totalWins",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ArcadeCircleIconButton(
                            icon = Icons.Default.Palette,
                            contentDescription = "خزانة السكنات",
                            onClick = { showWardrobe = true },
                            palette = ArcadeButtonPalette.PINK,
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("open_wardrobe_button")
                        )
                        ArcadeCircleIconButton(
                            icon = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تبديل المظهر",
                            onClick = onToggleTheme,
                            palette = if (isDark) ArcadeButtonPalette.GOLD else ArcadeButtonPalette.CYAN,
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("theme_toggle_button")
                        )
                        ArcadeCircleIconButton(
                            icon = if (prefs.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "الصوت",
                            onClick = onToggleMute,
                            palette = if (prefs.isMuted) ArcadeButtonPalette.CORAL else ArcadeButtonPalette.EMERALD,
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("hub_sound_button")
                        )
                    }
                }
            }

            // Purple Animated Hero Showcase Banner (Wardrobe + Quick Play Bank)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { showWardrobe = true }
                        .testTag("wardrobe_banner")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF5B21B6),
                                        Color(0xFF7C3AED),
                                        Color(0xFFC026D3)
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x38FFFFFF)
                                ) {
                                    Text(
                                        text = "✨ خزانة السكنات الموف",
                                        fontSize = 11.sp,
                                        color = WarmGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "خصّص نردك وشخصيتك",
                                    fontFamily = LalezarFamily,
                                    fontSize = 23.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "${prefs.diceSkin.labelAr} · ${prefs.playerAvatar.labelAr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFF3E8FF)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.offset(y = floatY.dp)
                            ) {
                                GraphicalDie(value = 6, skin = prefs.diceSkin, size = 44.dp)
                                GraphicalDie(value = 4, skin = prefs.diceSkin, size = 34.dp)
                            }
                        }
                    }
                }
            }

            // Redesigned Colorful 3D Game Setup Panel
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎮 جهّز الجيم",
                                fontFamily = LalezarFamily,
                                fontSize = 22.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                            ) {
                                Text(
                                    text = "$playerCount لاعبين" +
                                        if (mode == OpponentMode.CPU) " · ${difficulty.labelAr}" else " · وجهاً لوجه",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 1. Opponent Mode (Big 3D Toggle Buttons)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "هتلعب ضد مين؟",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val cpuSelected = mode == OpponentMode.CPU
                                ArcadeButton(
                                    onClick = { onModeChange(OpponentMode.CPU) },
                                    palette = if (cpuSelected) ArcadeButtonPalette.PURPLE else ArcadeButtonPalette.SLATE,
                                    cornerRadius = 18.dp,
                                    lipHeight = if (cpuSelected) 5.dp else 3.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_${OpponentMode.CPU.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SmartToy,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ضد الكمبيوتر",
                                            fontFamily = LalezarFamily,
                                            fontSize = 16.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "ذكاء اصطناعي",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }
                                    if (cpuSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "محدد",
                                            tint = WarmGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                val friendSelected = mode == OpponentMode.PASS_AND_PLAY
                                ArcadeButton(
                                    onClick = { onModeChange(OpponentMode.PASS_AND_PLAY) },
                                    palette = if (friendSelected) ArcadeButtonPalette.PINK else ArcadeButtonPalette.SLATE,
                                    cornerRadius = 18.dp,
                                    lipHeight = if (friendSelected) 5.dp else 3.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_${OpponentMode.PASS_AND_PLAY.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ضد صاحبك",
                                            fontFamily = LalezarFamily,
                                            fontSize = 16.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "نفس الجهاز",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1
                                        )
                                    }
                                    if (friendSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "محدد",
                                            tint = WarmGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Player Count (Chunky Multi-color 3D Pills)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "عدد اللاعبين",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val counts = listOf(
                                    Triple(2, "٢ لاعبين", ArcadeButtonPalette.CYAN),
                                    Triple(3, "٣ لاعبين", ArcadeButtonPalette.EMERALD),
                                    Triple(4, "٤ لاعبين", ArcadeButtonPalette.GOLD)
                                )
                                counts.forEach { (cnt, label, activePalette) ->
                                    val selected = cnt == playerCount
                                    val pal = if (selected) activePalette else ArcadeButtonPalette.SLATE
                                    ArcadeButton(
                                        onClick = { onPlayerCountChange(cnt) },
                                        palette = pal,
                                        cornerRadius = 15.dp,
                                        lipHeight = if (selected) 5.dp else 2.dp,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("players_$cnt")
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "●".repeat(cnt),
                                                fontSize = 9.sp,
                                                color = pal.contentColor.copy(alpha = 0.9f),
                                                lineHeight = 11.sp
                                            )
                                            Text(
                                                text = label,
                                                fontFamily = LalezarFamily,
                                                fontSize = 15.sp,
                                                color = pal.contentColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Difficulty (Animated multi-color 3D buttons when vs CPU)
                        AnimatedVisibility(visible = mode == OpponentMode.CPU) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "مستوى صعوبة الكمبيوتر",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Difficulty.entries.forEach { d ->
                                        val selected = d == difficulty
                                        val (emoji, activePalette) = when (d) {
                                            Difficulty.EASY -> "🌱" to ArcadeButtonPalette.EMERALD
                                            Difficulty.MEDIUM -> "🔥" to ArcadeButtonPalette.GOLD
                                            Difficulty.HARD -> "⚡" to ArcadeButtonPalette.CRIMSON
                                        }
                                        val pal = if (selected) activePalette else ArcadeButtonPalette.SLATE
                                        ArcadeButton(
                                            onClick = { onDifficultyChange(d) },
                                            palette = pal,
                                            cornerRadius = 15.dp,
                                            lipHeight = if (selected) 5.dp else 2.dp,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("diff_${d.name}")
                                        ) {
                                            Text(text = emoji, fontSize = 14.sp)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = d.labelAr,
                                                fontFamily = LalezarFamily,
                                                fontSize = 15.sp,
                                                color = pal.contentColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Colorful 3D Category filter tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GameCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        val activePalette = when (cat) {
                            GameCategory.ALL -> ArcadeButtonPalette.PURPLE
                            GameCategory.BOARD -> ArcadeButtonPalette.CYAN
                            GameCategory.BRAIN -> ArcadeButtonPalette.PINK
                        }
                        ArcadeLabelButton(
                            text = cat.labelAr,
                            onClick = { selectedCategory = cat },
                            palette = if (selected) activePalette else ArcadeButtonPalette.SLATE,
                            fontSize = 14.sp,
                            cornerRadius = 14.dp,
                            lipHeight = if (selected) 4.dp else 2.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cat_${cat.name}")
                        )
                    }
                }
            }

            // Staggered Animated Game Cards
            itemsIndexed(filteredGames, key = { _, g -> g.name }) { index, game ->
                AnimatedVisibility(
                    visible = cardsVisible,
                    enter = fadeIn(tween(240, delayMillis = index * 55)) +
                        slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(dampingRatio = 0.72f)
                        )
                ) {
                    GameMenuCard(
                        game = game,
                        wins = prefs.winsByGame[game] ?: 0,
                        onClick = { onStartGame(game) }
                    )
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }

    if (showWardrobe) {
        ModalBottomSheet(
            onDismissRequest = { showWardrobe = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("🎨 خزانة السكنات والشخصيات", fontFamily = LalezarFamily, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)

                Text("سكن النرد", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DiceSkin.entries.forEach { skin ->
                        val selected = skin == prefs.diceSkin
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .clickable { onSelectDiceSkin(skin) }
                                .testTag("dice_skin_${skin.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GraphicalDie(value = 5, skin = skin, size = 38.dp)
                                Text(skin.labelAr, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text("شخصيتك في الألعاب", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AvatarStyle.entries.forEach { av ->
                        val selected = av == prefs.playerAvatar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .clickable { onSelectAvatar(av) }
                                .testTag("avatar_skin_${av.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CartoonAvatar(avatar = av, color = PlayerColors[0], size = 36.dp)
                                Text(av.labelAr, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text("سكن لوحة اللودو", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LudoBoardSkin.entries.forEach { bSkin ->
                        FilterChip(
                            selected = bSkin == prefs.ludoBoardSkin,
                            onClick = { onSelectLudoBoardSkin(bSkin) },
                            colors = purpleChipColors,
                            label = { Text(bSkin.labelAr) }
                        )
                    }
                }

                Text("سكن قطع اللودو", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LudoPieceStyle.entries.forEach { pStyle ->
                        FilterChip(
                            selected = pStyle == prefs.ludoPieceStyle,
                            onClick = { onSelectLudoPieceStyle(pStyle) },
                            colors = purpleChipColors,
                            label = { Text(pStyle.labelAr) }
                        )
                    }
                }
                ArcadeLabelButton(
                    text = "تم وحفظ الاختيار",
                    emoji = "✅",
                    onClick = { showWardrobe = false },
                    palette = ArcadeButtonPalette.EMERALD,
                    fontSize = 18.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun GameMenuCard(
    game: GameType,
    wins: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "card_press"
    )
    val grad = gameGradient(game)
    val badge = gameBadge(game)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("game_card_${game.name}"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0x40FFFFFF)),
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(grad))
                .padding(horizontal = 16.dp, vertical = 15.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0x33FFFFFF),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = game.emoji, fontSize = 32.sp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = game.titleAr,
                            fontFamily = LalezarFamily,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                        if (badge != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x4A000000)
                            ) {
                                Text(
                                    text = badge,
                                    fontSize = 10.sp,
                                    color = WarmGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = game.subtitleAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${game.minPlayers}-${game.maxPlayers} لاعبين",
                            fontSize = 11.sp,
                            color = Color(0xFFE9D5FF),
                            fontWeight = FontWeight.Bold
                        )
                        if (prefersLandscape(game)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0x38000000)
                            ) {
                                Text(
                                    text = "📐 أفقي",
                                    fontSize = 10.sp,
                                    color = Color(0xFFBAE6FD),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (wins > 0) {
                            Text(
                                text = "· 🏆 $wins فوز",
                                fontSize = 11.sp,
                                color = WarmGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = WarmGold,
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "ابدأ",
                            tint = Color(0xFF3B1D00),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
