package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(character: CharacterEntity)

    @Update
    suspend fun update(character: CharacterEntity)

    @Query("SELECT * FROM characters WHERE id = :id")
    fun getCharacter(id: String): Flow<CharacterEntity?>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacterOnce(id: String): CharacterEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM characters WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Query("SELECT * FROM characters")
    suspend fun getAllOnce(): List<CharacterEntity>

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM characters")
    suspend fun deleteAll()
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events")
    fun getAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE :age BETWEEN minAge AND maxAge")
    suspend fun getByAge(age: Int): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<EventEntity>)
}

@Dao
interface SaveDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SaveMetadataEntity)

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId")
    fun loadSlot(slotId: String): Flow<SaveMetadataEntity?>

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: String)

    @Query("DELETE FROM save_slots")
    suspend fun deleteAllSlots()

    @Query("SELECT * FROM save_slots ORDER BY saveDate DESC")
    fun getAllSlots(): Flow<List<SaveMetadataEntity>>
}

@Dao
interface GossipDao {
    @Query("SELECT * FROM gossip_logs WHERE characterId = :characterId ORDER BY createdAge DESC")
    fun getForCharacter(characterId: String): Flow<List<GossipEntity>>

    @Query("SELECT * FROM gossip_logs WHERE characterId = :characterId ORDER BY createdAge DESC")
    suspend fun getForCharacterOnce(characterId: String): List<GossipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(gossip: GossipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<GossipEntity>)

    @Query("DELETE FROM gossip_logs WHERE characterId = :characterId")
    suspend fun deleteForCharacter(characterId: String)

    @Query("DELETE FROM gossip_logs")
    suspend fun deleteAll()
}
