package com.jlsw.calorietracker.core.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortionGuideTest {

    @Test
    fun `rice units scale with user custom bowl grams`() {
        val units = PortionGuide.unitsForFood(
            category = "主食谷物",
            foodName = "白米饭（熟）",
            defaultUnitLabel = "碗",
            defaultUnitGrams = 180,
            customBowlGrams = 200
        )
        val standardBowl = units.first { it.label == "标准碗" }
        assertEquals(200.0, standardBowl.grams, 0.1)
        assertTrue(units.any { it.label == "克" && it.grams == 1.0 })
    }

    @Test
    fun `visual reference guide contains bowl fist palm and spoon references`() {
        val refs = PortionGuide.VISUAL_REFERENCES
        assertTrue(refs.size >= 5)
        assertTrue(refs.any { it.title.contains("饭碗") })
        assertTrue(refs.any { it.title.contains("拳头") })
        assertTrue(refs.any { it.title.contains("掌心") })
    }
}
