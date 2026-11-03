package app.show.tv

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.show.tv.data.Backup
import app.show.tv.data.Channel
import app.show.tv.data.EpgIndex
import app.show.tv.data.LibraryStore
import app.show.tv.data.ParentalState
import app.show.tv.data.ParentalStore
import app.show.tv.data.PlaylistRepository
import app.show.tv.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import app.show.tv.data.EpgRepository
import app.show.tv.data.GuideConfig
import app.show.tv.data.GuideStore
import app.show.tv.data.Programme
import app.show.tv.data.XmltvParser
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 2.0.0: XMLTV guide parsing, now/next, guide settings and the cached repository. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class Release200Test {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private fun prefs(n: String) = ctx.getSharedPreferences(n, Context.MODE_PRIVATE).also { it.edit().clear().commit() }
    private fun sample() = javaClass.classLoader!!.getResourceAsStream("epg-in-sample.xml.gz")!!
    private val t0 = XmltvParser.parseTime("20261103150000 +0000")!!
    /** Inside the sample's listings (epgshare01 India, Aaj Tak and ABP Ananda, times in +0530). */
    private val tA = XmltvParser.parseTime("20261103050000 +0530")!!

    @Test fun `xmltv times with and without offsets`() {
        assertEquals(1793718000000L, t0)
        assertEquals(t0, XmltvParser.parseTime("20261103150000"))
        assertEquals(t0, XmltvParser.parseTime("20261103203000 +0530"))
        assertNull(XmltvParser.parseTime("garbage"))
        assertNull(XmltvParser.parseTime(null))
    }

    @Test fun `parses a real gzipped guide, drops placeholders and keeps the window`() {
        val from = tA - 2 * 3600_000L; val to = tA + 3600_000L
        val m = XmltvParser.parse(sample(), from, to)
        assertEquals(setOf("aajtakin", "abpanandain"), m.keys)
        assertNull("'No Data' placeholders are not programmes", m["emptyin"])
        m.values.flatten().forEach { assertTrue(it.stop > from && it.start < to); assertFalse(it.title.equals("No Data", true)) }
        m.values.forEach { l -> assertEquals(l.sortedBy { it.start }, l) }
        val only = XmltvParser.parse(sample(), from, to) { it == "aajtakin" }
        assertEquals(setOf("aajtakin"), only.keys)
        // iptv-org spells it "AajTak.in@SD"; the guide "Aaj.Tak.in": both normalise to the same key.
        assertFalse(EpgIndex(m).nowNext("AajTak.in@SD", tA).isEmpty)
    }

    @Test fun `plain xml and malformed entries`() {
        val xml = """<tv><programme start="20261103150000 +0000" stop="20261103160000 +0000" channel="Zee.in"><title>Show A</title><desc>About A</desc></programme>
            <programme start="bad" stop="20261103160000 +0000" channel="Zee.in"><title>Broken</title></programme>
            <programme start="20261103160000 +0000" stop="20261103170000 +0000" channel="Zee.in"><title>Show B</title></programme></tv>"""
        val m = XmltvParser.parse(xml.byteInputStream(), t0 - 1, t0 + 10 * 3600_000L)
        assertEquals(listOf("Show A", "Show B"), m["zeein"]!!.map { it.title })
        assertEquals("About A", m["zeein"]!![0].description)
    }

    @Test fun `now and next match feed-suffixed tvg ids case-insensitively`() {
        val a = Programme(t0, t0 + 3600_000, "A"); val b = Programme(t0 + 3600_000, t0 + 7200_000, "B")
        val idx = EpgIndex(mapOf(EpgIndex.key("Zee.TV.in") to listOf(a, b)))
        val nn = idx.nowNext("ZeeTV.in@SD", t0 + 60_000)
        assertEquals("A", nn.now?.title); assertEquals("B", nn.next?.title)
        assertEquals(0.5f, a.progress(t0 + 1_800_000), 0.001f)
        val gap = idx.nowNext("zeetv.in", t0 - 60_000)
        assertNull(gap.now); assertEquals("A", gap.next?.title)
        assertTrue(idx.nowNext("ZeeTV.in", t0 + 7200_000).isEmpty)
        assertTrue(idx.nowNext(null).isEmpty)
    }

    @Test fun `guide settings default to the device country, cap at four and accept https only`() {
        val s = GuideStore(prefs("g1"), deviceCountry = "IN")
        assertEquals(listOf("in"), s.config.value.countries)
        assertEquals(listOf("https://epgshare01.online/epgshare01/epg_ripper_IN1.xml.gz"), s.config.value.urls)
        assertEquals("https://epgshare01.online/epgshare01/epg_ripper_UK1.xml.gz", GuideStore.countryUrl("gb"))
        assertTrue(GuideStore(prefs("g2"), deviceCountry = "AQ").config.value.countries.isEmpty())
        listOf("us", "gb", "de", "fr").forEach(s::toggleCountry)
        assertEquals(GuideStore.MAX_COUNTRIES, s.config.value.countries.size)
        s.toggleCountry("in"); assertFalse("in" in s.config.value.countries)
        assertNotNull(s.setCustomUrl("http://example.com/g.xml"))
        assertNotNull(s.setCustomUrl("not a url"))
        assertNull(s.setCustomUrl("https://example.com/g.xml.gz"))
        assertEquals("https://example.com/g.xml.gz", s.config.value.customUrl)
        assertNull(s.setCustomUrl("")); assertNull(s.config.value.customUrl)
        s.setCountries(emptyList()); assertFalse(GuideStore(ctx.getSharedPreferences("g1", Context.MODE_PRIVATE), "IN").config.value.enabled)
    }

    @Test fun `repository builds the index from a fresh cached guide without the network`() {
        val dir = File(ctx.filesDir, "epg-test").apply { deleteRecursively(); mkdirs() }
        val url = "https://example.invalid/guide.xml.gz"
        File(dir, "g_" + Integer.toHexString(url.hashCode()) + ".xml").outputStream().use { out -> sample().use { it.copyTo(out) } }
        File(dir, "stale_other.xml").writeText("x")
        val repo = EpgRepository(OkHttpClient(), dir, { GuideConfig(customUrl = url) }, clock = { tA })
        repo.refresh()
        assertTrue(repo.index.value.channelCount >= 1)
        assertFalse(repo.index.value.nowNext("AajTak.in@SD", tA).isEmpty)
        assertFalse("old guides are cleaned up", File(dir, "stale_other.xml").exists())
        assertTrue(repo.status.value!!.startsWith("Guide for"))
        val off = EpgRepository(OkHttpClient(), dir, { GuideConfig() }); off.refresh()
        assertTrue(off.index.value.isEmpty); assertNull(off.status.value)
    }

    private fun ch(name: String, tvg: String?, cat: String) = Channel(
        id = name, name = name, streamUrl = "https://x/$name.m3u8", logoUrl = null, categories = listOf(cat), tvgId = tvg,
        language = null, country = null, resolution = null, flags = emptySet(), userAgent = null, referrer = null,
    )

    @Test fun `hidden channels and the pin-locked categories`() {
        var now = 0L
        val p = ParentalStore(prefs("par"), clock = { now })
        val news = ch("News 1", "News1.in@SD", "News"); val kids = ch("Toons", "Toons.in", "Kids")
        p.hide(news)
        assertTrue(p.state.value.hides(news))
        assertTrue("hidden by identity, so a rotated link stays hidden", p.state.value.hides(news.copy(id = "other", streamUrl = "https://y/new.m3u8")))
        p.toggleCategory("Kids")
        assertFalse("categories lock only with a PIN", p.state.value.hides(kids))
        assertEquals(ParentalStore.PinResult.Error("Use 4 to 8 digits."), p.setPin("12"))
        assertEquals(ParentalStore.PinResult.Ok, p.setPin("2580"))
        assertFalse("the person who set it stays unlocked", p.state.value.locked)
        p.lock(); assertTrue(p.state.value.locked); assertTrue(p.state.value.hides(kids))
        repeat(ParentalStore.MAX_TRIES) { assertTrue(p.unlock("0000") is ParentalStore.PinResult.Error) }
        assertTrue("blocked after five wrong tries", (p.unlock("2580") as ParentalStore.PinResult.Error).reason.startsWith("Too many"))
        now += ParentalStore.BLOCK_MS + 1
        assertEquals(ParentalStore.PinResult.Ok, p.unlock("2580")); assertFalse(p.state.value.hides(kids))
        val reread = ParentalStore(ctx.getSharedPreferences("par", Context.MODE_PRIVATE))
        assertTrue("a new session starts locked", reread.state.value.locked)
        assertFalse("changing the PIN needs an unlock", reread.setPin("1111") == ParentalStore.PinResult.Ok)
        assertTrue(p.removePin()); assertFalse(p.state.value.hasPin)
        p.unhideAll(); assertTrue(p.state.value.hiddenIds.isEmpty())
        assertFalse(ParentalState().hides(news))
    }

    @Test fun `backup round-trips lists and settings but never secrets`() {
        val names = Backup.FILES.keys.map { "bk_src_$it" }
        names.forEach { prefs(it) }
        val open: (String) -> android.content.SharedPreferences = { ctx.getSharedPreferences("bk_src_$it", Context.MODE_PRIVATE) }
        open("library").edit().putString("favorites", "a\nb").putLong("x", 5L).putStringSet("set", setOf("1", "2")).commit()
        open("parental").edit().putString("pin_hash", "secret").putStringSet("hidden_ids", setOf("zee")).commit()
        open("vod_settings").edit().putString("tmdb_key", "k").putString("pref_buffer", "SMOOTH").putBoolean("archive", false).commit()
        val json = Backup.export(open, now = 42)
        assertFalse(json.contains("secret")); assertFalse(json.contains("tmdb_key"))
        val dst: (String) -> android.content.SharedPreferences = { ctx.getSharedPreferences("bk_dst_$it", Context.MODE_PRIVATE) }
        dst("parental").edit().putString("pin_hash", "mine").putString("stale", "x").commit()
        val r = Backup.import(json, dst)
        assertTrue(r is Backup.Result.Ok)
        assertEquals("a\nb", dst("library").getString("favorites", null))
        assertEquals(5L, dst("library").getLong("x", 0))
        assertEquals(setOf("1", "2"), dst("library").getStringSet("set", null))
        assertEquals(setOf("zee"), dst("parental").getStringSet("hidden_ids", null))
        assertEquals("this device's PIN is kept", "mine", dst("parental").getString("pin_hash", null))
        assertNull("restore replaces old values", dst("parental").getString("stale", null))
        assertEquals("SMOOTH", dst("vod_settings").getString("pref_buffer", null))
        assertFalse(dst("vod_settings").getBoolean("archive", true))
        assertTrue(Backup.import("{}", dst) is Backup.Result.Invalid)
        assertTrue(Backup.import("not json", dst) is Backup.Result.Invalid)
        assertTrue(Backup.import("""{"format":"show-backup","version":99,"prefs":{}}""", dst) is Backup.Result.Invalid)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class Release200ViewModelTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun `hiding a channel removes it from the catalog and My List`(): Unit = runBlocking<Unit> {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val dir = File(ctx.filesDir, "vm200-${System.nanoTime()}").apply { mkdirs() }
            javaClass.classLoader!!.getResourceAsStream("iptv_org_index_category_snapshot.m3u")!!.use { it.copyTo(File(dir, PlaylistRepository.cacheFileName("https://127.0.0.1:9/none.m3u")).outputStream()) }
            val lib = LibraryStore(ctx.getSharedPreferences("vm200", Context.MODE_PRIVATE).also { it.edit().clear().commit() })
            val parental = ParentalStore(ctx.getSharedPreferences("vm200p", Context.MODE_PRIVATE).also { it.edit().clear().commit() })
            val vm = MainViewModel(PlaylistRepository(OkHttpClient(), dir, "https://127.0.0.1:9/none.m3u"), lib, compute = Dispatchers.Default, parental = parental)
            val full = withTimeout(30_000) { vm.state.first { !it.loading && it.catalog.channels.isNotEmpty() } }.catalog.channels
            val target = full.first()
            vm.toggleFavorite(target.id)
            withTimeout(5_000) { vm.favorites.first { it.isNotEmpty() } }
            parental.hide(target)
            val after = withTimeout(10_000) { vm.state.first { s -> s.catalog.channels.none { it.identity == target.identity } } }
            assertTrue(after.catalog.channels.size < full.size)
            assertTrue(withTimeout(5_000) { vm.favorites.first { l -> l.none { it.id == target.id } } }.none { it.id == target.id })
            parental.unhideAll()
            withTimeout(10_000) { vm.state.first { s -> s.catalog.channels.any { it.identity == target.identity } } }
        } finally { Dispatchers.resetMain() }
    }
}
