package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class SentenceTest {
    @Test fun descriptionsReadAsSentences() {
        assertEquals("Drawn in the accent", sentence("DRAWN IN THE ACCENT"))
        assertEquals("Off · press GO to open the first match", sentence("OFF · PRESS GO TO OPEN THE FIRST MATCH"))
        assertEquals("Weather from Open-Meteo. No key needed", sentence("WEATHER FROM OPEN-METEO. NO KEY NEEDED"))
    }

    @Test fun namesAcronymsAndPathsKeepTheirCapitals() {
        assertEquals("Dock off: a swipe up still opens the INDEX", sentence("DOCK OFF: A SWIPE UP STILL OPENS THE INDEX"))
        assertEquals("Layout locked // unlock in SETTINGS › HOME", sentence("LAYOUT LOCKED // UNLOCK IN SETTINGS › HOME"))
        assertEquals("Keyline icons · MIT · Streamline Core · CC BY 4.0", sentence("KEYLINE ICONS · MIT · STREAMLINE CORE · CC BY 4.0"))
        assertEquals("Invalid // use #RRGGBB", sentence("INVALID // USE #RRGGBB"))
        assertEquals("Full in 1h 20m · unit TACHY-01", sentence("FULL IN 1H 20M · UNIT TACHY-01"))
    }

    @Test fun portugueseNamesKeepTheirCapitals() =
        assertEquals("Base desligada: o puxador apps e deslizar para cima ainda abrem o ARSENAL", sentence("BASE DESLIGADA: O PUXADOR APPS E DESLIZAR PARA CIMA AINDA ABREM O ARSENAL"))

    @Test fun textWithSmallLettersIsLeftAlone() = assertEquals("Already mixed CASE", sentence("Already mixed CASE"))
}
