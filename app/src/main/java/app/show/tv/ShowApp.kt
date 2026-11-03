package app.show.tv

import app.show.tv.data.AllowlistStore
import android.app.Application
import android.content.Context
import app.show.tv.data.LibraryStore
import app.show.tv.data.EpgRepository
import app.show.tv.data.GuideConfig
import app.show.tv.data.GuideStore
import app.show.tv.data.ParentalStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import app.show.tv.data.PlaylistRepository
import app.show.tv.data.SettingsStore
import app.show.tv.player.StreamEngine
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import app.show.tv.vod.RenditionHealth
import app.show.tv.vod.VodHttp
import app.show.tv.vod.VodLibrary
import app.show.tv.vod.VodRepository
import app.show.tv.vod.VodSettings
import app.show.tv.vod.KeystoreSecretStore
import app.show.tv.vod.TraktApp
import app.show.tv.vod.TraktClient
import app.show.tv.data.ExtraSources
import app.show.tv.data.PlaylistSource
import okhttp3.Protocol
import java.io.File
import java.util.concurrent.TimeUnit

/** Hand-rolled service locator: tiny graph, no reflection, trivial to swap in tests. */
class AppGraph(
    context: Context,
    playlistUrl: String? = null,
    /** Fetch the other iptv-org indexes to add countries/languages. Off when a test pins the URL. */
    enrichFromIndexes: Boolean = playlistUrl == null,
) {
    private val app = context.applicationContext

    val settings = SettingsStore(app.getSharedPreferences("settings", Context.MODE_PRIVATE)).also { s ->
        playlistUrl?.let { s.setPlaylistUrl(it) }
    }

    /** Playlist client: never follows a redirect across schemes, so https can't be downgraded. */
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 2, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .followRedirects(true)
        .followSslRedirects(false) // never downgrade https -> http on redirect
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Media client: many broadcasters redirect http:// to https:// (an upgrade), which the
     * playlist client would refuse with "too many follow-up requests" style failures.
     * Cleartext itself is still governed by network_security_config.xml.
     */
    val mediaClient: OkHttpClient = httpClient.newBuilder().followSslRedirects(true).build()

    val playlistRepository = PlaylistRepository(
        httpClient, File(app.filesDir, "playlist"), playlistUrl = settings::playlistUrl,
        grouping = { settings.settings.value.grouping },
    )
    val indexRepository: ((app.show.tv.data.PlaylistSource) -> PlaylistRepository)? =
        if (enrichFromIndexes) playlistRepository::forSource else null

    /** Free-TV, enabled alongside the indexes (off when tests pin a playlist URL). */
    val extraRepository: (() -> PlaylistRepository)? =
        if (enrichFromIndexes) ({ playlistRepository.forUrl(ExtraSources.FREETV_URL, PlaylistSource.Grouping.CATEGORY) }) else null

    /**
     * Verified Free-TV URLs: the copy shipped in assets, or the weekly re-verified copy from Show's
     * repository when that one is newer (1.5.4, [app.show.tv.data.AllowlistStore]). Read off the main thread.
     */
    val allowlistStore = AllowlistStore(
        httpClient, File(app.filesDir, "allowlist"),
        bundled = { runCatching { app.assets.open("verified_extra.json").bufferedReader().use { it.readText() } }.getOrNull() },
    )
    val extraAllowlist: ExtraSources.Allowlist get() = allowlistStore.current()

    /** TV guide (2.0.0): XMLTV now/next. Off when a test pins the playlist, so tests never hit the network. */
    val guideStore = GuideStore(app.getSharedPreferences("guide", Context.MODE_PRIVATE))
    val epg = EpgRepository(httpClient, File(app.filesDir, "epg"), { if (enrichFromIndexes) guideStore.config.value else GuideConfig() })
    private val guideScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    init {
        if (enrichFromIndexes) guideScope.launch {
            // First pass reads the cached files; a changed setting downloads only the new guide.
            guideStore.config.collectLatest { kotlinx.coroutines.delay(300); epg.refresh() }
        }
    }
    /** On resume: re-download guides older than 12 h (TV boxes stay "open" for days). */
    fun refreshGuideIfStale() { if (epg.isStale()) guideScope.launch { epg.refresh() } }

    /** Hidden channels + parental PIN lock (2.0.0). */
    val parentalStore = ParentalStore(app.getSharedPreferences("parental", Context.MODE_PRIVATE))

    val libraryStore = LibraryStore(app.getSharedPreferences("library", Context.MODE_PRIVATE))
    val streamEngine = StreamEngine(app, mediaClient)

    // ---- Movies & Series (1.6.0): independent from Live TV, shares the HTTP stack and image loader.
    /** Outlives activities, for fire-and-forget calls such as the final Jellyfin progress report. */
    val vodScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    /** Session tokens (Jellyfin, Trakt) encrypted with an Android Keystore key (1.8.0). */
    val vodSecrets = KeystoreSecretStore(app.getSharedPreferences("vod_secrets", Context.MODE_PRIVATE))
    val vodSettings = VodSettings(app.getSharedPreferences("vod_settings", Context.MODE_PRIVATE), BuildConfig.TMDB_API_KEY,
        TraktApp(BuildConfig.TRAKT_CLIENT_ID, BuildConfig.TRAKT_CLIENT_SECRET), vodSecrets)
    /** Renditions that keep failing are tried last for 14 days (1.9.0). */
    val vodHealth = RenditionHealth(app.getSharedPreferences("vod_health", Context.MODE_PRIVATE))
    val vodLibrary = VodLibrary(app.getSharedPreferences("vod_library", Context.MODE_PRIVATE))
    val vodRepository: VodRepository by lazy {
        VodRepository(VodHttp(mediaClient.newBuilder().readTimeout(15, TimeUnit.SECONDS).build()), { vodSettings.config.value })
    }
    /** Trakt sync (1.8.0): hidden unless a client id is built in or entered in Movies settings. Tokens are Keystore-encrypted. */
    val trakt: TraktClient by lazy {
        TraktClient(vodRepository.http(), { vodSettings.traktApp.value }, vodSecrets)
    }

    val imageLoader: ImageLoader by lazy { ImageLoader.Builder(app)
        .okHttpClient(mediaClient.newBuilder().readTimeout(10, TimeUnit.SECONDS).build())
        .memoryCache { MemoryCache.Builder(app).maxSizePercent(0.15).build() }
        .diskCache { DiskCache.Builder().directory(app.cacheDir.resolve("artwork")).maxSizeBytes(64L * 1024 * 1024).build() }
        .respectCacheHeaders(false) // logos rarely change; keep them for the disk-cache lifetime
        .crossfade(180)
        .build() }
}

class ShowApp : Application(), ImageLoaderFactory {
    /** Swappable so tests can point the app at a local server. */
    lateinit var graph: AppGraph

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }

    override fun newImageLoader(): ImageLoader = graph.imageLoader
}

val Context.appGraph: AppGraph get() = (applicationContext as ShowApp).graph
