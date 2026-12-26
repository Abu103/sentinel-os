package dev.tachyon.sentinel.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class IndexLogicTest {
    private fun app(name: String, user: Int = 0) = AppEntry("pkg.${name.lowercase()}/.Main#$user", "pkg.${name.lowercase()}", name, user)
    private val calc = app("Calculator"); private val gmail = app("Gmail"); private val maps = app("Maps"); private val phone = app("Phone")
    private val all = listOf(phone, maps, calc, gmail)
    private fun names(list: List<AppEntry>) = list.map { it.name }

    @Test fun sortsAzZaUsageCustom() {
        assertEquals(listOf("Calculator", "Gmail", "Maps", "Phone"), names(visibleApps(all, Settings(), "", true, emptyMap())))
        assertEquals(listOf("Phone", "Maps", "Gmail", "Calculator"), names(visibleApps(all, Settings(sort = Sort.ZA), "", true, emptyMap())))
        val uses = mapOf(maps.key to 5, phone.key to 2)
        assertEquals(listOf("Maps", "Phone", "Calculator", "Gmail"), names(visibleApps(all, Settings(sort = Sort.USAGE), "", true, uses)))
        val custom = Settings(sort = Sort.CUSTOM, order = listOf(phone.key, gmail.key))
        assertEquals(listOf("Phone", "Gmail", "Calculator", "Maps"), names(visibleApps(all, custom, "", true, emptyMap())))
    }

    @Test fun smartSortsByLastLaunchThenUsesThenLabel() {
        val smart = Settings(sort = Sort.SMART)
        assertEquals(listOf("Calculator", "Gmail", "Maps", "Phone"), names(visibleApps(all, smart, "", true, emptyMap())))
        val lasts = mapOf(maps.key to 200L, phone.key to 200L, gmail.key to 300L)
        val uses = mapOf(maps.key to 5, phone.key to 1, gmail.key to 0, calc.key to 10)
        assertEquals(listOf("Gmail", "Maps", "Phone", "Calculator"), names(visibleApps(all, smart, "", true, uses, lasts)))
    }

    @Test fun recentKeysSkipsHiddenPrivateAndMissing() {
        val s = Settings(hidden = listOf("h"), privateApps = listOf("p"))
        val lasts = mapOf("a" to 1L, "b" to 5L, "h" to 9L, "p" to 8L, "gone" to 10L, "c" to 2L, "d" to 3L, "e" to 4L)
        val installed = setOf("a", "b", "c", "d", "e", "h", "p")
        assertEquals(listOf("b", "e", "d", "c"), recentKeys(lasts, s, installed))
        assertEquals(listOf("b", "e"), recentKeys(lasts, s, installed, n = 2))
    }

    @Test fun queryMatchesLabelAndName() {
        val s = Settings(labels = mapOf(gmail.key to "WORK MAIL"))
        assertEquals(listOf("Gmail"), names(visibleApps(all, s, "mail", true, emptyMap())))
        assertEquals(listOf("Gmail"), names(visibleApps(all, s, "GMAIL", true, emptyMap())))
        assertEquals("WORK MAIL", gmail.label(s))
        assertEquals("MAPS", maps.label(s))
    }

    @Test fun hiddenExcludedUnlessUnlockedAndAllowed() {
        val s = Settings(hidden = listOf(maps.key))
        assertEquals(emptyList(), names(visibleApps(all, s, "maps", false, emptyMap())))
        assertEquals(true, "Maps" in names(visibleApps(all, s.copy(listHidden = true), "", true, emptyMap())))
        assertEquals(listOf("Maps"), names(visibleApps(all, s, "maps", true, emptyMap())))
        assertEquals(emptyList(), names(visibleApps(all, s.copy(hiddenSearch = false), "maps", true, emptyMap())))
        assertEquals(false, "Maps" in names(visibleApps(all, s, "", true, emptyMap())))
    }

    @Test fun favFilterKeepsFavoritesOnly() {
        val s = Settings(favs = listOf(phone.key, calc.key), favFilter = true)
        assertEquals(listOf("Calculator", "Phone"), names(visibleApps(all, s, "", true, emptyMap())))
    }

    @Test fun dockSkipsHiddenAndMissingAndCapsAtFive() {
        val many = (1..7).map { app("App$it") }
        val s = Settings(favs = listOf("gone/.X#0", many[0].key) + many.drop(1).map { it.key }, hidden = listOf(many[1].key))
        assertEquals(listOf("App1", "App3", "App4", "App5", "App6"), names(dockApps(many, s)))
    }

    @Test fun prunesMissingApps() {
        val s = Settings(favs = listOf(maps.key, "gone/.X#0"), hidden = listOf("gone/.X#0"), order = listOf("gone/.X#0", phone.key),
            labels = mapOf("gone/.X#0" to "OLD", phone.key to "CALL"))
        val p = s.pruned(all.map { it.key }.toSet())
        assertEquals(listOf(maps.key), p.favs)
        assertEquals(listOf(phone.key), Settings(dock = listOf(phone.key, "gone/.X#0")).pruned(setOf(phone.key)).dock)
        assertEquals(emptyList(), p.hidden)
        assertEquals(listOf(phone.key), p.order)
        assertEquals(mapOf(phone.key to "CALL"), p.labels)
    }

    @Test fun workProfileAppsAreDistinct() {
        val personal = app("Gmail", 0); val work = app("Gmail", 10)
        assertNotEquals(personal.key, work.key)
        assertEquals(2, visibleApps(listOf(personal, work), Settings(), "", true, emptyMap()).size)
    }

    @Test fun filtersResetOnOpenUnlessRemembered() {
        val filtered = Settings(catFilter = AppCategory.GAMES, favFilter = true, sort = Sort.ZA)
        assertEquals(Settings(sort = Sort.ZA), filtered.freshIndex())
        assertEquals(filtered.copy(keepFilters = true), filtered.copy(keepFilters = true).freshIndex())
    }

    @Test fun alphabetJumpsToTheFirstAppOfEachLetter() {
        assertEquals(mapOf('#' to 0, 'A' to 1, 'C' to 3), letterIndex(listOf("99 TAXI", "AMAZON", "ALIEXPRESS", "CHROME")))
        assertEquals('#', letterOf("Ícone".drop(1).let { "_x" }))
        assertEquals('E', letterOf("éclair"))
    }

    @Test fun favoritesHaveNoCapButTheDockStopsAtFive() {
        val six = Settings(favs = (1..5).map { "k$it" }).toggleFav("k6")
        assertEquals((1..6).map { "k$it" }, six.favs)
        assertEquals((1..5).map { "k$it" }, six.dockKeys)
        assertEquals(emptyList(), Settings().toggleFav("a").dockKeys) // favoriting never adds to the dock
    }

    @Test fun removingFromTheDockKeepsTheFavorite() {
        val s = Settings(favs = listOf("a", "b")).toggleDock("a")
        assertEquals(listOf("a", "b"), s.favs)
        assertEquals(listOf("b"), s.dockKeys)
    }

    @Test fun unfavoritingLeavesTheDockAlone() {
        val s = Settings(favs = listOf("a", "b")).toggleFav("a")
        assertEquals(listOf("b"), s.favs)
        assertEquals(listOf("a", "b"), s.dockKeys)
    }

    @Test fun dockTakesAppsThatAreNotFavorites() {
        assertEquals(listOf("x"), Settings().toggleDock("x").dockKeys)
        assertEquals(emptyList(), Settings().toggleDock("x").favs)
        val full = Settings(dock = (1..5).map { "k$it" })
        assertEquals(full, full.toggleDock("k6"))
        assertEquals(listOf("k2", "k1", "k3", "k4", "k5"), full.moveInDock("k2", -1).dockKeys)
    }

    @Test fun replaceKeepsTheSlotAndTheFavorite() {
        val s = Settings(favs = listOf("a", "b", "c"), dock = listOf("a", "b", "c"))
        assertEquals(listOf("a", "x", "c"), s.replaceInDock("b", "x").dockKeys)
        assertEquals(listOf("a", "b", "c"), s.replaceInDock("b", "x").favs)
        assertEquals(listOf("a", "c"), s.replaceInDock("b", "c").dockKeys) // never twice
    }

    @Test fun moveSwapsNeighboursAndClampsAtEdges() {
        val l = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), l.move("b", -1))
        assertEquals(listOf("a", "c", "b"), l.move("b", 1))
        assertEquals(l, l.move("a", -1))
        assertEquals(l, l.move("c", 1))
        assertEquals(l, l.move("zz", 1))
    }

    @Test fun hiddenFavoritesDontCountTowardCap() {
        val five = Settings(favs = (1..5).map { "k$it" }, hidden = listOf("k3"))
        assertEquals((1..6).map { "k$it" }, five.toggleFav("k6").favs)
    }

    @Test fun cleanLabelEnforcesRules() {
        assertEquals("WORK MAIL", cleanLabel("work mail"))
        assertEquals("ABCDEFGHIJKL", cleanLabel("abcdefghijklmnop"))
        assertEquals("ATT", cleanLabel("AT&T."))
    }

    @Test fun blankLabelRemovesKey() {
        val s = Settings(labels = mapOf("a" to "OLD"))
        assertEquals(mapOf("a" to "NEW"), s.withLabel("a", " new ").labels)
        assertEquals(emptyMap(), s.withLabel("a", "   ").labels)
    }

    @Test fun categorizeUsesDeclaredThenNameHints() {
        assertEquals(AppCategory.GAMES, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_GAME))
        assertEquals(AppCategory.MEDIA, categorize("com.spotify.music", "Spotify", -1))
        assertEquals(AppCategory.MEDIA, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(AppCategory.SOCIAL, categorize("com.whatsapp", "WhatsApp", -1))
        assertEquals(AppCategory.SOCIAL, categorize("com.x", "Whatever", android.content.pm.ApplicationInfo.CATEGORY_NEWS))
        assertEquals(AppCategory.MONEY, categorize("com.bradesco", "Bradesco", -1))
        assertEquals(AppCategory.MONEY, categorize("com.alibaba.aliexpresshd", "AliExpress", -1))
        assertEquals(AppCategory.HEALTH, categorize("com.strava", "Strava", -1))
        assertEquals(AppCategory.TRAVEL, categorize("com.ubercab", "Uber", -1))
        assertEquals(AppCategory.PHOTOS, categorize("com.sec.android.app.camera", "Camera", -1))
        assertEquals(AppCategory.TOOLS, categorize("com.x.y", "Calculator", -1))
    }

    @Test fun categoriesReadLikeTheSamsungRooms() {
        assertEquals(listOf("SOCIAL & NEWS", "MUSIC & VIDEO", "PHOTOS", "GAMES", "TRAVEL & MAPS", "PRODUCTIVITY", "MONEY & SHOPPING", "HEALTH & FITNESS", "TOOLS & MORE"),
            AppCategory.entries.map { it.title })
    }

    @Test fun oldCategoryNamesStillLoad() {
        val s = decodeSettings("""{"catFilter":"AUDIO","categories":{"a":"MAPS","b":"OTHER","c":"IMAGE","d":"NEWS"}}""")
        assertEquals(AppCategory.MEDIA, s.catFilter)
        assertEquals(mapOf("a" to AppCategory.TRAVEL, "b" to AppCategory.TOOLS, "c" to AppCategory.PHOTOS, "d" to AppCategory.SOCIAL), s.categories)
    }

    @Test fun videoAppsAreKnownForThePlayerPreview() {
        assertEquals(true, isVideoApp("com.google.android.youtube"))
        assertEquals(false, isVideoApp("com.spotify.music"))
        assertEquals(false, isVideoApp("com.google.android.apps.youtube.music"))
        assertEquals(false, isVideoApp("app.morphe.android.apps.youtube.music"))
    }

    @Test fun theCoverShapeTellsVideoFromMusic() {
        // a square song in YouTube Music, a wide MV in it, and a wide video from a client with no video word in its name
        assertEquals(false, isVideo("com.google.android.apps.youtube.music", 544, 544))
        assertEquals(true, isVideo("com.google.android.apps.youtube.music", 1280, 720))
        assertEquals(true, isVideo("dev.some.yuno", 1280, 720))
        assertEquals(false, isVideo("com.google.android.youtube", 720, 720))
        // no cover: the app decides
        assertEquals(true, isVideo("com.google.android.youtube", 0, 0))
        assertEquals(false, isVideo("com.spotify.music", 0, 0))
    }

    @Test fun categoryFilterAndTypeSort() {
        val spotify = AppEntry("s/.M#0", "com.spotify.music", "Spotify", 0, AppCategory.MEDIA)
        val yt = AppEntry("y/.M#0", "com.google.android.youtube", "YouTube", 0, AppCategory.MEDIA)
        val deezer = AppEntry("d/.M#0", "deezer.android", "Deezer", 0, AppCategory.MEDIA)
        val list = listOf(yt, spotify, deezer, calc)
        assertEquals(listOf("Deezer", "Spotify", "YouTube"), names(visibleApps(list, Settings(catFilter = AppCategory.MEDIA), "", true, emptyMap())))
        assertEquals(listOf("Deezer", "Spotify", "YouTube", "Calculator"), names(visibleApps(list, Settings(sort = Sort.TYPE), "", true, emptyMap())))
    }

    @Test fun manualTypeOverridesAutomatic() {
        val bank = AppEntry("b/.M#0", "com.bank", "Bradesco", 0, AppCategory.TOOLS)
        val s = Settings(categories = mapOf(bank.key to AppCategory.WORK), catFilter = AppCategory.WORK)
        assertEquals(AppCategory.WORK, bank.type(s))
        assertEquals(listOf("Bradesco"), names(visibleApps(listOf(bank, calc), s, "", true, emptyMap())))
        assertEquals(AppCategory.TOOLS, bank.type(Settings()))
    }

    @Test fun weatherAppPrefersKnownApps() {
        val samsung = AppEntry("w/.M#0", "com.sec.android.daemonapp", "Weather", 0)
        val other = AppEntry("o/.M#0", "com.example.weatherpro", "Weather Pro", 0)
        assertEquals(samsung, weatherApp(listOf(app("Chat"), other, samsung)))
        assertEquals(other, weatherApp(listOf(app("Chat"), other)))
        assertEquals("Clima", weatherApp(listOf(app("Clima")))?.name)
        assertEquals(null, weatherApp(listOf(app("Chat"), app("Maps"))))
    }

    @Test fun hiddenAppsAreLeftOutOfTheCount() {
        val apps = listOf(app("Chrome"), app("Docs"), app("Vault"))
        assertEquals(3, unitCount(apps, Settings()))
        assertEquals(2, unitCount(apps, Settings(hidden = listOf(apps[2].key))))
    }

    @Test fun focusSearchShowsOnlyTheLetter() {
        val list = listOf(app("Camera"), app("Bank"), app("Clock"), app("Évora"), app("99 Taxi"))
        val s = Settings(labels = mapOf(list[1].key to "Coins"))
        assertEquals(listOf("Camera", "Bank", "Clock"), underLetter(list, s, 'C').map { it.name })
        assertEquals(listOf("Évora"), underLetter(list, s, 'E').map { it.name })
        assertEquals(listOf("99 Taxi"), underLetter(list, s, '#').map { it.name })
        assertEquals(false, Settings().focusSearch); assertEquals(FocusLook.TILES, Settings().focusLook)
    }

    @Test fun autoLaunchMatchesUniquePartAndDefaultsOffWithPauseOn() {
        assertEquals(calc, autoLaunchTarget(all, Settings(), "cal"))
        assertEquals(calc, autoLaunchTarget(all, Settings(), "  cal  "))
        assertEquals(false, Settings().autoLaunch)
        assertEquals(true, Settings().autoLaunchPause)
        assertEquals(false, Settings(autoLaunchPause = false).autoLaunchPause)
    }

    @Test fun autoLaunchRejectsAmbiguousPrefix() {
        val chrome = app("Chrome"); val beta = app("Chrome Beta")
        assertEquals(null, autoLaunchTarget(listOf(chrome, beta), Settings(), "chr"))
    }

    @Test fun autoLaunchExactMatchBeatsLongerPrefix() {
        val chrome = app("Chrome"); val beta = app("Chrome Beta")
        assertEquals(chrome, autoLaunchTarget(listOf(chrome, beta), Settings(), "chrome"))
        assertEquals(chrome, autoLaunchTarget(listOf(beta, chrome), Settings(), "CHROME"))
    }

    @Test fun autoLaunchRejectsTwoExactMatches() {
        val personal = app("Gmail", 0); val work = app("Gmail", 10)
        assertEquals(null, autoLaunchTarget(listOf(personal, work), Settings(), "gmail"))
    }

    @Test fun autoLaunchNeedsAtLeastTwoCharacters() {
        assertEquals(null, autoLaunchTarget(all, Settings(), "c"))
        assertEquals(null, autoLaunchTarget(all, Settings(), ""))
        assertEquals(null, autoLaunchTarget(all, Settings(), "   "))
        assertEquals(null, autoLaunchTarget(all, Settings(), " c "))
    }

    @Test fun autoLaunchSkipsHiddenAndPrivateApps() {
        val magazine = app("Magazine")
        val hidden = Settings(hidden = listOf(maps.key), hiddenSearch = true)
        assertEquals(magazine, autoLaunchTarget(listOf(maps, magazine), hidden, "ma"))
        assertEquals(null, autoLaunchTarget(listOf(maps, magazine), hidden, "maps"))
        val secret = Settings(privateApps = listOf(gmail.key))
        assertEquals(null, autoLaunchTarget(all, secret, "gm"))
    }

    @Test fun autoLaunchMatchesCustomLabelAnywhereAndIgnoresCase() {
        val s = Settings(labels = mapOf(gmail.key to "WORK MAIL"))
        assertEquals(gmail, autoLaunchTarget(all, s, "wor"))
        assertEquals(gmail, autoLaunchTarget(all, s, "WoRk"))
        assertEquals(gmail, autoLaunchTarget(all, s, "mail"))
        assertEquals(gmail, autoLaunchTarget(all, s, "AIL"))
    }

    @Test fun autoLaunchOpensForSubstringAnywhere() {
        val chat = app("ChatGPT")
        assertEquals(chat, autoLaunchTarget(listOf(app("Maps"), chat), Settings(), "Gpt"))
        assertEquals(chat, autoLaunchTarget(listOf(app("Maps"), chat), Settings(), "gpt"))
        assertEquals(null, autoLaunchTarget(listOf(chat, app("GptTools")), Settings(), "gpt"))
    }

    @Test fun autoLaunchAllowsUniqueFuzzyMatchButRejectsAmbiguous() {
        val chat = app("ChatGPT")
        assertEquals(chat, autoLaunchTarget(listOf(app("Maps"), chat), Settings(), "chatgtp"))
        assertEquals(chat, autoLaunchTarget(listOf(app("Maps"), chat), Settings(), "chatgpts"))
        val insta = app("Instagram"); val lite = app("Instagram Lite")
        assertEquals(null, autoLaunchTarget(listOf(insta, lite), Settings(), "instgram"))
        // a real substring match wins over a looser fuzzy match
        assertEquals(chat, autoLaunchTarget(listOf(chat, app("Gp Toolkit")), Settings(), "gpt"))
        // hidden and private fuzzy matches are excluded
        assertEquals(null, autoLaunchTarget(listOf(chat), Settings(hidden = listOf(chat.key)), "chatgtp"))
        assertEquals(null, autoLaunchTarget(listOf(chat), Settings(privateApps = listOf(chat.key)), "chatgtp"))
    }

    @Test fun autoLaunchOnEmptyListIsNull() {
        assertEquals(null, autoLaunchTarget(emptyList(), Settings(), "cal"))
    }

    @Test fun workProfileFlagAndChipsRespectHiddenAndPrivate() {
        val personal = app("Maps")
        val work = app("Work Mail", user = 10)
        assertEquals(false, personal.work); assertEquals(true, work.work)
        assertEquals(listOf("ALL", "WORK"), chipsFor(listOf(personal, work), Settings()))
        assertEquals(listOf("ALL"), chipsFor(listOf(personal), Settings()))
        assertEquals(listOf("ALL"), chipsFor(listOf(work), Settings(hidden = listOf(work.key))))
        assertEquals(listOf("ALL"), chipsFor(listOf(work), Settings(privateApps = listOf(work.key))))
        val s = Settings(hidden = listOf(work.key), privateApps = listOf(personal.key))
        assertEquals(false, chipKeeps(work, "WORK", s))
        assertEquals(false, chipKeeps(personal, "WORK", Settings()))
        assertEquals(true, chipKeeps(work, "WORK", Settings()))
        assertEquals(false, chipKeeps(work, "WORK", Settings(privateApps = listOf(work.key))))
        assertEquals(true, chipKeeps(personal, "ALL", Settings()))
    }

    @Test fun timedFocusLeavesTheIndexWholeAndPrunesSavedApps() {
        val s = Settings(focusApps = listOf(maps.key, "gone/.Main#0"), focusUntil = Long.MAX_VALUE)
        assertEquals(listOf("Calculator", "Gmail", "Maps", "Phone"), names(visibleApps(all, s, "", true, emptyMap())))
        val lasts = mapOf(maps.key to 10L, gmail.key to 20L)
        assertEquals(listOf(gmail.key, maps.key), recentKeys(lasts, s, setOf(maps.key, gmail.key)))
        assertEquals(listOf(maps.key), s.pruned(setOf(maps.key)).focusApps)
    }
}
