package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PlayerColors

enum class GameType(
    val titleAr: String,
    val subtitleAr: String,
    val emoji: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val rulesAr: String
) {
    BANK(
        titleAr = "بنك الحظ المطور",
        subtitleAr = "مدن، 4 جراجات، مرافق، واستراحة بجوائز ومزادات",
        emoji = "🏦",
        minPlayers = 2,
        maxPlayers = 4,
        rulesAr = "ارمِ نردين واشتري المدن والجراجات والمرافق. اجمع كل مدن اللون لبناء البيوت والفنادق! الجراج يضاعف الإيجار ويتيح التنقل السريع، والاستراحة تمنحك كل الضرائب المتجمعة مع ميزة إضافية."
    ),
    LUDO(
        titleAr = "لودو الأبطال",
        subtitleAr = "سكنات قطع ولوحات، أكل القطع ورمية إضافية",
        emoji = "🎲",
        minPlayers = 2,
        maxPlayers = 4,
        rulesAr = "تحتاج رقم 6 لإخراج قطعة من القاعدة. النجوم آمنة من الأكل. أكل قطعة خصم أو الوصول للمركز أو رمي 6 يمنحك رمية إضافية! (3 ستات متتالية تلغي الدور)."
    ),
    SNAKES(
        titleAr = "سلم وثعبان بلس",
        subtitleAr = "سلالم، ثعابين، دروع حماية وبلاطات سرعة",
        emoji = "🐍",
        minPlayers = 2,
        maxPlayers = 4,
        rulesAr = "تقدم نحو المربع 100! السلالم ترفعك لأعلى، والدرع يحميك من لدغة ثعبان واحدة، وبلاطة البرق تدفعك +3 خطوات للأمام."
    ),
    XO(
        titleAr = "إكس أو التحدي",
        subtitleAr = "الوضع الكلاسيكي + وضع اللانهاية بدون تعادل",
        emoji = "❌",
        minPlayers = 2,
        maxPlayers = 2,
        rulesAr = "اصنع خطاً من 3 علامات للفوز! في وضع اللانهاية: كل لاعب يملك 3 قطع فقط على اللوحة، والرابعة تحذف أقدم قطعة لديك."
    ),
    CONNECT4(
        titleAr = "أربعة في صف",
        subtitleAr = "أسقط الأقراص واصنع 4 متتالية",
        emoji = "🟡",
        minPlayers = 2,
        maxPlayers = 2,
        rulesAr = "اختر عموداً لإسقاط قرصك للأسفل. أول لاعب يكوّن 4 أقراص متتالية أفقياً أو رأسياً أو قطرياً يفوز!"
    ),
    DOTS_BOXES(
        titleAr = "النقاط والمربعات",
        subtitleAr = "ارسم الخطوط وأغلق أكبر عدد من المربعات",
        emoji = "🟦",
        minPlayers = 2,
        maxPlayers = 4,
        rulesAr = "وصّل بين نقطتين متجاورتين. إذا أغلقت الضلع الرابع لمربع، تحصل على نقطة وتلعب دوراً إضافياً فوراً!"
    )
}

enum class OpponentMode(val labelAr: String) {
    CPU("🤖 ضد الكمبيوتر"),
    PASS_AND_PLAY("👫 مع صحابي (نفس الجهاز)")
}

enum class Difficulty(val labelAr: String) {
    EASY("سهل"),
    MEDIUM("متوسط"),
    HARD("صعب")
}

enum class AvatarStyle(val labelAr: String) {
    CAT("قطة 🐱"),
    BUNNY("أرنب 🐰"),
    ROBOT("روبوت 🤖"),
    CROWN("ملكي 👑"),
    FOX("ثعلب 🦊"),
    STAR("نجم ⭐"),
    NINJA("نينجا 🥷"),
    ASTRONAUT("فضائي 👩‍🚀")
}

