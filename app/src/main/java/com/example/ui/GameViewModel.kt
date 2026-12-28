package com.example.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import com.example.utils.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random
import kotlin.math.ln
import java.io.File
import java.security.MessageDigest
import android.util.Base64

sealed class CloudSyncState {
    data object Idle : CloudSyncState()
    data object Syncing : CloudSyncState()
    data class Synced(val timestampMs: Long, val message: String) : CloudSyncState()
    data class Error(val message: String) : CloudSyncState()
}

@OptIn(FlowPreview::class)
class GameViewModel @JvmOverloads constructor(
    application: Application,
    private val cloudSaveRepository: CloudSaveRepository? = null,
    val currentUserId: String? = null,
    val currentUserEmail: String? = null
) : AndroidViewModel(application) {
    companion object {
        const val MAX_SYNDICATE_LEVEL = 5
        const val SYNDICATE_CREATE_COST = 100_000L
        const val SYNDICATE_BONUS_PERCENT_PER_LEVEL = 5
        const val MAX_BUSINESS_ACCUMULATION_MINUTES = 240.0
        const val MAX_CRYPTO_MINING_MINUTES = 480L
        const val MICRO_UNITS_PER_RPC = 1_000_000L
        const val UTILITY_BILL_INTERVAL_MS = 10 * 60 * 1000L

        data class BusinessProfitSummary(
            val baseProfit: Long,
            val finalProfit: Long,
            val totalIncomePerMinute: Long,
            val hasCappedBusiness: Boolean
        )

        fun getEffectiveSyndicateLevel(rawLevel: Int): Int =
            rawLevel.coerceIn(0, MAX_SYNDICATE_LEVEL)

        fun getSyndicateBonusPercent(rawLevel: Int): Int =
            getEffectiveSyndicateLevel(rawLevel) * SYNDICATE_BONUS_PERCENT_PER_LEVEL

        fun getSyndicateBonusMultiplier(rawLevel: Int): Double =
            getSyndicateBonusPercent(rawLevel) / 100.0

        fun getSyndicateUpgradeCost(currentLevel: Int): Long? = when (currentLevel) {
            1 -> 500_000L
            2 -> 2_500_000L
            3 -> 12_000_000L
            4 -> 50_000_000L
            else -> null
        }

        fun getEffectiveBusinessIncomePerMinute(business: OwnedBusiness): Long =
            GameData.businesses.find { it.key == business.businessKey }?.incomePerMinute
                ?: business.incomePerMinute

        fun calculatePendingBusinessProfit(
            businesses: List<OwnedBusiness>,
            state: UserState,
            phoneMultiplier: Double,
            nowMs: Long = System.currentTimeMillis()
        ): BusinessProfitSummary {
            if (businesses.isEmpty()) {
                return BusinessProfitSummary(0L, 0L, 0L, false)
            }
            var baseProfit = 0L
            var totalIncomePerMinute = 0L
            var hasCapped = false
            for (b in businesses) {
                val effectiveIncome = getEffectiveBusinessIncomePerMinute(b)
                totalIncomePerMinute += effectiveIncome
                val rawMinutes = (nowMs - b.lastCollectedAt).coerceAtLeast(0L) / 60000.0
                if (rawMinutes >= MAX_BUSINESS_ACCUMULATION_MINUTES) {
                    hasCapped = true
                }
                val elapsedMinutes = rawMinutes.coerceAtMost(MAX_BUSINESS_ACCUMULATION_MINUTES)
                baseProfit += (effectiveIncome * elapsedMinutes).toLong()
            }
            val syndicateMultiplier = getSyndicateBonusMultiplier(state.syndicateLevel)
            val factionBizBonus = if (state.factionId == "royal_builders") 0.18 else 0.0
            val permanentBonus = (state.permanentMultiplier - 1.0f).coerceIn(0.0f, 5.0f).toDouble()
            val totalMultiplier = (1.0 + phoneMultiplier + syndicateMultiplier + factionBizBonus + permanentBonus).coerceAtLeast(1.0)
            val finalProfit = (baseProfit * totalMultiplier).toLong()
            return BusinessProfitSummary(
                baseProfit = baseProfit,
                finalProfit = finalProfit,
                totalIncomePerMinute = totalIncomePerMinute,
                hasCappedBusiness = hasCapped
            )
        }
    }

    private val repository: GameRepository

    val userState: StateFlow<UserState>
    private val _isUserStateLoaded = MutableStateFlow(false)
    val isUserStateLoaded: StateFlow<Boolean> = _isUserStateLoaded.asStateFlow()
    private val _isCarsLoaded = MutableStateFlow(false)
    private val _isBusinessesLoaded = MutableStateFlow(false)
    private val _isNftsLoaded = MutableStateFlow(false)
    val isInitialProfileReady: StateFlow<Boolean> = combine(
        _isUserStateLoaded,
        _isCarsLoaded,
        _isBusinessesLoaded,
        _isNftsLoaded
    ) { userReady, carsReady, businessesReady, nftsReady ->
        userReady && carsReady && businessesReady && nftsReady
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )
    val activeEpochTheme: StateFlow<EpochTheme>
    val inventoryCars: StateFlow<List<InventoryCar>>
    val upgradeLogs: StateFlow<List<UpgradeLog>>
    val ownedBusinesses: StateFlow<List<OwnedBusiness>>
    private val _cloudSyncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Idle)
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()
    private val _lastCloudSyncAt = MutableStateFlow<Long?>(null)
    val lastCloudSyncAt: StateFlow<Long?> = _lastCloudSyncAt.asStateFlow()
    private val cloudSyncMutex = Mutex()
    private val cloudFlushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var cloudAutoSyncJob: Job? = null
    @Volatile
    private var isCloudInitialized = false
    @Volatile
    private var allowCloudAutoOverwrite = false
    @Volatile
    private var isApplyingCloudSnapshot = false
    @Volatile
    private var isSigningOut = false

    // Cooldown timers: Map of JobKey -> Milliseconds when cooldown finishes
    val jobCooldowns = mutableStateMapOf<String, Long>()

    // Sound & Settings States
    val soundEnabled = MutableStateFlow(true)
    val musicEnabled = MutableStateFlow(true)
    val vibrationEnabled = MutableStateFlow(true)

    // Upgrader deterministic outcomes
    val upgraderIsSpinning = MutableStateFlow(false)
    val upgraderResultIsWin = MutableStateFlow(false)
    val upgraderResultAngle = MutableStateFlow(0f)

    // Local Active Jobs status
    private val _activeJobKey = MutableStateFlow<String?>(null)
    val activeJobKey = _activeJobKey.asStateFlow()

    // Upgrader screen choices
    val upgraderMode = MutableStateFlow("CARS") // "CARS" | "WATCHES"
    val selectedSourceCar = MutableStateFlow<InventoryCar?>(null)
    val selectedTargetCar = MutableStateFlow<CarModel?>(null)
    val selectedSourceWatch = MutableStateFlow<WatchModel?>(null)
    val selectedTargetWatch = MutableStateFlow<WatchModel?>(null)
    private val _overchargePurchaseCount = MutableStateFlow(0)
    val overchargePurchaseCount = _overchargePurchaseCount.asStateFlow()

    // Crash Game local state
    private val _crashStatus = MutableStateFlow("IDLE") // IDLE, RUNNING, CRASHED, SUCCESS
    val crashStatus = _crashStatus.asStateFlow()
    
    private val _crashMultiplier = MutableStateFlow(1.0f)
    val crashMultiplier = _crashMultiplier.asStateFlow()

    // Rebirth transition state
    val rebirthTransition = MutableStateFlow<RebirthTransition?>(null)

    private val _crashBetAmount = MutableStateFlow(500L)
    val crashBetAmount = _crashBetAmount.asStateFlow()

    private val _crashWinAmount = MutableStateFlow(0L)
    val crashWinAmount = _crashWinAmount.asStateFlow()

    private var crashJob: Job? = null

    // Wheel of Fortune local state
    private val _wheelStatus = MutableStateFlow("IDLE") // IDLE, SPINNING, WIN, LOSE
    val wheelStatus = _wheelStatus.asStateFlow()

    private val _wheelTargetAngle = MutableStateFlow(0f)
    val wheelTargetAngle = _wheelTargetAngle.asStateFlow()

    private val _wheelBetColor = MutableStateFlow("RED") // RED, BLACK, GOLD
    val wheelBetColor = _wheelBetColor.asStateFlow()

    private val _wheelBetAmount = MutableStateFlow(100L)
    val wheelBetAmount = _wheelBetAmount.asStateFlow()

    private val _wheelResultMessage = MutableStateFlow("")
    val wheelResultMessage = _wheelResultMessage.asStateFlow()

    private var wheelSpinCount = 0

    // Cases local state
    private val _caseStatus = MutableStateFlow("IDLE") // IDLE, SPINNING, REVEALED
    val caseStatus = _caseStatus.asStateFlow()

    private val _casePrizeCar = MutableStateFlow<CarModel?>(null)
    val casePrizeCar = _casePrizeCar.asStateFlow()

    private val _caseItems = MutableStateFlow<List<CarModel>>(emptyList())
    val caseItems = _caseItems.asStateFlow()

    // --- Social & Dynamic World States ---
    private val _cityNews = MutableStateFlow<List<CityNewsItem>>(emptyList())
    val cityNews = _cityNews.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard = _leaderboard.asStateFlow()

    private val _leaderboardBoostExpiry = MutableStateFlow(0L)
    val leaderboardBoostExpiry = _leaderboardBoostExpiry.asStateFlow()

    private val _activeAuction = MutableStateFlow<AuctionPlate?>(null)
    val activeAuction = _activeAuction.asStateFlow()

    private val _auctionLogs = MutableStateFlow<List<String>>(emptyList())
    val auctionLogs = _auctionLogs.asStateFlow()

    private val _multiOpenPrizes = MutableStateFlow<List<CarModel>>(emptyList())
    val multiOpenPrizes = _multiOpenPrizes.asStateFlow()

    private val _lastCaseTotalCost = MutableStateFlow(0L)
    val lastCaseTotalCost = _lastCaseTotalCost.asStateFlow()

    // --- Unique 1/1 Real-time Live Auction States ---
    private val _selectedUniqueAuctionItem = MutableStateFlow<com.example.utils.AuctionItem?>(null)
    val selectedUniqueAuctionItem = _selectedUniqueAuctionItem.asStateFlow()

    private val _uniqueAuctionCurrentBid = MutableStateFlow(0L)
    val uniqueAuctionCurrentBid = _uniqueAuctionCurrentBid.asStateFlow()

    private val _uniqueAuctionHighestBidder = MutableStateFlow("")
    val uniqueAuctionHighestBidder = _uniqueAuctionHighestBidder.asStateFlow()

    private val _uniqueAuctionTimeLeft = MutableStateFlow(30)
    val uniqueAuctionTimeLeft = _uniqueAuctionTimeLeft.asStateFlow()

    private val _uniqueAuctionIsActive = MutableStateFlow(false)
    val uniqueAuctionIsActive = _uniqueAuctionIsActive.asStateFlow()

    private val _uniqueAuctionLogs = MutableStateFlow<List<String>>(emptyList())
    val uniqueAuctionLogs = _uniqueAuctionLogs.asStateFlow()

    private val _uniqueAuctionIsUserHighest = MutableStateFlow(false)
    val uniqueAuctionIsUserHighest = _uniqueAuctionIsUserHighest.asStateFlow()

    private var uniqueAuctionJob: Job? = null

    val ownedNfts: StateFlow<List<OwnedNft>>
    val ownedPhoneNumbers: StateFlow<List<OwnedPhoneNumber>>
    private val _incomingVipCall = MutableStateFlow<VipCallOffer?>(null)
    val incomingVipCall = _incomingVipCall.asStateFlow()
    val isSimRolling = MutableStateFlow(false)
    val lastSimRollResult = MutableStateFlow<NumberPatternResult?>(null)
    val smsMessages = MutableStateFlow<List<Pair<String, String>>>(
        listOf(
            "Atlant Telecom" to "Добро пожаловать в сеть Atlantis 5G! Пользуйтесь лучшей мобильной связью.",
            "Служба Безопасности" to "Ваш номер находится под защитой криптографического шифрования."
        )
    )
    val cryptoRateState = MutableStateFlow<CryptoRateState?>(null)
    val cryptoRateHistory = MutableStateFlow<List<RpcRatePoint>>(emptyList())
    val cryptoProcessing = MutableStateFlow(false)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = GameRepository(database.gameDao())

        userState = repository.userState
            .onEach { state ->
                if (!_isUserStateLoaded.value) {
                    withTimeoutOrNull(700L) {
                        AvatarStorage.preloadAvatarBitmap(state.avatarUri)
                    }
                    _isUserStateLoaded.value = true
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = UserState()
            )

        activeEpochTheme = repository.userState.map { state ->
            val base = com.example.utils.EPOCH_LIST.getOrElse(state.currentEpochIndex) { com.example.utils.EPOCH_LIST[0] }
            com.example.utils.applyVariantShift(base, state.epochVariantSeed)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = com.example.utils.EPOCH_LIST[0]
        )

        inventoryCars = repository.inventoryCars
            .onEach { _isCarsLoaded.value = true }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

        upgradeLogs = repository.upgradeLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        ownedBusinesses = repository.ownedBusinesses
            .onEach { _isBusinessesLoaded.value = true }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

        ownedNfts = repository.ownedNfts
            .onEach { _isNftsLoaded.value = true }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

        ownedPhoneNumbers = repository.ownedPhoneNumbers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

        // Initialize or update crypto rate with offline-догон
        viewModelScope.launch {
            try {
                val existing = repository.getCryptoRateState() ?: CryptoRateState(
                    id = 1,
                    currentRate = 1_000_000L,
                    lastRateUpdateAt = System.currentTimeMillis(),
                    rateSeed = Random.nextLong()
                )
                val now = System.currentTimeMillis()
                val updatedRateResult = CryptoEngine.calculateRateCatchUp(
                    startRate = existing.currentRate,
                    startSeed = existing.rateSeed,
                    lastUpdateAtMs = existing.lastRateUpdateAt,
                    nowMs = now
                )
                val initialHistory = CryptoEngine.buildRateHistoryCatchUp(
                    startRate = existing.currentRate,
                    startSeed = existing.rateSeed,
                    lastUpdateAtMs = existing.lastRateUpdateAt,
                    nowMs = now,
                    maxPoints = 24
                )
                val finalRateState = CryptoRateState(
                    id = 1,
                    currentRate = updatedRateResult.first,
                    rateSeed = updatedRateResult.second,
                    lastRateUpdateAt = updatedRateResult.third
                )
                repository.insertCryptoRateState(finalRateState)
                cryptoRateState.value = finalRateState
                cryptoRateHistory.value = initialHistory
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Crypto Rate update loop (every 60 seconds)
        viewModelScope.launch {
            while (true) {
                delay(60000)
                try {
                    val existing = repository.getCryptoRateState()
                    if (existing != null) {
                        val now = System.currentTimeMillis()
                        val updatedRateResult = CryptoEngine.calculateRateCatchUp(
                            startRate = existing.currentRate,
                            startSeed = existing.rateSeed,
                            lastUpdateAtMs = existing.lastRateUpdateAt,
                            nowMs = now
                        )
                        val finalRateState = CryptoRateState(
                            id = 1,
                            currentRate = updatedRateResult.first,
                            rateSeed = updatedRateResult.second,
                            lastRateUpdateAt = updatedRateResult.third
                        )
                        repository.insertCryptoRateState(finalRateState)
                        cryptoRateState.value = finalRateState
                        val newPoint = RpcRatePoint(
                            priceDollars = (1_000_000.0 / finalRateState.currentRate.coerceAtLeast(1L)).toFloat(),
                            timestampMs = finalRateState.lastRateUpdateAt.takeIf { it > 0L } ?: now
                        )
                        val currentHist = cryptoRateHistory.value
                        if (currentHist.isEmpty()) {
                            cryptoRateHistory.value = CryptoEngine.buildRateHistoryCatchUp(
                                startRate = finalRateState.currentRate,
                                startSeed = finalRateState.rateSeed,
                                lastUpdateAtMs = finalRateState.lastRateUpdateAt,
                                nowMs = now,
                                maxPoints = 24
                            )
                        } else if (currentHist.last().timestampMs != newPoint.timestampMs || currentHist.last().priceDollars != newPoint.priceDollars) {
                            cryptoRateHistory.value = (currentHist + newPoint).takeLast(24)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Initialize UserState, restore from Google Cloud if fresh/account-switched, or grant starter car
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val updated = getUpdatedEnergyState(state)
                if (updated.energy != state.energy) {
                    repository.updateUserState(updated)
                }

                val uid = currentUserId
                val cloudRepo = cloudSaveRepository
                var restoredFromCloud = false

                if (!uid.isNullOrBlank() && cloudRepo != null) {
                    val carsCount = repository.getCarsCount()
                    val bizCount = repository.getOwnedBusinesses().size
                    val nftCount = repository.getOwnedNfts().size
                    val numCount = repository.getOwnedPhoneNumbers().size
                    val lastSyncedUid = sharedPrefs.getString("last_synced_uid", null)
                    val lastCloudSyncMs = sharedPrefs.getLong("last_cloud_sync_ms_$uid", 0L)
                    val localDirtyMs = sharedPrefs.getLong("local_dirty_ms_$uid", 0L)
                    val isFreshLocal = updated.level == 1 &&
                        updated.xp == 0 &&
                        updated.prestigeLevel == 0 &&
                        updated.totalEarnedCash == 0L &&
                        updated.balance == 5000L &&
                        !updated.hasAcceptedTOS &&
                        carsCount <= 1 &&
                        bizCount == 0 &&
                        nftCount == 0 &&
                        numCount == 0
                    val isDifferentUserOnDevice = !lastSyncedUid.isNullOrBlank() && lastSyncedUid != uid

                    val cloudResult = cloudRepo.fetchPrimarySave()
                    if (cloudResult.isFailure) {
                        allowCloudAutoOverwrite = false
                        _cloudSyncState.value = CloudSyncState.Error(
                            cloudResult.exceptionOrNull()?.localizedMessage ?: "Не удалось загрузить данные из облака"
                        )
                    } else {
                        allowCloudAutoOverwrite = true
                        val cloudDoc = cloudResult.getOrNull()
                        val shouldRestoreCloud = cloudDoc != null && (
                            isDifferentUserOnDevice ||
                                isFreshLocal ||
                                (lastCloudSyncMs == 0L && localDirtyMs == 0L) ||
                                (cloudDoc.updatedTimestampMs > lastCloudSyncMs && cloudDoc.updatedTimestampMs >= localDirtyMs)
                            )
                        if (shouldRestoreCloud && cloudDoc != null) {
                            val applied = cloudSyncMutex.withLock { applyCloudSnapshotToLocal(cloudDoc) }
                            if (applied != null) {
                                restoredFromCloud = true
                                val ts = cloudDoc.updatedTimestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                                _lastCloudSyncAt.value = ts
                                sharedPrefs.edit()
                                    .putLong("last_cloud_sync_ms_$uid", ts)
                                    .putLong("local_dirty_ms_$uid", ts)
                                    .apply()
                                _cloudSyncState.value = CloudSyncState.Synced(
                                    timestampMs = ts,
                                    message = "Прогресс и фото восстановлены из облака"
                                )
                                DiagnosticsLogger.info("CloudSync", "Restored cloud save on startup (lvl=${applied.level}, cars=${applied.carsCount})")
                            } else {
                                DiagnosticsLogger.warn("CloudSync", "Startup cloud snapshot failed decode; keeping local state safe")
                            }
                        } else if (cloudDoc != null && lastCloudSyncMs == 0L) {
                            sharedPrefs.edit()
                                .putLong("last_cloud_sync_ms_$uid", cloudDoc.updatedTimestampMs)
                                .apply()
                        }
                    }
                    sharedPrefs.edit().putString("last_synced_uid", uid).apply()
                }

                if (!restoredFromCloud && !updated.hasReceivedStarter) {
                    val carsCount = repository.getCarsCount()
                    if (carsCount == 0 && updated.level == 1 && updated.balance <= 5000L) {
                        repository.addCar(
                            InventoryCar(
                                carKey = "zhiguli",
                                customPlate = generateRandomPlate(),
                                purchasePrice = 12000L,
                                paintColorHex = "#D32F2F"
                            )
                        )
                    }
                    repository.updateUserState(repository.getOrInitializeUserState().copy(hasReceivedStarter = true))
                }

                isCloudInitialized = true
                if (!restoredFromCloud && allowCloudAutoOverwrite && !uid.isNullOrBlank() && cloudRepo != null) {
                    uploadCloudSaveInternal(isAutomatic = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                e.printStackTrace()
                isCloudInitialized = true
            }
        }

        // Automatic background Google Cloud Sync watcher
        if (!currentUserId.isNullOrBlank() && cloudSaveRepository != null) {
            cloudAutoSyncJob = viewModelScope.launch {
                try {
                    combine(
                        repository.userState,
                        repository.inventoryCars,
                        repository.ownedBusinesses,
                        repository.ownedPhoneNumbers,
                        repository.ownedNfts
                    ) { s, c, b, p, n ->
                        buildList {
                            add(s.nickname); add(s.balance); add(s.level); add(s.xp); add(s.prestigeLevel)
                            add(s.permanentMultiplier); add(s.reputation); add(s.garagesCount); add(s.factionId)
                            add(s.hasDriverLicense); add(s.hasLuxuryLicense); add(s.hasCasinoLicense)
                            add(s.avatarUri); add(s.activeFrame); add(s.activeNickEffect); add(s.activeBannerTheme)
                            add(s.activeStatusBadge); add(s.activeAvatarAura); add(s.isAdminUnlocked)
                            add(s.showAdminBadge); add(s.adminBadgeBeforeNick); add(s.hasAcceptedTOS)
                            add(s.hasCompletedTutorial); add(s.hasSeenCryptoWarning); add(s.currentEpochIndex)
                            add(s.epochVariantSeed); add(s.cryptoBalance); add(s.cryptoMiningPower)
                            add(s.lastCryptoMiningCollect); add(s.stakedCryptoAmount); add(s.stakedCryptoTimestamp)
                            add(s.bankDeposit); add(s.lastDepositInterestTimestamp); add(s.bankLoan)
                            add(s.ownedHouseKey); add(s.ownedYachtKey); add(s.ownedLuxuryProperties)
                            add(s.purchasedWatches); add(s.ownedPhones); add(s.activePhoneKey); add(s.activePhoneNumber)
                            add(s.wonAuctionItems); add(s.seasonPassXp); add(s.seasonPassClaimed)
                            add(s.dailyRewardStreak); add(s.lastDailyRewardTimestamp)
                            add(s.syndicateName); add(s.syndicateLevel); add(s.syndicateBank)
                            add(s.completedDailyQuests); add(s.claimedAchievements); add(s.claimedEventRewards)
                            add(s.highestWin); add(s.totalEarnedCash); add(s.upgraderWinStreak)
                            add(s.highestUpgraderStreak); add(s.totalUpgradesDone); add(s.casesOpenedCount)
                            add(s.dragRaceWins); add(s.dragRaceLosses); add(s.unpaidPropertyTaxAmount)
                            add(s.propertyTaxWarnings); add(s.lastTaxCheckTimestamp)
                            add(c.joinToString("|") { "${it.id}:${it.carKey}:${it.engineTuningLevel}:${it.nitroInstalled}:${it.hasBodyKit}:${it.suspensionTuningLevel}:${it.customPlate}:${it.paintColorHex}:${it.isFavorite}" })
                            add(b.joinToString("|") { "${it.id}:${it.businessKey}:${it.incomePerMinute}:${it.lastCollectedAt}" })
                            add(p.joinToString("|") { "${it.id}:${it.rawDigits}:${it.isEquipped}" })
                            add(n.joinToString("|") { "${it.id}:${it.nftTemplateKey}:${it.currentValueCrypto}" })
                        }
                    }
                        .distinctUntilChanged()
                        .drop(1)
                        .onEach {
                            val uid = currentUserId
                            if (isCloudInitialized && !isApplyingCloudSnapshot && !uid.isNullOrBlank()) {
                                sharedPrefs.edit()
                                    .putLong("local_dirty_ms_$uid", System.currentTimeMillis())
                                    .apply()
                            }
                        }
                        .debounce(1800L)
                        .collect {
                            if (isCloudInitialized && !isApplyingCloudSnapshot) {
                                uploadCloudSaveInternal(isAutomatic = true)
                            }
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Real-time energy recovery loop (every 10 seconds check and save)
        viewModelScope.launch {
            while (true) {
                delay(10000)
                try {
                    val currentState = repository.getOrInitializeUserState()
                    val maxEnergy = 100 + currentState.level * 5
                    if (currentState.energy < maxEnergy) {
                        val updated = getUpdatedEnergyState(currentState)
                        if (updated.energy != currentState.energy) {
                            repository.updateUserState(updated)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Pre-populate City News Feed
        _cityNews.value = listOf(
            CityNewsItem("n1", "Предприниматель Алексей приобрёл коллекционный Rolls-Royce Phantom VIII за 25,000,000 $!"),
            CityNewsItem("n2", "Автосалон зафиксировал рекордные продажи спорткаров BMW M5 F90 LCI."),
            CityNewsItem("n3", "Инвестор Виктор выиграл 3,000,000 $ в Колесе Фортуны!"),
            CityNewsItem("n4", "Ателье тюнинга представило новые комплекты неоновой подсветки.")
        )

        // Dynamic District Leaderboard updating loop
        viewModelScope.launch {
            while (true) {
                try {
                    val state = repository.getOrInitializeUserState()
                    val isBoostActive = System.currentTimeMillis() < _leaderboardBoostExpiry.value
                    val list = mutableListOf<LeaderboardEntry>()
                    if (isBoostActive) {
                        list.add(LeaderboardEntry(1, "${state.nickname} 👑", state.level, state.balance, false, "GOLD"))
                        list.add(LeaderboardEntry(2, "Алексей_Холдинг", 45, 250000000L, true, "NEON"))
                        list.add(LeaderboardEntry(3, "Дмитрий_Инвест", 32, 85000000L, true))
                        list.add(LeaderboardEntry(4, "Максим_Капитал", 24, 42000000L, true))
                        list.add(LeaderboardEntry(5, "Виктор_Финанс", 18, 15000000L, true))
                    } else {
                        list.add(LeaderboardEntry(1, "Алексей_Холдинг", 45, 250000000L, true, "NEON"))
                        list.add(LeaderboardEntry(2, "Дмитрий_Инвест", 32, 85000000L, true))
                        list.add(LeaderboardEntry(3, "Максим_Капитал", 24, 42000000L, true))
                        list.add(LeaderboardEntry(4, "Виктор_Финанс", 18, 15000000L, true))
                        list.add(LeaderboardEntry(5, state.nickname, state.level, state.balance, false))
                    }
                    _leaderboard.value = list
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(5000)
            }
        }

        // City News Feed background simulator (every 25 seconds)
        viewModelScope.launch {
            val bots = listOf("Алексей_Холдинг", "Дмитрий_Инвест", "Виктор_Финанс", "Борис_Логистик", "Максим_Капитал", "Артём_Авто", "Сергей_Трейдер", "Роман_Моторс", "Павел_Драйв")
            val carsForNews = listOf("BMW M5 F90 LCI", "Porsche 911 Turbo S", "Lamborghini Aventador SVJ", "Ferrari SF90 Stradale", "Bugatti Chiron Super Sport", "Rolls-Royce Cullinan Black Badge")
            while (true) {
                delay(25000)
                try {
                    val bot = bots.random()
                    val event = when (Random.nextInt(5)) {
                        0 -> "Участник $bot приобрёл сверхмощный ${carsForNews.random()}!"
                        1 -> "Участник $bot выиграл в казино крупную сумму ${Random.nextInt(100000, 1500000)} $!"
                        2 -> "Участник $bot потерял ставку в режиме Crash на высоком множителе."
                        3 -> "Участник $bot установил максимальный тюнинг двигателя в Мастерской."
                        else -> "На закрытом аукционе представлен новый редкий лот."
                    }
                    val current = _cityNews.value.toMutableList()
                    current.add(0, CityNewsItem(System.currentTimeMillis().toString(), event))
                    if (current.size > 20) current.removeAt(current.size - 1)
                    _cityNews.value = current
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // License Plate Auctions real-time simulation (1 second countdown)
        viewModelScope.launch {
            startNewSimulatedAuction()
            while (true) {
                delay(1000)
                try {
                    val auction = _activeAuction.value
                    if (auction != null && auction.isActive) {
                        val secLeft = auction.secondsLeft - 1
                        if (secLeft <= 0) {
                            endSimulatedAuction()
                        } else {
                            var currentBid = auction.currentBid
                            var highestBidder = auction.highestBidder
                            val logs = _auctionLogs.value.toMutableList()
                            // 12% chance for bots to outbid per second if player is highest bidder or randomly
                            if (Random.nextDouble() < 0.12 && highestBidder != "Алексей_Холдинг" && secLeft > 3) {
                                val bot = listOf("Дмитрий_Инвест", "Виктор_Финанс", "Максим_Капитал", "Артём_Авто").random()
                                if (highestBidder != bot && highestBidder != "Алексей_Холдинг") {
                                    val increase = Random.nextLong(10000, 50000)
                                    currentBid += increase
                                    highestBidder = bot
                                    logs.add(0, "$bot поднял ставку до ${String.format("%,d", currentBid)} $!")
                                    if (logs.size > 10) logs.removeAt(logs.size - 1)
                                }
                            }
                            _activeAuction.value = auction.copy(
                                secondsLeft = secLeft,
                                currentBid = currentBid,
                                highestBidder = highestBidder
                            )
                            _auctionLogs.value = logs
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // --- Helper Functions ---
    fun requiredXpForLevel(lvl: Int): Int {
        return lvl * lvl * 150 + 200
    }

    fun generateRandomPlate(): String {
        val letters = listOf("А", "В", "Е", "К", "М", "Н", "О", "Р", "С", "Т", "У", "Х")
        val num1 = Random.nextInt(0, 10)
        val num2 = Random.nextInt(0, 10)
        val num3 = Random.nextInt(0, 10)
        val r1 = letters.random()
        val r2 = letters.random()
        val r3 = letters.random()
        val region = listOf("77", "99", "199", "777", "78", "98", "178")
        return "$r1$num1$num2$num3$r2$r3 ${region.random()}"
    }

    private fun addXp(amount: Int, currentState: UserState): UserState {
        var currentXp = currentState.xp + amount
        var currentLvl = currentState.level
        var reqXp = requiredXpForLevel(currentLvl)

        while (currentXp >= reqXp) {
            currentXp -= reqXp
            currentLvl++
            reqXp = requiredXpForLevel(currentLvl)
        }

        return currentState.copy(level = currentLvl, xp = currentXp)
    }

    fun calculateTotalPropertyValue(): Long {
        var value = 0L
        for (car in inventoryCars.value) {
            val model = GameData.cars.find { it.key == car.carKey } ?: continue
            var carValue = model.basePrice
            // Add tuning values
            carValue += (car.engineTuningLevel * 0.20 * model.basePrice).toLong()
            if (car.nitroInstalled) {
                carValue += 5000L
            }
            if (car.customPlate != null && isElitePlate(car.customPlate)) {
                carValue += 25000L // Elite plate bonus
            }
            value += carValue
        }
        val state = userState.value
        val allPropKeys = buildSet {
            state.ownedHouseKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            state.ownedYachtKey?.takeIf { it.isNotBlank() }?.let { add(it) }
            state.ownedLuxuryProperties.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        }
        for (propKey in allPropKeys) {
            val prop = GameData.properties.find { it.key == propKey }
            if (prop != null) {
                value += prop.basePrice
            }
        }
        for (biz in ownedBusinesses.value) {
            val bizModel = GameData.businesses.find { it.key == biz.businessKey }
            value += bizModel?.basePrice ?: biz.purchasePrice
        }
        val watchKeys = state.purchasedWatches.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        for (watch in availableWatches) {
            if (watchKeys.contains(watch.key)) {
                value += watch.price
            }
        }
        val activePhone = PhoneCatalog.phones.find { it.key == state.activePhoneKey }
        if (activePhone != null) {
            value += activePhone.price
        }
        for (num in ownedPhoneNumbers.value) {
            value += num.marketPrice
        }
        return value
    }

    private fun isElitePlate(plate: String): Boolean {
        val clean = plate.substringBefore(" ").trim()
        if (clean.length < 6) return false
        val digits = clean.filter { it.isDigit() }
        val letters = clean.filter { !it.isDigit() }
        val allSameDigit = digits.length == 3 && digits.toSet().size == 1
        val allSameLetters = letters.length == 3 && letters.toSet().size == 1
        return allSameDigit || allSameLetters
    }

    // --- Job/Work Actions ---
    fun selectActiveJob(jobKey: String?) {
        _activeJobKey.value = jobKey
    }

    fun isJobOnCooldown(jobKey: String): Boolean {
        val finishTime = jobCooldowns[jobKey] ?: return false
        return System.currentTimeMillis() < finishTime
    }

    fun getJobCooldownRemaining(jobKey: String): Int {
        val finishTime = jobCooldowns[jobKey] ?: return 0
        val remainingMs = finishTime - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun completeWork(jobKey: String, successFactor: Double) {
        val job = GameData.jobs.find { it.key == jobKey } ?: return
        // Reject duplicate completion calls while cooldown is already active
        if (isJobOnCooldown(jobKey)) return

        // Apply cooldown and clear active job synchronously before any async DB work
        // so fast tapping immediately sees the cooldown in the very next frame.
        val startedAt = System.currentTimeMillis()
        val initialFactionId = userState.value.factionId
        val initialReduction = if (initialFactionId == "it_monopolists") 0.75 else 1.0
        val initialCooldownMs = (job.cooldownSeconds * initialReduction * 1000L).toLong()
        jobCooldowns[jobKey] = startedAt + initialCooldownMs
        _activeJobKey.value = null

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()

            // Reconcile cooldown only if DB faction differs from cached state
            if (state.factionId != initialFactionId) {
                val actualReduction = if (state.factionId == "it_monopolists") 0.75 else 1.0
                val actualCooldownMs = (job.cooldownSeconds * actualReduction * 1000L).toLong()
                jobCooldowns[jobKey] = startedAt + actualCooldownMs
            }

            // Faction boosts
            var factionMultiplier = 1.0
            var xpMultiplier = 1
            if (state.factionId == "street_racers" && (jobKey == "taxi" || jobKey == "detailer" || jobKey == "security_vip" || jobKey == "evacuator" || jobKey == "racing_engineer")) {
                factionMultiplier += 0.15
            } else if (state.factionId == "elite_club" && (jobKey == "investor" || jobKey == "realtor" || jobKey == "jeweler" || jobKey == "art_curator" || jobKey == "yacht_captain")) {
                factionMultiplier += 0.15
            } else if (state.factionId == "it_monopolists" && (jobKey == "it_architect" || jobKey == "airline_pilot" || jobKey == "racing_engineer" || jobKey == "space_director")) {
                factionMultiplier += 0.15
            } else if (state.factionId == "yakuza_syndicate") {
                factionMultiplier += 0.20
                xpMultiplier = 2
            } else if (state.factionId == "crypto_cartel" && (jobKey == "it_architect" || jobKey == "investor" || jobKey == "space_director")) {
                factionMultiplier += 0.10
            } else if (state.factionId == "shadow_bankers") {
                factionMultiplier += 0.15
            }

            val phoneBonus = computePhoneIncomeMultiplierSuspend(state)
            val permanentBonus = (state.permanentMultiplier - 1.0f).coerceIn(0.0f, 5.0f).toDouble()
            val totalIncomeMultiplier = (factionMultiplier + phoneBonus + permanentBonus).coerceAtLeast(0.0)
            val payEarned = (job.basePay * successFactor * totalIncomeMultiplier).toLong()
            var nextState = state.copy(balance = state.balance + payEarned)
            nextState = addXp(job.xpReward * xpMultiplier, nextState)

            repository.updateUserState(nextState)
            if (payEarned > 0L) {
                recordActivityProgress(earnedAmount = payEarned)
            }
        }
    }

    // --- Shop Actions ---
    fun getOwnedPropertyKeys(state: UserState): Set<String> = buildSet {
        state.ownedHouseKey?.takeIf { it.isNotBlank() }?.let { add(it) }
        state.ownedYachtKey?.takeIf { it.isNotBlank() }?.let { add(it) }
        state.ownedLuxuryProperties.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { add(it) }
    }

    fun buyProperty(property: com.example.utils.PropertyModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.level < property.minLevel) {
                onError("Недостаточный уровень! Требуется ${property.minLevel} уровень.")
                return@launch
            }
            if (state.balance < property.basePrice) {
                onError("Недостаточно средств!")
                return@launch
            }

            val allOwned = getOwnedPropertyKeys(state)
            if (allOwned.contains(property.key)) {
                val alreadyMsg = when (property.type) {
                    com.example.utils.PropertyType.HOUSE -> "Вы уже владеете этим жильём!"
                    com.example.utils.PropertyType.YACHT -> "Вы уже владеете этой яхтой!"
                    com.example.utils.PropertyType.BUSINESS -> "Вы уже владеете этим объектом!"
                }
                onError(alreadyMsg)
                return@launch
            }

            val luxuryList = state.ownedLuxuryProperties.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            val nextState = when (property.type) {
                com.example.utils.PropertyType.HOUSE -> {
                    state.ownedHouseKey?.takeIf { it.isNotBlank() }?.let { luxuryList.add(it) }
                    luxuryList.add(property.key)
                    state.copy(
                        balance = state.balance - property.basePrice,
                        ownedHouseKey = property.key,
                        ownedLuxuryProperties = luxuryList.joinToString(",")
                    )
                }
                com.example.utils.PropertyType.YACHT -> {
                    state.ownedYachtKey?.takeIf { it.isNotBlank() }?.let { luxuryList.add(it) }
                    luxuryList.add(property.key)
                    state.copy(
                        balance = state.balance - property.basePrice,
                        ownedYachtKey = property.key,
                        ownedLuxuryProperties = luxuryList.joinToString(",")
                    )
                }
                com.example.utils.PropertyType.BUSINESS -> {
                    luxuryList.add(property.key)
                    state.copy(
                        balance = state.balance - property.basePrice,
                        ownedLuxuryProperties = luxuryList.joinToString(",")
                    )
                }
            }

            repository.updateUserState(nextState)
            onSuccess()
        }
    }

    fun sellProperty(property: com.example.utils.PropertyModel, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (!getOwnedPropertyKeys(state).contains(property.key)) return@launch

            val sellRefund = (property.basePrice * 0.70).toLong()
            val remainingList = state.ownedLuxuryProperties.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != property.key }
                .distinct()

            val nextHouseKey = if (state.ownedHouseKey == property.key) {
                remainingList.lastOrNull { key ->
                    GameData.properties.find { it.key == key }?.type == com.example.utils.PropertyType.HOUSE
                }
            } else {
                state.ownedHouseKey
            }

            val nextYachtKey = if (state.ownedYachtKey == property.key) {
                remainingList.lastOrNull { key ->
                    GameData.properties.find { it.key == key }?.type == com.example.utils.PropertyType.YACHT
                }
            } else {
                state.ownedYachtKey
            }

            val nextState = state.copy(
                balance = state.balance + sellRefund,
                ownedHouseKey = nextHouseKey,
                ownedYachtKey = nextYachtKey,
                ownedLuxuryProperties = remainingList.joinToString(",")
            )
            repository.updateUserState(nextState)
            onSuccess()
        }
    }

    fun sellBusiness(business: OwnedBusiness, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val model = GameData.businesses.find { it.key == business.businessKey }
            val basePrice = model?.basePrice ?: business.purchasePrice
            val sellPrice = (basePrice * 0.70).toLong()
            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(balance = state.balance + sellPrice)
            repository.updateUserState(nextState)
            repository.deleteOwnedBusiness(business)
            onSuccess()
        }
    }

    fun buyBusiness(business: com.example.utils.BusinessModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.level < business.minLevel) {
                onError("Недостаточный уровень! Требуется ${business.minLevel} уровень.")
                return@launch
            }
            if (state.balance < business.basePrice) {
                onError("Недостаточно денег! Нужно еще ${String.format("%,d", business.basePrice - state.balance)} $.")
                return@launch
            }

            // Check if user already owns this business key
            val owned = repository.getOwnedBusinesses()
            if (owned.any { it.businessKey == business.key }) {
                onError("Вы уже владеете этим бизнесом!")
                return@launch
            }

            // Deduct money and add business
            val nextState = state.copy(balance = state.balance - business.basePrice)
            repository.updateUserState(nextState)

            val ownedBusiness = OwnedBusiness(
                businessKey = business.key,
                name = business.name,
                category = business.category,
                purchasePrice = business.basePrice,
                incomePerMinute = business.incomePerMinute,
                purchasedAt = System.currentTimeMillis(),
                lastCollectedAt = System.currentTimeMillis()
            )
            repository.addOwnedBusiness(ownedBusiness)

            onSuccess()
        }
    }

    fun calculatePendingBusinessProfit(
        businesses: List<OwnedBusiness>,
        state: UserState,
        nowMs: Long = System.currentTimeMillis()
    ): BusinessProfitSummary {
        return calculatePendingBusinessProfit(
            businesses = businesses,
            state = state,
            phoneMultiplier = getActivePhoneIncomeMultiplier(),
            nowMs = nowMs
        )
    }

    fun collectBusinessesProfit(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val businesses = repository.getOwnedBusinesses()
            if (businesses.isEmpty()) {
                onError("У вас нет купленных бизнесов!")
                return@launch
            }

            val now = System.currentTimeMillis()
            val state = repository.getOrInitializeUserState()
            val phoneMultiplier = computePhoneIncomeMultiplierSuspend(state)
            val summary = calculatePendingBusinessProfit(
                businesses = businesses,
                state = state,
                phoneMultiplier = phoneMultiplier,
                nowMs = now
            )

            if (summary.finalProfit <= 0L) {
                onError("Еще не накопилось прибыли для сбора!")
                return@launch
            }

            val nextState = state.copy(balance = state.balance + summary.finalProfit)
            repository.updateUserState(nextState)
            repository.collectAllProfit(now)
            recordActivityProgress(earnedAmount = summary.finalProfit)

            onSuccess(summary.finalProfit)
        }
    }

    fun buyCar(car: CarModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.prestigeLevel < car.minPrestige) {
                onError("Недостаточный престиж! Требуется перерождение ${car.minPrestige} уровня.")
                return@launch
            }
            if (state.level < car.minLevel) {
                onError("Недостаточный уровень! Требуется ${car.minLevel} уровень.")
                return@launch
            }
            if (car.rarity == Rarity.LEGENDARY && !state.hasLuxuryLicense) {
                onError("Для покупки легендарной машины требуется Элитная Лицензия!")
                return@launch
            }
            if (car.rarity == Rarity.EPIC && !state.hasDriverLicense) {
                onError("Требуется Лицензия Водителя!")
                return@launch
            }
            if (state.balance < car.basePrice) {
                onError("Недостаточно средств!")
                return@launch
            }

            // Deduct money and add car
            val nextState = state.copy(balance = state.balance - car.basePrice)
            repository.updateUserState(nextState)

            repository.addCar(
                InventoryCar(
                    carKey = car.key,
                    customPlate = generateRandomPlate(),
                    purchasePrice = car.basePrice
                )
            )
            onSuccess()
        }
    }

    fun toggleCarFavorite(car: InventoryCar, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val freshCar = repository.getCarById(car.id) ?: return@launch
            val newFavorite = !freshCar.isFavorite
            val updatedCar = freshCar.copy(isFavorite = newFavorite)
            repository.insertCar(updatedCar)
            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = if (newFavorite) null else updatedCar
            }
            onResult?.invoke(newFavorite)
        }
    }

    fun sellCar(car: InventoryCar, onError: ((String) -> Unit)? = null) {
        val model = GameData.cars.find { it.key == car.carKey } ?: return
        viewModelScope.launch {
            val freshCar = repository.getCarById(car.id)
            if (freshCar == null) {
                onError?.invoke("Автомобиль не найден в гараже!")
                return@launch
            }
            if (freshCar.isFavorite) {
                onError?.invoke("Машина в избранном! Сначала снимите защиту.")
                return@launch
            }
            val state = repository.getOrInitializeUserState()

            // Price formulation
            var sellPrice = (model.basePrice * 0.70).toLong()
            sellPrice += (freshCar.engineTuningLevel * 0.10 * model.basePrice).toLong() // some return on tuning
            if (freshCar.nitroInstalled) sellPrice += 2000L

            if (state.factionId == "custom_mechanics") {
                sellPrice = (sellPrice * 1.15).toLong() // 15% bonus for Custom Mechanics
            }

            val nextState = state.copy(balance = state.balance + sellPrice)
            repository.updateUserState(nextState)
            repository.deleteCar(freshCar)

            // Deselect from Upgrader if sold
            if (selectedSourceCar.value?.id == freshCar.id) {
                selectedSourceCar.value = null
            }
        }
    }

    fun tuneEngine(car: InventoryCar, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val model = GameData.cars.find { it.key == car.carKey } ?: return
        if (car.engineTuningLevel >= 5) {
            onError("Максимальный уровень тюнинга двигателя (5/5)!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var baseCost = (model.basePrice * 0.12).toLong() // 12% of car value

            if (state.factionId == "street_racers" || state.factionId == "apex_motorsport") {
                baseCost = (baseCost * 0.85).toLong()
            }

            // Reputation factor
            val repPercent = (state.reputation.toFloat() / 100f).coerceIn(-1.0f, 1.0f)
            val repFactor = if (repPercent >= 0) 1.0f - (repPercent * 0.15f) else 1.0f + (-repPercent * 0.25f)
            val cost = (baseCost * repFactor).toLong()

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $ (Репутация: ${state.reputation}).")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(engineTuningLevel = car.engineTuningLevel + 1)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun tuneSuspension(car: InventoryCar, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val model = GameData.cars.find { it.key == car.carKey } ?: return
        if (car.suspensionTuningLevel >= 3) {
            onError("Максимальный уровень тюнинга подвески (3/3)!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var baseCost = (model.basePrice * 0.08).toLong() // 8% of car value

            if (state.factionId == "street_racers" || state.factionId == "apex_motorsport") {
                baseCost = (baseCost * 0.85).toLong()
            }

            val repPercent = (state.reputation.toFloat() / 100f).coerceIn(-1.0f, 1.0f)
            val repFactor = if (repPercent >= 0) 1.0f - (repPercent * 0.15f) else 1.0f + (-repPercent * 0.25f)
            val cost = (baseCost * repFactor).toLong()

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $.")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(suspensionTuningLevel = car.suspensionTuningLevel + 1)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun tuneBrakes(car: InventoryCar, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val model = GameData.cars.find { it.key == car.carKey } ?: return
        if (car.brakesTuningLevel >= 3) {
            onError("Максимальный уровень тюнинга тормозов (3/3)!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var baseCost = (model.basePrice * 0.07).toLong() // 7% of car value

            if (state.factionId == "street_racers" || state.factionId == "apex_motorsport") {
                baseCost = (baseCost * 0.85).toLong()
            }

            val repPercent = (state.reputation.toFloat() / 100f).coerceIn(-1.0f, 1.0f)
            val repFactor = if (repPercent >= 0) 1.0f - (repPercent * 0.15f) else 1.0f + (-repPercent * 0.25f)
            val cost = (baseCost * repFactor).toLong()

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $.")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(brakesTuningLevel = car.brakesTuningLevel + 1)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun installBodyKit(car: InventoryCar, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val model = GameData.cars.find { it.key == car.carKey } ?: return
        if (car.hasBodyKit) {
            onError("Обвес уже установлен!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var baseCost = (model.basePrice * 0.20).toLong() // 20% of car value

            if (state.factionId == "custom_mechanics") {
                baseCost = (baseCost * 0.70).toLong() // 30% discount for Custom Mechanics
            }

            val repPercent = (state.reputation.toFloat() / 100f).coerceIn(-1.0f, 1.0f)
            val repFactor = if (repPercent >= 0) 1.0f - (repPercent * 0.15f) else 1.0f + (-repPercent * 0.25f)
            val cost = (baseCost * repFactor).toLong()

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $.")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(hasBodyKit = true)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun installNeon(car: InventoryCar, colorHex: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var baseCost = 15000L

            if (state.factionId == "custom_mechanics") {
                baseCost = 10000L
            }

            val repPercent = (state.reputation.toFloat() / 100f).coerceIn(-1.0f, 1.0f)
            val repFactor = if (repPercent >= 0) 1.0f - (repPercent * 0.15f) else 1.0f + (-repPercent * 0.25f)
            val cost = (baseCost * repFactor).toLong()

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $.")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(neonColorHex = colorHex)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun installNitro(car: InventoryCar, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (car.nitroInstalled) {
            onError("Nitro уже установлено!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            var cost = 5000L

            if (state.factionId == "custom_mechanics") {
                cost = 0L // Free Nitro for Custom Mechanics!
            }

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется $cost монет.")
                return@launch
            }

            // Update car and state
            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(nitroInstalled = true)
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun buyCustomPlate(car: InventoryCar, plateText: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (plateText.trim().isEmpty() || plateText.length > 10) {
            onError("Неверный формат номера (макс 10 символов)!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val cost = 500000L

            if (state.balance < cost) {
                onError("Недостаточно средств! Стоимость номера: $cost монет.")
                return@launch
            }

            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)

            val updatedCar = car.copy(customPlate = plateText.uppercase())
            repository.addCar(updatedCar)

            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    // --- License Purchase ---
    fun buyLicense(type: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val cost = when (type) {
                "driver" -> 3000L
                "luxury" -> 35000L
                "casino" -> 75000L
                else -> 0L
            }

            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется $cost монет.")
                return@launch
            }

            var nextState = state.copy(balance = state.balance - cost)
            nextState = when (type) {
                "driver" -> nextState.copy(hasDriverLicense = true)
                "luxury" -> nextState.copy(hasLuxuryLicense = true)
                "casino" -> nextState.copy(hasCasinoLicense = true)
                else -> nextState
            }

            repository.updateUserState(nextState)
            onSuccess()
        }
    }

    // --- Faction Actions ---
    fun joinFaction(faction: FactionModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.level < faction.minLevel) {
                onError("Недостаточный уровень! Требуется уровень ${faction.minLevel}.")
                return@launch
            }
            if (state.balance < faction.joinPrice) {
                onError("Недостаточно средств! Вступление стоит ${faction.joinPrice} монет.")
                return@launch
            }

            val nextState = state.copy(
                balance = state.balance - faction.joinPrice,
                factionId = faction.key
            )
            repository.updateUserState(nextState)
            onSuccess()
        }
    }

    fun leaveFaction() {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.factionId != null) {
                val nextState = state.copy(factionId = null)
                repository.updateUserState(nextState)
            }
        }
    }

    // --- Promo Codes System (hashed lookups + optional BuildConfig secret hashes + rate limit) ---
    private val sharedPrefs by lazy {
        getApplication<Application>().getSharedPreferences("OligarchPromoPrefs", Context.MODE_PRIVATE)
    }

    private val promoPepper = "FT_PROMO_V2_"
    private val promoMaxFailedAttempts = 5
    private val promoLockoutDurationMs = 60_000L
    private val promoMaxCurrency = 1_000_000_000_000_000L
    private val allowedPromoCharsRegex = Regex("^[A-Z0-9_-]{3,40}$")
    private val sha256HexRegex = Regex("^[0-9a-fA-F]{64}$")

    private fun hashPromoCode(normalizedCode: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$promoPepper$normalizedCode".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEqualsHex(a: String, b: String): Boolean {
        val aBytes = a.lowercase().toByteArray(Charsets.UTF_8)
        val bBytes = b.lowercase().toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    private fun isConfiguredSha256Hash(candidate: String): Boolean {
        return sha256HexRegex.matches(candidate.trim())
    }

    private fun safeAddCurrency(base: Long, delta: Long): Long {
        if (delta <= 0L) return base.coerceIn(0L, promoMaxCurrency)
        return if (base > promoMaxCurrency - delta) promoMaxCurrency else (base + delta).coerceAtLeast(0L)
    }

    private fun getPromoKeyByHash(codeHash: String): String = "promo_h_$codeHash"

    fun isPromoCodeUsed(code: String): Boolean {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty()) return false
        val codeHash = hashPromoCode(normalized)
        return sharedPrefs.getBoolean(getPromoKeyByHash(codeHash), false) ||
            sharedPrefs.getBoolean("promo_$normalized", false)
    }

    private fun setPromoCodeUsedByHash(codeHash: String) {
        sharedPrefs.edit()
            .putBoolean(getPromoKeyByHash(codeHash), true)
            .remove("promo_failed_attempts")
            .remove("promo_lockout_until_ms")
            .apply()
    }

    private fun resolvePublicPromoReward(codeHash: String): PromoReward? {
        return when (codeHash) {
            "3985729cb9b52b4d4ab0d1ba72fbe9e025de39c553d1b640089ef2c37cb9fc52",
            "9931d4bde8175fbbf890a52e604ffd7679598fbc2ec8211a6d150757b24d6bbd",
            "7a390efd19bae5f54020d19405c124aeeedf00fb021d4625076b51556da3077b" -> PromoReward(
                cash = 100_000L,
                cryptoMicro = 500L * MICRO_UNITS_PER_RPC,
                energy = 50,
                xp = 500,
                customNote = "Праздничный бонус обновления v2.2"
            )
            "58cc45486e1dcd24d5fc6b2a491b40f12e93c07b1b1117e94a5612a71f6ab2d1" -> PromoReward(
                cash = 75_000L,
                cryptoMicro = 350L * MICRO_UNITS_PER_RPC,
                energy = 40,
                xp = 350
            )
            "a0744408877e6449fbeed52834f95684c255f2a151ce7d38999ca8059bc79640" -> PromoReward(
                cash = 150_000L,
                cryptoMicro = 600L * MICRO_UNITS_PER_RPC,
                energy = 50,
                xp = 500
            )
            "87fcc27acff5ad2102bcded78ccef64b8a8e1911e983583424f77f6b180a73eb" -> PromoReward(
                cryptoMicro = 2_500L * MICRO_UNITS_PER_RPC,
                xp = 300
            )
            "f263baa39e77068b3adc8f47ec26f953af4fc9cde92cdaf289075ac4675f994f" -> PromoReward(
                cash = 50_000L,
                cryptoMicro = 1_500L * MICRO_UNITS_PER_RPC,
                energy = 60
            )
            "a3447ebfa5f7b698bfe773934210ed5fbd55cde7ef4bfd445bd025cb5447de97" -> PromoReward(
                cash = 120_000L,
                carKey = "porsche_gt3_rs",
                carName = "Porsche 911 GT3 RS Weissach",
                xp = 450
            )
            "5d327484e8b01dca531faf20bdd15e90fb48a8d9d4a4f36cab322d5d520ae944" -> PromoReward(
                cash = 90_000L,
                carKey = "bavaria_m5",
                carName = "BMW M5 F90 LCI",
                energy = 40,
                xp = 300
            )
            "b142657bac63622ebba64d53e7a3fc3d10e5390837e87350704c4eb14c3d2fbd" -> PromoReward(
                cash = 180_000L,
                energy = 45,
                xp = 350
            )
            "f7fe9f74a32ef17af53e146da57ef7b98d28f4931d087fc071ccf5f11ebe73ea" -> PromoReward(
                energy = 120,
                xp = 250
            )
            "46d3679395186fb94e25758113d0db3bbd2900896c22bb18e022334dd279b908" -> PromoReward(
                cash = 220_000L,
                xp = 400
            )
            "ae00208b8175456fb7f62d72f1f8c45d46b86c27aecef0ece850275207cc076f" -> PromoReward(
                cryptoMicro = 3_000L * MICRO_UNITS_PER_RPC,
                xp = 350
            )
            "86c540e7ff84a335790b8df7b627e81247c905b6b2e1537aa503f8f9530022c9" -> PromoReward(
                cash = 300_000L,
                cryptoMicro = 1_000L * MICRO_UNITS_PER_RPC,
                energy = 50,
                xp = 600
            )
            "b1b8a172b11434bd18169b73de533ad28b0dfde892b310aaf4c5cfefd122dbd0" -> PromoReward(
                cash = 85_000L,
                carKey = "winter_gt3_ice",
                carName = "Porsche 911 GT3 RS 'Arctic Frost'",
                xp = 500
            )
            "c49d1ab4dddd0acb9342d8ef5fc976c5ec8bb95d7a6553db65a5fbe9a484860f" -> PromoReward(
                cash = 500_000L,
                cryptoMicro = 1_800L * MICRO_UNITS_PER_RPC,
                energy = 80,
                xp = 800
            )
            "e5d31d85c83288540dab4e912658ff867be5342f48e481f6db1a824e4ce7ddb2" -> PromoReward(cash = 3000L, energy = 20, xp = 100)
            "6de7f85832b5df1c398abc61ff4683a83c9e455048af313ba51cdc99d623d821" -> PromoReward(cash = 1500L, xp = 50)
            "cc2d981407040d1c25b8b041e7d49a062639b74fd9ace84929465b8578bd0f20" -> PromoReward(carKey = "subaru_wrx", carName = "Subaru WRX STI", cash = 1500L)
            "df415d6b58ae0f1285f6cd77d21c955e5749d29807d81ae2e2b0982829890ce7" -> PromoReward(cash = 7500L, xp = 100)
            "ba61cd9e6dd0f05fca152902e90bb174d017e2c15b3319e7fc7b2c8a425afe79" -> PromoReward(energy = 80)
            "195d65f2f27751c66d894586d19759fe66d7defa01c0ed45a69493aaa7654428" -> PromoReward(cash = 2500L, xp = 250)
            "06c9fe2868909dd54c98040c6e03ec3f2c0f83ccf30d3a3e7d546e35d708c069" -> PromoReward(cash = 10000L)
            "f7d2d88524b5a6d98e88e93ee90aacfb16b76267608b485b0b60770842aeebf0" -> PromoReward(cash = 6000L, energy = 30, xp = 150)
            "e02e67c70f24d2b6e7f927700ebc8087afeb87143137201f751bc5b20e4bca33" -> PromoReward(cash = 20000L, energy = 60, xp = 300)
            "f29f6bcc958edeae7ff1de93ba48b6570b8865b9beb6ef4eac05d3e43c55e287" -> PromoReward(cash = 3500L, xp = 100)
            "9c1783c360385d0571412baed73b3d39e789b706dd4d359278a19429234f2ea8" -> PromoReward(carKey = "lamborghini_urus", carName = "Lamborghini Urus", cash = 8000L)
            "2ec1757e28cc631d577c05fbffd3b4862bf74566802b4a388d1bd482482b9a4a" -> PromoReward(cash = 4000L, levelBoost = 1)
            "dfc23af802f9ff7152a1a8152324dc0a52243446176717b1b2bfae1213ddd8e4" -> PromoReward(energy = 50)
            "2aa661020b13abd75b11b57c62b0c5059bd15b6817399bfdf5522f5db51d2dfb" -> PromoReward(cash = 2000L, xp = 80)
            "d6c5bd483f432f597eb16dc7d5d67f0bb6c5ba6563c2c680400436465e182a65" -> PromoReward(cash = 5000L)
            "edfc3036b101291a28e49c82ac43117545f81057aca3078b91305d54684d4160" -> PromoReward(cash = 12000L, energy = 30)
            "7e703de5a2a55de4544dd4f97ebb89c92ddaf2cc105e4cc11d4b8c5fff02f92f" -> PromoReward(carKey = "bmw_m3", carName = "BMW M3 GTR", cash = 2500L)
            "3c3be2a2e09b73f6a2dffdf420e32fc6a92b076f848ff7b7b658e08171edd2b6" -> PromoReward(xp = 400)
            "40ef0ea8ea23b1f3bd83fb2c604cece6919d4bc13840e099f7760321514d25c5" -> PromoReward(cash = 15000L, energy = 40, xp = 250)
            "64d9f369d1f26141bdce70234a03a5cee678e2d54f05d4148427f29736da5dbb" -> PromoReward(cash = 5000L, energy = 100)
            "0edba3e062b615e953186a6ec9b6ccd7c38c855df52a578b5de8cb2d1ec3ab34" -> PromoReward(cash = 2500L)
            "1a0c42d20d15a0f2650d67327996a7d2ca436f3ecbe3f27536afc66b3fb1c7e4" -> PromoReward(energy = 40)
            "06c64ca3c9e561d1edea42a83cf161a40e9588fff63b9877c5531ecdd82349ee" -> PromoReward(xp = 250)
            "56a1d7f1003b7bf9d8a3fd995a1babd3e44abd6c4cf1b6e7ae0131997128947b" -> PromoReward(cash = 3000L, energy = 15)
            "eb2dc961d316c8fccd0f0daf7b03823df7cfbc4c2f89168ec34f2b0457c1970e" -> PromoReward(carKey = "zhiguli", carName = "Veloce Lada (Жигули)", cash = 1500L)
            "c01d2e0e81a2f3d2275de365fc779bc3ff7162018974a2bb3ea35f017538d468" -> PromoReward(cash = 4000L)
            "66e679d0e9c9f6bb1a5a0d240dc1e827348bc14cdc37c60efaedbf5b5caba8be" -> PromoReward(cash = 6000L)
            "fe66124424304164d7e7968745afcca3faa8192a298aea1d5c1064ad2a948067" -> PromoReward(cash = 5000L, xp = 100)
            "3adece84367e1aa10fc2d6a3ba017ac94ca7fdb03e60e78af45aacb4ea8ecd50" -> PromoReward(energy = 50)
            "f7a1d67cc921a3dec2adf354ce015efb431186c95eb2264534807b65fb2fcbb9" -> PromoReward(cash = 8000L, energy = 25, xp = 100)
            "ebdf2d55722f305a23b149ff24a29956c8a4ff7c39f606ce71f1f7adea7ba02b" -> PromoReward(
                cash = 25000L,
                carKey = "ford_mustang",
                carName = "Ford Mustang GT V8",
                xp = 400,
                energy = 50
            )
            else -> null
        }
    }

    private fun recordFailedPromoAttempt(nowMs: Long): String {
        val prevAttempts = sharedPrefs.getInt("promo_failed_attempts", 0)
        val nextAttempts = prevAttempts + 1
        return if (nextAttempts >= promoMaxFailedAttempts) {
            sharedPrefs.edit()
                .putInt("promo_failed_attempts", 0)
                .putLong("promo_lockout_until_ms", nowMs + promoLockoutDurationMs)
                .apply()
            "Слишком много неверных попыток. Повторите через ${promoLockoutDurationMs / 1000L} сек."
        } else {
            sharedPrefs.edit().putInt("promo_failed_attempts", nextAttempts).apply()
            "Промокод не найден или недействителен"
        }
    }

    fun activatePromoCode(
        codeText: String,
        onSuccess: (PromoReward) -> Unit,
        onError: (String) -> Unit
    ) {
        val nowMs = System.currentTimeMillis()
        val lockoutUntil = sharedPrefs.getLong("promo_lockout_until_ms", 0L)
        if (lockoutUntil > nowMs) {
            val secondsLeft = ((lockoutUntil - nowMs + 999L) / 1000L).coerceAtLeast(1L)
            onError("Слишком много попыток. Повторите через $secondsLeft сек.")
            return
        }

        val code = codeText.trim().uppercase()
        if (code.isEmpty()) {
            onError("Промокод не может быть пустым!")
            return
        }
        if (!allowedPromoCharsRegex.matches(code)) {
            onError(recordFailedPromoAttempt(nowMs))
            return
        }

        val codeHash = hashPromoCode(code)
        if (isPromoCodeUsed(code)) {
            onError("Этот промокод уже был активирован вами ранее!")
            return
        }

        val configuredDevHash = BuildConfig.DEV_PROMO_HASH.trim()
        val configuredAdminHash = BuildConfig.ADMIN_PROMO_HASH.trim()
        val isDevCode = isConfiguredSha256Hash(configuredDevHash) && constantTimeEqualsHex(codeHash, configuredDevHash)
        val isAdminCode = isConfiguredSha256Hash(configuredAdminHash) && constantTimeEqualsHex(codeHash, configuredAdminHash)

        val reward = when {
            isDevCode -> PromoReward(
                cash = 5_000_000_000L,
                cryptoMicro = 5_000_000L * MICRO_UNITS_PER_RPC,
                energy = 2500,
                levelBoost = 30,
                xp = 100_000,
                prestigeSet = 5,
                unlockAllLicenses = true,
                customNote = "Режим разработчика активирован: 5 млрд $, 5 млн RPC, Престиж 5 и все лицензии"
            )
            isAdminCode -> PromoReward(
                cash = 250_000_000L,
                cryptoMicro = 250_000L * MICRO_UNITS_PER_RPC,
                energy = 1000,
                xp = 25_000,
                grantsAdminPack = true,
                customNote = "Скрытый пакет стиля ADMIN активирован: открыты эксклюзивные рамки, ник, фон, статус, аура и адаптивный значок ADMIN"
            )
            else -> resolvePublicPromoReward(codeHash)
        }

        if (reward == null) {
            onError(recordFailedPromoAttempt(nowMs))
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val isPrivilegedCode = isDevCode || isAdminCode

            // Boost cash and crypto safely without signed overflow wrap-around
            var nextState = state.copy(
                balance = safeAddCurrency(state.balance, reward.cash),
                cryptoBalance = safeAddCurrency(state.cryptoBalance, reward.cryptoMicro)
            )

            // Boost level
            if (reward.levelBoost > 0) {
                val cappedLevel = if (isDevCode) {
                    (nextState.level + reward.levelBoost).coerceAtMost(10_000)
                } else {
                    (nextState.level + reward.levelBoost).coerceAtMost(20)
                }
                nextState = nextState.copy(level = cappedLevel)
            }

            // Prestige & licenses for Dev protocol
            if (reward.prestigeSet != null && nextState.prestigeLevel < reward.prestigeSet) {
                nextState = nextState.copy(
                    prestigeLevel = reward.prestigeSet,
                    permanentMultiplier = maxOf(nextState.permanentMultiplier, 1.0f + reward.prestigeSet * 0.25f)
                )
            }
            if (reward.unlockAllLicenses) {
                nextState = nextState.copy(
                    hasDriverLicense = true,
                    hasLuxuryLicense = true,
                    hasCasinoLicense = true
                )
            }

            // Secret Admin pack
            if (reward.grantsAdminPack) {
                nextState = nextState.copy(
                    isAdminUnlocked = true,
                    showAdminBadge = true,
                    activeFrame = "ADMIN_ARCHITECT",
                    activeNickEffect = "ADMIN_SPECTRUM",
                    activeBannerTheme = "ADMIN_NEXUS",
                    activeStatusBadge = "ADMIN_ROOT",
                    activeAvatarAura = "ADMIN_ORBIT"
                )
            }

            // Boost energy
            val maxEnergy = 100 + nextState.level * 5
            val newEnergy = if (isPrivilegedCode) {
                maxOf(nextState.energy, reward.energy)
            } else {
                (nextState.energy + reward.energy).coerceAtMost(maxEnergy)
            }
            nextState = nextState.copy(energy = newEnergy)

            // Boost XP (handles leveling up)
            if (reward.xp > 0) {
                nextState = addXp(reward.xp, nextState)
            }

            // Save state
            repository.updateUserState(nextState)

            // Add car if rewarded
            if (reward.carKey != null) {
                repository.addCar(
                    InventoryCar(
                        carKey = reward.carKey,
                        customPlate = generateRandomPlate(),
                        purchasePrice = GameData.cars.find { it.key == reward.carKey }?.basePrice ?: 15000L
                    )
                )
            }

            // Mark only the salted hash as used so preferences never expose plaintext codes
            setPromoCodeUsedByHash(codeHash)
            SoundEffects.playWin()
            onSuccess(reward)
        }
    }

    // --- Casino Modes ---

    // 1. Upgrader
    fun calculateUpgraderChance(source: InventoryCar?, target: CarModel?): Double {
        if (source == null || target == null) return 0.0
        val srcModel = GameData.cars.find { it.key == source.carKey } ?: return 0.0
        var srcVal = srcModel.basePrice
        srcVal += (source.engineTuningLevel * 0.20 * srcModel.basePrice).toLong()
        if (source.nitroInstalled) srcVal += 5000L

        val targetVal = target.basePrice
        if (srcVal >= targetVal) return 95.0 // Cap at 95%

        var chance = (srcVal.toDouble() / targetVal.toDouble()) * 100.0
        
        // Faction upgrader bonus: +5% luck
        if (userState.value.factionId == "elite_club") {
            chance *= 1.05
        }

        return chance.coerceIn(2.0, 95.0)
    }

    fun performUpgrader(onResult: (Boolean, CarModel) -> Unit) {
        val src = selectedSourceCar.value ?: return
        val target = selectedTargetCar.value ?: return
        val chance = calculateUpgraderChance(src, target)

        viewModelScope.launch {
            val freshSrc = repository.getCarById(src.id) ?: return@launch
            if (freshSrc.isFavorite) {
                if (selectedSourceCar.value?.id == src.id) {
                    selectedSourceCar.value = null
                }
                return@launch
            }
            // Delete source car immediately to prevent double spending
            repository.deleteCar(freshSrc)

            val roll = Random.nextDouble(0.0, 100.0)
            val isSuccess = roll <= chance

            if (isSuccess) {
                // Success: Give target car (transfer plate if possible)
                repository.addCar(
                    InventoryCar(
                        carKey = target.key,
                        customPlate = src.customPlate ?: generateRandomPlate(),
                        purchasePrice = target.basePrice
                    )
                )
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        sourceCarName = GameData.cars.find { it.key == src.carKey }?.name ?: src.carKey,
                        targetCarName = target.name,
                        chancePercent = chance,
                        status = "SUCCESS",
                        profitValue = target.basePrice - src.purchasePrice
                    )
                )
            } else {
                // Fail
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        sourceCarName = GameData.cars.find { it.key == src.carKey }?.name ?: src.carKey,
                        targetCarName = target.name,
                        chancePercent = chance,
                        status = "FAIL",
                        profitValue = -src.purchasePrice
                    )
                )
            }

            // Reset choices
            selectedSourceCar.value = null
            selectedTargetCar.value = null

            onResult(isSuccess, target)
        }
    }

    // 2. Crash Game
    fun setCrashBet(amount: Long) {
        _crashBetAmount.value = amount
    }

    fun startCrashGame(onError: (String) -> Unit) {
        if (_crashStatus.value == "RUNNING") return
        val bet = _crashBetAmount.value
        if (bet <= 0) {
            onError("Укажите ставку больше нуля!")
            return
        }

        // Set status to RUNNING synchronously to prevent race conditions from double clicks
        _crashStatus.value = "RUNNING"
        _crashMultiplier.value = 1.0f
        _crashWinAmount.value = 0L

        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            if (freshState.hasCasinoLicense.not() && bet > 5000) {
                _crashStatus.value = "IDLE"
                onError("Без Лицензии Казино макс. ставка 5000 монет!")
                return@launch
            }

            val rowsAffected = repository.deductBalanceIfSufficient(bet)
            if (rowsAffected == 0) {
                _crashStatus.value = "IDLE"
                onError("Недостаточно средств!")
                return@launch
            }

            SoundEffects.playBet()

            // Determine crash point
            // Classic formula: 12% chance crash instantly, otherwise multiplier climbs with realistic curve
            val crashPoint = if (Random.nextInt(100) < 12) {
                1.0f // Instant crash
            } else {
                val r = Random.nextFloat()
                val base = 1.01f
                val bonus = (1.0f / (1.0f - r * 0.92f)) - 1.0f
                base + bonus
            }

            crashJob = launch {
                var current = 1.0f
                var tickCounter = 0
                while (current < crashPoint) {
                    delay(80)
                    current += 0.03f + (current * 0.015f) // climbs faster as it grows
                    _crashMultiplier.value = Math.round(current * 100) / 100.0f
                    tickCounter++
                    if (tickCounter % 6 == 0) {
                        SoundEffects.playTick()
                    }
                }

                // Crashed!
                _crashStatus.value = "CRASHED"
                SoundEffects.playUpgradeFail()
                repository.addLog(
                    UpgradeLog(
                        gameMode = "CRASH",
                        chancePercent = 50.0,
                        status = "LOSE",
                        profitValue = -bet
                    )
                )
            }
        }
    }

    fun cashoutCrash() {
        if (_crashStatus.value != "RUNNING") return
        crashJob?.cancel()

        val winMultiplier = _crashMultiplier.value
        val profit = (_crashBetAmount.value * (winMultiplier - 1)).toLong()
        val totalPayout = (_crashBetAmount.value * winMultiplier).toLong()

        _crashWinAmount.value = totalPayout
        _crashStatus.value = "SUCCESS"
        SoundEffects.playWin()

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(balance = state.balance + totalPayout)
            repository.updateUserState(nextState)

            repository.addLog(
                UpgradeLog(
                    gameMode = "CRASH",
                    chancePercent = 50.0,
                    status = "WIN",
                    profitValue = profit
                )
            )
        }
    }

    // 3. Wheel of Fortune
    fun setWheelBet(amount: Long) {
        _wheelBetAmount.value = amount
    }

    fun setWheelColor(color: String) {
        _wheelBetColor.value = color
    }

    fun spinWheel(onError: (String) -> Unit) {
        if (_wheelStatus.value == "SPINNING") return
        val bet = _wheelBetAmount.value
        val color = _wheelBetColor.value

        if (bet <= 0) {
            val msg = "Укажите ставку!"
            _wheelResultMessage.value = msg
            onError(msg)
            return
        }

        // Lock status synchronously
        _wheelStatus.value = "SPINNING"
        _wheelResultMessage.value = "Вращаем колесо..."

        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            if (freshState.hasCasinoLicense.not() && bet > 5000) {
                _wheelStatus.value = "IDLE"
                val msg = "Без Лицензии Казино макс. ставка 5000 монет!"
                _wheelResultMessage.value = msg
                onError(msg)
                return@launch
            }

            val rowsAffected = repository.deductBalanceIfSufficient(bet)
            if (rowsAffected == 0) {
                _wheelStatus.value = "IDLE"
                val msg = "Недостаточно средств!"
                _wheelResultMessage.value = msg
                onError(msg)
                return@launch
            }

            SoundEffects.playBet()

            // Play ticking sound over 3.0 seconds!
            launch {
                var delayMs = 150L
                while (_wheelStatus.value == "SPINNING") {
                    SoundEffects.playTick()
                    delay(delayMs)
                    delayMs = (delayMs * 1.15f).toLong().coerceAtMost(600L)
                }
            }

            // Angles: Red is 0..160, Black is 161..340, Gold (Green) is 341..360
            // Generates visual spin
            val outcomeRoll = Random.nextInt(100)
            val finalColor: String
            val multiplier: Int
            val baseAngle: Float

            if (outcomeRoll < 5) {
                // Gold (5%)
                finalColor = "GOLD"
                multiplier = 15
                baseAngle = 280f
            } else if (outcomeRoll < 52) {
                // Red (47%)
                finalColor = "RED"
                multiplier = 2
                baseAngle = 185f
            } else {
                // Black (48%)
                finalColor = "BLACK"
                multiplier = 2
                baseAngle = 15f
            }

            wheelSpinCount++
            val targetAngle = (360f * 6 * wheelSpinCount) + baseAngle
            _wheelTargetAngle.value = targetAngle
            delay(3000) // Spin duration

            val won = color == finalColor
            if (won) {
                val winnings = bet * multiplier
                val profit = winnings - bet
                val updatedState = repository.getOrInitializeUserState()
                repository.updateUserState(updatedState.copy(balance = updatedState.balance + winnings))

                _wheelStatus.value = "WIN"
                SoundEffects.playWin()
                _wheelResultMessage.value = "Выпал ${if(finalColor == "GOLD") "GOLD (x15)!" else finalColor}! Победа: +$winnings"

                repository.addLog(
                    UpgradeLog(
                        gameMode = "WHEEL",
                        chancePercent = if(finalColor == "GOLD") 5.0 else 48.0,
                        status = "WIN",
                        profitValue = profit
                    )
                )
            } else {
                _wheelStatus.value = "LOSE"
                SoundEffects.playUpgradeFail()
                _wheelResultMessage.value = "Выпал $finalColor. Вы проиграли!"

                repository.addLog(
                    UpgradeLog(
                        gameMode = "WHEEL",
                        chancePercent = if(finalColor == "GOLD") 5.0 else 48.0,
                        status = "LOSE",
                        profitValue = -bet
                    )
                )
            }
        }
    }

    private fun getCasePool(caseName: String): List<CarModel> {
        return when (caseName) {
            "Бюджетный" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.rarity == Rarity.COMMON || (it.rarity == Rarity.RARE && it.basePrice <= 130_000L))
            }
            "Дрифт & JDM" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.carClass == "Спорт" || it.key in setOf("volkswagen_golf_gti", "lexus_lc500", "toyota_camry"))
            }
            "Золотой" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.rarity == Rarity.RARE || it.rarity == Rarity.EPIC)
            }
            "Уличные Легенды" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && it.basePrice in 120_000L..2_000_000L
            }
            "Бизнес-Люкс" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.carClass == "Комфорт" || it.carClass == "Внедорожники" || it.carClass == "Люкс") && it.basePrice in 120_000L..25_000_000L
            }
            "Трек-Дэй & GT" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.carClass == "Спорт" || it.carClass == "Суперкары" || it.carClass == "Гиперкары") && it.basePrice in 500_000L..18_000_000L
            }
            "Гиперкары" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && (it.rarity == Rarity.EPIC || it.rarity == Rarity.LEGENDARY) && it.basePrice <= 35_000_000L
            }
            "VIP Коллекция" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && it.rarity == Rarity.LEGENDARY && it.basePrice in 3_000_000L..55_000_000L
            }
            "Миллиардер" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && it.basePrice in 12_000_000L..220_000_000L
            }
            "Олимп Империи" -> GameData.cars.filter {
                it.carClass != "Эксклюзив" && it.basePrice >= 40_000_000L
            }
            else -> GameData.cars.filter { it.carClass != "Эксклюзив" }
        }
    }

    private fun rollCarForCase(caseName: String): Pair<CarModel, List<CarModel>> {
        val possibleCars = getCasePool(caseName).ifEmpty { GameData.cars }
        val roll = Random.nextDouble() * 100.0
        val targetList = when (caseName) {
            "Бюджетный" -> when {
                roll < 55.0 -> possibleCars.filter { it.rarity == Rarity.COMMON && it.basePrice <= 25_000L }
                roll < 82.0 -> possibleCars.filter { it.rarity == Rarity.COMMON && it.basePrice in 25_001L..50_000L }
                roll < 93.0 -> possibleCars.filter { it.rarity == Rarity.COMMON && it.basePrice > 50_000L }
                else -> possibleCars.filter { it.rarity == Rarity.RARE }
            }
            "Дрифт & JDM" -> when {
                roll < 44.0 -> possibleCars.filter { it.basePrice <= 140_000L }
                roll < 78.0 -> possibleCars.filter { it.basePrice in 140_001L..400_000L }
                roll < 94.0 -> possibleCars.filter { it.basePrice in 400_001L..750_000L }
                else -> possibleCars.filter { it.basePrice > 750_000L }
            }
            "Золотой" -> when {
                roll < 42.0 -> possibleCars.filter { it.rarity == Rarity.RARE && it.basePrice <= 200_000L }
                roll < 74.0 -> possibleCars.filter { it.rarity == Rarity.RARE && it.basePrice > 200_000L }
                roll < 92.0 -> possibleCars.filter { it.rarity == Rarity.EPIC && it.basePrice <= 700_000L }
                else -> possibleCars.filter { it.rarity == Rarity.EPIC && it.basePrice > 700_000L }
            }
            "Уличные Легенды" -> when {
                roll < 45.0 -> possibleCars.filter { it.basePrice <= 280_000L }
                roll < 78.0 -> possibleCars.filter { it.basePrice in 280_001L..650_000L }
                roll < 94.0 -> possibleCars.filter { it.basePrice in 650_001L..1_200_000L }
                else -> possibleCars.filter { it.basePrice > 1_200_000L }
            }
            "Бизнес-Люкс" -> when {
                roll < 40.0 -> possibleCars.filter { it.basePrice <= 500_000L }
                roll < 74.0 -> possibleCars.filter { it.basePrice in 500_001L..2_500_000L }
                roll < 93.0 -> possibleCars.filter { it.basePrice in 2_500_001L..12_000_000L }
                else -> possibleCars.filter { it.basePrice > 12_000_000L }
            }
            "Трек-Дэй & GT" -> when {
                roll < 44.0 -> possibleCars.filter { it.basePrice <= 1_400_000L }
                roll < 77.0 -> possibleCars.filter { it.basePrice in 1_400_001L..4_000_000L }
                roll < 93.0 -> possibleCars.filter { it.basePrice in 4_000_001L..10_000_000L }
                else -> possibleCars.filter { it.basePrice > 10_000_000L }
            }
            "Гиперкары" -> when {
                roll < 42.0 -> possibleCars.filter { it.rarity == Rarity.EPIC }
                roll < 78.0 -> possibleCars.filter { it.rarity == Rarity.LEGENDARY && it.basePrice <= 7_000_000L }
                roll < 95.0 -> possibleCars.filter { it.rarity == Rarity.LEGENDARY && it.basePrice in 7_000_001L..16_000_000L }
                else -> possibleCars.filter { it.rarity == Rarity.LEGENDARY && it.basePrice > 16_000_000L }
            }
            "VIP Коллекция" -> when {
                roll < 45.0 -> possibleCars.filter { it.basePrice <= 9_000_000L }
                roll < 78.0 -> possibleCars.filter { it.basePrice in 9_000_001L..18_000_000L }
                roll < 94.0 -> possibleCars.filter { it.basePrice in 18_000_001L..25_000_000L }
                else -> possibleCars.filter { it.basePrice > 25_000_000L }
            }
            "Миллиардер" -> when {
                roll < 44.0 -> possibleCars.filter { it.basePrice <= 35_000_000L }
                roll < 76.0 -> possibleCars.filter { it.basePrice in 35_000_001L..75_000_000L }
                roll < 93.0 -> possibleCars.filter { it.basePrice in 75_000_001L..135_000_000L }
                else -> possibleCars.filter { it.basePrice > 135_000_000L }
            }
            "Олимп Империи" -> when {
                roll < 46.0 -> possibleCars.filter { it.basePrice <= 115_000_000L }
                roll < 78.0 -> possibleCars.filter { it.basePrice in 115_000_001L..260_000_000L }
                roll < 94.0 -> possibleCars.filter { it.basePrice in 260_000_001L..480_000_000L }
                else -> possibleCars.filter { it.basePrice > 480_000_000L }
            }
            else -> possibleCars
        }
        val prize = (if (targetList.isNotEmpty()) targetList else possibleCars).random()
        return prize to possibleCars
    }

    // 4. Case Opening
    fun openCase(caseName: String, cost: Long, onError: (String) -> Unit) {
        if (_caseStatus.value == "SPINNING") return
        viewModelScope.launch {
            val rowsAffected = repository.deductBalanceIfSufficient(cost)
            if (rowsAffected == 0) {
                onError("Недостаточно средств!")
                return@launch
            }

            val (prize, possibleCars) = rollCarForCase(caseName)

            // Build whole list of items for the tape (60 elements)
            val REEL_LENGTH = 60
            val WINNING_INDEX = 45
            val itemsLine = mutableListOf<CarModel>()
            repeat(REEL_LENGTH) {
                itemsLine.add(possibleCars.random())
            }
            itemsLine[WINNING_INDEX] = prize

            // 5. Add car to database immediately to avoid desync
            val carInserted = repository.insertCarIfCapacityAllows(
                InventoryCar(
                    carKey = prize.key,
                    customPlate = generateRandomPlate(),
                    purchasePrice = prize.basePrice
                )
            )
            if (!carInserted) {
                repository.refundBalance(cost)
                val freshState = repository.getOrInitializeUserState()
                val capacity = 3 + freshState.garagesCount
                onError("Недостаточно места в гараже! Ваш лимит: $capacity авто. Купите гаражи в Профиле!")
                return@launch
            }

            recordActivityProgress(isCaseOpened = true)

            repository.addLog(
                UpgradeLog(
                    gameMode = "CASES",
                    targetCarName = prize.name,
                    status = "SUCCESS",
                    profitValue = prize.basePrice - cost
                )
            )

            // 6. Set the StateFlows BEFORE starting the visual SPINNING
            _lastCaseTotalCost.value = cost
            _caseItems.value = itemsLine
            _casePrizeCar.value = prize
            _caseStatus.value = "SPINNING"

            SoundEffects.playBet()

            // 7. Start synchronized sound ticking loop
            val tickJob = launch {
                var delayMs = 120L
                while (_caseStatus.value == "SPINNING") {
                    SoundEffects.playTick()
                    delay(delayMs)
                    delayMs = (delayMs * 1.13f).toLong().coerceAtMost(600L)
                }
            }

            // 8. Wait for the duration of the animation (4.5 seconds)
            delay(4500)

            // 9. Transition status to REVEALED if not skipped already
            if (_caseStatus.value == "SPINNING") {
                _caseStatus.value = "REVEALED"
                SoundEffects.playWin()
            }
            tickJob.cancel()
        }
    }

    fun resetCaseState() {
        _caseStatus.value = "IDLE"
        _casePrizeCar.value = null
        _caseItems.value = emptyList()
        _multiOpenPrizes.value = emptyList()
        _lastCaseTotalCost.value = 0L
    }

    fun resetWheelState() {
        _wheelStatus.value = "IDLE"
        _wheelTargetAngle.value = 0f
        wheelSpinCount = 0
        _wheelResultMessage.value = ""
    }

    fun resetCrashState() {
        _crashStatus.value = "IDLE"
        _crashMultiplier.value = 1.0f
        _crashWinAmount.value = 0L
    }

    // --- Rewarded Video Simulation ---
    fun watchRewardedAd(onEarned: (Long) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            // Earn: random from 1000 to 3000
            val reward = Random.nextLong(1500, 3500)
            val updatedState = state.copy(
                balance = state.balance + reward,
                dailyAdCount = state.dailyAdCount + 1,
                lastAdTimestamp = System.currentTimeMillis()
            )
            repository.updateUserState(updatedState)
            onEarned(reward)
        }
    }

    // --- Dirt to Oligarchy Advanced Core Mechanics ---

    fun getUpdatedEnergyState(state: UserState): UserState {
        val now = System.currentTimeMillis()
        val elapsedSec = (now - state.lastEnergyUpdate) / 1000L
        val maxEnergy = 100 + state.level * 5
        if (state.energy >= maxEnergy) {
            return state.copy(lastEnergyUpdate = now)
        }
        if (elapsedSec < 30) return state
        val energyToAdd = (elapsedSec / 30L).toInt()
        if (energyToAdd <= 0) return state
        val newEnergy = (state.energy + energyToAdd).coerceAtMost(maxEnergy)
        val newLastUpdate = state.lastEnergyUpdate + (energyToAdd * 30000L)
        return state.copy(energy = newEnergy, lastEnergyUpdate = if (newEnergy >= maxEnergy) now else newLastUpdate)
    }

    suspend fun useEnergy(amount: Int): Boolean {
        val now = System.currentTimeMillis()
        return repository.deductEnergyIfSufficient(amount, now)
    }

    fun getEnergyOverchargeStep(state: UserState): Int {
        val maxEnergy = 100 + state.level * 5
        val excessAboveMax = (state.energy - maxEnergy).coerceAtLeast(0)
        val excessStep = excessAboveMax / 50
        val storedCount = sharedPrefs.getInt("energy_overcharge_purchases", _overchargePurchaseCount.value).coerceAtLeast(0)
        if (_overchargePurchaseCount.value != storedCount) {
            _overchargePurchaseCount.value = storedCount
        }
        return (storedCount + excessStep).coerceIn(0, 35)
    }

    fun getEnergyBoostPrice(item: EnergyBoostItem, state: UserState): Long {
        if (!item.allowOvercharge) return item.price
        val step = getEnergyOverchargeStep(state)
        if (step <= 0) return item.price
        val raw = item.price.toDouble() * Math.pow(1.45, step.toDouble())
        val capped = raw.toLong().coerceIn(item.price, 50_000_000_000L)
        return when {
            capped >= 1_000_000L -> ((capped + 5_000L) / 10_000L) * 10_000L
            capped >= 100_000L -> ((capped + 500L) / 1_000L) * 1_000L
            else -> ((capped + 250L) / 500L) * 500L
        }
    }

    fun getEnergyOverchargeMultiplier(state: UserState): Double {
        val step = getEnergyOverchargeStep(state)
        return Math.pow(1.45, step.toDouble())
    }

    fun buyEnergyBoost(
        item: EnergyBoostItem,
        onSuccess: (newEnergy: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                val authoritativeCost = getEnergyBoostPrice(item, freshState)
                val result = repository.buyEnergyBoost(
                    cost = authoritativeCost,
                    addEnergy = item.energyAmount,
                    fillToMax = item.fillToMax,
                    allowOvercharge = item.allowOvercharge,
                    now = System.currentTimeMillis()
                )
                when {
                    result >= 0 -> {
                        if (item.allowOvercharge) {
                            val nextCount = (sharedPrefs.getInt("energy_overcharge_purchases", 0) + 1).coerceAtMost(500)
                            sharedPrefs.edit().putInt("energy_overcharge_purchases", nextCount).apply()
                            _overchargePurchaseCount.value = nextCount
                        }
                        SoundEffects.playCash()
                        onSuccess(result)
                    }
                    result == -1 -> onError("Недостаточно средств! Требуется ${String.format("%,d", authoritativeCost).replace(',', ' ')} $.")
                    result == -2 -> onError("Энергия уже заполнена! Для перегрузки выберите Элитный Изотоник X-Pro.")
                    else -> onError("Не удалось пополнить энергию.")
                }
            } catch (e: Exception) {
                onError("Ошибка покупки: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun claimStartingGrant(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        val state = userState.value
        // Check anti-softlock eligibility: 0 balance, <= 5 energy, no high-value inventory
        val totalWorth = calculateTotalPropertyValue() + state.balance
        if (state.balance > 1000L || totalWorth > 30000L) {
            onError("Вы не нуждаетесь в гранте! Он доступен только при полном банкротстве.")
            return
        }
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            val reward = 500L
            repository.updateUserState(
                freshState.copy(
                    balance = freshState.balance + reward,
                    energy = (freshState.energy + 15).coerceAtMost(100 + freshState.level * 5)
                )
            )
            onSuccess(reward)
        }
    }

    fun completeTutorial() {
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            repository.updateUserState(freshState.copy(hasCompletedTutorial = true))
        }
    }

    fun acceptTOS() {
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            repository.updateUserState(freshState.copy(hasAcceptedTOS = true))
        }
    }

    fun markCryptoWarningSeen() {
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            repository.updateUserState(freshState.copy(hasSeenCryptoWarning = true))
        }
    }

    fun triggerRebirth(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            if (freshState.level < 15 || freshState.balance < 5000000L) {
                onError("Для перерождения необходим 15 уровень и 5,000,000 $!")
                return@launch
            }
            val nextPrestige = freshState.prestigeLevel + 1
            val nextMultiplier = (1.0f + nextPrestige * 0.5f).coerceAtMost(3.5f)
            val nextEpochIndex = nextPrestige % com.example.utils.EPOCH_LIST.size
            val nextVariantSeed = if (nextPrestige >= com.example.utils.EPOCH_LIST.size) {
                kotlin.random.Random.nextLong(30, 330)
            } else {
                0L
            }

            val oldEpoch = com.example.utils.EPOCH_LIST.getOrElse(freshState.currentEpochIndex) { com.example.utils.EPOCH_LIST[0] }
            val newEpoch = com.example.utils.EPOCH_LIST.getOrElse(nextEpochIndex) { com.example.utils.EPOCH_LIST[0] }

            // 1. Initiate rebirth transition in UI before theme changes (the visual start)
            rebirthTransition.value = RebirthTransition(
                oldEpochName = oldEpoch.displayName,
                newEpochName = newEpoch.displayName,
                isReady = false
            )

            val starterCar = InventoryCar(
                carKey = "zhiguli",
                customPlate = generateRandomPlate(),
                purchasePrice = 12000L,
                paintColorHex = "#4E342E" // Rusty brown Zhiguli as rebirth starting gift
            )

            // Pause slightly so the portal starts revolving beautifully
            delay(1200)

            val success = repository.performRebirthTransaction(
                nextPrestige = nextPrestige,
                nextMultiplier = nextMultiplier,
                nextEpochIndex = nextEpochIndex,
                nextVariantSeed = nextVariantSeed,
                starterCar = starterCar,
                startingBalance = 5000L,
                startingEnergy = 100,
                starterMood = 100,
                nowMs = System.currentTimeMillis()
            )

            if (success) {
                // Wait for the asynchronous activeEpochTheme state to catch up with the new epoch values.
                // This is our physical isReady loading barrier!
                var themeMatched = false
                for (i in 1..30) {
                    if (activeEpochTheme.value.key == newEpoch.key) {
                        themeMatched = true
                        break
                    }
                    delay(100)
                }

                // Ensure a smooth and impactful transition flow duration
                delay(800)

                // 2. Lift the barrier: theme is ready and successfully rendered under the new epoch
                rebirthTransition.value = rebirthTransition.value?.copy(isReady = true)

                onSuccess()
            } else {
                rebirthTransition.value = null
                onError("Ошибка транзакции перерождения!")
            }
        }
    }

    fun setServer(server: String) {
        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            repository.updateUserState(freshState.copy(currentServer = server))
        }
    }

    // --- Deterministic & Secure Upgrader Workflow ---

    fun prepareUpgraderDeterministic(onResultReady: (Boolean, Float) -> Unit, onError: (String) -> Unit) {
        if (upgraderIsSpinning.value) return
        val src = selectedSourceCar.value
        val target = selectedTargetCar.value
        if (src == null || target == null) {
            onError("Выберите исходное и целевое авто!")
            return
        }
        val chance = calculateUpgraderChance(src, target)

        // Lock status synchronously
        upgraderIsSpinning.value = true

        viewModelScope.launch {
            try {
                // 1. Double check the car exists, is not favorite, and delete it immediately to prevent sell-during-spin
                val freshSrc = repository.getCarById(src.id)
                if (freshSrc == null) {
                    upgraderIsSpinning.value = false
                    onError("Исходный автомобиль не найден в вашем гараже!")
                    return@launch
                }
                if (freshSrc.isFavorite) {
                    upgraderIsSpinning.value = false
                    if (selectedSourceCar.value?.id == src.id) {
                        selectedSourceCar.value = null
                    }
                    onError("Машина в избранном! Уберите защиту в гараже.")
                    return@launch
                }

                // Lock and delete original car instantly!
                repository.deleteCar(freshSrc)

                // 2. Deterministic roll
                val roll = Random.nextDouble(0.0, 100.0)
                val won = roll <= chance
                upgraderResultIsWin.value = won

                // Calculate landing angle: Win lands inside Gold/Green success arc, Fail lands elsewhere
                val targetAngle = if (won) {
                    val successArc = (chance / 100.0 * 360.0).toFloat()
                    Random.nextFloat() * (successArc - 10f) + 5f
                } else {
                    val successArc = (chance / 100.0 * 360.0).toFloat()
                    Random.nextFloat() * (350f - successArc) + successArc + 5f
                }
                upgraderResultAngle.value = targetAngle + (360f * 6) // 6 full spins
                upgraderIsSpinning.value = true

                onResultReady(won, upgraderResultAngle.value)
            } catch (e: Exception) {
                upgraderIsSpinning.value = false
                onError("Ошибка: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun finalizeUpgraderDeterministic(onFinished: (Boolean, CarModel) -> Unit) {
        val won = upgraderResultIsWin.value
        val target = selectedTargetCar.value ?: return
        val srcPlate = generateRandomPlate()

        viewModelScope.launch {
            if (won) {
                // Add upgraded vehicle
                repository.addCar(
                    InventoryCar(
                        carKey = target.key,
                        customPlate = srcPlate,
                        purchasePrice = target.basePrice
                    )
                )
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        targetCarName = target.name,
                        status = "SUCCESS",
                        profitValue = target.basePrice
                    )
                )
            } else {
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        targetCarName = target.name,
                        status = "FAIL",
                        profitValue = 0L
                    )
                )
            }
            // Clear outcomes
            upgraderIsSpinning.value = false
            selectedSourceCar.value = null
            selectedTargetCar.value = null

            onFinished(won, target)
        }
    }

    // --- Watch Upgrader Workflow ---

    fun calculateWatchUpgraderChance(source: WatchModel?, target: WatchModel?): Double {
        if (source == null || target == null) return 0.0
        val srcVal = source.price
        val targetVal = target.price
        if (targetVal <= 0L) return 0.0
        if (srcVal >= targetVal) return 95.0
        var chance = (srcVal.toDouble() / targetVal.toDouble()) * 100.0
        if (userState.value.factionId == "elite_club") {
            chance *= 1.05
        }
        return chance.coerceIn(2.0, 95.0)
    }

    fun prepareWatchUpgraderDeterministic(onResultReady: (Boolean, Float) -> Unit, onError: (String) -> Unit) {
        if (upgraderIsSpinning.value) return
        val src = selectedSourceWatch.value
        val target = selectedTargetWatch.value
        if (src == null || target == null) {
            onError("Выберите исходные и целевые часы!")
            return
        }
        if (target.price <= src.price) {
            onError("Целевые часы должны стоить дороже исходных!")
            return
        }
        val chance = calculateWatchUpgraderChance(src, target)
        upgraderIsSpinning.value = true

        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                val ownedList = freshState.purchasedWatches.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
                if (!ownedList.contains(src.key)) {
                    upgraderIsSpinning.value = false
                    selectedSourceWatch.value = null
                    onError("Исходные часы не найдены в вашей коллекции!")
                    return@launch
                }
                if (ownedList.contains(target.key)) {
                    upgraderIsSpinning.value = false
                    selectedTargetWatch.value = null
                    onError("Эти целевые часы уже есть в вашей коллекции!")
                    return@launch
                }

                // Remove staked watch immediately to prevent duplicate spin exploit
                ownedList.remove(src.key)
                val updatedMultiplier = (freshState.permanentMultiplier - src.multiplierBonus).coerceAtLeast(1.0f)
                repository.updateUserState(
                    freshState.copy(
                        purchasedWatches = ownedList.joinToString(","),
                        permanentMultiplier = updatedMultiplier
                    )
                )

                val roll = Random.nextDouble(0.0, 100.0)
                val won = roll <= chance
                upgraderResultIsWin.value = won

                val successArc = (chance / 100.0 * 360.0).toFloat()
                val targetAngle = if (won) {
                    Random.nextFloat() * (successArc - 10f).coerceAtLeast(1f) + 5f
                } else {
                    Random.nextFloat() * (350f - successArc).coerceAtLeast(1f) + successArc + 5f
                }
                upgraderResultAngle.value = targetAngle + (360f * 6)
                onResultReady(won, upgraderResultAngle.value)
            } catch (e: Exception) {
                upgraderIsSpinning.value = false
                onError("Ошибка: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun finalizeWatchUpgraderDeterministic(onFinished: (Boolean, WatchModel) -> Unit) {
        val won = upgraderResultIsWin.value
        val target = selectedTargetWatch.value ?: run {
            upgraderIsSpinning.value = false
            return
        }
        val srcName = selectedSourceWatch.value?.name ?: "Часы"

        viewModelScope.launch {
            if (won) {
                val freshState = repository.getOrInitializeUserState()
                val ownedList = freshState.purchasedWatches.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()
                if (!ownedList.contains(target.key)) {
                    ownedList.add(target.key)
                }
                repository.updateUserState(
                    freshState.copy(
                        purchasedWatches = ownedList.joinToString(","),
                        permanentMultiplier = freshState.permanentMultiplier + target.multiplierBonus
                    )
                )
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        sourceCarName = "⌚ $srcName",
                        targetCarName = "⌚ ${target.name}",
                        status = "SUCCESS",
                        profitValue = target.price
                    )
                )
            } else {
                repository.addLog(
                    UpgradeLog(
                        gameMode = "UPGRADER",
                        sourceCarName = "⌚ $srcName",
                        targetCarName = "⌚ ${target.name}",
                        status = "FAIL",
                        profitValue = 0L
                    )
                )
            }
            upgraderIsSpinning.value = false
            selectedSourceWatch.value = null
            selectedTargetWatch.value = null
            onFinished(won, target)
        }
    }

    // --- Save Game Export / Import ---

    private fun getActivatedPromoCodes(): List<String> {
        return sharedPrefs.all.entries
            .filter { (key, value) ->
                (key.startsWith("promo_h_") || (key.startsWith("promo_") && key != "promo_failed_attempts" && key != "promo_lockout_until_ms")) &&
                    value == true
            }
            .map { it.key.removePrefix("promo_") }
            .distinct()
            .sorted()
            .take(200)
    }

    private fun restoreActivatedPromoCodes(codes: List<String>) {
        val editor = sharedPrefs.edit()
        for (key in sharedPrefs.all.keys) {
            if (key.startsWith("promo_") && key != "promo_failed_attempts" && key != "promo_lockout_until_ms") {
                editor.remove(key)
            }
        }
        for (raw in codes.take(200)) {
            val clean = raw.trim()
            if (clean.startsWith("h_") && sha256HexRegex.matches(clean.removePrefix("h_"))) {
                editor.putBoolean("promo_h_${clean.removePrefix("h_").lowercase()}", true)
            } else if (clean.length in 1..40 && allowedPromoCharsRegex.matches(clean.uppercase())) {
                // Migrate legacy plaintext promo entries into salted hashes on restore
                editor.putBoolean(getPromoKeyByHash(hashPromoCode(clean.uppercase())), true)
            }
        }
        editor.apply()
    }

    private suspend fun applyCloudSnapshotToLocal(doc: CloudSaveSnapshotDoc): BackupSummary? {
        val decoded = BackupSerializer.decodeBackup(
            encodedString = doc.backupPayload,
            fallbackPlateGenerator = { generateRandomPlate() }
        ) ?: return null

        val avatarBase64 = doc.avatarBase64?.takeIf { it.isNotBlank() } ?: decoded.avatarBase64
        val restoredAvatarPath = if (!avatarBase64.isNullOrBlank()) {
            AvatarStorage.saveAvatarFromBase64(getApplication(), avatarBase64)
        } else {
            decoded.userState.avatarUri?.takeIf { path ->
                path.isNotBlank() && File(path).exists()
            }
        }

        val finalState = decoded.userState.copy(avatarUri = restoredAvatarPath)
        isApplyingCloudSnapshot = true
        try {
            repository.restoreFullBackup(
                userState = finalState,
                cars = decoded.cars,
                businesses = decoded.businesses,
                phoneNumbers = decoded.phoneNumbers,
                nfts = decoded.nfts,
                cryptoRateState = decoded.cryptoRateState,
                upgradeLogs = decoded.upgradeLogs
            )
            if (decoded.version >= 2) {
                restoreActivatedPromoCodes(decoded.activatedPromos)
            }
            decoded.cryptoRateState?.let { cryptoRateState.value = it }
            jobCooldowns.clear()
            selectedSourceCar.value = null
            selectedTargetCar.value = null
        } finally {
            isApplyingCloudSnapshot = false
        }
        return decoded.summary
    }

    private suspend fun uploadCloudSaveInternal(isAutomatic: Boolean): Result<Unit> {
        val cloudRepo = cloudSaveRepository
        val uid = currentUserId
        if (cloudRepo == null || uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Google аккаунт не подключён"))
        }
        if (isAutomatic && !allowCloudAutoOverwrite) {
            val probe = cloudRepo.fetchPrimarySave()
            if (probe.isFailure) {
                val msg = probe.exceptionOrNull()?.localizedMessage ?: "Нет связи с облаком"
                _cloudSyncState.value = CloudSyncState.Error(msg)
                return Result.failure(probe.exceptionOrNull() ?: IllegalStateException(msg))
            }
            allowCloudAutoOverwrite = true
        }
        return cloudSyncMutex.withLock {
            if (!isAutomatic) {
                _cloudSyncState.value = CloudSyncState.Syncing
            }
            try {
                val state = repository.getOrInitializeUserState()
                val cars = repository.getAllCars()
                val businesses = repository.getOwnedBusinesses()
                val phoneNumbers = repository.getOwnedPhoneNumbers()
                val nfts = repository.getOwnedNfts()
                val rateState = repository.getCryptoRateState()
                val logs = repository.getRecentLogs()
                val promos = getActivatedPromoCodes()
                val avatarBase64 = AvatarStorage.encodeAvatarToBase64(state.avatarUri)

                val encoded = BackupSerializer.encodeFullBackup(
                    userState = state,
                    cars = cars,
                    businesses = businesses,
                    phoneNumbers = phoneNumbers,
                    nfts = nfts,
                    cryptoRateState = rateState,
                    upgradeLogs = logs,
                    activatedPromos = promos,
                    avatarBase64 = null
                )
                val nowMs = System.currentTimeMillis()
                val result = cloudRepo.uploadPrimarySave(
                    backupPayload = encoded,
                    avatarBase64 = avatarBase64,
                    nickname = state.effectiveNickname,
                    level = state.level,
                    balance = state.balance,
                    prestigeLevel = state.prestigeLevel,
                    email = currentUserEmail,
                    updatedTimestampMs = nowMs
                )
                if (result.isSuccess) {
                    allowCloudAutoOverwrite = true
                    _lastCloudSyncAt.value = nowMs
                    sharedPrefs.edit()
                        .putLong("last_cloud_sync_ms_$uid", nowMs)
                        .putLong("local_dirty_ms_$uid", nowMs)
                        .apply()
                    _cloudSyncState.value = CloudSyncState.Synced(
                        timestampMs = nowMs,
                        message = if (isAutomatic) "Синхронизировано" else "Сохранено в облако Google"
                    )
                } else {
                    val errMsg = result.exceptionOrNull()?.localizedMessage ?: "Ошибка облачной синхронизации"
                    _cloudSyncState.value = CloudSyncState.Error(errMsg)
                }
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Ошибка сохранения в облако"
                _cloudSyncState.value = CloudSyncState.Error(msg)
                Result.failure(e)
            }
        }
    }

    fun flushCloudSaveOnBackground() {
        if (isSigningOut || isApplyingCloudSnapshot || !isCloudInitialized || currentUserId.isNullOrBlank() || cloudSaveRepository == null) return
        cloudFlushScope.launch {
            withTimeoutOrNull(4000L) {
                uploadCloudSaveInternal(isAutomatic = true)
            }
        }
    }

    override fun onCleared() {
        flushCloudSaveOnBackground()
        super.onCleared()
    }

    fun syncNowToCloud(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = uploadCloudSaveInternal(isAutomatic = false)
            if (result.isSuccess) {
                onSuccess()
            } else {
                onError(result.exceptionOrNull()?.localizedMessage ?: "Не удалось сохранить в облако")
            }
        }
    }

    fun restoreFromCloud(
        onSuccess: (BackupSummary) -> Unit,
        onError: (String) -> Unit
    ) {
        val cloudRepo = cloudSaveRepository
        val uid = currentUserId
        if (cloudRepo == null || uid.isNullOrBlank()) {
            onError("Google аккаунт не подключён")
            return
        }
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncState.Syncing
            try {
                val fetchRes = cloudRepo.fetchPrimarySave()
                val doc = fetchRes.getOrNull()
                if (fetchRes.isFailure) {
                    val msg = fetchRes.exceptionOrNull()?.localizedMessage ?: "Ошибка загрузки из облака"
                    _cloudSyncState.value = CloudSyncState.Error(msg)
                    onError(msg)
                    return@launch
                }
                allowCloudAutoOverwrite = true
                if (doc == null) {
                    val msg = "В облаке Google пока нет сохранённого прогресса для этого аккаунта."
                    _cloudSyncState.value = CloudSyncState.Error(msg)
                    onError(msg)
                    return@launch
                }
                val summary = cloudSyncMutex.withLock { applyCloudSnapshotToLocal(doc) }
                if (summary != null) {
                    val ts = doc.updatedTimestampMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                    _lastCloudSyncAt.value = ts
                    sharedPrefs.edit()
                        .putLong("last_cloud_sync_ms_$uid", ts)
                        .putLong("local_dirty_ms_$uid", ts)
                        .apply()
                    _cloudSyncState.value = CloudSyncState.Synced(ts, "Загружено из облака")
                    SoundEffects.playWin()
                    onSuccess(summary)
                } else {
                    val msg = "Повреждённый формат облачного сохранения."
                    _cloudSyncState.value = CloudSyncState.Error(msg)
                    onError(msg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Ошибка восстановления из облака"
                _cloudSyncState.value = CloudSyncState.Error(msg)
                onError(msg)
            }
        }
    }

    suspend fun prepareForSignOut() {
        isSigningOut = true
        cloudAutoSyncJob?.cancel()
        cloudAutoSyncJob = null
        if (isCloudInitialized && !currentUserId.isNullOrBlank() && cloudSaveRepository != null) {
            DiagnosticsLogger.info("CloudSync", "Flushing cloud save before sign-out")
            withTimeoutOrNull(4500L) {
                uploadCloudSaveInternal(isAutomatic = true)
            }
        }
    }

    fun exportFullBackup(
        onSuccess: (encoded: String, summary: BackupSummary) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val cars = repository.getAllCars()
                val businesses = repository.getOwnedBusinesses()
                val phoneNumbers = repository.getOwnedPhoneNumbers()
                val nfts = repository.getOwnedNfts()
                val rateState = repository.getCryptoRateState()
                val logs = repository.getRecentLogs()
                val promos = getActivatedPromoCodes()

                val encoded = BackupSerializer.encodeFullBackup(
                    userState = state,
                    cars = cars,
                    businesses = businesses,
                    phoneNumbers = phoneNumbers,
                    nfts = nfts,
                    cryptoRateState = rateState,
                    upgradeLogs = logs,
                    activatedPromos = promos
                )
                val summary = BackupSerializer.buildSummary(
                    version = FullBackupPayload.CURRENT_BACKUP_VERSION,
                    state = state,
                    carsCount = cars.size,
                    businessesCount = businesses.size,
                    phoneNumbersCount = phoneNumbers.size,
                    nftsCount = nfts.size
                )
                onSuccess(encoded, summary)
            } catch (e: Exception) {
                e.printStackTrace()
                onError("Не удалось создать резервную копию: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun importFullBackup(
        encodedString: String,
        onSuccess: (BackupSummary) -> Unit,
        onError: (String) -> Unit
    ) {
        val decoded = BackupSerializer.decodeBackup(
            encodedString = encodedString,
            fallbackPlateGenerator = { generateRandomPlate() }
        )
        if (decoded == null) {
            onError("Неверный формат или повреждённая подпись резервной копии!")
            return
        }

        viewModelScope.launch {
            try {
                cloudSyncMutex.withLock {
                    isApplyingCloudSnapshot = true
                    try {
                        repository.restoreFullBackup(
                            userState = decoded.userState,
                            cars = decoded.cars,
                            businesses = decoded.businesses,
                            phoneNumbers = decoded.phoneNumbers,
                            nfts = decoded.nfts,
                            cryptoRateState = decoded.cryptoRateState,
                            upgradeLogs = decoded.upgradeLogs
                        )
                        if (decoded.version >= 2) {
                            restoreActivatedPromoCodes(decoded.activatedPromos)
                        }
                        decoded.cryptoRateState?.let { cryptoRateState.value = it }
                        jobCooldowns.clear()
                        selectedSourceCar.value = null
                        selectedTargetCar.value = null
                    } finally {
                        isApplyingCloudSnapshot = false
                    }
                }
                DiagnosticsLogger.info("Backup", "Imported backup v${decoded.version} (lvl=${decoded.summary.level}, cars=${decoded.summary.carsCount})")
                onSuccess(decoded.summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DiagnosticsLogger.error("Backup", "Manual backup import failed", e)
                onError("Ошибка при восстановлении базы данных: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun exportSaveToJson(): String {
        val state = userState.value
        val cars = inventoryCars.value
        val businesses = ownedBusinesses.value
        val phoneNumbers = ownedPhoneNumbers.value
        val nfts = ownedNfts.value
        return BackupSerializer.encodeFullBackup(
            userState = state,
            cars = cars,
            businesses = businesses,
            phoneNumbers = phoneNumbers,
            nfts = nfts,
            cryptoRateState = cryptoRateState.value,
            upgradeLogs = upgradeLogs.value,
            activatedPromos = getActivatedPromoCodes()
        )
    }

    fun importSaveFromJson(encodedString: String): Boolean {
        val decoded = BackupSerializer.decodeBackup(
            encodedString = encodedString,
            fallbackPlateGenerator = { generateRandomPlate() }
        ) ?: return false

        viewModelScope.launch {
            try {
                cloudSyncMutex.withLock {
                    isApplyingCloudSnapshot = true
                    try {
                        repository.restoreFullBackup(
                            userState = decoded.userState,
                            cars = decoded.cars,
                            businesses = decoded.businesses,
                            phoneNumbers = decoded.phoneNumbers,
                            nfts = decoded.nfts,
                            cryptoRateState = decoded.cryptoRateState,
                            upgradeLogs = decoded.upgradeLogs
                        )
                        if (decoded.version >= 2) {
                            restoreActivatedPromoCodes(decoded.activatedPromos)
                        }
                        decoded.cryptoRateState?.let { cryptoRateState.value = it }
                        jobCooldowns.clear()
                        selectedSourceCar.value = null
                        selectedTargetCar.value = null
                    } finally {
                        isApplyingCloudSnapshot = false
                    }
                }
                DiagnosticsLogger.info("Backup", "Imported JSON backup v${decoded.version}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DiagnosticsLogger.error("Backup", "JSON backup import failed", e)
            }
        }
        return true
    }

    // --- Mines Game State ---
    private val _minesBetAmount = MutableStateFlow(100L)
    val minesBetAmount: StateFlow<Long> = _minesBetAmount.asStateFlow()

    private val _minesMineCount = MutableStateFlow(3)
    val minesMineCount: StateFlow<Int> = _minesMineCount.asStateFlow()

    private val _minesStatus = MutableStateFlow("IDLE") // "IDLE", "PLAYING", "LOST", "SUCCESS"
    val minesStatus: StateFlow<String> = _minesStatus.asStateFlow()

    private val _minesBoard = MutableStateFlow<List<Boolean>>(emptyList())
    val minesBoard: StateFlow<List<Boolean>> = _minesBoard.asStateFlow()

    private val _minesRevealed = MutableStateFlow<Set<Int>>(emptySet())
    val minesRevealed: StateFlow<Set<Int>> = _minesRevealed.asStateFlow()

    private val _minesExplodedCell = MutableStateFlow<Int?>(null)
    val minesExplodedCell: StateFlow<Int?> = _minesExplodedCell.asStateFlow()

    // --- Tower Game State ---
    private val _towerBetAmount = MutableStateFlow(100L)
    val towerBetAmount: StateFlow<Long> = _towerBetAmount.asStateFlow()

    private val _towerDifficulty = MutableStateFlow(3) // 2, 3, or 4 cells per floor
    val towerDifficulty: StateFlow<Int> = _towerDifficulty.asStateFlow()

    private val _towerStatus = MutableStateFlow("IDLE") // "IDLE", "PLAYING", "LOST", "SUCCESS"
    val towerStatus: StateFlow<String> = _towerStatus.asStateFlow()

    private val _towerFloors = MutableStateFlow<List<CasinoEngine.TowerFloor>>(emptyList())
    val towerFloors: StateFlow<List<CasinoEngine.TowerFloor>> = _towerFloors.asStateFlow()

    private val _towerCurrentFloor = MutableStateFlow(0) // 0 to 8
    val towerCurrentFloor: StateFlow<Int> = _towerCurrentFloor.asStateFlow()

    private val _towerRevealedCells = MutableStateFlow<Map<Int, Int>>(emptyMap()) // floorIndex -> chosenCellIndex
    val towerRevealedCells: StateFlow<Map<Int, Int>> = _towerRevealedCells.asStateFlow()

    fun setTowerBet(amount: Long) {
        _towerBetAmount.value = amount
    }

    fun setTowerDifficulty(difficulty: Int) {
        _towerDifficulty.value = difficulty.coerceIn(2, 4)
    }

    fun startTowerGame(onError: (String) -> Unit) {
        if (_towerStatus.value == "PLAYING") return
        val bet = _towerBetAmount.value
        if (bet <= 0) {
            onError("Ставка должна быть больше 0!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.balance < bet) {
                onError("Недостаточно баланса для старта!")
                return@launch
            }

            // Deduct bet atomically
            val nextState = state.copy(balance = state.balance - bet)
            repository.updateUserState(nextState)

            SoundEffects.playBet()

            // Generate tower game
            val game = CasinoEngine.generateTowerGame(_towerDifficulty.value, bet)
            _towerFloors.value = game.floors
            _towerCurrentFloor.value = 0
            _towerRevealedCells.value = emptyMap()
            _towerStatus.value = "PLAYING"
        }
    }

    fun playTowerStep(cellIndex: Int, onResult: (Boolean) -> Unit) {
        if (_towerStatus.value != "PLAYING") return
        val currentFloor = _towerCurrentFloor.value
        val floors = _towerFloors.value
        if (currentFloor >= floors.size) return

        val floor = floors[currentFloor]
        if (cellIndex < 0 || cellIndex >= floor.cells.size) return

        val isSafe = floor.cells[cellIndex]
        val newRevealed = _towerRevealedCells.value + (currentFloor to cellIndex)
        _towerRevealedCells.value = newRevealed

        if (isSafe) {
            SoundEffects.playTick()
            val nextFloor = currentFloor + 1
            _towerCurrentFloor.value = nextFloor

            if (nextFloor == floors.size) {
                // Completed the final floor - automatically cash out!
                cashoutTower()
                onResult(true)
            } else {
                onResult(true)
            }
        } else {
            // HIT A TRAP! Game lost
            _towerStatus.value = "LOST"
            SoundEffects.playUpgradeFail()

            val bet = _towerBetAmount.value
            viewModelScope.launch {
                repository.addLog(
                    UpgradeLog(
                        gameMode = "TOWER",
                        chancePercent = (floors[0].cells.size - 1.0) / floors[0].cells.size * 100.0,
                        status = "LOSE",
                        profitValue = -bet
                    )
                )
            }
            onResult(false)
        }
    }

    fun cashoutTower() {
        if (_towerStatus.value != "PLAYING") return
        val currentFloor = _towerCurrentFloor.value
        if (currentFloor == 0) return

        val mult = CasinoEngine.calculateTowerMultiplier(_towerDifficulty.value, currentFloor)
        val bet = _towerBetAmount.value
        val payout = (bet * mult).toLong()
        val profit = payout - bet

        _towerStatus.value = "SUCCESS"
        SoundEffects.playWin()

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(balance = state.balance + payout)
            repository.updateUserState(nextState)

            repository.addLog(
                UpgradeLog(
                    gameMode = "TOWER",
                    chancePercent = (_towerFloors.value[0].cells.size - 1.0) / _towerFloors.value[0].cells.size * 100.0,
                    status = "WIN",
                    profitValue = profit
                )
            )
        }
    }

    fun resetTowerGame() {
        _towerStatus.value = "IDLE"
        _towerCurrentFloor.value = 0
        _towerRevealedCells.value = emptyMap()
        _towerFloors.value = emptyList()
    }

    // --- Dice Game State ---
    private val _diceBetAmount = MutableStateFlow(100L)
    val diceBetAmount: StateFlow<Long> = _diceBetAmount.asStateFlow()

    private val _diceTarget = MutableStateFlow(50.0)
    val diceTarget: StateFlow<Double> = _diceTarget.asStateFlow()

    private val _diceIsOver = MutableStateFlow(true)
    val diceIsOver: StateFlow<Boolean> = _diceIsOver.asStateFlow()

    private val _diceStatus = MutableStateFlow("IDLE") // "IDLE", "ROLLING", "WIN", "LOSE"
    val diceStatus: StateFlow<String> = _diceStatus.asStateFlow()

    private val _diceRollResult = MutableStateFlow<Double?>(null)
    val diceRollResult: StateFlow<Double?> = _diceRollResult.asStateFlow()

    private val _diceWinAmount = MutableStateFlow(0L)
    val diceWinAmount: StateFlow<Long> = _diceWinAmount.asStateFlow()

    // Auto Play States
    private val _diceAutoActive = MutableStateFlow(false)
    val diceAutoActive: StateFlow<Boolean> = _diceAutoActive.asStateFlow()

    private val _diceAutoRoundsRemaining = MutableStateFlow(10)
    val diceAutoRoundsRemaining: StateFlow<Int> = _diceAutoRoundsRemaining.asStateFlow()

    private val _diceAutoIncreaseOnWin = MutableStateFlow(0f) // e.g., 100% means double
    val diceAutoIncreaseOnWin: StateFlow<Float> = _diceAutoIncreaseOnWin.asStateFlow()

    private val _diceAutoIncreaseOnLoss = MutableStateFlow(0f)
    val diceAutoIncreaseOnLoss: StateFlow<Float> = _diceAutoIncreaseOnLoss.asStateFlow()

    private val _diceAutoRoundsTotal = MutableStateFlow(10)
    val diceAutoRoundsTotal: StateFlow<Int> = _diceAutoRoundsTotal.asStateFlow()

    private var initialAutoBet = 100L

    fun setDiceBet(amount: Long) {
        _diceBetAmount.value = amount
    }

    fun setDiceTarget(target: Double) {
        _diceTarget.value = target.coerceIn(1.0, 98.0)
    }

    fun setDiceIsOver(isOver: Boolean) {
        _diceIsOver.value = isOver
    }

    fun setDiceAutoIncreaseOnWin(percent: Float) {
        _diceAutoIncreaseOnWin.value = percent
    }

    fun setDiceAutoIncreaseOnLoss(percent: Float) {
        _diceAutoIncreaseOnLoss.value = percent
    }

    fun setDiceAutoRoundsTotal(rounds: Int) {
        _diceAutoRoundsTotal.value = rounds.coerceIn(1, 1000)
        _diceAutoRoundsRemaining.value = rounds.coerceIn(1, 1000)
    }

    fun stopDiceAutoPlay() {
        _diceAutoActive.value = false
    }

    fun startDiceAutoPlay(onError: (String) -> Unit) {
        if (_diceAutoActive.value) {
            _diceAutoActive.value = false
            return
        }
        val bet = _diceBetAmount.value
        if (bet <= 0) {
            onError("Ставка должна быть больше 0!")
            return
        }
        initialAutoBet = bet
        _diceAutoActive.value = true
        _diceAutoRoundsRemaining.value = _diceAutoRoundsTotal.value

        viewModelScope.launch {
            while (_diceAutoActive.value && _diceAutoRoundsRemaining.value > 0) {
                val currentBet = _diceBetAmount.value
                val state = repository.getOrInitializeUserState()
                if (state.balance < currentBet) {
                    _diceAutoActive.value = false
                    onError("Недостаточно баланса для продолжения автоигры!")
                    break
                }

                // Play one round of dice sequentially
                var roundCompleted = false
                rollDice(
                    onError = {
                        _diceAutoActive.value = false
                        onError(it)
                        roundCompleted = true
                    },
                    onComplete = { isWin ->
                        // Adjust bet based on outcome
                        if (isWin) {
                            if (_diceAutoIncreaseOnWin.value > 0f) {
                                val multiplier = 1f + (_diceAutoIncreaseOnWin.value / 100f)
                                _diceBetAmount.value = (currentBet * multiplier).toLong().coerceAtLeast(1L)
                            } else {
                                _diceBetAmount.value = initialAutoBet
                            }
                        } else {
                            if (_diceAutoIncreaseOnLoss.value > 0f) {
                                val multiplier = 1f + (_diceAutoIncreaseOnLoss.value / 100f)
                                _diceBetAmount.value = (currentBet * multiplier).toLong().coerceAtLeast(1L)
                            } else {
                                _diceBetAmount.value = initialAutoBet
                            }
                        }
                        _diceAutoRoundsRemaining.value = (_diceAutoRoundsRemaining.value - 1).coerceAtLeast(0)
                        roundCompleted = true
                    }
                )

                // Wait until the roll finishes
                while (!roundCompleted) {
                    delay(50)
                }
                delay(600) // slight delay between auto rounds
            }
            _diceAutoActive.value = false
        }
    }

    fun rollDice(onError: (String) -> Unit, onComplete: ((Boolean) -> Unit)? = null) {
        if (_diceStatus.value == "ROLLING") return
        val bet = _diceBetAmount.value
        if (bet <= 0) {
            onError("Ставка должна быть больше 0!")
            onComplete?.invoke(false)
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.balance < bet) {
                onError("Недостаточно баланса!")
                onComplete?.invoke(false)
                return@launch
            }

            // Deduct bet atomically
            val nextState = state.copy(balance = state.balance - bet)
            repository.updateUserState(nextState)

            _diceStatus.value = "ROLLING"
            SoundEffects.playBet()

            // Predetermined result
            val result = CasinoEngine.resolveDiceGame(bet, _diceTarget.value, _diceIsOver.value)

            // Tactile roll animation: ~500ms
            val steps = 8
            val delayPerStep = 60L
            for (i in 0 until steps) {
                _diceRollResult.value = Random.nextDouble(0.0, 100.0)
                SoundEffects.playTick()
                delay(delayPerStep)
            }

            // Set final predetermined values
            _diceRollResult.value = result.roll
            _diceWinAmount.value = result.payout

            if (result.isWin) {
                _diceStatus.value = "WIN"
                SoundEffects.playWin()

                val freshState = repository.getOrInitializeUserState()
                val winState = freshState.copy(balance = freshState.balance + result.payout)
                repository.updateUserState(winState)
            } else {
                _diceStatus.value = "LOSE"
                SoundEffects.playUpgradeFail()
            }

            repository.addLog(
                UpgradeLog(
                    gameMode = "DICE",
                    chancePercent = if (_diceIsOver.value) 100.0 - _diceTarget.value else _diceTarget.value,
                    status = if (result.isWin) "WIN" else "LOSE",
                    profitValue = if (result.isWin) result.payout - bet else -bet
                )
            )

            onComplete?.invoke(result.isWin)
        }
    }

    fun resetDiceState() {
        if (_diceStatus.value == "ROLLING") return
        _diceStatus.value = "IDLE"
        _diceRollResult.value = null
        _diceWinAmount.value = 0L
    }

    // --- Plinko State ---
    private val _plinkoBetAmount = MutableStateFlow(100L)
    val plinkoBetAmount: StateFlow<Long> = _plinkoBetAmount.asStateFlow()

    private val _plinkoRows = MutableStateFlow(8)
    val plinkoRows: StateFlow<Int> = _plinkoRows.asStateFlow()

    private val _plinkoRisk = MutableStateFlow("MEDIUM") // "LOW", "MEDIUM", "HIGH"
    val plinkoRisk: StateFlow<String> = _plinkoRisk.asStateFlow()

    private val _plinkoStatus = MutableStateFlow("IDLE") // "IDLE", "ANIMATING", "FINISHED"
    val plinkoStatus: StateFlow<String> = _plinkoStatus.asStateFlow()

    private val _plinkoBallX = MutableStateFlow(0f)
    val plinkoBallX: StateFlow<Float> = _plinkoBallX.asStateFlow()

    private val _plinkoBallY = MutableStateFlow(0f)
    val plinkoBallY: StateFlow<Float> = _plinkoBallY.asStateFlow()

    private val _plinkoLastPayout = MutableStateFlow(0L)
    val plinkoLastPayout: StateFlow<Long> = _plinkoLastPayout.asStateFlow()

    private val _plinkoLastMultiplier = MutableStateFlow(0.0)
    val plinkoLastMultiplier: StateFlow<Double> = _plinkoLastMultiplier.asStateFlow()

    fun setPlinkoBet(amount: Long) {
        _plinkoBetAmount.value = amount
    }

    fun setPlinkoRows(rows: Int) {
        _plinkoRows.value = rows.coerceIn(8, 16)
    }

    fun setPlinkoRisk(risk: String) {
        if (risk in listOf("LOW", "MEDIUM", "HIGH")) {
            _plinkoRisk.value = risk
        }
    }

    fun dropPlinkoBall(onError: (String) -> Unit) {
        if (_plinkoStatus.value == "ANIMATING") return
        val bet = _plinkoBetAmount.value
        if (bet <= 0) {
            onError("Ставка должна быть больше 0!")
            return
        }

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.balance < bet) {
                onError("Недостаточно баланса!")
                return@launch
            }

            // Deduct bet atomically
            val nextState = state.copy(balance = state.balance - bet)
            repository.updateUserState(nextState)

            _plinkoStatus.value = "ANIMATING"
            SoundEffects.playBet()

            val result = CasinoEngine.resolvePlinkoGame(bet, _plinkoRows.value, _plinkoRisk.value)

            // Step-by-step physical animation
            val path = result.path
            for (stepIndex in 0 until path.size) {
                val step = path[stepIndex]
                _plinkoBallX.value = step.x
                _plinkoBallY.value = step.y
                SoundEffects.playTick()
                
                // Animating duration per peg level (e.g. 120ms)
                delay(120L)
            }

            // Finished falling
            _plinkoLastPayout.value = result.payout
            _plinkoLastMultiplier.value = result.multiplier
            _plinkoStatus.value = "FINISHED"

            if (result.payout > 0L) {
                SoundEffects.playWin()
                val freshState = repository.getOrInitializeUserState()
                val winState = freshState.copy(balance = freshState.balance + result.payout)
                repository.updateUserState(winState)
            } else {
                SoundEffects.playUpgradeFail()
            }

            repository.addLog(
                UpgradeLog(
                    gameMode = "PLINKO",
                    chancePercent = (1.0 / result.path.size) * 100.0, // visual weight
                    status = if (result.payout > bet) "WIN" else "LOSE",
                    profitValue = result.payout - bet
                )
            )
        }
    }

    fun resetPlinkoState() {
        if (_plinkoStatus.value == "ANIMATING") return
        _plinkoStatus.value = "IDLE"
        _plinkoBallX.value = 0f
        _plinkoBallY.value = 0f
        _plinkoLastPayout.value = 0L
        _plinkoLastMultiplier.value = 0.0
    }

    fun setMinesBet(amount: Long) {
        _minesBetAmount.value = amount
    }

    fun setMinesCount(count: Int) {
        _minesMineCount.value = count.coerceIn(1, 24)
    }

    fun startMinesGame(onError: (String) -> Unit) {
        if (_minesStatus.value == "PLAYING") return
        val bet = _minesBetAmount.value
        val mineCount = _minesMineCount.value

        if (bet <= 0) {
            onError("Укажите ставку больше нуля!")
            return
        }

        // Lock status synchronously
        _minesStatus.value = "PLAYING"

        viewModelScope.launch {
            val freshState = repository.getOrInitializeUserState()
            if (freshState.hasCasinoLicense.not() && bet > 5000) {
                _minesStatus.value = "IDLE"
                onError("Без Лицензии Казино макс. ставка 5000 монет!")
                return@launch
            }

            val rowsAffected = repository.deductBalanceIfSufficient(bet)
            if (rowsAffected == 0) {
                _minesStatus.value = "IDLE"
                onError("Недостаточно средств!")
                return@launch
            }

            val board = ArrayList<Boolean>()
            for (i in 0 until 25) board.add(false)

            var placed = 0
            while (placed < mineCount) {
                val idx = Random.nextInt(25)
                if (!board[idx]) {
                    board[idx] = true
                    placed++
                }
            }

            _minesBoard.value = board
            _minesRevealed.value = emptySet()
            _minesExplodedCell.value = null

            SoundEffects.playBet()
        }
    }

    fun revealMinesCell(index: Int, onResult: (Boolean, Double) -> Unit) {
        if (_minesStatus.value != "PLAYING") return
        if (_minesRevealed.value.contains(index)) return

        val isMine = _minesBoard.value[index]
        if (isMine) {
            _minesExplodedCell.value = index
            _minesStatus.value = "LOST"
            val bet = _minesBetAmount.value
            SoundEffects.playUpgradeFail()
            
            viewModelScope.launch {
                repository.addLog(
                    UpgradeLog(
                        gameMode = "MINES",
                        chancePercent = (25.0 - _minesMineCount.value.toDouble()) / 25.0 * 100.0,
                        status = "LOSE",
                        profitValue = -bet
                    )
                )
            }
            onResult(false, 0.0)
        } else {
            val newRevealed = _minesRevealed.value + index
            _minesRevealed.value = newRevealed
            SoundEffects.playTick()

            val currentMultiplier = calculateMinesMultiplier(_minesMineCount.value, newRevealed.size)
            
            val safeCount = 25 - _minesMineCount.value
            if (newRevealed.size == safeCount) {
                cashoutMines()
            }
            onResult(true, currentMultiplier)
        }
    }

    fun cashoutMines() {
        if (_minesStatus.value != "PLAYING") return
        if (_minesRevealed.value.isEmpty()) return

        val currentMultiplier = calculateMinesMultiplier(_minesMineCount.value, _minesRevealed.value.size)
        val bet = _minesBetAmount.value
        val payout = (bet * currentMultiplier).toLong()
        val profit = payout - bet

        _minesStatus.value = "SUCCESS"
        SoundEffects.playWin()

        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(balance = state.balance + payout)
            repository.updateUserState(nextState)

            repository.addLog(
                UpgradeLog(
                    gameMode = "MINES",
                    chancePercent = (25.0 - _minesMineCount.value.toDouble()) / 25.0 * 100.0,
                    status = "WIN",
                    profitValue = profit
                )
            )
        }
    }

    fun resetMinesGame() {
        _minesStatus.value = "IDLE"
        _minesRevealed.value = emptySet()
        _minesExplodedCell.value = null
        _minesBoard.value = emptyList()
    }

    fun calculateMinesMultiplier(mineCount: Int, openedCount: Int): Double {
        if (openedCount == 0) return 1.0
        var mult = 0.97
        for (i in 0 until openedCount) {
            mult *= (25.0 - i) / (25.0 - i - mineCount)
        }
        return mult
    }

    fun updateNickname(newName: String, onError: (String) -> Unit) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            onError("Имя не может быть пустым!")
            return
        }
        if (trimmed.length > 15) {
            onError("Максимальная длина имени - 15 символов!")
            return
        }
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(nickname = trimmed)
            repository.updateUserState(nextState)
        }
    }

    // --- Action Methods for Advanced Features ---

    fun changeReputation(amount: Int) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val nextRep = (state.reputation + amount).coerceIn(-100, 100)
            repository.updateUserState(state.copy(reputation = nextRep))
        }
    }

    fun buyGarage(onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.garagesCount >= 7) {
                onError("Вы достигли максимального лимита гаражей (7 штук)!")
                return@launch
            }
            val cost = 150000L * (state.garagesCount + 1)
            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется ${String.format("%,d", cost)} $.")
                return@launch
            }
            val nextState = state.copy(
                balance = state.balance - cost,
                garagesCount = state.garagesCount + 1
            )
            repository.updateUserState(nextState)
        }
    }

    fun buyWatch(watch: WatchModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val ownedList = state.purchasedWatches.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (ownedList.contains(watch.key)) {
                onError("Вы уже купили эти часы!")
                return@launch
            }
            if (state.balance < watch.price) {
                onError("Недостаточно средств!")
                return@launch
            }
            val nextWatches = if (state.purchasedWatches.isEmpty()) watch.key else "${state.purchasedWatches},${watch.key}"
            val nextState = state.copy(
                balance = state.balance - watch.price,
                purchasedWatches = nextWatches,
                permanentMultiplier = state.permanentMultiplier + watch.multiplierBonus
            )
            repository.updateUserState(nextState)
            onSuccess()
        }
    }

    fun buyTopRankBoost(onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val cost = 100000L
            if (state.balance < cost) {
                onError("Недостаточно средств! Требуется 100,000 $.")
                return@launch
            }
            val nextState = state.copy(balance = state.balance - cost)
            repository.updateUserState(nextState)
            _leaderboardBoostExpiry.value = System.currentTimeMillis() + 180000L // 3 minutes boost
        }
    }

    fun getPlateValue(plate: String): Long {
        val clean = plate.split(" ").firstOrNull() ?: plate
        val letters = clean.filter { it.isLetter() }
        val digits = clean.filter { it.isDigit() }

        val allDigitsSame = digits.isNotEmpty() && digits.all { it == digits[0] }
        val allLettersSame = letters.isNotEmpty() && letters.all { it == letters[0] }
        val isMirror = digits.length == 3 && digits[0] == digits[2]
        val isSequential = digits == "123" || digits == "234" || digits == "345" || digits == "456" || digits == "567" || digits == "678" || digits == "789"

        return when {
            allDigitsSame && allLettersSame -> 35000L
            allDigitsSame -> 25000L
            allLettersSame -> 20000L
            isMirror -> 15000L
            isSequential -> 12000L
            else -> 5000L
        }
    }

    fun sellPlate(carId: Int, onError: (String) -> Unit) {
        viewModelScope.launch {
            val car = repository.getCarById(carId)
            if (car == null) {
                onError("Машина не найдена!")
                return@launch
            }
            val plate = car.customPlate
            if (plate == null) {
                onError("На машине нет кастомного номера!")
                return@launch
            }
            val valAmt = getPlateValue(plate)
            val updatedCar = car.copy(customPlate = null)
            repository.insertCar(updatedCar)

            val state = repository.getOrInitializeUserState()
            val nextState = state.copy(balance = state.balance + valAmt)
            repository.updateUserState(nextState)
        }
    }

    fun placeAuctionBid(customBid: Long?, onError: (String) -> Unit) {
        val auction = _activeAuction.value
        if (auction == null || !auction.isActive) {
            onError("Нет активного аукциона!")
            return
        }
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val currentAuction = _activeAuction.value
            if (currentAuction == null || !currentAuction.isActive) {
                onError("Аукцион уже завершён!")
                return@launch
            }
            val minBid = currentAuction.currentBid + 10000L
            val bidAmt = customBid ?: minBid
            if (bidAmt < minBid) {
                onError("Ставка должна быть не меньше ${String.format("%,d", minBid)} $!")
                return@launch
            }
            if (state.balance < bidAmt) {
                onError("Недостаточно средств!")
                return@launch
            }
            _activeAuction.value = currentAuction.copy(
                currentBid = bidAmt,
                highestBidder = "Вы"
            )
            val logs = _auctionLogs.value.toMutableList()
            logs.add(0, "Вы сделали ставку: ${String.format("%,d", bidAmt)} $!")
            _auctionLogs.value = logs
        }
    }

    fun getWonPlates(state: UserState): List<String> {
        if (state.purchasedWatches.isEmpty()) return emptyList()
        return state.purchasedWatches.split(",")
            .map { it.trim() }
            .filter { it.startsWith("plate:") }
            .map { it.removePrefix("plate:") }
    }

    fun applyPremiumPlate(carId: Int, plateText: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val car = repository.getCarById(carId)
            if (car == null) {
                onError("Машина не найдена!")
                return@launch
            }
            val updatedCar = car.copy(customPlate = plateText)
            repository.insertCar(updatedCar)
            if (selectedSourceCar.value?.id == car.id) {
                selectedSourceCar.value = updatedCar
            }
            onSuccess()
        }
    }

    fun getAvailableWonPlates(): List<String> {
        val state = userState.value
        val won = getWonPlates(state)
        val equipped = inventoryCars.value.mapNotNull { it.customPlate }
        return won.filter { it !in equipped }
    }

    private fun startNewSimulatedAuction() {
        val rarePlates = listOf("А777АА 77", "О999ОО 99", "Х666ХХ 99", "Е777КХ 777", "М111ММ 97", "У001УУ 199", "В888ВВ 78", "С777СС 777")
        val plate = rarePlates.random()
        _activeAuction.value = AuctionPlate(
            plateName = plate,
            currentBid = 50000L,
            highestBidder = "Виктор_Финанс",
            secondsLeft = 60,
            isActive = true
        )
        _auctionLogs.value = listOf("Аукцион за номер [$plate] начался! Стартовая цена: 50,000 $.")
    }

    private suspend fun endSimulatedAuction() {
        val auction = _activeAuction.value ?: return
        _activeAuction.value = auction.copy(isActive = false, secondsLeft = 0)
        val logs = _auctionLogs.value.toMutableList()

        if (auction.highestBidder == "Вы") {
            val state = repository.getOrInitializeUserState()
            if (state.balance >= auction.currentBid) {
                val nextWatches = if (state.purchasedWatches.isEmpty()) "plate:${auction.plateName}" else "${state.purchasedWatches},plate:${auction.plateName}"
                val nextState = state.copy(
                    balance = state.balance - auction.currentBid,
                    purchasedWatches = nextWatches
                )
                repository.updateUserState(nextState)
                logs.add(0, "🎉 Поздравляем! Вы выиграли аукцион за номер [${auction.plateName}]!")
            } else {
                logs.add(0, "🔴 Вы выиграли аукцион, но у вас не хватило денег оплатить ставку!")
            }
        } else {
            logs.add(0, "🔴 Аукцион завершён! Номер [${auction.plateName}] забирает ${auction.highestBidder} за ${String.format("%,d", auction.currentBid)} $.")
        }
        _auctionLogs.value = logs

        delay(12000)
        startNewSimulatedAuction()
    }

    fun equipFrame(frameKey: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(activeFrame = frameKey))
        }
    }

    fun equipNickEffect(effectKey: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(activeNickEffect = effectKey))
        }
    }

    fun equipBannerTheme(bannerKey: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(activeBannerTheme = bannerKey))
        }
    }

    fun equipStatusBadge(badgeKey: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(activeStatusBadge = badgeKey))
        }
    }

    fun equipAvatarAura(auraKey: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(activeAvatarAura = auraKey))
        }
    }

    fun applyProfileCosmeticPreset(
        frameKey: String?,
        nickEffectKey: String?,
        bannerThemeKey: String?,
        statusBadgeKey: String?,
        avatarAuraKey: String?
    ) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(
                state.copy(
                    activeFrame = frameKey,
                    activeNickEffect = nickEffectKey,
                    activeBannerTheme = bannerThemeKey,
                    activeStatusBadge = statusBadgeKey,
                    activeAvatarAura = avatarAuraKey
                )
            )
        }
    }

    fun toggleAdminBadge(show: Boolean) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.isAdminUnlocked) {
                repository.updateUserState(state.copy(showAdminBadge = show))
            }
        }
    }

    fun toggleAdminBadgePosition(beforeNick: Boolean) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (state.isAdminUnlocked) {
                repository.updateUserState(state.copy(adminBadgeBeforeNick = beforeNick))
            }
        }
    }

    fun setCustomAvatar(path: String?) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            repository.updateUserState(state.copy(avatarUri = path))
            if (isCloudInitialized && !currentUserId.isNullOrBlank() && cloudSaveRepository != null) {
                uploadCloudSaveInternal(isAutomatic = true)
            }
        }
    }

    fun openMultipleCases(caseName: String, count: Int, cost: Long, onError: (String) -> Unit) {
        viewModelScope.launch {
            val totalCost = cost * count

            // Calculate RNG prizes immediately before animation
            val prizes = mutableListOf<CarModel>()
            val carsToInsert = mutableListOf<InventoryCar>()
            val logsToInsert = mutableListOf<UpgradeLog>()

            repeat(count) {
                val (prize, _) = rollCarForCase(caseName)
                prizes.add(prize)
                carsToInsert.add(
                    InventoryCar(
                        carKey = prize.key,
                        customPlate = generateRandomPlate(),
                        purchasePrice = prize.basePrice
                    )
                )
                logsToInsert.add(
                    UpgradeLog(
                        gameMode = "CASES",
                        targetCarName = prize.name,
                        status = "SUCCESS",
                        profitValue = prize.basePrice - cost
                    )
                )
            }

            // Apply all DB operations atomically in a single Room transaction
            val success = repository.applyMultiCaseResult(
                costDelta = totalCost,
                cars = carsToInsert,
                logs = logsToInsert
            )

            if (!success) {
                val freshState = repository.getOrInitializeUserState()
                val capacity = 3 + freshState.garagesCount
                onError("Недостаточно средств или места в гараже! Ваш лимит: $capacity авто. Купите гаражи в Профиле!")
                return@launch
            }

            repeat(count) { recordActivityProgress(isCaseOpened = true) }

            // Start visual animation with already saved results
            _lastCaseTotalCost.value = totalCost
            _multiOpenPrizes.value = prizes
            _caseStatus.value = "MULTI_OPEN_SPINNING"

            SoundEffects.playBet()

            // Play ticking sound over 2.5 seconds!
            val tickingJob = launch {
                var delayMs = 150L
                while (_caseStatus.value == "MULTI_OPEN_SPINNING") {
                    SoundEffects.playTick()
                    delay(delayMs)
                    delayMs = (delayMs * 1.15f).toLong().coerceAtMost(600L)
                }
            }

            delay(2500)

            if (_caseStatus.value == "MULTI_OPEN_SPINNING") {
                _caseStatus.value = "MULTI_OPEN_REVEALED"
                SoundEffects.playWin()
            }
            tickingJob.cancel()
        }
    }

    fun skipCaseAnimation() {
        val status = _caseStatus.value
        if (status == "SPINNING") {
            _caseStatus.value = "REVEALED"
            SoundEffects.playWin()
        } else if (status == "MULTI_OPEN_SPINNING") {
            _caseStatus.value = "MULTI_OPEN_REVEALED"
            SoundEffects.playWin()
        }
    }

    fun exchangeToCrypto(amount: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (cryptoProcessing.value) return
        cryptoProcessing.value = true
        viewModelScope.launch {
            try {
                val success = repository.exchangeToCrypto(amount)
                if (success) {
                    onSuccess()
                } else {
                    onError("Недостаточно средств!")
                }
            } catch (e: Exception) {
                onError("Ошибка транзакции: ${e.message}")
            } finally {
                cryptoProcessing.value = false
            }
        }
    }

    fun exchangeToGame(cryptoAmount: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (cryptoProcessing.value) return
        cryptoProcessing.value = true
        viewModelScope.launch {
            try {
                val success = repository.exchangeToGame(cryptoAmount)
                if (success) {
                    onSuccess()
                } else {
                    onError("Недостаточно криптовалюты или слишком маленькая сумма!")
                }
            } catch (e: Exception) {
                onError("Ошибка транзакции: ${e.message}")
            } finally {
                cryptoProcessing.value = false
            }
        }
    }

    fun buyNft(templateKey: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (cryptoProcessing.value) return
        cryptoProcessing.value = true
        viewModelScope.launch {
            try {
                val template = CryptoEngine.getTemplateByKey(templateKey)
                val price = template.basePriceCrypto
                val now = System.currentTimeMillis()
                val seed = Random.nextLong()
                val success = repository.buyNft(templateKey, price, now, seed)
                if (success) {
                    onSuccess()
                } else {
                    onError("Недостаточно RPCoin!")
                }
            } catch (e: Exception) {
                onError("Ошибка покупки: ${e.message}")
            } finally {
                cryptoProcessing.value = false
            }
        }
    }

    fun sellNft(nftId: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (cryptoProcessing.value) return
        cryptoProcessing.value = true
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val success = repository.sellNft(nftId, now)
                if (success) {
                    onSuccess()
                } else {
                    onError("Ошибка продажи NFT!")
                }
            } catch (e: Exception) {
                onError("Ошибка продажи: ${e.message}")
            } finally {
                cryptoProcessing.value = false
            }
        }
    }

    // Helper to calculate XP and Level increments
    private fun addXpAndCalculateLevel(state: UserState, addedXp: Int): Pair<Int, Int> {
        var newXp = state.xp + addedXp
        var newLevel = state.level
        while (true) {
            val reqXp = requiredXpForLevel(newLevel)
            if (reqXp > 0 && newXp >= reqXp) {
                newXp -= reqXp
                newLevel += 1
            } else {
                break
            }
        }
        return Pair(newXp, newLevel)
    }

    // ==================== SLOTS ENGINE ====================
    fun spinSlots(
        bet: Long,
        onResult: (r1: Int, r2: Int, r3: Int, multiplier: Double, winAmount: Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (bet <= 0) {
                    onError("Введите корректную сумму ставки!")
                    return@launch
                }
                val rowsAffected = repository.deductBalanceIfSufficient(bet)
                if (rowsAffected == 0) {
                    onError("Недостаточно денег для ставки!")
                    return@launch
                }

                // Reel symbols (0: 777, 1: Crown 👑, 2: Diamond 💎, 3: Car 🏎️, 4: Lemon 🍋, 5: Cherry 🍒)
                val r1 = Random.nextInt(6)
                val r2 = Random.nextInt(6)
                val r3 = Random.nextInt(6)

                val mult = when {
                    r1 == 0 && r2 == 0 && r3 == 0 -> 50.0 // Jackpot 777
                    r1 == 1 && r2 == 1 && r3 == 1 -> 25.0 // Crowns
                    r1 == 2 && r2 == 2 && r3 == 2 -> 15.0 // Diamonds
                    r1 == 3 && r2 == 3 && r3 == 3 -> 10.0 // Cars
                    r1 == r2 && r2 == r3 -> 5.0          // Any triple
                    r1 == r2 || r2 == r3 || r1 == r3 -> 1.5 // Pair
                    else -> 0.0
                }

                val winAmount = (bet * mult).toLong()

                // Bet is already deducted atomically; payout is applied after reels finish spinning!
                onResult(r1, r2, r3, mult, winAmount)
            } catch (e: Exception) {
                onError("Ошибка слотов: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun applySlotsPayout(
        bet: Long,
        winAmount: Long,
        multiplier: Double
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val newBalance = (state.balance + winAmount).coerceAtLeast(0L)

                val earnedXp = if (winAmount > 0) 25 else 5
                val seasonXpEarned = 10

                val (newXp, newLevel) = addXpAndCalculateLevel(state, earnedXp)

                repository.updateUserState(state.copy(
                    balance = newBalance,
                    xp = newXp,
                    level = newLevel,
                    seasonPassXp = state.seasonPassXp + seasonXpEarned
                ))

                if (winAmount > 0L) {
                    recordActivityProgress(earnedAmount = winAmount, casinoWin = winAmount)
                }

                repository.addLog(UpgradeLog(
                    gameMode = "SLOTS",
                    sourceCarName = "Ставка: ${String.format("%,d", bet)}$",
                    status = if (winAmount > 0) "WIN" else "LOSE",
                    chancePercent = multiplier,
                    profitValue = winAmount - bet
                ))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==================== DRAG RACING ENGINE ====================
    private val isDragRaceRunning = java.util.concurrent.atomic.AtomicBoolean(false)
    private val allowedDragOpponentPowers = listOf(
        15_000.0,
        50_000.0,
        120_000.0,
        450_000.0,
        1_500_000.0,
        12_000_000.0,
        55_000_000.0
    )

    fun calculateDragRaceOdds(carPower: Double, opponentPower: Double): Pair<Double, Double> {
        val userRating = ln(1.0 + carPower.coerceAtLeast(1.0) / 10_000.0)
        val oppRating = ln(1.0 + opponentPower.coerceAtLeast(1.0) / 10_000.0)
        val delta = userRating - oppRating
        // Logistic probability capped at [15%, 85%] so no car can ever guarantee 100% wins
        val winChance = (1.0 / (1.0 + kotlin.math.exp(-delta * 1.15))).coerceIn(0.15, 0.85)
        // Fair risk-reward multiplier with ~6% house edge (EV ~0.94 across all matchups)
        val mult = (0.94 / winChance).coerceIn(1.10, 6.20)
        return winChance to mult
    }

    fun performDragRace(
        car: InventoryCar,
        opponentPower: Double,
        betAmount: Long,
        @Suppress("UNUSED_PARAMETER") userTimingScore: Float,
        onFinished: (won: Boolean, timeUser: Double, timeOpponent: Double, prize: Long) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isDragRaceRunning.compareAndSet(false, true)) {
            onError("Заезд уже идёт, дождитесь финиша!")
            return
        }
        viewModelScope.launch {
            try {
                if (betAmount < 0L) {
                    onError("Некорректная ставка!")
                    return@launch
                }
                val safeOppPower = allowedDragOpponentPowers.minByOrNull { kotlin.math.abs(it - opponentPower) }
                    ?: 15_000.0

                // Verify the player actually owns this car from DB instead of trusting UI state
                val ownedCar = repository.getAllCars().find { it.id == car.id }
                if (ownedCar == null) {
                    onError("Автомобиль не найден в гараже!")
                    return@launch
                }

                if (betAmount > 0L) {
                    val rowsAffected = repository.deductBalanceIfSufficient(betAmount)
                    if (rowsAffected == 0) {
                        onError("Недостаточно средств для заезда!")
                        return@launch
                    }
                }
                val state = repository.getOrInitializeUserState()
                val model = GameData.cars.find { it.key == ownedCar.carKey }
                val carBaseVal = model?.basePrice ?: 10000L

                val engineBonus = ownedCar.engineTuningLevel * 0.14
                val nitroBonus = if (ownedCar.nitroInstalled) 0.24 else 0.0
                val bodykitBonus = if (ownedCar.hasBodyKit) 0.12 else 0.0
                val suspBonus = ownedCar.suspensionTuningLevel * 0.07
                // Server-side launch timing factor (ignores untrusted client parameter)
                val timingFactor = 0.94 + Random.nextDouble() * 0.12
                val rawPower = carBaseVal * (1.0 + engineBonus + nitroBonus + bodykitBonus + suspBonus) * timingFactor

                val (winChance, baseMult) = calculateDragRaceOdds(rawPower, safeOppPower)
                val won = Random.nextDouble() < winChance

                // Faction perk boosts NET profit slightly (+5%) while keeping EV strictly < 1.0 (no dupe)
                val netProfitRaw = betAmount.toDouble() * (baseMult - 1.0)
                val apexProfitMult = if (state.factionId == "apex_motorsport") 1.05 else 1.0
                val totalPrizeDouble = betAmount.toDouble() + netProfitRaw * apexProfitMult
                val prize = if (won && betAmount > 0L) {
                    totalPrizeDouble.toLong().coerceIn(0L, Long.MAX_VALUE / 4)
                } else {
                    0L
                }

                // Re-read fresh state before crediting prize so balances never overwrite each other
                val freshState = repository.getOrInitializeUserState()
                val newWins = if (won) freshState.dragRaceWins + 1 else freshState.dragRaceWins
                val newLosses = if (!won) freshState.dragRaceLosses + 1 else freshState.dragRaceLosses
                val earnedXp = if (won) 50 else 10
                val (newXp, newLevel) = addXpAndCalculateLevel(freshState, earnedXp)
                val newBalance = (freshState.balance + prize).coerceAtLeast(0L)

                repository.updateUserState(
                    freshState.copy(
                        balance = newBalance,
                        xp = newXp,
                        level = newLevel,
                        dragRaceWins = newWins,
                        dragRaceLosses = newLosses,
                        seasonPassXp = freshState.seasonPassXp + 20
                    )
                )

                if (won && prize > 0L) {
                    recordActivityProgress(earnedAmount = prize, casinoWin = prize)
                }

                repository.addLog(UpgradeLog(
                    gameMode = "DRAG_RACE",
                    sourceCarName = model?.name ?: ownedCar.carKey,
                    status = if (won) "WIN" else "LOSE",
                    chancePercent = Math.round(winChance * 1000.0) / 10.0,
                    profitValue = if (won) prize - betAmount else -betAmount
                ))

                val avgRating = (ln(1.0 + rawPower / 10_000.0) + ln(1.0 + safeOppPower / 10_000.0)) * 0.5
                val baseTime = (12.2 - avgRating * 0.55).coerceIn(5.8, 13.0)
                val gap = Random.nextDouble(0.05, 0.78)
                val timeUserRaw = if (won) baseTime - gap * 0.5 else baseTime + gap * 0.5
                val timeOppRaw = if (won) baseTime + gap * 0.5 else baseTime - gap * 0.5
                val timeUserFormatted = Math.round(timeUserRaw * 100.0) / 100.0
                val timeOpponentFormatted = Math.round(timeOppRaw * 100.0) / 100.0

                onFinished(won, timeUserFormatted, timeOpponentFormatted, prize)
            } catch (e: Exception) {
                onError("Ошибка гонки: ${e.localizedMessage ?: "неизвестная ошибка"}")
            } finally {
                isDragRaceRunning.set(false)
            }
        }
    }

    // ==================== CRYPTO MINING & STAKING ====================
    fun buyMiningRig(tierKey: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val rig = MiningRigCatalog.findRig(tierKey)
                val cost = rig.costCrypto
                val addedPower = rig.powerPerMin

                if (state.cryptoBalance < cost) {
                    onError("Недостаточно RPCoin для покупки майнера!")
                    return@launch
                }

                val now = System.currentTimeMillis()
                val uncollectedMinutes = if (state.cryptoMiningPower > 0 && state.lastCryptoMiningCollect > 0L) {
                    ((now - state.lastCryptoMiningCollect) / 60000L).coerceIn(0L, MAX_CRYPTO_MINING_MINUTES)
                } else 0L
                val pendingMined = uncollectedMinutes * state.cryptoMiningPower * MICRO_UNITS_PER_RPC

                repository.updateUserState(state.copy(
                    cryptoBalance = state.cryptoBalance - cost + pendingMined,
                    cryptoMiningPower = state.cryptoMiningPower + addedPower,
                    lastCryptoMiningCollect = now
                ))
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка покупки: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun collectMinedCrypto(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (state.cryptoMiningPower <= 0) {
                    onError("У вас нет активных ферм майнинга!")
                    return@launch
                }
                val now = System.currentTimeMillis()
                val elapsedMinutes = ((now - state.lastCryptoMiningCollect) / 60000L).coerceIn(0L, MAX_CRYPTO_MINING_MINUTES)
                if (elapsedMinutes < 1L) {
                    onError("Майнинг приносит монеты каждую минуту!")
                    return@launch
                }
                val baseMined = elapsedMinutes * state.cryptoMiningPower * MICRO_UNITS_PER_RPC
                val mined = if (state.factionId == "crypto_cartel") (baseMined * 1.20).toLong() else baseMined
                repository.updateUserState(state.copy(
                    cryptoBalance = state.cryptoBalance + mined,
                    lastCryptoMiningCollect = now
                ))
                onSuccess(mined)
            } catch (e: Exception) {
                onError("Ошибка сбора: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun stakeCrypto(amount: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (state.stakedCryptoAmount > 0L) {
                    onError("У вас уже есть активный вклад в стекинге! Сначала заберите текущие средства.")
                    return@launch
                }
                if (amount <= 0) {
                    onError("Введите корректное количество!")
                    return@launch
                }
                if (state.cryptoBalance < amount) {
                    onError("Недостаточно RPCoin для стекинга!")
                    return@launch
                }
                repository.updateUserState(state.copy(
                    cryptoBalance = state.cryptoBalance - amount,
                    stakedCryptoAmount = amount,
                    stakedCryptoTimestamp = System.currentTimeMillis()
                ))
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка стекинга: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun unstakeCrypto(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (state.stakedCryptoAmount <= 0) {
                    onError("У вас нет средств в стекинге!")
                    return@launch
                }
                val now = System.currentTimeMillis()
                val elapsedHours = ((now - state.stakedCryptoTimestamp) / 3600000L).coerceAtLeast(0L)
                val bonusPct = (elapsedHours * 0.02).coerceAtMost(0.20)
                val payout = (state.stakedCryptoAmount * (1.0 + bonusPct)).toLong()

                repository.updateUserState(state.copy(
                    cryptoBalance = state.cryptoBalance + payout,
                    stakedCryptoAmount = 0L,
                    stakedCryptoTimestamp = 0L
                ))
                onSuccess(payout)
            } catch (e: Exception) {
                onError("Ошибка забора средств: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    // ==================== SEASON PASS REWARDS ====================
    fun claimSeasonPassTier(
        tierIndex: Int,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val claimedSet = state.seasonPassClaimed.split(",").filter { it.isNotEmpty() }.toMutableSet()
                if (claimedSet.contains(tierIndex.toString())) {
                    onError("Награда этого уровня уже получена!")
                    return@launch
                }

                val requiredXpForTier = (tierIndex + 1) * 30
                if (state.seasonPassXp < requiredXpForTier) {
                    onError("Недостаточно очков Боевого Пропуска!")
                    return@launch
                }

                var rewardCash = 0L
                var rewardCrypto = 0L
                var rewardXp = 0
                var rewardCarKey: String? = null
                var rewardCarName: String? = null

                when (tierIndex) {
                    0 -> rewardCash = 2500L
                    1 -> rewardCrypto = 30L * MICRO_UNITS_PER_RPC
                    2 -> rewardXp = 100
                    3 -> rewardCash = 5000L
                    4 -> rewardCrypto = 60L * MICRO_UNITS_PER_RPC
                    5 -> rewardCash = 12000L
                    6 -> rewardCrypto = 90L * MICRO_UNITS_PER_RPC
                    7 -> rewardXp = 250
                    8 -> rewardCash = 20000L
                    9 -> rewardCrypto = 140L * MICRO_UNITS_PER_RPC
                    10 -> rewardCash = 35000L
                    11 -> rewardCrypto = 200L * MICRO_UNITS_PER_RPC
                    12 -> rewardXp = 450
                    13 -> rewardCash = 60000L
                    14 -> {
                        rewardCarKey = "toyota_camry"
                        rewardCarName = "Toyota Camry XV70"
                    }
                    15 -> rewardCash = 80000L
                    16 -> rewardCrypto = 280L * MICRO_UNITS_PER_RPC
                    17 -> rewardXp = 800
                    18 -> rewardCash = 110000L
                    19 -> rewardCrypto = 360L * MICRO_UNITS_PER_RPC
                    20 -> rewardCash = 150000L
                    21 -> rewardCrypto = 450L * MICRO_UNITS_PER_RPC
                    22 -> rewardCash = 180000L
                    23 -> rewardCrypto = 550L * MICRO_UNITS_PER_RPC
                    24 -> rewardXp = 1500
                    25 -> rewardCash = 220000L
                    26 -> rewardCrypto = 700L * MICRO_UNITS_PER_RPC
                    27 -> rewardCash = 260000L
                    28 -> rewardCrypto = 850L * MICRO_UNITS_PER_RPC
                    29 -> {
                        rewardCash = 350000L
                        rewardCarKey = "bmw_5"
                        rewardCarName = "BMW 5 Series"
                    }
                    else -> rewardCash = 5000L
                }

                claimedSet.add(tierIndex.toString())
                val newClaimedString = claimedSet.joinToString(",")

                val (newXp, newLevel) = addXpAndCalculateLevel(state, rewardXp)

                repository.updateUserState(state.copy(
                    balance = state.balance + rewardCash,
                    cryptoBalance = state.cryptoBalance + rewardCrypto,
                    xp = newXp,
                    level = newLevel,
                    seasonPassClaimed = newClaimedString
                ))

                if (rewardCarKey != null) {
                    val model = GameData.cars.find { it.key == rewardCarKey }
                    val newCar = InventoryCar(
                        carKey = rewardCarKey,
                        customPlate = generateRandomPlate(),
                        purchasePrice = model?.basePrice ?: 0L
                    )
                    repository.insertCar(newCar)
                }

                val msg = when {
                    rewardCarName != null && rewardCash > 0 -> "Авто $rewardCarName + ${String.format("%,d", rewardCash)} $"
                    rewardCarName != null -> "Авто $rewardCarName"
                    rewardCash > 0 -> "${String.format("%,d", rewardCash)} $"
                    rewardCrypto > 0 -> "${String.format("%,d", rewardCrypto / MICRO_UNITS_PER_RPC)} RPC"
                    rewardXp > 0 -> "$rewardXp XP"
                    else -> "Награда получена!"
                }

                onSuccess(msg)
            } catch (e: Exception) {
                onError("Ошибка: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    // ==================== DAILY LOGIN BONUS ====================
    fun claimDailyLoginBonus(
        onSuccess: (streak: Int, cash: Long, crypto: Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val now = System.currentTimeMillis()
                val elapsedHours = (now - state.lastDailyRewardTimestamp) / (1000 * 3600)

                if (elapsedHours < 20 && state.lastDailyRewardTimestamp > 0) {
                    onError("Следующая награда будет доступна через ${20 - elapsedHours} ч.")
                    return@launch
                }

                val streak = if (elapsedHours in 20..48) (state.dailyRewardStreak % 7) + 1 else 1
                var cashReward = 0L
                var cryptoReward = 0L

                var energyReward = 10
                when (streak) {
                    1 -> { cashReward = 500L; energyReward = 5 }
                    2 -> { cashReward = 1200L; energyReward = 10 }
                    3 -> { cryptoReward = 100L * MICRO_UNITS_PER_RPC; energyReward = 15 }
                    4 -> { cashReward = 2500L; energyReward = 20 }
                    5 -> { cryptoReward = 350L * MICRO_UNITS_PER_RPC; energyReward = 25 }
                    6 -> { cashReward = 6000L; cryptoReward = 500L * MICRO_UNITS_PER_RPC; energyReward = 30 }
                    7 -> { cashReward = 12000L; cryptoReward = 1000L * MICRO_UNITS_PER_RPC; energyReward = 50 }
                    else -> { cashReward = 500L; energyReward = 10 }
                }

                val (newXp, newLevel) = addXpAndCalculateLevel(state, streak * 20)
                val maxEnergy = 100 + newLevel * 5
                val newEnergy = (state.energy + energyReward).coerceAtMost(maxEnergy)
                repository.updateUserState(state.copy(
                    balance = state.balance + cashReward,
                    cryptoBalance = state.cryptoBalance + cryptoReward,
                    energy = newEnergy,
                    lastDailyRewardTimestamp = now,
                    dailyRewardStreak = streak,
                    xp = newXp,
                    level = newLevel,
                    seasonPassXp = state.seasonPassXp + 30
                ))

                onSuccess(streak, cashReward, cryptoReward)
            } catch (e: Exception) {
                onError("Ошибка сбора бонуса: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    // ==================== STREET SYNDICATE / CLUBS ====================
    fun createOrUpgradeSyndicate(
        nameInput: String?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()

                if (state.syndicateName == null) {
                    val name = nameInput?.trim()
                    if (name.isNullOrEmpty()) {
                        onError("Введите название синдиката!")
                        return@launch
                    }
                    val cost = SYNDICATE_CREATE_COST
                    if (state.balance < cost) {
                        onError("Создание синдиката стоит ${String.format("%,d", cost)} $!")
                        return@launch
                    }

                    repository.updateUserState(state.copy(
                        balance = state.balance - cost,
                        syndicateName = name,
                        syndicateLevel = 1,
                        syndicateBank = 0L
                    ))
                    onSuccess("Синдикат «$name» успешно создан!")
                } else {
                    val effectiveLevel = getEffectiveSyndicateLevel(state.syndicateLevel)
                    val upgradeCost = getSyndicateUpgradeCost(effectiveLevel)
                    if (effectiveLevel >= MAX_SYNDICATE_LEVEL || upgradeCost == null) {
                        if (state.syndicateLevel > MAX_SYNDICATE_LEVEL) {
                            repository.updateUserState(state.copy(syndicateLevel = MAX_SYNDICATE_LEVEL))
                        }
                        onError("Штаб синдиката уже достиг максимального $MAX_SYNDICATE_LEVEL уровня!")
                        return@launch
                    }
                    if (state.balance < upgradeCost) {
                        onError("Улучшение штаба стоит ${String.format("%,d", upgradeCost)} $!")
                        return@launch
                    }

                    val nextLevel = (effectiveLevel + 1).coerceAtMost(MAX_SYNDICATE_LEVEL)
                    repository.updateUserState(state.copy(
                        balance = state.balance - upgradeCost,
                        syndicateLevel = nextLevel
                    ))
                    onSuccess("Штаб синдиката улучшен до Lvl $nextLevel/$MAX_SYNDICATE_LEVEL!")
                }
            } catch (e: Exception) {
                onError("Ошибка синдиката: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    private fun String?.isNull_or_blank(): Boolean {
        return this == null || this.trim().isEmpty()
    }

    // ==================== DAILY QUESTS ====================
    fun syncDailyQuestResetIfNeeded() {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val now = System.currentTimeMillis()
                val todayKey = DailyQuestEngine.currentDateKey(now)
                if (state.lastQuestDateKey != todayKey) {
                    repository.updateUserState(
                        state.copy(
                            lastQuestDateKey = todayKey,
                            lastQuestsResetTimestamp = now,
                            completedDailyQuests = "",
                            dailyEarnedCash = 0L,
                            dailyCasesOpened = 0,
                            dailyUpgraderStreak = 0
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun claimDailyQuest(
        questId: String,
        onSuccess: (cash: Long, crypto: Long, xp: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val todayKey = DailyQuestEngine.currentDateKey(now)
                var state = repository.getOrInitializeUserState()
                if (state.lastQuestDateKey != todayKey) {
                    state = state.copy(
                        lastQuestDateKey = todayKey,
                        lastQuestsResetTimestamp = now,
                        completedDailyQuests = "",
                        dailyEarnedCash = 0L,
                        dailyCasesOpened = 0,
                        dailyUpgraderStreak = 0
                    )
                }

                val completed = state.completedDailyQuests.split(",").filter { it.isNotEmpty() }.toMutableSet()
                if (completed.contains(questId)) {
                    onError("Квест уже выполнен сегодня!")
                    return@launch
                }

                val def = DailyQuestEngine.findQuest(questId)
                val cash = def?.rewardCash ?: 25_000L
                val crypto = def?.rewardCryptoMicro ?: 0L
                val xp = def?.rewardXp ?: 50

                completed.add(questId)
                val (newXp, newLevel) = addXpAndCalculateLevel(state, xp)

                repository.updateUserState(
                    state.copy(
                        balance = state.balance + cash,
                        cryptoBalance = state.cryptoBalance + crypto,
                        xp = newXp,
                        level = newLevel,
                        seasonPassXp = state.seasonPassXp + 25,
                        completedDailyQuests = completed.joinToString(","),
                        lastQuestDateKey = todayKey
                    )
                )

                onSuccess(cash, crypto, xp)
            } catch (e: Exception) {
                onError("Ошибка квеста: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    // ==================== STATS & RECORDS TRACKING ====================
    fun recordActivityProgress(
        earnedAmount: Long = 0L,
        casinoWin: Long = 0L,
        isUpgraderWin: Boolean? = null,
        isCaseOpened: Boolean = false,
        isUpgradeDone: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val now = System.currentTimeMillis()
                val todayKey = DailyQuestEngine.currentDateKey(now)

                // Daily reset strictly tied to calendar date change
                val needDailyReset = state.lastQuestDateKey != todayKey
                val dailyCash = if (needDailyReset) earnedAmount else (state.dailyEarnedCash + earnedAmount)
                val dailyCases = if (needDailyReset) (if (isCaseOpened) 1 else 0) else (state.dailyCasesOpened + (if (isCaseOpened) 1 else 0))

                val currentStreak = if (isUpgraderWin == true) state.upgraderWinStreak + 1 else if (isUpgraderWin == false) 0 else state.upgraderWinStreak
                val highestStreak = if (currentStreak > state.highestUpgraderStreak) currentStreak else state.highestUpgraderStreak
                val dailyStreak = if (needDailyReset) (if (isUpgraderWin == true) 1 else 0) else (if (isUpgraderWin == true) state.dailyUpgraderStreak + 1 else if (isUpgraderWin == false) 0 else state.dailyUpgraderStreak)

                val newTotalEarned = state.totalEarnedCash + earnedAmount
                val newHighestWin = if (casinoWin > state.highestWin) casinoWin else state.highestWin
                val newTotalUpgrades = state.totalUpgradesDone + (if (isUpgradeDone) 1 else 0)
                val newCasesCount = state.casesOpenedCount + (if (isCaseOpened) 1 else 0)
                val resetTimestamp = if (needDailyReset) now else state.lastQuestsResetTimestamp
                val completedQuestsStr = if (needDailyReset) "" else state.completedDailyQuests

                repository.updateUserState(
                    state.copy(
                        totalEarnedCash = newTotalEarned,
                        dailyEarnedCash = dailyCash,
                        highestWin = newHighestWin,
                        upgraderWinStreak = currentStreak,
                        highestUpgraderStreak = highestStreak,
                        dailyUpgraderStreak = dailyStreak,
                        totalUpgradesDone = newTotalUpgrades,
                        casesOpenedCount = newCasesCount,
                        dailyCasesOpened = dailyCases,
                        lastQuestsResetTimestamp = resetTimestamp,
                        lastQuestDateKey = todayKey,
                        completedDailyQuests = completedQuestsStr
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==================== ACHIEVEMENTS ====================
    fun claimAchievement(
        achId: String,
        rewardCash: Long,
        rewardFrame: String?,
        onSuccess: (Long, String?) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val claimed = state.claimedAchievements.split(",").filter { it.isNotEmpty() }.toMutableSet()
                if (claimed.contains(achId)) {
                    onError("Достижение уже получено!")
                    return@launch
                }

                claimed.add(achId)
                val newClaimedStr = claimed.joinToString(",")
                val (newXp, newLevel) = addXpAndCalculateLevel(state, 100)

                repository.updateUserState(
                    state.copy(
                        balance = state.balance + rewardCash,
                        activeFrame = rewardFrame ?: state.activeFrame,
                        claimedAchievements = newClaimedStr,
                        xp = newXp,
                        level = newLevel
                    )
                )

                onSuccess(rewardCash, rewardFrame)
            } catch (e: Exception) {
                onError("Ошибка забора ачивки: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    // ==================== SEASONAL EVENT REWARDS ====================
    fun claimEventReward(
        eventId: String,
        rewardCash: Long,
        rewardCarKey: String?,
        onSuccess: (Long, String?) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val claimed = state.claimedEventRewards.split(",").filter { it.isNotEmpty() }.toMutableSet()
                if (claimed.contains(eventId)) {
                    onError("Награда ивента уже получена!")
                    return@launch
                }

                claimed.add(eventId)
                val newClaimedStr = claimed.joinToString(",")

                if (rewardCarKey != null) {
                    val carModel = GameData.cars.find { it.key == rewardCarKey }
                    if (carModel != null) {
                        repository.addCar(
                            InventoryCar(
                                carKey = carModel.key,
                                customPlate = generateRandomPlate(),
                                purchasePrice = carModel.basePrice
                            )
                        )
                    }
                }

                val (newXp, newLevel) = addXpAndCalculateLevel(state, 200)
                repository.updateUserState(
                    state.copy(
                        balance = state.balance + rewardCash,
                        claimedEventRewards = newClaimedStr,
                        xp = newXp,
                        level = newLevel
                    )
                )

                onSuccess(rewardCash, rewardCarKey)
            } catch (e: Exception) {
                onError("Ошибка сбора ивент награды: ${e.localizedMessage ?: "ошибка"}")
            }
        }
    }

    // Change Active Frame
    fun setActiveFrame(frameName: String?) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                repository.updateUserState(state.copy(activeFrame = frameName))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==================== PROPERTY UTILITIES & TAXES ====================
    fun hasPendingPropertyUtilityBill(state: UserState, nowMs: Long = System.currentTimeMillis()): Boolean {
        val allPropKeys = getOwnedPropertyKeys(state)
        if (allPropKeys.isEmpty()) return false
        if (state.unpaidPropertyTaxAmount > 0L) return true
        if (state.lastTaxCheckTimestamp <= 0L) return true
        return (nowMs - state.lastTaxCheckTimestamp) >= UTILITY_BILL_INTERVAL_MS
    }

    fun getUtilityNextBillSeconds(state: UserState, nowMs: Long = System.currentTimeMillis()): Long {
        if (state.lastTaxCheckTimestamp <= 0L || state.unpaidPropertyTaxAmount > 0L) return 0L
        val remainingMs = UTILITY_BILL_INTERVAL_MS - (nowMs - state.lastTaxCheckTimestamp)
        return (remainingMs / 1000L).coerceAtLeast(0L)
    }

    fun calculatePropertyUtilityBill(state: UserState): Long {
        val allPropKeys = getOwnedPropertyKeys(state)
        var totalVal = 0L
        for (key in allPropKeys) {
            val prop = GameData.properties.find { it.key == key }
            if (prop != null) totalVal += prop.basePrice
        }

        if (totalVal <= 0L) return 0L
        if (!hasPendingPropertyUtilityBill(state)) return 0L
        // Reasonable utility & tax bill: 0.15% of total property value (min $150, max $50,000)
        return (totalVal * 0.0015).toLong().coerceIn(150L, 50000L)
    }

    fun payPropertyTax(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (getOwnedPropertyKeys(state).isEmpty()) {
                onError("У вас нет недвижимости для оплаты коммунальных услуг!")
                return@launch
            }
            val bill = calculatePropertyUtilityBill(state)
            if (bill <= 0L) {
                onError("Коммунальные услуги уже оплачены!")
                return@launch
            }
            if (state.balance < bill) {
                onError("Недостаточно средств на балансе! Требуется ${String.format("%,d", bill)} $.")
                return@launch
            }

            val nextState = state.copy(
                balance = state.balance - bill,
                propertyTaxWarnings = 0,
                unpaidPropertyTaxAmount = 0L,
                lastTaxCheckTimestamp = System.currentTimeMillis()
            )
            repository.updateUserState(nextState)
            onSuccess(bill)
        }
    }

    fun postponePropertyTax(onSuccess: (String, Boolean) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val bill = calculatePropertyUtilityBill(state)
            if (bill <= 0L) {
                onSuccess("Коммунальные услуги уже оплачены или не начислены.", false)
                return@launch
            }

            val newWarnings = state.propertyTaxWarnings + 1
            if (newWarnings >= 3) {
                // EVICTION! Confiscate primary house!
                val confiscatedKey = state.ownedHouseKey
                val lostHouseName = GameData.properties.find { it.key == confiscatedKey }?.name ?: "Ваше жилье"
                val remainingList = state.ownedLuxuryProperties.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it != confiscatedKey }
                    .distinct()
                val fallbackHouse = remainingList.lastOrNull { key ->
                    GameData.properties.find { it.key == key }?.type == com.example.utils.PropertyType.HOUSE
                }
                val nextState = state.copy(
                    ownedHouseKey = fallbackHouse,
                    ownedLuxuryProperties = remainingList.joinToString(","),
                    propertyTaxWarnings = 0,
                    unpaidPropertyTaxAmount = 0L,
                    lastTaxCheckTimestamp = System.currentTimeMillis()
                )
                repository.updateUserState(nextState)
                onSuccess("🚨 СУДЕБНЫЕ ПРИСТАВЫ: Из-за 3 просрочек коммунальных платежей '$lostHouseName' был изъят государством за долги!", true)
            } else {
                val nextState = state.copy(
                    propertyTaxWarnings = newWarnings,
                    unpaidPropertyTaxAmount = bill,
                    lastTaxCheckTimestamp = System.currentTimeMillis()
                )
                repository.updateUserState(nextState)
                onSuccess("Платеж отложен. Предупреждение $newWarnings/3! Внимание: при 3 предупреждениях имущество изымается!", false)
            }
        }
    }

    // ==================== UNIQUE REAL-TIME LIVE AUCTION (1/1) ====================
    fun startUniqueAuction(item: com.example.utils.AuctionItem, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            val wonSet = state.wonAuctionItems.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (wonSet.contains(item.id)) {
                onError("Этот единственный экземпляр (1/1) уже выкуплен навсегда и снят с аукциона!")
                return@launch
            }

            uniqueAuctionJob?.cancel()

            _selectedUniqueAuctionItem.value = item
            _uniqueAuctionCurrentBid.value = item.startingBid
            val initialBot = listOf("Олигарх_Алексей", "Бизнесмен_Дмитрий", "Шейх_Мухаммед", "Теневой_Магнат").random()
            _uniqueAuctionHighestBidder.value = initialBot
            _uniqueAuctionTimeLeft.value = 30
            _uniqueAuctionIsActive.value = true
            _uniqueAuctionIsUserHighest.value = false
            _uniqueAuctionLogs.value = listOf(
                "🏛️ Аукцион открыт! На торгах лот: ${item.name}",
                "🤖 Стартовая ставка: ${String.format("%,d", item.startingBid)} $ от ${initialBot}"
            )

            uniqueAuctionJob = viewModelScope.launch {
                var ticks = 0
                var botBidsCount = 0
                val maxBotBids = (2..4).random()
                val maxBotPrice = (item.startingBid * 3.5).toLong()
                val botNames = listOf("Шейх_Абдулла", "Олигарх_Виктор", "Теневой_Делец", "Миллионер_Артем", "Магнат_Роман")

                while (_uniqueAuctionTimeLeft.value > 0 && _uniqueAuctionIsActive.value) {
                    kotlinx.coroutines.delay(1000L)
                    _uniqueAuctionTimeLeft.value = _uniqueAuctionTimeLeft.value - 1
                    ticks++

                    // Bots only bid if time left is MORE than 3 seconds, bot count is below limit, and price is under ceiling
                    if (ticks % (2..4).random() == 0 && _uniqueAuctionTimeLeft.value > 3 && botBidsCount < maxBotBids && _uniqueAuctionCurrentBid.value < maxBotPrice) {
                        val current = _uniqueAuctionCurrentBid.value
                        val currentLeader = _uniqueAuctionHighestBidder.value
                        val isUserLeading = _uniqueAuctionIsUserHighest.value

                        if (isUserLeading || (1..100).random() <= 50) {
                            val botName = botNames.filter { it != currentLeader }.random()
                            val raise = (current * listOf(0.05, 0.08, 0.10).random()).toLong().coerceAtLeast(25000L)
                            val newBid = current + raise

                            _uniqueAuctionCurrentBid.value = newBid
                            _uniqueAuctionHighestBidder.value = botName
                            _uniqueAuctionIsUserHighest.value = false
                            botBidsCount++

                            val comments = listOf(
                                "Повышаю! Этот лот должен быть моим!",
                                "Мой капитал перебьет любую цену!",
                                "Ставка принята! Кто даст больше?",
                                "Отличный экземпляр в мою частную коллекцию!"
                            )
                            val newLog = "🤖 ${botName}: ${String.format("%,d", newBid)} $ («${comments.random()}»)"
                            _uniqueAuctionLogs.value = (listOf(newLog) + _uniqueAuctionLogs.value).take(20)
                        }
                    }
                }

                _uniqueAuctionIsActive.value = false
                val winningBid = _uniqueAuctionCurrentBid.value
                val winner = _uniqueAuctionHighestBidder.value

                if (_uniqueAuctionIsUserHighest.value) {
                    val currentState = repository.getOrInitializeUserState()
                    if (currentState.balance < winningBid) {
                        _uniqueAuctionLogs.value = listOf("🚨 Недостаточно средств для выкупа победной ставки!") + _uniqueAuctionLogs.value
                    } else {
                        val updatedWon = if (currentState.wonAuctionItems.isEmpty()) item.id else "${currentState.wonAuctionItems},${item.id}"
                        val updatedState = currentState.copy(
                            balance = currentState.balance - winningBid,
                            wonAuctionItems = updatedWon
                        )
                        repository.updateUserState(updatedState)

                        if (item.carKey != null) {
                            repository.addCar(
                                InventoryCar(
                                    carKey = item.carKey,
                                    customPlate = "1-OF-1",
                                    purchasePrice = winningBid
                                )
                            )
                        }

                        _uniqueAuctionLogs.value = listOf("🏆 ПОБЕДА! Вы выиграли единственную реликвию '${item.name}' за ${String.format("%,d", winningBid)} $!") + _uniqueAuctionLogs.value
                    }
                } else {
                    _uniqueAuctionLogs.value = listOf("🛑 ТОРГИ ЗАВЕРШЕНЫ! Лот забрал $winner за ${String.format("%,d", winningBid)} $!") + _uniqueAuctionLogs.value
                }
            }
        }
    }

    fun placeUniqueAuctionBid(raiseAmount: Long, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = repository.getOrInitializeUserState()
            if (!_uniqueAuctionIsActive.value) {
                onError("Аукцион не активен!")
                return@launch
            }

            val currentBid = _uniqueAuctionCurrentBid.value
            val newBid = currentBid + raiseAmount

            if (state.balance < newBid) {
                onError("Недостаточно средств для этой ставки! Ваш баланс: ${String.format("%,d", state.balance)} $")
                return@launch
            }

            _uniqueAuctionCurrentBid.value = newBid
            _uniqueAuctionHighestBidder.value = state.nickname
            _uniqueAuctionIsUserHighest.value = true

            // Anti-sniping: Cap timer at 4 seconds max when user bids late
            if (_uniqueAuctionTimeLeft.value < 4) {
                _uniqueAuctionTimeLeft.value = 4
            }

            val userLog = "👑 [ВЫ] ${state.nickname} подняли ставку до ${String.format("%,d", newBid)} $!"
            _uniqueAuctionLogs.value = (listOf(userLog) + _uniqueAuctionLogs.value).take(20)
        }
    }

    // ==========================================
    // FORTUNE PRIVATE BANK & DEPOSIT SYSTEM
    // ==========================================

    fun calculatePendingBankInterest(state: UserState): Long {
        if (state.bankDeposit <= 0L || state.lastDepositInterestTimestamp <= 0L) return 0L
        val now = System.currentTimeMillis()
        val elapsedMinutes = ((now - state.lastDepositInterestTimestamp) / 60000L).coerceIn(0L, 1440L)
        if (elapsedMinutes <= 0L) return 0L
        // Balanced 0.05% interest per elapsed minute (~3% per hour), capped at 20% max per day
        val baseRate = 0.0005
        val rate = if (state.factionId == "shadow_bankers") baseRate * 1.25 else baseRate
        val calculated = (state.bankDeposit * rate * elapsedMinutes).toLong()
        val maxDailyCap = (state.bankDeposit * (if (state.factionId == "shadow_bankers") 0.25 else 0.20)).toLong()
        return calculated.coerceAtMost(maxDailyCap)
    }

    fun depositToBank(amount: Long, onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (amount <= 0L) {
                    onError("Сумма должна быть больше 0!")
                    return@launch
                }
                if (state.balance < amount) {
                    onError("Недостаточно наличных средств для депозита!")
                    return@launch
                }

                val pendingInterest = calculatePendingBankInterest(state)
                val newDeposit = state.bankDeposit + amount + pendingInterest
                val newBalance = state.balance - amount

                val updated = state.copy(
                    balance = newBalance,
                    bankDeposit = newDeposit,
                    lastDepositInterestTimestamp = System.currentTimeMillis()
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess(newDeposit)
            } catch (e: Exception) {
                onError("Ошибка депозита: ${e.message}")
            }
        }
    }

    fun withdrawFromBank(amount: Long, onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val pendingInterest = calculatePendingBankInterest(state)
                val totalAvailable = state.bankDeposit + pendingInterest

                if (amount <= 0L) {
                    onError("Сумма должна быть больше 0!")
                    return@launch
                }
                if (totalAvailable < amount) {
                    onError("На банковском счете недостаточно средств!")
                    return@launch
                }

                val newDeposit = (totalAvailable - amount).coerceAtLeast(0L)
                val newBalance = state.balance + amount

                val updated = state.copy(
                    balance = newBalance,
                    bankDeposit = newDeposit,
                    lastDepositInterestTimestamp = System.currentTimeMillis()
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess(newBalance)
            } catch (e: Exception) {
                onError("Ошибка снятия: ${e.message}")
            }
        }
    }

    fun collectBankInterest(onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val pending = calculatePendingBankInterest(state)
                if (pending <= 0L) {
                    onError("Пока нет начисленных процентов! Проценты начисляются каждую минуту (0.05%/мин).")
                    return@launch
                }

                val newDeposit = state.bankDeposit + pending
                val updated = state.copy(
                    bankDeposit = newDeposit,
                    lastDepositInterestTimestamp = System.currentTimeMillis()
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess(pending)
            } catch (e: Exception) {
                onError("Ошибка начисления процентов: ${e.message}")
            }
        }
    }

    fun takeBankLoan(amount: Long, onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val maxLoan = state.level * 150000L
                val currentLoan = state.bankLoan

                if (amount <= 0L) {
                    onError("Сумма займа должна быть больше 0!")
                    return@launch
                }
                if (currentLoan + amount > maxLoan) {
                    onError("Превышен кредитный лимит! Максимальный долг для ${state.level} уровня: ${String.format("%,d", maxLoan)} $")
                    return@launch
                }

                // 15% bank fee added to debt
                val debtToAdd = (amount * 1.15).toLong()
                val updated = state.copy(
                    balance = state.balance + amount,
                    bankLoan = currentLoan + debtToAdd
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess(amount)
            } catch (e: Exception) {
                onError("Ошибка выдачи займа: ${e.message}")
            }
        }
    }

    fun repayBankLoan(amount: Long, onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (state.bankLoan <= 0L) {
                    onError("У вас нет активных кредитных задолженностей!")
                    return@launch
                }
                if (amount <= 0L) {
                    onError("Сумма погашения должна быть больше 0!")
                    return@launch
                }
                if (state.balance < amount) {
                    onError("Недостаточно наличных средств для погашения!")
                    return@launch
                }

                val repayAmount = amount.coerceAtMost(state.bankLoan)
                val updated = state.copy(
                    balance = state.balance - repayAmount,
                    bankLoan = state.bankLoan - repayAmount
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess(repayAmount)
            } catch (e: Exception) {
                onError("Ошибка погашения кредита: ${e.message}")
            }
        }
    }

    // --- Mobile Phones & Phone Numbers System ---

    fun getActivePhoneIncomeMultiplier(): Double {
        val state = userState.value
        var bonus = 0.0
        val activePhone = PhoneCatalog.phones.find { it.key == state.activePhoneKey }
        if (activePhone != null) {
            bonus += activePhone.incomeBonusPercent / 100.0
        }
        val activeNum = ownedPhoneNumbers.value.find { it.isEquipped }
        if (activeNum != null) {
            bonus += activeNum.incomeBonusPercent / 100.0
        }
        return bonus
    }

    private suspend fun computePhoneIncomeMultiplierSuspend(state: UserState): Double {
        var bonus = 0.0
        val activePhone = PhoneCatalog.phones.find { it.key == state.activePhoneKey }
        if (activePhone != null) {
            bonus += activePhone.incomeBonusPercent / 100.0
        }
        val activeNum = repository.getEquippedPhoneNumber()
            ?: ownedPhoneNumbers.value.find { it.isEquipped }
        if (activeNum != null) {
            bonus += activeNum.incomeBonusPercent / 100.0
        }
        return bonus
    }

    fun dismissSimRollResult() {
        lastSimRollResult.value = null
    }

    fun buyPhone(phone: PhoneModel, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                if (state.level < phone.minLevel) {
                    onError("Недостаточный уровень! Требуется ${phone.minLevel} уровень.")
                    return@launch
                }
                val owned = state.ownedPhones.split(",").filter { it.isNotBlank() }.toSet()
                if (owned.contains(phone.key)) {
                    onError("Вы уже приобрели этот телефон!")
                    return@launch
                }
                if (state.balance < phone.price) {
                    onError("Недостаточно средств для покупки телефона! Требуется ${String.format("%,d", phone.price)} $")
                    return@launch
                }

                val newOwned = (owned + phone.key).joinToString(",")
                val nextActive = state.activePhoneKey ?: phone.key
                val updated = state.copy(
                    balance = state.balance - phone.price,
                    ownedPhones = newOwned,
                    activePhoneKey = nextActive
                )
                repository.updateUserState(updated)
                SoundEffects.playCash()
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка покупки: ${e.message}")
            }
        }
    }

    fun selectActivePhone(phoneKey: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val owned = state.ownedPhones.split(",").filter { it.isNotBlank() }
                if (!owned.contains(phoneKey)) {
                    onError("Вы не владеете этой моделью телефона!")
                    return@launch
                }
                val updated = state.copy(activePhoneKey = phoneKey)
                repository.updateUserState(updated)
                SoundEffects.playClick()
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка выбора телефона: ${e.message}")
            }
        }
    }

    fun rollSimCard(tier: SimRollTier, onSuccess: (OwnedPhoneNumber) -> Unit, onError: (String) -> Unit) {
        if (isSimRolling.value) return
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val activePhone = PhoneCatalog.phones.find { it.key == state.activePhoneKey }
                if (activePhone == null) {
                    onError("Сначала приобретите телефон в салоне связи, чтобы установить SIM-карту!")
                    return@launch
                }

                val currentNums = repository.getOwnedPhoneNumbers()
                if (currentNums.size >= activePhone.maxSimSlots) {
                    onError("Слоты SIM-карт заполнены (${currentNums.size}/${activePhone.maxSimSlots})! Продайте лишний номер или купите телефон с большим числом слотов.")
                    return@launch
                }

                val discount = activePhone.luckyDrawDiscountPercent
                val actualCost = (tier.baseCost * (100 - discount) / 100L)
                if (state.balance < actualCost) {
                    onError("Недостаточно средств для выбивания номера! Требуется ${String.format("%,d", actualCost)} $")
                    return@launch
                }

                isSimRolling.value = true
                delay(600)

                val result = PhoneEvaluator.generateSimRoll(tier, discount)
                lastSimRollResult.value = result

                val shouldEquip = currentNums.none { it.isEquipped } || state.activePhoneNumber == null
                val newNumber = OwnedPhoneNumber(
                    rawDigits = result.rawDigits,
                    formattedNumber = result.formattedNumber,
                    patternType = result.patternName,
                    rarity = result.rarity.name,
                    marketPrice = result.marketPrice,
                    incomeBonusPercent = result.incomeBonusPercent,
                    isEquipped = shouldEquip
                )
                val insertedId = repository.insertPhoneNumber(newNumber)
                val finalNumber = newNumber.copy(id = insertedId)

                val updatedState = state.copy(
                    balance = state.balance - actualCost,
                    totalSimRollsCount = state.totalSimRollsCount + 1,
                    activePhoneNumber = if (shouldEquip) result.formattedNumber else state.activePhoneNumber
                )
                repository.updateUserState(updatedState)

                isSimRolling.value = false

                if (result.rarity == NumberRarity.ROYAL || result.rarity == NumberRarity.DIAMOND || result.rarity == NumberRarity.PLATINUM) {
                    SoundEffects.playJackpot()
                } else {
                    SoundEffects.playUpgradeSuccess()
                }

                onSuccess(finalNumber)
            } catch (e: Exception) {
                isSimRolling.value = false
                onError("Ошибка выбивания номера: ${e.message}")
            }
        }
    }

    fun buyShowcaseNumber(showcase: ShowcaseNumber, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val activePhone = PhoneCatalog.phones.find { it.key == state.activePhoneKey }
                if (activePhone == null) {
                    onError("Сначала приобретите телефон в салоне связи!")
                    return@launch
                }

                val currentNums = repository.getOwnedPhoneNumbers()
                if (currentNums.size >= activePhone.maxSimSlots) {
                    onError("Слоты SIM-карт заполнены (${currentNums.size}/${activePhone.maxSimSlots})! Продайте ненужные номера или смените телефон.")
                    return@launch
                }
                if (currentNums.any { it.formattedNumber == showcase.formattedNumber }) {
                    onError("Вы уже владеете этим номером!")
                    return@launch
                }
                if (state.balance < showcase.price) {
                    onError("Недостаточно средств для покупки этого VIP-номера! Требуется ${String.format("%,d", showcase.price)} $")
                    return@launch
                }

                val shouldEquip = currentNums.none { it.isEquipped }
                val newNumber = OwnedPhoneNumber(
                    rawDigits = showcase.rawDigits,
                    formattedNumber = showcase.formattedNumber,
                    patternType = showcase.patternName,
                    rarity = showcase.rarity.name,
                    marketPrice = showcase.price,
                    incomeBonusPercent = showcase.incomeBonusPercent,
                    isEquipped = shouldEquip
                )
                repository.insertPhoneNumber(newNumber)

                val updatedState = state.copy(
                    balance = state.balance - showcase.price,
                    activePhoneNumber = if (shouldEquip) showcase.formattedNumber else state.activePhoneNumber
                )
                repository.updateUserState(updatedState)

                SoundEffects.playCash()
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка покупки VIP-номера: ${e.message}")
            }
        }
    }

    fun sellPhoneNumber(phoneNumberId: Long, onSuccess: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val currentNums = repository.getOwnedPhoneNumbers()
                val target = currentNums.find { it.id == phoneNumberId }
                if (target == null) {
                    onError("Номер не найден в вашей коллекции!")
                    return@launch
                }

                repository.deletePhoneNumber(phoneNumberId)
                val state = repository.getOrInitializeUserState()
                val remaining = currentNums.filter { it.id != phoneNumberId }
                var nextActiveNumber = state.activePhoneNumber

                if (target.isEquipped) {
                    val nextEquipped = remaining.firstOrNull()
                    if (nextEquipped != null) {
                        repository.equipPhoneNumber(nextEquipped.id)
                        nextActiveNumber = nextEquipped.formattedNumber
                    } else {
                        nextActiveNumber = null
                    }
                }

                val refund = target.marketPrice.coerceAtLeast(1_000L)
                val updatedState = state.copy(
                    balance = state.balance + refund,
                    activePhoneNumber = nextActiveNumber
                )
                repository.updateUserState(updatedState)
                if (lastSimRollResult.value?.rawDigits == target.rawDigits) {
                    lastSimRollResult.value = null
                }
                SoundEffects.playCash()
                onSuccess(refund)
            } catch (e: Exception) {
                onError("Ошибка продажи номера: ${e.message}")
            }
        }
    }

    fun equipPhoneNumber(phoneNumberId: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val currentNums = repository.getOwnedPhoneNumbers()
                val target = currentNums.find { it.id == phoneNumberId }
                if (target == null) {
                    onError("Номер не найден!")
                    return@launch
                }

                repository.equipPhoneNumber(phoneNumberId)
                val state = repository.getOrInitializeUserState()
                repository.updateUserState(state.copy(activePhoneNumber = target.formattedNumber))
                SoundEffects.playClick()
                onSuccess()
            } catch (e: Exception) {
                onError("Ошибка смены активного номера: ${e.message}")
            }
        }
    }

    fun answerVipCall(offer: VipCallOffer, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val state = repository.getOrInitializeUserState()
                val newBalance = state.balance + offer.rewardCash
                val newCrypto = state.cryptoBalance + offer.rewardCrypto
                var nextState = state.copy(
                    balance = newBalance,
                    cryptoBalance = newCrypto,
                    energy = (state.energy + offer.rewardEnergy).coerceAtMost(100 + state.level * 5)
                )
                if (offer.rewardXp > 0) {
                    nextState = addXp(offer.rewardXp, nextState)
                }
                repository.updateUserState(nextState)
                _incomingVipCall.value = null

                val rewardMsg = buildString {
                    append("Сделка с '${offer.callerName}' успешно заключена!\n")
                    if (offer.rewardCash > 0) append("💵 Получено: +${String.format("%,d", offer.rewardCash)} $\n")
                    if (offer.rewardCrypto > 0) append("💎 RPC Crypto: +${String.format("%,d", offer.rewardCrypto / 1_000_000L)} RPC\n")
                    if (offer.rewardXp > 0) append("⭐ Опыт: +${offer.rewardXp} XP\n")
                    if (offer.rewardEnergy > 0) append("⚡ Энергия: +${offer.rewardEnergy}")
                }
                SoundEffects.playCash()
                onSuccess(rewardMsg)
            } catch (e: Exception) {
                _incomingVipCall.value = null
            }
        }
    }

    fun declineVipCall(offer: VipCallOffer) {
        _incomingVipCall.value = null
        SoundEffects.playClick()
    }

    // ==================== ATOMIC CASINO PAYOUT HELPER ====================
    private val casinoRoundMutex = Mutex()

    private suspend fun settleCasinoRoundOutcome(
        gameMode: String,
        sourceLabel: String,
        statusLabel: String,
        chanceOrMult: Double,
        payout: Long,
        profitValue: Long,
        xpEarned: Int,
        seasonXpEarned: Int
    ) {
        casinoRoundMutex.withLock {
            try {
                val state = repository.getOrInitializeUserState()
                val now = System.currentTimeMillis()
                val todayKey = DailyQuestEngine.currentDateKey(now)
                val needDailyReset = state.lastQuestDateKey != todayKey
                val (newXp, newLevel) = if (xpEarned > 0) addXpAndCalculateLevel(state, xpEarned) else (state.xp to state.level)
                val newBalance = (state.balance + payout).coerceAtLeast(0L)
                val earnedCash = if (profitValue > 0L) profitValue else 0L
                val newHighestWin = if (payout > state.highestWin && profitValue > 0L) payout else state.highestWin
                val dailyCash = if (needDailyReset) earnedCash else (state.dailyEarnedCash + earnedCash)

                repository.updateUserState(
                    state.copy(
                        balance = newBalance,
                        xp = newXp,
                        level = newLevel,
                        seasonPassXp = state.seasonPassXp + seasonXpEarned,
                        totalEarnedCash = state.totalEarnedCash + earnedCash,
                        dailyEarnedCash = dailyCash,
                        highestWin = newHighestWin,
                        lastQuestsResetTimestamp = if (needDailyReset) now else state.lastQuestsResetTimestamp,
                        lastQuestDateKey = todayKey,
                        completedDailyQuests = if (needDailyReset) "" else state.completedDailyQuests
                    )
                )

                repository.addLog(
                    UpgradeLog(
                        gameMode = gameMode,
                        sourceCarName = sourceLabel,
                        status = statusLabel,
                        chancePercent = chanceOrMult,
                        profitValue = profitValue
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==================== 1. BLACKJACK 21 ENGINE ====================
    private val _blackjackStatus = MutableStateFlow("IDLE") // IDLE, PLAYING, DEALER_TURN, WIN, BLACKJACK, PUSH, LOST
    val blackjackStatus: StateFlow<String> = _blackjackStatus.asStateFlow()

    private val _blackjackPlayerHand = MutableStateFlow<List<CasinoEngine.PlayingCard>>(emptyList())
    val blackjackPlayerHand: StateFlow<List<CasinoEngine.PlayingCard>> = _blackjackPlayerHand.asStateFlow()

    private val _blackjackDealerHand = MutableStateFlow<List<CasinoEngine.PlayingCard>>(emptyList())
    val blackjackDealerHand: StateFlow<List<CasinoEngine.PlayingCard>> = _blackjackDealerHand.asStateFlow()

    private val _blackjackBetAmount = MutableStateFlow(500L)
    val blackjackBetAmount: StateFlow<Long> = _blackjackBetAmount.asStateFlow()

    private val _blackjackPayout = MutableStateFlow(0L)
    val blackjackPayout: StateFlow<Long> = _blackjackPayout.asStateFlow()

    private val _blackjackDealerRevealed = MutableStateFlow(false)
    val blackjackDealerRevealed: StateFlow<Boolean> = _blackjackDealerRevealed.asStateFlow()

    private val _blackjackIsBusy = MutableStateFlow(false)
    val blackjackIsBusy: StateFlow<Boolean> = _blackjackIsBusy.asStateFlow()

    fun setBlackjackBetAmount(amount: Long) {
        if (_blackjackStatus.value == "PLAYING" || _blackjackStatus.value == "DEALER_TURN") return
        _blackjackBetAmount.value = amount.coerceAtLeast(0L)
    }

    fun startBlackjackGame(onError: (String) -> Unit) {
        if (_blackjackIsBusy.value) return
        val curStatus = _blackjackStatus.value
        if (curStatus == "PLAYING" || curStatus == "DEALER_TURN") return

        val bet = _blackjackBetAmount.value
        if (bet <= 0L) {
            onError("Укажите ставку больше 0 $!")
            return
        }

        _blackjackIsBusy.value = true
        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                if (!freshState.hasCasinoLicense && bet > 5000L) {
                    _blackjackIsBusy.value = false
                    onError("Без Лицензии Казино макс. ставка 5,000 $!")
                    return@launch
                }
                val rows = repository.deductBalanceIfSufficient(bet)
                if (rows == 0) {
                    _blackjackIsBusy.value = false
                    onError("Недостаточно средств на балансе!")
                    return@launch
                }

                val pHand = listOf(CasinoEngine.drawRandomCard(), CasinoEngine.drawRandomCard())
                val dHand = listOf(CasinoEngine.drawRandomCard(), CasinoEngine.drawRandomCard())
                _blackjackPlayerHand.value = pHand
                _blackjackDealerHand.value = dHand
                _blackjackPayout.value = 0L

                val (pScore, _) = CasinoEngine.calculateBlackjackHand(pHand)
                val (dScore, _) = CasinoEngine.calculateBlackjackHand(dHand)

                if (pScore == 21) {
                    _blackjackDealerRevealed.value = true
                    if (dScore == 21) {
                        _blackjackStatus.value = "PUSH"
                        _blackjackPayout.value = bet
                        SoundEffects.playClick()
                        settleCasinoRoundOutcome(
                            gameMode = "BLACKJACK",
                            sourceLabel = "Ничья 21:21",
                            statusLabel = "PUSH",
                            chanceOrMult = 1.0,
                            payout = bet,
                            profitValue = 0L,
                            xpEarned = 5,
                            seasonXpEarned = 5
                        )
                    } else {
                        val payout = (bet * 2.5).toLong()
                        _blackjackStatus.value = "BLACKJACK"
                        _blackjackPayout.value = payout
                        SoundEffects.playJackpot()
                        settleCasinoRoundOutcome(
                            gameMode = "BLACKJACK",
                            sourceLabel = "BLACKJACK 21!",
                            statusLabel = "WIN",
                            chanceOrMult = 2.5,
                            payout = payout,
                            profitValue = payout - bet,
                            xpEarned = 30,
                            seasonXpEarned = 15
                        )
                    }
                    _blackjackIsBusy.value = false
                } else {
                    _blackjackDealerRevealed.value = false
                    _blackjackStatus.value = "PLAYING"
                    SoundEffects.playBet()
                    _blackjackIsBusy.value = false
                }
            } catch (e: Exception) {
                _blackjackIsBusy.value = false
                onError("Ошибка запуска раунда")
            }
        }
    }

    fun hitBlackjack() {
        if (_blackjackIsBusy.value || _blackjackStatus.value != "PLAYING") return
        _blackjackIsBusy.value = true
        val nextHand = _blackjackPlayerHand.value + CasinoEngine.drawRandomCard()
        _blackjackPlayerHand.value = nextHand
        val (pScore, _) = CasinoEngine.calculateBlackjackHand(nextHand)
        val bet = _blackjackBetAmount.value

        if (pScore > 21) {
            _blackjackDealerRevealed.value = true
            _blackjackStatus.value = "LOST"
            _blackjackPayout.value = 0L
            SoundEffects.playUpgradeFail()
            viewModelScope.launch {
                settleCasinoRoundOutcome(
                    gameMode = "BLACKJACK",
                    sourceLabel = "Перебор ($pScore)",
                    statusLabel = "LOSE",
                    chanceOrMult = 0.0,
                    payout = 0L,
                    profitValue = -bet,
                    xpEarned = 3,
                    seasonXpEarned = 5
                )
                _blackjackIsBusy.value = false
            }
        } else if (pScore == 21) {
            SoundEffects.playTick()
            runBlackjackDealerTurnLocked()
        } else {
            SoundEffects.playTick()
            _blackjackIsBusy.value = false
        }
    }

    fun doubleBlackjack(onError: (String) -> Unit) {
        if (_blackjackIsBusy.value || _blackjackStatus.value != "PLAYING") return
        if (_blackjackPlayerHand.value.size != 2) return
        val baseBet = _blackjackBetAmount.value

        _blackjackIsBusy.value = true
        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                if (!freshState.hasCasinoLicense && baseBet * 2L > 5000L) {
                    _blackjackIsBusy.value = false
                    onError("Без Лицензии Казино макс. ставка 5,000 $!")
                    return@launch
                }
                val rows = repository.deductBalanceIfSufficient(baseBet)
                if (rows == 0) {
                    _blackjackIsBusy.value = false
                    onError("Недостаточно средств для удвоения!")
                    return@launch
                }

                val doubledBet = baseBet * 2L
                _blackjackBetAmount.value = doubledBet
                val nextHand = _blackjackPlayerHand.value + CasinoEngine.drawRandomCard()
                _blackjackPlayerHand.value = nextHand
                val (pScore, _) = CasinoEngine.calculateBlackjackHand(nextHand)

                if (pScore > 21) {
                    _blackjackDealerRevealed.value = true
                    _blackjackStatus.value = "LOST"
                    _blackjackPayout.value = 0L
                    SoundEffects.playUpgradeFail()
                    settleCasinoRoundOutcome(
                        gameMode = "BLACKJACK",
                        sourceLabel = "Удвоение • Перебор ($pScore)",
                        statusLabel = "LOSE",
                        chanceOrMult = 0.0,
                        payout = 0L,
                        profitValue = -doubledBet,
                        xpEarned = 4,
                        seasonXpEarned = 6
                    )
                    _blackjackIsBusy.value = false
                } else {
                    SoundEffects.playBet()
                    executeBlackjackDealerTurn()
                }
            } catch (e: Exception) {
                _blackjackIsBusy.value = false
                onError("Ошибка удвоения ставки")
            }
        }
    }

    fun standBlackjack() {
        if (_blackjackIsBusy.value || _blackjackStatus.value != "PLAYING") return
        _blackjackIsBusy.value = true
        runBlackjackDealerTurnLocked()
    }

    private fun runBlackjackDealerTurnLocked() {
        viewModelScope.launch {
            executeBlackjackDealerTurn()
        }
    }

    private suspend fun executeBlackjackDealerTurn() {
        try {
            _blackjackStatus.value = "DEALER_TURN"
            _blackjackDealerRevealed.value = true
            SoundEffects.playClick()

            var dHand = _blackjackDealerHand.value
            while (CasinoEngine.calculateBlackjackHand(dHand).first < 17) {
                delay(420L)
                dHand = dHand + CasinoEngine.drawRandomCard()
                _blackjackDealerHand.value = dHand
                SoundEffects.playTick()
            }

            delay(220L)
            val (pScore, _) = CasinoEngine.calculateBlackjackHand(_blackjackPlayerHand.value)
            val (dScore, _) = CasinoEngine.calculateBlackjackHand(dHand)
            val bet = _blackjackBetAmount.value

            when {
                dScore > 21 || pScore > dScore -> {
                    val payout = bet * 2L
                    _blackjackStatus.value = "WIN"
                    _blackjackPayout.value = payout
                    SoundEffects.playWin()
                    settleCasinoRoundOutcome(
                        gameMode = "BLACKJACK",
                        sourceLabel = "Счёт $pScore : $dScore",
                        statusLabel = "WIN",
                        chanceOrMult = 2.0,
                        payout = payout,
                        profitValue = payout - bet,
                        xpEarned = 20,
                        seasonXpEarned = 10
                    )
                }
                pScore == dScore -> {
                    _blackjackStatus.value = "PUSH"
                    _blackjackPayout.value = bet
                    SoundEffects.playClick()
                    settleCasinoRoundOutcome(
                        gameMode = "BLACKJACK",
                        sourceLabel = "Ничья $pScore : $dScore",
                        statusLabel = "PUSH",
                        chanceOrMult = 1.0,
                        payout = bet,
                        profitValue = 0L,
                        xpEarned = 5,
                        seasonXpEarned = 5
                    )
                }
                else -> {
                    _blackjackStatus.value = "LOST"
                    _blackjackPayout.value = 0L
                    SoundEffects.playUpgradeFail()
                    settleCasinoRoundOutcome(
                        gameMode = "BLACKJACK",
                        sourceLabel = "Счёт $pScore : $dScore",
                        statusLabel = "LOSE",
                        chanceOrMult = 0.0,
                        payout = 0L,
                        profitValue = -bet,
                        xpEarned = 3,
                        seasonXpEarned = 5
                    )
                }
            }
        } finally {
            _blackjackIsBusy.value = false
        }
    }

    // ==================== 2. EUROPEAN ROULETTE ENGINE ====================
    private val _rouletteStatus = MutableStateFlow("IDLE") // IDLE, SPINNING, RESULT
    val rouletteStatus: StateFlow<String> = _rouletteStatus.asStateFlow()

    private val _rouletteBetAmount = MutableStateFlow(500L)
    val rouletteBetAmount: StateFlow<Long> = _rouletteBetAmount.asStateFlow()

    private val _rouletteBetType = MutableStateFlow(CasinoEngine.RouletteBetType.RED)
    val rouletteBetType: StateFlow<CasinoEngine.RouletteBetType> = _rouletteBetType.asStateFlow()

    private val _rouletteChosenNumber = MutableStateFlow(7)
    val rouletteChosenNumber: StateFlow<Int> = _rouletteChosenNumber.asStateFlow()

    private val _rouletteLastResult = MutableStateFlow<CasinoEngine.RouletteSpinResult?>(null)
    val rouletteLastResult: StateFlow<CasinoEngine.RouletteSpinResult?> = _rouletteLastResult.asStateFlow()

    private val _rouletteHistory = MutableStateFlow<List<Int>>(emptyList())
    val rouletteHistory: StateFlow<List<Int>> = _rouletteHistory.asStateFlow()

    fun setRouletteBetAmount(amount: Long) {
        if (_rouletteStatus.value == "SPINNING") return
        _rouletteBetAmount.value = amount.coerceAtLeast(0L)
    }

    fun setRouletteBetType(type: CasinoEngine.RouletteBetType) {
        if (_rouletteStatus.value == "SPINNING") return
        _rouletteBetType.value = type
    }

    fun setRouletteChosenNumber(number: Int) {
        if (_rouletteStatus.value == "SPINNING") return
        _rouletteChosenNumber.value = number.coerceIn(0, 36)
    }

    fun spinRoulette(onError: (String) -> Unit) {
        if (_rouletteStatus.value == "SPINNING") return
        val bet = _rouletteBetAmount.value
        if (bet <= 0L) {
            onError("Укажите ставку больше 0 $!")
            return
        }
        val betType = _rouletteBetType.value
        val chosenNumber = _rouletteChosenNumber.value
        _rouletteStatus.value = "SPINNING"

        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                if (!freshState.hasCasinoLicense && bet > 5000L) {
                    _rouletteStatus.value = "IDLE"
                    onError("Без Лицензии Казино макс. ставка 5,000 $!")
                    return@launch
                }
                val rows = repository.deductBalanceIfSufficient(bet)
                if (rows == 0) {
                    _rouletteStatus.value = "IDLE"
                    onError("Недостаточно средств!")
                    return@launch
                }

                val result = CasinoEngine.resolveRouletteSpin(bet, betType, chosenNumber)
                _rouletteLastResult.value = result
                SoundEffects.playBet()

                delay(3350L)

                _rouletteHistory.value = (listOf(result.winningNumber) + _rouletteHistory.value).take(10)
                _rouletteStatus.value = "RESULT"

                if (result.isWin) {
                    if (result.multiplier >= 30.0) {
                        SoundEffects.playJackpot()
                    } else {
                        SoundEffects.playWin()
                    }
                } else {
                    SoundEffects.playUpgradeFail()
                }

                val label = if (betType == CasinoEngine.RouletteBetType.EXACT_NUMBER) {
                    "Число $chosenNumber -> вып. ${result.winningNumber}"
                } else {
                    "${betType.title} -> вып. ${result.winningNumber}"
                }
                settleCasinoRoundOutcome(
                    gameMode = "ROULETTE",
                    sourceLabel = label,
                    statusLabel = if (result.isWin) "WIN" else "LOSE",
                    chanceOrMult = if (result.isWin) result.multiplier else 0.0,
                    payout = result.payout,
                    profitValue = result.payout - bet,
                    xpEarned = if (result.isWin) 25 else 4,
                    seasonXpEarned = 10
                )
            } catch (e: Exception) {
                _rouletteStatus.value = "IDLE"
                onError("Ошибка запуска рулетки")
            }
        }
    }

    // ==================== 3. HI-LO STREAK ENGINE ====================
    private val _hiloStatus = MutableStateFlow("IDLE") // IDLE, PLAYING, WIN, LOST
    val hiloStatus: StateFlow<String> = _hiloStatus.asStateFlow()

    private val _hiloBetAmount = MutableStateFlow(500L)
    val hiloBetAmount: StateFlow<Long> = _hiloBetAmount.asStateFlow()

    private val _hiloCurrentCard = MutableStateFlow<CasinoEngine.PlayingCard?>(null)
    val hiloCurrentCard: StateFlow<CasinoEngine.PlayingCard?> = _hiloCurrentCard.asStateFlow()

    private val _hiloHistory = MutableStateFlow<List<CasinoEngine.PlayingCard>>(emptyList())
    val hiloHistory: StateFlow<List<CasinoEngine.PlayingCard>> = _hiloHistory.asStateFlow()

    private val _hiloStreak = MutableStateFlow(0)
    val hiloStreak: StateFlow<Int> = _hiloStreak.asStateFlow()

    private val _hiloMultiplier = MutableStateFlow(1.0)
    val hiloMultiplier: StateFlow<Double> = _hiloMultiplier.asStateFlow()

    private val _hiloSkipsLeft = MutableStateFlow(2)
    val hiloSkipsLeft: StateFlow<Int> = _hiloSkipsLeft.asStateFlow()

    private val _hiloLastPayout = MutableStateFlow(0L)
    val hiloLastPayout: StateFlow<Long> = _hiloLastPayout.asStateFlow()

    private val _hiloIsBusy = MutableStateFlow(false)
    val hiloIsBusy: StateFlow<Boolean> = _hiloIsBusy.asStateFlow()

    fun setHiLoBetAmount(amount: Long) {
        if (_hiloStatus.value == "PLAYING") return
        _hiloBetAmount.value = amount.coerceAtLeast(0L)
    }

    fun startHiLoGame(onError: (String) -> Unit) {
        if (_hiloIsBusy.value || _hiloStatus.value == "PLAYING") return
        val bet = _hiloBetAmount.value
        if (bet <= 0L) {
            onError("Укажите ставку больше 0 $!")
            return
        }

        _hiloIsBusy.value = true
        viewModelScope.launch {
            try {
                val freshState = repository.getOrInitializeUserState()
                if (!freshState.hasCasinoLicense && bet > 5000L) {
                    _hiloIsBusy.value = false
                    onError("Без Лицензии Казино макс. ставка 5,000 $!")
                    return@launch
                }
                val rows = repository.deductBalanceIfSufficient(bet)
                if (rows == 0) {
                    _hiloIsBusy.value = false
                    onError("Недостаточно средств!")
                    return@launch
                }

                val firstCard = CasinoEngine.drawRandomCard()
                _hiloCurrentCard.value = firstCard
                _hiloHistory.value = listOf(firstCard)
                _hiloStreak.value = 0
                _hiloMultiplier.value = 1.0
                _hiloSkipsLeft.value = 2
                _hiloLastPayout.value = 0L
                _hiloStatus.value = "PLAYING"
                SoundEffects.playBet()
                _hiloIsBusy.value = false
            } catch (e: Exception) {
                _hiloIsBusy.value = false
                onError("Ошибка запуска Hi-Lo")
            }
        }
    }

    fun pickHiLo(choice: String) {
        if (_hiloIsBusy.value || _hiloStatus.value != "PLAYING") return
        val current = _hiloCurrentCard.value ?: return
        val option = CasinoEngine.calculateHiLoOption(current.rank, choice)
        if (!option.enabled) return

        _hiloIsBusy.value = true
        val nextCard = CasinoEngine.drawRandomCard()
        val won = CasinoEngine.isHiLoChoiceWin(current.rank, nextCard.rank, choice)
        _hiloCurrentCard.value = nextCard
        _hiloHistory.value = (_hiloHistory.value + nextCard).takeLast(7)

        if (won) {
            _hiloStreak.value = _hiloStreak.value + 1
            _hiloMultiplier.value = (_hiloMultiplier.value * option.multiplier).coerceAtMost(500.0)
            SoundEffects.playUpgradeSuccess()
            _hiloIsBusy.value = false
        } else {
            val bet = _hiloBetAmount.value
            val streakReached = _hiloStreak.value
            _hiloStatus.value = "LOST"
            _hiloLastPayout.value = 0L
            SoundEffects.playUpgradeFail()
            viewModelScope.launch {
                settleCasinoRoundOutcome(
                    gameMode = "HILO",
                    sourceLabel = "Серия $streakReached • ${current.rankLabel} -> ${nextCard.rankLabel}",
                    statusLabel = "LOSE",
                    chanceOrMult = 0.0,
                    payout = 0L,
                    profitValue = -bet,
                    xpEarned = 3,
                    seasonXpEarned = 5
                )
                _hiloIsBusy.value = false
            }
        }
    }

    fun skipHiLoCard() {
        if (_hiloIsBusy.value || _hiloStatus.value != "PLAYING" || _hiloSkipsLeft.value <= 0) return
        _hiloSkipsLeft.value = _hiloSkipsLeft.value - 1
        val nextCard = CasinoEngine.drawRandomCard()
        _hiloCurrentCard.value = nextCard
        _hiloHistory.value = (_hiloHistory.value + nextCard).takeLast(7)
        SoundEffects.playClick()
    }

    fun cashoutHiLo() {
        if (_hiloIsBusy.value || _hiloStatus.value != "PLAYING" || _hiloStreak.value <= 0) return
        _hiloIsBusy.value = true
        val bet = _hiloBetAmount.value
        val mult = _hiloMultiplier.value
        val streak = _hiloStreak.value
        val payout = (bet * mult).toLong().coerceAtLeast(1L)

        _hiloLastPayout.value = payout
        _hiloStatus.value = "WIN"
        SoundEffects.playWin()

        viewModelScope.launch {
            settleCasinoRoundOutcome(
                gameMode = "HILO",
                sourceLabel = "Серия $streak • x${String.format("%.2f", mult)}",
                statusLabel = "WIN",
                chanceOrMult = mult,
                payout = payout,
                profitValue = payout - bet,
                xpEarned = (12 + streak * 4).coerceAtMost(50),
                seasonXpEarned = 10
            )
            _hiloIsBusy.value = false
        }
    }
}

