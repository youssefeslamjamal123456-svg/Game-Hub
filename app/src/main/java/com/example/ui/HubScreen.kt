package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.CartoonAvatar
import com.example.ui.components.GraphicalDie
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.PlayerColors
import com.example.ui.theme.WarmGold

private fun gameGradient(type: GameType): List<Color> = when (type) {
    GameType.BANK -> listOf(Color(0xFF7C3AED), Color(0xFFEC4899))
    GameType.LUDO -> listOf(Color(0xFFE11D48), Color(0xFFF59E0B))
    GameType.SNAKES -> listOf(Color(0xFF16A34A), Color(0xFF0EA5A4))
    GameType.XO -> listOf(Color(0xFF0EA5E9), Color(0xFF6366F1))
    GameType.CONNECT4 -> listOf(Color(0xFFD97706), Color(0xFFEF4444))
    GameType.DOTS_BOXES -> listOf(Color(0xFF0F766E), Color(0xFF2563EB))
}

private fun gameBadge(type: GameType): String? = when (type) {
    GameType.BANK -> "مطور: جراج واستراحة"
    GameType.LUDO -> "سكنات جديدة"
    GameType.CONNECT4, GameType.DOTS_BOXES -> "لعبة جديدة ✨"
    else -> null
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
            // App Title + Quick Actions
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
                        CartoonAvatar(
                            avatar = prefs.playerAvatar,
                            color = PlayerColors[0],
                            size = 44.dp
                        )
                        Column {
                            Text(
                                text = "لمة ألعاب",
                                fontFamily = LalezarFamily,
                                fontSize = 36.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "6 ألعاب جماعية وذكية",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showWardrobe = true },
                            modifier = Modifier.testTag("open_wardrobe_button")
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = "خزانة السكنات")
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "تبديل المظهر"
                            )
                        }
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("hub_sound_button")
                        ) {
                            Icon(
                                imageVector = if (prefs.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "الصوت"
                            )
                        }
                    }
                }
            }

            // Wardrobe banner with live dice & avatar preview
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showWardrobe = true }
                        .testTag("wardrobe_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GraphicalDie(value = 6, skin = prefs.diceSkin, size = 38.dp)
                            Column {
                                Text(
                                    text = "خزانة السكنات والشخصيات",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${prefs.diceSkin.labelAr} · ${prefs.playerAvatar.labelAr} · ${prefs.ludoBoardSkin.labelAr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showWardrobe = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("تخصيص")
                        }
                    }
                }
            }

            // Settings Panel
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("طريقة اللعب", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OpponentMode.entries.forEach { m ->
                                FilterChip(
                                    selected = m == mode,
                                    onClick = { onModeChange(m) },
                                    label = { Text(m.labelAr) },
                                    modifier = Modifier.testTag("mode_${m.name}")
                                )
                            }
                        }

                        Text("عدد اللاعبين (في الألعاب الجماعية)", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2 to "٢ لاعبين", 3 to "٣ لاعبين", 4 to "٤ لاعبين").forEach { (cnt, label) ->
                                FilterChip(
                                    selected = cnt == playerCount,
                                    onClick = { onPlayerCountChange(cnt) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("players_$cnt")
                                )
                            }
                        }

                        AnimatedVisibility(visible = mode == OpponentMode.CPU) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("صعوبة الكمبيوتر", fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Difficulty.entries.forEach { d ->
                                        FilterChip(
                                            selected = d == difficulty,
                                            onClick = { onDifficultyChange(d) },
                                            label = { Text(d.labelAr) },
                                            modifier = Modifier.testTag("diff_${d.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6 Game Cards
            items(GameType.entries) { game ->
                val grad = gameGradient(game)
                val badge = gameBadge(game)
                val wins = prefs.winsByGame[game] ?: 0

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onStartGame(game) }
                        .testTag("game_card_${game.name}"),
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(grad))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = game.emoji, fontSize = 38.sp)
                            Column(modifier = Modifier.weight(1f)) {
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
                                            color = Color(0x44000000)
                                        ) {
                                            Text(
                                                text = badge,
                                                fontSize = 11.sp,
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
                            }
                            if (wins > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x38000000)
                                ) {
                                    Text(
                                        text = "🏆 $wins",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showWardrobe) {
        ModalBottomSheet(onDismissRequest = { showWardrobe = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("خزانة السكنات والشخصيات", fontFamily = LalezarFamily, fontSize = 26.sp)

                // Dice Skins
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

                // Character Skins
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

                // Ludo Board Skins
                Text("سكن لوحة اللودو", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LudoBoardSkin.entries.forEach { bSkin ->
                        FilterChip(
                            selected = bSkin == prefs.ludoBoardSkin,
                            onClick = { onSelectLudoBoardSkin(bSkin) },
                            label = { Text(bSkin.labelAr) }
                        )
                    }
                }

                // Ludo Piece Styles
                Text("سكن قطع اللودو", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LudoPieceStyle.entries.forEach { pStyle ->
                        FilterChip(
                            selected = pStyle == prefs.ludoPieceStyle,
                            onClick = { onSelectLudoPieceStyle(pStyle) },
                            label = { Text(pStyle.labelAr) }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
