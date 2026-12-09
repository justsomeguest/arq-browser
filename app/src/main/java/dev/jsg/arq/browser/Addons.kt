package dev.jsg.arq.browser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Firefox add-ons from addons.mozilla.org: search, and plain-language permissions. */
object Addons {
    /** AMO's display name for each guid we've seen — used when Gecko hasn't loaded one yet. */
    val names = mutableMapOf<String, String>()

    data class Found(
        val guid: String, val name: String, val summary: String, val icon: String?, val xpi: String,
        val users: Long, val rating: Double, val permissions: List<String>, val page: String,
    )

    /** Add-ons that work on Firefox for Android, most used first. */
    suspend fun search(q: String): List<Found> = withContext(Dispatchers.IO) {
        val lang = java.util.Locale.getDefault().toLanguageTag()
        val url = "https://addons.mozilla.org/api/v5/addons/search/?app=android&type=extension&sort=users&page_size=25&lang=$lang" +
            (if (q.isNotBlank()) "&q=" + URLEncoder.encode(q.trim(), "UTF-8") else "&promoted=recommended")
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "Arq/${dev.jsg.arq.BuildConfig.VERSION_NAME}")
        }
        try {
            if (c.responseCode != 200) error("addons.mozilla.org answered ${c.responseCode}")
            val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("results")
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val file = o.optJSONObject("current_version")?.optJSONObject("file") ?: return@mapNotNull null
                // AMO sends names/summaries as {lang: text, …, "_default": lang}, and a missing translation
                // is an explicit JSON null — whose optString is the literal "null", which would skip past
                // every fallback and leave the slug. Try the device language, then the locale AMO itself
                // picked, then English, then anything that isn't null; never fall through to the slug.
                fun text(k: String): String {
                    val v = o.opt(k)
                    if (v === null || v === JSONObject.NULL) return ""
                    if (v !is JSONObject) return v.toString().trim().takeIf { it.isNotEmpty() && !it.equals("null", true) } ?: ""
                    val def = v.opt("_default") as? String
                    for (l in listOf(lang, def, "en-US").filterNotNull().distinct()) {
                        val s = v.opt(l)
                        if (s is String && s.isNotBlank()) return s.trim()
                    }
                    return v.keys().asSequence().filter { it != "_default" }
                        .mapNotNull { key -> (v.opt(key) as? String)?.takeIf { it.isNotBlank() } }
                        .firstOrNull()?.trim() ?: ""
                }
                val perms = file.optJSONArray("permissions")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty() +
                    file.optJSONArray("host_permissions")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
                Found(
                    o.optString("guid"), text("name").ifBlank { o.optString("slug") }, text("summary"),
                    o.optString("icon_url").takeIf { it.isNotBlank() && it != "null" }, file.optString("url"),
                    o.optLong("average_daily_users"), o.optJSONObject("ratings")?.optDouble("average") ?: 0.0, perms.distinct(), o.optString("url"),
                )
            }.filter { it.xpi.isNotBlank() && it.xpi != "null" }
                .onEach { if (it.guid.isNotBlank()) names[it.guid] = it.name }
        } finally { c.disconnect() }
    }

    /** What a permission lets an add-on do, in plain words (the ones worth a second look). Null for harmless ones. */
    fun describe(p: String): String? = when {
        p == "<all_urls>" || p == "*://*/*" || p == "http://*/*" || p == "https://*/*" -> "Read and change everything on every website"
        p.contains("://") -> "Read and change your data on " + p.substringAfter("://").substringBefore('/').removePrefix("*.")
        else -> when (p) {
            "tabs", "activeTab" -> "See your open tabs"
            "history" -> "Read and change your browsing history"
            "bookmarks" -> "Read and change bookmarks"
            "downloads", "downloads.open" -> "Download files and open them"
            "cookies" -> "Read and change cookies"
            "webRequest", "webRequestBlocking", "declarativeNetRequest", "declarativeNetRequestWithHostAccess" -> "See and block what websites load"
            "clipboardRead" -> "Read your clipboard"
            "clipboardWrite" -> "Write to your clipboard"
            "geolocation" -> "Use your location"
            "notifications" -> "Show notifications"
            "nativeMessaging" -> "Talk to other apps"
            "privacy" -> "Change privacy settings"
            "proxy" -> "Route your traffic through a proxy"
            "management" -> "Manage other add-ons"
            "browsingData" -> "Clear browsing data"
            "webNavigation" -> "See which pages you visit"
            else -> null
        }
    }

    fun plain(perms: List<String>, origins: List<String> = emptyList()): List<String> =
        (origins + perms).mapNotNull { describe(it) }.distinct().let { l ->
            if (l.any { it.startsWith("Read and change everything") }) l.filterNot { it.startsWith("Read and change your data on") } else l
        }
}
