package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals

class SignalsTest {
    private fun sig(key: String, pkg: String, user: Int = 0, ongoing: Boolean = false, summary: Boolean = false, time: Long = 0, media: Boolean = false) =
        Signal(key, pkg, user, "T", "x", time, ongoing, summary, media)

    @Test fun relevantSkipsOngoingAndSummariesNewestFirst() {
        val list = listOf(sig("a", "p", time = 1), sig("b", "p", ongoing = true), sig("c", "p", summary = true), sig("d", "q", time = 5))
        assertEquals(listOf("d", "a"), relevant(list).map { it.key })
    }

    @Test fun relevantCollapsesDuplicateKeysKeepingTheNewest() {
        val older = sig("x", "chat", time = 1).copy(title = "OLD")
        val newer = sig("x", "chat", time = 5).copy(title = "NEW")
        val out = relevant(listOf(older, sig("y", "mail", time = 3), newer))
        assertEquals(listOf("x", "y"), out.map { it.key })
        assertEquals("NEW", out.first().title)
    }

    @Test fun signalRowsScopesKeysBySectionSoTheSameAppCanHeadTwoSections() {
        val recent = listOf(sig("r1", "chat", time = 2), sig("r2", "chat", time = 1))
        val older = listOf(sig("o1", "chat", time = 20), sig("o2", "chat", time = 10))
        val a = signalRows(recent, emptySet(), true, "recent")
        val b = signalRows(older, emptySet(), true, "older")
        assertEquals(listOf("recent:group:chat/0"), a.map { it.key })
        assertEquals(listOf("older:group:chat/0"), b.map { it.key })
        assertEquals(2, (a + b).map { it.key }.distinct().size)
        // default callers keep the original unscoped keys
        assertEquals(listOf("group:chat/0"), signalRows(recent, emptySet(), true).map { it.key })
        // open groups scope their child rows too
        assertEquals(listOf("recent:group:chat/0", "recent:r1", "recent:r2"), signalRows(recent, setOf("chat/0"), true, "recent").map { it.key })
    }

    @Test fun mediaIsShownAsThePlayerNotAsASignal() {
        assertEquals(listOf("a"), relevant(listOf(sig("a", "p"), sig("m", "music", media = true))).map { it.key })
    }

    @Test fun appNameUsesLabelWithReadableSystemNames() {
        assertEquals("Screenshot", appName("com.samsung.android.app.smartcapture", "Smart capture"))
        assertEquals("Bank", appName("com.bank", "Bank"))
        assertEquals("com.bank", appName("com.bank", null))
    }

    @Test fun countTilesSortSignalsByKind() {
        val list = listOf(sig("a", "p").copy(missed = true), sig("b", "p").copy(code = "4821"), sig("c", "p").copy(parcel = 2), sig("d", "p").copy(parcel = 0), sig("e", "p"))
        assertEquals(listOf(5, 1, 1, 2), SignalKind.entries.map { k -> list.count { it.isOf(k) } })
        assertEquals(listOf("c", "d"), list.filter { it.isOf(SignalKind.PARCELS) }.map { it.key })
    }

    @Test fun alertedAppsMatchPackageAndUser() {
        val personal = AppEntry("p/.M#0", "p", "P", 0); val work = AppEntry("p/.M#10", "p", "P", 10); val other = AppEntry("q/.M#0", "q", "Q", 0)
        assertEquals(mapOf(work.key to 1), alerted(listOf(personal, work, other), listOf(sig("a", "p", user = 10))))
    }

    // five messages from one person arrive as one notification; the badge still says five
    @Test fun aChatCountsItsMessages() {
        assertEquals(5, messageCount(number = 5, listed = 3))
        assertEquals(3, messageCount(number = 0, listed = 3))
        assertEquals(1, messageCount(number = 0, listed = 0))
        val chat = AppEntry("w/.M#0", "w", "W", 0)
        assertEquals(mapOf(chat.key to 7), alerted(listOf(chat), listOf(sig("a", "w").copy(count = 5), sig("b", "w").copy(count = 2))))
    }

    // the badge shows how many signals an app has waiting
    @Test fun alertedAppsCountTheirSignals() {
        val chat = AppEntry("c/.M#0", "c", "C", 0)
        assertEquals(mapOf(chat.key to 3), alerted(listOf(chat), listOf(sig("a", "c"), sig("b", "c"), sig("d", "c"))))
    }

    @Test fun pinnedSignalsComeFirstAndOutliveTheirNotification() {
        val live = listOf(sig("a", "chat", time = 5), sig("b", "mail", time = 4))
        val pins = listOf(sig("w", "weather", time = 1).pin(), live[1].pin())
        val (pinned, rest) = pinnedFirst(live, pins)
        assertEquals(listOf("w", "b"), pinned.map { it.key })
        // the weather app cleared its notification: the kept copy stays, marked gone; mail is still live
        assertEquals(listOf(true, false), pinned.map { it.gone })
        assertEquals(listOf("a"), rest.map { it.key })
    }

