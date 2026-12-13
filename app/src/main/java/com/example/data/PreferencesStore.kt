package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AvatarStyle
import com.example.model.DiceSkin
import com.example.model.GameType
import com.example.model.LudoBoardSkin
import com.example.model.LudoPieceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lamma_prefs")

data class AppPreferences(
    val isMuted: Boolean = false,
    val darkModeOverride: Boolean? = null,
    val diceSkin: DiceSkin = DiceSkin.CLASSIC,
    val playerAvatar: AvatarStyle = AvatarStyle.CAT,
    val ludoBoardSkin: LudoBoardSkin = LudoBoardSkin.CLASSIC_WOOD,
    val ludoPieceStyle: LudoPieceStyle = LudoPieceStyle.AVATARS,
    val winsByGame: Map<GameType, Int> = emptyMap()
)

class PreferencesStore(private val context: Context) {
    private val keyMuted = booleanPreferencesKey("sound_muted")
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")
    private val keyThemeSet = booleanPreferencesKey("theme_set")
    private val keyDiceSkin = stringPreferencesKey("dice_skin")
    private val keyPlayerAvatar = stringPreferencesKey("player_avatar")
    private val keyLudoBoardSkin = stringPreferencesKey("ludo_board_skin")
    private val keyLudoPieceStyle = stringPreferencesKey("ludo_piece_style")

    private fun winKey(game: GameType) = intPreferencesKey("wins_${game.name}")

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val wins = GameType.entries.associateWith { prefs[winKey(it)] ?: 0 }
        val darkOverride = if (prefs[keyThemeSet] == true) prefs[keyDarkTheme] else null
        AppPreferences(
            isMuted = prefs[keyMuted] ?: false,
            darkModeOverride = darkOverride,
            diceSkin = enumOrDefault(prefs[keyDiceSkin], DiceSkin.CLASSIC),
            playerAvatar = enumOrDefault(prefs[keyPlayerAvatar], AvatarStyle.CAT),
            ludoBoardSkin = enumOrDefault(prefs[keyLudoBoardSkin], LudoBoardSkin.CLASSIC_WOOD),
            ludoPieceStyle = enumOrDefault(prefs[keyLudoPieceStyle], LudoPieceStyle.AVATARS),
            winsByGame = wins
        )
    }

    suspend fun setMuted(muted: Boolean) {
        context.dataStore.edit { it[keyMuted] = muted }
    }

    suspend fun toggleTheme(currentIsDark: Boolean) {
        context.dataStore.edit {
            it[keyThemeSet] = true
            it[keyDarkTheme] = !currentIsDark
        }
    }

    suspend fun setDiceSkin(skin: DiceSkin) {
        context.dataStore.edit { it[keyDiceSkin] = skin.name }
    }

    suspend fun setPlayerAvatar(avatar: AvatarStyle) {
        context.dataStore.edit { it[keyPlayerAvatar] = avatar.name }
    }

    suspend fun setLudoBoardSkin(skin: LudoBoardSkin) {
        context.dataStore.edit { it[keyLudoBoardSkin] = skin.name }
    }

    suspend fun setLudoPieceStyle(style: LudoPieceStyle) {
        context.dataStore.edit { it[keyLudoPieceStyle] = style.name }
    }

    suspend fun incrementWin(game: GameType) {
        context.dataStore.edit {
            val k = winKey(game)
            it[k] = (it[k] ?: 0) + 1
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return enumValues<T>().firstOrNull { it.name == raw } ?: default
    }
}
