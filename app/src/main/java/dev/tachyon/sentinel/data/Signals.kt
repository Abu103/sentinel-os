package dev.tachyon.sentinel.data

import kotlinx.serialization.Serializable

/** One notification, reduced to what the launcher shows. [userId] uses the same serial numbers as [AppEntry.userId]. */
data class Signal(
    val key: String, val pkg: String, val userId: Int, val title: String, val text: String,
    val time: Long, val ongoing: Boolean, val summary: Boolean, val media: Boolean = false, val app: String = "",
    /** How many messages it holds: a chat app posts one notification per chat, however many messages are in it. */
    val count: Int = 1,
    /** A pinned copy whose notification the app has since cleared. */
    val gone: Boolean = false,
    /** A login code found in it, for one-tap COPY; empty when there is none, or when Android hid the text from Sentinel. */
    val code: String = "",
    /** A missed call: it sits on top of SIGNALS with CALL BACK. */
    val missed: Boolean = false,
    /** Null when the app takes no reply from here; else the replies Android suggests, maybe none. */
    val replies: List<String>? = null,
    /** The app offers its own MARK READ. */
    val markRead: Boolean = false,
    /** A delivery's step from a shop's notification, 0 ORDERED to 4 DELIVERED; -1 when it isn't one. */
    val parcel: Int = -1,
)

// nearest to the door first; "entregue à transportadora" is a hand-over to the carrier, not a delivery
private val parcelSteps = listOf(
    "(foi |pedido |pacote |encomenda )?entregue(?! (à|a|ao|para a) transportadora)|\\bdelivered\\b|was delivered|retirad[oa] com sucesso|picked up successfully",
    "saiu para (a )?entrega|out for delivery|chega hoje|arriving today|entrega hoje|em rota de entrega|com o entregador|being delivered|" +
        "(pronto|dispon[íi]vel|aguardando) (para )?retirada|ready (for|to) pick ?up",
    "em tr[âa]nsito|in transit|a caminho|on (its|the) way|em rota|centro de (distribui|triagem|tratamento|log[íi]stic)|unidade de tratamento|" +
        "sorting (center|centre|facility)|chegou (ao|no|em) |arrived (in|at)|alf[âa]ndega|customs|desembara[çc]|importa[çc][ãa]o|" +
        "saiu do pa[íi]s|departed|left the|transferid|in transport|em transporte",
    "enviad|shipped|despachad|postad|coletad|picked up by|handed (over )?to|entregue (à|a|ao|para a) transportadora|recebido pela transportadora|dispatched|sent out",
    "pedido (confirmado|aprovado|recebido|feito|realizado|pago)|order (confirmed|placed|received|paid)|pagamento (aprovado|confirmado|recebido)|" +
        "payment (confirmed|received|successful)|aguardando envio|pronto para envio|preparando (seu|o) pedido|being prepared|awaiting shipment",
).map { Regex(it, RegexOption.IGNORE_CASE) }
private val parcelWords = Regex("pedido|order|pacote|package|encomenda|entrega|delivery|compra|rastre|tracking|shipment|parcel", RegexOption.IGNORE_CASE)
private val shops = setOf("com.shopee.br", "com.mercadolibre", "com.amazon.mShop.android.shopping", "com.alibaba.aliexpresshd", "com.zzkko", "com.luizalabs.mlapp", "com.einnovation.temu", "br.com.correios.preatendimento")
private val chats = Regex("whatsapp|telegram|messag|discord|instagram|orca|signal", RegexOption.IGNORE_CASE)

/** Where a delivery is, from a shop's notification: 4 DELIVERED down to 0 ORDERED, or -1. Chats never count; others need a word like PEDIDO. */
fun parcelStep(pkg: String, title: String, text: String): Int {
    val all = "$title $text"
    if (chats.containsMatchIn(pkg) || (pkg !in shops && !parcelWords.containsMatchIn(all))) return -1
    val i = parcelSteps.indexOfFirst { it.containsMatchIn(all) }
    return if (i < 0) -1 else 4 - i
}

val PARCEL_STEPS = listOf("ORDERED", "SHIPPED", "IN TRANSIT", "OUT FOR DELIVERY", "DELIVERED")

private val codeWords = Regex("""\b(code|c[oó]digo|otp|pin|token|verif\w*|senha|password|passcode|2fa|login)\b""", RegexOption.IGNORE_CASE)
// 4 to 8 digits, or 3 + 3 split by a space or dash, maybe after a letter prefix like G-; never part of an amount, a time, a date or a phone number
private val codeShape = Regex("""(?<![\d$€£.,/:-])(?<!\$ )(?:[A-Z]-)?(\d{3}[ -]\d{3}|\d{4,8})(?![\d.,/:%-])""")

/** The login code in a notification, digits only, or empty: it needs a word like CODE or SENHA next to it. */
fun loginCode(title: String, text: String): String = "$title $text".let { all ->
    if (!codeWords.containsMatchIn(all)) "" else codeShape.find(all)?.groupValues?.get(1)?.filter(Char::isDigit).orEmpty()
}

private val missedWords = Regex("missed call|chamada perdida|liga[çc][ãa]o perdida|llamada perdida", RegexOption.IGNORE_CASE)

/** Whether a notification is a missed call: by the category the phone app gives it, or by its words. */
fun isMissedCall(category: String?, title: String, text: String) = category == "missed_call" || missedWords.containsMatchIn("$title $text")

/** Messages in one notification: the count the app gives, else the messages it lists, and at least one. */
fun messageCount(number: Int, listed: Int) = maxOf(1, if (number > 0) number else listed)

