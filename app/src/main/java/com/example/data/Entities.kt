package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_state")
data class UserState(
    @PrimaryKey val id: Int = 0,
    val nickname: String = "Новичок",
    val balance: Long = 5000L,
    val level: Int = 1,
    val xp: Int = 0,
    val factionId: String? = null,
    val hasDriverLicense: Boolean = false,
    val hasLuxuryLicense: Boolean = false,
    val hasCasinoLicense: Boolean = false,
    val dailyAdCount: Int = 0,
    val lastAdTimestamp: Long = 0L,
    val energy: Int = 100,
    val lastEnergyUpdate: Long = System.currentTimeMillis(),
    val hasCompletedTutorial: Boolean = false,
    val prestigeLevel: Int = 0,
    val permanentMultiplier: Float = 1.0f,
    val mood: Int = 100,
    val currentServer: String = "Atlant",
    val ownedHouseKey: String? = null,
    val ownedYachtKey: String? = null,
    val reputation: Int = 0,
    val garagesCount: Int = 0,
    val purchasedWatches: String = "",
    val activeFrame: String? = null,
    val activeNickEffect: String? = null,
    val hasReceivedStarter: Boolean = false,
    val ownedLuxuryProperties: String = "",
    val cryptoBalance: Long = 0L,
    val hasSeenCryptoWarning: Boolean = false,
    val hasAcceptedTOS: Boolean = false,
    val currentEpochIndex: Int = 0,
    val epochVariantSeed: Long = 0L,
    val cryptoMiningPower: Long = 0L,
    val lastCryptoMiningCollect: Long = System.currentTimeMillis(),
    val stakedCryptoAmount: Long = 0L,
    val stakedCryptoTimestamp: Long = 0L,
    val seasonPassXp: Int = 0,
    val seasonPassClaimed: String = "",
    val dragRaceWins: Int = 0,
    val dragRaceLosses: Int = 0,
    val lastDailyRewardTimestamp: Long = 0L,
    val dailyRewardStreak: Int = 0,
    val syndicateName: String? = null,
    val syndicateLevel: Int = 0,
    val syndicateBank: Long = 0L,
    val completedDailyQuests: String = "",
    val lastQuestsResetTimestamp: Long = 0L,
    val highestWin: Long = 0L,
    val totalEarnedCash: Long = 0L,
    val upgraderWinStreak: Int = 0,
    val highestUpgraderStreak: Int = 0,
    val totalUpgradesDone: Int = 0,
    val casesOpenedCount: Int = 0,
    val dailyEarnedCash: Long = 0L,
    val dailyCasesOpened: Int = 0,
    val dailyUpgraderStreak: Int = 0,
    val claimedAchievements: String = "",
    val claimedEventRewards: String = "",
    val propertyTaxWarnings: Int = 0,
    val lastTaxCheckTimestamp: Long = 0L,
    val unpaidPropertyTaxAmount: Long = 0L,
    val wonAuctionItems: String = "",
    val bankDeposit: Long = 0L,
    val lastDepositInterestTimestamp: Long = 0L,
    val bankLoan: Long = 0L,
    val ownedPhones: String = "",
    val activePhoneKey: String? = null,
    val activePhoneNumber: String? = null,
    val totalSimRollsCount: Int = 0,
    val avatarUri: String? = null,
    val activeBannerTheme: String? = null,
    val activeStatusBadge: String? = null,
    val activeAvatarAura: String? = null,
    val isAdminUnlocked: Boolean = false,
    val showAdminBadge: Boolean = true,
    val adminBadgeBeforeNick: Boolean = false,
    val lastQuestDateKey: String = ""
)

val UserState.effectiveNickname: String
    get() = if (nickname == "Новичок") {
        when {
            level <= 2 -> "Новичок"
            level <= 5 -> "Начинающий предприниматель"
            level <= 9 -> "Уличный гонщик"
            level <= 14 -> "Перспективный"
            level <= 19 -> "Мелкий бизнесмен"
            level <= 29 -> "Крупный делец"
            level <= 39 -> "Миллионер"
            level <= 49 -> "Мультимиллионер"
            level <= 79 -> "Олигарх"
            level <= 99 -> "Властелин бизнеса"
            else -> "Теневой магнат"
        }
    } else {
        nickname
    }

