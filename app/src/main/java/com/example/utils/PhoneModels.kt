package com.example.utils

import kotlin.random.Random

data class PhoneModel(
    val key: String,
    val name: String,
    val brand: String,
    val price: Long,
    val minLevel: Int,
    val maxSimSlots: Int,
    val incomeBonusPercent: Int,
    val vipCallChanceMultiplier: Float,
    val luckyDrawDiscountPercent: Int,
    val iconEmoji: String,
    val description: String,
    val accentColorHex: String
)

enum class NumberRarity(
    val title: String,
    val colorHex: String,
    val multiplier: Double,
    val minPrice: Long
) {
    COMMON("Обычный", "#9E9E9E", 1.0, 4_000L),
    DOUBLE("Серебряный (Парный)", "#A0B2C6", 1.8, 15_000L),
    LADDER("Золотой (Лесенка)", "#FFD700", 2.6, 40_000L),
    GOLD("Золотой (Тройки)", "#FFA500", 3.5, 75_000L),
    PLATINUM("Платиновый (Четверки)", "#E5E4E2", 5.5, 160_000L),
    DIAMOND("Бриллиантовый (5-6 цифр)", "#00E5FF", 10.0, 450_000L),
    ROYAL("Королевский (7 цифр)", "#FF1493", 20.0, 1_200_000L)
}

data class NumberPatternResult(
    val rawDigits: String,
    val formattedNumber: String,
    val rarity: NumberRarity,
    val patternName: String,
    val marketPrice: Long,
    val incomeBonusPercent: Int
)

enum class SimRollTier(
    val key: String,
    val title: String,
    val baseCost: Long,
    val description: String,
    val icon: String
) {
    BASIC("basic", "Базовый СИМ-Пак", 15_000L, "Стандартная лотерея номеров. Шанс на дубли, палиндромы и тройки.", "📦"),
    BUSINESS_VIP("business", "Бизнес VIP-Пак", 120_000L, "Гарантия от Серебряного. Повышенный шанс на Золото и Лесенки.", "💼"),
    OLIGARCH("oligarch", "Олигарх Эксклюзив", 1_500_000L, "Только элитные пулы. Гарантия от Золотого, высокий шанс на Бриллиант и Роял!", "👑")
}

data class ShowcaseNumber(
    val id: String,
    val formattedNumber: String,
    val rawDigits: String,
    val rarity: NumberRarity,
    val patternName: String,
    val price: Long,
    val incomeBonusPercent: Int,
    val description: String
)

data class VipCallOffer(
    val id: String,
    val callerName: String,
    val callerTitle: String,
    val callerAvatarEmoji: String,
    val dialogMessage: String,
    val rewardType: String, // CASH, CRYPTO, XP_ENERGY
    val rewardCash: Long,
    val rewardCrypto: Long,
    val rewardXp: Int,
    val rewardEnergy: Int,
    val expiresAt: Long
)

