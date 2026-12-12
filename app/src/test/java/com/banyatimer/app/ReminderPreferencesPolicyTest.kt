package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPreferencesPolicyTest {
    @Test fun newCoolingSettingOverridesLegacyCombinedSetting() {
        assertEquals(false, ReminderPreferencesPolicy.isEnabled(false, true))
        assertEquals(true, ReminderPreferencesPolicy.isEnabled(true, false))
    }

    @Test fun existingInstallInheritsLegacySettingUntilExplicitChoice() {
        assertEquals(true, ReminderPreferencesPolicy.isEnabled(null, true))
        assertEquals(false, ReminderPreferencesPolicy.isEnabled(null, false))
    }

    @Test fun restPromptCombinesCoolingAndHydrationWhenBothEnabled() {
        assertEquals("Rest, cool down and drink water.", ReminderPreferencesPolicy.restPrompt(true, true, false))
        assertEquals("Отдохните, охладитесь и выпейте воды.", ReminderPreferencesPolicy.restPrompt(true, true, true))
    }

    @Test fun coolingAndHydrationPromptsCanBeDisabledIndependently() {
        assertEquals("Rest and cool down at your own pace.", ReminderPreferencesPolicy.restPrompt(true, false, false))
        assertEquals("Rest and drink water if you are thirsty.", ReminderPreferencesPolicy.restPrompt(false, true, false))
    }

    @Test fun disabledRemindersProduceNoPrompt() {
        assertEquals("", ReminderPreferencesPolicy.restPrompt(false, false, false))
        assertEquals("", ReminderPreferencesPolicy.restPrompt(false, false, true))
    }
}
