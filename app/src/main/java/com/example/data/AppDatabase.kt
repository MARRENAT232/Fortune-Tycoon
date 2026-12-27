package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [UserState::class, InventoryCar::class, UpgradeLog::class, OwnedBusiness::class, OwnedNft::class, CryptoRateState::class, OwnedPhoneNumber::class], version = 17, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add column to user_state
                db.execSQL("ALTER TABLE user_state ADD COLUMN cryptoBalance INTEGER NOT NULL DEFAULT 0")
                // Create table owned_nft
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `owned_nft` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `nftTemplateKey` TEXT NOT NULL, 
                        `purchasePriceCrypto` INTEGER NOT NULL, 
                        `currentValueCrypto` INTEGER NOT NULL, 
                        `lastValueUpdateAt` INTEGER NOT NULL, 
                        `priceSeed` INTEGER NOT NULL, 
                        `purchasedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                // Create table crypto_rate_state
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `crypto_rate_state` (
                        `id` INTEGER PRIMARY KEY NOT NULL, 
                        `currentRate` INTEGER NOT NULL, 
                        `lastRateUpdateAt` INTEGER NOT NULL, 
                        `rateSeed` INTEGER NOT NULL
                    )
                """.trimIndent())
                // Insert initial state
                db.execSQL("INSERT OR IGNORE INTO crypto_rate_state (id, currentRate, lastRateUpdateAt, rateSeed) VALUES (1, 1000000, 0, 123456789)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN hasSeenCryptoWarning INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN hasAcceptedTOS INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN currentEpochIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN epochVariantSeed INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN cryptoMiningPower INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastCryptoMiningCollect INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN stakedCryptoAmount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN stakedCryptoTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN seasonPassXp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN seasonPassClaimed TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dragRaceWins INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dragRaceLosses INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastDailyRewardTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dailyRewardStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN syndicateName TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN syndicateLevel INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN syndicateBank INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN completedDailyQuests TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastQuestsResetTimestamp INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN highestWin INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN totalEarnedCash INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN upgraderWinStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN highestUpgraderStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN totalUpgradesDone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN casesOpenedCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dailyEarnedCash INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dailyCasesOpened INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN dailyUpgraderStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN claimedAchievements TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_state ADD COLUMN claimedEventRewards TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN propertyTaxWarnings INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastTaxCheckTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN unpaidPropertyTaxAmount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN wonAuctionItems TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN bankDeposit INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastDepositInterestTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN bankLoan INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN ownedPhones TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_state ADD COLUMN activePhoneKey TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN activePhoneNumber TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN totalSimRollsCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `owned_phone_numbers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `rawDigits` TEXT NOT NULL,
                        `formattedNumber` TEXT NOT NULL,
                        `patternType` TEXT NOT NULL,
                        `rarity` TEXT NOT NULL,
                        `marketPrice` INTEGER NOT NULL,
                        `incomeBonusPercent` INTEGER NOT NULL,
                        `isEquipped` INTEGER NOT NULL DEFAULT 0,
                        `acquiredAt` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN avatarUri TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN activeBannerTheme TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_state ADD COLUMN activeStatusBadge TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN activeAvatarAura TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE user_state ADD COLUMN isAdminUnlocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN showAdminBadge INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_state ADD COLUMN adminBadgeBeforeNick INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_state ADD COLUMN lastQuestDateKey TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_cars ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "game_database"
                )
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        com.example.utils.DiagnosticsLogger.info("RoomDB", "Created game_database v${db.version}")
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        if (com.example.utils.DiagnosticsLogger.isEnabled) {
                            try {
                                val userVersion = db.query("PRAGMA user_version").use { c ->
                                    if (c.moveToFirst()) c.getInt(0) else -1
                                }
                                val tablesCount = db.query(
                                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name != 'room_master_table'"
                                ).use { c ->
                                    if (c.moveToFirst()) c.getInt(0) else -1
                                }
                                com.example.utils.DiagnosticsLogger.info(
                                    "RoomDB",
                                    "Opened game_database (pragma=$userVersion, expected=17, tables=$tablesCount)"
                                )
                            } catch (e: Exception) {
                                com.example.utils.DiagnosticsLogger.warn("RoomDB", "Schema probe skipped: ${e.javaClass.simpleName}")
                            }
                        }
                    }

                    override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                        super.onDestructiveMigration(db)
                        com.example.utils.DiagnosticsLogger.warn("RoomDB", "Destructive migration triggered on game_database!")
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
