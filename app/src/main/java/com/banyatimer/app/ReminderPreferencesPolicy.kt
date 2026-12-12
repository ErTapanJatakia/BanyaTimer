package com.banyatimer.app

/** Pure policy for independent cooling and hydration prompts. */
internal object ReminderPreferencesPolicy {
    /** Existing installs inherit the legacy combined toggle until they choose each new setting. */
    fun isEnabled(explicitValue: Boolean?, legacyValue: Boolean): Boolean =
        explicitValue ?: legacyValue

    /** Rest-phase copy is deliberately optional and makes no prescriptive health claims. */
    fun restPrompt(coolingEnabled: Boolean, hydrationEnabled: Boolean, russian: Boolean): String {
        return when {
            coolingEnabled && hydrationEnabled ->
                if (russian) "Отдохните, охладитесь и выпейте воды." else "Rest, cool down and drink water."
            coolingEnabled ->
                if (russian) "Отдохните и охладитесь в комфортном для себя темпе." else "Rest and cool down at your own pace."
            hydrationEnabled ->
                if (russian) "Отдохните и выпейте воды, если хотите пить." else "Rest and drink water if you are thirsty."
            else -> ""
        }
    }
}
