package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "haft_khan_prefs")

enum class HeroCharacter(
    val id: String,
    val title: String,
    val epithet: String,
    val description: String
) {
    ROSTAM(
        id = "rostam",
        title = "Rostam",
        epithet = "Champion of Zabulistan",
        description = "Armored in tiger-pelt Babr-e Bayan, wielding a heavy shamshir with wider slash reach."
    ),
    GORDAFARID(
        id = "gordafarid",
        title = "Gordafarid",
        epithet = "Guardian of the White Fortress",
        description = "Swift Shahnameh warrior-maiden with golden Simurgh agility and faster Farr flame charge."
    )
}

data class PlayerProfile(
    val highScore: Int = 0,
    val bestDistanceMeters: Int = 0,
    val totalDarics: Int = 0,
    val bossesDefeated: Int = 0,
    val totalRuns: Int = 0,
    val selectedHero: HeroCharacter = HeroCharacter.ROSTAM,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val showTouchControls: Boolean = true
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val HIGH_SCORE = intPreferencesKey("high_score")
        val BEST_DISTANCE = intPreferencesKey("best_distance")
        val TOTAL_DARICS = intPreferencesKey("total_darics")
        val BOSSES_DEFEATED = intPreferencesKey("bosses_defeated")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val SELECTED_HERO = stringPreferencesKey("selected_hero")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val SHOW_TOUCH_CONTROLS = booleanPreferencesKey("show_touch_controls")
    }

    val profileFlow: Flow<PlayerProfile> = context.dataStore.data.map { prefs ->
        val heroId = prefs[Keys.SELECTED_HERO] ?: HeroCharacter.ROSTAM.id
        PlayerProfile(
            highScore = prefs[Keys.HIGH_SCORE] ?: 0,
            bestDistanceMeters = prefs[Keys.BEST_DISTANCE] ?: 0,
            totalDarics = prefs[Keys.TOTAL_DARICS] ?: 0,
            bossesDefeated = prefs[Keys.BOSSES_DEFEATED] ?: 0,
            totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
            selectedHero = HeroCharacter.entries.firstOrNull { it.id == heroId } ?: HeroCharacter.ROSTAM,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            showTouchControls = prefs[Keys.SHOW_TOUCH_CONTROLS] ?: true
        )
    }

    suspend fun recordRunResult(
        score: Int,
        distanceMeters: Int,
        daricsEarned: Int,
        bossesDefeatedInRun: Int
    ) {
        context.dataStore.edit { prefs ->
            val prevBestScore = prefs[Keys.HIGH_SCORE] ?: 0
            val prevBestDist = prefs[Keys.BEST_DISTANCE] ?: 0
            val prevDarics = prefs[Keys.TOTAL_DARICS] ?: 0
            val prevBosses = prefs[Keys.BOSSES_DEFEATED] ?: 0
            val prevRuns = prefs[Keys.TOTAL_RUNS] ?: 0

            if (score > prevBestScore) prefs[Keys.HIGH_SCORE] = score
            if (distanceMeters > prevBestDist) prefs[Keys.BEST_DISTANCE] = distanceMeters
            prefs[Keys.TOTAL_DARICS] = prevDarics + daricsEarned
            prefs[Keys.BOSSES_DEFEATED] = prevBosses + bossesDefeatedInRun
            prefs[Keys.TOTAL_RUNS] = prevRuns + 1
        }
    }

    suspend fun selectHero(hero: HeroCharacter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_HERO] = hero.id
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SFX_ENABLED] = enabled
        }
    }

    suspend fun setShowTouchControls(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_TOUCH_CONTROLS] = enabled
        }
    }
}
