package com.banyatimer.app

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

enum class CustomPhaseType { HEAT, REST }
data class CustomSessionPhase(val type: CustomPhaseType, val minutes: Int)
data class CustomSessionSequence(val name: String, val phases: List<CustomSessionPhase>) {
    fun validate() {
        require(name.isNotBlank() && name.trim().length <= 32) { "Use a sequence name between 1 and 32 characters." }
        require(phases.size in 2..MAX_PHASES) { "A sequence must contain 2 to $MAX_PHASES phases." }
        require(phases.first().type == CustomPhaseType.HEAT) { "A custom sequence must begin with a heat phase." }
        require(phases.all { it.minutes in 1..60 }) { "Each phase must be between 1 and 60 minutes." }
        require(phases.zipWithNext().all { (a, b) -> a.type != b.type }) { "Heat and rest phases must alternate." }
    }
    fun preview(): String = phases.mapIndexed { index, phase ->
        "${index + 1}. ${phase.type.name.lowercase().replaceFirstChar { it.uppercase() }} · ${phase.minutes} min"
    }.joinToString("\n")
    companion object { const val MAX_PHASES = 12 }
}

/** Encrypted, device-local storage for named custom multi-phase sequences. */
class CustomSessionSequenceStore(private val preferences: SharedPreferences) {
    private val secureStorage = SecureLocalStorage(preferences)
    fun all(): List<CustomSessionSequence> {
        val raw = secureStorage.readString(KEY) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val phasesJson = item.getJSONArray("phases")
                    val phases = buildList {
                        for (phaseIndex in 0 until phasesJson.length()) {
                            val phase = phasesJson.getJSONObject(phaseIndex)
                            add(CustomSessionPhase(CustomPhaseType.valueOf(phase.getString("type")), phase.getInt("minutes")))
                        }
                    }
                    val sequence = CustomSessionSequence(item.getString("name"), phases)
                    sequence.validate()
                    add(sequence)
                }
            }.sortedBy { it.name.lowercase() }
        } catch (error: Exception) {
            throw IllegalStateException("Custom sequences could not be read. Existing encrypted data has been preserved.", error)
        }
    }
    fun save(sequence: CustomSessionSequence) {
        sequence.validate()
        val current = all().associateBy { it.name.trim().lowercase() }.toMutableMap()
        val key = sequence.name.trim().lowercase()
        require(key in current || current.size < MAX_SEQUENCES) { "You can save up to $MAX_SEQUENCES custom sequences." }
        current[key] = sequence.copy(name = sequence.name.trim())
        write(current.values.toList())
    }
    fun delete(name: String) {
        val key = name.trim().lowercase()
        write(all().filterNot { it.name.lowercase() == key })
    }
    private fun write(sequences: List<CustomSessionSequence>) {
        val array = JSONArray()
        sequences.sortedBy { it.name.lowercase() }.forEach { sequence ->
            val phases = JSONArray()
            sequence.phases.forEach { phase ->
                phases.put(JSONObject().put("type", phase.type.name).put("minutes", phase.minutes))
            }
            array.put(JSONObject().put("name", sequence.name).put("phases", phases))
        }
        secureStorage.writeString(KEY, array.toString())
    }
    companion object {
        const val MAX_SEQUENCES = 12
        private const val KEY = "custom_session_sequences_encrypted_v1"
    }
}