enum class DiceSkin(
    val labelAr: String,
    val faceLight: Color,
    val faceDark: Color,
    val borderColor: Color,
    val pipColor: Color
) {
    CLASSIC(
        labelAr = "عاجي كلاسيك",
        faceLight = Color(0xFFFFFFFF),
        faceDark = Color(0xFFE2E8F0),
        borderColor = Color(0xFFCBD5E1),
        pipColor = Color(0xFF1E1B4B)
    ),
    ROYAL_GOLD(
        labelAr = "ذهب ملكي",
        faceLight = Color(0xFFFFE680),
        faceDark = Color(0xFFD97706),
        borderColor = Color(0xFFFEF08A),
        pipColor = Color(0xFF451A03)
    ),
    NEON_CYBER(
        labelAr = "نيون سايبر",
        faceLight = Color(0xFF1E1B4B),
        faceDark = Color(0xFF09071A),
        borderColor = Color(0xFF35E0C8),
        pipColor = Color(0xFFFF5EA8)
    ),
    EMERALD(
        labelAr = "زمرد فاخر",
        faceLight = Color(0xFF34D399),
        faceDark = Color(0xFF065F46),
        borderColor = Color(0xFFA7F3D0),
        pipColor = Color(0xFFFFFBEB)
    ),
    LAVA(
        labelAr = "حمم نارية",
        faceLight = Color(0xFFFF7A3D),
        faceDark = Color(0xFF991B1B),
        borderColor = Color(0xFFFDE047),
        pipColor = Color(0xFFFEF08A)
    )
}

enum class LudoBoardSkin(
    val labelAr: String,
    val frameColor: Color,
    val boardBg: Color,
    val trackTile: Color,
    val starColor: Color
) {
    CLASSIC_WOOD(
        labelAr = "خشب كلاسيك",
        frameColor = Color(0xFF8B5A2B),
        boardBg = Color(0xFFFFFBEE),
        trackTile = Color(0xFFFFFFFF),
        starColor = Color(0xFFD97706)
    ),
    ROYAL_NIGHT(
        labelAr = "ليلي ملكي",
        frameColor = Color(0xFF312E81),
        boardBg = Color(0xFF1E1B4B),
        trackTile = Color(0xFF2E296B),
        starColor = Color(0xFFFFD23F)
    ),
    MINT_GARDEN(
        labelAr = "حديقة النعناع",
        frameColor = Color(0xFF0F766E),
        boardBg = Color(0xFFECFDF5),
        trackTile = Color(0xFFFFFFFF),
        starColor = Color(0xFF059669)
    ),
    CANDY_POP(
        labelAr = "كاندي مرح",
        frameColor = Color(0xFFBE185D),
        boardBg = Color(0xFFFFF1F2),
        trackTile = Color(0xFFFFFFFF),
        starColor = Color(0xFFDB2777)
    )
}

enum class LudoPieceStyle(val labelAr: String) {
    AVATARS("شخصيات كرتونية"),
    CROWNS("تيجان ملكية 👑"),
    GEMS("جواهر مضيئة 💎"),
    CLASSIC_PAWNS("بيادق كلاسيكية ♟️")
}

data class PlayerSeat(
    val index: Int,
    val name: String,
    val isCpu: Boolean,
    val color: Color,
    val avatar: AvatarStyle
)

fun buildSeats(
    game: GameType,
    mode: OpponentMode,
    requestedCount: Int,
    playerAvatar: AvatarStyle = AvatarStyle.CAT
): List<PlayerSeat> {
    val count = requestedCount.coerceIn(game.minPlayers, game.maxPlayers)
    val paletteIndices = if (count == 2) listOf(0, 2) else (0 until count).toList()
    val otherAvatars = AvatarStyle.entries.filter { it != playerAvatar }
    return (0 until count).map { i ->
        val isCpu = mode == OpponentMode.CPU && i > 0
        val name = when {
            isCpu && count == 2 -> "الكمبيوتر"
            isCpu -> "كمبيوتر ${i + 1}"
            mode == OpponentMode.CPU -> "أنت"
            else -> "لاعب ${i + 1}"
        }
        val avatar = if (i == 0) playerAvatar else otherAvatars[(i - 1) % otherAvatars.size]
        PlayerSeat(
            index = i,
            name = name,
            isCpu = isCpu,
            color = PlayerColors[paletteIndices[i]],
            avatar = avatar
        )
    }
}
