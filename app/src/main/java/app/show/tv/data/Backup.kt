package app.show.tv.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * 2.0.0 backup and restore to a file the viewer owns (no account, no server): My List, history, settings, the
 * guide, hidden channels and the Movies library. Secrets never leave the device: PIN hash, Jellyfin/Trakt tokens,
 * the TMDB key, the Trakt client secret and the device id are skipped on export and refused on import.
 */
object Backup {
    const val FORMAT = "show-backup"
    const val VERSION = 1
    const val MAX_BYTES = 5 * 1024 * 1024

    /** Preference files a backup may contain, with keys that must never be exported or imported. */
    val FILES: Map<String, Set<String>> = mapOf(
        "settings" to emptySet(),
        "library" to emptySet(),
        "guide" to emptySet(),
        "parental" to ParentalStore.SECRET_KEYS,
        "vod_library" to emptySet(),
        "vod_settings" to setOf("tmdb_key", "jf_token", "trakt_client_secret", "device_id"),
    )

    fun export(open: (String) -> SharedPreferences, now: Long = System.currentTimeMillis()): String {
        val files = JSONObject()
        FILES.forEach { (name, skip) ->
            val obj = JSONObject()
            open(name).all.forEach { (k, v) -> if (k !in skip) encode(v)?.let { obj.put(k, it) } }
            files.put(name, obj)
        }
        return JSONObject().put("format", FORMAT).put("version", VERSION).put("exportedAt", now).put("prefs", files).toString()
    }

    sealed interface Result {
        data class Ok(val keys: Int) : Result
        data class Invalid(val reason: String) : Result
    }

    /** Replaces each listed file's contents with the backup's (secrets on this device are kept). */
    fun import(text: String, open: (String) -> SharedPreferences): Result {
        if (text.length > MAX_BYTES) return Result.Invalid("That file is too large to be a Show backup.")
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return Result.Invalid("That file isn't a Show backup.")
        if (root.optString("format") != FORMAT) return Result.Invalid("That file isn't a Show backup.")
        if (root.optInt("version") > VERSION) return Result.Invalid("This backup is from a newer Show. Update the app first.")
        val prefs = root.optJSONObject("prefs") ?: return Result.Invalid("The backup is empty.")
        var count = 0
        FILES.forEach { (name, skip) ->
            val obj = prefs.optJSONObject(name) ?: return@forEach
            val p = open(name)
            val e = p.edit()
            p.all.keys.filter { it !in skip }.forEach { e.remove(it) }
            obj.keys().forEach { k -> if (k !in skip && decode(e, k, obj.optJSONObject(k))) count++ }
            e.commit()
        }
        return Result.Ok(count)
    }

    private fun encode(v: Any?): JSONObject? = when (v) {
        is String -> JSONObject().put("t", "s").put("v", v)
        is Boolean -> JSONObject().put("t", "b").put("v", v)
        is Int -> JSONObject().put("t", "i").put("v", v)
        is Long -> JSONObject().put("t", "l").put("v", v)
        is Float -> JSONObject().put("t", "f").put("v", v.toDouble())
        is Set<*> -> JSONObject().put("t", "set").put("v", JSONArray(v.filterIsInstance<String>()))
        else -> null
    }

    private fun decode(e: SharedPreferences.Editor, k: String, o: JSONObject?): Boolean {
        o ?: return false
        if (k.length > 200) return false
        when (o.optString("t")) {
            "s" -> e.putString(k, o.optString("v"))
            "b" -> e.putBoolean(k, o.optBoolean("v"))
            "i" -> e.putInt(k, o.optInt("v"))
            "l" -> e.putLong(k, o.optLong("v"))
            "f" -> e.putFloat(k, o.optDouble("v").toFloat())
            "set" -> { val a = o.optJSONArray("v") ?: return false; e.putStringSet(k, (0 until a.length()).map { a.optString(it) }.toSet()) }
            else -> return false
        }
        return true
    }

    fun prefsOpener(context: Context): (String) -> SharedPreferences = { context.applicationContext.getSharedPreferences(it, Context.MODE_PRIVATE) }
}
