package com.example.utils

import androidx.compose.ui.graphics.Color
import com.example.data.InventoryCar
import com.example.data.OwnedBusiness
import com.example.data.OwnedNft
import com.example.data.OwnedPhoneNumber
import com.example.data.UserState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class SeasonType(
    val code: String,
    val badgeTitle: String,
    val icon: String
) {
    WINTER("WINTER", "ЗИМА", "❄️"),
    SPRING("SPRING", "ВЕСНА", "🌸"),
    SUMMER("SUMMER", "ЛЕТО", "☀️"),
    AUTUMN("AUTUMN", "ОСЕНЬ", "🍂")
}

data class SeasonMilestoneDef(
    val id: String,
    val title: String,
    val desc: String,
    val reqXp: Int,
    val cashReward: Long,
    val carKey: String?,
    val titleReward: String
)

data class SeasonShowcaseCar(
    val icon: String,
    val title: String,
    val color: Color
)

data class SeasonInfo(
    val type: SeasonType,
    val year: Int,
    val eventTitle: String,
    val subtitle: String,
    val daysRemaining: Int,
    val hoursRemaining: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val showcaseCars: List<SeasonShowcaseCar>,
    val milestones: List<SeasonMilestoneDef>
)

object SeasonEngine {
    fun getSeasonTypeForMonth(month: Int): SeasonType = when (month) {
        Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> SeasonType.WINTER
        Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> SeasonType.SPRING
        Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> SeasonType.SUMMER
        else -> SeasonType.AUTUMN
    }