object PhoneCatalog {
    val phones = listOf(
        // Level 1: Starter Retro Classics
        PhoneModel(
            key = "nokla_3310",
            name = "Nokla 3310 'Монолит'",
            brand = "Nokla",
            price = 1_200L,
            minLevel = 1,
            maxSimSlots = 1,
            incomeBonusPercent = 1,
            vipCallChanceMultiplier = 1.0f,
            luckyDrawDiscountPercent = 0,
            iconEmoji = "📟",
            description = "Неубиваемая легенда с монохромным экраном. Ловит даже в шахте и в бункере. Идеальный первый телефон.",
            accentColorHex = "#78909C"
        ),
        PhoneModel(
            key = "siemens_c55",
            name = "Siemens C55 'Оранж'",
            brand = "Siemens",
            price = 3_500L,
            minLevel = 1,
            maxSimSlots = 1,
            incomeBonusPercent = 2,
            vipCallChanceMultiplier = 1.1f,
            luckyDrawDiscountPercent = 2,
            iconEmoji = "📱",
            description = "Культовый телефон с теплой янтарной подсветкой и громкими полифоническими звонками.",
            accentColorHex = "#FF9800"
        ),
        // Level 2: 2000s Hits
        PhoneModel(
            key = "moto_e398",
            name = "Motorola E398 'Стерео-Бум'",
            brand = "Motorola",
            price = 7_500L,
            minLevel = 2,
            maxSimSlots = 1,
            incomeBonusPercent = 2,
            vipCallChanceMultiplier = 1.15f,
            luckyDrawDiscountPercent = 3,
            iconEmoji = "🔊",
            description = "Два мощных стереодинамика с тактильной вибрацией басов и ритмичной подсветкой боковых вставок.",
            accentColorHex = "#29B6F6"
        ),
        PhoneModel(
            key = "motorola_razr_v3",
            name = "Motorola RAZR V3 Black",
            brand = "Motorola",
            price = 14_000L,
            minLevel = 2,
            maxSimSlots = 2,
            incomeBonusPercent = 3,
            vipCallChanceMultiplier = 1.2f,
            luckyDrawDiscountPercent = 4,
            iconEmoji = "🖤",
            description = "Икона стиля 2000-х. Ультратонкий корпус из авиационного алюминия и лазерная гравировка клавиатуры.",
            accentColorHex = "#37474F"
        ),
        // Level 3: Multimedia Kings
        PhoneModel(
            key = "se_w800i",
            name = "Sony Ericsson W800i Walkman",
            brand = "Sony Ericsson",
            price = 22_000L,
            minLevel = 3,
            maxSimSlots = 2,
            incomeBonusPercent = 3,
            vipCallChanceMultiplier = 1.25f,
            luckyDrawDiscountPercent = 5,
            iconEmoji = "🎧",
            description = "Ярко-оранжевый музыкальный телефон с фирменным звуком Walkman и выделенной клавишей плеера.",
            accentColorHex = "#FF6F00"
        ),
        PhoneModel(
            key = "sony_k750i",
            name = "Sony Ericsson K750i Cyber-Shot",
            brand = "Sony Ericsson",
            price = 35_000L,
            minLevel = 3,
            maxSimSlots = 2,
            incomeBonusPercent = 4,
            vipCallChanceMultiplier = 1.3f,
            luckyDrawDiscountPercent = 6,
            iconEmoji = "📸",
            description = "Легендарный камерофон со сдвижной металлической шторкой объектива и чистым звуком MegaBass.",
            accentColorHex = "#4CAF50"
        ),
        // Level 4: Status Sliders
        PhoneModel(
            key = "nokia_8800",
            name = "Nokia 8800 Sirocco Gold",
            brand = "Nokia",
            price = 55_000L,
            minLevel = 4,
            maxSimSlots = 2,
            incomeBonusPercent = 4,
            vipCallChanceMultiplier = 1.35f,
            luckyDrawDiscountPercent = 7,
            iconEmoji = "✨",
            description = "Корпус из нержавеющей стали с золотым напылением, подшипниковый автодоводчик и мелодии Брайана Ино.",
            accentColorHex = "#FFD700"
        ),
        PhoneModel(
            key = "nokia_n95",
            name = "Nokia N95 8GB Слайдер",
            brand = "Nokia",
            price = 85_000L,
            minLevel = 4,
            maxSimSlots = 2,
            incomeBonusPercent = 5,
            vipCallChanceMultiplier = 1.4f,
            luckyDrawDiscountPercent = 8,
            iconEmoji = "🎶",
            description = "Двусторонний мультимедийный слайдер. Черный матовый корпус и максимальная функциональность.",
            accentColorHex = "#5C6BC0"
        ),
        // Level 5: Early Smartphone Revolution
        PhoneModel(
            key = "iphone_2g",
            name = "Apple iPhone 2G Classic",
            brand = "Apple",
            price = 140_000L,
            minLevel = 5,
            maxSimSlots = 3,
            incomeBonusPercent = 6,
            vipCallChanceMultiplier = 1.5f,
            luckyDrawDiscountPercent = 10,
            iconEmoji = "🍏",
            description = "Первый iPhone от Стива Джобса. Алюминиевая задняя крышка и революционный емкостный Multi-Touch экран.",
            accentColorHex = "#9E9E9E"
        ),
        PhoneModel(
            key = "htc_one_m8",
            name = "HTC One M8 Gunmetal Grey",
            brand = "HTC",
            price = 220_000L,
            minLevel = 5,
            maxSimSlots = 3,
            incomeBonusPercent = 6,
            vipCallChanceMultiplier = 1.55f,
            luckyDrawDiscountPercent = 11,
            iconEmoji = "🛡️",
            description = "Цельнометаллический бесшовный корпус, сдвоенная камера Duo Camera и стереодинамики BoomSound.",
            accentColorHex = "#607D8B"
        ),
        // Level 6-7: Business Elegance & Retina Era
        PhoneModel(
            key = "blackberry_bold",
            name = "BlackBerry Bold 9900",
            brand = "BlackBerry",
            price = 320_000L,
            minLevel = 6,
            maxSimSlots = 3,
            incomeBonusPercent = 7,
            vipCallChanceMultiplier = 1.6f,
            luckyDrawDiscountPercent = 12,
            iconEmoji = "⌨️",
            description = "Статус деловой элиты и топ-менеджеров. Прецизионная физическая клавиатура и сервис BBM.",
            accentColorHex = "#263238"
        ),
        PhoneModel(
            key = "iphone_4s",
            name = "iPhone 4S White Glass",
            brand = "Apple",
            price = 500_000L,
            minLevel = 7,
            maxSimSlots = 3,
            incomeBonusPercent = 7,
            vipCallChanceMultiplier = 1.7f,
            luckyDrawDiscountPercent = 13,
            iconEmoji = "💎",
            description = "Шедевр промышленного дизайна: две закаленные стеклянные панели и полированная стальная рамка.",
            accentColorHex = "#ECEFF1"
        ),
        PhoneModel(
            key = "iphone_5s",
            name = "iPhone 5S Gold Edition",
            brand = "Apple",
            price = 620_000L,
            minLevel = 7,
            maxSimSlots = 3,
            incomeBonusPercent = 8,
            vipCallChanceMultiplier = 1.75f,
            luckyDrawDiscountPercent = 13,
            iconEmoji = "📱",
            description = "Первый смартфон Apple со сканером Touch ID и благородным золотистым алюминиевым корпусом.",
            accentColorHex = "#D4AF37"
        ),
        // Level 8-9: Modern Flagship Foundations
        PhoneModel(
            key = "galaxy_s3",
            name = "Galaxy S3 Pebble Blue",
            brand = "Samsung",
            price = 750_000L,
            minLevel = 8,
            maxSimSlots = 3,
            incomeBonusPercent = 8,
            vipCallChanceMultiplier = 1.8f,
            luckyDrawDiscountPercent = 14,
            iconEmoji = "🌊",
            description = "Плавные линии корпуса, сочный Super AMOLED экран и миллионы поклонников по всему миру.",
            accentColorHex = "#1E88E5"
        ),
        PhoneModel(
            key = "iphone_6_plus",
            name = "iPhone 6 Plus Space Gray",
            brand = "Apple",
            price = 920_000L,
            minLevel = 8,
            maxSimSlots = 3,
            incomeBonusPercent = 9,
            vipCallChanceMultiplier = 1.85f,
            luckyDrawDiscountPercent = 14,
            iconEmoji = "📱",
            description = "Большой 5.5-дюймовый Retina HD дисплей и сверхтонкий цельный алюминиевый корпус.",
            accentColorHex = "#546E7A"
        ),
        PhoneModel(
            key = "nexus_5",
            name = "Google Nexus 5 Stealth",
            brand = "Google",
            price = 1_100_000L,
            minLevel = 9,
            maxSimSlots = 3,
            incomeBonusPercent = 9,
            vipCallChanceMultiplier = 1.9f,
            luckyDrawDiscountPercent = 15,
            iconEmoji = "⚡",
            description = "Матовый тактильный корпус Soft-Touch, эталонная скорость работы и чистая система.",
            accentColorHex = "#E53935"
        ),
        PhoneModel(
            key = "xiaomi_mix",
            name = "Xiaomi Mi MIX Ceramic Concept",
            brand = "Xiaomi",
            price = 1_600_000L,
            minLevel = 9,
            maxSimSlots = 4,
            incomeBonusPercent = 10,
            vipCallChanceMultiplier = 2.0f,
            luckyDrawDiscountPercent = 16,
            iconEmoji = "🏺",
            description = "Полностью керамический бесшовный моноблок дизайна Филиппа Старка с пьезоэлектрической акустикой.",
            accentColorHex = "#424242"
        ),
        PhoneModel(
            key = "iphone_8_plus",
            name = "iPhone 8 Plus Product Red",
            brand = "Apple",
            price = 1_900_000L,
            minLevel = 10,
            maxSimSlots = 4,
            incomeBonusPercent = 10,
            vipCallChanceMultiplier = 2.05f,
            luckyDrawDiscountPercent = 16,
            iconEmoji = "📱",
            description = "Стеклянная задняя панель с беспроводной зарядкой и классическая кнопка Home.",
            accentColorHex = "#C62828"
        ),
        // Level 10-12: Elite Pro Powerhouses
        PhoneModel(
            key = "galaxy_note_9",
            name = "Galaxy Note 9 Ocean Blue",
            brand = "Samsung",
            price = 2_200_000L,
            minLevel = 10,
            maxSimSlots = 4,
            incomeBonusPercent = 11,
            vipCallChanceMultiplier = 2.1f,
            luckyDrawDiscountPercent = 17,
            iconEmoji = "🖊️",
            description = "Флагман для руководителей со стилусом S-Pen. Большой экран и емкий аккумулятор.",
            accentColorHex = "#0D47A1"
        ),
        PhoneModel(
            key = "nothing_phone_2",
            name = "Nothing Phone (2) Glyph Pro",
            brand = "Nothing",
            price = 3_000_000L,
            minLevel = 11,
            maxSimSlots = 4,
            incomeBonusPercent = 12,
            vipCallChanceMultiplier = 2.2f,
            luckyDrawDiscountPercent = 18,
            iconEmoji = "💡",
            description = "Прозрачная задняя панель со светодиодной матрицей Glyph Interface. Футуристический минимализм.",
            accentColorHex = "#FFFFFF"
        ),
        PhoneModel(
            key = "iphone_x",
            name = "iPhone X Space Gray",
            brand = "Apple",
            price = 4_200_000L,
            minLevel = 12,
            maxSimSlots = 4,
            incomeBonusPercent = 13,
            vipCallChanceMultiplier = 2.3f,
            luckyDrawDiscountPercent = 19,
            iconEmoji = "🕶️",
            description = "Юбилейный флагман без рамок. Хирургическая сталь, Face ID и новый стандарт престижа.",
            accentColorHex = "#37474F"
        ),
        PhoneModel(
            key = "iphone_12_pro",
            name = "iPhone 12 Pro Pacific Blue",
            brand = "Apple",
            price = 4_900_000L,
            minLevel = 12,
            maxSimSlots = 4,
            incomeBonusPercent = 13,
            vipCallChanceMultiplier = 2.35f,
            luckyDrawDiscountPercent = 19,
            iconEmoji = "📱",
            description = "Четкие плоские грани из хирургической стали, лидар и поддержка сетей 5G.",
            accentColorHex = "#1565C0"
        ),
        // Level 13-15: Ultra High-End Performance
        PhoneModel(
            key = "pixel_9_pro",
            name = "Pixel 9 Pro Obsidian Shield",
            brand = "Google",
            price = 5_500_000L,
            minLevel = 13,
            maxSimSlots = 4,
            incomeBonusPercent = 14,
            vipCallChanceMultiplier = 2.4f,
            luckyDrawDiscountPercent = 20,
            iconEmoji = "🔮",
            description = "Матовое стекло и полированная рамка. Умная защита связи и перископная оптика.",
            accentColorHex = "#212121"
        ),
        PhoneModel(
            key = "asus_rog_8",
            name = "ASUS ROG Phone 8 Pro",
            brand = "ASUS ROG",
            price = 7_200_000L,
            minLevel = 14,
            maxSimSlots = 4,
            incomeBonusPercent = 15,
            vipCallChanceMultiplier = 2.5f,
            luckyDrawDiscountPercent = 22,
            iconEmoji = "🎮",
            description = "Мощный флагман с ультразвуковыми триггерами AirTrigger и максимальной производительностью.",
            accentColorHex = "#D50000"
        ),
        PhoneModel(
            key = "iphone_14_pro",
            name = "iPhone 14 Pro Deep Purple",
            brand = "Apple",
            price = 8_300_000L,
            minLevel = 14,
            maxSimSlots = 5,
            incomeBonusPercent = 15,
            vipCallChanceMultiplier = 2.55f,
            luckyDrawDiscountPercent = 22,
            iconEmoji = "📱",
            description = "Интерактивный вырез Dynamic Island и камера 48 МП в глубоком фиолетовом оттенке.",
            accentColorHex = "#6A1B9A"
        ),
        PhoneModel(
            key = "porsche_mate_50",
            name = "Porsche Design Mate 50 RS",
            brand = "Porsche Design",
            price = 9_500_000L,
            minLevel = 15,
            maxSimSlots = 5,
            incomeBonusPercent = 16,
            vipCallChanceMultiplier = 2.6f,
            luckyDrawDiscountPercent = 23,
            iconEmoji = "🏎️",
            description = "Аэродинамический керамический корпус в стиле Porsche Motorsport.",
            accentColorHex = "#B71C1C"
        ),
        PhoneModel(
            key = "xiaomi_14_ultra",
            name = "Xiaomi 14 Ultra Leica Edition",
            brand = "Xiaomi",
            price = 11_000_000L,
            minLevel = 15,
            maxSimSlots = 5,
            incomeBonusPercent = 16,
            vipCallChanceMultiplier = 2.65f,
            luckyDrawDiscountPercent = 23,
            iconEmoji = "📸",
            description = "Премиальная оптика Leica Summilux, эко-кожа и титановая рама.",
            accentColorHex = "#FF6F00"
        ),
        // Level 16-18: British Craftsmanship & Modern Titanium
        PhoneModel(
            key = "vertu_signature",
            name = "Vertu Signature S Design",
            brand = "Vertu",
            price = 13_000_000L,
            minLevel = 16,
            maxSimSlots = 5,
            incomeBonusPercent = 17,
            vipCallChanceMultiplier = 2.7f,
            luckyDrawDiscountPercent = 24,
            iconEmoji = "👑",
            description = "Ручная сборка в Великобритании, рубиновые подшипники клавиш и кнопка консьерж-сервиса.",
            accentColorHex = "#C5A059"
        ),
        PhoneModel(
            key = "iphone_15_pro_max",
            name = "iPhone 15 Pro Max Natural Titanium",
            brand = "Apple",
            price = 15_200_000L,
            minLevel = 16,
            maxSimSlots = 5,
            incomeBonusPercent = 17,
            vipCallChanceMultiplier = 2.75f,
            luckyDrawDiscountPercent = 24,
            iconEmoji = "📱",
            description = "Легкий и прочный корпус из натурального титана с настраиваемой кнопкой Action.",
            accentColorHex = "#B0BEC5"
        ),
        PhoneModel(
            key = "galaxy_s24_ultra",
            name = "Galaxy S24 Ultra Titanium",
            brand = "Samsung",
            price = 16_400_000L,
            minLevel = 17,
            maxSimSlots = 5,
            incomeBonusPercent = 18,
            vipCallChanceMultiplier = 2.8f,
            luckyDrawDiscountPercent = 25,
            iconEmoji = "📱",
            description = "Титановая рамка, плоский антибликовый экран и интеллектуальные функции Galaxy AI.",
            accentColorHex = "#455A64"
        ),
        PhoneModel(
            key = "galaxy_z_fold_6",
            name = "Galaxy Z Fold 6 Ultra Titanium",
            brand = "Samsung",
            price = 17_500_000L,
            minLevel = 17,
            maxSimSlots = 5,
            incomeBonusPercent = 18,
            vipCallChanceMultiplier = 2.8f,
            luckyDrawDiscountPercent = 25,
            iconEmoji = "📖",
            description = "Складной флагман с титановым шарниром и большим рабочим экраном для задач.",
            accentColorHex = "#7986CB"
        ),
        PhoneModel(
            key = "iphone_16_pro",
            name = "iPhone 16 Pro Max Desert Titanium",
            brand = "Apple",
            price = 22_000_000L,
            minLevel = 18,
            maxSimSlots = 5,
            incomeBonusPercent = 19,
            vipCallChanceMultiplier = 3.0f,
            luckyDrawDiscountPercent = 26,
            iconEmoji = "🍎",
            description = "Аэрокосмический титан 5 класса, кнопка Camera Control и дисплей Super Retina XDR.",
            accentColorHex = "#D4AF37"
        ),
        // Level 20-27: Supreme Collector Relics
        PhoneModel(
            key = "iphone_16_pro_white",
            name = "iPhone 16 Pro Max White Titanium 1TB",
            brand = "Apple",
            price = 26_000_000L,
            minLevel = 19,
            maxSimSlots = 5,
            incomeBonusPercent = 19,
            vipCallChanceMultiplier = 3.1f,
            luckyDrawDiscountPercent = 27,
            iconEmoji = "🤍",
            description = "Максимальная конфигурация флагмана Apple в белоснежном титановом исполнении.",
            accentColorHex = "#ECEFF1"
        ),
        PhoneModel(
            key = "samsung_s26",
            name = "Galaxy S26 Ultra Diamond Satellite",
            brand = "Samsung",
            price = 30_000_000L,
            minLevel = 20,
            maxSimSlots = 5,
            incomeBonusPercent = 20,
            vipCallChanceMultiplier = 3.2f,
            luckyDrawDiscountPercent = 28,
            iconEmoji = "🪐",
            description = "Титановый корпус с алмазным напылением, сквозное шифрование и спутниковая связь.",
            accentColorHex = "#00B0FF"
        ),
        PhoneModel(
            key = "vertu_metavertu_2",
            name = "Vertu Metavertu 2 Web3 Carbon",
            brand = "Vertu",
            price = 36_000_000L,
            minLevel = 20,
            maxSimSlots = 6,
            incomeBonusPercent = 21,
            vipCallChanceMultiplier = 3.3f,
            luckyDrawDiscountPercent = 29,
            iconEmoji = "🛡️",
            description = "Элитный смартфон из кованого карбона со встроенным криптографическим чипом.",
            accentColorHex = "#263238"
        ),
        PhoneModel(
            key = "vertu_aster_p",
            name = "Vertu Aster P Baroque Ostrich",
            brand = "Vertu",
            price = 42_000_000L,
            minLevel = 21,
            maxSimSlots = 6,
            incomeBonusPercent = 22,
            vipCallChanceMultiplier = 3.5f,
            luckyDrawDiscountPercent = 30,
            iconEmoji = "🦚",
            description = "Титановый каркас 5 класса, отделка редкой кожей и титановые створки для SIM-карт.",
            accentColorHex = "#8D6E63"
        ),
        PhoneModel(
            key = "caviar_gold",
            name = "Caviar Pure Gold 750 Sovereign",
            brand = "Apple",
            price = 58_000_000L,
            minLevel = 23,
            maxSimSlots = 6,
            incomeBonusPercent = 24,
            vipCallChanceMultiplier = 3.8f,
            luckyDrawDiscountPercent = 32,
            iconEmoji = "👑",
            description = "Ювелирный iPhone в корпусе из золота 750 пробы с ручной гравировкой узоров.",
            accentColorHex = "#FFD700"
        ),
        PhoneModel(
            key = "caviar_iphone_diamond",
            name = "Caviar iPhone 16 Pro Diamond Tourbillon",
            brand = "Apple",
            price = 72_000_000L,
            minLevel = 24,
            maxSimSlots = 6,
            incomeBonusPercent = 25,
            vipCallChanceMultiplier = 4.0f,
            luckyDrawDiscountPercent = 33,
            iconEmoji = "💎",
            description = "Коллекционный iPhone со встроенным часовым турбийоном и инкрустацией бриллиантами.",
            accentColorHex = "#80D8FF"
        ),
        PhoneModel(
            key = "satellite_cryptex",
            name = "Billionaire Satellite Cryptex",
            brand = "Cryptex",
            price = 80_000_000L,
            minLevel = 25,
            maxSimSlots = 6,
            incomeBonusPercent = 26,
            vipCallChanceMultiplier = 4.2f,
            luckyDrawDiscountPercent = 34,
            iconEmoji = "🛰️",
            description = "Защищенный спутниковый терминал с аппаратным биометрическим ключом.",
            accentColorHex = "#00E5FF"
        ),
        PhoneModel(
            key = "falcon_supernova",
            name = "Falcon Supernova Pink Diamond",
            brand = "Apple",
            price = 120_000_000L,
            minLevel = 27,
            maxSimSlots = 7,
            incomeBonusPercent = 30,
            vipCallChanceMultiplier = 4.8f,
            luckyDrawDiscountPercent = 36,
            iconEmoji = "💎",
            description = "Самый редкий люксовый iPhone из 24-каратного золота с розовым бриллиантом 18.5 карат.",
            accentColorHex = "#FF4081"
        ),
        PhoneModel(
            key = "xiaomi_15_ultra",
            name = "Xiaomi 15 Ultra Titanium",
            brand = "Xiaomi",
            price = 19_500_000L,
            minLevel = 18,
            maxSimSlots = 5,
            incomeBonusPercent = 19,
            vipCallChanceMultiplier = 2.95f,
            luckyDrawDiscountPercent = 26,
            iconEmoji = "📷",
            description = "Керамическая оптика Leica следующего поколения и титановая рама повышенной прочности.",
            accentColorHex = "#FF9F0A"
        ),
        PhoneModel(
            key = "galaxy_s25_ultra",
            name = "Galaxy S25 Ultra Sapphire",
            brand = "Samsung",
            price = 24_000_000L,
            minLevel = 19,
            maxSimSlots = 5,
            incomeBonusPercent = 20,
            vipCallChanceMultiplier = 3.1f,
            luckyDrawDiscountPercent = 27,
            iconEmoji = "💠",
            description = "Сапфировое защитное стекло и высокопроизводительный чип для деловой аналитики.",
            accentColorHex = "#0A84FF"
        ),
        PhoneModel(
            key = "pixel_10_pro_xl",
            name = "Pixel 10 Pro XL Obsidian",
            brand = "Google",
            price = 28_000_000L,
            minLevel = 20,
            maxSimSlots = 5,
            incomeBonusPercent = 20,
            vipCallChanceMultiplier = 3.25f,
            luckyDrawDiscountPercent = 28,
            iconEmoji = "⚡",
            description = "Безупречная плавность интерфейса, защищённый анклав данных и матовый титан.",
            accentColorHex = "#5E5CE6"
        ),
        PhoneModel(
            key = "iphone_17_pro_max",
            name = "iPhone 17 Pro Max Ceramic Black",
            brand = "Apple",
            price = 48_000_000L,
            minLevel = 22,
            maxSimSlots = 6,
            incomeBonusPercent = 23,
            vipCallChanceMultiplier = 3.65f,
            luckyDrawDiscountPercent = 31,
            iconEmoji = "🖤",
            description = "Ультратонкий цельнокерамический флагман с антибликовым дисплеем ProMotion.",
            accentColorHex = "#64D2FF"
        ),
        PhoneModel(
            key = "vertu_signature_diamond",
            name = "Vertu Signature Clous de Paris Diamond",
            brand = "Vertu",
            price = 95_000_000L,
            minLevel = 26,
            maxSimSlots = 7,
            incomeBonusPercent = 28,
            vipCallChanceMultiplier = 4.5f,
            luckyDrawDiscountPercent = 35,
            iconEmoji = "👑",
            description = "Ювелирный корпус с огранкой Clous de Paris и инкрустацией чёрными бриллиантами.",
            accentColorHex = "#FFD60A"
        ),
        PhoneModel(
            key = "caviar_royal_titanium",
            name = "Caviar Royal Monolith Sovereign",
            brand = "Apple",
            price = 165_000_000L,
            minLevel = 29,
            maxSimSlots = 8,
            incomeBonusPercent = 34,
            vipCallChanceMultiplier = 5.2f,
            luckyDrawDiscountPercent = 40,
            iconEmoji = "🏆",
            description = "Абсолютный коллекционный аппарат с карбоном, титаном и платиновой эмблемой.",
            accentColorHex = "#E5F0FF"
        )
    )

