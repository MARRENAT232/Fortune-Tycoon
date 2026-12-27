package com.example.utils

import java.util.Random

data class RpcRatePoint(
    val priceDollars: Float,
    val timestampMs: Long
)

data class NftTemplate(
    val key: String,
    val name: String,
    val rarityName: String,
    val rarityColorHex: String,
    val basePriceCrypto: Long, // in micro-units of RPCoin
    val description: String,
    val iconEmoji: String = "💎"
)

data class MiningRigModel(
    val key: String,
    val name: String,
    val costCrypto: Long,
    val powerPerMin: Long,
    val description: String,
    val iconEmoji: String
)

object MiningRigCatalog {
    val rigs = listOf(
        MiningRigModel(
            key = "asic",
            name = "ASIC Miner 'Compact'",
            costCrypto = 10_000L * 1_000_000L,
            powerPerMin = 25L,
            description = "Надёжный стартовый ASIC-блок с тихим охлаждением.",
            iconEmoji = "🔌"
        ),
        MiningRigModel(
            key = "gpu",
            name = "GPU Rig 'Supernova'",
            costCrypto = 50_000L * 1_000_000L,
            powerPerMin = 110L,
            description = "Стойка из восьми флагманских видеоускорителей.",
            iconEmoji = "🖥️"
        ),
        MiningRigModel(
            key = "blade_rack",
            name = "Blade Rack 'Titan'",
            costCrypto = 120_000L * 1_000_000L,
            powerPerMin = 240L,
            description = "Серверный шкаф с жидкостным контуром охлаждения.",
            iconEmoji = "🗄️"
        ),
        MiningRigModel(
            key = "quantum",
            name = "Quantum Node 'Apex'",
            costCrypto = 250_000L * 1_000_000L,
            powerPerMin = 450L,
            description = "Квантовый вычислительный узел сверхнизкой задержки.",
            iconEmoji = "⚛️"
        ),
        MiningRigModel(
            key = "hydro_pod",
            name = "Hydro Container 'Nord'",
            costCrypto = 480_000L * 1_000_000L,
            powerPerMin = 820L,
            description = "Автономный крио-контейнер на базе возобновляемой энергии.",
            iconEmoji = "❄️"
        ),
        MiningRigModel(
            key = "photonic",
            name = "Photonic Cluster 'Omega'",
            costCrypto = 800_000L * 1_000_000L,
            powerPerMin = 1_200L,
            description = "Оптический фотонный кластер нового поколения.",
            iconEmoji = "💠"
        ),
        MiningRigModel(
            key = "neural_grid",
            name = "Neural Grid 'Matrix'",
            costCrypto = 1_600_000L * 1_000_000L,
            powerPerMin = 2_300L,
            description = "Распределённая нейро-матрица с автооптимизацией хешрейта.",
            iconEmoji = "🧠"
        ),
        MiningRigModel(
            key = "fusion_array",
            name = "Fusion Array 'Helios'",
            costCrypto = 3_500_000L * 1_000_000L,
            powerPerMin = 4_800L,
            description = "Термоядерная вычислительная подстанция высокой мощности.",
            iconEmoji = "☀️"
        ),
        MiningRigModel(
            key = "orbital_relay",
            name = "Orbital Relay 'Starlink-X'",
            costCrypto = 8_000_000L * 1_000_000L,
            powerPerMin = 10_500L,
            description = "Орбитальный спутниковый массив с солнечными концентраторами.",
            iconEmoji = "🛰️"
        ),
        MiningRigModel(
            key = "singularity_core",
            name = "Singularity Core 'Absolute'",
            costCrypto = 20_000_000L * 1_000_000L,
            powerPerMin = 25_000L,
            description = "Экспериментальное ядро сингулярности. Вершина крипто-индустрии.",
            iconEmoji = "🌌"
        )
    )

    fun findRig(key: String): MiningRigModel = rigs.find { it.key == key } ?: rigs.first()
}

