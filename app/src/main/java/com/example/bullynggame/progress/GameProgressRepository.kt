package com.example.bullynggame.progress

import android.content.Context

class GameProgressRepository(
    context: Context
) {
    private val prefs = context.getSharedPreferences(
        "game_progress",
        Context.MODE_PRIVATE
    )

    fun getUnlockedLevel(): Int {
        return prefs.getInt(KEY_UNLOCKED_LEVEL, 1)
            .coerceAtLeast(1)
    }

    fun getLastLevel(): Int {
        val unlockedLevel = getUnlockedLevel()

        return prefs.getInt(KEY_LAST_LEVEL, 1)
            .coerceIn(1, unlockedLevel)
    }

    fun saveLastLevel(level: Int) {
        prefs.edit()
            .putInt(KEY_LAST_LEVEL, level.coerceAtLeast(1))
            .apply()
    }

    fun unlockLevel(level: Int) {
        val currentUnlockedLevel = getUnlockedLevel()
        val newUnlockedLevel = maxOf(currentUnlockedLevel, level)

        prefs.edit()
            .putInt(KEY_UNLOCKED_LEVEL, newUnlockedLevel)
            .apply()
    }

    fun getBrainReplayLevel(): Int {
        return prefs.getInt(KEY_BRAIN_REPLAY_LEVEL, 0)
            .takeIf { it > 0 } ?: 0
    }

    fun saveBrainReplayLevel(level: Int) {
        prefs.edit()
            .putInt(KEY_BRAIN_REPLAY_LEVEL, level.coerceAtLeast(1))
            .apply()
    }

    fun clearBrainReplayLevel() {
        prefs.edit()
            .remove(KEY_BRAIN_REPLAY_LEVEL)
            .apply()
    }

    fun resetProgress() {
        prefs.edit()
            .putInt(KEY_UNLOCKED_LEVEL, 1)
            .putInt(KEY_LAST_LEVEL, 1)
            .remove(KEY_BRAIN_REPLAY_LEVEL)
            .apply()
    }

    private companion object {
        const val KEY_UNLOCKED_LEVEL = "unlocked_level"
        const val KEY_LAST_LEVEL = "last_level"
        const val KEY_BRAIN_REPLAY_LEVEL = "brain_replay_level"
    }
}
