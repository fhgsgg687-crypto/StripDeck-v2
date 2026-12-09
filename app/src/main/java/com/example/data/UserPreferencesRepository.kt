package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LibraryShelfStatus
import com.example.model.PullListCurrency
import com.example.model.SavedWorldComic
import com.example.model.SavedWorldComicLibrary
import com.example.model.StripDeckBackupPayload
import com.example.model.WorldComicItem
import com.example.model.toSavedWorldComic
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.stripDeckDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "strip_deck_prefs"
)

data class UserComicPreferences(
    val favoriteSeriesIds: Set<String> = emptySet(),
    val bookmarkedStripIds: Set<String> = emptySet(),
    val readStripIds: Set<String> = emptySet(),
    val randomRollCount: Int = 0,
    val recentRandomIds: List<String> = emptyList(),
    val savedWorldComics: List<SavedWorldComic> = emptyList(),
    val alertEnabledIds: Set<String> = emptySet(),
    val globalAlertsEnabled: Boolean = false,
    val priceCurrency: PullListCurrency = PullListCurrency.USD,
    val completedReadingStepIds: Set<String> = emptySet()
)

class UserPreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    private val libraryAdapter = moshi.adapter(SavedWorldComicLibrary::class.java)
    private val backupAdapter = moshi.adapter(StripDeckBackupPayload::class.java)

    private object Keys {
        val FAVORITE_SERIES = stringSetPreferencesKey("favorite_series_ids")
        val BOOKMARKED_STRIPS = stringSetPreferencesKey("bookmarked_strip_ids")
        val READ_STRIPS = stringSetPreferencesKey("read_strip_ids")
        val RANDOM_ROLL_COUNT = intPreferencesKey("random_roll_count")
        val RECENT_RANDOM_IDS = stringPreferencesKey("recent_random_ids")
        val SAVED_WORLD_COMICS_JSON = stringPreferencesKey("saved_world_comics_json")
        val ALERT_ENABLED_IDS = stringSetPreferencesKey("alert_enabled_ids")
        val GLOBAL_ALERTS_ENABLED = booleanPreferencesKey("global_alerts_enabled")
        val PRICE_CURRENCY = stringPreferencesKey("price_currency")
        val COMPLETED_READING_STEPS = stringSetPreferencesKey("completed_reading_steps")
    }

    val preferencesFlow: Flow<UserComicPreferences> = context.stripDeckDataStore.data.map { prefs ->
        val recentRaw = prefs[Keys.RECENT_RANDOM_IDS].orEmpty()
        val recentList = if (recentRaw.isBlank()) emptyList() else recentRaw.split(",").filter { it.isNotBlank() }
        val savedJson = prefs[Keys.SAVED_WORLD_COMICS_JSON].orEmpty()
        val savedList = if (savedJson.isBlank()) {
            emptyList()
        } else {
            runCatching { libraryAdapter.fromJson(savedJson)?.items.orEmpty() }.getOrDefault(emptyList())
        }
        val currencyName = prefs[Keys.PRICE_CURRENCY] ?: PullListCurrency.USD.name
        val currency = PullListCurrency.entries.firstOrNull { it.name == currencyName } ?: PullListCurrency.USD

        UserComicPreferences(
            favoriteSeriesIds = prefs[Keys.FAVORITE_SERIES] ?: emptySet(),
            bookmarkedStripIds = prefs[Keys.BOOKMARKED_STRIPS] ?: emptySet(),
            readStripIds = prefs[Keys.READ_STRIPS] ?: emptySet(),
            randomRollCount = prefs[Keys.RANDOM_ROLL_COUNT] ?: 0,
            recentRandomIds = recentList,
            savedWorldComics = savedList.sortedByDescending { it.addedAtEpochMs },
            alertEnabledIds = prefs[Keys.ALERT_ENABLED_IDS] ?: emptySet(),
            globalAlertsEnabled = prefs[Keys.GLOBAL_ALERTS_ENABLED] ?: false,
            priceCurrency = currency,
            completedReadingStepIds = prefs[Keys.COMPLETED_READING_STEPS] ?: emptySet()
        )
    }

    suspend fun toggleFavoriteSeries(seriesId: String) {
        context.stripDeckDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_SERIES] ?: emptySet()
            prefs[Keys.FAVORITE_SERIES] = if (seriesId in current) current - seriesId else current + seriesId
        }
    }

    suspend fun toggleBookmarkStrip(stripId: String) {
        context.stripDeckDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_STRIPS] ?: emptySet()
            prefs[Keys.BOOKMARKED_STRIPS] = if (stripId in current) current - stripId else current + stripId
        }
    }

    suspend fun markStripRead(stripId: String) {
        context.stripDeckDataStore.edit { prefs ->
            val current = prefs[Keys.READ_STRIPS] ?: emptySet()
            if (stripId !in current) {
                prefs[Keys.READ_STRIPS] = current + stripId
            }
        }
    }

    suspend fun recordRandomRoll(stripId: String) {
        context.stripDeckDataStore.edit { prefs ->
            val count = prefs[Keys.RANDOM_ROLL_COUNT] ?: 0
            prefs[Keys.RANDOM_ROLL_COUNT] = count + 1

            val existing = prefs[Keys.RECENT_RANDOM_IDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != stripId }
            val updated = (listOf(stripId) + existing).take(12)
            prefs[Keys.RECENT_RANDOM_IDS] = updated.joinToString(",")
        }
    }

    suspend fun saveOrUpdateWorldComic(
        item: WorldComicItem,
        status: LibraryShelfStatus = LibraryShelfStatus.COLLECTED
    ) {
        context.stripDeckDataStore.edit { prefs ->
            val current = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val existing = current.find { it.id == item.id }
            val entry = item.toSavedWorldComic(
                shelfStatus = status,
                addedAtEpochMs = existing?.addedAtEpochMs ?: System.currentTimeMillis(),
                alertEnabled = existing?.alertEnabled ?: false
            )
            val updated = listOf(entry) + current.filterNot { it.id == item.id }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(SavedWorldComicLibrary(updated))
        }
    }

    suspend fun updateWorldComicShelfStatus(id: String, status: LibraryShelfStatus) {
        context.stripDeckDataStore.edit { prefs ->
            val current = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val updated = current.map { entry ->
                if (entry.id == id) entry.copy(shelfStatusName = status.name) else entry
            }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(SavedWorldComicLibrary(updated))
        }
    }

    suspend fun updateSavedWorldComicPrice(id: String, priceUsd: Double?) {
        context.stripDeckDataStore.edit { prefs ->
            val current = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val updated = current.map { entry ->
                if (entry.id == id) entry.copy(priceUsd = priceUsd) else entry
            }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(SavedWorldComicLibrary(updated))
        }
    }

    suspend fun removeSavedWorldComic(id: String) {
        context.stripDeckDataStore.edit { prefs ->
            val current = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val updated = current.filterNot { it.id == id }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(SavedWorldComicLibrary(updated))
            val alerts = prefs[Keys.ALERT_ENABLED_IDS] ?: emptySet()
            if (id in alerts) {
                prefs[Keys.ALERT_ENABLED_IDS] = alerts - id
            }
        }
    }

    suspend fun setComicAlertEnabled(id: String, enabled: Boolean) {
        context.stripDeckDataStore.edit { prefs ->
            val alerts = prefs[Keys.ALERT_ENABLED_IDS] ?: emptySet()
            prefs[Keys.ALERT_ENABLED_IDS] = if (enabled) alerts + id else alerts - id
            val current = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val updated = current.map { entry ->
                if (entry.id == id) entry.copy(alertEnabled = enabled) else entry
            }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(SavedWorldComicLibrary(updated))
        }
    }

    suspend fun setGlobalAlertsEnabled(enabled: Boolean) {
        context.stripDeckDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun togglePriceCurrency() {
        context.stripDeckDataStore.edit { prefs ->
            val current = prefs[Keys.PRICE_CURRENCY] ?: PullListCurrency.USD.name
            val next = if (current == PullListCurrency.USD.name) PullListCurrency.INR.name else PullListCurrency.USD.name
            prefs[Keys.PRICE_CURRENCY] = next
        }
    }

    suspend fun toggleReadingStepCompleted(stepId: String) {
        context.stripDeckDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_READING_STEPS] ?: emptySet()
            prefs[Keys.COMPLETED_READING_STEPS] = if (stepId in current) current - stepId else current + stepId
        }
    }

    suspend fun exportBackupJson(): String {
        val current = preferencesFlow.first()
        val payload = StripDeckBackupPayload(
            version = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            favoriteSeriesIds = current.favoriteSeriesIds.toList(),
            bookmarkedStripIds = current.bookmarkedStripIds.toList(),
            readStripIds = current.readStripIds.toList(),
            savedWorldComics = current.savedWorldComics,
            alertEnabledIds = current.alertEnabledIds.toList(),
            completedReadingStepIds = current.completedReadingStepIds.toList(),
            globalAlertsEnabled = current.globalAlertsEnabled,
            priceCurrencyName = current.priceCurrency.name
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(json: String): Result<Int> = runCatching {
        val parsed = backupAdapter.fromJson(json.trim())
            ?: throw IllegalArgumentException("Invalid StripDeck backup JSON file")
        context.stripDeckDataStore.edit { prefs ->
            val existingFavs = prefs[Keys.FAVORITE_SERIES] ?: emptySet()
            prefs[Keys.FAVORITE_SERIES] = existingFavs + parsed.favoriteSeriesIds

            val existingBookmarks = prefs[Keys.BOOKMARKED_STRIPS] ?: emptySet()
            prefs[Keys.BOOKMARKED_STRIPS] = existingBookmarks + parsed.bookmarkedStripIds

            val existingReads = prefs[Keys.READ_STRIPS] ?: emptySet()
            prefs[Keys.READ_STRIPS] = existingReads + parsed.readStripIds

            val existingAlerts = prefs[Keys.ALERT_ENABLED_IDS] ?: emptySet()
            prefs[Keys.ALERT_ENABLED_IDS] = existingAlerts + parsed.alertEnabledIds

            val existingSteps = prefs[Keys.COMPLETED_READING_STEPS] ?: emptySet()
            prefs[Keys.COMPLETED_READING_STEPS] = existingSteps + parsed.completedReadingStepIds

            if (parsed.globalAlertsEnabled) {
                prefs[Keys.GLOBAL_ALERTS_ENABLED] = true
            }
            if (PullListCurrency.entries.any { it.name == parsed.priceCurrencyName }) {
                prefs[Keys.PRICE_CURRENCY] = parsed.priceCurrencyName
            }

            val currentWorld = decodeLibrary(prefs[Keys.SAVED_WORLD_COMICS_JSON])
            val mergedMap = LinkedHashMap<String, SavedWorldComic>()
            currentWorld.forEach { mergedMap[it.id] = it }
            parsed.savedWorldComics.forEach { imported ->
                mergedMap.putIfAbsent(imported.id, imported)
            }
            prefs[Keys.SAVED_WORLD_COMICS_JSON] = libraryAdapter.toJson(
                SavedWorldComicLibrary(mergedMap.values.toList())
            )
        }
        parsed.savedWorldComics.size + parsed.favoriteSeriesIds.size + parsed.bookmarkedStripIds.size
    }

    private fun decodeLibrary(json: String?): List<SavedWorldComic> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { libraryAdapter.fromJson(json)?.items.orEmpty() }.getOrDefault(emptyList())
    }
}