object CryptoEngine {
    const val RATE_UPDATE_INTERVAL_MS = 60000L // 60 seconds
    const val NFT_UPDATE_INTERVAL_MS = 60000L // 60 seconds

    val NFT_TEMPLATES = listOf(
        // Обычные (Common) — 16 шт
        NftTemplate("pixel_coin_badge", "Цифровой Жетон Старта", "Обычный", "#9E9E9E", 450_000_000L, "Памятный токен первых участников цифровой биржи.", "🪙"),
        NftTemplate("ether_stone", "Эфирный Самородок", "Обычный", "#9E9E9E", 1_200_000_000L, "Цифровой кристалл, добытый на первых узлах сети.", "🪨"),
        NftTemplate("silver_chip", "Серебряный Микрочип", "Обычный", "#9E9E9E", 1_800_000_000L, "Миниатюрный кремниевый ключ первой ревизии.", "💾"),
        NftTemplate("arctic_crystal", "Морозный Кристалл", "Обычный", "#9E9E9E", 2_400_000_000L, "Прозрачный цифровой осколок с холодного узла.", "❄️"),
        NftTemplate("neon_dice", "Неоновая Кость Удачи", "Обычный", "#9E9E9E", 3_100_000_000L, "Цифровой сувенир для ценителей вероятностей.", "🎲"),
        NftTemplate("vinyl_beat", "Цифровой Винил 'Synth'", "Обычный", "#9E9E9E", 3_900_000_000L, "Лимитированный аудио-токен с ретро-волной.", "💿"),
        NftTemplate("copper_cable", "Медный Патч-Корд", "Обычный", "#9E9E9E", 650_000_000L, "Первая линия связи в истории домашнего майнинга.", "🔌"),
        NftTemplate("retro_floppy", "Архивная Дискета 1.44", "Обычный", "#9E9E9E", 950_000_000L, "Содержит зашифрованный снимок ранней сети.", "💽"),
        NftTemplate("coffee_node", "Кружка Разработчика", "Обычный", "#9E9E9E", 1_450_000_000L, "Незаменимый артефакт ночных коммитов и релизов.", "☕"),
        NftTemplate("pixel_cactus", "Пиксельный Кактус", "Обычный", "#9E9E9E", 2_100_000_000L, "Минималистичное украшение виртуального офиса.", "🌵"),
        NftTemplate("arcade_token", "Жетон Аркады '88'", "Обычный", "#9E9E9E", 2_750_000_000L, "Тёплая ностальгия по игровым автоматам 80-х.", "🕹️"),
        NftTemplate("polaroid_frame", "Цифровой Полароид", "Обычный", "#9E9E9E", 3_350_000_000L, "Мгновенный кадр городской неоновой улицы.", "📷"),
        NftTemplate("paper_plane_token", "Бумажный Самолётик", "Обычный", "#9E9E9E", 3_650_000_000L, "Символ быстрых переводов без границ.", "✈️"),
        NftTemplate("origami_fox", "Оригами Лиса", "Обычный", "#9E9E9E", 4_150_000_000L, "Геометрическая фигурка из цифрового пергамента.", "🦊"),
        NftTemplate("street_spray", "Баллончик Стрит-Арт", "Обычный", "#9E9E9E", 4_450_000_000L, "Цифровая подпись уличного художника мегаполиса.", "🎨"),
        NftTemplate("mini_drone", "Карманный Квадрокоптер", "Обычный", "#9E9E9E", 4_750_000_000L, "Лёгкий дрон-курьер для быстрой доставки данных.", "🚁"),

        // Редкие (Rare) — 17 шт
        NftTemplate("hologram_watch", "Голографический Хронограф", "Редкий", "#2196F3", 5_000_000_000L, "Коллекционные виртуальные часы с точной синхронизацией блоков.", "⌚"),
        NftTemplate("cyber_punk_goggles", "Очки Кибер-Аналитика", "Редкий", "#2196F3", 12_000_000_000L, "Ретро-футуристический аксессуар для анализа рыночных трендов.", "🕶️"),
        NftTemplate("sapphire_key", "Сапфировый Крипто-Ключ", "Редкий", "#2196F3", 16_000_000_000L, "Зашифрованный ключ доступа к закрытым пулам.", "🗝️"),
        NftTemplate("azure_compass", "Лазурный Навигатор", "Редкий", "#2196F3", 20_000_000_000L, "Указатель курсов в нестабильной рыночной среде.", "🧭"),
        NftTemplate("obsidian_shield", "Обсидиановый Щит", "Редкий", "#2196F3", 25_000_000_000L, "Символ криптографической защиты активов.", "🛡️"),
        NftTemplate("prism_lens", "Призматическая Линза", "Редкий", "#2196F3", 30_000_000_000L, "Преломляет световые импульсы внутри оптической сети.", "🔮"),
        NftTemplate("neon_katana", "Неоновый Клинок", "Редкий", "#2196F3", 34_000_000_000L, "Коллекционный цифровой артефакт восточной школы дизайна.", "⚔️"),
        NftTemplate("chrome_skull", "Хромированный Череп", "Редкий", "#2196F3", 7_200_000_000L, "Металлическая скульптура в стиле кибер-готики.", "💀"),
        NftTemplate("vinyl_turntable", "Пульт Диджея 'Pulse'", "Редкий", "#2196F3", 9_500_000_000L, "Аудио-станция ночных клубов мегаполиса.", "🎧"),
        NftTemplate("cobalt_cube", "Кобальтовый Куб", "Редкий", "#2196F3", 14_000_000_000L, "Идеальная геометрия в холодном синем свечении.", "🧊"),
        NftTemplate("laser_chess", "Лазерная Ладья", "Редкий", "#2196F3", 18_500_000_000L, "Фигура из голографического шахматного турнира.", "🏰"),
        NftTemplate("radio_wave", "Радар Спектра", "Редкий", "#2196F3", 22_000_000_000L, "Улавливает скрытые импульсы рыночной ликвидности.", "📡"),
        NftTemplate("stealth_mask", "Маска Кибер-Призрака", "Редкий", "#2196F3", 27_000_000_000L, "Скрывает цифровой след на анонимных торгах.", "🎭"),
        NftTemplate("glass_hourglass", "Стеклянные Песочные Часы", "Редкий", "#2196F3", 29_500_000_000L, "Светящийся кварц, отмеряющий циклы рынка.", "⌛"),
        NftTemplate("turbo_gauge", "Датчик Наддува 'Bar'", "Редкий", "#2196F3", 31_800_000_000L, "Винтажный прибор с ночного стритрейсинга.", "⏱️"),
        NftTemplate("emerald_bonsai", "Цифровой Бонсай", "Редкий", "#2196F3", 33_200_000_000L, "Символ терпения и долгосрочного роста капитала.", "🌳"),
        NftTemplate("night_lantern", "Фонарь Нео-Киото", "Редкий", "#2196F3", 36_000_000_000L, "Тёплый свет узких улочек квартала трейдеров.", "🏮"),

        // Эпические (Epic) — 17 шт
        NftTemplate("titanium_bull", "Титановый Бык Биржи", "Эпический", "#9C27B0", 38_000_000_000L, "Цифровая скульптура символа растущего рынка.", "🐂"),
        NftTemplate("gold_helm", "Шлем Кибер-Пилота", "Эпический", "#9C27B0", 54_000_000_000L, "Высокотехнологичный визор для ночных треков.", "🪖"),
        NftTemplate("plasma_turbine", "Плазменная Турбина", "Эпический", "#9C27B0", 72_000_000_000L, "Сердце футуристических гиперкаров нового поколения.", "🌀"),
        NftTemplate("crypto_lamb", "Цифровой Суперкар", "Эпический", "#9C27B0", 95_000_000_000L, "Редкий спортивный автомобиль в неоновом кузове на блокчейне.", "🏎️"),
        NftTemplate("aurora_butterfly", "Бабочка Полярного Сияния", "Эпический", "#9C27B0", 125_000_000_000L, "Живая световая проекция с переливающимися крыльями.", "🦋"),
        NftTemplate("royal_chess_king", "Платиновый Король", "Эпический", "#9C27B0", 160_000_000_000L, "Фигура гроссмейстеров финансовой стратегии.", "♟️"),
        NftTemplate("cyber_falcon", "Кибер-Сокол", "Эпический", "#9C27B0", 200_000_000_000L, "Автономный дрон разведки редких рыночных лотов.", "🦅"),
        NftTemplate("amethyst_lotus", "Аметистовый Лотос", "Эпический", "#9C27B0", 44_000_000_000L, "Цифровой цветок, распускающийся при пиковом объёме.", "🪷"),
        NftTemplate("quantum_reactor", "Мини-Реактор 'Токамак'", "Эпический", "#9C27B0", 62_000_000_000L, "Автономный источник питания для майнинг-центра.", "⚛️"),
        NftTemplate("neon_shark", "Неоновая Акула", "Эпический", "#9C27B0", 81_000_000_000L, "Хищный тотем крупных биржевых игроков.", "🦈"),
        NftTemplate("mech_gauntlet", "Перчатка Титана", "Эпический", "#9C27B0", 108_000_000_000L, "Бронированный артефакт с энергоядром в ладони.", "🦾"),
        NftTemplate("cyber_samurai", "Маска Самурая 'V2'", "Эпический", "#9C27B0", 138_000_000_000L, "Неоновый доспех чести и железной дисциплины.", "👹"),
        NftTemplate("eclipse_ring", "Перстень Затмения", "Эпический", "#9C27B0", 152_000_000_000L, "Редкий сплав метеоритного серебра и эфира.", "💍"),
        NftTemplate("crystal_violin", "Хрустальная Скрипка", "Эпический", "#9C27B0", 174_000_000_000L, "Акустический шедевр виртуального филармонического зала.", "🎻"),
        NftTemplate("stealth_jet", "Невидимка 'Phantom X'", "Эпический", "#9C27B0", 188_000_000_000L, "Цифровая модель сверхзвукового перехватчика.", "🛩️"),
        NftTemplate("obsidian_panther", "Чёрная Пантера", "Эпический", "#9C27B0", 215_000_000_000L, "Грациозный хищник ночных финансовых рынков.", "🐆"),
        NftTemplate("vortex_compass", "Спираль Времени", "Эпический", "#9C27B0", 238_000_000_000L, "Сверхточный барометр мировых крипто-циклов.", "🌪️"),

        // Легендарные (Legendary) — 17 шт
        NftTemplate("quantum_diamond", "Квантовый Бриллиант", "Легендарный", "#FF9800", 260_000_000_000L, "Драгоценный цифровой актив с уникальной криптографической огранкой.", "💎"),
        NftTemplate("phoenix_crest", "Эмблема Феникса", "Легендарный", "#FF9800", 340_000_000_000L, "Символ перерождения капитала и преодоления кризисов.", "🔥"),
        NftTemplate("imperial_vault", "Имперский Сейф 001", "Легендарный", "#FF9800", 450_000_000_000L, "Цифровой двойник главного хранилища корпорации.", "🏦"),
        NftTemplate("golden_bitcoin_crown", "Корона Цифрового Магната", "Легендарный", "#FF9800", 650_000_000_000L, "Символ высшего статуса на децентрализованной бирже.", "👑"),
        NftTemplate("saturn_halo", "Кольцо Сатурна", "Легендарный", "#FF9800", 880_000_000_000L, "Орбитальная реликвия из частиц космического льда.", "🪐"),
        NftTemplate("obsidian_dragon", "Обсидиановый Дракон", "Легендарный", "#FF9800", 1_150_000_000_000L, "Азиатский талисман удачи и многократного роста портфеля.", "🐉"),
        NftTemplate("chrono_pendulum", "Маятник Вечности", "Легендарный", "#FF9800", 1_500_000_000_000L, "Швейцарский цифровой механизм безупречной точности.", "⏳"),
        NftTemplate("solar_chalice", "Золотая Чаша Олимпа", "Легендарный", "#FF9800", 295_000_000_000L, "Трофей победителей закрытого аукциона миллиардеров.", "🏆"),
        NftTemplate("monarch_lion", "Золотой Лев Империи", "Легендарный", "#FF9800", 390_000_000_000L, "Абсолютный символ лидерства и власти над капиталом.", "🦁"),
        NftTemplate("hyper_yacht", "Голограмма Мега-Яхты", "Легендарный", "#FF9800", 520_000_000_000L, "Единственный цифровой чертёж флагмана Монако.", "🛥️"),
        NftTemplate("imperial_faberge", "Яйцо Фаберже 'Блок'", "Легендарный", "#FF9800", 720_000_000_000L, "Ювелирная легенда, переосмысленная в 3D-блокчейне.", "🥚"),
        NftTemplate("starlight_pegasus", "Звёздный Пегас", "Легендарный", "#FF9800", 960_000_000_000L, "Мифический скакун из созвездия удачи.", "🦄"),
        NftTemplate("vulcan_anvil", "Огненная Наковальня", "Легендарный", "#FF9800", 1_080_000_000_000L, "Место, где куются редчайшие цифровые ключи.", "🌋"),
        NftTemplate("titan_pyramid", "Пирамида Капитала", "Легендарный", "#FF9800", 1_280_000_000_000L, "Золотая геометрия безупречного финансового баланса.", "🔺"),
        NftTemplate("cyber_kraken", "Цифровой Кракен", "Легендарный", "#FF9800", 1_420_000_000_000L, "Легенда глубин мировой ликвидности.", "🐙"),
        NftTemplate("eclipse_crown", "Венец Солнцестояния", "Легендарный", "#FF9800", 1_750_000_000_000L, "Сияющий ореол из редчайшего фотонного золота.", "🌟"),
        NftTemplate("private_rocket", "Звездолёт 'Vanguard'", "Легендарный", "#FF9800", 1_980_000_000_000L, "Личный орбитальный токен первых колонистов.", "🚀"),

        // Мифические (Mythic) — 19 шт
        NftTemplate("nft_mona_lisa", "Цифровая Мона Лиза", "Мифический", "#E91E63", 2_200_000_000_000L, "Оцифрованный музейный шедевр, защищенный квантовым ключом.", "🖼️"),
        NftTemplate("nebula_heart", "Сердце Туманности", "Мифический", "#E91E63", 3_400_000_000_000L, "Пульсирующий сгусток чистой фотонной энергии.", "✨"),
        NftTemplate("astral_trident", "Астральный Трезубец", "Мифический", "#E91E63", 4_800_000_000_000L, "Древний цифровой артефакт повелителей ликвидности.", "🔱"),
        NftTemplate("genesis_sphere", "Сфера Генезис-Блока", "Мифический", "#E91E63", 6_500_000_000_000L, "Уникальный артефакт с зашифрованным кодом первого блока сети.", "🌐"),
        NftTemplate("celestial_orb", "Небесная Сфера Солярис", "Мифический", "#E91E63", 8_800_000_000_000L, "Энергетическая сфера, освещающая вершину рейтинга.", "🌞"),
        NftTemplate("meteor_relic", "Метеорит 'Альфа-Прайд'", "Мифический", "#E91E63", 11_500_000_000_000L, "Редчайший внеземной камень в цифровой капсуле.", "☄️"),
        NftTemplate("galactic_empress", "Галактическая Диадема", "Мифический", "#E91E63", 14_200_000_000_000L, "Ювелирное творение с кристаллами из далёкой галактики.", "💠"),
        NftTemplate("singularity_eye", "Око Сингулярности", "Мифический", "#E91E63", 16_800_000_000_000L, "Абсолютный наблюдатель всех транзакций сети.", "🧿"),
        NftTemplate("eternal_infinity", "Знак Бесконечности", "Мифический", "#E91E63", 19_500_000_000_000L, "Высший токен портфеля — символ неиссякаемого капитала.", "♾️"),
        NftTemplate("black_hole_core", "Ядро Чёрной Дыры", "Мифический", "#E91E63", 23_500_000_000_000L, "Притягивает ликвидность со всей цифровой вселенной.", "🕳️"),
        NftTemplate("quantum_palace", "Квантовый Дворец", "Мифический", "#E91E63", 28_000_000_000_000L, "Резиденция верховных архитекторов блокчейна.", "🕌"),
        NftTemplate("pulsar_star", "Пульсар 'Орион-7'", "Мифический", "#E91E63", 33_500_000_000_000L, "Маяк энергии, синхронизирующий миллионы блоков.", "💫"),
        NftTemplate("hyper_helix", "Спираль Генома", "Мифический", "#E91E63", 41_000_000_000_000L, "Цифровой код абсолютного совершенства и эволюции.", "🧬"),
        NftTemplate("celestial_harp", "Арфа Созвездий", "Мифический", "#E91E63", 49_000_000_000_000L, "Инструмент, играющий симфонию растущих графиков.", "🎶"),
        NftTemplate("atlas_globe", "Атлас Мультивселенной", "Мифический", "#E91E63", 58_000_000_000_000L, "Полная карта всех цифровых миров и рынков.", "🗺️"),
        NftTemplate("olympus_thunder", "Молния Зевса", "Мифический", "#E91E63", 70_000_000_000_000L, "Неудержимый импульс, пробивающий любые рекорды.", "⚡"),
        NftTemplate("chrono_citadel", "Цитадель Времени", "Мифический", "#E91E63", 84_000_000_000_000L, "Несокрушимая крепость над волнами волатильности.", "🏯"),
        NftTemplate("omega_prism", "Призма Омега", "Мифический", "#E91E63", 102_000_000_000_000L, "Предпоследний артефакт великого собрания FortuneTycoon.", "🔷"),
        NftTemplate("universe_crown", "Корона Вселенной", "Мифический", "#E91E63", 125_000_000_000_000L, "Абсолютный венец коллекции — лишь единицы владеют ею.", "🌌")
    )

