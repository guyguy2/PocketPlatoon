package com.happypuppy.pocketplatoon.data

import com.badlogic.gdx.Gdx
import com.happypuppy.pocketplatoon.sim.PlatoonSaveCodec
import com.happypuppy.pocketplatoon.sim.SaveData

class GameRepository {
    private val prefs by lazy { Gdx.app.getPreferences(PREFS_NAME) }

    fun load(): SaveData {
        val raw = prefs.getString(KEY_SAVE_BLOB, "")
        return PlatoonSaveCodec.decode(raw)
    }

    fun save(data: SaveData) {
        prefs.putString(KEY_SAVE_BLOB, PlatoonSaveCodec.encode(data))
        prefs.flush()
    }

    fun resetAll(): SaveData {
        val fresh = SaveData()
        save(fresh)
        return fresh
    }

    companion object {
        private const val PREFS_NAME = "pocket_platoon_save_v1"
        private const val KEY_SAVE_BLOB = "save_blob"
    }
}
