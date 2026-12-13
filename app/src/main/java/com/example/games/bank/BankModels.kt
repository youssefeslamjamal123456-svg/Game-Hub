package com.example.games.bank

import androidx.compose.ui.graphics.Color

enum class BankColorGroup(val color: Color, val labelAr: String) {
    BROWN(Color(0xFF8B5A2B), "بني"),
    SKY(Color(0xFF0EA5E9), "سماوي"),
    PINK(Color(0xFFEC4899), "وردي"),
    ORANGE(Color(0xFFF97316), "برتقالي"),
    GREEN(Color(0xFF16A34A), "أخضر"),
    ROYAL(Color(0xFF2563EB), "ملكي")
}

enum class TileKind {
    START,
    CITY,
    GARAGE,
    UTILITY,
    LUCK,
    CHANCE,
    TAX,
    JAIL,
    REST_STOP,
    GO_TO_JAIL
}

data class BankTile(
    val index: Int,
    val nameAr: String,
    val kind: TileKind,
    val price: Int = 0,
    val baseRent: Int = 0,
    val colorGroup: BankColorGroup? = null,
    val icon: String = ""
) {
    val isOwnable: Boolean
        get() = kind == TileKind.CITY || kind == TileKind.GARAGE || kind == TileKind.UTILITY

    val buildCost: Int
        get() = if (kind == TileKind.CITY) (price / 2).coerceAtLeast(40) else 0

    val mortgageValue: Int
        get() = price / 2

    val unmortgageCost: Int
        get() = (mortgageValue * 1.1f).toInt()
}

data class BankCard(
    val titleAr: String,
    val effect: CardEffect
)

sealed interface CardEffect {
    data class Cash(val amount: Int) : CardEffect
    data object GoToStart : CardEffect
    data object GoToJail : CardEffect
    data object GoToRestStop : CardEffect
    data object GoToNearestGarage : CardEffect
    data object GetOutOfJailCard : CardEffect
    data class CollectFromAll(val perPlayer: Int) : CardEffect
    data class PropertyRepairs(val perHouse: Int, val perHotel: Int) : CardEffect
}

val BANK_TILES: List<BankTile> = listOf(
    BankTile(0, "ابدأ", TileKind.START, icon = "🏁"),
    BankTile(1, "الإسكندرية", TileKind.CITY, price = 80, baseRent = 16, colorGroup = BankColorGroup.BROWN),
    BankTile(2, "صندوق الحظ", TileKind.LUCK, icon = "🎁"),
    BankTile(3, "الأقصر", TileKind.CITY, price = 100, baseRent = 20, colorGroup = BankColorGroup.BROWN),
    BankTile(4, "جراج وسط البلد", TileKind.GARAGE, price = 200, baseRent = 35, icon = "🚗"),
    BankTile(5, "ضريبة دخل", TileKind.TAX, price = 120, icon = "💸"),
    BankTile(6, "الغردقة", TileKind.CITY, price = 120, baseRent = 24, colorGroup = BankColorGroup.SKY),
    BankTile(7, "السجن", TileKind.JAIL, icon = "🔒"),
    BankTile(8, "شرم الشيخ", TileKind.CITY, price = 140, baseRent = 28, colorGroup = BankColorGroup.SKY),
    BankTile(9, "شركة الكهرباء", TileKind.UTILITY, price = 150, baseRent = 10, icon = "⚡"),
    BankTile(10, "الرياض", TileKind.CITY, price = 180, baseRent = 34, colorGroup = BankColorGroup.PINK),
    BankTile(11, "جراج المطار", TileKind.GARAGE, price = 200, baseRent = 35, icon = "✈️"),
    BankTile(12, "جدة", TileKind.CITY, price = 200, baseRent = 38, colorGroup = BankColorGroup.PINK),
    BankTile(13, "فرصة", TileKind.CHANCE, icon = "🃏"),
    BankTile(14, "الاستراحة", TileKind.REST_STOP, icon = "🅿️"),
    BankTile(15, "دبي", TileKind.CITY, price = 220, baseRent = 42, colorGroup = BankColorGroup.ORANGE),
    BankTile(16, "شركة المياه", TileKind.UTILITY, price = 150, baseRent = 10, icon = "💧"),
    BankTile(17, "أبوظبي", TileKind.CITY, price = 240, baseRent = 46, colorGroup = BankColorGroup.ORANGE),
    BankTile(18, "جراج الكورنيش", TileKind.GARAGE, price = 200, baseRent = 35, icon = "🚙"),
    BankTile(19, "صندوق الحظ", TileKind.LUCK, icon = "🎁"),
    BankTile(20, "الدوحة", TileKind.CITY, price = 280, baseRent = 54, colorGroup = BankColorGroup.GREEN),
    BankTile(21, "للسجن!", TileKind.GO_TO_JAIL, icon = "👮"),
    BankTile(22, "عمّان", TileKind.CITY, price = 300, baseRent = 60, colorGroup = BankColorGroup.GREEN),
    BankTile(23, "فرصة", TileKind.CHANCE, icon = "🃏"),
    BankTile(24, "ضريبة فاخرة", TileKind.TAX, price = 180, icon = "💎"),
    BankTile(25, "جراج الميناء", TileKind.GARAGE, price = 200, baseRent = 35, icon = "⚓"),
    BankTile(26, "القاهرة", TileKind.CITY, price = 350, baseRent = 72, colorGroup = BankColorGroup.ROYAL),
    BankTile(27, "مراكش", TileKind.CITY, price = 400, baseRent = 85, colorGroup = BankColorGroup.ROYAL)
)

val BANK_CARDS: List<BankCard> = listOf(
    BankCard("أرباح استثمار! استلم 180$", CardEffect.Cash(180)),
    BankCard("هدية من البنك 120$", CardEffect.Cash(120)),
    BankCard("غرامة سرعة 90$ تضاف للاستراحة", CardEffect.Cash(-90)),
    BankCard("فاتورة صيانة سيارات 110$ للاستراحة", CardEffect.Cash(-110)),
    BankCard("تقدم إلى البداية واستلم 200$", CardEffect.GoToStart),
    BankCard("مكافأة! رحلة مجانية للاستراحة الكبرى 🅿️", CardEffect.GoToRestStop),
    BankCard("انطلق لأقرب جراج 🚗", CardEffect.GoToNearestGarage),
    BankCard("مخالفة مباشرة: اذهب إلى السجن 👮", CardEffect.GoToJail),
    BankCard("بطاقة إفراج مجانية من السجن 🗝️", CardEffect.GetOutOfJailCard),
    BankCard("عيد ميلادك! كل لاعب يدفعلك 40$ 🎂", CardEffect.CollectFromAll(40)),
    BankCard("صيانة عقارات: 30$ لكل بيت و80$ لكل فندق", CardEffect.PropertyRepairs(30, 80)),
    BankCard("تأمين صحي 75$ يضاف للاستراحة", CardEffect.Cash(-75))
)

/** Grid coordinate (row 0..7, col 0..7) on 8x8 perimeter board going clockwise from bottom-right (index 0). */
fun tileGridPos(index: Int): Pair<Int, Int> = when (index) {
    in 0..7 -> 7 to (7 - index)
    in 8..14 -> (14 - index) to 0
    in 15..21 -> 0 to (index - 14)
    else -> (index - 21) to 7
}