    fun getTemplateByKey(key: String): NftTemplate {
        return NFT_TEMPLATES.firstOrNull { it.key == key } ?: NFT_TEMPLATES[0]
    }

    // Deterministic rate generator with offline catch up for Crypto Rate
    fun calculateRateCatchUp(
        startRate: Long,
        startSeed: Long,
        lastUpdateAtMs: Long,
        nowMs: Long
    ): Triple<Long, Long, Long> {
        if (lastUpdateAtMs == 0L) {
            return Triple(1_000_000L, startSeed, nowMs)
        }
        val elapsed = nowMs - lastUpdateAtMs
        if (elapsed < RATE_UPDATE_INTERVAL_MS) {
            return Triple(startRate, startSeed, lastUpdateAtMs)
        }
        var intervals = (elapsed / RATE_UPDATE_INTERVAL_MS).toInt()
        if (intervals <= 0) {
            return Triple(startRate, startSeed, lastUpdateAtMs)
        }
        val originalIntervals = intervals
        if (intervals > 10000) {
            intervals = 10000
        }

        var currentRate = startRate
        var currentSeed = startSeed
        val rng = Random()
        for (i in 0 until intervals) {
            rng.setSeed(currentSeed)
            val change = -12 + rng.nextInt(28)
            currentRate = (currentRate * (100 + change) / 100).coerceIn(100_000L, 10_000_000L)
            currentSeed = rng.nextLong()
        }

        val finalTime = lastUpdateAtMs + originalIntervals * RATE_UPDATE_INTERVAL_MS
        return Triple(currentRate, currentSeed, finalTime)
    }

