package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Database(
    entities = [
        CharacterEntity::class,
        EventEntity::class,
        SaveMetadataEntity::class,
        GossipEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class WuxiaDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun eventDao(): EventDao
    abstract fun saveDao(): SaveDao
    abstract fun gossipDao(): GossipDao
}

object DatabaseModule {
    @Volatile
    private var INSTANCE: WuxiaDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE characters ADD COLUMN expansionJson TEXT NOT NULL DEFAULT '{}'")
        }
    }

    // v3: persist the 11 Character fields that used to reset on reload
    // (debt, career, bounty, prison, yearly training flags, equipment,
    // consequence flags). Defaults match the domain defaults so old saves
    // load unchanged.
    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE characters ADD COLUMN debt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN careerTitleEn TEXT")
            db.execSQL("ALTER TABLE characters ADD COLUMN careerTitleAr TEXT")
            db.execSQL("ALTER TABLE characters ADD COLUMN careerTitleZh TEXT")
            db.execSQL("ALTER TABLE characters ADD COLUMN careerSalary INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN bounty INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN prisonYearsLeft INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN trainedThisYear INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN studiedThisYear INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE characters ADD COLUMN equipmentJson TEXT NOT NULL DEFAULT '{}'")
            db.execSQL("ALTER TABLE characters ADD COLUMN consequenceFlagsJson TEXT NOT NULL DEFAULT '[]'")
        }
    }

    fun provideDatabase(context: Context): WuxiaDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                WuxiaDatabase::class.java,
                "wuxia_life_db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
            INSTANCE = instance
            instance
        }
    }
}

object MoshiProvider {
    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
}