val availableWatches = listOf(
    // Классика и старт (10K – 150K)
    WatchModel("casio", "Casio Vintage Slate", "⌚", 10000L, 0.05f, "+5% к доходам. Стильная японская классика."),
    WatchModel("seiko_presage", "Seiko Presage Cocktail Time", "🍸", 18000L, 0.06f, "+6% к доходам. Изящный японский гильошированный циферблат."),
    WatchModel("tissot_prx", "Tissot PRX Powermatic", "⏱️", 28000L, 0.08f, "+8% к доходам. Швейцарская точность с интегрированным браслетом."),
    WatchModel("hamilton_ventura", "Hamilton Ventura Skeleton", "🔺", 42000L, 0.09f, "+9% к доходам. Культовый асимметричный корпус со скелетоном."),
    WatchModel("apple_watch", "Apple Watch Ultra", "🍏", 55000L, 0.10f, "+10% к доходам. Спортивный титановый корпус."),
    WatchModel("longines_master", "Longines Master Moonphase", "🌘", 78000L, 0.12f, "+12% к доходам. Элегантный лунный календарь из Сент-Имье."),
    WatchModel("tag_heuer_monaco", "TAG Heuer Monaco Gulf", "🏁", 105000L, 0.13f, "+13% к доходам. Квадратный хронограф легенд автоспорта."),
    WatchModel("omega_speedmaster", "Omega Speedmaster Moonwatch", "🌙", 135000L, 0.15f, "+15% к доходам. Легендарный хронограф с историей."),

    // Премиум и бизнес (180K – 1.5M)
    WatchModel("tudor_black_bay", "Tudor Black Bay 58 Bronze", "🥉", 180000L, 0.16f, "+16% к доходам. Живая патина бронзового дайверского корпуса."),
    WatchModel("breitling_navitimer", "Breitling Navitimer B01", "✈️", 230000L, 0.18f, "+18% к доходам. Легендарная авиационная логарифмическая линейка."),
    WatchModel("rolex", "Rolex Submariner", "👑", 280000L, 0.20f, "+20% к доходам. Классический дайверский статус."),
    WatchModel("cartier_santos", "Cartier Santos Gold", "✨", 360000L, 0.22f, "+22% к доходам. Ювелирная классика из жёлтого золота 18 карат."),
    WatchModel("panerai_luminor", "Panerai Luminor Marina Carbotech", "🌊", 440000L, 0.24f, "+24% к доходам. Итальянский морской характер и сверхпрочный карбон."),
    WatchModel("iwc_big_pilot", "IWC Big Pilot Perpetual", "🧭", 560000L, 0.26f, "+26% к доходам. Вечный календарь в крупном авиаторском корпусе."),
    WatchModel("ap_royal_oak", "Audemars Piguet Royal Oak", "💠", 720000L, 0.28f, "+28% к доходам. Восьмиугольный безель и тонкая ручная отделка."),
    WatchModel("rolex_daytona_panda", "Rolex Cosmograph Daytona Panda", "🐼", 950000L, 0.30f, "+30% к доходам. Самый желанный стальной хронограф современности."),
    WatchModel("rolex_daydate_meteorite", "Rolex Day-Date Platinum Meteorite", "☄️", 1250000L, 0.33f, "+33% к доходам. Платина 950 и циферблат из метеорита Гибеон."),
    WatchModel("patek", "Patek Philippe Nautilus", "⚓", 1500000L, 0.35f, "+35% к доходам. Редкий коллекционный хронограф."),

    // Высшее часовое искусство (2.1M – 25M)
    WatchModel("patek_aquanaut", "Patek Philippe Aquanaut Travel Time", "🌍", 2100000L, 0.37f, "+37% к доходам. Спортивный шедевр с двойным часовым поясом."),
    WatchModel("hublot_big_bang_sapphire", "Hublot Big Bang Unico Sapphire", "🧊", 2600000L, 0.39f, "+39% к доходам. Полностью прозрачный корпус из искусственного сапфира."),
    WatchModel("vacheron_overseas", "Vacheron Constantin Tourbillon", "⚜️", 3200000L, 0.42f, "+42% к доходам. Высокое часовое искусство Женевы."),
    WatchModel("blancpain_fifty_fathoms", "Blancpain Fifty Fathoms Tourbillon", "🔱", 4100000L, 0.44f, "+44% к доходам. Морская легенда с парящим турбийоном."),
    WatchModel("jlc_gyrotourbillon", "Jaeger-LeCoultre Reverso Gyrotourbillon", "🌀", 5200000L, 0.47f, "+47% к доходам. Двусторонний шедевр со сферическим турбийоном."),
    WatchModel("rm", "Richard Mille Carbon", "🚀", 6500000L, 0.50f, "+50% к доходам. Сверхлегкий карбоновый корпус."),
    WatchModel("breguet_classique", "Breguet Classique Grande Complication", "🎻", 8800000L, 0.54f, "+54% к доходам. Ручная гравировка и двойной турбийон."),
    WatchModel("alange_zeitwerk", "A. Lange & Söhne Zeitwerk Minute Repeater", "🔔", 11500000L, 0.58f, "+58% к доходам. Немецкое совершенство с акустическим боем."),
    WatchModel("ap_royal_oak_concept", "AP Royal Oak Concept Tourbillon", "🦾", 15000000L, 0.62f, "+62% к доходам. Авангардная титановая архитектура механизма."),
    WatchModel("rm_11_03_mclaren", "Richard Mille RM 11-03 McLaren", "🏎️", 19500000L, 0.66f, "+66% к доходам. Карбоновый хронограф из мира гиперкаров."),
    WatchModel("patek_5270p", "Patek Philippe Grand Complications 5270P", "👑", 25000000L, 0.70f, "+70% к доходам. Вечный календарь с хронографом в платине."),

    // Ультра-эксклюзив и шедевры коллекций (35M – 450M)
    WatchModel("rm_50_03_tourbillon", "Richard Mille RM 50-03 Tourbillon", "⚡", 35000000L, 0.75f, "+75% к доходам. Сверхпрочный корпус из графенового композита."),
    WatchModel("jacob_bugatti_chiron", "Jacob & Co. Bugatti Chiron Tourbillon", "🔥", 48000000L, 0.80f, "+80% к доходам. Работающий миниатюрный блок цилиндров W16 внутри часов."),
    WatchModel("rm_56_02_sapphire", "Richard Mille RM 56-02 Sapphire", "💎", 68000000L, 0.86f, "+86% к доходам. Монолитная архитектура на стальных тросах в сапфире."),
    WatchModel("jacob_astronomia", "Jacob & Co. Astronomia Solar Imperial", "🪐", 95000000L, 0.92f, "+92% к доходам. Вращающаяся планетная система из сапфиров и бриллиантов."),
    WatchModel("patek_grandmaster_chime", "Patek Philippe Grandmaster Chime", "🏆", 150000000L, 1.00f, "+100% к доходам. Двусторонний шедевр с двадцатью усложнениями."),
    WatchModel("jacob_billionaire_emerald", "Jacob & Co. Billionaire Emerald", "💚", 260000000L, 1.12f, "+112% к доходам. Инкрустация редкими колумбийскими изумрудами 189 карат."),
    WatchModel("graff_hallucination", "Graff Diamonds Hallucination", "🌈", 450000000L, 1.25f, "+125% к доходам. Абсолютный бриллиантовый уникум стоимостью с дворец.")
)

data class CityNewsItem(
    val id: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val level: Int,
    val balance: Long,
    val isBot: Boolean,
    val activeEffect: String? = null
)

data class AuctionPlate(
    val plateName: String,
    val currentBid: Long,
    val highestBidder: String,
    val secondsLeft: Int,
    val isActive: Boolean
)

data class WatchModel(
    val key: String,
    val name: String,
    val emoji: String,
    val price: Long,
    val multiplierBonus: Float,
    val desc: String
)

data class PromoReward(
    val cash: Long = 0,
    val cryptoMicro: Long = 0,
    val energy: Int = 0,
    val xp: Int = 0,
    val levelBoost: Int = 0,
    val prestigeSet: Int? = null,
    val unlockAllLicenses: Boolean = false,
    val grantsAdminPack: Boolean = false,
    val carKey: String? = null,
    val carName: String? = null,
    val customNote: String? = null
)

data class RebirthTransition(
    val oldEpochName: String,
    val newEpochName: String,
    val isReady: Boolean = false
)