    /**
     * Строит детерминированную историю курса RPCoin с реальными таймстемпами
     * для интерактивного биржевого графика (последние [maxPoints] точек с шагом 1 мин).
     */
    fun buildRateHistoryCatchUp(
        startRate: Long,
        startSeed: Long,
        lastUpdateAtMs: Long,
        nowMs: Long,
        maxPoints: Int = 24
    ): List<RpcRatePoint> {
        val safeMax = maxPoints.coerceAtLeast(8)
        val effectiveLastMs = if (lastUpdateAtMs > 0L) lastUpdateAtMs else nowMs
        val elapsed = (nowMs - effectiveLastMs).coerceAtLeast(0L)
        val rawIntervals = (elapsed / RATE_UPDATE_INTERVAL_MS).toInt().coerceIn(0, 10000)

        val recorded = mutableListOf<RpcRatePoint>()
        var currentRate = startRate.coerceAtLeast(100_000L)
        var currentSeed = startSeed
        val rng = Random()

        val firstRecordedStep = (rawIntervals - (safeMax - 1)).coerceAtLeast(0)
        if (rawIntervals == 0) {
            recorded.add(
                RpcRatePoint(
                    priceDollars = (1_000_000.0 / currentRate).toFloat(),
                    timestampMs = effectiveLastMs
                )
            )
        } else {
            // Add the starting anchor if it's within the window
            if (firstRecordedStep == 0) {
                recorded.add(
                    RpcRatePoint(
                        priceDollars = (1_000_000.0 / currentRate).toFloat(),
                        timestampMs = effectiveLastMs
                    )
                )
            }
            for (i in 0 until rawIntervals) {
                rng.setSeed(currentSeed)
                val change = -12 + rng.nextInt(28)
                currentRate = (currentRate * (100 + change) / 100).coerceIn(100_000L, 10_000_000L)
                currentSeed = rng.nextLong()
                if (i + 1 >= firstRecordedStep) {
                    recorded.add(
                        RpcRatePoint(
                            priceDollars = (1_000_000.0 / currentRate).toFloat(),
                            timestampMs = effectiveLastMs + (i + 1).toLong() * RATE_UPDATE_INTERVAL_MS
                        )
                    )
                }
            }
        }

        // Backfill older points deterministically if fewer than 16 intervals elapsed since last save
        val desiredMinPoints = safeMax.coerceAtMost(18)
        if (recorded.size < desiredMinPoints) {
            val anchor = recorded.first()
            var backPrice = anchor.priceDollars
            var backTime = anchor.timestampMs
            val backRng = Random(startSeed xor 0x5A17C9L)
            val prefix = mutableListOf<RpcRatePoint>()
            val needed = desiredMinPoints - recorded.size
            for (i in 0 until needed) {
                backTime -= RATE_UPDATE_INTERVAL_MS
                val pctStep = (-7 + backRng.nextInt(15)) / 100f
                backPrice = (backPrice * (1f + pctStep)).coerceIn(0.10f, 10.0f)
                prefix.add(RpcRatePoint(priceDollars = backPrice, timestampMs = backTime))
            }
            prefix.reverse()
            return (prefix + recorded).takeLast(safeMax)
        }

        return recorded.takeLast(safeMax)
    }

    // Deterministic NFT value calculator with double-layer overflow protection
    fun calculateCurrentNftValue(
        purchasePrice: Long,
        seed: Long,
        purchasedAtMs: Long,
        nowMs: Long
    ): Long {
        val elapsed = nowMs - purchasedAtMs
        if (elapsed < NFT_UPDATE_INTERVAL_MS) {
            return purchasePrice
        }
        var intervals = (elapsed / NFT_UPDATE_INTERVAL_MS).toInt()
        if (intervals <= 0) return purchasePrice
        if (intervals > 10000) {
            intervals = 10000
        }

        var currentValue = purchasePrice
        val rng = Random(seed)

        val minValueFloor = (purchasePrice / 20).coerceAtLeast(100L)
        val maxValueCeiling = purchasePrice * 50

        for (i in 0 until intervals) {
            val randVal = rng.nextGaussian()
            val changePercent = (randVal * 22 + 3).toInt().coerceIn(-30, 45)
            val multiplierPercent = (100 + changePercent).coerceIn(70, 145)
            currentValue = (currentValue * multiplierPercent / 100).coerceIn(minValueFloor, maxValueCeiling)
        }
        return currentValue
    }
}
