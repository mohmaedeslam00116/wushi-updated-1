package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val gender: String,
    val birthYear: Int,
    val currentAge: Int,
    val maxAge: Int,
    val seed: Long,
    val generation: Int,
    val heirOf: String?,
    val statsJson: String,
    val traitsJson: String,
    val cultivationJson: String,
    val locationJson: String,
    val sectId: String?,
    val sectRankIndex: Int,
    val relationshipsJson: String,
    val techniquesJson: String,
    val inventoryJson: String,
    val propertyValue: Long,
    val achievementsJson: String,
    val ribbonsJson: String,
    val flagsJson: String,
    val activityCooldownsJson: String,
    val lifeLogJson: String,
    val bloodlineHistoryJson: String,
    val isAlive: Boolean,
    val causeOfDeath: String?,
    val mourningYearsLeft: Int
)

@Entity(
    tableName = "events",
    indices = [
        Index(value = ["minAge", "maxAge"]),
        Index(value = ["category"])
    ]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val category: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val descriptionZh: String,
    val minAge: Int,
    val maxAge: Int,
    val conditionsJson: String,
    val choicesJson: String,
    val followUp: String?
)

@Entity(
    tableName = "save_slots",
    indices = [Index(value = ["characterId"])]
)
data class SaveMetadataEntity(
    @PrimaryKey val slotId: String,
    val characterId: String,
    val characterName: String,
    val currentAge: Int,
    val generation: Int,
    val realmLabel: String,
    val saveDate: Long,
    val version: Int = 1
)

@Entity(
    tableName = "gossip_logs",
    indices = [Index(value = ["characterId"])]
)
data class GossipEntity(
    @PrimaryKey val id: String,
    val characterId: String,
    val contentEn: String,
    val contentAr: String,
    val contentZh: String,
    val type: String,
    val sentiment: String,
    val originCity: String,
    val spreadCount: Int,
    val createdAge: Int
)
