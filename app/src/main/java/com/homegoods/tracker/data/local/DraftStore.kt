package com.homegoods.tracker.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight persistent draft storage (Problem 8).
 * Saves in-progress form/cart drafts to SharedPreferences as JSON so drafts survive
 * tab switches, screen rotation, and full app restarts.
 */
@Singleton
class DraftStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("home_goods_drafts", Context.MODE_PRIVATE)

    fun saveJson(key: String, value: JSONObject) {
        prefs.edit().putString(key, value.toString()).apply()
    }

    fun loadJson(key: String): JSONObject? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    fun clear(key: String) {
        prefs.edit().remove(key).apply()
    }

    companion object {
        const val KEY_SELL = "draft_sell"
        const val KEY_BUY = "draft_buy"
        const val KEY_MAKE = "draft_make"

        fun JSONObject.optStringOrEmpty(name: String): String =
            if (has(name) && !isNull(name)) optString(name, "") else ""

        fun JSONObject.optArrayOrEmpty(name: String): JSONArray =
            optJSONArray(name) ?: JSONArray()
    }
}