@Entity(tableName = "inventory_cars")
data class InventoryCar(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val carKey: String,
    val customPlate: String? = null,
    val engineTuningLevel: Int = 0,
    val suspensionTuningLevel: Int = 0,
    val brakesTuningLevel: Int = 0,
    val nitroInstalled: Boolean = false,
    val hasBodyKit: Boolean = false,
    val paintColorHex: String? = null,
    val neonColorHex: String? = null,
    val purchasePrice: Long = 0L,
    val acquiredAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false
)

@Entity(tableName = "upgrade_logs")
data class UpgradeLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameMode: String, // "UPGRADER", "CRASH", "WHEEL", "CASES"
    val sourceCarName: String? = null,
    val targetCarName: String? = null,
    val chancePercent: Double = 0.0,
    val status: String, // "SUCCESS", "FAIL", "WIN", "LOSE"
    val profitValue: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface GameDao {
    @Query("SELECT * FROM user_state WHERE id = 0")
    fun getUserStateFlow(): Flow<UserState?>

    @Query("SELECT * FROM user_state WHERE id = 0")
    suspend fun getUserState(): UserState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserState(userState: UserState)

    @Query("SELECT * FROM inventory_cars ORDER BY acquiredAt DESC")
    fun getInventoryCarsFlow(): Flow<List<InventoryCar>>

    @Query("SELECT * FROM inventory_cars ORDER BY acquiredAt DESC")
    suspend fun getAllCars(): List<InventoryCar>

    @Query("SELECT COUNT(*) FROM inventory_cars")
    suspend fun getCarsCount(): Int

    @Query("SELECT * FROM inventory_cars WHERE id = :carId")
    suspend fun getCarById(carId: Int): InventoryCar?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCar(car: InventoryCar): Long

    @Delete
    suspend fun deleteCar(car: InventoryCar)

    @Query("DELETE FROM inventory_cars WHERE id = :carId")
    suspend fun deleteCarById(carId: Int)

    @Query("SELECT * FROM upgrade_logs ORDER BY timestamp DESC LIMIT 30")
    fun getRecentLogsFlow(): Flow<List<UpgradeLog>>

    @Query("SELECT * FROM upgrade_logs ORDER BY timestamp DESC LIMIT 30")
    suspend fun getRecentLogs(): List<UpgradeLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: UpgradeLog)

    @Query("SELECT * FROM owned_businesses ORDER BY purchasedAt DESC")
    fun getOwnedBusinessesFlow(): Flow<List<OwnedBusiness>>

    @Query("SELECT * FROM owned_businesses")
    suspend fun getOwnedBusinesses(): List<OwnedBusiness>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOwnedBusiness(business: OwnedBusiness): Long

    @Delete
    suspend fun deleteOwnedBusiness(business: OwnedBusiness)

    @Query("UPDATE owned_businesses SET lastCollectedAt = :timestamp")
    suspend fun collectAllBusinesses(timestamp: Long)

    @Query("UPDATE user_state SET balance = balance - :amount WHERE id = 0 AND :amount >= 0 AND balance >= :amount")
    suspend fun deductBalanceIfSufficient(amount: Long): Int

    @Query("UPDATE user_state SET balance = balance + :amount WHERE id = 0")
    suspend fun refundBalance(amount: Long)

    @Transaction
    suspend fun insertCarIfCapacityAllows(car: InventoryCar): Boolean {
        val state = getUserState() ?: return false
        val capacity = 3 + state.garagesCount
        val currentCount = getCarsCount()
        if (currentCount + 1 > capacity) return false
        insertCar(car)
        return true
    }

    @Transaction
    suspend fun deductEnergyIfSufficient(amount: Int, now: Long): Boolean {
        val state = getUserState() ?: return false
        val lastUpdate = state.lastEnergyUpdate
        var currentEnergy = state.energy
        var currentLastUpdate = state.lastEnergyUpdate
        val maxEnergy = 100 + state.level * 5
        if (currentEnergy >= maxEnergy) {
            currentLastUpdate = now
        } else if (lastUpdate == 0L) {
            currentLastUpdate = now
        } else {
            val elapsedSec = (now - lastUpdate) / 1000L
            if (elapsedSec >= 30) {
                val intervals = (elapsedSec / 30).toInt()
                currentEnergy = minOf(maxEnergy, state.energy + intervals)
                currentLastUpdate = if (currentEnergy >= maxEnergy) now else (lastUpdate + intervals * 30000L)
            }
        }
        if (currentEnergy < amount) return false
        insertUserState(state.copy(energy = currentEnergy - amount, lastEnergyUpdate = currentLastUpdate))
        return true
    }

    @Transaction
    suspend fun buyEnergyBoostTransaction(
        cost: Long,
        addEnergy: Int,
        fillToMax: Boolean,
        allowOvercharge: Boolean,
        now: Long
    ): Int {
        val state = getUserState() ?: return -3
        if (state.balance < cost) return -1

        val maxEnergy = 100 + state.level * 5
        var currentEnergy = state.energy
        var currentLastUpdate = state.lastEnergyUpdate
        if (currentEnergy >= maxEnergy) {
            currentLastUpdate = now
        } else if (currentLastUpdate == 0L) {
            currentLastUpdate = now
        } else {
            val elapsedSec = (now - currentLastUpdate) / 1000L
            if (elapsedSec >= 30) {
                val intervals = (elapsedSec / 30).toInt()
                currentEnergy = minOf(maxEnergy, state.energy + intervals)
                currentLastUpdate = if (currentEnergy >= maxEnergy) now else (currentLastUpdate + intervals * 30000L)
            }
        }

        if (!allowOvercharge && currentEnergy >= maxEnergy) {
            return -2
        }

        val targetEnergy = when {
            fillToMax && allowOvercharge -> maxOf(currentEnergy, maxEnergy) + addEnergy
            fillToMax -> maxEnergy
            allowOvercharge -> currentEnergy + addEnergy
            else -> minOf(maxEnergy, currentEnergy + addEnergy)
        }

        insertUserState(
            state.copy(
                balance = state.balance - cost,
                energy = targetEnergy,
                lastEnergyUpdate = if (targetEnergy >= maxEnergy) now else currentLastUpdate
            )
        )
        return targetEnergy
    }

    @Transaction
    suspend fun applyMultiCaseResult(costDelta: Long, cars: List<InventoryCar>, logs: List<UpgradeLog>): Boolean {
        val state = getUserState() ?: return false
        if (state.balance < costDelta) return false
        val capacity = 3 + state.garagesCount
        val currentCount = getCarsCount()
        if (currentCount + cars.size > capacity) return false
        insertUserState(state.copy(balance = state.balance - costDelta))
        for (car in cars) {
            insertCar(car)
        }
        for (log in logs) {
            insertLog(log)
        }
        return true
    }

    @Query("SELECT * FROM crypto_rate_state WHERE id = 1")
    suspend fun getCryptoRateState(): CryptoRateState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCryptoRateState(rateState: CryptoRateState)

    @Query("SELECT * FROM owned_nft ORDER BY purchasedAt DESC")
    fun getOwnedNftsFlow(): Flow<List<OwnedNft>>

    @Query("SELECT * FROM owned_nft")
    suspend fun getOwnedNfts(): List<OwnedNft>

    @Query("SELECT * FROM owned_nft WHERE id = :id")
    suspend fun getNftById(id: Long): OwnedNft?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNft(nft: OwnedNft): Long

    @Query("DELETE FROM owned_nft WHERE id = :id")
    suspend fun deleteNft(id: Long)

    @Transaction
    suspend fun exchangeToCrypto(gameCurrencyAmount: Long): Boolean {
        if (gameCurrencyAmount <= 0L) return false
        val state = getUserState() ?: return false
        if (state.balance < gameCurrencyAmount) return false
        val rateState = getCryptoRateState() ?: return false
        val rate = rateState.currentRate
        if (rate <= 0L || gameCurrencyAmount > Long.MAX_VALUE / rate) return false
        val rawCryptoReceived = gameCurrencyAmount * rate
        val fee = (rawCryptoReceived / 10000L) * 200L // 2% fee without overflow
        val cryptoReceived = (rawCryptoReceived - fee).coerceAtLeast(0L)
        if (cryptoReceived <= 0L) return false
        val nextCrypto = if (state.cryptoBalance > Long.MAX_VALUE - cryptoReceived) Long.MAX_VALUE else state.cryptoBalance + cryptoReceived
        insertUserState(state.copy(
            balance = state.balance - gameCurrencyAmount,
            cryptoBalance = nextCrypto
        ))
        return true
    }

    @Transaction
    suspend fun exchangeToGame(cryptoAmount: Long): Boolean {
        if (cryptoAmount <= 0L) return false
        val state = getUserState() ?: return false
        if (state.cryptoBalance < cryptoAmount) return false
        val rateState = getCryptoRateState() ?: return false
        val rate = rateState.currentRate
        if (rate <= 0L) return false
        val rawGameReceived = cryptoAmount / rate
        val fee = (rawGameReceived / 10000L) * 200L // 2% fee without overflow
        val gameReceived = rawGameReceived - fee
        if (gameReceived <= 0L) return false
        val nextBalance = if (state.balance > Long.MAX_VALUE - gameReceived) Long.MAX_VALUE else state.balance + gameReceived
        insertUserState(state.copy(
            balance = nextBalance,
            cryptoBalance = state.cryptoBalance - cryptoAmount
        ))
        return true
    }

    @Transaction
    suspend fun buyNft(templateKey: String, priceCrypto: Long, nowMs: Long, seed: Long): Boolean {
        if (priceCrypto <= 0L) return false
        val state = getUserState() ?: return false
        if (state.cryptoBalance < priceCrypto) return false
        insertUserState(state.copy(cryptoBalance = state.cryptoBalance - priceCrypto))
        insertNft(OwnedNft(
            nftTemplateKey = templateKey,
            purchasePriceCrypto = priceCrypto,
            currentValueCrypto = priceCrypto,
            lastValueUpdateAt = nowMs,
            priceSeed = seed,
            purchasedAt = nowMs
        ))
        return true
    }

    @Transaction
    suspend fun sellNft(nftId: Long, nowMs: Long): Boolean {
        val nft = getNftById(nftId) ?: return false
        val actualValue = com.example.utils.CryptoEngine.calculateCurrentNftValue(
            nft.purchasePriceCrypto,
            nft.priceSeed,
            nft.purchasedAt,
            nowMs
        )
        val state = getUserState() ?: return false
        insertUserState(state.copy(cryptoBalance = state.cryptoBalance + actualValue))
        deleteNft(nftId)
        return true
    }

    @Query("DELETE FROM inventory_cars")
    suspend fun deleteAllCars()

    @Query("DELETE FROM owned_businesses")
    suspend fun deleteAllBusinesses()

    @Query("DELETE FROM owned_nft")
    suspend fun deleteAllNfts()

    @Query("DELETE FROM owned_phone_numbers")
    suspend fun deleteAllPhoneNumbers()

    @Query("DELETE FROM upgrade_logs")
    suspend fun deleteAllLogs()

    @Transaction
    suspend fun restoreFullBackup(
        userState: UserState,
        cars: List<InventoryCar>,
        businesses: List<OwnedBusiness>,
        phoneNumbers: List<OwnedPhoneNumber>,
        nfts: List<OwnedNft>,
        cryptoRateState: CryptoRateState?,
        upgradeLogs: List<UpgradeLog>
    ) {
        deleteAllCars()
        deleteAllBusinesses()
        deleteAllNfts()
        deleteAllPhoneNumbers()
        deleteAllLogs()

        insertUserState(userState)
        cars.forEach { insertCar(it) }
        businesses.forEach { insertOwnedBusiness(it) }
        phoneNumbers.forEach { insertPhoneNumber(it) }
        nfts.forEach { insertNft(it) }
        if (cryptoRateState != null) {
            insertCryptoRateState(cryptoRateState)
        }
        upgradeLogs.forEach { insertLog(it) }
    }

    @Transaction
    suspend fun performRebirthTransaction(
        nextPrestige: Int,
        nextMultiplier: Float,
        nextEpochIndex: Int,
        nextVariantSeed: Long,
        starterCar: InventoryCar,
        startingBalance: Long,
        startingEnergy: Int,
        starterMood: Int,
        nowMs: Long
    ): Boolean {
        val state = getUserState() ?: return false
        
        // 1. Delete all assets
        deleteAllCars()
        deleteAllBusinesses()
        deleteAllPhoneNumbers()
        deleteAllNfts()

        // 2. Insert starter car
        insertCar(starterCar)

        // 3. Reset userState with the new prestige/epoch values
        insertUserState(state.copy(
            balance = startingBalance,
            level = 1,
            xp = 0,
            factionId = null,
            hasDriverLicense = false,
            hasLuxuryLicense = false,
            hasCasinoLicense = false,
            dailyAdCount = 0,
            lastAdTimestamp = 0L,
            energy = startingEnergy,
            lastEnergyUpdate = nowMs,
            hasCompletedTutorial = true, // Keep tutorial skipped during rebirth
            prestigeLevel = nextPrestige,
            permanentMultiplier = nextMultiplier,
            mood = starterMood,
            ownedHouseKey = null,
            ownedYachtKey = null,
            hasReceivedStarter = true,
            currentEpochIndex = nextEpochIndex,
            epochVariantSeed = nextVariantSeed,
            cryptoBalance = 0L,
            garagesCount = 0,
            reputation = 0,
            purchasedWatches = "",
            activeFrame = null,
            activeNickEffect = null,
            ownedLuxuryProperties = "",
            cryptoMiningPower = 0L,
            lastCryptoMiningCollect = nowMs,
            stakedCryptoAmount = 0L,
            stakedCryptoTimestamp = 0L,
            seasonPassXp = 0,
            seasonPassClaimed = "",
            lastDailyRewardTimestamp = 0L,
            dailyRewardStreak = 0,
            syndicateName = null,
            syndicateLevel = 0,
            syndicateBank = 0L,
            completedDailyQuests = "",
            lastQuestsResetTimestamp = nowMs,
            ownedPhones = "",
            activePhoneKey = null,
            activePhoneNumber = null,
            totalSimRollsCount = 0,
            avatarUri = state.avatarUri,
            activeBannerTheme = null,
            activeStatusBadge = null,
            activeAvatarAura = null,
            isAdminUnlocked = state.isAdminUnlocked,
            showAdminBadge = state.showAdminBadge,
            adminBadgeBeforeNick = state.adminBadgeBeforeNick,
            lastQuestDateKey = state.lastQuestDateKey
        ))
        return true
    }

    @Query("SELECT * FROM owned_phone_numbers ORDER BY isEquipped DESC, marketPrice DESC")
    fun getOwnedPhoneNumbersFlow(): Flow<List<OwnedPhoneNumber>>

    @Query("SELECT * FROM owned_phone_numbers")
    suspend fun getOwnedPhoneNumbers(): List<OwnedPhoneNumber>

    @Query("SELECT * FROM owned_phone_numbers WHERE id = :id")
    suspend fun getPhoneNumberById(id: Long): OwnedPhoneNumber?

    @Query("SELECT * FROM owned_phone_numbers WHERE isEquipped = 1 LIMIT 1")
    suspend fun getEquippedPhoneNumber(): OwnedPhoneNumber?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoneNumber(number: OwnedPhoneNumber): Long

    @Query("DELETE FROM owned_phone_numbers WHERE id = :id")
    suspend fun deletePhoneNumberById(id: Long)

    @Query("UPDATE owned_phone_numbers SET isEquipped = 0")
    suspend fun unequipAllPhoneNumbers()

    @Query("UPDATE owned_phone_numbers SET isEquipped = 1 WHERE id = :id")
    suspend fun equipPhoneNumberById(id: Long)

    @Transaction
    suspend fun equipPhoneNumberTransaction(id: Long) {
        unequipAllPhoneNumbers()
        equipPhoneNumberById(id)
    }
}

@Entity(tableName = "owned_businesses")
data class OwnedBusiness(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val businessKey: String,
    val name: String,
    val category: String,
    val purchasePrice: Long,
    val incomePerMinute: Long,
    val purchasedAt: Long = System.currentTimeMillis(),
    val lastCollectedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "owned_nft")
data class OwnedNft(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nftTemplateKey: String,
    val purchasePriceCrypto: Long,
    val currentValueCrypto: Long,
    val lastValueUpdateAt: Long,
    val priceSeed: Long,
    val purchasedAt: Long
)

@Entity(tableName = "crypto_rate_state")
data class CryptoRateState(
    @PrimaryKey val id: Int = 1,
    val currentRate: Long,
    val lastRateUpdateAt: Long,
    val rateSeed: Long
)

@Entity(tableName = "owned_phone_numbers")
data class OwnedPhoneNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawDigits: String,
    val formattedNumber: String,
    val patternType: String,
    val rarity: String,
    val marketPrice: Long,
    val incomeBonusPercent: Int,
    val isEquipped: Boolean = false,
    val acquiredAt: Long = System.currentTimeMillis()
)
