package com.example.utils

import kotlin.random.Random

object CasinoEngine {
    const val HOUSE_EDGE = 0.95 // 5% house edge

    // --- 1. TOWER (Башня) ---
    data class TowerFloor(
        val cells: List<Boolean> // true = safe, false = trap
    )

    data class TowerGameResult(
        val floors: List<TowerFloor>,
        val difficulty: Int, // 2, 3, or 4 cells per floor
        val betAmount: Long
    )

    /**
     * Generates a deterministic Tower game layout.
     * On each floor, exactly one cell is a trap (false) and others are safe (true).
     */
    fun generateTowerGame(difficulty: Int, betAmount: Long, numFloors: Int = 8): TowerGameResult {
        val cellsPerFloor = difficulty.coerceIn(2, 4)
        val floors = List(numFloors) {
            val trapIndex = Random.nextInt(cellsPerFloor)
            val cells = MutableList(cellsPerFloor) { true }
            cells[trapIndex] = false
            TowerFloor(cells = cells)
        }
        return TowerGameResult(
            floors = floors,
            difficulty = cellsPerFloor,
            betAmount = betAmount
        )
    }

    /**
     * Calculates the multiplier for a single floor.
     */
    fun calculateTowerFloorMultiplier(difficulty: Int): Double {
        val cells = difficulty.toDouble().coerceAtLeast(2.0)
        // With 1 trap, win probability is (cells - 1) / cells.
        // Fair multiplier is cells / (cells - 1).
        // Applying HOUSE_EDGE:
        return (cells / (cells - 1.0)) * HOUSE_EDGE
    }

    /**
     * Calculates the cumulative multiplier for completing a certain number of floors.
     */
    fun calculateTowerMultiplier(difficulty: Int, completedFloors: Int): Double {
        if (completedFloors <= 0) return 1.0
        val floorMultiplier = calculateTowerFloorMultiplier(difficulty)
        return Math.pow(floorMultiplier, completedFloors.toDouble())
    }

    // --- 2. DICE (Кости / Слайдер шанса) ---
    data class DiceGameResult(
        val roll: Double,
        val isWin: Boolean,
        val multiplier: Double,
        val payout: Long
    )

    fun resolveDiceGame(
        betAmount: Long,
        target: Double, // 1.0 to 98.0
        isOver: Boolean // true if betting on Over, false if betting on Under
    ): DiceGameResult {
        val winChance = if (isOver) {
            100.0 - target
        } else {
            target
        }.coerceIn(1.0, 98.0)

        val multiplier = (100.0 / winChance) * HOUSE_EDGE
        val roll = Random.nextDouble(0.0, 100.0)

        val isWin = if (isOver) {
            roll >= target
        } else {
            roll <= target
        }

        val payout = if (isWin) (betAmount * multiplier).toLong() else 0L

        return DiceGameResult(
            roll = roll,
            isWin = isWin,
            multiplier = multiplier,
            payout = payout
        )
    }

    // --- 3. PLINKO (Плинко) ---
    data class PlinkoPathStep(
        val x: Float, // horizontal offset (-1.0 to 1.0)
        val y: Float  // vertical step (0.0 to 1.0)
    )

    data class PlinkoGameResult(
        val rows: Int,
        val risk: String, // "LOW", "MEDIUM", "HIGH"
        val path: List<PlinkoPathStep>, // coordinates for animations
        val bucketIndex: Int,
        val multiplier: Double,
        val payout: Long
    )

