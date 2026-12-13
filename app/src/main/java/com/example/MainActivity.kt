package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.SoundEngine
import com.example.data.AppPreferences
import com.example.data.PreferencesStore
import com.example.games.bank.BankScreen
import com.example.games.connect4.Connect4Screen
import com.example.games.dots.DotsBoxesScreen
import com.example.games.ludo.LudoScreen
import com.example.games.snakes.SnakesScreen
import com.example.games.xo.XoScreen
import com.example.model.Difficulty
import com.example.model.GameType
import com.example.model.OpponentMode
import com.example.model.buildSeats
import com.example.ui.HubScreen
import com.example.ui.components.AnimatedArcadeBackground
import com.example.ui.theme.LammaGamesTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = PreferencesStore(applicationContext)

        setContent {
            val prefs by store.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val systemDark = isSystemInDarkTheme()
            val isDark = prefs.darkModeOverride ?: systemDark
            val scope = rememberCoroutineScope()

            LaunchedEffect(prefs.isMuted) {
                SoundEngine.isMuted = prefs.isMuted
            }

            LammaGamesTheme(darkTheme = isDark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AnimatedArcadeBackground(isDark = isDark) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                        ) {
                            val navController = rememberNavController()
                            var mode by rememberSaveable { mutableStateOf(OpponentMode.CPU) }
                            var playerCount by rememberSaveable { mutableIntStateOf(2) }
                            var difficulty by rememberSaveable { mutableStateOf(Difficulty.MEDIUM) }

                            val toggleMute: () -> Unit = {
                                scope.launch { store.setMuted(!prefs.isMuted) }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = "hub"
                            ) {
                                composable("hub") {
                                    HubScreen(
                                        prefs = prefs,
                                        isDark = isDark,
                                        mode = mode,
                                        playerCount = playerCount,
                                        difficulty = difficulty,
                                        onModeChange = { mode = it },
                                        onPlayerCountChange = { playerCount = it },
                                        onDifficultyChange = { difficulty = it },
                                        onToggleMute = toggleMute,
                                        onToggleTheme = {
                                            scope.launch { store.toggleTheme(isDark) }
                                        },
                                        onSelectDiceSkin = { skin ->
                                            scope.launch { store.setDiceSkin(skin) }
                                        },
                                        onSelectAvatar = { av ->
                                            scope.launch { store.setPlayerAvatar(av) }
                                        },
                                        onSelectLudoBoardSkin = { bSkin ->
                                            scope.launch { store.setLudoBoardSkin(bSkin) }
                                        },
                                        onSelectLudoPieceStyle = { pStyle ->
                                            scope.launch { store.setLudoPieceStyle(pStyle) }
                                        },
                                        onStartGame = { game ->
                                            navController.navigate("game/${game.name}")
                                        }
                                    )
                                }

                                composable("game/${GameType.BANK.name}") {
                                    val seats = remember(mode, playerCount, prefs.playerAvatar) {
                                        buildSeats(GameType.BANK, mode, playerCount, prefs.playerAvatar)
                                    }
                                    BankScreen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        diceSkin = prefs.diceSkin,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.BANK) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("game/${GameType.LUDO.name}") {
                                    val seats = remember(mode, playerCount, prefs.playerAvatar) {
                                        buildSeats(GameType.LUDO, mode, playerCount, prefs.playerAvatar)
                                    }
                                    LudoScreen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        diceSkin = prefs.diceSkin,
                                        boardSkin = prefs.ludoBoardSkin,
                                        pieceStyle = prefs.ludoPieceStyle,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onSelectBoardSkin = { scope.launch { store.setLudoBoardSkin(it) } },
                                        onSelectPieceStyle = { scope.launch { store.setLudoPieceStyle(it) } },
                                        onSelectDiceSkin = { scope.launch { store.setDiceSkin(it) } },
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.LUDO) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("game/${GameType.SNAKES.name}") {
                                    val seats = remember(mode, playerCount, prefs.playerAvatar) {
                                        buildSeats(GameType.SNAKES, mode, playerCount, prefs.playerAvatar)
                                    }
                                    SnakesScreen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        diceSkin = prefs.diceSkin,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.SNAKES) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("game/${GameType.XO.name}") {
                                    val seats = remember(mode, prefs.playerAvatar) {
                                        buildSeats(GameType.XO, mode, 2, prefs.playerAvatar)
                                    }
                                    XoScreen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.XO) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("game/${GameType.CONNECT4.name}") {
                                    val seats = remember(mode, prefs.playerAvatar) {
                                        buildSeats(GameType.CONNECT4, mode, 2, prefs.playerAvatar)
                                    }
                                    Connect4Screen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.CONNECT4) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("game/${GameType.DOTS_BOXES.name}") {
                                    val seats = remember(mode, playerCount, prefs.playerAvatar) {
                                        buildSeats(GameType.DOTS_BOXES, mode, playerCount, prefs.playerAvatar)
                                    }
                                    DotsBoxesScreen(
                                        seats = seats,
                                        difficulty = difficulty,
                                        isMuted = prefs.isMuted,
                                        onToggleMute = toggleMute,
                                        onWinRecorded = {
                                            scope.launch { store.incrementWin(GameType.DOTS_BOXES) }
                                        },
                                        onBack = { navController.popBackStack() }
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
