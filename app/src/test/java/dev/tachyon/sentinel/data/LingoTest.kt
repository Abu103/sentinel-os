package dev.tachyon.sentinel.data

import java.time.DayOfWeek
import java.time.Month
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LingoTest {
    @AfterTest fun english() { Lingo.pt = false }

    private fun pt(text: String) = Lingo.run { pt = true; tr(text) }

    @Test fun everyLineHasOneTranslationWithTheSameBlanks() {
        val rows = javaClass.getResourceAsStream("/i18n/pt-BR.tsv")!!.bufferedReader().readLines().filter { it.isNotBlank() }
        assertTrue(rows.size > 1000)
        rows.forEach { assertEquals(2, it.split('\t').size, it) }
        assertEquals(rows.size, Lingo.entries.size, "a line is in the table twice")
        Lingo.entries.forEach { (en, pt) -> assertEquals(en.split("{}").size, pt.split("{}").size, en) }
    }

    @Test fun linesPartsAndNumbersTranslate() {
        assertEquals("BOM DIA", pt("GOOD MORNING"))
        assertEquals("CHUVA EM 12 MIN", pt("RAIN IN 12 MIN"))
        assertEquals("LAYOUT TRAVADO // DESTRAVE EM CONFIGURAÇÕES › INÍCIO", pt("LAYOUT LOCKED // UNLOCK IN SETTINGS › HOME"))
        assertEquals("SEM CLIMA AINDA · DIGITE UMA CIDADE EM CLIMA OU PERMITA A LOCALIZAÇÃO", pt("NO WEATHER YET · TYPE A CITY IN ATMOS OR ALLOW LOCATION"))
        assertEquals("APLICAR LIMELIGHT", pt("APPLY LIMELIGHT"))
        assertEquals("APLICAR ÓRBITA", pt("APPLY ORBIT"))
    }

    @Test fun sentinelsNamesGetPortugueseNamesOfTheirOwn() {
        assertEquals("SINAIS", pt("SIGNALS"))
        assertEquals("ARSENAL", pt("INDEX"))
        assertEquals("APPS", pt("UNITS"))
        assertEquals("BACKUP", pt("BACKUP"))
        assertEquals("BASE DESLIGADA: O PUXADOR APPS E DESLIZAR PARA CIMA AINDA ABREM O ARSENAL", pt("DOCK OFF: THE UNITS HANDLE AND A SWIPE UP STILL OPEN THE INDEX"))
    }

    @Test fun theUsersOwnTextStaysAsItIs() {
        assertEquals("Camera", pt("Camera"))
        // "{} TO {}" only takes numbers, so this is not "SWIPE UP ATÉ OPEN"
        assertEquals("SWIPE UP TO OPEN", pt("SWIPE UP TO OPEN"))
        assertEquals("9 ATÉ 5", pt("9 TO 5"))
    }

    @Test fun checkupTipsAndUnavailableMessagesTranslate() {
        val tip = "HEALTHY. KEEPING IT BETWEEN 20% AND 80% WHEN YOU CAN, AND OFF THE CHARGER ONCE FULL, KEEPS IT THAT WAY LONGER."
        assertTrue(pt(tip) != tip)
        assertEquals("SAUDÁVEL. MANTER ENTRE 20% E 80% QUANDO PUDER, E FORA DO CARREGADOR QUANDO CHEIO, CONSERVA ISSO POR MAIS TEMPO.", pt(tip))
        assertEquals("CHECKUP INDISPONÍVEL", pt("CHECKUP UNAVAILABLE"))
        assertEquals("NÃO FOI POSSÍVEL LER O CELULAR · TENTE DE NOVO", pt("COULD NOT READ THE PHONE · TRY AGAIN"))
    }

    @Test fun englishStaysEnglish() = assertEquals("GOOD MORNING", Lingo.tr("GOOD MORNING"))

    @Test fun daysAndMonthsFollowTheLanguage() {
        assertEquals("MON", Lingo.day(DayOfWeek.MONDAY))
        Lingo.pt = true
        assertEquals("SEG", Lingo.day(DayOfWeek.MONDAY))
        assertEquals("SEGUNDA-FEIRA", Lingo.day(DayOfWeek.MONDAY, full = true))
        assertEquals("DEZ", Lingo.month(Month.DECEMBER))
    }

    @Test fun autoFollowsThePhone() {
        assertTrue(Language.AUTO.isPt(Locale.forLanguageTag("pt-BR")))
        assertTrue(!Language.AUTO.isPt(Locale.US))
        assertTrue(!Language.ENGLISH.isPt(Locale.forLanguageTag("pt-BR")))
        assertTrue(Language.PORTUGUESE.isPt(Locale.US))
    }
}
