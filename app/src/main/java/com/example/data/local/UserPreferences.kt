package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "anchormath_prefs")

data class AnchorPrefsState(
    val lockScreenCardEnabled: Boolean = false,
    val floatingPillEnabled: Boolean = true,
    val currentCardIndex: Int = 0,
    val showHintOnLockCard: Boolean = false,
    val lastPillDismissedCardId: String = "",
    val completedBridgeSessions: Int = 0
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val LOCK_SCREEN_ENABLED = booleanPreferencesKey("lock_screen_enabled")
        val FLOATING_PILL_ENABLED = booleanPreferencesKey("floating_pill_enabled")
        val CURRENT_CARD_INDEX = intPreferencesKey("current_card_index")
        val SHOW_HINT_ON_LOCK = booleanPreferencesKey("show_hint_on_lock")
        val LAST_PILL_DISMISSED = stringPreferencesKey("last_pill_dismissed")
        val COMPLETED_SESSIONS = intPreferencesKey("completed_sessions")
    }

    val stateFlow: Flow<AnchorPrefsState> = context.dataStore.data.map { prefs ->
        AnchorPrefsState(
            lockScreenCardEnabled = prefs[Keys.LOCK_SCREEN_ENABLED] ?: false,
            floatingPillEnabled = prefs[Keys.FLOATING_PILL_ENABLED] ?: true,
            currentCardIndex = prefs[Keys.CURRENT_CARD_INDEX] ?: 0,
            showHintOnLockCard = prefs[Keys.SHOW_HINT_ON_LOCK] ?: false,
            lastPillDismissedCardId = prefs[Keys.LAST_PILL_DISMISSED] ?: "",
            completedBridgeSessions = prefs[Keys.COMPLETED_SESSIONS] ?: 0
        )
    }

    suspend fun getSnapshot(): AnchorPrefsState = stateFlow.first()

    suspend fun setLockScreenCardEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SCREEN_ENABLED] = enabled }
    }

    suspend fun setFloatingPillEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_PILL_ENABLED] = enabled }
    }

    suspend fun setCurrentCardIndex(index: Int) {
        context.dataStore.edit {
            it[Keys.CURRENT_CARD_INDEX] = index
            it[Keys.SHOW_HINT_ON_LOCK] = false
        }
    }

    suspend fun toggleHintOnLockCard() {
        context.dataStore.edit {
            val cur = it[Keys.SHOW_HINT_ON_LOCK] ?: false
            it[Keys.SHOW_HINT_ON_LOCK] = !cur
        }
    }

    suspend fun setLastPillDismissed(cardId: String) {
        context.dataStore.edit { it[Keys.LAST_PILL_DISMISSED] = cardId }
    }

    suspend fun incrementCompletedSessions() {
        context.dataStore.edit {
            val cur = it[Keys.COMPLETED_SESSIONS] ?: 0
            it[Keys.COMPLETED_SESSIONS] = cur + 1
        }
    }
}