    val showcaseNumbers = listOf(
        ShowcaseNumber(
            id = "showcase_duplets",
            formattedNumber = "+7 (925) 121-21-21",
            rawDigits = "9251212121",
            rarity = NumberRarity.DOUBLE,
            patternName = "Ритмичный Дуплет (12-12-12)",
            price = 65_000L,
            incomeBonusPercent = 3,
            description = "Ритмичный повторяющийся номер, популярный среди топ-менеджеров."
        ),
        ShowcaseNumber(
            id = "showcase_mirror_808",
            formattedNumber = "+7 (903) 808-08-08",
            rawDigits = "9038080808",
            rarity = NumberRarity.GOLD,
            patternName = "Золотая Волна (808-08-08)",
            price = 120_000L,
            incomeBonusPercent = 4,
            description = "Запоминающееся сочетание восьмерок и нулей для деловых контактов."
        ),
        ShowcaseNumber(
            id = "showcase_bond",
            formattedNumber = "+7 (916) 700-00-07",
            rawDigits = "9167000007",
            rarity = NumberRarity.GOLD,
            patternName = "Золотой Агент 007",
            price = 180_000L,
            incomeBonusPercent = 4,
            description = "Стильный зеркальный номер с пятью нулями и семёрками по краям."
        ),
        ShowcaseNumber(
            id = "showcase_ladder",
            formattedNumber = "+7 (977) 123-45-67",
            rawDigits = "9771234567",
            rarity = NumberRarity.LADDER,
            patternName = "Идеальная Лесенка (1234567)",
            price = 280_000L,
            incomeBonusPercent = 5,
            description = "Последовательная лесенка от 1 до 7. Легко запоминается каждым клиентом."
        ),
        ShowcaseNumber(
            id = "showcase_first",
            formattedNumber = "+7 (999) 000-00-01",
            rawDigits = "9990000001",
            rarity = NumberRarity.PLATINUM,
            patternName = "Платиновый 'Номер Один'",
            price = 450_000L,
            incomeBonusPercent = 6,
            description = "Знаменитый номер первопроходцев и глав корпораций. Шесть нулей подряд!"
        ),
        ShowcaseNumber(
            id = "showcase_double_triple",
            formattedNumber = "+7 (995) 333-77-70",
            rawDigits = "9953337770",
            rarity = NumberRarity.PLATINUM,
            patternName = "Платиновая Двойная Тройка",
            price = 620_000L,
            incomeBonusPercent = 7,
            description = "Благородная комбинация из двух подряд идущих троек с кодом 995."
        ),
        ShowcaseNumber(
            id = "showcase_diamond_9",
            formattedNumber = "+7 (999) 999-99-90",
            rawDigits = "9999999990",
            rarity = NumberRarity.DIAMOND,
            patternName = "Бриллиантовая Девятка (9x 9)",
            price = 980_000L,
            incomeBonusPercent = 8,
            description = "Почти абсолютный монолит из девяти девяток и одного нуля в финале."
        ),
        ShowcaseNumber(
            id = "showcase_palindrome_pro",
            formattedNumber = "+7 (911) 900-10-09",
            rawDigits = "9119001009",
            rarity = NumberRarity.DIAMOND,
            patternName = "Зеркальная Симметрия 9001009",
            price = 1_150_000L,
            incomeBonusPercent = 9,
            description = "Идеально симметричная комбинация для руководителей направлений."
        ),
        ShowcaseNumber(
            id = "showcase_fives",
            formattedNumber = "+7 (900) 555-55-55",
            rawDigits = "9005555555",
            rarity = NumberRarity.ROYAL,
            patternName = "Королевские Семь Пятёрок",
            price = 1_800_000L,
            incomeBonusPercent = 10,
            description = "Все 7 цифр абонентского номера — пятёрки. Символ безупречного статуса."
        ),
        ShowcaseNumber(
            id = "showcase_ones",
            formattedNumber = "+7 (911) 111-11-11",
            rawDigits = "9111111111",
            rarity = NumberRarity.ROYAL,
            patternName = "Платиновая Лидер-Линия (9x 1)",
            price = 2_400_000L,
            incomeBonusPercent = 10,
            description = "Девять единиц подряд для мгновенной узнаваемости номера."
        ),
        ShowcaseNumber(
            id = "showcase_eights",
            formattedNumber = "+7 (888) 888-88-88",
            rawDigits = "8888888888",
            rarity = NumberRarity.ROYAL,
            patternName = "Императорская Бесконечность (10x 8)",
            price = 3_200_000L,
            incomeBonusPercent = 11,
            description = "Десять восьмёрок подряд — символ процветания и бесконечного роста."
        ),
        ShowcaseNumber(
            id = "showcase_nines",
            formattedNumber = "+7 (999) 999-99-99",
            rawDigits = "9999999999",
            rarity = NumberRarity.ROYAL,
            patternName = "Абсолютный Максимум (10x 9)",
            price = 3_900_000L,
            incomeBonusPercent = 12,
            description = "Все десять цифр — девятки. Максимальная концентрация престижа."
        ),
        ShowcaseNumber(
            id = "showcase_lucky_sevens",
            formattedNumber = "+7 (777) 777-77-77",
            rawDigits = "7777777777",
            rarity = NumberRarity.ROYAL,
            patternName = "Абсолютный Роял (10x 7)",
            price = 4_500_000L,
            incomeBonusPercent = 12,
            description = "Самый легендарный номер в коллекции: все 10 цифр включая код — счастливые семёрки."
        )
    )
}