    fun getPlinkoMultipliers(rows: Int, risk: String): List<Double> {
        val r = if (rows in listOf(8, 12, 16)) rows else 8
        return when (r) {
            8 -> when (risk) {
                "LOW" -> listOf(5.6, 1.6, 1.1, 1.0, 0.5, 1.0, 1.1, 1.6, 5.6)
                "MEDIUM" -> listOf(13.0, 3.0, 1.3, 0.7, 0.4, 0.7, 1.3, 3.0, 13.0)
                else -> listOf(29.0, 4.0, 1.5, 0.3, 0.2, 0.3, 1.5, 4.0, 29.0)
            }
            12 -> when (risk) {
                "LOW" -> listOf(10.0, 5.0, 2.0, 1.6, 1.1, 1.0, 0.5, 1.0, 1.1, 1.6, 2.0, 5.0, 10.0)
                "MEDIUM" -> listOf(33.0, 11.0, 4.0, 2.0, 1.1, 0.6, 0.3, 0.6, 1.1, 2.0, 4.0, 11.0, 33.0)
                else -> listOf(170.0, 35.0, 14.0, 4.0, 1.5, 0.3, 0.2, 0.3, 1.5, 4.0, 14.0, 35.0, 170.0)
            }
            else -> when (risk) {
                "LOW" -> listOf(16.0, 9.0, 2.0, 1.4, 1.3, 1.1, 1.0, 1.0, 0.5, 1.0, 1.0, 1.1, 1.3, 1.4, 2.0, 9.0, 16.0)
                "MEDIUM" -> listOf(110.0, 41.0, 10.0, 5.0, 3.0, 1.5, 1.0, 0.5, 0.3, 0.5, 1.0, 1.5, 3.0, 5.0, 10.0, 41.0, 110.0)
                else -> listOf(1000.0, 130.0, 26.0, 9.0, 4.0, 2.0, 0.2, 0.2, 0.2, 0.2, 0.2, 2.0, 4.0, 9.0, 26.0, 130.0, 1000.0)
            }
        }
    }

    fun resolvePlinkoGame(betAmount: Long, rows: Int, risk: String): PlinkoGameResult {
        val r = if (rows in listOf(8, 12, 16)) rows else 8
        val multipliers = getPlinkoMultipliers(r, risk)
        
        val steps = mutableListOf<PlinkoPathStep>()
        steps.add(PlinkoPathStep(0f, 0f))
        
        var currentOffset = 0
        for (i in 1..r) {
            val direction = if (Random.nextBoolean()) 1 else -1
            currentOffset += direction
            
            val visualX = currentOffset.toFloat() / (i + 2).toFloat()
            val visualY = i.toFloat() / r.toFloat()
            steps.add(PlinkoPathStep(visualX, visualY))
        }
        
        val bucketIndex = ((currentOffset + r) / 2).coerceIn(0, r)
        val multiplier = multipliers.getOrElse(bucketIndex) { 1.0 }
        val payout = (betAmount * multiplier).toLong()
        
        return PlinkoGameResult(
            rows = r,
            risk = risk,
            path = steps,
            bucketIndex = bucketIndex,
            multiplier = multiplier,
            payout = payout
        )
    }

    // --- 4. PLAYING CARDS / BLACKJACK 21 ---
    data class PlayingCard(
        val rank: Int, // 2..14 (11=J, 12=Q, 13=K, 14=A)
        val suit: Int  // 0=♠, 1=♥, 2=♦, 3=♣
    ) {
        val rankLabel: String
            get() = when (rank) {
                11 -> "J"
                12 -> "Q"
                13 -> "K"
                14 -> "A"
                else -> rank.toString()
            }

        val suitSymbol: String
            get() = when (suit) {
                0 -> "♠"
                1 -> "♥"
                2 -> "♦"
                else -> "♣"
            }

        val isRed: Boolean
            get() = suit == 1 || suit == 2
    }

    fun drawRandomCard(): PlayingCard =
        PlayingCard(
            rank = Random.nextInt(2, 15),
            suit = Random.nextInt(0, 4)
        )

