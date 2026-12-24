package com.pixeldrome.player.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Recent search queries (most recent first, capped). */
class SearchHistory(context: Context) {

    private val prefs = context.getSharedPreferences("pixeldrome_search", Context.MODE_PRIVATE)
    private val _queries = MutableStateFlow(load())
    val queries: StateFlow<List<String>> = _queries.asStateFlow()

    fun add(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val next = (listOf(q) + _queries.value.filterNot { it.equals(q, ignoreCase = true) })
            .take(MAX_ENTRIES)
        _queries.value = next
        prefs.edit().putString(KEY, next.joinToString("\n")).apply()
    }

    fun remove(query: String) {
        val next = _queries.value.filterNot { it == query }
        _queries.value = next
        prefs.edit().putString(KEY, next.joinToString("\n")).apply()
    }

    fun clear() {
        _queries.value = emptyList()
        prefs.edit().remove(KEY).apply()
    }

    private fun load(): List<String> =
        prefs.getString(KEY, "")?.split('\n')?.filter { it.isNotBlank() }?.take(MAX_ENTRIES)
            ?: emptyList()

    private companion object {
        const val KEY = "history"
        const val MAX_ENTRIES = 8
    }
}