object PhoneEvaluator {

    fun formatPhoneNumber(prefix: String, digits7: String): String {
        val p = prefix.padStart(3, '9').take(3)
        val d = digits7.padEnd(7, '0').take(7)
        return "+7 ($p) ${d.substring(0, 3)}-${d.substring(3, 5)}-${d.substring(5, 7)}"
    }

    fun evaluateNumber(prefix: String, digits7: String): NumberPatternResult {
        val d = digits7.padEnd(7, '0').take(7)
        val p = prefix.padStart(3, '9').take(3)
        val fullRaw = p + d
        val formatted = formatPhoneNumber(p, d)

        // Count digit frequencies in the 7 digits
        val counts = mutableMapOf<Char, Int>()
        for (ch in d) {
            counts[ch] = (counts[ch] ?: 0) + 1
        }
        val maxSame = counts.values.maxOrNull() ?: 1
        val mostFrequentChar = counts.entries.maxByOrNull { it.value }?.key ?: '7'

        // Check consecutive ladders in 7 digits
        val isAscLadder = "0123456789".contains(d)
        val isDescLadder = "9876543210".contains(d)
        val has5Ladder = "0123456789".contains(d.take(5)) || "0123456789".contains(d.takeLast(5)) ||
                "9876543210".contains(d.take(5)) || "9876543210".contains(d.takeLast(5))

        // Check triplets
        val tripletCount = counts.values.count { it >= 3 }
        val pairCount = counts.values.count { it >= 2 }

        // Check mirrors / palindromes
        val isPalindrome = d == d.reversed()

        // Check repeating patterns e.g. ABABAB or AABB
        val isAbabab = d.length == 7 && d[0] == d[2] && d[2] == d[4] && d[4] == d[6] && d[1] == d[3] && d[3] == d[5]
        val isPairs = d.substring(1, 3) == d.substring(3, 5) || d.substring(3, 5) == d.substring(5, 7)

        val isPrefixMatched = p.all { it == mostFrequentChar }

        return when {
            // ROYAL: All 7 identical digits (or full 10 identical)
            maxSame == 7 -> {
                val basePrice = if (isPrefixMatched) 1_600_000L else 1_200_000L
                val digitMultiplier = if (mostFrequentChar == '7' || mostFrequentChar == '8') 1.2 else 1.0
                val price = (basePrice * digitMultiplier).toLong()
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.ROYAL,
                    patternName = if (isPrefixMatched) "Абсолютный Роял (10x '$mostFrequentChar')" else "Королевский (7x '$mostFrequentChar')",
                    marketPrice = price,
                    incomeBonusPercent = if (isPrefixMatched) 12 else 10
                )
            }

            // Full consecutive 7-digit ladder
            isAscLadder || isDescLadder -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.DIAMOND,
                    patternName = if (isAscLadder) "Королевская Лесенка (0-7)" else "Обратная Лесенка (9-2)",
                    marketPrice = 550_000L,
                    incomeBonusPercent = 8
                )
            }

            // DIAMOND: 6 identical digits out of 7
            maxSame == 6 -> {
                val price = if (mostFrequentChar == '7' || mostFrequentChar == '8' || mostFrequentChar == '0') 500_000L else 450_000L
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.DIAMOND,
                    patternName = "Бриллиантовый (6x '$mostFrequentChar')",
                    marketPrice = price,
                    incomeBonusPercent = 7
                )
            }

            // PLATINUM: 5 identical digits or double triplets
            maxSame == 5 -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.PLATINUM,
                    patternName = "Платиновый (5x '$mostFrequentChar')",
                    marketPrice = 180_000L,
                    incomeBonusPercent = 6
                )
            }

            tripletCount >= 2 -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.PLATINUM,
                    patternName = "Платиновая Двойная Тройка (XXX-YYY)",
                    marketPrice = 150_000L,
                    incomeBonusPercent = 5
                )
            }

            // LADDER: 5-digit consecutive ladder
            has5Ladder -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.LADDER,
                    patternName = "Золотая Лесенка (5 подряд)",
                    marketPrice = 40_000L,
                    incomeBonusPercent = 4
                )
            }

            // GOLD: 4 identical digits or 1 solid triplet
            maxSame == 4 -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.GOLD,
                    patternName = "Золотая Четверка (4x '$mostFrequentChar')",
                    marketPrice = 65_000L,
                    incomeBonusPercent = 4
                )
            }

            tripletCount == 1 -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.GOLD,
                    patternName = "Золотая Тройка ($mostFrequentChar$mostFrequentChar$mostFrequentChar)",
                    marketPrice = 45_000L,
                    incomeBonusPercent = 3
                )
            }

            // DOUBLE / SILVER: Palindromes, ABABAB, multiple pairs
            isPalindrome -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.DOUBLE,
                    patternName = "Зеркальный Палиндром",
                    marketPrice = 22_000L,
                    incomeBonusPercent = 2
                )
            }

            isAbabab -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.DOUBLE,
                    patternName = "Ритмичный Дуплет (ABABAB)",
                    marketPrice = 18_000L,
                    incomeBonusPercent = 2
                )
            }

            pairCount >= 2 || isPairs -> {
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.DOUBLE,
                    patternName = "Парный Дубликат",
                    marketPrice = 12_000L,
                    incomeBonusPercent = 2
                )
            }

            // COMMON: regular number
            else -> {
                val randomSmall = 3_500L + (counts.size * 200L)
                NumberPatternResult(
                    rawDigits = fullRaw,
                    formattedNumber = formatted,
                    rarity = NumberRarity.COMMON,
                    patternName = "Обычный Городской Номер",
                    marketPrice = randomSmall,
                    incomeBonusPercent = 1
                )
            }
        }
    }

    fun generateSimRoll(tier: SimRollTier, discountPercent: Int = 0): NumberPatternResult {
        val rand = Random.nextDouble(100.0)
        val prefixPool = listOf("999", "977", "900", "916", "925", "777", "888", "995")
        val chosenPrefix = when (tier) {
            SimRollTier.OLIGARCH -> if (Random.nextBoolean()) "777" else "999"
            SimRollTier.BUSINESS_VIP -> if (Random.nextInt(3) == 0) "999" else prefixPool.random()
            SimRollTier.BASIC -> prefixPool.random()
        }

        val digits7 = when (tier) {
            SimRollTier.BASIC -> {
                // 75% Common, 18% Double/Pairs, 5% Ladder/Triplet, 1.9% Quad, 0.1% Diamond
                when {
                    rand < 0.1 -> {
                        // Diamond
                        val luckyDigit = listOf('7', '8', '0', '9').random()
                        val str = StringBuilder().append(luckyDigit.toString().repeat(6))
                        str.append(Random.nextInt(10).toString())
                        str.toString().toList().shuffled().joinToString("")
                    }
                    rand < 2.0 -> {
                        // Gold (triplet or quad)
                        val luckyDigit = Random.nextInt(10).toString()
                        luckyDigit.repeat(4) + Random.nextInt(100, 999).toString()
                    }
                    rand < 7.0 -> {
                        // Triplet or Ladder
                        if (Random.nextBoolean()) {
                            val triplet = Random.nextInt(10).toString().repeat(3)
                            triplet + Random.nextInt(1000, 9999).toString()
                        } else {
                            "12345" + Random.nextInt(10, 99).toString()
                        }
                    }
                    rand < 25.0 -> {
                        // Double / Pairs
                        val a = Random.nextInt(10, 99).toString()
                        val b = Random.nextInt(10, 99).toString()
                        a + a + b + Random.nextInt(10).toString()
                    }
                    else -> {
                        // Pure random digits
                        (1000000..9999999).random().toString()
                    }
                }
            }

            SimRollTier.BUSINESS_VIP -> {
                // Guaranteed at least Double. High Gold/Platinum/Diamond chances
                // 40% Double, 35% Gold, 15% Ladder, 8% Platinum, 2% Diamond
                when {
                    rand < 2.0 -> {
                        // Diamond (6 identical)
                        val luckyDigit = listOf('7', '8', '0', '9', '5').random()
                        luckyDigit.toString().repeat(6) + Random.nextInt(10).toString()
                    }
                    rand < 10.0 -> {
                        // Platinum (5 identical or double triplet)
                        if (Random.nextBoolean()) {
                            val luckyDigit = Random.nextInt(10).toString()
                            luckyDigit.repeat(5) + Random.nextInt(10, 99).toString()
                        } else {
                            val d1 = Random.nextInt(10).toString()
                            val d2 = Random.nextInt(10).toString()
                            d1.repeat(3) + d2.repeat(3) + Random.nextInt(10).toString()
                        }
                    }
                    rand < 25.0 -> {
                        // Ladder
                        if (Random.nextBoolean()) "1234567" else "7654321"
                    }
                    rand < 60.0 -> {
                        // Gold (quad or triplet)
                        val d = Random.nextInt(10).toString()
                        d.repeat(4) + Random.nextInt(100, 999).toString()
                    }
                    else -> {
                        // Double (ABABAB or pairs)
                        val p1 = Random.nextInt(10, 99).toString()
                        p1 + p1 + p1 + Random.nextInt(10).toString()
                    }
                }
            }

            SimRollTier.OLIGARCH -> {
                // Elite only! 0% Common, 10% Double, 30% Gold, 35% Platinum, 20% Diamond, 5% Royal!
                when {
                    rand < 5.0 -> {
                        // Royal (all 7 identical!)
                        val luckyDigit = listOf('7', '8', '0', '9', '1').random()
                        luckyDigit.toString().repeat(7)
                    }
                    rand < 25.0 -> {
                        // Diamond (6 identical)
                        val luckyDigit = listOf('7', '8', '0', '9', '5', '3').random()
                        luckyDigit.toString().repeat(6) + Random.nextInt(10).toString()
                    }
                    rand < 60.0 -> {
                        // Platinum (5 identical or double triplet)
                        val d1 = listOf('7', '8', '9', '0').random().toString()
                        d1.repeat(5) + Random.nextInt(10, 99).toString()
                    }
                    rand < 90.0 -> {
                        // Gold quad or ladder
                        val d = Random.nextInt(10).toString()
                        d.repeat(4) + Random.nextInt(100, 999).toString()
                    }
                    else -> {
                        val p = Random.nextInt(10, 99).toString()
                        p + p + p + Random.nextInt(10).toString()
                    }
                }
            }
        }

        return evaluateNumber(chosenPrefix, digits7)
    }
}

