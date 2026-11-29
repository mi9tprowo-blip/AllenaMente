package com.example.engine

import android.content.Context
import com.example.data.model.GAMES_CATALOG
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Feature #5: Local favorites persistence & custom routine queue builder.
 * Allows users to star favorite exercises and launch a personalized multi-game circuit.
 */
object FavoritesStore {
    private const val PREFS_NAME = "allenamente_favorites_prefs"
    private const val KEY_FAVORITES_CSV = "favorite_game_ids_csv"

    private val _favorites = MutableStateFlow<List<String>>(emptyList())
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    fun load(context: Context): List<String> {
        val validIds = GAMES_CATALOG.map { it.id }.toSet()
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FAVORITES_CSV, "")
            .orEmpty()
        val parsed = raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && it in validIds }
            .distinct()
        _favorites.value = parsed
        return parsed
    }

    fun toggleFavorite(context: Context, gameId: String): List<String> {
        val validIds = GAMES_CATALOG.map { it.id }.toSet()
        if (gameId !in validIds) return _favorites.value
        val current = _favorites.value.toMutableList()
        if (gameId in current) {
            current.remove(gameId)
        } else {
            current.add(gameId)
        }
        val persisted = current.distinct()
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAVORITES_CSV, persisted.joinToString(","))
            .apply()
        _favorites.value = persisted
        return persisted
    }
}
