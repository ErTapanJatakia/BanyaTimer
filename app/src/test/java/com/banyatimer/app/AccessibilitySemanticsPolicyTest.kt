package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessibilitySemanticsPolicyTest {
    @Test fun selectedEnglishDestinationIsAnnounced() {
        assertEquals(
            "Selected: History",
            AccessibilitySemanticsPolicy.navigationContentDescription("History", true, "Selected: ")
        )
        assertEquals(
            "Current section",
            AccessibilitySemanticsPolicy.navigationStateDescription(true, "Current section")
        )
    }

    @Test fun selectedRussianDestinationIsAnnounced() {
        assertEquals(
            "Выбрано: Настройки",
            AccessibilitySemanticsPolicy.navigationContentDescription("Настройки", true, "Выбрано: ")
        )
        assertEquals(
            "Текущий раздел",
            AccessibilitySemanticsPolicy.navigationStateDescription(true, "Текущий раздел")
        )
    }

    @Test fun unselectedDestinationIsNotMarkedAsCurrent() {
        assertEquals(
            "Environment",
            AccessibilitySemanticsPolicy.navigationContentDescription("Environment", false, "Selected: ")
        )
        assertEquals("", AccessibilitySemanticsPolicy.navigationStateDescription(false, "Current section"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankDestinationLabel() {
        AccessibilitySemanticsPolicy.navigationContentDescription(" ", true, "Selected: ")
    }

    @Test fun countdownDescriptionExposesCurrentValueInEnglishAndRussian() {
        assertEquals("Time remaining: 05:30", AccessibilitySemanticsPolicy.countdownContentDescription("05:30", false))
        assertEquals("Осталось времени: 05:30", AccessibilitySemanticsPolicy.countdownContentDescription("05:30", true))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankCountdownValue() {
        AccessibilitySemanticsPolicy.countdownContentDescription(" ", false)
    }

}