package com.omersusin.ruta

import com.omersusin.ruta.ui.home.formatScaleDistance
import com.omersusin.ruta.ui.home.niceScaleMeters
import org.junit.Assert.assertEquals
import org.junit.Test

class MapScaleTest {

    @Test
    fun `scale uses the largest one two five step that fits the bar`() {
        assertEquals(1000.0, niceScaleMeters(10.0, 100f), 0.0)
        assertEquals(2000.0, niceScaleMeters(20.0, 100f), 0.0)
        assertEquals(2000.0, niceScaleMeters(30.0, 100f), 0.0)
        assertEquals(5000.0, niceScaleMeters(60.0, 100f), 0.0)
        assertEquals(50.0, niceScaleMeters(0.5, 100f), 0.0)
    }

    @Test
    fun `scale ignores invalid zoom values`() {
        assertEquals(0.0, niceScaleMeters(0.0, 100f), 0.0)
        assertEquals(0.0, niceScaleMeters(-1.0, 100f), 0.0)
        assertEquals(0.0, niceScaleMeters(10.0, 0f), 0.0)
    }

    @Test
    fun `scale distance picks readable units`() {
        assertEquals("2 km", formatScaleDistance(2000.0))
        assertEquals("500 m", formatScaleDistance(500.0))
        assertEquals("50 cm", formatScaleDistance(0.5))
    }
}