    fun calculateBlackjackHand(cards: List<PlayingCard>): Pair<Int, Boolean> {
        var total = 0
        var aces = 0
        for (c in cards) {
            when {
                c.rank == 14 -> {
                    total += 11
                    aces++
                }
                c.rank >= 10 -> total += 10
                else -> total += c.rank
            }
        }
        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }
        return total to (aces > 0)
    }

    // --- 5. EUROPEAN ROULETTE (0..36) ---
    enum class RouletteBetType(val title: String, val multiplier: Double) {
        RED("Красное", 2.0),
        BLACK("Чёрное", 2.0),
        GREEN("Зеро 0", 36.0),
        EVEN("Чётное", 2.0),
        ODD("Нечётное", 2.0),
        LOW_1_18("1–18", 2.0),
        HIGH_19_36("19–36", 2.0),
        DOZEN_1("1–12", 3.0),
        DOZEN_2("13–24", 3.0),
        DOZEN_3("25–36", 3.0),
        EXACT_NUMBER("Число", 36.0)
    }

    enum class RouletteColor { GREEN, RED, BLACK }

    data class RouletteSpinResult(
        val spinId: Long,
        val winningNumber: Int,
        val sectorIndex: Int,
        val color: RouletteColor,
        val isWin: Boolean,
        val multiplier: Double,
        val betAmount: Long,
        val payout: Long
    )

    val ROULETTE_WHEEL_ORDER = listOf(
        0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10,
        5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26
    )

    val ROULETTE_RED_NUMBERS = setOf(
        1, 3, 5, 7, 9, 12, 14, 16, 18,
        19, 21, 23, 25, 27, 30, 32, 34, 36
    )

    fun getRouletteNumberColor(number: Int): RouletteColor = when {
        number == 0 -> RouletteColor.GREEN
        number in ROULETTE_RED_NUMBERS -> RouletteColor.RED
        else -> RouletteColor.BLACK
    }

    fun isRouletteWin(
        winningNumber: Int,
        betType: RouletteBetType,
        chosenNumber: Int
    ): Boolean {
        val color = getRouletteNumberColor(winningNumber)
        return when (betType) {
            RouletteBetType.RED -> color == RouletteColor.RED
            RouletteBetType.BLACK -> color == RouletteColor.BLACK
            RouletteBetType.GREEN -> winningNumber == 0
            RouletteBetType.EVEN -> winningNumber != 0 && winningNumber % 2 == 0
            RouletteBetType.ODD -> winningNumber != 0 && winningNumber % 2 != 0
            RouletteBetType.LOW_1_18 -> winningNumber in 1..18
            RouletteBetType.HIGH_19_36 -> winningNumber in 19..36
            RouletteBetType.DOZEN_1 -> winningNumber in 1..12
            RouletteBetType.DOZEN_2 -> winningNumber in 13..24
            RouletteBetType.DOZEN_3 -> winningNumber in 25..36
            RouletteBetType.EXACT_NUMBER -> winningNumber == chosenNumber.coerceIn(0, 36)
        }
    }

    fun resolveRouletteSpin(
        betAmount: Long,
        betType: RouletteBetType,
        chosenNumber: Int,
        spinId: Long = System.nanoTime()
    ): RouletteSpinResult {
        val sectorIndex = Random.nextInt(ROULETTE_WHEEL_ORDER.size)
        val winningNumber = ROULETTE_WHEEL_ORDER[sectorIndex]
        val color = getRouletteNumberColor(winningNumber)
        val won = isRouletteWin(winningNumber, betType, chosenNumber)
        val payout = if (won) (betAmount * betType.multiplier).toLong() else 0L
        return RouletteSpinResult(
            spinId = spinId,
            winningNumber = winningNumber,
            sectorIndex = sectorIndex,
            color = color,
            isWin = won,
            multiplier = if (won) betType.multiplier else 0.0,
            betAmount = betAmount,
            payout = payout
        )
    }

    // --- 6. HI-LO STREAK (Больше / Меньше) ---
    data class HiLoOptionMetrics(
        val chancePercent: Double,
        val multiplier: Double,
        val enabled: Boolean
    )

    fun calculateHiLoOption(currentRank: Int, choice: String): HiLoOptionMetrics {
        val rank = currentRank.coerceIn(2, 14)
        val count = when (choice) {
            "HIGHER" -> {
                if (rank >= 14) 0 else if (rank == 2) 12 else (15 - rank)
            }
            "LOWER" -> {
                if (rank <= 2) 0 else if (rank == 14) 12 else (rank - 1)
            }
            "EQUAL" -> 1
            else -> 0
        }
        if (count <= 0) return HiLoOptionMetrics(0.0, 0.0, false)
        val prob = count / 13.0
        val mult = ((1.0 / prob) * 0.96).coerceAtLeast(1.04)
        return HiLoOptionMetrics(
            chancePercent = prob * 100.0,
            multiplier = mult,
            enabled = true
        )
    }

    fun isHiLoChoiceWin(currentRank: Int, nextRank: Int, choice: String): Boolean {
        val cur = currentRank.coerceIn(2, 14)
        val nxt = nextRank.coerceIn(2, 14)
        return when (choice) {
            "HIGHER" -> if (cur == 2) nxt > cur else nxt >= cur
            "LOWER" -> if (cur == 14) nxt < cur else nxt <= cur
            "EQUAL" -> nxt == cur
            else -> false
        }
    }
}