object VipCallGenerator {
    private val callers = listOf(
        Triple("Шейх Мансур Аль-Мактум", "Нефтяной магнат (Дубай)", "👳‍♂️"),
        Triple("Инсайдер 'Satoshi_Anon'", "Финансовый аналитик Wall-St", "🕶️"),
        Triple("Барон фон Ротшильд", "Президент частного банка", "🎩"),
        Triple("Коллекционер номеров Артем", "VIP-аукционист элитных номеров", "💎"),
        Triple("Глава Альянса 'Кобра'", "Деловой партнёр", "🐉"),
        Triple("Спонсор Scuderia 'Veloce'", "Генеральный менеджер F1", "🏎️"),
        Triple("Продюсер шоу 'Олигархи'", "Медиамагнат", "🎬")
    )

    fun generateCall(phone: PhoneModel, activeNumber: String, rarity: NumberRarity): VipCallOffer {
        val (name, title, emoji) = callers.random()
        val now = System.currentTimeMillis()
        val expiresAt = now + 45_000L // 45 seconds to answer

        val rarityMultiplier = when (rarity) {
            NumberRarity.ROYAL -> 2.2
            NumberRarity.DIAMOND -> 1.8
            NumberRarity.PLATINUM -> 1.5
            NumberRarity.GOLD -> 1.3
            NumberRarity.LADDER -> 1.2
            NumberRarity.DOUBLE -> 1.1
            NumberRarity.COMMON -> 1.0
        }

        val phoneMultiplier = 1.0 + (phone.incomeBonusPercent / 60.0)

        val typeChoice = Random.nextInt(100)
        return when {
            typeChoice < 50 -> {
                // CASH DEAL: Balanced 1,500 $ to 25,000 $ so players stay motivated to play jobs & businesses
                val baseCash = 1_500L + (phone.price / 2500).coerceAtMost(10_000L)
                val totalCash = ((baseCash * rarityMultiplier * phoneMultiplier).toLong()).coerceIn(1_500L, 25_000L)
                VipCallOffer(
                    id = "call_${now}_${Random.nextInt(1000)}",
                    callerName = name,
                    callerTitle = title,
                    callerAvatarEmoji = emoji,
                    dialogMessage = "Здравствуйте! Мои аналитики подтвердили, что за номером $activeNumber стоит надёжный деловой партнёр. Предлагаю выгодную сделку с премией!",
                    rewardType = "CASH",
                    rewardCash = totalCash,
                    rewardCrypto = 0L,
                    rewardXp = (25 * rarityMultiplier).toInt(),
                    rewardEnergy = 12,
                    expiresAt = expiresAt
                )
            }
            typeChoice < 80 -> {
                // CRYPTO AIRDROP: 5 to 25 RPC tokens
                val baseCrypto = 5L * 1_000_000L
                val totalCrypto = ((baseCrypto * rarityMultiplier).toLong()).coerceIn(5L * 1_000_000L, 25L * 1_000_000L)
                VipCallOffer(
                    id = "call_${now}_${Random.nextInt(1000)}",
                    callerName = name,
                    callerTitle = title,
                    callerAvatarEmoji = emoji,
                    dialogMessage = "Твой телефон надежно зашифрован. Пересылаю порцию токенов RPC в твой криптокошелек за конфиденциальную консультацию!",
                    rewardType = "CRYPTO",
                    rewardCash = 0L,
                    rewardCrypto = totalCrypto,
                    rewardXp = (20 * rarityMultiplier).toInt(),
                    rewardEnergy = 12,
                    expiresAt = expiresAt
                )
            }
            else -> {
                // XP & ENERGY BOOST (Great incentive to play without ruining money economy!)
                val cash = ((800L * rarityMultiplier).toLong()).coerceIn(800L, 5_000L)
                VipCallOffer(
                    id = "call_${now}_${Random.nextInt(1000)}",
                    callerName = name,
                    callerTitle = title,
                    callerAvatarEmoji = emoji,
                    dialogMessage = "Срочный заказ на представительские переговоры! Твой статус и телефон идеально подходят для подписания соглашения.",
                    rewardType = "XP_ENERGY",
                    rewardCash = cash,
                    rewardCrypto = 0L,
                    rewardXp = (45 * rarityMultiplier).toInt(),
                    rewardEnergy = 25,
                    expiresAt = expiresAt
                )
            }
        }
    }
}
