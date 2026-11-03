package app.show.tv.data

import android.content.SharedPreferences
import android.util.Xml
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.GZIPInputStream

/**
 * 2.0.0 TV guide (now / next). XMLTV is the format every IPTV player reads (TiviMate, OTT Navigator, Kodi):
 * a `<channel id>` per channel and `<programme start stop channel>` entries. A playlist's `tvg-id` matches the
 * guide's channel id; iptv-org ids carry a feed suffix (`ZeeTV.in@SD`) that guides leave out, so matching is on
 * the part before '@', case-insensitive.
 */
data class Programme(val start: Long, val stop: Long, val title: String, val description: String? = null) {
    fun isOn(now: Long) = now in start until stop
    /** 0..1 through the programme. */
    fun progress(now: Long): Float = if (stop <= start) 0f else ((now - start).toFloat() / (stop - start)).coerceIn(0f, 1f)
}

data class NowNext(val now: Programme?, val next: Programme?) {
    val isEmpty get() = now == null && next == null
}

/** Immutable guide snapshot: lowercase channel key -> programmes sorted by start. */
class EpgIndex(private val byKey: Map<String, List<Programme>>, val updatedAt: Long = 0L) {
    val channelCount: Int get() = byKey.size
    val isEmpty: Boolean get() = byKey.isEmpty()

    fun programmes(tvgId: String?): List<Programme> = tvgId?.let { byKey[key(it)] }.orEmpty()

    fun nowNext(tvgId: String?, now: Long = System.currentTimeMillis()): NowNext {
        val list = programmes(tvgId)
        if (list.isEmpty()) return NowNext(null, null)
        val i = list.indexOfFirst { it.stop > now }
        if (i < 0) return NowNext(null, null)
        val cur = list[i].takeIf { it.isOn(now) }
        val next = if (cur != null) list.getOrNull(i + 1) else list[i]
        return NowNext(cur, next)
    }

    companion object {
        val EMPTY = EpgIndex(emptyMap())
        /**
         * Guides spell ids differently ("ABP.Ananda.in" vs iptv-org "ABPAnanda.in@SD"), so the key keeps only
         * letters and digits of the part before '@', lowercased.
         */
        fun key(id: String): String = id.substringBefore('@').lowercase(Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' }
    }
}

object XmltvParser {
    /** Placeholder titles some free guides use for channels with no listings. */
    private val PLACEHOLDERS = setOf("no data", "no information", "no programme information", "to be announced", "no event today", "no game today", "no match today")
    private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss[ Z]")

    /** XMLTV time, "20261103150000 +0000"; no offset means UTC. Null when malformed. */
    fun parseTime(raw: String?): Long? {
        val s = raw?.trim()?.takeIf { it.length >= 14 } ?: return null
        return runCatching {
            val withZone = if (s.length == 14) "$s +0000" else s
            OffsetDateTime.parse(withZone, TIME).toInstant().toEpochMilli()
        }.getOrNull()
    }

    /**
     * Streams [input] (plain or gzip) and keeps programmes overlapping [from]..[to], so a 100 MB guide never sits
     * in memory whole. [wanted] filters channel keys (null keeps all). Malformed entries are skipped, not fatal.
     */
    fun parse(input: InputStream, from: Long, to: Long, wanted: ((String) -> Boolean)? = null): Map<String, List<Programme>> {
        val out = HashMap<String, MutableList<Programme>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ungzip(input), null)
        var key: String? = null; var start = 0L; var stop = 0L
        var title: String? = null; var desc: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) when (parser.name) {
                "programme" -> {
                    val ch = parser.getAttributeValue(null, "channel")?.let(EpgIndex::key)?.takeIf { it.isNotEmpty() }
                    val s = parseTime(parser.getAttributeValue(null, "start"))
                    val e = parseTime(parser.getAttributeValue(null, "stop"))
                    key = if (ch != null && s != null && e != null && e > s && e > from && s < to && (wanted == null || wanted(ch))) ch else null
                    start = s ?: 0; stop = e ?: 0; title = null; desc = null
                }
                "title" -> if (key != null && title == null) title = parser.nextText().trim()
                "desc" -> if (key != null && desc == null) desc = parser.nextText().trim().takeIf { it.isNotEmpty() && !it.startsWith("http") }
            } else if (event == XmlPullParser.END_TAG && parser.name == "programme") {
                val t = title
                if (key != null && !t.isNullOrBlank() && t.lowercase(Locale.ROOT) !in PLACEHOLDERS) {
                    out.getOrPut(key) { ArrayList() } += Programme(start, stop, t.take(200), desc?.take(600))
                }
                key = null
            }
            event = parser.next()
        }
        out.values.forEach { it.sortBy(Programme::start) }
        return out
    }

    private fun ungzip(input: InputStream): InputStream {
        val b = if (input.markSupported()) input else BufferedInputStream(input)
        b.mark(2)
        val m1 = b.read(); val m2 = b.read()
        b.reset()
        return if (m1 == 0x1f && m2 == 0x8b) GZIPInputStream(b, 64 * 1024) else b
    }
}

