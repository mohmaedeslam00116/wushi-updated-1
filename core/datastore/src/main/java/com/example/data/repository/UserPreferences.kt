package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage

val Context.wuxiaDataStore by preferencesDataStore(name = "wuxia_preferences")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val reducedMotion: Boolean = false,
    val arabicNumerals: Boolean = false,
    val dyslexiaFontEnabled: Boolean = false,
    val activeCharacterId: String? = null,
    val textScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val masterVolume: Float = 0.85f,
    val soundVolume: Float = 0.70f,
    val musicVolume: Float = 0.45f,
    val typewriterSpeed: Int = 2,
    val autoAdvanceDefault: Boolean = false,
    val colorblindMode: Boolean = false,
    val romanceIntensity: Int = 2,
    val violenceIntensity: Int = 2,
    val onboardingCompleted: Boolean = false,
    val seenHints: Set<String> = emptySet(),
    val slotPlaytimeSeconds: Map<String, Long> = emptyMap(),
    val lastEpitaph: String? = null,
    val legacyPoints: Int = 0,
    val lifetimeLegacyEarned: Int = 0,
    val totalLivesCompleted: Int = 0,
    val reincarnationUpgrades: Map<String, Int> = emptyMap()
)