    @Test fun pinningTwiceUnpinsAndNewPinsGoOnTop() {
        val a = sig("a", "chat"); val b = sig("b", "mail")
        val pins = togglePin(togglePin(emptyList(), a), b)
        assertEquals(listOf("b", "a"), pins.map { it.key })
        assertEquals(listOf("a"), togglePin(pins, b).map { it.key })
    }

    @Test fun clearLeavesPinsAlone() {
        val live = listOf(sig("a", "chat"), sig("b", "mail"), sig("c", "parcel"))
        assertEquals(listOf("a", "b"), toClear(live, listOf(live[2].pin())).map { it.key })
    }

    @Test fun agoReadsLikeTheHud() {
        val now = 10_000_000_000L
        assertEquals(listOf("NOW", "2M", "59M", "1H", "23H", "2D"),
            listOf(0L, 2L, 59L, 60L, 23L * 60 + 59, 2L * 1440).map { agoText(now, now - it * 60_000) })
    }

    @Test fun loginCodesAreFoundNextToTheirWord() {
        assertEquals("482913", loginCode("Bank", "Your verification code is 482913"))
        assertEquals("123456", loginCode("", "Seu código de acesso: 123 456"))
        assertEquals("725193", loginCode("", "G-725193 is your Google verification code."))
        assertEquals("4821", loginCode("Login", "Use 4821 to sign in. Don't share this code"))
    }

    @Test fun amountsPhonesAndTextsWithoutACodeWordAreNotCodes() {
        assertEquals("", loginCode("Pix", "Pix de R$ 1500 recebido"))
        assertEquals("", loginCode("", "Code ready, call 11 98765-4321"))
        assertEquals("", loginCode("Seu código", "Total: R$ 1500"))
        assertEquals("", loginCode("", "Your code: 12.50"))
        assertEquals("", loginCode("Ana", "See you at 1530 tomorrow"))
    }

    @Test fun missedCallsAreKnownByCategoryOrWords() {
        kotlin.test.assertTrue(isMissedCall("missed_call", "Ana", ""))
        kotlin.test.assertTrue(isMissedCall(null, "Chamada perdida", "Ana"))
        kotlin.test.assertTrue(isMissedCall("call", "1 missed call", "Ana"))
        kotlin.test.assertFalse(isMissedCall("msg", "Ana", "Call me later"))
    }

    @Test fun shopNotificationsBecomeParcels() {
        assertEquals(3, parcelStep("com.shopee.br", "Shopee", "Seu pedido saiu para entrega"))
        assertEquals(2, parcelStep("com.mercadolibre", "", "Your package is in transit"))
        assertEquals(1, parcelStep("com.other.shop", "Pedido #123", "Seu pedido foi enviado"))
        assertEquals(0, parcelStep("com.zzkko", "", "Pedido confirmado!"))
    }

    @Test fun aliExpressStepsAreRead() {
        val ali = "com.alibaba.aliexpresshd"
        assertEquals(2, parcelStep(ali, "AliExpress", "Seu pacote chegou ao centro de triagem"))
        assertEquals(2, parcelStep(ali, "Atualização do pedido", "Seu pacote foi liberado pela alfândega e está em desembaraço"))
        assertEquals(1, parcelStep(ali, "AliExpress", "Seu pacote foi entregue à transportadora"))
        assertEquals(3, parcelStep(ali, "AliExpress", "Seu pacote está disponível para retirada"))
        assertEquals(4, parcelStep(ali, "AliExpress", "Seu pacote foi entregue"))
        assertEquals(4, parcelStep("com.amazon.mShop.android.shopping", "", "Your package was delivered"))
        assertEquals(-1, parcelStep(ali, "AliExpress", "Ofertas de Natal com até 70% off"))
    }

    @Test fun chatsAndPlainTextAreNotParcels() {
        assertEquals(-1, parcelStep("com.whatsapp", "Ana", "Seu pedido saiu para entrega"))
        assertEquals(-1, parcelStep("com.other.app", "Ana", "I'm on the way"))
        assertEquals(-1, parcelStep("com.shopee.br", "Shopee", "Flash sale today"))
    }

    @Test fun quietHoursWrapPastMidnight() {
        assertEquals(true, inQuietHours(23, 22, 7)); assertEquals(true, inQuietHours(3, 22, 7)); assertEquals(false, inQuietHours(7, 22, 7)); assertEquals(false, inQuietHours(12, 22, 7))
        assertEquals(true, inQuietHours(13, 13, 15)); assertEquals(false, inQuietHours(15, 13, 15))
        assertEquals(true, Settings(quietHours = true).silentAt(23)); assertEquals(false, Settings(quietHours = false).silentAt(23)); assertEquals(true, Settings(silent = true).silentAt(12))
    }

    @Test fun starredPeopleComeFirstAndQuietAppsGo() {
        val a = sig("a", "chat").copy(title = "Leo"); val b = sig("b", "chat").copy(title = "Ana"); val c = sig("c", "shop")
        assertEquals(listOf("b", "a", "c"), peopleFirst(listOf(a, b, c), setOf("ANA")).map { it.key })
        assertEquals(listOf("a", "b"), listOf(a, b, c).heard(Settings(quietApps = setOf("shop"))).map { it.key })
    }
}