/** Which guides to load: country guides from epgshare01.online and/or the viewer's own XMLTV address. */
data class GuideConfig(val countries: List<String> = emptyList(), val customUrl: String? = null) {
    val urls: List<String> get() = countries.map(GuideStore::countryUrl) + listOfNotNull(customUrl)
    val enabled: Boolean get() = urls.isNotEmpty()
}

class GuideStore(private val prefs: SharedPreferences, deviceCountry: String = Locale.getDefault().country) {
    private val defaultCountry = deviceCountry.lowercase(Locale.ROOT).takeIf { it in COUNTRIES }
    private val _config = MutableStateFlow(read())
    val config: StateFlow<GuideConfig> = _config.asStateFlow()

    fun setCountries(codes: List<String>) {
        val clean = codes.map { it.lowercase(Locale.ROOT) }.filter { it in COUNTRIES }.distinct().take(MAX_COUNTRIES)
        prefs.edit().putString(K_COUNTRIES, clean.joinToString(",")).apply(); _config.value = read()
    }

    fun toggleCountry(code: String) {
        val cur = _config.value.countries
        setCountries(if (code in cur) cur - code else cur + code)
    }

    /** Null on success, else a reason. Blank removes the custom guide. https only. */
    fun setCustomUrl(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) { prefs.edit().remove(K_URL).apply(); _config.value = read(); return null }
        val u = t.toHttpUrlOrNull() ?: return "Enter a full address starting with https://"
        if (u.scheme != "https") return "Guide addresses must use https://"
        if (t.length > 2048) return "That address is too long."
        prefs.edit().putString(K_URL, t).apply(); _config.value = read(); return null
    }

    private fun read() = GuideConfig(
        countries = prefs.getString(K_COUNTRIES, null)?.split(',')?.filter { it in COUNTRIES } ?: listOfNotNull(defaultCountry),
        customUrl = prefs.getString(K_URL, null),
    )

    companion object {
        private const val K_COUNTRIES = "guide_countries"; private const val K_URL = "guide_url"
        const val MAX_COUNTRIES = 4
        /** Country guides on epgshare01.online ("free EPG for legal use"), checked 2026-11-03: ISO code -> file id. */
        private val FILES = linkedMapOf(
            "ae" to "AE1", "al" to "AL1", "ar" to "AR1", "at" to "AT1", "au" to "AU1", "ba" to "BA1", "bb" to "BB1",
            "be" to "BE2", "bg" to "BG1", "br" to "BR1", "ca" to "CA2", "ch" to "CH1", "cl" to "CL1", "co" to "CO1",
            "cr" to "CR1", "cy" to "CY1", "cz" to "CZ1", "de" to "DE1", "dk" to "DK1", "do" to "DO1", "ec" to "EC1",
            "eg" to "EG1", "es" to "ES1", "fi" to "FI1", "fr" to "FR1", "gr" to "GR1", "hk" to "HK1", "hr" to "HR1",
            "hu" to "HU1", "id" to "ID1", "ie" to "IE1", "il" to "IL1", "in" to "IN1", "it" to "IT1", "jm" to "JM1",
            "jp" to "JP1", "ke" to "KE1", "kr" to "KR1", "kz" to "KZ1", "lt" to "LT1", "lu" to "LU1", "lv" to "LV1",
            "mn" to "MN1", "mt" to "MT1", "mx" to "MX1", "my" to "MY1", "ng" to "NG1", "nl" to "NL1", "no" to "NO1",
            "nz" to "NZ1", "pa" to "PA1", "pe" to "PE1", "ph" to "PH1", "pk" to "PK1", "pl" to "PL1", "pt" to "PT1",
            "ro" to "RO1", "rs" to "RS1", "sa" to "SA1", "se" to "SE1", "sg" to "SG1", "sk" to "SK1", "sv" to "SV1",
            "th" to "TH1", "tr" to "TR1", "ua" to "UA1", "gb" to "UK1", "us" to "US2", "uy" to "UY1", "vn" to "VN1",
            "za" to "ZA1",
        )
        val COUNTRIES: List<String> = FILES.keys.toList()
        fun countryUrl(code: String) = "https://epgshare01.online/epgshare01/epg_ripper_${FILES[code] ?: code.uppercase(Locale.ROOT) + "1"}.xml.gz"
        fun countryName(code: String): String = Locale("", code.uppercase(Locale.ROOT)).displayCountry.ifBlank { code.uppercase(Locale.ROOT) }
    }
}

