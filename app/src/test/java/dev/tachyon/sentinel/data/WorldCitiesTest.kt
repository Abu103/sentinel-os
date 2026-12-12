package dev.tachyon.sentinel.data

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class WorldCitiesTest {
    private val rio = City("RIO DE JANEIRO", "America/Sao_Paulo")

    @Test fun quickPicksHaveRealZones() = WorldCities.forEach { ZoneId.of(it.zone) }

    @Test fun pickingKeepsOneToFourInOrder() {
        val s = Settings()
        assertEquals(listOf("LONDON", "NEW YORK", "TOKYO", "SYDNEY"), s.worldTimes.map { it.name })
        assertEquals(s, s.toggleCity(rio)) // four already
        val three = s.toggleCity(City("TOKYO", "Asia/Tokyo"))
        assertEquals(listOf("LONDON", "NEW YORK", "SYDNEY", "RIO DE JANEIRO"), three.toggleCity(rio).worldTimes.map { it.name })
        val one = Settings(worldTimes = listOf(rio))
        assertEquals(one, one.toggleCity(rio)) // the last one stays
    }

    @Test fun aSearchGivesThePlaceAndItsZone() {
        assertEquals(City("CURITIBA", "America/Sao_Paulo"), parseCity("""{"results":[{"name":"Curitiba","latitude":-25.4,"longitude":-49.3,"timezone":"America/Sao_Paulo"}]}"""))
        assertEquals(null, parseCity("""{"results":[{"name":"Nowhere"}]}"""))
        assertEquals(null, parseCity("""{"results":[{"name":"Bad","timezone":"Mars/Olympus"}]}"""))
        assertEquals(null, parseCity("""{"generationtime_ms":0.4}"""))
    }
}
