package com.example.utils

import com.example.BuildConfig
import com.example.data.CryptoRateState
import com.example.data.InventoryCar
import com.example.data.OwnedBusiness
import com.example.data.OwnedNft
import com.example.data.OwnedPhoneNumber
import com.example.data.UpgradeLog
import com.example.data.UserState
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.security.MessageDigest
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@JsonClass(generateAdapter = true)
data class BackupUserState(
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
    val lastEnergyUpdate: Long = 0L,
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
    val lastCryptoMiningCollect: Long = 0L,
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

@JsonClass(generateAdapter = true)
data class BackupCar(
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
    val acquiredAt: Long = 0L,
    val isFavorite: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BackupBusiness(
    val businessKey: String,
    val name: String,
    val category: String,
    val purchasePrice: Long,
    val incomePerMinute: Long,
    val purchasedAt: Long = 0L,
    val lastCollectedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupPhoneNumber(
    val rawDigits: String,
    val formattedNumber: String,
    val patternType: String,
    val rarity: String,
    val marketPrice: Long,
    val incomeBonusPercent: Int,
    val isEquipped: Boolean = false,
    val acquiredAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupNft(
    val nftTemplateKey: String,
    val purchasePriceCrypto: Long,
    val currentValueCrypto: Long,
    val lastValueUpdateAt: Long,
    val priceSeed: Long,
    val purchasedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupCryptoRate(
    val currentRate: Long,
    val lastRateUpdateAt: Long,
    val rateSeed: Long
)

@JsonClass(generateAdapter = true)
data class BackupUpgradeLog(
    val gameMode: String,
    val sourceCarName: String? = null,
    val targetCarName: String? = null,
    val chancePercent: Double = 0.0,
    val status: String,
    val profitValue: Long = 0L,
    val timestamp: Long = 0L
)

@JsonClass(generateAdapter = true)
data class FullBackupPayload(
    val version: Int = CURRENT_BACKUP_VERSION,
    val exportedAt: Long = 0L,
    val userState: BackupUserState,
    val cars: List<BackupCar> = emptyList(),
    val businesses: List<BackupBusiness> = emptyList(),
    val phoneNumbers: List<BackupPhoneNumber> = emptyList(),
    val nfts: List<BackupNft> = emptyList(),
    val cryptoRateState: BackupCryptoRate? = null,
    val upgradeLogs: List<BackupUpgradeLog> = emptyList(),
    val activatedPromos: List<String> = emptyList(),
    val avatarBase64: String? = null
) {
    companion object {
        const val CURRENT_BACKUP_VERSION = 2
    }
}

data class BackupSummary(
    val version: Int,
    val nickname: String,
    val level: Int,
    val balance: Long,
    val cryptoBalance: Long,
    val bankDeposit: Long,
    val carsCount: Int,
    val businessesCount: Int,
    val phoneNumbersCount: Int,
    val phonesCount: Int,
    val propertiesCount: Int,
    val watchesCount: Int,
    val nftsCount: Int
)

data class DecodedBackupData(
    val version: Int,
    val userState: UserState,
    val cars: List<InventoryCar>,
    val businesses: List<OwnedBusiness>,
    val phoneNumbers: List<OwnedPhoneNumber>,
    val nfts: List<OwnedNft>,
    val cryptoRateState: CryptoRateState?,
    val upgradeLogs: List<UpgradeLog>,
    val activatedPromos: List<String>,
    val summary: BackupSummary,
    val avatarBase64: String? = null
)

object BackupSerializer {
    private const val DEFAULT_BACKUP_SALT_PLACEHOLDER = "CHANGE_ME_LOCAL_BACKUP_SALT"
    private const val LOCAL_FALLBACK_INTEGRITY_TAG = "FT_BACKUP_CHECKSUM_V2"
    private const val MAX_ENCODED_BACKUP_CHARS = 2_000_000
    private const val MAX_RESTORED_LIST_ITEMS = 500
    private const val MAX_RESTORED_PROMOS = 200
    private const val MAX_SAFE_CURRENCY = 1_000_000_000_000_000L

    private fun resolveBackupSalt(): String {
        val configured = BuildConfig.BACKUP_SALT.trim()
        return if (configured.isEmpty() || configured == DEFAULT_BACKUP_SALT_PLACEHOLDER) {
            LOCAL_FALLBACK_INTEGRITY_TAG
        } else {
            configured
        }
    }

    private fun constantTimeEqualsIgnoreCase(a: String, b: String): Boolean {
        val aBytes = a.lowercase().toByteArray(Charsets.UTF_8)
        val bBytes = b.lowercase().toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val payloadAdapter by lazy { moshi.adapter(FullBackupPayload::class.java) }

    fun calculateSha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encodeFullBackup(
        userState: UserState,
        cars: List<InventoryCar>,
        businesses: List<OwnedBusiness>,
        phoneNumbers: List<OwnedPhoneNumber>,
        nfts: List<OwnedNft>,
        cryptoRateState: CryptoRateState?,
        upgradeLogs: List<UpgradeLog>,
        activatedPromos: List<String>,
        exportedAt: Long = System.currentTimeMillis(),
        avatarBase64: String? = null
    ): String {
        val payload = FullBackupPayload(
            version = FullBackupPayload.CURRENT_BACKUP_VERSION,
            exportedAt = exportedAt,
            userState = userState.toBackup(),
            cars = cars.take(MAX_RESTORED_LIST_ITEMS).map { it.toBackup() },
            businesses = businesses.take(MAX_RESTORED_LIST_ITEMS).map { it.toBackup() },
            phoneNumbers = phoneNumbers.take(MAX_RESTORED_LIST_ITEMS).map { it.toBackup() },
            nfts = nfts.take(MAX_RESTORED_LIST_ITEMS).map { it.toBackup() },
            cryptoRateState = cryptoRateState?.toBackup(),
            upgradeLogs = upgradeLogs.take(30).map { it.toBackup() },
            activatedPromos = activatedPromos.distinct().take(MAX_RESTORED_PROMOS),
            avatarBase64 = avatarBase64
        )
        val json = payloadAdapter.toJson(payload)
        val hash = calculateSha256("$json${resolveBackupSalt()}")
        val combined = "$hash|$json"
        return Base64.UrlSafe.encode(combined.toByteArray(Charsets.UTF_8))
    }

    fun inspectBackup(encodedString: String): BackupSummary? {
        return decodeBackup(encodedString)?.summary
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decodeBackup(
        encodedString: String,
        fallbackPlateGenerator: () -> String = { "А777АА 77" }
    ): DecodedBackupData? {
        val cleaned = encodedString.trim()
        if (cleaned.isEmpty() || cleaned.length > MAX_ENCODED_BACKUP_CHARS) return null

        return try {
            val decodedBytes = decodeBase64Flexible(cleaned) ?: return null
            val decoded = String(decodedBytes, Charsets.UTF_8)
            val parts = decoded.split("|", limit = 2)
            if (parts.size != 2) return null
            val hash = parts[0]
            val jsonString = parts[1]

            val expectedHash = calculateSha256("$jsonString${resolveBackupSalt()}")
            if (!constantTimeEqualsIgnoreCase(hash, expectedHash)) {
                return null
            }

            if (jsonString.contains("\"userState\"") && jsonString.contains("\"version\":2")) {
                val payload = payloadAdapter.fromJson(jsonString) ?: return null
                val now = System.currentTimeMillis()
                val restoredState = payload.userState.toEntity(now)
                val restoredCars = payload.cars.take(MAX_RESTORED_LIST_ITEMS).map { it.toEntity(now) }
                val restoredBusinesses = payload.businesses.take(MAX_RESTORED_LIST_ITEMS).map { it.toEntity(now) }
                val restoredPhoneNumbers = payload.phoneNumbers.take(MAX_RESTORED_LIST_ITEMS).map { it.toEntity(now) }
                val restoredNfts = payload.nfts.take(MAX_RESTORED_LIST_ITEMS).map { it.toEntity() }
                val restoredRate = payload.cryptoRateState?.toEntity()
                val restoredLogs = payload.upgradeLogs.take(50).map { it.toEntity() }

                val summary = buildSummary(
                    version = payload.version,
                    state = restoredState,
                    carsCount = restoredCars.size,
                    businessesCount = restoredBusinesses.size,
                    phoneNumbersCount = restoredPhoneNumbers.size,
                    nftsCount = restoredNfts.size
                )

                DecodedBackupData(
                    version = payload.version,
                    userState = restoredState,
                    cars = restoredCars,
                    businesses = restoredBusinesses,
                    phoneNumbers = restoredPhoneNumbers,
                    nfts = restoredNfts,
                    cryptoRateState = restoredRate,
                    upgradeLogs = restoredLogs,
                    activatedPromos = payload.activatedPromos
                        .map { it.trim() }
                        .filter { it.length in 1..80 }
                        .distinct()
                        .take(MAX_RESTORED_PROMOS),
                    summary = summary,
                    avatarBase64 = payload.avatarBase64?.takeIf { it.length <= 500_000 }
                )
            } else {
                decodeLegacyV1(jsonString, fallbackPlateGenerator)
            }
        } catch (_: Exception) {
            null
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodeBase64Flexible(input: String): ByteArray? {
        val urlCodec = Base64.UrlSafe.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL)
        return try {
            urlCodec.decode(input)
        } catch (_: Exception) {
            try {
                Base64.Default.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(input)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun decodeLegacyV1(
        jsonString: String,
        fallbackPlateGenerator: () -> String
    ): DecodedBackupData? {
        fun extractString(key: String): String? {
            val pattern = "\"$key\":\"?([^\",}]+)\"?".toRegex()
            return pattern.find(jsonString)?.groupValues?.get(1)
        }
        fun extractLong(key: String): Long? {
            val pattern = "\"$key\":([\\d]+)".toRegex()
            return pattern.find(jsonString)?.groupValues?.get(1)?.toLongOrNull()
        }
        fun extractBoolean(key: String): Boolean {
            val pattern = "\"$key\":(true|false)".toRegex()
            return pattern.find(jsonString)?.groupValues?.get(1)?.toBoolean() ?: false
        }

        val nickname = (extractString("nickname") ?: "Игрок").trim().take(32).ifBlank { "Игрок" }
        val balance = (extractLong("balance") ?: 5000L).coerceIn(0L, MAX_SAFE_CURRENCY)
        val level = (extractLong("level")?.toInt() ?: 1).coerceIn(1, 10_000)
        val xp = (extractLong("xp")?.toInt() ?: 0).coerceIn(0, 100_000_000)
        val factionId = extractString("factionId").let { if (it == "null" || it.isNullOrBlank()) null else it.take(40) }
        val driverLicense = extractBoolean("driverLicense")
        val luxuryLicense = extractBoolean("luxuryLicense")
        val casinoLicense = extractBoolean("casinoLicense")
        val prestige = (extractLong("prestige")?.toInt() ?: 0).coerceIn(0, 1_000)
        val rawMultiplier = extractString("multiplier")?.toFloatOrNull() ?: 1.0f
        val multiplier = if (rawMultiplier.isFinite()) rawMultiplier.coerceIn(1.0f, 1_000.0f) else 1.0f
        val energy = (extractLong("energy")?.toInt() ?: 100).coerceIn(0, 100_000)

        val now = System.currentTimeMillis()
        val restoredState = UserState(
            nickname = nickname,
            balance = balance,
            level = level,
            xp = xp,
            factionId = factionId,
            hasDriverLicense = driverLicense,
            hasLuxuryLicense = luxuryLicense,
            hasCasinoLicense = casinoLicense,
            prestigeLevel = prestige,
            permanentMultiplier = multiplier,
            energy = energy,
            lastEnergyUpdate = now,
            hasReceivedStarter = true
        )

        val carsMatch = "carKey\":\"([^\"]+)\"[^}]*customPlate\":\"([^\"]*)\"[^}]*price\":(\\d+)(?:[^}]*color\":\"([^\"]*)\")?".toRegex()
        val restoredCars = carsMatch.findAll(jsonString).map { match ->
            val key = match.groupValues[1]
            val plate = match.groupValues[2].ifBlank { fallbackPlateGenerator() }
            val price = match.groupValues[3].toLongOrNull() ?: 10000L
            val color = match.groupValues.getOrNull(4)?.takeIf { it.isNotBlank() }
            InventoryCar(
                carKey = key,
                customPlate = plate,
                paintColorHex = color,
                purchasePrice = price,
                acquiredAt = now
            )
        }.toList()

        val summary = buildSummary(
            version = 1,
            state = restoredState,
            carsCount = restoredCars.size,
            businessesCount = 0,
            phoneNumbersCount = 0,
            nftsCount = 0
        )

        return DecodedBackupData(
            version = 1,
            userState = restoredState,
            cars = restoredCars,
            businesses = emptyList(),
            phoneNumbers = emptyList(),
            nfts = emptyList(),
            cryptoRateState = null,
            upgradeLogs = emptyList(),
            activatedPromos = emptyList(),
            summary = summary
        )
    }

    fun buildSummary(
        version: Int,
        state: UserState,
        carsCount: Int,
        businessesCount: Int,
        phoneNumbersCount: Int,
        nftsCount: Int
    ): BackupSummary {
        val phonesCount = state.ownedPhones.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().size
        val propertiesCount = buildSet {
            state.ownedHouseKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            state.ownedYachtKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            state.ownedLuxuryProperties.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        }.size
        val watchesCount = state.purchasedWatches.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().size

        return BackupSummary(
            version = version,
            nickname = state.nickname,
            level = state.level,
            balance = state.balance,
            cryptoBalance = state.cryptoBalance,
            bankDeposit = state.bankDeposit,
            carsCount = carsCount,
            businessesCount = businessesCount,
            phoneNumbersCount = phoneNumbersCount,
            phonesCount = phonesCount,
            propertiesCount = propertiesCount,
            watchesCount = watchesCount,
            nftsCount = nftsCount
        )
    }
}

private fun UserState.toBackup() = BackupUserState(
    nickname = nickname,
    balance = balance,
    level = level,
    xp = xp,
    factionId = factionId,
    hasDriverLicense = hasDriverLicense,
    hasLuxuryLicense = hasLuxuryLicense,
    hasCasinoLicense = hasCasinoLicense,
    dailyAdCount = dailyAdCount,
    lastAdTimestamp = lastAdTimestamp,
    energy = energy,
    lastEnergyUpdate = lastEnergyUpdate,
    hasCompletedTutorial = hasCompletedTutorial,
    prestigeLevel = prestigeLevel,
    permanentMultiplier = permanentMultiplier,
    mood = mood,
    currentServer = currentServer,
    ownedHouseKey = ownedHouseKey,
    ownedYachtKey = ownedYachtKey,
    reputation = reputation,
    garagesCount = garagesCount,
    purchasedWatches = purchasedWatches,
    activeFrame = activeFrame,
    activeNickEffect = activeNickEffect,
    hasReceivedStarter = hasReceivedStarter,
    ownedLuxuryProperties = ownedLuxuryProperties,
    cryptoBalance = cryptoBalance,
    hasSeenCryptoWarning = hasSeenCryptoWarning,
    hasAcceptedTOS = hasAcceptedTOS,
    currentEpochIndex = currentEpochIndex,
    epochVariantSeed = epochVariantSeed,
    cryptoMiningPower = cryptoMiningPower,
    lastCryptoMiningCollect = lastCryptoMiningCollect,
    stakedCryptoAmount = stakedCryptoAmount,
    stakedCryptoTimestamp = stakedCryptoTimestamp,
    seasonPassXp = seasonPassXp,
    seasonPassClaimed = seasonPassClaimed,
    dragRaceWins = dragRaceWins,
    dragRaceLosses = dragRaceLosses,
    lastDailyRewardTimestamp = lastDailyRewardTimestamp,
    dailyRewardStreak = dailyRewardStreak,
    syndicateName = syndicateName,
    syndicateLevel = syndicateLevel,
    syndicateBank = syndicateBank,
    completedDailyQuests = completedDailyQuests,
    lastQuestsResetTimestamp = lastQuestsResetTimestamp,
    highestWin = highestWin,
    totalEarnedCash = totalEarnedCash,
    upgraderWinStreak = upgraderWinStreak,
    highestUpgraderStreak = highestUpgraderStreak,
    totalUpgradesDone = totalUpgradesDone,
    casesOpenedCount = casesOpenedCount,
    dailyEarnedCash = dailyEarnedCash,
    dailyCasesOpened = dailyCasesOpened,
    dailyUpgraderStreak = dailyUpgraderStreak,
    claimedAchievements = claimedAchievements,
    claimedEventRewards = claimedEventRewards,
    propertyTaxWarnings = propertyTaxWarnings,
    lastTaxCheckTimestamp = lastTaxCheckTimestamp,
    unpaidPropertyTaxAmount = unpaidPropertyTaxAmount,
    wonAuctionItems = wonAuctionItems,
    bankDeposit = bankDeposit,
    lastDepositInterestTimestamp = lastDepositInterestTimestamp,
    bankLoan = bankLoan,
    ownedPhones = ownedPhones,
    activePhoneKey = activePhoneKey,
    activePhoneNumber = activePhoneNumber,
    totalSimRollsCount = totalSimRollsCount,
    avatarUri = avatarUri,
    activeBannerTheme = activeBannerTheme,
    activeStatusBadge = activeStatusBadge,
    activeAvatarAura = activeAvatarAura,
    isAdminUnlocked = isAdminUnlocked,
    showAdminBadge = showAdminBadge,
    adminBadgeBeforeNick = adminBadgeBeforeNick,
    lastQuestDateKey = lastQuestDateKey
)

private fun BackupUserState.toEntity(now: Long) = UserState(
    id = 0,
    nickname = nickname.trim().take(32).ifBlank { "Новичок" },
    balance = balance.coerceIn(0L, 1_000_000_000_000_000L),
    level = level.coerceIn(1, 10_000),
    xp = xp.coerceIn(0, 100_000_000),
    factionId = factionId?.take(40),
    hasDriverLicense = hasDriverLicense,
    hasLuxuryLicense = hasLuxuryLicense,
    hasCasinoLicense = hasCasinoLicense,
    dailyAdCount = dailyAdCount.coerceIn(0, 1_000),
    lastAdTimestamp = lastAdTimestamp.coerceAtLeast(0L),
    energy = energy.coerceIn(0, 100_000),
    lastEnergyUpdate = if (lastEnergyUpdate > 0L) lastEnergyUpdate else now,
    hasCompletedTutorial = hasCompletedTutorial,
    prestigeLevel = prestigeLevel.coerceIn(0, 1_000),
    permanentMultiplier = if (permanentMultiplier.isFinite()) permanentMultiplier.coerceIn(1.0f, 1_000.0f) else 1.0f,
    mood = mood.coerceIn(0, 100),
    currentServer = currentServer.trim().take(40).ifBlank { "Atlant" },
    ownedHouseKey = ownedHouseKey?.take(64),
    ownedYachtKey = ownedYachtKey?.take(64),
    reputation = reputation.coerceIn(0, 100_000_000),
    garagesCount = garagesCount.coerceIn(0, 1_000),
    purchasedWatches = purchasedWatches.take(2_000),
    activeFrame = activeFrame?.take(64),
    activeNickEffect = activeNickEffect?.take(64),
    hasReceivedStarter = hasReceivedStarter,
    ownedLuxuryProperties = ownedLuxuryProperties.take(2_000),
    cryptoBalance = cryptoBalance.coerceIn(0L, 1_000_000_000_000_000L),
    hasSeenCryptoWarning = hasSeenCryptoWarning,
    hasAcceptedTOS = hasAcceptedTOS,
    currentEpochIndex = currentEpochIndex.coerceIn(0, 100),
    epochVariantSeed = epochVariantSeed,
    cryptoMiningPower = cryptoMiningPower.coerceIn(0L, 1_000_000_000_000L),
    lastCryptoMiningCollect = if (lastCryptoMiningCollect > 0L) lastCryptoMiningCollect else now,
    stakedCryptoAmount = stakedCryptoAmount.coerceIn(0L, 1_000_000_000_000_000L),
    stakedCryptoTimestamp = stakedCryptoTimestamp.coerceAtLeast(0L),
    seasonPassXp = seasonPassXp.coerceIn(0, 100_000_000),
    seasonPassClaimed = seasonPassClaimed.take(2_000),
    dragRaceWins = dragRaceWins.coerceIn(0, 10_000_000),
    dragRaceLosses = dragRaceLosses.coerceIn(0, 10_000_000),
    lastDailyRewardTimestamp = lastDailyRewardTimestamp.coerceAtLeast(0L),
    dailyRewardStreak = dailyRewardStreak.coerceIn(0, 10_000),
    syndicateName = syndicateName?.take(48),
    syndicateLevel = syndicateLevel.coerceIn(0, 5),
    syndicateBank = syndicateBank.coerceIn(0L, 1_000_000_000_000_000L),
    completedDailyQuests = completedDailyQuests.take(2_000),
    lastQuestsResetTimestamp = lastQuestsResetTimestamp.coerceAtLeast(0L),
    highestWin = highestWin.coerceIn(0L, 1_000_000_000_000_000L),
    totalEarnedCash = totalEarnedCash.coerceIn(0L, 1_000_000_000_000_000L),
    upgraderWinStreak = upgraderWinStreak.coerceIn(0, 100_000),
    highestUpgraderStreak = highestUpgraderStreak.coerceIn(0, 100_000),
    totalUpgradesDone = totalUpgradesDone.coerceIn(0, 10_000_000),
    casesOpenedCount = casesOpenedCount.coerceIn(0, 10_000_000),
    dailyEarnedCash = dailyEarnedCash.coerceIn(0L, 1_000_000_000_000_000L),
    dailyCasesOpened = dailyCasesOpened.coerceIn(0, 1_000_000),
    dailyUpgraderStreak = dailyUpgraderStreak.coerceIn(0, 100_000),
    claimedAchievements = claimedAchievements.take(4_000),
    claimedEventRewards = claimedEventRewards.take(2_000),
    propertyTaxWarnings = propertyTaxWarnings.coerceIn(0, 100),
    lastTaxCheckTimestamp = lastTaxCheckTimestamp.coerceAtLeast(0L),
    unpaidPropertyTaxAmount = unpaidPropertyTaxAmount.coerceIn(0L, 1_000_000_000_000_000L),
    wonAuctionItems = wonAuctionItems.take(2_000),
    bankDeposit = bankDeposit.coerceIn(0L, 1_000_000_000_000_000L),
    lastDepositInterestTimestamp = lastDepositInterestTimestamp.coerceAtLeast(0L),
    bankLoan = bankLoan.coerceIn(0L, 1_000_000_000_000_000L),
    ownedPhones = ownedPhones.take(2_000),
    activePhoneKey = activePhoneKey?.take(64),
    activePhoneNumber = activePhoneNumber?.take(32),
    totalSimRollsCount = totalSimRollsCount.coerceIn(0, 10_000_000),
    avatarUri = avatarUri,
    activeBannerTheme = activeBannerTheme,
    activeStatusBadge = activeStatusBadge,
    activeAvatarAura = activeAvatarAura,
    isAdminUnlocked = isAdminUnlocked,
    showAdminBadge = showAdminBadge,
    adminBadgeBeforeNick = adminBadgeBeforeNick,
    lastQuestDateKey = lastQuestDateKey
)

private fun InventoryCar.toBackup() = BackupCar(
    carKey = carKey,
    customPlate = customPlate,
    engineTuningLevel = engineTuningLevel,
    suspensionTuningLevel = suspensionTuningLevel,
    brakesTuningLevel = brakesTuningLevel,
    nitroInstalled = nitroInstalled,
    hasBodyKit = hasBodyKit,
    paintColorHex = paintColorHex,
    neonColorHex = neonColorHex,
    purchasePrice = purchasePrice,
    acquiredAt = acquiredAt,
    isFavorite = isFavorite
)

private fun BackupCar.toEntity(now: Long) = InventoryCar(
    carKey = carKey,
    customPlate = customPlate,
    engineTuningLevel = engineTuningLevel.coerceAtLeast(0),
    suspensionTuningLevel = suspensionTuningLevel.coerceAtLeast(0),
    brakesTuningLevel = brakesTuningLevel.coerceAtLeast(0),
    nitroInstalled = nitroInstalled,
    hasBodyKit = hasBodyKit,
    paintColorHex = paintColorHex,
    neonColorHex = neonColorHex,
    purchasePrice = purchasePrice.coerceAtLeast(0L),
    acquiredAt = if (acquiredAt > 0L) acquiredAt else now,
    isFavorite = isFavorite
)

private fun OwnedBusiness.toBackup() = BackupBusiness(
    businessKey = businessKey,
    name = name,
    category = category,
    purchasePrice = purchasePrice,
    incomePerMinute = incomePerMinute,
    purchasedAt = purchasedAt,
    lastCollectedAt = lastCollectedAt
)

private fun BackupBusiness.toEntity(now: Long) = OwnedBusiness(
    businessKey = businessKey,
    name = name,
    category = category,
    purchasePrice = purchasePrice.coerceAtLeast(0L),
    incomePerMinute = incomePerMinute.coerceAtLeast(0L),
    purchasedAt = if (purchasedAt > 0L) purchasedAt else now,
    lastCollectedAt = if (lastCollectedAt > 0L) lastCollectedAt else now
)

private fun OwnedPhoneNumber.toBackup() = BackupPhoneNumber(
    rawDigits = rawDigits,
    formattedNumber = formattedNumber,
    patternType = patternType,
    rarity = rarity,
    marketPrice = marketPrice,
    incomeBonusPercent = incomeBonusPercent,
    isEquipped = isEquipped,
    acquiredAt = acquiredAt
)

private fun BackupPhoneNumber.toEntity(now: Long) = OwnedPhoneNumber(
    rawDigits = rawDigits,
    formattedNumber = formattedNumber,
    patternType = patternType,
    rarity = rarity,
    marketPrice = marketPrice.coerceAtLeast(0L),
    incomeBonusPercent = incomeBonusPercent.coerceAtLeast(0),
    isEquipped = isEquipped,
    acquiredAt = if (acquiredAt > 0L) acquiredAt else now
)

private fun OwnedNft.toBackup() = BackupNft(
    nftTemplateKey = nftTemplateKey,
    purchasePriceCrypto = purchasePriceCrypto,
    currentValueCrypto = currentValueCrypto,
    lastValueUpdateAt = lastValueUpdateAt,
    priceSeed = priceSeed,
    purchasedAt = purchasedAt
)

private fun BackupNft.toEntity() = OwnedNft(
    nftTemplateKey = nftTemplateKey,
    purchasePriceCrypto = purchasePriceCrypto.coerceAtLeast(0L),
    currentValueCrypto = currentValueCrypto.coerceAtLeast(0L),
    lastValueUpdateAt = lastValueUpdateAt,
    priceSeed = priceSeed,
    purchasedAt = purchasedAt
)

private fun CryptoRateState.toBackup() = BackupCryptoRate(
    currentRate = currentRate,
    lastRateUpdateAt = lastRateUpdateAt,
    rateSeed = rateSeed
)

private fun BackupCryptoRate.toEntity() = CryptoRateState(
    id = 1,
    currentRate = currentRate.coerceAtLeast(1L),
    lastRateUpdateAt = lastRateUpdateAt,
    rateSeed = rateSeed
)

private fun UpgradeLog.toBackup() = BackupUpgradeLog(
    gameMode = gameMode,
    sourceCarName = sourceCarName,
    targetCarName = targetCarName,
    chancePercent = chancePercent,
    status = status,
    profitValue = profitValue,
    timestamp = timestamp
)

private fun BackupUpgradeLog.toEntity() = UpgradeLog(
    gameMode = gameMode,
    sourceCarName = sourceCarName,
    targetCarName = targetCarName,
    chancePercent = chancePercent,
    status = status,
    profitValue = profitValue,
    timestamp = timestamp
)