/**
 * Downloads (at most every [MAX_AGE_MS]) and parses the configured guides into an [EpgIndex]. Files are cached
 * in app storage so a cold start shows the guide without the network. Never throws: a failed guide is skipped.
 */
class EpgRepository(
    private val client: OkHttpClient,
    private val dir: File,
    private val config: () -> GuideConfig,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _index = MutableStateFlow(EpgIndex.EMPTY)
    val index: StateFlow<EpgIndex> = _index.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    /** A short line for Settings ("312 channels" / "Couldn't load the guide"). */
    val status: StateFlow<String?> = _status.asStateFlow()

    @Synchronized
    fun refresh(force: Boolean = false) {
        val cfg = config()
        if (!cfg.enabled) { _index.value = EpgIndex.EMPTY; _status.value = null; return }
        dir.mkdirs()
        val now = clock()
        val merged = HashMap<String, List<Programme>>()
        var failed = 0
        for (url in cfg.urls) {
            val file = File(dir, "g_" + Integer.toHexString(url.hashCode()) + ".xml")
            val fresh = file.exists() && now - file.lastModified() < MAX_AGE_MS
            if (force || !fresh) if (!download(url, file)) failed++
            if (!file.exists()) continue
            runCatching { file.inputStream().use { XmltvParser.parse(it, now - WINDOW_BACK_MS, now + WINDOW_AHEAD_MS) } }
                .onSuccess { m -> m.forEach { (k, v) -> if (k !in merged) merged[k] = v } }
                .onFailure { failed++ }
        }
        // Keep the cache to the configured guides only.
        val keep = cfg.urls.map { "g_" + Integer.toHexString(it.hashCode()) + ".xml" }.toSet()
        dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
        _index.value = EpgIndex(merged, now)
        _status.value = when {
            merged.isEmpty() && failed > 0 -> "Couldn't load the guide. Check the address or your connection."
            merged.isEmpty() -> "The guide has no listings for the next day."
            failed > 0 -> "Guide for ${merged.size} channels (one source failed)."
            else -> "Guide for ${merged.size} channels."
        }
    }

    fun isStale(): Boolean = config().enabled && clock() - _index.value.updatedAt > MAX_AGE_MS

    private fun download(url: String, target: File): Boolean = runCatching {
        if (url.toHttpUrlOrNull()?.scheme != "https") return false
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) return false
            val body = r.body ?: return false
            if (body.contentLength() > MAX_BYTES) return false
            val tmp = File(target.parentFile, target.name + ".part")
            var total = 0L
            body.byteStream().use { input -> tmp.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    total += n; if (total > MAX_BYTES) { tmp.delete(); return false }
                    out.write(buf, 0, n)
                }
            } }
            tmp.renameTo(target) || run { target.delete(); tmp.renameTo(target) }
        }
    }.getOrDefault(false)

    companion object {
        const val MAX_AGE_MS = 12L * 60 * 60 * 1000
        const val WINDOW_BACK_MS = 2L * 60 * 60 * 1000
        const val WINDOW_AHEAD_MS = 26L * 60 * 60 * 1000
        const val MAX_BYTES = 80L * 1024 * 1024
    }
}