/** What the panel and counters show: no ongoing ones (downloads), no media (that is the player card) and no group summaries, newest first; two copies with the same key collapse to the newest. */
fun relevant(all: List<Signal>): List<Signal> =
    all.filter { !it.ongoing && !it.summary && !it.media }.sortedByDescending { it.time }.distinctBy { it.key }

/** The apps that have something waiting, matched by package and profile, with how many messages each has. */
fun alerted(apps: List<AppEntry>, signals: List<Signal>): Map<String, Int> {
    val waiting = signals.groupingBy { it.pkg to it.userId }.fold(0) { n, s -> n + s.count }
    return apps.mapNotNull { a -> waiting[a.pkg to a.userId]?.let { a.key to it } }.toMap()
}

/** System apps whose own label says little; everything else keeps its label. */
private val systemNames = mapOf("com.samsung.android.app.smartcapture" to "Screenshot", "com.android.systemui" to "System")

fun appName(pkg: String, label: String?): String = systemNames[pkg] ?: label ?: pkg

/** Prefixes a list key with [section] when one is given, so the same app may head a group in two sections without clashing. */
internal fun scopedKey(section: String, key: String): String = if (section.isBlank()) key else "$section:$key"

/** A row of SIGNALS: one notification, or with [group] > 0 the head of that many from one app; [inGroup] rows sit under an open head; [section] scopes its list key. */
data class SignalRow(val sig: Signal, val group: Int = 0, val inGroup: Boolean = false, val section: String = "") {
    val id get() = "${sig.pkg}/${sig.userId}"
    val key get() = scopedKey(section, if (group > 0) "group:$id" else sig.key)
}

/** Several signals from one app fold under one head, newest first, unless that app's group is in [open]; [section] scopes every list key. */
fun signalRows(list: List<Signal>, open: Set<String>, grouped: Boolean, section: String = ""): List<SignalRow> =
    if (!grouped) list.map { SignalRow(it, section = section) }
    else list.groupBy { "${it.pkg}/${it.userId}" }.flatMap { (id, g) ->
        if (g.size == 1) listOf(SignalRow(g[0], section = section)) else listOf(SignalRow(g[0], g.size, section = section)) +
            if (id in open) g.map { SignalRow(it, inGroup = true, section = section) } else emptyList()
    }

/** A pinned signal, kept as a copy so it stays on top of SIGNALS after the app clears it, until it is unpinned. */
@Serializable
data class Pin(val key: String, val pkg: String, val userId: Int, val title: String, val text: String, val time: Long, val app: String = "")

fun Signal.pin() = Pin(key, pkg, userId, title, text, time, app)

/** Pinning a pinned signal unpins it; a new pin goes on top. */
fun togglePin(pins: List<Pin>, sig: Signal) = if (pins.any { it.key == sig.key }) pins.filter { it.key != sig.key } else listOf(sig.pin()) + pins

/** The pinned signals, live where the notification is still there and the kept copy where it is gone, then the rest. */
fun pinnedFirst(live: List<Signal>, pins: List<Pin>): Pair<List<Signal>, List<Signal>> {
    val byKey = live.associateBy { it.key }; val keys = pins.mapTo(HashSet()) { it.key }
    return pins.map { p -> byKey[p.key] ?: Signal(p.key, p.pkg, p.userId, p.title, p.text, p.time, ongoing = false, summary = false, app = p.app, gone = true) } to
        live.filter { it.key !in keys }
}

/** What CLEAR takes away: everything that is not pinned. */
fun toClear(live: List<Signal>, pins: List<Pin>): List<Signal> = pins.mapTo(HashSet()) { it.key }.let { keys -> live.filter { it.key !in keys } }

/** How long ago, as SIGNALS shows it: NOW, 12M, 3H, 2D. */
fun agoText(now: Long, time: Long): String = ((now - time) / 60_000).coerceAtLeast(0).let { m ->
    when { m < 1 -> "NOW"; m < 60 -> "${m}M"; m < 1440 -> "${m / 60}H"; else -> "${m / 1440}D" }
}

/** Whether [hour] falls in quiet hours running from [from] until [to]; the range may wrap past midnight. */
fun inQuietHours(hour: Int, from: Int, to: Int): Boolean = if (from <= to) hour in from until to else hour >= from || hour < to

/** SILENT RUN, either switched on or because it is quiet hours at [hour]. */
fun Settings.silentAt(hour: Int): Boolean = silent || quietHours && inQuietHours(hour, quietFrom, quietTo)

/** The name a signal is starred by: its title (the sender, in a chat) in upper case. */
val Signal.person get() = title.trim().uppercase()

/** Starred people's signals first, the rest after, each part in its own order. */
fun peopleFirst(list: List<Signal>, vips: Set<String>): List<Signal> = if (vips.isEmpty()) list else list.sortedBy { it.person !in vips }

/** Signals from apps that aren't kept quiet. */
fun List<Signal>.heard(s: Settings): List<Signal> = if (s.quietApps.isEmpty()) this else filterNot { it.pkg in s.quietApps }

/** What the SIGNALS count tiles filter by; ALL keeps everything. */
enum class SignalKind { ALL, MISSED, CODES, PARCELS }

fun Signal.isOf(kind: SignalKind) = when (kind) {
    SignalKind.ALL -> true
    SignalKind.MISSED -> missed
    SignalKind.CODES -> code.isNotEmpty()
    SignalKind.PARCELS -> parcel >= 0
}