    fun getCurrentSeason(nowMs: Long = System.currentTimeMillis()): SeasonInfo {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        val type = getSeasonTypeForMonth(month)

        // End of current meteorological season (next season start at 00:00:00)
        val endCal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (type) {
                SeasonType.WINTER -> {
                    if (month == Calendar.DECEMBER) {
                        set(Calendar.YEAR, year + 1)
                    }
                    set(Calendar.MONTH, Calendar.MARCH)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                SeasonType.SPRING -> {
                    set(Calendar.MONTH, Calendar.JUNE)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                SeasonType.SUMMER -> {
                    set(Calendar.MONTH, Calendar.SEPTEMBER)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                SeasonType.AUTUMN -> {
                    set(Calendar.MONTH, Calendar.DECEMBER)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
            }
        }

        val diffMs = (endCal.timeInMillis - nowMs).coerceAtLeast(3600_000L)
        val totalHours = diffMs / 3_600_000L
        val daysRemaining = (totalHours / 24L).toInt()
        val hoursRemaining = (totalHours % 24L).toInt()
        val displayYear = if (type == SeasonType.WINTER && month == Calendar.DECEMBER) year else year

        return when (type) {
            SeasonType.WINTER -> SeasonInfo(
                type = SeasonType.WINTER,
                year = displayYear,
                eventTitle = "❄️ ЗИМНИЙ СЕЗОН $displayYear",
                subtitle = "Ледяные гиперкары, морозные коллекции и праздничные бонусы до весны!",
                daysRemaining = daysRemaining,
                hoursRemaining = hoursRemaining,
                primaryColor = Color(0xFF64D2FF),
                secondaryColor = Color(0xFF5E5CE6),
                showcaseCars = listOf(
                    SeasonShowcaseCar("❄️", "Porsche 911 GT3 RS 'Arctic Frost'", Color(0xFF64D2FF)),
                    SeasonShowcaseCar("🏔️", "Mercedes-Maybach GLS 600 'Winter Edition'", Color(0xFFE5F0FF)),
                    SeasonShowcaseCar("💎", "Bugatti Chiron 'Ice Diamond'", Color(0xFF00E5FF))
                ),
                milestones = listOf(
                    SeasonMilestoneDef("ev_winter_1", "Этап 1: Первый снег", "Наберите 100 XP сезона", 100, 120_000L, null, "❄️ Зимний старт"),
                    SeasonMilestoneDef("ev_winter_2", "Этап 2: Ледяной драйв", "Наберите 300 XP сезона", 300, 280_000L, null, "🧊 Ледяной курс"),
                    SeasonMilestoneDef("ev_winter_3", "Этап 3: Арктический GT3", "Наберите 600 XP сезона", 600, 550_000L, "winter_gt3_ice", "🏁 Арктический пилот"),
                    SeasonMilestoneDef("ev_winter_4", "Этап 4: Зимний Maybach", "Наберите 1000 XP сезона", 1000, 1_100_000L, "winter_gls_maybach", "🎩 Полярный статус"),
                    SeasonMilestoneDef("ev_winter_5", "Этап 5: Ледяной Гиперкар", "Наберите 2000 XP сезона", 2000, 2_800_000L, "winter_bugatti_frost", "👑 Властелин зимы")
                )
            )
            SeasonType.SPRING -> SeasonInfo(
                type = SeasonType.SPRING,
                year = displayYear,
                eventTitle = "🌸 ВЕСЕННИЙ СЕЗОН $displayYear",
                subtitle = "Свежие коллекции спорткаров, яркий апгрейд и весенние награды!",
                daysRemaining = daysRemaining,
                hoursRemaining = hoursRemaining,
                primaryColor = Color(0xFF30D158),
                secondaryColor = Color(0xFFFF80AB),
                showcaseCars = listOf(
                    SeasonShowcaseCar("🌸", "Ferrari Roma 'Spring Blossom'", Color(0xFFFF80AB)),
                    SeasonShowcaseCar("⚡", "Cyberpunk Pickup 2077", Color(0xFF64D2FF)),
                    SeasonShowcaseCar("💎", "Porsche 911 Turbo S 'Emerald'", Color(0xFF30D158))
                ),
                milestones = listOf(
                    SeasonMilestoneDef("ev_spring_1", "Этап 1: Весенний импульс", "Наберите 100 XP сезона", 100, 120_000L, null, "🌱 Свежий старт"),
                    SeasonMilestoneDef("ev_spring_2", "Этап 2: Цветочный бриз", "Наберите 300 XP сезона", 300, 280_000L, null, "🌸 Весенний поток"),
                    SeasonMilestoneDef("ev_spring_3", "Этап 3: Кибер-пикап", "Наберите 600 XP сезона", 600, 550_000L, "cyber_truck_2077", "⚡ Весенний драйв"),
                    SeasonMilestoneDef("ev_spring_4", "Этап 4: Ferrari Blossom", "Наберите 1000 XP сезона", 1000, 1_100_000L, "spring_ferrari_roma", "🏎️ Коллекционер весны"),
                    SeasonMilestoneDef("ev_spring_5", "Этап 5: Золотой флагман", "Наберите 2000 XP сезона", 2000, 2_800_000L, "hyper_bugatti_gold", "👑 Лидер весны")
                )
            )
            SeasonType.SUMMER -> SeasonInfo(
                type = SeasonType.SUMMER,
                year = displayYear,
                eventTitle = "☀️ ЛЕТНИЙ СЕЗОН $displayYear",
                subtitle = "Жаркие кабриолеты, солнечные награды и лимитированные гиперкары!",
                daysRemaining = daysRemaining,
                hoursRemaining = hoursRemaining,
                primaryColor = Color(0xFFFFD60A),
                secondaryColor = Color(0xFFFF9F0A),
                showcaseCars = listOf(
                    SeasonShowcaseCar("☀️", "Porsche 911 Speedster 'Summer Sunset'", Color(0xFFFFD60A)),
                    SeasonShowcaseCar("⚡", "Cyberpunk Pickup 2077", Color(0xFF64D2FF)),
                    SeasonShowcaseCar("🏆", "Bugatti Chiron 'Summer Gold Edition'", Color(0xFF30D158))
                ),
                milestones = listOf(
                    SeasonMilestoneDef("ev_m1", "Уровень 1: Старт Сезона", "Получите 100 XP в гонках и казино", 100, 100_000L, null, "☀️ Летний Бриз"),
                    SeasonMilestoneDef("ev_m2", "Уровень 2: Азартный Бриз", "Получите 300 XP сезона", 300, 250_000L, null, "🌊 Океанский Бриз"),
                    SeasonMilestoneDef("ev_m3", "Уровень 3: Кибер-Драйв", "Получите 600 XP сезона", 600, 500_000L, "cyber_truck_2077", "⚡ Кибер-Гонщик"),
                    SeasonMilestoneDef("ev_m4", "Уровень 4: Летний Суперкабрио", "Получите 1000 XP сезона", 1000, 1_000_000L, "summer_cabrio", "🏎️ Мастер Скорости"),
                    SeasonMilestoneDef("ev_m5", "Уровень 5: Золотой Гиперкар", "Получите 2000 XP сезона", 2000, 2_500_000L, "hyper_bugatti_gold", "👑 Король Сезона")
                )
            )
            SeasonType.AUTUMN -> SeasonInfo(
                type = SeasonType.AUTUMN,
                year = displayYear,
                eventTitle = "🍂 ОСЕННИЙ СЕЗОН $displayYear",
                subtitle = "Янтарные суперкары, бархатная коллекция и крупные выплаты!",
                daysRemaining = daysRemaining,
                hoursRemaining = hoursRemaining,
                primaryColor = Color(0xFFFF9F0A),
                secondaryColor = Color(0xFFFF453A),
                showcaseCars = listOf(
                    SeasonShowcaseCar("🍂", "Aston Martin DBS 'Amber Autumn'", Color(0xFFFF9F0A)),
                    SeasonShowcaseCar("🔥", "McLaren 720S 'Crimson Leaf'", Color(0xFFFF453A)),
                    SeasonShowcaseCar("👑", "Bugatti Chiron 'Summer Gold Edition'", Color(0xFFFFD60A))
                ),
                milestones = listOf(
                    SeasonMilestoneDef("ev_autumn_1", "Этап 1: Золотой лист", "Наберите 100 XP сезона", 100, 120_000L, null, "🍂 Осенний старт"),
                    SeasonMilestoneDef("ev_autumn_2", "Этап 2: Янтарный курс", "Наберите 300 XP сезона", 300, 280_000L, null, "🍁 Янтарный след"),
                    SeasonMilestoneDef("ev_autumn_3", "Этап 3: McLaren Crimson", "Наберите 600 XP сезона", 600, 550_000L, "autumn_mclaren_crimson", "🔥 Бархатный трек"),
                    SeasonMilestoneDef("ev_autumn_4", "Этап 4: Aston Amber", "Наберите 1000 XP сезона", 1000, 1_100_000L, "autumn_aston_amber", "🎩 Золотая осень"),
                    SeasonMilestoneDef("ev_autumn_5", "Этап 5: Золотой Гиперкар", "Наберите 2000 XP сезона", 2000, 2_800_000L, "hyper_bugatti_gold", "👑 Триумф осени")
                )
            )
        }
    }
}

data class DailyQuestDef(
    val id: String,
    val title: String,
    val desc: String,
    val target: Long,
    val rewardCash: Long,
    val rewardCryptoMicro: Long,
    val rewardXp: Int,
    val rewardFrame: String? = null
)

data class DailyQuestStatus(
    val def: DailyQuestDef,
    val current: Long
) {
    val target: Long get() = def.target
    val isReadyToClaim: Boolean get() = current >= target
}

object DailyQuestEngine {
    val QUEST_POOL = listOf(
        DailyQuestDef("q_earn_100k", "💵 Дневная выручка 50k", "Заработайте 50,000 $ за сегодня в любых режимах", 50_000L, 50_000L, 0L, 100),
        DailyQuestDef("q_earn_250k", "💰 Крупный оборот 250k", "Заработайте 250,000 $ за сегодня", 250_000L, 120_000L, 100_000_000L, 150),
        DailyQuestDef("q_earn_1m", "🏦 Миллион за день", "Заработайте 1,000,000 $ за сегодня", 1_000_000L, 350_000L, 250_000_000L, 240),
        DailyQuestDef("q_cases", "🧰 Охотник за кейсами", "Откройте 2 кейса сегодня", 2L, 50_000L, 150_000_000L, 100),
        DailyQuestDef("q_cases_5", "📦 Коллекционер кейсов", "Откройте 5 кейсов сегодня", 5L, 140_000L, 300_000_000L, 180),
        DailyQuestDef("q_upgrader_5", "⚡ Серия в Upgrader", "Сделайте серию из 3 побед в Апгрейдере", 3L, 100_000L, 0L, 150),
        DailyQuestDef("q_upgrader_2", "🔥 Двойной апгрейд", "Одержите 2 победы подряд в Апгрейдере сегодня", 2L, 75_000L, 100_000_000L, 120),
        DailyQuestDef("q_drag", "🏎️ Драг-заезды", "Одержите 3 победы в драг-рейсинге", 3L, 45_000L, 0L, 80),
        DailyQuestDef("q_drag_10", "🏁 Чемпион трассы", "Одержите 10 побед в драг-рейсинге", 10L, 130_000L, 200_000_000L, 160),
        DailyQuestDef("q_upgrades_total", "🛠️ Тюнер-мастер", "Выполните 3 успешных апгрейда авто", 3L, 90_000L, 150_000_000L, 130),
        DailyQuestDef("q_biz_owner", "🏢 Деловая империя", "Владейте минимум 2 бизнесами", 2L, 85_000L, 120_000_000L, 120),
        DailyQuestDef("q_garage_fleet", "🚗 Большой автопарк", "Соберите минимум 3 автомобиля в гараже", 3L, 70_000L, 100_000_000L, 110),
        DailyQuestDef("q_mining_power", "⚡ Крипто-майнер", "Развивайте мощность майнинга от 25 RPC/мин", 25L, 65_000L, 250_000_000L, 120),
        DailyQuestDef("q_nft_owner", "🖼️ Ценитель NFT", "Имейте хотя бы 1 NFT в портфеле", 1L, 75_000L, 200_000_000L, 130),
        DailyQuestDef("q_sim_collector", "📱 Красивый номер", "Получите хотя бы 1 SIM-номер", 1L, 60_000L, 100_000_000L, 100),
        DailyQuestDef("q_bank_saver", "🏛️ Банковский резерв", "Держите на депозите от 100,000 $", 100_000L, 80_000L, 100_000_000L, 110),
        DailyQuestDef("q_season_xp", "✨ Сезонная активность", "Наберите 150 XP сезонного пропуска", 150L, 95_000L, 150_000_000L, 140),
        DailyQuestDef("q_high_roller", "💎 Крупный куш", "Зафиксируйте рекордный выигрыш от 50,000 $", 50_000L, 110_000L, 200_000_000L, 150)
    )

    fun currentDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMs))
    }

