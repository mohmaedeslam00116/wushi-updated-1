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
    version = 2,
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

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS index_save_slots_characterId ON save_slots(characterId)")
            db.execSQL("UPDATE save_slots SET version = 2 WHERE version < 2")
        }
    }

    fun provideDatabase(context: Context): WuxiaDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                WuxiaDatabase::class.java,
                "wuxia_life_db"
            )
                .addMigrations(MIGRATION_1_2)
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
