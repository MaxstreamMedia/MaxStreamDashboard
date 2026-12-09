package com.maxstream.dashboard.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object AddonStoreRepository {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = HttpClient(CIO)

    val curatedItems: List<StoreCatalogItem> = listOf(
        // ── Stremio Addons ──────────────────────────────────────────────────
        StoreCatalogItem(
            id = "stremio-torrentio",
            name = "Torrentio",
            description = "Streams from YTS, EZTV, RARBG, 1337x, ThePirateBay, KickassTorrents & more.",
            url = "https://torrentio.strem.fun/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "TheBeastLT",
        ),
        StoreCatalogItem(
            id = "stremio-mediafusion",
            name = "MediaFusion",
            description = "Universal P2P, Debrid, Live Sports & Regional Indian/Global streams.",
            url = "https://mediafusion.elfhosted.com/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "ElfHosted",
        ),
        StoreCatalogItem(
            id = "stremio-comet",
            name = "Comet",
            description = "Fast Stremio torrent & debrid scraper with multi-indexer support.",
            url = "https://comet.elfhosted.com/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "g0ldyy / ElfHosted",
        ),
        StoreCatalogItem(
            id = "stremio-jackettio",
            name = "Jackettio",
            description = "Jackett-backed Stremio stream provider for movies and series.",
            url = "https://jackettio.elfhosted.com/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "ElfHosted",
        ),
        StoreCatalogItem(
            id = "stremio-knightcrawler",
            name = "KnightCrawler",
            description = "High-availability torrent & debrid stream indexer.",
            url = "https://knightcrawler.elfhosted.com/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "ElfHosted",
        ),
        StoreCatalogItem(
            id = "stremio-peerflix",
            name = "Peerflix",
            description = "Multi-language torrent streams with Spanish, English & LATAM focus.",
            url = "https://peerflix.mov/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "Peerflix",
        ),
        StoreCatalogItem(
            id = "stremio-tpb",
            name = "ThePirateBay+",
            description = "Classic TPB stream provider for movies, TV shows & anime.",
            url = "https://thepiratebay-plus.strem.fun/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Streams",
            author = "Stremio Community",
        ),
        StoreCatalogItem(
            id = "stremio-nuviostreams",
            name = "Nuvio Streams (HTTP)",
            description = "Direct HTTP/HLS streaming addon without torrenting.",
            url = "https://nuviostreams.hayd.uk/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "HTTP Streams",
            author = "Nuvio",
        ),
        StoreCatalogItem(
            id = "stremio-cinemeta",
            name = "Cinemeta",
            description = "Official Stremio movie & series metadata and IMDb catalogs.",
            url = "https://v3-cinemeta.strem.io/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Catalogs",
            author = "Stremio",
        ),
        StoreCatalogItem(
            id = "stremio-cyberflix",
            name = "Cyberflix Catalog",
            description = "Curated catalogs from Netflix, Prime, Disney+, HBO Max, Apple TV+.",
            url = "https://cyberflix.elfhosted.com/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Catalogs",
            author = "marcojoao",
        ),
        StoreCatalogItem(
            id = "stremio-streaming-catalogs",
            name = "Streaming Catalogs",
            description = "Trending catalogs grouped by streaming service.",
            url = "https://7a82163c306e-stremio-netflix-catalog-addon.baby-beamup.club/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Catalogs",
            author = "rab1t",
        ),
        StoreCatalogItem(
            id = "stremio-tmdb",
            name = "TMDB Addon",
            description = "The Movie Database catalogs, collections, and localized metadata.",
            url = "https://94c8cb9f702d-tmdb-addon.baby-beamup.club/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Catalogs",
            author = "TMDB Community",
        ),
        StoreCatalogItem(
            id = "stremio-kitsu",
            name = "Anime Kitsu",
            description = "Complete anime catalog & episode metadata powered by Kitsu.io.",
            url = "https://anime-kitsu.strem.fun/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Anime",
            author = "TheBeastLT",
        ),
        StoreCatalogItem(
            id = "stremio-opensubtitles-v3",
            name = "OpenSubtitles v3",
            description = "Official Stremio subtitles provider across 60+ languages.",
            url = "https://opensubtitles-v3.strem.io/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Subtitles",
            author = "Stremio",
        ),
        StoreCatalogItem(
            id = "stremio-subdl",
            name = "SubDL Subtitles",
            description = "Fast multi-language subtitle lookup from SubDL.",
            url = "https://subdl.strem.top/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Subtitles",
            author = "SubDL",
        ),
        StoreCatalogItem(
            id = "stremio-usatv",
            name = "USA TV",
            description = "Live US cable, news, entertainment & sports channels.",
            url = "https://848b3516657c-usatv.baby-beamup.club/manifest.json",
            library = StoreLibraryKind.STREMIO,
            targetType = StoreTargetType.ADDON,
            category = "Live TV",
            author = "drykilllogic",
        ),

        // ── Cloudstream Full Library (Repos & .cs3 Extensions) ─────────────
        StoreCatalogItem(
            id = "cs-phisher",
            name = "Phisher Repo",
            description = "All-in-one Cloudstream .cs3 repo with 40+ English, Anime, Asian & Indian providers.",
            url = "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Mega Repo",
            author = "phisher98",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-hexated",
            name = "Hexated Repo",
            description = "Popular Cloudstream .cs3 repository for movies, series, anime & Asian drama.",
            url = "https://raw.githubusercontent.com/hexated/cloudstream-extensions-hexated/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Mega Repo",
            author = "hexated",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-csx",
            name = "CSX (SaurabhKaperwan)",
            description = "Multi-provider Cloudstream repo with Hindi, English & 4K HTTP sources.",
            url = "https://raw.githubusercontent.com/SaurabhKaperwan/CSX/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Indian & Global",
            author = "SaurabhKaperwan",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-storm",
            name = "Stormunplugged Repo",
            description = "Cloudstream extensions for streaming movies, TV & anime.",
            url = "https://raw.githubusercontent.com/Stormunplugged/Stormunplugged/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Global",
            author = "Stormunplugged",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-rowdy",
            name = "Rowdycado Extensions",
            description = "High-quality Cloudstream .cs3 plugins with fast direct links.",
            url = "https://raw.githubusercontent.com/Rowdy-Avenger/Rowdycado-Extensions/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Global",
            author = "Rowdy-Avenger",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-likdev",
            name = "LikDev-256 Tamil & Indian",
            description = "Cloudstream repository focused on Tamil, Telugu, Malayalam & Hindi content.",
            url = "https://raw.githubusercontent.com/LikDev-256/likdev256-tamil-providers/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Indian",
            author = "LikDev-256",
            repoType = "cloudstream",
        ),
        StoreCatalogItem(
            id = "cs-kekik",
            name = "KekikAkademi Repo",
            description = "Turkish & international Cloudstream .cs3 plugins.",
            url = "https://raw.githubusercontent.com/keyiflerolsun/Kekik-cloudstream/builds/repo.json",
            library = StoreLibraryKind.CLOUDSTREAM,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "International",
            author = "keyiflerolsun",
            repoType = "cloudstream",
        ),

        // ── Nuvio Extensions & JS Plugins ──────────────────────────────────
        StoreCatalogItem(
            id = "nuvio-official",
            name = "Nuvio Official Providers",
            description = "Core Nuvio JS streaming plugins for Mobile, TV & Desktop.",
            url = "https://raw.githubusercontent.com/tapframe/nuvio-providers/main/manifest.json",
            library = StoreLibraryKind.NUVIO,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Official JS",
            author = "tapframe",
            repoType = "nuvio",
        ),
        StoreCatalogItem(
            id = "nuvio-community",
            name = "Nuvio Community Providers",
            description = "Extended community JS scrapers & regional sources for Nuvio/MaxStream.",
            url = "https://raw.githubusercontent.com/salmanbappi/nuvio-providers/main/manifest.json",
            library = StoreLibraryKind.NUVIO,
            targetType = StoreTargetType.PLUGIN_REPO,
            category = "Community JS",
            author = "salmanbappi",
            repoType = "nuvio",
        ),
    )

    suspend fun fetchLiveCloudstreamRepos(): Result<List<StoreCatalogItem>> = runCatching {
        val resp = client.get("https://raw.githubusercontent.com/recloudstream/cs-repos/master/repos-db.json")
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}")
        val root = json.parseToJsonElement(resp.bodyAsText())
        val items = mutableListOf<StoreCatalogItem>()
        val array = root as? JsonArray ?: JsonArray(emptyList())
        array.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@forEachIndexed
            val url = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@forEachIndexed
            val desc = obj["description"]?.jsonPrimitive?.contentOrNull ?: "Cloudstream community repository"
            val lang = obj["language"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "MULTI"
            items += StoreCatalogItem(
                id = "cs-live-$idx-${url.hashCode()}",
                name = name,
                description = desc,
                url = url,
                library = StoreLibraryKind.CLOUDSTREAM,
                targetType = StoreTargetType.PLUGIN_REPO,
                category = lang,
                author = "Cloudstream DB",
                repoType = "cloudstream",
                isLiveFetched = true,
            )
        }
        items
    }

    suspend fun fetchLiveStremioAddons(): Result<List<StoreCatalogItem>> = runCatching {
        val endpoints = listOf(
            "https://raw.githubusercontent.com/danamag/stremio-addons-list/main/addons.json",
            "https://stremio-addons.net/api/addons",
        )
        var lastErr: Throwable? = null
        for (endpoint in endpoints) {
            val attempt = runCatching {
                val resp = client.get(endpoint)
                if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}")
                parseStremioDirectory(resp.bodyAsText())
            }
            if (attempt.isSuccess && attempt.getOrNull()?.isNotEmpty() == true) {
                return@runCatching attempt.getOrThrow()
            }
            lastErr = attempt.exceptionOrNull()
        }
        throw lastErr ?: IllegalStateException("Unable to fetch Stremio directory")
    }

    private fun parseStremioDirectory(raw: String): List<StoreCatalogItem> {
        val root = json.parseToJsonElement(raw)
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> root["addons"]?.jsonArray ?: root["data"]?.jsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        val items = mutableListOf<StoreCatalogItem>()
        array.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val manifest = (obj["manifest"] as? JsonObject) ?: obj
            val name = manifest["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@forEachIndexed
            val url = obj["transportUrl"]?.jsonPrimitive?.contentOrNull
                ?: obj["manifestUrl"]?.jsonPrimitive?.contentOrNull
                ?: obj["url"]?.jsonPrimitive?.contentOrNull
                ?: return@forEachIndexed
            val cleanUrl = if (url.endsWith("manifest.json")) url else "${url.trimEnd('/')}/manifest.json"
            val desc = manifest["description"]?.jsonPrimitive?.contentOrNull
                ?: obj["description"]?.jsonPrimitive?.contentOrNull
                ?: "Stremio community addon"
            val category = (manifest["resources"] as? JsonArray)?.firstOrNull()?.let { res ->
                when (res) {
                    is JsonObject -> res["name"]?.jsonPrimitive?.contentOrNull
                    else -> res.jsonPrimitive.contentOrNull
                }
            }?.replaceFirstChar { it.uppercase() } ?: "Community"
            items += StoreCatalogItem(
                id = "stremio-live-$idx-${cleanUrl.hashCode()}",
                name = name,
                description = desc,
                url = cleanUrl,
                library = StoreLibraryKind.STREMIO,
                targetType = StoreTargetType.ADDON,
                category = category,
                author = "Stremio Community",
                isLiveFetched = true,
            )
        }
        return items
    }

    suspend fun inspectCustomRepoUrl(rawUrl: String): Result<StoreCatalogItem> = runCatching {
        val url = rawUrl.trim()
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Enter a valid http:// or https:// URL"
        }
        val resp = client.get(url)
        if (!resp.status.isSuccess()) error("HTTP ${resp.status.value}")
        val obj = json.parseToJsonElement(resp.bodyAsText()).jsonObject
        val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: url.substringAfterLast('/')
        val desc = obj["description"]?.jsonPrimitive?.contentOrNull ?: "Custom imported repository/manifest"
        val isCloudstream = obj.containsKey("pluginLists") || url.endsWith("repo.json", ignoreCase = true)
        val isStremio = obj.containsKey("resources") || (obj.containsKey("id") && obj.containsKey("types"))
        val library = when {
            isCloudstream -> StoreLibraryKind.CLOUDSTREAM
            isStremio -> StoreLibraryKind.STREMIO
            else -> StoreLibraryKind.NUVIO
        }
        val targetType = if (isStremio) StoreTargetType.ADDON else StoreTargetType.PLUGIN_REPO
        val repoType = when (library) {
            StoreLibraryKind.CLOUDSTREAM -> "cloudstream"
            StoreLibraryKind.NUVIO -> "nuvio"
            else -> null
        }
        StoreCatalogItem(
            id = "custom-${url.hashCode()}",
            name = name,
            description = desc,
            url = url,
            library = library,
            targetType = targetType,
            category = "Custom",
            author = "Imported",
            repoType = repoType,
            isLiveFetched = true,
        )
    }
}
