package com.example.searchfeature.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages recent search queries using SharedPreferences.
 * Stores up to [MAX_RECENT] searches, most-recent-first.
 *
 * Usage:
 *   val manager = RecentSearchManager(context)
 *   manager.addSearch("pizza")
 *   val list = manager.recentSearches.value  // ["pizza"]
 */
class RecentSearchManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "recent_searches_prefs"
        private const val KEY_SEARCHES = "recent_searches"
        private const val MAX_RECENT = 15
        private const val SEPARATOR = "||"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _recentSearches = MutableStateFlow(loadSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    /**
     * Adds a query to the top of recent searches.
     * Removes duplicates and trims to [MAX_RECENT].
     */
    fun addSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return

        val current = _recentSearches.value.toMutableList()
        current.remove(trimmed)       // remove duplicate if exists
        current.add(0, trimmed)       // insert at top
        val updated = current.take(MAX_RECENT)

        saveSearches(updated)
        _recentSearches.value = updated
    }

    /**
     * Removes a single recent search entry.
     */
    fun removeSearch(query: String) {
        val updated = _recentSearches.value.toMutableList().apply { remove(query) }
        saveSearches(updated)
        _recentSearches.value = updated
    }

    /**
     * Clears all recent searches.
     */
    fun clearAll() {
        prefs.edit().remove(KEY_SEARCHES).apply()
        _recentSearches.value = emptyList()
    }

    /**
     * Returns recent searches that match the given prefix (case-insensitive).
     */
    fun getSuggestions(prefix: String): List<String> {
        if (prefix.isBlank()) return _recentSearches.value
        return _recentSearches.value.filter {
            it.contains(prefix, ignoreCase = true)
        }
    }

    // ── Private helpers ─────────────────────────────────────────────

    private fun loadSearches(): List<String> {
        val raw = prefs.getString(KEY_SEARCHES, null) ?: return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotBlank() }
    }

    private fun saveSearches(list: List<String>) {
        prefs.edit()
            .putString(KEY_SEARCHES, list.joinToString(SEPARATOR))
            .apply()
    }
}
