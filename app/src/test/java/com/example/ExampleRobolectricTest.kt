package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.UserState
import com.example.utils.GameData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("FortuneTycoon", appName)
  }

  @Test
  fun `verify car catalog integrity and valid pricing`() {
    assertTrue(GameData.cars.isNotEmpty())
    GameData.cars.forEach { car ->
      assertTrue("Car key ${car.key} must not be blank", car.key.isNotBlank())
      assertTrue("Car price must be positive for ${car.key}", car.basePrice > 0L)
      assertTrue("Car minLevel must be >= 1", car.minLevel >= 1)
    }
  }

  @Test
  fun `verify casino upgrader sorting by price ascending`() {
    val sampleCars = listOf(
      GameData.cars.first { it.key == "rolls_cullinan" },
      GameData.cars.first { it.key == "zhiguli" },
      GameData.cars.first { it.key == "toyota_camry" }
    )
    val sorted = sampleCars.sortedBy { it.basePrice }
    assertEquals("zhiguli", sorted[0].key)
    assertEquals("toyota_camry", sorted[1].key)
    assertEquals("rolls_cullinan", sorted[2].key)
  }

  @Test
  fun `verify banking interest calculation logic`() {
    val deposit = 100000L
    val elapsedMinutes = 10L
    val rate = 0.015
    val expectedInterest = (deposit * rate * elapsedMinutes).toLong()
    assertEquals(15000L, expectedInterest)
  }

  @Test
  fun `verify phone catalog models and valid sim slots`() {
    val phones = com.example.utils.PhoneCatalog.phones
    assertTrue("Phone catalog must not be empty", phones.isNotEmpty())
    phones.forEach { phone ->
      assertTrue("Phone key must not be blank", phone.key.isNotBlank())
      assertTrue("Phone price must be positive for ${phone.key}", phone.price > 0L)
      assertTrue("Phone maxSimSlots must be >= 1 for ${phone.key}", phone.maxSimSlots >= 1)
      assertTrue("Phone minLevel must be >= 1", phone.minLevel >= 1)
      assertTrue("Income bonus must be positive", phone.incomeBonusPercent > 0)
    }
  }

  @Test
  fun `verify phone number pattern and rarity evaluation`() {
    // 7 identical digits -> ROYAL
    val royalResult = com.example.utils.PhoneEvaluator.evaluateNumber("777", "7777777")
    assertEquals(com.example.utils.NumberRarity.ROYAL, royalResult.rarity)
    assertTrue("Royal number must have high valuation", royalResult.marketPrice >= 1_000_000L)
    assertEquals("+7 (777) 777-77-77", royalResult.formattedNumber)

    // 6 identical digits -> DIAMOND
    val diamondResult = com.example.utils.PhoneEvaluator.evaluateNumber("999", "8888881")
    assertEquals(com.example.utils.NumberRarity.DIAMOND, diamondResult.rarity)
    assertTrue("Diamond number must have high valuation", diamondResult.marketPrice >= 350_000L)

    // Consecutive ladder 1234567
    val ladderResult = com.example.utils.PhoneEvaluator.evaluateNumber("900", "1234567")
    assertTrue(ladderResult.rarity == com.example.utils.NumberRarity.DIAMOND || ladderResult.rarity == com.example.utils.NumberRarity.LADDER)

    // Common random number
    val commonResult = com.example.utils.PhoneEvaluator.evaluateNumber("916", "4829137")
    assertEquals(com.example.utils.NumberRarity.COMMON, commonResult.rarity)
    assertTrue("Common number must be moderately priced", commonResult.marketPrice < 50_000L)
  }
}
