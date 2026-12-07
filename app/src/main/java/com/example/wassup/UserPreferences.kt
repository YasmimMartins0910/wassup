
package com.example.wassup

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(
    name = "wassup_user_preferences"
)

enum class TopicSortOrder(val value: String) {
    NEWEST("newest"),
    OLDEST("oldest"),
    POPULAR("popular")
}

object UserPreferences {

    private val TOPIC_SORT_ORDER = stringPreferencesKey(
        "topic_sort_order"
    )

    fun readSortPreference(context: Context): Flow<TopicSortOrder> {
        return context.userPreferencesDataStore.data.map { preferences ->
            val savedValue = preferences[TOPIC_SORT_ORDER]

            TopicSortOrder.entries.firstOrNull {
                it.value == savedValue
            } ?: TopicSortOrder.NEWEST
        }
    }

    suspend fun saveSortPreference(
        context: Context,
        sortOrder: TopicSortOrder
    ) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[TOPIC_SORT_ORDER] = sortOrder.value
        }
    }
}
