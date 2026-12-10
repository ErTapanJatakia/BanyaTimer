package com.banyatimer.app

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class SessionProfile(
    val name: String,
    val heatMinutes: Int,
    val restMinutes: Int,
    val rounds: Int
)

/** Stores reusable session profiles in the app's private preferences. */
class SessionProfileStore(private val preferences: SharedPreferences) {
    private val secureStorage = SecureLocalStorage(preferences)

    private fun storedProfilesJson(): String? {
        val encrypted = secureStorage.readString(KEY)
        if (encrypted != null) return encrypted
        // One-time, non-destructive migration from the previous app-private preference.
        val legacy = preferences.getString(LEGACY_KEY, null) ?: return null
        secureStorage.writeString(KEY, legacy)
        check(preferences.edit().remove(LEGACY_KEY).commit()) { "Encrypted profile migration succeeded, but the legacy copy could not be cleared." }
        return legacy
    }

    fun all(): List<SessionProfile> {
        val raw = storedProfilesJson() ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val profile = SessionProfile(
                        name = item.optString("name").trim(),
                        heatMinutes = item.optInt("heat"),
                        restMinutes = item.optInt("rest"),
                        rounds = item.optInt("rounds")
                    )
                    if (isValid(profile)) add(profile)
                }
            }.sortedBy { it.name.lowercase() }
        } catch (error: Exception) {
            throw IllegalStateException("Saved profiles could not be read. Existing data has been preserved.", error)
        }
    }

    fun save(profile: SessionProfile) {
        require(isValid(profile)) { "Use a name up to 32 characters, 1–60 minute phases and 1–12 rounds." }
        val profiles = all().associateBy { it.name.lowercase() }.toMutableMap()
        val key = profile.name.trim().lowercase()
        require(key in profiles || profiles.size < MAX_PROFILES) { "You can save up to $MAX_PROFILES profiles." }
        profiles[key] = profile.copy(name = profile.name.trim())
        write(profiles.values.toList())
    }

    fun delete(name: String) {
        val key = name.trim().lowercase()
        write(all().filterNot { it.name.lowercase() == key })
    }

    private fun write(profiles: List<SessionProfile>) {
        val array = JSONArray()
        profiles.sortedBy { it.name.lowercase() }.forEach { profile ->
            array.put(JSONObject()
                .put("name", profile.name)
                .put("heat", profile.heatMinutes)
                .put("rest", profile.restMinutes)
                .put("rounds", profile.rounds))
        }
        secureStorage.writeString(KEY, array.toString())
    }

    private fun isValid(profile: SessionProfile): Boolean =
        profile.name.isNotBlank() && profile.name.length <= 32 &&
            profile.heatMinutes in 1..60 && profile.restMinutes in 1..60 &&
            profile.rounds in 1..12

    companion object {
        const val MAX_PROFILES = 12
        private const val KEY = "saved_session_profiles_encrypted_v1"
        private const val LEGACY_KEY = "saved_session_profiles_v1"
    }
}
