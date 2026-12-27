package com.example

import com.example.data.OwnedBusiness
import com.example.data.UserState
import com.example.ui.GameViewModel
import com.example.ui.availableWatches
import com.example.ui.components.CarBrand
import com.example.ui.components.PhoneBrandType
import com.example.ui.components.detectCarBrand
import com.example.ui.components.detectPhoneBrand
import com.example.utils.CryptoEngine
import com.example.utils.DailyQuestEngine
import com.example.utils.GameData
import com.example.utils.MiningRigCatalog
import com.example.utils.PhoneCatalog
import com.example.utils.ProfileCosmeticsCatalog
import com.example.utils.SeasonEngine
import com.example.utils.SeasonType
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allCarsMapCleanlyToKnownBrands() {
        for (car in GameData.cars) {
            val brand = detectCarBrand(car.key)
            if (car.key == "cyber_truck_2077") {
                assertEquals(CarBrand.OTHER, brand)
            } else {
                assertTrue("Car ${car.key} mapped to OTHER", brand != CarBrand.OTHER)
            }
        }
        assertEquals(CarBrand.KOENIGSEGG, detectCarBrand("koenigsegg_jesko"))
        assertEquals(CarBrand.BUGATTI, detectCarBrand("bugatti_bolide"))
        assertEquals(CarBrand.BUGATTI, detectCarBrand("bugatti_tourbillon"))
        assertEquals(CarBrand.LADA, detectCarBrand("zhiguli"))
    }

    @Test
    fun allPhonesMapCleanlyToKnownBrands() {
        for (phone in PhoneCatalog.phones) {
            val brand = detectPhoneBrand(phone.brand, phone.key)
            assertTrue("Phone ${phone.key} (${phone.brand}) mapped to OTHER", brand != PhoneBrandType.OTHER)
        }
    }

    @Test
    fun allCatalogKeysAreUniqueAndNonEmpty() {
        assertTrue(GameData.cars.size >= 65)
        assertTrue(PhoneCatalog.phones.size >= 25)
        assertTrue(PhoneCatalog.showcaseNumbers.size >= 10)
        assertTrue(GameData.properties.size >= 25)
        assertTrue(GameData.businesses.size >= 15)
        assertTrue(GameData.uniqueAuctionItems.size >= 10)
        assertTrue(CryptoEngine.NFT_TEMPLATES.size >= 10)
        assertTrue(availableWatches.size >= 9)
        assertEquals(18, GameData.jobs.size)
        assertTrue(ProfileCosmeticsCatalog.frames.size >= 9)
        assertTrue(ProfileCosmeticsCatalog.nickEffects.size >= 8)
        assertTrue(ProfileCosmeticsCatalog.bannerThemes.size >= 6)

        assertEquals(GameData.jobs.size, GameData.jobs.map { it.key }.distinct().size)
        assertEquals(GameData.cars.size, GameData.cars.map { it.key }.distinct().size)
        assertEquals(GameData.properties.size, GameData.properties.map { it.key }.distinct().size)
        assertEquals(GameData.businesses.size, GameData.businesses.map { it.key }.distinct().size)
        assertEquals(GameData.uniqueAuctionItems.size, GameData.uniqueAuctionItems.map { it.id }.distinct().size)
        assertEquals(PhoneCatalog.phones.size, PhoneCatalog.phones.map { it.key }.distinct().size)
        assertEquals(PhoneCatalog.showcaseNumbers.size, PhoneCatalog.showcaseNumbers.map { it.formattedNumber }.distinct().size)
        assertEquals(CryptoEngine.NFT_TEMPLATES.size, CryptoEngine.NFT_TEMPLATES.map { it.key }.distinct().size)
        assertEquals(availableWatches.size, availableWatches.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.frames.size, ProfileCosmeticsCatalog.frames.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.nickEffects.size, ProfileCosmeticsCatalog.nickEffects.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.bannerThemes.size, ProfileCosmeticsCatalog.bannerThemes.map { it.key }.distinct().size)
    }

    @Test
    fun profileCosmeticsUnlockRulesWorkCorrectly() {
        val novice = UserState(level = 1, prestigeLevel = 0)
        assertTrue(ProfileCosmeticsCatalog.isUnlocked(1, 0, novice))
        assertFalse(ProfileCosmeticsCatalog.isUnlocked(3, 0, novice))
        assertFalse(ProfileCosmeticsCatalog.isUnlocked(1, 1, novice))

        val midPlayer = UserState(level = 10, prestigeLevel = 0)
        assertTrue(ProfileCosmeticsCatalog.isUnlocked(10, 0, midPlayer))
        assertFalse(ProfileCosmeticsCatalog.isUnlocked(1, 1, midPlayer))

        val prestigeTwo = UserState(level = 5, prestigeLevel = 2)
        assertTrue(ProfileCosmeticsCatalog.isUnlocked(1, 2, prestigeTwo))
        assertFalse(ProfileCosmeticsCatalog.isUnlocked(1, 3, prestigeTwo))
    }

    @Test
    fun businessProfitUsesCatalogRateAndEnforcesFourHourCap() {
        val lastBiz = GameData.businesses.last()
        val nowMs = 1_000_000_000L
        val twelveHoursMs = 12 * 60 * 60_000L

        val staleDbBusiness = OwnedBusiness(
            id = 1,
            businessKey = lastBiz.key,
            name = lastBiz.name,
            category = lastBiz.category,
            purchasePrice = lastBiz.basePrice,
            incomePerMinute = 999_999_999L, // stale hyperinflated value from older save
            purchasedAt = nowMs - twelveHoursMs,
            lastCollectedAt = nowMs - twelveHoursMs
        )

        val state = UserState(syndicateLevel = 10, permanentMultiplier = 1.0f)
        val summary = GameViewModel.calculatePendingBusinessProfit(
            businesses = listOf(staleDbBusiness),
            state = state,
            phoneMultiplier = 0.0,
            nowMs = nowMs
        )

        assertEquals(lastBiz.incomePerMinute, summary.totalIncomePerMinute)
        assertTrue(summary.hasCappedBusiness)

        val expectedBase = (lastBiz.incomePerMinute * GameViewModel.MAX_BUSINESS_ACCUMULATION_MINUTES).toLong()
        assertEquals(expectedBase, summary.baseProfit)

        val expectedSyndicateMult = 1.0 + GameViewModel.getSyndicateBonusMultiplier(GameViewModel.MAX_SYNDICATE_LEVEL)
        assertEquals((expectedBase * expectedSyndicateMult).toLong(), summary.finalProfit)
        assertEquals(5, GameViewModel.MAX_SYNDICATE_LEVEL)
    }

    @Test
    fun businessProfitBeforeCapIsNotMarkedCapped() {
        val biz = GameData.businesses.first()
        val nowMs = 1_000_000_000L
        val thirtyMinutesMs = 30 * 60_000L

        val owned = OwnedBusiness(
            id = 1,
            businessKey = biz.key,
            name = biz.name,
            category = biz.category,
            purchasePrice = biz.basePrice,
            incomePerMinute = biz.incomePerMinute,
            purchasedAt = nowMs - thirtyMinutesMs,
            lastCollectedAt = nowMs - thirtyMinutesMs
        )

        val summary = GameViewModel.calculatePendingBusinessProfit(
            businesses = listOf(owned),
            state = UserState(),
            phoneMultiplier = 0.0,
            nowMs = nowMs
        )

        assertFalse(summary.hasCappedBusiness)
        assertEquals(biz.incomePerMinute * 30L, summary.baseProfit)
        assertEquals(biz.incomePerMinute * 30L, summary.finalProfit)
    }

    @Test
    fun fullBackupRoundtripPreservesAllAssetsAndState() {
        val state = UserState(
            nickname = "Александр \"Магнат\"",
            balance = 45_678_900L,
            level = 24,
            xp = 12_340,
            factionId = "f_business",
            hasDriverLicense = true,
            hasLuxuryLicense = true,
            hasCasinoLicense = true,
            energy = 195,
            lastEnergyUpdate = 1_700_000_000_000L,
            hasCompletedTutorial = true,
            prestigeLevel = 2,
            permanentMultiplier = 2.0f,
            ownedHouseKey = "burj_penthouse",
            ownedYachtKey = "yacht_eclipse",
            ownedLuxuryProperties = "private_island,space_station",
            garagesCount = 8,
            purchasedWatches = "rolex,patek,rm",
            activeFrame = "GOLDEN_CROWN",
            activeNickEffect = "FLAME_GLOW",
            activeBannerTheme = "COSMIC_PURPLE",
            avatarUri = "/data/user/0/com.example/files/avatars/test.jpg",
            cryptoBalance = 25_500_000_000L,
            cryptoMiningPower = 1200L,
            stakedCryptoAmount = 5_000_000_000L,
            stakedCryptoTimestamp = 1_700_000_100_000L,
            seasonPassXp = 850,
            seasonPassClaimed = "0,1,2,3",
            syndicateName = "Атлант Холдинг",
            syndicateLevel = 4,
            syndicateBank = 12_000_000L,
            wonAuctionItems = "auc_crown,auc_island",
            bankDeposit = 18_000_000L,
            lastDepositInterestTimestamp = 1_700_000_200_000L,
            bankLoan = 250_000L,
            ownedPhones = "iphone_16_pro,vertu_aster_p",
            activePhoneKey = "vertu_aster_p",
            activePhoneNumber = "+7 (777) 777-77-77",
            totalSimRollsCount = 42,
            hasAcceptedTOS = true,
            activeStatusBadge = "SOVEREIGN",
            activeAvatarAura = "ADMIN_ORBIT",
            isAdminUnlocked = true,
            showAdminBadge = true,
            adminBadgeBeforeNick = false,
            lastQuestDateKey = "2026-12-15"
        )

        val cars = listOf(
            com.example.data.InventoryCar(
                id = 10,
                carKey = "koenigsegg_jesko",
                customPlate = "А777АА 77",
                engineTuningLevel = 5,
                suspensionTuningLevel = 3,
                brakesTuningLevel = 4,
                nitroInstalled = true,
                hasBodyKit = true,
                paintColorHex = "#FFD700",
                neonColorHex = "#00E5FF",
                purchasePrice = 180_000_000L,
                acquiredAt = 1_700_000_050_000L
            )
        )
        val businesses = listOf(
            OwnedBusiness(
                id = 5,
                businessKey = "space_corp",
                name = "Аэрокосмическая Корпорация",
                category = "Космос",
                purchasePrice = 2_500_000_000L,
                incomePerMinute = 420_000L,
                purchasedAt = 1_700_000_060_000L,
                lastCollectedAt = 1_700_000_070_000L
            )
        )
        val phoneNumbers = listOf(
            com.example.data.OwnedPhoneNumber(
                id = 3,
                rawDigits = "7777777777",
                formattedNumber = "+7 (777) 777-77-77",
                patternType = "ROYAL",
                rarity = "ROYAL",
                marketPrice = 4_500_000L,
                incomeBonusPercent = 12,
                isEquipped = true,
                acquiredAt = 1_700_000_080_000L
            )
        )
        val nfts = listOf(
            com.example.data.OwnedNft(
                id = 7,
                nftTemplateKey = "genesis_sphere",
                purchasePriceCrypto = 250_000_000_000L,
                currentValueCrypto = 280_000_000_000L,
                lastValueUpdateAt = 1_700_000_090_000L,
                priceSeed = 987654321L,
                purchasedAt = 1_700_000_085_000L
            )
        )
        val cryptoRate = com.example.data.CryptoRateState(
            id = 1,
            currentRate = 1_250_000L,
            lastRateUpdateAt = 1_700_000_120_000L,
            rateSeed = 555666L
        )
        val logs = listOf(
            com.example.data.UpgradeLog(
                id = 9,
                gameMode = "CASES",
                targetCarName = "Koenigsegg Jesko",
                chancePercent = 12.5,
                status = "WIN",
                profitValue = 180_000_000L,
                timestamp = 1_700_000_150_000L
            )
        )
        val promos = listOf("VIP_OLIGARCH", "SUPER_START")

        val encoded = com.example.utils.BackupSerializer.encodeFullBackup(
            userState = state,
            cars = cars,
            businesses = businesses,
            phoneNumbers = phoneNumbers,
            nfts = nfts,
            cryptoRateState = cryptoRate,
            upgradeLogs = logs,
            activatedPromos = promos,
            exportedAt = 1_700_000_300_000L
        )

        val decoded = com.example.utils.BackupSerializer.decodeBackup(encoded)
        assertTrue(decoded != null)
        decoded!!

        assertEquals(2, decoded.version)
        assertEquals(state.nickname, decoded.userState.nickname)
        assertEquals(state.balance, decoded.userState.balance)
        assertEquals(state.ownedHouseKey, decoded.userState.ownedHouseKey)
        assertEquals(state.ownedYachtKey, decoded.userState.ownedYachtKey)
        assertEquals(state.ownedLuxuryProperties, decoded.userState.ownedLuxuryProperties)
        assertEquals(state.purchasedWatches, decoded.userState.purchasedWatches)
        assertEquals(state.bankDeposit, decoded.userState.bankDeposit)
        assertEquals(state.cryptoBalance, decoded.userState.cryptoBalance)
        assertEquals(state.wonAuctionItems, decoded.userState.wonAuctionItems)
        assertEquals(state.ownedPhones, decoded.userState.ownedPhones)
        assertEquals(state.activePhoneNumber, decoded.userState.activePhoneNumber)
        assertEquals(state.avatarUri, decoded.userState.avatarUri)
        assertEquals(state.activeBannerTheme, decoded.userState.activeBannerTheme)
        assertEquals(state.activeStatusBadge, decoded.userState.activeStatusBadge)
        assertEquals(state.activeAvatarAura, decoded.userState.activeAvatarAura)
        assertEquals(state.isAdminUnlocked, decoded.userState.isAdminUnlocked)
        assertEquals(state.showAdminBadge, decoded.userState.showAdminBadge)
        assertEquals(state.adminBadgeBeforeNick, decoded.userState.adminBadgeBeforeNick)
        assertEquals(state.lastQuestDateKey, decoded.userState.lastQuestDateKey)

        assertEquals(1, decoded.cars.size)
        assertEquals(5, decoded.cars[0].engineTuningLevel)
        assertEquals(true, decoded.cars[0].nitroInstalled)
        assertEquals("#00E5FF", decoded.cars[0].neonColorHex)
        assertEquals("А777АА 77", decoded.cars[0].customPlate)

        assertEquals(1, decoded.businesses.size)
        assertEquals("space_corp", decoded.businesses[0].businessKey)
        assertEquals(420_000L, decoded.businesses[0].incomePerMinute)

        assertEquals(1, decoded.phoneNumbers.size)
        assertEquals("+7 (777) 777-77-77", decoded.phoneNumbers[0].formattedNumber)
        assertTrue(decoded.phoneNumbers[0].isEquipped)

        assertEquals(1, decoded.nfts.size)
        assertEquals("genesis_sphere", decoded.nfts[0].nftTemplateKey)
        assertEquals(cryptoRate.currentRate, decoded.cryptoRateState?.currentRate)
        assertEquals(promos, decoded.activatedPromos)

        assertEquals(1, decoded.summary.carsCount)
        assertEquals(1, decoded.summary.businessesCount)
        assertEquals(1, decoded.summary.phoneNumbersCount)
        assertEquals(2, decoded.summary.phonesCount)
        assertEquals(4, decoded.summary.propertiesCount)
        assertEquals(3, decoded.summary.watchesCount)
        assertEquals(1, decoded.summary.nftsCount)

        // Tampered string must fail integrity verification
        val tampered = encoded.dropLast(3) + "AAA"
        assertEquals(null, com.example.utils.BackupSerializer.decodeBackup(tampered))
    }

    @Test
    fun legacyV1BackupStillDecodesCleanly() {
        val json = """{"nickname":"Tester","balance":95000,"level":7,"xp":400,"factionId":"f_race","driverLicense":true,"luxuryLicense":false,"casinoLicense":false,"prestige":1,"multiplier":1.5,"energy":90,"cars":[{"carKey":"toyota_camry","customPlate":"О001ОО 77","price":420000,"color":"#FFFFFF"}]}"""
        val hash = com.example.utils.BackupSerializer.calculateSha256("${json}OligarchGameSecretSalt2026")
        val combined = "$hash|$json"
        val encoded = kotlin.io.encoding.Base64.UrlSafe.encode(combined.toByteArray(Charsets.UTF_8))

        val decoded = com.example.utils.BackupSerializer.decodeBackup(encoded)
        assertTrue(decoded != null)
        decoded!!
        assertEquals(1, decoded.version)
        assertEquals("Tester", decoded.userState.nickname)
        assertEquals(95000L, decoded.userState.balance)
        assertEquals(1, decoded.cars.size)
        assertEquals("toyota_camry", decoded.cars[0].carKey)
        assertEquals("О001ОО 77", decoded.cars[0].customPlate)
    }

    @Test
    fun cryptoAndMiningCatalogExpandedV20() {
        assertEquals(86, CryptoEngine.NFT_TEMPLATES.size)
        assertEquals(86, CryptoEngine.NFT_TEMPLATES.map { it.key }.distinct().size)
        assertEquals(10, MiningRigCatalog.rigs.size)
        assertEquals(10, MiningRigCatalog.rigs.map { it.key }.distinct().size)
        assertTrue(ProfileCosmeticsCatalog.statusBadges.size >= 8)
        assertTrue(ProfileCosmeticsCatalog.avatarAuras.size >= 8)
    }

    @Test
    fun seasonEngineMatchesDeviceMonthAndAllSeasons() {
        assertEquals(SeasonType.WINTER, SeasonEngine.getSeasonTypeForMonth(Calendar.DECEMBER))
        assertEquals(SeasonType.SPRING, SeasonEngine.getSeasonTypeForMonth(Calendar.APRIL))
        assertEquals(SeasonType.SUMMER, SeasonEngine.getSeasonTypeForMonth(Calendar.JULY))
        assertEquals(SeasonType.AUTUMN, SeasonEngine.getSeasonTypeForMonth(Calendar.OCTOBER))

        val seasonMonths = listOf(
            Calendar.DECEMBER to SeasonType.WINTER,
            Calendar.MARCH to SeasonType.SPRING,
            Calendar.JUNE to SeasonType.SUMMER,
            Calendar.SEPTEMBER to SeasonType.AUTUMN
        )
        for ((month, expectedType) in seasonMonths) {
            val cal = Calendar.getInstance().apply {
                set(2026, month, 15, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val info = SeasonEngine.getCurrentSeason(cal.timeInMillis)
            assertEquals(expectedType, info.type)
            assertTrue("Season $expectedType should have showcaseCars", info.showcaseCars.isNotEmpty())
            assertEquals(5, info.milestones.size)
        }
    }

    @Test
    fun dailyQuestEngineGeneratesFiveDeterministicQuestsFromPool() {
        assertEquals(18, DailyQuestEngine.QUEST_POOL.size)
        assertEquals(18, DailyQuestEngine.QUEST_POOL.map { it.id }.distinct().size)

        val dateQuests1 = DailyQuestEngine.getQuestsForDate("2026-12-15")
        val dateQuests2 = DailyQuestEngine.getQuestsForDate("2026-12-15")
        assertEquals(5, dateQuests1.size)
        assertEquals(5, dateQuests1.map { it.id }.distinct().size)
        assertEquals(dateQuests1.map { it.id }, dateQuests2.map { it.id })
    }

    @Test
    fun adminCosmeticsAreHiddenUntilUnlocked() {
        val locked = UserState(level = 50, prestigeLevel = 5, isAdminUnlocked = false)
        val unlocked = UserState(level = 1, prestigeLevel = 0, isAdminUnlocked = true)

        assertTrue(ProfileCosmeticsCatalog.visibleFrames(locked).all { !it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleNickEffects(locked).all { !it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleBannerThemes(locked).all { !it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleStatusBadges(locked).all { !it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleAvatarAuras(locked).all { !it.adminOnly })

        assertTrue(ProfileCosmeticsCatalog.visibleFrames(unlocked).any { it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleNickEffects(unlocked).any { it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleBannerThemes(unlocked).any { it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleStatusBadges(unlocked).any { it.adminOnly })
        assertTrue(ProfileCosmeticsCatalog.visibleAvatarAuras(unlocked).any { it.adminOnly })

        assertFalse(ProfileCosmeticsCatalog.isUnlocked(1, 0, locked, adminOnly = true))
        assertTrue(ProfileCosmeticsCatalog.isUnlocked(1, 0, unlocked, adminOnly = true))
    }

    @Test
    fun energyCatalogHasUniqueValidItems() {
        val items = com.example.utils.EnergyCatalog.items
        assertTrue(items.size >= 4)
        assertEquals(items.size, items.map { it.key }.distinct().size)
        items.forEach { item ->
            assertTrue("Energy key blank", item.key.isNotBlank())
            assertTrue("Energy restore must be positive", item.energyAmount > 0 || item.fillToMax)
            assertTrue("Energy price must be positive", item.price > 0L)
        }
        assertTrue(items.any { it.allowOvercharge })
    }

    @Test
    fun fullBackupPreservesAvatarBase64Roundtrip() {
        val sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8/5+hHgAHggJ/PchI7wAAAABJRU5ErkJggg=="
        val encoded = com.example.utils.BackupSerializer.encodeFullBackup(
            userState = UserState(nickname = "CloudUser", level = 12, balance = 123_456L),
            cars = emptyList(),
            businesses = emptyList(),
            phoneNumbers = emptyList(),
            nfts = emptyList(),
            cryptoRateState = null,
            upgradeLogs = emptyList(),
            activatedPromos = listOf("VERSION_2_1"),
            avatarBase64 = sampleBase64
        )
        val decoded = com.example.utils.BackupSerializer.decodeBackup(encoded)
        assertTrue(decoded != null)
        assertEquals(sampleBase64, decoded!!.avatarBase64)
        assertEquals(listOf("VERSION_2_1"), decoded.activatedPromos)
    }

    @Test
    fun expandedCosmeticsAndPresetsAreValidAndUnique() {
        assertTrue(ProfileCosmeticsCatalog.frames.size >= 24)
        assertTrue(ProfileCosmeticsCatalog.nickEffects.size >= 20)
        assertTrue(ProfileCosmeticsCatalog.bannerThemes.size >= 20)
        assertTrue(ProfileCosmeticsCatalog.statusBadges.size >= 18)
        assertTrue(ProfileCosmeticsCatalog.avatarAuras.size >= 16)
        assertTrue(ProfileCosmeticsCatalog.presets.size >= 9)

        assertEquals(ProfileCosmeticsCatalog.frames.size, ProfileCosmeticsCatalog.frames.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.nickEffects.size, ProfileCosmeticsCatalog.nickEffects.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.bannerThemes.size, ProfileCosmeticsCatalog.bannerThemes.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.statusBadges.size, ProfileCosmeticsCatalog.statusBadges.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.avatarAuras.size, ProfileCosmeticsCatalog.avatarAuras.map { it.key }.distinct().size)
        assertEquals(ProfileCosmeticsCatalog.presets.size, ProfileCosmeticsCatalog.presets.map { it.key }.distinct().size)

        val locked = UserState(level = 50, prestigeLevel = 5, isAdminUnlocked = false)
        assertTrue(ProfileCosmeticsCatalog.visiblePresets(locked).all { !it.adminOnly })
        val unlocked = UserState(level = 1, prestigeLevel = 0, isAdminUnlocked = true)
        assertTrue(ProfileCosmeticsCatalog.visiblePresets(unlocked).any { it.adminOnly })

        for (preset in ProfileCosmeticsCatalog.presets) {
            if (preset.frameKey != null) {
                assertTrue("Missing frame ${preset.frameKey}", ProfileCosmeticsCatalog.findFrame(preset.frameKey) != null)
            }
            if (preset.nickEffectKey != null) {
                assertTrue("Missing nickEffect ${preset.nickEffectKey}", ProfileCosmeticsCatalog.findNickEffect(preset.nickEffectKey) != null)
            }
            if (preset.bannerThemeKey != null) {
                assertTrue("Missing bannerTheme ${preset.bannerThemeKey}", ProfileCosmeticsCatalog.findBannerTheme(preset.bannerThemeKey) != null)
            }
            if (preset.statusBadgeKey != null) {
                assertTrue("Missing statusBadge ${preset.statusBadgeKey}", ProfileCosmeticsCatalog.findStatusBadge(preset.statusBadgeKey) != null)
            }
            if (preset.avatarAuraKey != null) {
                assertTrue("Missing avatarAura ${preset.avatarAuraKey}", ProfileCosmeticsCatalog.findAvatarAura(preset.avatarAuraKey) != null)
            }
        }
    }

    @Test
    fun extraCasinoEnginesMathIsAccurate() {
        // 1. Blackjack hand calculation (Aces soften automatically)
        val aceKing = listOf(
            com.example.utils.CasinoEngine.PlayingCard(14, 0),
            com.example.utils.CasinoEngine.PlayingCard(13, 1)
        )
        assertEquals(21 to true, com.example.utils.CasinoEngine.calculateBlackjackHand(aceKing))

        val softTurnedHard = listOf(
            com.example.utils.CasinoEngine.PlayingCard(14, 0),
            com.example.utils.CasinoEngine.PlayingCard(9, 2),
            com.example.utils.CasinoEngine.PlayingCard(5, 3)
        )
        assertEquals(15 to false, com.example.utils.CasinoEngine.calculateBlackjackHand(softTurnedHard))

        // 2. European Roulette wheel order completeness & win checks
        val wheel = com.example.utils.CasinoEngine.ROULETTE_WHEEL_ORDER
        assertEquals(37, wheel.size)
        assertEquals((0..36).toSet(), wheel.toSet())
        assertEquals(
            com.example.utils.CasinoEngine.RouletteColor.GREEN,
            com.example.utils.CasinoEngine.getRouletteNumberColor(0)
        )
        assertTrue(
            com.example.utils.CasinoEngine.isRouletteWin(
                winningNumber = 17,
                betType = com.example.utils.CasinoEngine.RouletteBetType.DOZEN_2,
                chosenNumber = 0
            )
        )
        assertFalse(
            com.example.utils.CasinoEngine.isRouletteWin(
                winningNumber = 0,
                betType = com.example.utils.CasinoEngine.RouletteBetType.EVEN,
                chosenNumber = 0
            )
        )

        // 3. Hi-Lo probability bounds & rules
        assertFalse(com.example.utils.CasinoEngine.calculateHiLoOption(14, "HIGHER").enabled)
        assertFalse(com.example.utils.CasinoEngine.calculateHiLoOption(2, "LOWER").enabled)
        val sevenHigh = com.example.utils.CasinoEngine.calculateHiLoOption(7, "HIGHER")
        assertTrue(sevenHigh.enabled && sevenHigh.multiplier > 1.0 && sevenHigh.chancePercent > 50.0)
        assertTrue(com.example.utils.CasinoEngine.isHiLoChoiceWin(7, 7, "HIGHER"))
        assertFalse(com.example.utils.CasinoEngine.isHiLoChoiceWin(2, 2, "HIGHER"))
        assertTrue(com.example.utils.CasinoEngine.isHiLoChoiceWin(2, 2, "EQUAL"))
    }
}


