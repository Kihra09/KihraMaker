package com.kihra.maker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    @Test
    fun sharedSettingsKeepOnlyEngineOnlyOptionsOfTheGame() {
        val game = GameSettings(fpsCap = 60, joystick = false, safeMode = true, pathCache = true, renderScale = 1.5f, gameFont = "fira")
        val shared = GameSettings(fpsCap = 30, joystick = true, controlsScale = 120)
        val r = game.sharedWith(shared)
        assertEquals(60, r.fpsCap)
        assertTrue(r.joystick)
        assertEquals(120, r.controlsScale)
        assertTrue(r.safeMode)
        assertTrue(r.pathCache)
        assertEquals(1.5f, r.renderScale, 0f)
        assertEquals("fira", r.gameFont)
    }

    @Test
    fun engineOnlyFromCopiesJustThoseOptions() {
        val base = GameSettings(fpsCap = 30)
        val other = GameSettings(fpsCap = 60, safeMode = true, renderScale = 2f)
        val r = base.engineOnlyFrom(other)
        assertEquals(60, r.fpsCap)
        assertTrue(r.safeMode)
        assertEquals(2f, r.renderScale, 0f)
    }

    @Test
    fun settingsSurviveJson() {
        val s = GameSettings(scaleMode = ScaleMode.STRETCH, fpsCap = 30, joystick = true, padMap = "1:2", gestures = "tap:3", pathCache = true)
        val back = GameSettings.fromJson(s.toJson())
        assertEquals(s, back)
    }

    @Test
    fun everyEngineHasAFamily() {
        val families = Rgss.values().map { it.family }.toSet()
        assertTrue(families.containsAll(listOf("XP", "VX", "VXACE", "WEB", "OLD")))
        assertEquals(Rgss.MV.family, Rgss.MZ.family)
        assertFalse(Rgss.XP.family == Rgss.VX.family)
    }
}
