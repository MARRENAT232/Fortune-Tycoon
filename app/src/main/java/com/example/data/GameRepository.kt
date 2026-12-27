package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val gameDao: GameDao) {
    val userState: Flow<UserState> = gameDao.getUserStateFlow().map { it ?: UserState() }
    val inventoryCars: Flow<List<InventoryCar>> = gameDao.getInventoryCarsFlow()
    val upgradeLogs: Flow<List<UpgradeLog>> = gameDao.getRecentLogsFlow()

    suspend fun getOrInitializeUserState(): UserState {
        val state = gameDao.getUserState()
        if (state == null) {
            val newState = UserState()
            gameDao.insertUserState(newState)
            return newState
        }
        return state
    }

    suspend fun updateUserState(state: UserState) {
        gameDao.insertUserState(state)
    }

    suspend fun addCar(car: InventoryCar): Long {
        return gameDao.insertCar(car)
    }

    suspend fun getCarById(carId: Int): InventoryCar? {
        return gameDao.getCarById(carId)
    }

    suspend fun insertCar(car: InventoryCar): Long {
        return gameDao.insertCar(car)
    }

    suspend fun getCarsCount(): Int {
        return gameDao.getCarsCount()
    }

    suspend fun deleteCar(car: InventoryCar) {
        gameDao.deleteCar(car)
    }

    suspend fun deleteCarById(carId: Int) {
        gameDao.deleteCarById(carId)
    }

    suspend fun addLog(log: UpgradeLog) {
        gameDao.insertLog(log)
    }

    val ownedBusinesses: Flow<List<OwnedBusiness>> = gameDao.getOwnedBusinessesFlow()

    suspend fun getOwnedBusinesses(): List<OwnedBusiness> {
        return gameDao.getOwnedBusinesses()
    }

    suspend fun addOwnedBusiness(business: OwnedBusiness): Long {
        return gameDao.insertOwnedBusiness(business)
    }

    suspend fun updateOwnedBusiness(business: OwnedBusiness) {
        gameDao.insertOwnedBusiness(business)
    }

    suspend fun deleteOwnedBusiness(business: OwnedBusiness) {
        gameDao.deleteOwnedBusiness(business)
    }

    suspend fun collectAllProfit(timestamp: Long) {
        gameDao.collectAllBusinesses(timestamp)
    }

    suspend fun deductBalanceIfSufficient(amount: Long): Int {
        return gameDao.deductBalanceIfSufficient(amount)
    }

    suspend fun refundBalance(amount: Long) {
        gameDao.refundBalance(amount)
    }

    suspend fun insertCarIfCapacityAllows(car: InventoryCar): Boolean {
        return gameDao.insertCarIfCapacityAllows(car)
    }

    suspend fun deductEnergyIfSufficient(amount: Int, now: Long): Boolean {
        return gameDao.deductEnergyIfSufficient(amount, now)
    }

    suspend fun buyEnergyBoost(
        cost: Long,
        addEnergy: Int,
        fillToMax: Boolean,
        allowOvercharge: Boolean,
        now: Long
    ): Int {
        return gameDao.buyEnergyBoostTransaction(
            cost = cost,
            addEnergy = addEnergy,
            fillToMax = fillToMax,
            allowOvercharge = allowOvercharge,
            now = now
        )
    }

    suspend fun applyMultiCaseResult(costDelta: Long, cars: List<InventoryCar>, logs: List<UpgradeLog>): Boolean {
        return gameDao.applyMultiCaseResult(costDelta, cars, logs)
    }

    val ownedNfts: Flow<List<OwnedNft>> = gameDao.getOwnedNftsFlow()

    suspend fun getCryptoRateState(): CryptoRateState? {
        return gameDao.getCryptoRateState()
    }

    suspend fun insertCryptoRateState(rateState: CryptoRateState) {
        gameDao.insertCryptoRateState(rateState)
    }

    suspend fun exchangeToCrypto(gameCurrencyAmount: Long): Boolean {
        return gameDao.exchangeToCrypto(gameCurrencyAmount)
    }

    suspend fun exchangeToGame(cryptoAmount: Long): Boolean {
        return gameDao.exchangeToGame(cryptoAmount)
    }

    suspend fun buyNft(templateKey: String, priceCrypto: Long, nowMs: Long, seed: Long): Boolean {
        return gameDao.buyNft(templateKey, priceCrypto, nowMs, seed)
    }

    suspend fun sellNft(nftId: Long, nowMs: Long): Boolean {
        return gameDao.sellNft(nftId, nowMs)
    }

    suspend fun getOwnedNfts(): List<OwnedNft> {
        return gameDao.getOwnedNfts()
    }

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
        return gameDao.performRebirthTransaction(
            nextPrestige = nextPrestige,
            nextMultiplier = nextMultiplier,
            nextEpochIndex = nextEpochIndex,
            nextVariantSeed = nextVariantSeed,
            starterCar = starterCar,
            startingBalance = startingBalance,
            startingEnergy = startingEnergy,
            starterMood = starterMood,
            nowMs = nowMs
        )
    }

    val ownedPhoneNumbers: Flow<List<OwnedPhoneNumber>> = gameDao.getOwnedPhoneNumbersFlow()

    suspend fun getOwnedPhoneNumbers(): List<OwnedPhoneNumber> = gameDao.getOwnedPhoneNumbers()

    suspend fun insertPhoneNumber(number: OwnedPhoneNumber): Long = gameDao.insertPhoneNumber(number)

    suspend fun deletePhoneNumber(id: Long) = gameDao.deletePhoneNumberById(id)

    suspend fun equipPhoneNumber(id: Long) {
        gameDao.unequipAllPhoneNumbers()
        gameDao.equipPhoneNumberById(id)
    }

    suspend fun getEquippedPhoneNumber(): OwnedPhoneNumber? = gameDao.getEquippedPhoneNumber()

    suspend fun getAllCars(): List<InventoryCar> = gameDao.getAllCars()

    suspend fun getRecentLogs(): List<UpgradeLog> = gameDao.getRecentLogs()

    suspend fun restoreFullBackup(
        userState: UserState,
        cars: List<InventoryCar>,
        businesses: List<OwnedBusiness>,
        phoneNumbers: List<OwnedPhoneNumber>,
        nfts: List<OwnedNft>,
        cryptoRateState: CryptoRateState?,
        upgradeLogs: List<UpgradeLog>
    ) {
        gameDao.restoreFullBackup(
            userState = userState,
            cars = cars,
            businesses = businesses,
            phoneNumbers = phoneNumbers,
            nfts = nfts,
            cryptoRateState = cryptoRateState,
            upgradeLogs = upgradeLogs
        )
    }
}