    fun getQuestsForDate(dateKey: String = currentDateKey(), count: Int = 5): List<DailyQuestDef> {
        val seed = dateKey.hashCode().toLong() * 6364136223846793005L + 1442695040888963407L
        val shuffled = QUEST_POOL.shuffled(Random(seed))
        return shuffled.take(count.coerceIn(1, QUEST_POOL.size))
    }

    fun findQuest(questId: String): DailyQuestDef? = QUEST_POOL.find { it.id == questId }

    fun evaluateQuestProgress(
        quest: DailyQuestDef,
        userState: UserState,
        carsCount: Int,
        businessesCount: Int,
        nftsCount: Int,
        phoneNumbersCount: Int
    ): Long {
        val current = when (quest.id) {
            "q_earn_100k", "q_earn_250k", "q_earn_1m" -> userState.dailyEarnedCash
            "q_cases", "q_cases_5" -> userState.dailyCasesOpened.toLong()
            "q_upgrader_5", "q_upgrader_2" -> userState.dailyUpgraderStreak.toLong()
            "q_drag", "q_drag_10" -> userState.dragRaceWins.toLong()
            "q_upgrades_total" -> userState.totalUpgradesDone.toLong()
            "q_biz_owner" -> businessesCount.toLong()
            "q_garage_fleet" -> carsCount.toLong()
            "q_mining_power" -> userState.cryptoMiningPower
            "q_nft_owner" -> nftsCount.toLong()
            "q_sim_collector" -> phoneNumbersCount.toLong()
            "q_bank_saver" -> userState.bankDeposit
            "q_season_xp" -> userState.seasonPassXp.toLong()
            "q_high_roller" -> userState.highestWin
            else -> 0L
        }
        return current.coerceIn(0L, quest.target)
    }

    fun buildActiveStatuses(
        userState: UserState,
        cars: List<InventoryCar>,
        businesses: List<OwnedBusiness>,
        nfts: List<OwnedNft>,
        phoneNumbers: List<OwnedPhoneNumber>,
        dateKey: String = currentDateKey()
    ): List<DailyQuestStatus> {
        return getQuestsForDate(dateKey, count = 5).map { q ->
            DailyQuestStatus(
                def = q,
                current = evaluateQuestProgress(
                    quest = q,
                    userState = userState,
                    carsCount = cars.size,
                    businessesCount = businesses.size,
                    nftsCount = nfts.size,
                    phoneNumbersCount = phoneNumbers.size
                )
            )
        }
    }
}
