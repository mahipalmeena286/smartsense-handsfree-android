package com.smartsense.handsfree.ui.i18n

import com.smartsense.handsfree.data.model.AppLanguage
import com.smartsense.handsfree.data.model.ControlAction
import com.smartsense.handsfree.data.model.ControlMode
import com.smartsense.handsfree.data.model.EyeGesture
import com.smartsense.handsfree.data.model.HandGesture
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsTest {

    @Test
    fun resolveIsHindi_respectsExplicitAndSystemLocale() {
        assertTrue(resolveIsHindi(AppLanguage.HINDI, "en"))
        assertFalse(resolveIsHindi(AppLanguage.ENGLISH, "hi"))
        assertTrue(resolveIsHindi(AppLanguage.SYSTEM, "hi"))
        assertFalse(resolveIsHindi(AppLanguage.SYSTEM, "en"))
    }

    @Test
    fun stringsFor_returnsDistinctHindiAndEnglishTranslations() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val hi = stringsFor(AppLanguage.HINDI)

        assertFalse(en.isHindi)
        assertTrue(hi.isHindi)
        assertEquals("Home", en.navHome)
        assertEquals("होम", hi.navHome)

        ControlMode.entries.forEach { assertTrue(hi.controlMode(it).isNotBlank()) }
        ControlAction.entries.forEach { assertTrue(hi.controlAction(it).isNotBlank()) }
        EyeGesture.entries.forEach { assertTrue(hi.eyeGesture(it).isNotBlank()) }
        HandGesture.entries.forEach { assertTrue(hi.handGesture(it).isNotBlank()) }
        ScrollSpeedPreset.entries.forEach { assertTrue(hi.scrollPreset(it).isNotBlank()) }
    }
}
