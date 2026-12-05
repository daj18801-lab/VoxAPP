package com.example

import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenLayoutOption
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppThemeOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LockScreenSyncTest {

    @Test
    fun matchAppLayoutMapsEveryAppLayoutToConcreteStage() {
        AppLayoutOption.entries.forEach { appLayout ->
            val mapped = LockScreenLayoutOption.fromAppLayout(appLayout)
            assertNotEquals(
                "fromAppLayout must always return a concrete renderable stage",
                LockScreenLayoutOption.MATCH_APP_LAYOUT,
                mapped
            )
        }
        assertEquals(LockScreenLayoutOption.CLASSIC_WALKIE, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.FLOATING_PILL))
        assertEquals(LockScreenLayoutOption.CLEAN_STUDIO_GLASS, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.GLASS_CAPSULE))
        assertEquals(LockScreenLayoutOption.EXECUTIVE_DECK, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.EXECUTIVE_BAR))
        assertEquals(LockScreenLayoutOption.COMMAND_CONSOLE, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.TOP_SWITCHER))
        assertEquals(LockScreenLayoutOption.MINIMAL_DRIVE, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.COMPACT_ZEN))
        assertEquals(LockScreenLayoutOption.TACTICAL_SPLIT, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.SIDE_RAIL))
        assertEquals(LockScreenLayoutOption.TACTICAL_SPLIT, LockScreenLayoutOption.fromAppLayout(AppLayoutOption.RIGHT_RAIL))
    }

    @Test
    fun matchAppLayoutIsAvailableToAllUsersAndResolvesLiveAppLayout() {
        assertFalse(LockScreenLayoutOption.MATCH_APP_LAYOUT.requiresVipProOrStaff)
        assertFalse(LockScreenBackgroundPreset.MATCH_APP_THEME.requiresPro)
        assertEquals(LockScreenLayoutOption.MATCH_APP_LAYOUT, LockScreenLayoutOption.fromId("MATCH_APP_LAYOUT"))
        assertEquals(LockScreenLayoutOption.MATCH_APP_LAYOUT, LockScreenLayoutOption.fromId(null))

        val resolved = LockScreenLayoutOption.resolve(
            requested = LockScreenLayoutOption.MATCH_APP_LAYOUT,
            matchedAppLayout = AppLayoutOption.GLASS_CAPSULE,
            isLayoutsUnlocked = false
        )
        assertEquals(LockScreenLayoutOption.CLEAN_STUDIO_GLASS, resolved)
    }

    @Test
    fun lockedExplicitLayoutFallsBackToClassicWalkieWhenNotUnlocked() {
        val resolved = LockScreenLayoutOption.resolve(
            requested = LockScreenLayoutOption.EXECUTIVE_DECK,
            matchedAppLayout = AppLayoutOption.FLOATING_PILL,
            isLayoutsUnlocked = false
        )
        assertEquals(LockScreenLayoutOption.CLASSIC_WALKIE, resolved)
    }

    @Test
    fun everyAppThemeProvidesLockScreenGradientColors() {
        AppThemeOption.entries.forEach { theme ->
            val (top, mid, bottom) = theme.lockScreenGradientColors()
            assertNotEquals(0f, top.alpha)
            assertNotEquals(0f, mid.alpha)
            assertNotEquals(0f, bottom.alpha)
        }
    }
}
