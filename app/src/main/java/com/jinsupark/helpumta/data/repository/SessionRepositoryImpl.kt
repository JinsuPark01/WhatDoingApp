package com.jinsupark.helpumta.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jinsupark.helpumta.domain.model.session.SessionPolicy
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.repository.SessionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "workout_session")

@Singleton
class SessionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SessionRepository {

    override val session: Flow<WorkoutSession?> = context.sessionDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val blockId = prefs[BLOCK_ID] ?: return@map null
            val startedAt = prefs[STARTED_AT] ?: return@map null
            WorkoutSession(
                blockId = blockId,
                title = prefs[TITLE].orEmpty(),
                startedAt = startedAt,
                restEndsAt = prefs[REST_ENDS_AT],
                restSeconds = prefs[REST_SECONDS] ?: SessionPolicy.DEFAULT_REST_SECONDS,
                currentItemId = prefs[CURRENT_ITEM_ID],
                completedSets = prefs[COMPLETED_SETS]?.decodeSets().orEmpty()
            )
        }

    override suspend fun save(session: WorkoutSession) {
        context.sessionDataStore.edit { prefs ->
            prefs[BLOCK_ID] = session.blockId
            prefs[TITLE] = session.title
            prefs[STARTED_AT] = session.startedAt
            prefs[REST_SECONDS] = session.restSeconds
            prefs[COMPLETED_SETS] = session.completedSets.encodeSets()

            val restEndsAt = session.restEndsAt
            if (restEndsAt != null) prefs[REST_ENDS_AT] = restEndsAt else prefs.remove(REST_ENDS_AT)

            val currentItemId = session.currentItemId
            if (currentItemId != null) prefs[CURRENT_ITEM_ID] = currentItemId else prefs.remove(CURRENT_ITEM_ID)
        }
    }

    override suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    // 항목 id는 UUID나 "legacy_n"이라 구분자(|, =)가 들어가지 않는다
    private fun Map<String, Int>.encodeSets(): String =
        entries.joinToString(ENTRY_SEPARATOR) { "${it.key}$VALUE_SEPARATOR${it.value}" }

    private fun String.decodeSets(): Map<String, Int> =
        split(ENTRY_SEPARATOR).mapNotNull { entry ->
            val index = entry.lastIndexOf(VALUE_SEPARATOR)
            if (index <= 0) return@mapNotNull null
            val sets = entry.substring(index + 1).toIntOrNull() ?: return@mapNotNull null
            entry.substring(0, index) to sets
        }.toMap()

    private companion object {
        const val ENTRY_SEPARATOR = "|"
        const val VALUE_SEPARATOR = "="

        val BLOCK_ID = stringPreferencesKey("block_id")
        val TITLE = stringPreferencesKey("title")
        val STARTED_AT = longPreferencesKey("started_at")
        val REST_ENDS_AT = longPreferencesKey("rest_ends_at")
        val REST_SECONDS = intPreferencesKey("rest_seconds")
        val CURRENT_ITEM_ID = stringPreferencesKey("current_item_id")
        val COMPLETED_SETS = stringPreferencesKey("completed_sets")
    }
}
