package com.omersusin.ruta

import com.omersusin.ruta.data.DistanceUnits
import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceUnitsTest {

    @Test
    fun estimatedMeters_usesStride() {
        assertEquals(6224.4, DistanceUnits.estimatedMeters(8412L, 0.74f), 0.001)
    }

    @Test
    fun metersToKm() {
        assertEquals(6.2244, DistanceUnits.metersToKm(6224.4), 0.0001)
    }

    @Test
    fun metersToMiles_isExactDefinition() {
        assertEquals(1.0, DistanceUnits.metersToMiles(1609.344), 0.0001)
    }
}
