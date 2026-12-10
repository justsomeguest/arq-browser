@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package dev.jsg.arq.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.jsg.arq.MainActivity
import dev.jsg.arq.browser.Browser
import dev.jsg.arq.browser.Downloads
import dev.jsg.arq.browser.Engine
import dev.jsg.arq.browser.Search
import dev.jsg.arq.data.HistoryEntry
import dev.jsg.arq.data.HistoryStore
import dev.jsg.arq.data.Prefs
import dev.jsg.arq.net.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.mozilla.geckoview.StorageController
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

enum class Screen { None, Settings, History, Downloads, Extensions, Passwords }

@Composable
fun FullScreen(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { MIcon(Sym.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Text(title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 12.dp).semantics { heading() })
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

// ======================================================================= Settings

@Composable
fun SettingsScreen(activity: MainActivity, onBack: () -> Unit, onOpen: (Screen) -> Unit) {
    var engineDialog by remember { mutableStateOf(false) }
    var dohDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var fireOnDialog by remember { mutableStateOf(false) }
    var fireproofDialog by remember { mutableStateOf(false) }
    var burnDialog by remember { mutableStateOf(false) }
    var profilesDialog by remember { mutableStateOf(false) }
    var backupDialog by remember { mutableStateOf(false) }
    var appsDialog by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    fun apply() = Engine.applySettings()
    LaunchedEffect(Unit) { Engine.refreshExtensions() }

    FullScreen("Settings", onBack) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 48.dp), modifier = Modifier.navigationBarsPadding()) {
            if (updatePending()) {
                item { UpdateCard(onOpenPage = { Browser.open(it, inNewTab = true); onBack() }) }
                item { Spacer(Modifier.height(12.dp)) }
            }
            item {
                dev.jsg.arq.data.Profiles.load()
                val p = dev.jsg.arq.data.Profiles.current
                Surface(onClick = { profilesDialog = true }, shape = RoundedCornerShape(rd(32.dp)), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProfileAvatar(p, 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (dev.jsg.arq.data.Profiles.list.size > 1) "Profile · tap to switch" else "Add profiles to keep work, home and more apart",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            )
                        }
                        MIcon(Sym.KeyboardArrowDown, null, tint = cs.onSurfaceVariant)
                    }
                }
            }
            if (activity.isDefaultBrowser) item {
                Surface(onClick = { activity.openDefaultBrowserSettings() }, shape = RoundedCornerShape(32.dp), color = cs.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        MIcon(Sym.Check, null, tint = cs.primary)
                        Spacer(Modifier.width(14.dp))
                        Text("Arq is your default browser", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else item {
                Surface(onClick = { activity.openDefaultBrowserSettings() }, shape = RoundedCornerShape(32.dp), color = cs.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        // The real app icon: its background colour plus the adaptive foreground (72dp visible of 108dp).
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.res.colorResource(dev.jsg.arq.R.color.ic_bg)),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.foundation.Image(
                                androidx.compose.ui.res.painterResource(dev.jsg.arq.R.drawable.ic_launcher_fg), null,
                                Modifier.requiredSize(78.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Make Arq your default browser", style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer)
                            Text("Open links from every app in Arq", style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer)
                        }
                    }
                }
            }

            item { SectionLabel("Appearance") }
            item {
                ChoiceGroup("Theme", listOf("System", "Light", "Dark"), Prefs.themeMode, index = 0, count = 6) {
                    Prefs.themeMode = it; apply()
                }
            }
            item { ToggleRow("OLED black", Prefs.oled, 1, 6, "Pure black in dark mode — saves battery on OLED screens") { Prefs.oled = it; apply() } }
            item { AccentPicker(2, 6) }
            item { ChoiceGroup("Websites", listOf("Auto", "Light", "Dark"), Prefs.webTheme, index = 3, count = 6) { Prefs.webTheme = it; apply() } }
            item {
                ToggleRow("Darken every site", Prefs.darkenSites, 4, 6, "Sites without a dark mode turn dark too while websites are dark. Uses Dark Reader, built in.") {
                    Prefs.darkenSites = it; Engine.applyDarkReader()
                }
            }
            item { ToggleRow("Hide bar while scrolling", Prefs.autoHideBar, 5, 6, "Slides away as you scroll down a page, back when you scroll up") { Prefs.autoHideBar = it } }
            item {
                SettingBlock("Text size · ${(Prefs.fontScale * 100).toInt()}%", 0, 2) {
                    Slider(value = Prefs.fontScale, onValueChange = { Prefs.fontScale = (Math.round(it * 20) / 20f) }, onValueChangeFinished = { apply() }, valueRange = 0.7f..1.8f)
                }
            }
            item {
                SettingBlock("Corners · ${(Prefs.roundness * 100).toInt()}%", 1, 2) {
                    Slider(value = Prefs.roundness, onValueChange = { Prefs.roundness = (Math.round(it * 10) / 10f) }, valueRange = 0.4f..1.6f)
                }
            }

            item { SectionLabel("Search") }
            item { ClickRow("Search engine", Search.engine.name, 0, 2) { engineDialog = true } }
            item { ToggleRow("Search suggestions", Prefs.suggestions, 1, 2, "From DuckDuckGo autocomplete; never in private tabs") { Prefs.suggestions = it } }

            item { SectionLabel("Home") }
            item {
                ChoiceGroup("Homepage", listOf("Arq home", "Blank", "A page"), Prefs.homeMode, index = 0, count = if (Prefs.homeMode == 2) 2 else 1) { Prefs.homeMode = it }
            }
            if (Prefs.homeMode == 2) item {
                TextRow("Homepage address", Prefs.homeUrl, "e.g. duckduckgo.com", 1, 2) { Prefs.homeUrl = it }
            }
            item {
                Text(
                    when (Prefs.homeMode) {
                        1 -> "New tabs show just the Arq logo. Tap it to search."
                        2 -> "New tabs open this page. Long-press + for a private search."
                        else -> "Clock, weather, pinned sites, Wikipedia and Hacker News. Customise it below."
                    },
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
                )
            }
            item { ChoiceGroup("Clock", listOf("System", "12-hour", "24-hour"), Prefs.clock, index = 0, count = 7) { Prefs.clock = it } }
            item { ToggleRow("Weather", Prefs.homeWeather, 1, 7, "Open-Meteo, no account needed") { Prefs.homeWeather = it } }
            item { TextRow("Weather city", Prefs.weatherCity, "Leave empty to use your location", 2, 7) { Prefs.weatherCity = it } }
            item { ToggleRow("Fahrenheit", Prefs.fahrenheit, 3, 7) { Prefs.fahrenheit = it } }
            item { ToggleRow("Wikipedia", Prefs.homeWiki, 4, 7, "Featured article, news, on this day") { Prefs.homeWiki = it } }
            item { ToggleRow("Hacker News", Prefs.homeHN, 5, 7) { Prefs.homeHN = it } }
            item { ToggleRow("Recently visited", Prefs.homeRecent, 6, 7) { Prefs.homeRecent = it } }

            item { SectionLabel("Ad blocker") }
            item {
                val ubo = Engine.adBlocker
                ToggleRow(
                    "Block ads", Prefs.adBlock && ubo?.metaData?.enabled != false, 0, 2,
                    when {
                        Engine.adBlockInstalling.value -> "Setting up uBlock Origin…"
                        ubo != null -> "uBlock Origin ${ubo.metaData.version} · ads, trackers, malware & annoyances"
                        else -> "uBlock Origin — open-source, built in"
                    },
                ) { Engine.setAdBlock(activity, it) }
            }
            item {
                ClickRow("Filters & allowed sites", "Choose filter lists, allow ads on sites you support", 1, 2) {
                    val url = Engine.adBlocker?.metaData?.optionsPageUrl
                    if (url != null) { Browser.newTab(url); onBack() } else Browser.host?.snack("Turn on the ad blocker first")
                }
            }

            item { SectionLabel("UI") }
            item { ToggleRow("Auto open keyboard on launch", Prefs.autoOpenKeyboard, 0, 1, "Show the keyboard automatically when opening Arq") { Prefs.autoOpenKeyboard = it } }

            item { SectionLabel("Privacy & security") }
            item { ChoiceGroup("Tracking protection", listOf("Off", "Standard", "Strict"), Prefs.etp, index = 0, count = 6) { Prefs.etp = it; apply() } }
            item { ToggleRow("HTTPS-only mode", Prefs.httpsOnly, 1, 6, "Upgrade every connection to HTTPS") { Prefs.httpsOnly = it; apply() } }
            item { ToggleRow("Global Privacy Control", Prefs.gpc, 2, 6, "Tell sites not to sell or share your data") { Prefs.gpc = it; apply() } }
            item { ToggleRow("Safe Browsing", Prefs.safeBrowsing, 3, 6, "Warn about phishing and malware") { Prefs.safeBrowsing = it; apply() } }
            item { ClickRow("Secure DNS (DNS over HTTPS)", Engine.dohName(), 4, 6) { dohDialog = true } }
            item { ClickRow("Clear browsing data", "History, cookies, cache, permissions", 5, 6) { clearDialog = true } }

            item { SectionLabel("Forget & lock") }
            val fireRows = if (Prefs.forget) 5 else 2
            item {
                ToggleRow(
                    "Forget everything when closed", Prefs.forget, 0, fireRows,
                    "Every start is a blank slate, like DuckDuckGo: tabs, history, cookies and sign-ins are erased. Fireproofed sites stay signed in.",
                ) { on -> if (on) fireOnDialog = true else Prefs.forget = false }
            }
            if (Prefs.forget) {
                item { ToggleRow("Ask to fireproof after signing in", Prefs.fireAsk, 1, fireRows, "Offers to keep a site signed in right after you sign in to it") { Prefs.fireAsk = it } }
                item {
                    val n = Prefs.fireproof.size
                    ClickRow("Fireproofed sites", if (n == 0) "None yet: every site is forgotten" else "$n ${if (n == 1) "site stays" else "sites stay"} signed in", 2, fireRows) { fireproofDialog = true }
                }
                item { ClickRow("Forget now", "Erase this session and start fresh", 3, fireRows) { burnDialog = true } }
            }
            item {
                ToggleRow(
                    "App lock", Prefs.appLock, fireRows - 1, fireRows,
                    "Fingerprint, face or your screen lock to open Arq. Hides Arq's preview in Recents on Android 13+.",
                ) { on ->
                    if (!on) {
                        Prefs.appLock = false; activity.applyRecentsPrivacy()
                    } else if (!activity.canAuthenticate()) {
                        Browser.host?.snack("Set up a screen lock or fingerprint in Android settings first", "Settings") {
                            runCatching { activity.startActivity(android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) }
                        }
                    } else activity.authenticate("Turn on app lock", "Confirm it's you") { ok ->
                        if (ok) { Prefs.appLock = true; activity.applyRecentsPrivacy() }
                    }
                }
            }

            item { SectionLabel("Tabs & speed") }
            item {
                ChoiceGroup("Put idle tabs to sleep", listOf("5 min", "30 min", "2 hours", "Never"), Prefs.sleepAfter, index = 0, count = 4) { Prefs.sleepAfter = it; Browser.sleepCheck() }
            }
            item {
                SettingBlock("How sleeping works", 1, 4) {
                    Text(
                        "A sleeping tab keeps its place, history and scroll position but uses no memory or battery, and reloads when you open it. " +
                            "Tabs playing audio or video, on a call, private tabs and sites you keep awake never sleep. Arq also sleeps tabs when the phone runs short of memory.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                ChoiceGroup("Close tabs you haven't used for", listOf("Never", "A day", "A week", "A month"), Prefs.closeAfter, index = 2, count = 4) { Prefs.closeAfter = it; Browser.sleepCheck() }
            }
            item {
                ToggleRow(
                    "Connect ahead while typing", Prefs.preconnect, 3, 4,
                    "Opens the connection to your search engine, and to a site whose address Arq recognises, before you press Go. Never in private tabs.",
                ) { Prefs.preconnect = it }
            }

            item { SectionLabel("Sites") }
            item { ToggleRow("JavaScript", Prefs.javascript, 0, 5) { Prefs.javascript = it; apply() } }
            item { ToggleRow("Always allow zoom", Prefs.forceZoom, 1, 5, "Pinch-zoom even when a site blocks it") { Prefs.forceZoom = it; apply() } }
            item { ChoiceGroup("Autoplay", listOf("Allow", "No sound", "Block"), Prefs.autoplay, index = 2, count = 5) { Prefs.autoplay = it } }
            item { ToggleRow("Desktop site by default", Prefs.desktopDefault, 3, 5) { Prefs.desktopDefault = it } }
            item {
                ToggleRow(
                    "Restore tabs on launch", Prefs.restoreTabs && !Prefs.forget, 4, 5,
                    if (Prefs.forget) "Off while Forget everything when closed is on" else null, enabled = !Prefs.forget,
                ) { Prefs.restoreTabs = it }
            }

            item { SectionLabel("Your stuff") }
            item {
                val n = dev.jsg.arq.data.Vault.logins.size
                ClickRow("Passwords, passkeys & autofill", if (n == 0) "Save passwords, cards and addresses · passkeys" else "$n saved ${if (n == 1) "password" else "passwords"} · passkeys · cards · addresses", 0, 5) { onOpen(Screen.Passwords) }
            }
            item {
                // Counted off the main thread: a long history made opening Settings stutter.
                var pages by remember { mutableStateOf<Int?>(null) }
                val hv = HistoryStore.version.intValue
                LaunchedEffect(hv) { pages = withContext(Dispatchers.IO) { runCatching { HistoryStore.count() }.getOrDefault(0) } }
                ClickRow("History", pages?.let { "$it pages" } ?: "Pages you've visited", 1, 5) { onOpen(Screen.History) }
            }
            item { ClickRow("Downloads", "${Downloads.all().size} files", 2, 5) { onOpen(Screen.Downloads) } }
            item { ClickRow("Add-ons", "${Engine.extensions.size} installed · uBlock Origin, Dark Reader…", 3, 5) { onOpen(Screen.Extensions) } }
            item {
                dev.jsg.arq.browser.WebApps.load()
                val n = dev.jsg.arq.browser.WebApps.apps.size
                ClickRow("Installed web apps", if (n == 0) "Install a site from the menu when it offers an app" else "$n installed", 4, 5) { appsDialog = true }
            }

            item { SectionLabel("Backup") }
            item { ClickRow("Encrypted backup", "Save or restore settings, profiles, tabs, history and passwords in one password-protected file", 0, 1) { backupDialog = true } }

            item { SectionLabel("Advanced") }
            item {
                ToggleRow(
                    "Experimental web features", Prefs.experimentalWeb, 0, 4,
                    "WebGPU, CSS masonry, cross-page view transitions and Web MIDI before Firefox ships them on Android. Restart Arq after changing.",
                ) { Prefs.experimentalWeb = it; apply() }
            }
            item {
                ToggleRow("Show Arq in user agent", Prefs.uaArq, 1, 4, "Websites see “Arq/${dev.jsg.arq.BuildConfig.VERSION_NAME}” after Firefox. Turn off if a site misbehaves.") {
                    Prefs.uaArq = it; Browser.applyUserAgent()
                }
            }
            item { ToggleRow("Remote debugging", Prefs.remoteDebugging, 2, 4, "Debug pages from desktop Firefox via USB") { Prefs.remoteDebugging = it; apply() } }
            item { ClickRow("about:config", "Every Gecko preference, for experts", 3, 4) { Browser.newTab("about:config"); onBack() } }

            item { SectionLabel("Updates") }
            item { UpdateSection(onOpenPage = { Browser.open(it, inNewTab = true); onBack() }) }

            item { SectionLabel("About") }
            item {
                SettingBlock("Arq ${dev.jsg.arq.BuildConfig.VERSION_NAME}", 0, 1) {
                    Text(
                        "A fork of Ark Browser by visiuun · github.com/visiuun/ark-browser\n" +
                            "The original Ark Browser is free for noncommercial use: PolyForm Noncommercial 1.0.0 + Ark terms, credit required — credit given here.\n" +
                            "Arq keeps those terms for the original work; AI features have been removed and local bookmarks added.\n\n" +
                            "Engine: Mozilla GeckoView ${org.mozilla.geckoview.BuildConfig.MOZ_APP_VERSION} (Firefox)\n" +
                            "UI: Material 3 Expressive\n" +
                            "Data: Open-Meteo, OpenStreetMap Nominatim, Wikipedia, Hacker News, DuckDuckGo suggestions — all free, no accounts.",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (engineDialog) AlertDialog(
        onDismissRequest = { engineDialog = false },
        title = { Text("Search engine") },
        text = {
            Column {
                Search.engines.forEach { e ->
                    Row(Modifier.fillMaxWidth().clip(CircleShape).selectable(selected = Prefs.searchEngine == e.id, role = androidx.compose.ui.semantics.Role.RadioButton) { Prefs.searchEngine = e.id; engineDialog = false }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(Prefs.searchEngine == e.id, null); Spacer(Modifier.width(10.dp)); Text(e.name)
                    }
                }
            }
        },
        confirmButton = { TextButton({ engineDialog = false }) { Text("Done") } },
    )

    if (dohDialog) AlertDialog(
        onDismissRequest = { dohDialog = false },
        title = { Text("Secure DNS") },
        text = {
            var custom by remember { mutableStateOf(Prefs.dohCustom.ifBlank { "https://" }) }
            var editing by remember { mutableStateOf(Prefs.doh == Engine.DOH_CUSTOM) }
            val ok = Engine.validDoh(custom)
            val showError = !ok && custom.length > 8
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Engine.DOH.forEachIndexed { i, d ->
                    Row(Modifier.fillMaxWidth().clip(CircleShape).selectable(selected = Prefs.doh == i && !editing, role = androidx.compose.ui.semantics.Role.RadioButton) { Prefs.doh = i; Engine.applySettings(); dohDialog = false }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(Prefs.doh == i && !editing, null); Spacer(Modifier.width(10.dp)); Text(d.name)
                    }
                }
                Row(Modifier.fillMaxWidth().clip(CircleShape).selectable(selected = editing, role = androidx.compose.ui.semantics.Role.RadioButton) { editing = true }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(editing, null); Spacer(Modifier.width(10.dp)); Text("Custom")
                }
                if (editing) {
                    OutlinedTextField(
                        custom, { custom = it.trim() }, singleLine = true, shape = RoundedCornerShape(16.dp),
                        label = { Text("Resolver URL") }, isError = showError,
                        supportingText = { Text(if (showError) "Needs a full https:// address" else "e.g. https://dns.example.com/dns-query") },
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri, imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    TextButton(
                        onClick = { Prefs.dohCustom = custom; Prefs.doh = Engine.DOH_CUSTOM; Engine.applySettings(); dohDialog = false },
                        enabled = ok, modifier = Modifier.align(Alignment.End),
                    ) { Text("Use this resolver") }
                }
            }
        },
        confirmButton = { TextButton({ dohDialog = false }) { Text("Done") } },
    )

    if (backupDialog) BackupDialog(activity) { backupDialog = false }
    if (appsDialog) AlertDialog(
        onDismissRequest = { appsDialog = false },
        title = { Text("Installed web apps") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                if (dev.jsg.arq.browser.WebApps.apps.isEmpty()) Text("None yet. When a site can be installed, the menu shows Install instead of Home.")
                dev.jsg.arq.browser.WebApps.apps.toList().forEach { a ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(a.name, Modifier.weight(1f).clip(CircleShape).clickable { activity.startActivity(dev.jsg.arq.browser.WebApps.launchIntent(activity, a).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium)
                        IconButton({ dev.jsg.arq.browser.WebApps.remove(activity, a) }) { MIcon(Sym.Delete, "Remove ${a.name}") }
                    }
                }
            }
        },
        confirmButton = { TextButton({ appsDialog = false }) { Text("Done") } },
    )
    if (profilesDialog) ProfilesDialog(activity, onSwitched = onBack) { profilesDialog = false }
    if (clearDialog) ClearDataDialog { clearDialog = false }
    if (fireOnDialog) FireOnDialog { fireOnDialog = false }
    if (fireproofDialog) FireproofDialog { fireproofDialog = false }
    if (burnDialog) AlertDialog(
        onDismissRequest = { burnDialog = false },
        icon = { MIcon("*" + Sym.Fire, null, tint = cs.error) },
        title = { Text("Forget everything now?") },
        text = {
            val n = Prefs.fireproof.size
            Text(
                "This closes all your tabs and erases history, cookies, site data and sign-ins right now. It can't be undone." +
                    if (n > 0) " Your $n fireproofed ${if (n == 1) "site stays" else "sites stay"} signed in." else "",
            )
        },
        confirmButton = {
            TextButton({ burnDialog = false; onBack(); dev.jsg.arq.browser.Fire.burn { Browser.host?.snack("Everything was erased") } }) { Text("Forget everything", color = cs.error) }
        },
        dismissButton = { TextButton({ burnDialog = false }) { Text("Cancel") } },
    )
}

/** Encrypted backup: save one with a password, or restore one. */
@Composable
private fun BackupDialog(activity: MainActivity, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var restoring by remember { mutableStateOf<ByteArray?>(null) }
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val saving = restoring == null
    val ok = if (saving) password.length >= 8 && password == again else password.isNotEmpty()
    AlertDialog(
        onDismissRequest = { if (!busy) onDone() },
        icon = { MIcon(Sym.Backup, null) },
        title = { Text(if (saving) "Encrypted backup" else "Restore backup") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text(
                    if (saving) "Settings, profiles, spaces, pins, open tabs, history, and saved passwords, cards and addresses, in one file locked with a password. " +
                        "Website sign-ins aren't included. If you forget the password, the backup can't be opened."
                    else "Settings are replaced; passwords, history and tabs are added to what's here. Arq restarts afterwards.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    password, { password = it; error = null }, singleLine = true, shape = RoundedCornerShape(16.dp), label = { Text("Backup password") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    supportingText = if (saving) ({ Text("At least 8 characters") }) else null,
                )
                if (saving) OutlinedTextField(
                    again, { again = it }, singleLine = true, shape = RoundedCornerShape(16.dp), label = { Text("Same password again") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
                    isError = again.isNotEmpty() && again != password,
                )
                error?.let { Text(it, color = cs.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
                if (busy) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                if (saving) TextButton(onClick = {
                    activity.openBackup { bytes -> if (bytes == null) error = "Couldn't read that file" else { restoring = bytes; password = ""; again = "" } }
                }, enabled = !busy, modifier = Modifier.padding(top = 8.dp)) { MIcon(Sym.Upload, null); Spacer(Modifier.width(8.dp)); Text("Restore a backup instead") }
            }
        },
        confirmButton = {
            TextButton(enabled = ok && !busy, onClick = {
                busy = true
                val pw = password
                val data = restoring
                if (data == null) {
                    Browser.saveNow(sync = true)
                    scope.launch(Dispatchers.Default) {
                        val r = runCatching { dev.jsg.arq.data.Backup.export(activity, pw) }
                        withContext(Dispatchers.Main) {
                            busy = false
                            r.onSuccess { activity.saveBackup(it); onDone() }.onFailure { error = "Couldn't make the backup: ${it.message}" }
                        }
                    }
                } else {
                    Browser.saveNow(sync = true)
                    Browser.frozen = true
                    scope.launch(Dispatchers.Default) {
                        val r = runCatching { dev.jsg.arq.data.Backup.restore(activity, data, pw) }
                        withContext(Dispatchers.Main) {
                            busy = false
                            r.onSuccess { what ->
                                Browser.host?.snack("Restored $what. Restarting…")
                                kotlinx.coroutines.delay(1_200)
                                activity.restartArk()
                            }.onFailure { Browser.frozen = false; error = it.message ?: "Couldn't restore" }
                        }
                    }
                }
            }) { Text(if (saving) "Save backup" else "Restore") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDone) { Text("Cancel") } },
    )
}

@Composable
internal fun ProfileAvatar(p: dev.jsg.arq.data.Profiles.Profile, size: androidx.compose.ui.unit.Dp) {
    val c = androidx.compose.ui.graphics.Color(p.color)
    Box(Modifier.size(size).clip(MaterialShapes.Cookie9Sided.toShape()).background(c), contentAlignment = Alignment.Center) {
        Text(p.name.firstOrNull()?.uppercase() ?: "?", color = if (c.luminance() > 0.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleMedium)
    }
}

private val PROFILE_COLORS = listOf(0xFF8E3F63, 0xFF3F6FD8, 0xFF00897B, 0xFF43A047, 0xFFEF6C00, 0xFF8E24AA).map { it.toInt() }

/** Switch, add, rename and delete profiles. */
@Composable
private fun ProfilesDialog(activity: MainActivity, onSwitched: () -> Unit, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val P = dev.jsg.arq.data.Profiles
    var editing by remember { mutableStateOf<dev.jsg.arq.data.Profiles.Profile?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<dev.jsg.arq.data.Profiles.Profile?>(null) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Profiles") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text(
                    "Each profile has its own tabs, history, cookies and sign-ins. Settings, passwords, pins and spaces are shared.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp),
                )
                P.list.forEach { p ->
                    val cur = p.id == Prefs.profile
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable {
                            if (!cur) { Browser.switchProfile(p.id); Browser.host?.snack("Switched to ${p.name}"); onDone(); onSwitched() }
                        }.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileAvatar(p, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        if (cur) MIcon(Sym.Check, "In use", tint = cs.primary)
                        IconButton({ editing = p }) { MIcon(Sym.Edit, "Edit ${p.name}", tint = cs.onSurfaceVariant) }
                    }
                }
                if (P.list.size < P.MAX) TextButton(onClick = { adding = true }) { MIcon(Sym.Add, null); Spacer(Modifier.width(6.dp)); Text("Add profile") }
            }
        },
        confirmButton = { TextButton(onDone) { Text("Done") } },
    )
    if (adding || editing != null) {
        val p = editing
        var name by remember { mutableStateOf(p?.name ?: "") }
        var color by remember { mutableStateOf(p?.color ?: PROFILE_COLORS[P.list.size % PROFILE_COLORS.size]) }
        AlertDialog(
            onDismissRequest = { adding = false; editing = null },
            title = { Text(if (p == null) "New profile" else "Edit profile") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it.take(24) }, singleLine = true, shape = RoundedCornerShape(16.dp), label = { Text("Name") }, placeholder = { Text("Work, School, Kids…") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 14.dp)) {
                        PROFILE_COLORS.forEach { c ->
                            Box(
                                Modifier.size(34.dp).clip(if (c == color) MaterialShapes.Cookie9Sided.toShape() else CircleShape).background(androidx.compose.ui.graphics.Color(c)).clickable { color = c },
                                contentAlignment = Alignment.Center,
                            ) { if (c == color) MIcon(Sym.Check, "Selected", Modifier.size(18.dp), tint = androidx.compose.ui.graphics.Color.White) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    if (p == null) P.add(name, color) else P.update(p.copy(name = name.trim(), color = color))
                    adding = false; editing = null
                }) { Text(if (p == null) "Create" else "Save") }
            },
            dismissButton = {
                if (p != null && p.id != 0 && p.id != Prefs.profile) TextButton({ deleting = p; editing = null }) { Text("Delete", color = cs.error) }
                else TextButton({ adding = false; editing = null }) { Text("Cancel") }
            },
        )
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${p.name}?") },
            text = { Text("Its tabs, history, cookies and sign-ins are erased. This can't be undone.") },
            confirmButton = { TextButton({ P.delete(activity, p.id); deleting = null }) { Text("Delete", color = cs.error) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } },
        )
    }
}

/** Colour: the wallpaper's (Android 12+), Arq's own, a preset, or any hue. */
@Composable
private fun AccentPicker(index: Int, count: Int) {
    val cs = MaterialTheme.colorScheme
    val wallpaper = Build.VERSION.SDK_INT >= 31
    val custom = Prefs.accent != 0 && Prefs.accent !in ACCENTS
    SettingBlock("Colour", index, count) {
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            if (wallpaper) item { Swatch(cs.primary.takeIf { Prefs.dynamicColor && Prefs.accent == 0 } ?: androidx.compose.ui.graphics.Color(0xFF6D8BA8), "Wallpaper", Prefs.dynamicColor && Prefs.accent == 0, label = "W") { Prefs.accent = 0; Prefs.dynamicColor = true } }
            item { Swatch(androidx.compose.ui.graphics.Color(0xFF8E3F63), "Arq pink", Prefs.accent == 0 && (!Prefs.dynamicColor || !wallpaper)) { Prefs.accent = 0; Prefs.dynamicColor = false } }
            items(ACCENTS) { c -> Swatch(androidx.compose.ui.graphics.Color(c), "Colour", Prefs.accent == c) { Prefs.accent = c } }
        }
        var hue by remember { mutableStateOf(if (custom) FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(Prefs.accent, it) }[0] else 200f) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
            Text("Any colour", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Slider(
                value = hue, valueRange = 0f..359f,
                onValueChange = { hue = it; Prefs.accent = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(it, 0.65f, 0.5f)) },
                modifier = Modifier.weight(1f),
                // The slider shows its hue only once a custom colour is in use; otherwise it's in the theme's colours.
                colors = if (custom) androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hue, 0.65f, 0.5f))),
                    activeTrackColor = androidx.compose.ui.graphics.Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hue, 0.65f, 0.5f))),
                ) else androidx.compose.material3.SliderDefaults.colors(),
            )
        }
    }
}

@Composable
private fun Swatch(color: androidx.compose.ui.graphics.Color, name: String, selected: Boolean, label: String? = null, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(44.dp).clip(if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape).background(color)
            .selectable(selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) MIcon(Sym.Check, null, Modifier.size(20.dp), tint = androidx.compose.ui.graphics.Color.White)
        else if (label != null) Text(label, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

/** Turning fire mode on: say plainly what will be lost, and let the user keep the sites they're signed in to. */
@Composable
private fun FireOnDialog(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val open = remember {
        Browser.tabs.filter { !it.private }.map { dev.jsg.arq.browser.Fire.siteOf(it.url) }
            .filter { it.isNotBlank() && it !in Prefs.fireproof }.distinct()
    }
    val keep = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDone,
        icon = { MIcon("*" + Sym.Fire, null, tint = cs.error) },
        title = { Text("Forget everything when closed?") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text(
                    "Every time Arq closes and starts again, it erases your tabs, history, cookies, site data and " +
                        "permissions. You'll be signed out of every site that isn't fireproofed.",
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "That includes everything you have open and saved right now, the next time Arq closes. It can't be undone.",
                    color = cs.error, style = MaterialTheme.typography.bodyMedium,
                )
                if (open.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Keep signed in to:", style = MaterialTheme.typography.titleSmall)
                    open.forEach { site ->
                        Row(
                            Modifier.fillMaxWidth().clip(CircleShape).toggleable(site in keep, role = androidx.compose.ui.semantics.Role.Checkbox) { if (it) keep.add(site) else keep.remove(site) }.heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) { Checkbox(site in keep, null); Spacer(Modifier.width(8.dp)); Text(site) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                keep.forEach { Prefs.setFireproof(it, true) }
                Prefs.forget = true
                Browser.saveNow()
                Browser.host?.snack("Arq will forget everything when it closes")
                onDone()
            }) { Text("Turn on", color = cs.error) }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel") } },
    )
}

/** The fireproofed sites, each removable (with a warning that it'll be signed out). */
@Composable
private fun FireproofDialog(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var removing by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDone,
        icon = { MIcon("*" + Sym.Fire, null, tint = cs.primary) },
        title = { Text("Fireproofed sites") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text(
                    "These keep their cookies and sign-ins when Arq forgets everything else. Fireproof a site from its site info (the icon left of the address), or when Arq asks after you sign in.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                if (Prefs.fireproof.isEmpty()) Text("No sites yet.")
                Prefs.fireproof.toList().forEach { site ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(site, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        IconButton({ removing = site }) { MIcon(Sym.Close, "Remove $site") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDone) { Text("Done") } },
    )
    removing?.let { site ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Stop fireproofing $site?") },
            text = { Text("You'll be signed out of $site, and its data erased, the next time Arq closes.") },
            confirmButton = { TextButton({ Prefs.setFireproof(site, false); removing = null }) { Text("Remove", color = cs.error) } },
            dismissButton = { TextButton({ removing = null }) { Text("Keep") } },
        )
    }
}

@Composable
private fun ClearDataDialog(onDone: () -> Unit) {
    val labels = listOf("Browsing history", "Cookies & site data", "Cached images and files", "Site permissions", "Download list", "Open tabs")
    val checked = remember { mutableStateListOf(true, true, true, false, false, false) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Clear browsing data") },
        text = {
            Column {
                labels.forEachIndexed { i, l ->
                    Row(Modifier.fillMaxWidth().clip(CircleShape).toggleable(checked[i], role = androidx.compose.ui.semantics.Role.Checkbox) { checked[i] = it }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked[i], null); Spacer(Modifier.width(8.dp)); Text(l)
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                if (checked[0]) { HistoryStore.clear(); Browser.forgetClosed() }
                if (checked[2]) dev.jsg.arq.net.Net.clearDisk()
                var flags = 0L
                if (checked[1]) flags = flags or StorageController.ClearFlags.COOKIES or StorageController.ClearFlags.DOM_STORAGES or StorageController.ClearFlags.AUTH_SESSIONS
                if (checked[2]) flags = flags or StorageController.ClearFlags.ALL_CACHES
                if (checked[3]) flags = flags or StorageController.ClearFlags.PERMISSIONS
                if (flags != 0L) Engine.runtime.storageController.clearData(flags)
                if (checked[4]) Downloads.clear()
                if (checked[5]) { Browser.closeAll(false, undoable = false); Browser.closeAll(true, undoable = false); Browser.forgetClosed() }
                Browser.host?.snack("Browsing data cleared")
                onDone()
            }) { Text("Clear") }
        },
        dismissButton = { TextButton(onDone) { Text("Cancel") } },
    )
}

@Composable
internal fun SettingBlock(title: String, index: Int, count: Int, content: @Composable () -> Unit) {
    Surface(shape = segmentShape(index, count), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
internal fun ChoiceGroup(title: String, options: List<String>, selected: Int, enabled: Boolean = true, index: Int, count: Int, onSelect: (Int) -> Unit) {
    SettingBlock(title, index, count) {
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            options.forEachIndexed { i, o ->
                ToggleButton(
                    checked = i == selected, onCheckedChange = { onSelect(i) }, enabled = enabled,
                    shapes = when (i) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(o, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

@Composable
internal fun ClickRow(title: String, subtitle: String?, index: Int, count: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = segmentShape(index, count), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TextRow(title: String, value: String, hint: String, index: Int, count: Int, onChange: (String) -> Unit) {
    var v by remember { mutableStateOf(value) }
    SettingBlock(title, index, count) {
        OutlinedTextField(
            v, { v = it }, placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onChange(v.trim()) }),
            trailingIcon = { if (v.trim() != value) TextButton({ onChange(v.trim()) }) { Text("Save") } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ======================================================================= History

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    val v = HistoryStore.version.intValue
    LaunchedEffect(query, v) {
        items = withContext(Dispatchers.IO) { if (query.isBlank()) HistoryStore.recent(500) else HistoryStore.search(query, 300) }
    }
    var confirm by remember { mutableStateOf(false) }
    FullScreen("History", onBack, actions = { IconButton(onClick = { confirm = true }) { MIcon(Sym.DeleteSweep, "Clear history") } }) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp), modifier = Modifier.navigationBarsPadding()) {
            item {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Search history") }, singleLine = true, shape = CircleShape,
                    leadingIcon = { MIcon(Sym.Search, null) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            // Tabs you closed, newest first: tap one and it comes back with its back/forward history.
            if (query.isBlank() && Browser.closed.isNotEmpty()) {
                val shut = Browser.closed.take(8)
                item(key = "closed") { SectionLabel("Recently closed tabs") }
                itemsIndexed(shut, key = { _, c -> "c${c.id}" }) { i, c ->
                    val host = android.net.Uri.parse(c.url).host?.removePrefix("www.") ?: ""
                    Surface(onClick = { Browser.reopen(c); onBack() }, shape = segmentShape(i, shut.size), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                        Row(Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Favicon(Net.faviconFor(host), host, 40.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.title.ifBlank { host }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(c.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MIcon(Sym.History, "Reopen", tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            val groups = items.groupBy { Instant.ofEpochMilli(it.lastVisit).atZone(ZoneId.systemDefault()).toLocalDate() }
            groups.forEach { (day, list) ->
                item(key = "d$day") {
                    SectionLabel(
                        when (day) {
                            LocalDate.now() -> "Today"; LocalDate.now().minusDays(1) -> "Yesterday"
                            else -> DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant()))
                        }
                    )
                }
                itemsIndexed(list, key = { _, h -> h.url }) { i, h ->
                    val host = android.net.Uri.parse(h.url).host?.removePrefix("www.") ?: ""
                    Surface(onClick = { Browser.newTab(h.url); onBack() }, shape = segmentShape(i, list.size), color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                        Row(Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Favicon(Net.faviconFor(host), host, 40.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.title.ifBlank { host }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(h.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { HistoryStore.delete(h.url) }) { MIcon(Sym.Delete, "Delete", tint = cs.onSurfaceVariant) }
                        }
                    }
                }
            }
            if (items.isEmpty()) item { Text("Nothing here yet.", color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp)) }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Clear all history?") },
        confirmButton = { TextButton({ HistoryStore.clear(); confirm = false }) { Text("Clear") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
}

// ======================================================================= Downloads

@Composable
fun DownloadsScreen(activity: MainActivity, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val list = Downloads.all()
    FullScreen("Downloads", onBack, actions = { IconButton(onClick = { activity.openDownloadsFolder() }) { MIcon(Sym.FolderOpen, "Open folder") } }) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp), modifier = Modifier.navigationBarsPadding()) {
            val active = Downloads.pending()
            if (active.isNotEmpty()) {
                item { SectionLabel("In progress") }
                items(active, key = { "a" + it.id }) { d ->
                    Surface(shape = RoundedCornerShape(rd(28.dp)), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val size = android.text.format.Formatter.formatShortFileSize(activity, d.written) +
                                        (if (d.total > 0) " of " + android.text.format.Formatter.formatShortFileSize(activity, d.total) else "")
                                    Text(
                                        when (d.state) { Downloads.State.Running -> size; Downloads.State.Paused -> "Paused · $size"; Downloads.State.Failed -> "Stopped · $size" },
                                        style = MaterialTheme.typography.bodySmall, color = if (d.state == Downloads.State.Failed) cs.error else cs.onSurfaceVariant,
                                    )
                                }
                                if (d.state == Downloads.State.Running) {
                                    if (d.resumable) IconButton(onClick = { Downloads.pause(d) }) { MIcon(Sym.Pause, "Pause") }
                                } else IconButton(onClick = { Downloads.resume(activity, d) }, enabled = d.resumable) { MIcon(if (d.state == Downloads.State.Failed) Sym.Refresh else Sym.PlayArrow, if (d.state == Downloads.State.Failed) "Retry" else "Resume") }
                                IconButton(onClick = { Downloads.discard(activity, d) }) { MIcon(Sym.Close, "Cancel and delete") }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (d.state == Downloads.State.Running && d.progress < 0) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(end = 12.dp))
                            else androidx.compose.material3.LinearProgressIndicator(progress = { d.progress.coerceAtLeast(0f) }, modifier = Modifier.fillMaxWidth().padding(end = 12.dp))
                        }
                    }
                }
            }
            if (list.isNotEmpty()) item { SectionLabel("Files") }
            itemsIndexed(list, key = { _, d -> d.id }) { i, d ->
                Surface(onClick = { Downloads.open(activity, d) }, shape = segmentShape(i, list.size), color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                            MIcon(Sym.Description, null, tint = cs.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${android.text.format.Formatter.formatShortFileSize(activity, d.size)} · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(d.time))}",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { Downloads.remove(activity, d, deleteFile = true) }) { MIcon(Sym.Delete, "Delete", tint = cs.onSurfaceVariant) }
                    }
                }
            }
            if (list.isEmpty() && active.isEmpty()) item {
                Text("Downloads you start in Arq show up here. Files are saved to your phone's Downloads folder.", color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

// ======================================================================= Add-ons

/** An installed add-on's own icon from its manifest, with the add-on glyph while it loads. */
@Composable
private fun ExtIcon(ext: org.mozilla.geckoview.WebExtension, size: androidx.compose.ui.unit.Dp) {
    val cs = MaterialTheme.colorScheme
    var bmp by remember(ext.id) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(ext.id) {
        val img = ext.metaData?.icon ?: return@LaunchedEffect
        img.getBitmap(128).accept({ b -> bmp = b }, {})
    }
    val shape = Modifier.size(size).clip(RoundedCornerShape(10.dp))
    val b = bmp
    if (b != null) {
        androidx.compose.foundation.Image(
            b.asImageBitmap(), null, shape,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
    } else Box(shape.background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        MIcon(Sym.Extension, null, tint = cs.primary)
    }
}

@Composable
fun ExtensionsScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var busy by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<dev.jsg.arq.browser.Addons.Found>?>(null) }
    var searchError by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<org.mozilla.geckoview.WebExtension?>(null) }
    // Long-press menu (Settings / Update / About), the popup sheet, and a tap still waiting to see
    // whether the extension has a popup. `last*` keep a sheet's header up while it slides away.
    var menuFor by remember { mutableStateOf<org.mozilla.geckoview.WebExtension?>(null) }
    var lastMenu by remember { mutableStateOf<org.mozilla.geckoview.WebExtension?>(null) }
    var tapWait by remember { mutableStateOf<org.mozilla.geckoview.WebExtension?>(null) }
    val popup = Engine.popup.value
    var lastPopup by remember { mutableStateOf<Engine.Popup?>(null) }
    if (popup != null) lastPopup = popup
    if (menuFor != null) lastMenu = menuFor

    // A tap calls action.click(): Gecko answers with the popup URI when there is one (loading it into
    // the session we hand back) and with nothing when there isn't — then it falls back to the menu.
    // If the popup turns up late instead, the menu stands down so only one sheet is ever up.
    LaunchedEffect(popup, tapWait) {
        if (popup != null) { tapWait = null; menuFor = null; return@LaunchedEffect }
        val e = tapWait ?: return@LaunchedEffect
        delay(600)
        if (tapWait === e) { tapWait = null; menuFor = e }
    }

    fun tap(e: org.mozilla.geckoview.WebExtension) {
        val action = Engine.actionFor(e)
        // No toolbar button at all: there is no popup to open, so go straight to the menu.
        if (action == null) menuFor = e else { action.click(); tapWait = e }
    }

    LaunchedEffect(Unit) { Engine.refreshExtensions() }
    LaunchedEffect(query) {
        kotlinx.coroutines.delay(if (query.isBlank()) 0 else 400)
        searchError = false
        found = runCatching { dev.jsg.arq.browser.Addons.search(query) }.onFailure { searchError = true }.getOrNull()
    }
    fun install(name: String, xpi: String) {
        busy = name
        Engine.install(xpi, name) { err ->
            busy = null
            val cancelled = (err as? org.mozilla.geckoview.WebExtension.InstallException)?.code == org.mozilla.geckoview.WebExtension.InstallException.ErrorCodes.ERROR_USER_CANCELED
            if (err == null) Browser.host?.snack("$name added") else if (!cancelled) Browser.host?.snack("Couldn't add $name: ${err.message}")
        }
    }
    FullScreen("Add-ons", onBack) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp), modifier = Modifier.navigationBarsPadding()) {
            if (Engine.extensions.isNotEmpty()) {
                item { SectionLabel("Installed") }
                itemsIndexed(Engine.extensions, key = { _, e -> e.id }) { i, e ->
                    val md = e.metaData ?: return@itemsIndexed
                    Surface(
                        shape = segmentShape(i, Engine.extensions.size), color = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp)
                            // Tap opens the extension's own popup (or its menu when it has none);
                            // a long press goes straight to Settings / Update / About.
                            .combinedClickable(onClick = { tap(e) }, onLongClick = { tapWait = null; menuFor = e }),
                    ) {
                        Row(Modifier.padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ExtIcon(e, 40.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(Engine.nameOf(e), style = MaterialTheme.typography.titleMedium)
                                Text("v${md.version}" + if (md.allowedInPrivateBrowsing) " · runs in private tabs" else "", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Switch(checked = md.enabled, onCheckedChange = { on ->
                                val ctrl = Engine.runtime.webExtensionController
                                (if (on) ctrl.enable(e, org.mozilla.geckoview.WebExtensionController.EnableSource.USER) else ctrl.disable(e, org.mozilla.geckoview.WebExtensionController.EnableSource.USER))
                                    .accept { Engine.refreshExtensions() }
                            })
                            IconButton(onClick = {
                                Engine.runtime.webExtensionController.uninstall(e).accept { Engine.refreshExtensions() }
                            }) { MIcon(Sym.Delete, "Remove ${Engine.nameOf(e)}", tint = cs.error) }
                        }
                    }
                }
            }
            item { SectionLabel("Get add-ons") }
            item {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Search addons.mozilla.org") }, singleLine = true, shape = CircleShape,
                    leadingIcon = { MIcon(Sym.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { MIcon(Sym.Close, "Clear") } },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            val list = found
            when {
                searchError -> item { Text("Couldn't reach addons.mozilla.org. Check your connection.", color = cs.onSurfaceVariant, modifier = Modifier.padding(12.dp)) }
                list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.LoadingIndicator() } }
                list.isEmpty() -> item { Text("Nothing found.", color = cs.onSurfaceVariant, modifier = Modifier.padding(12.dp)) }
                else -> itemsIndexed(list, key = { _, f -> "f" + f.guid }) { i, f ->
                    val installed = Engine.extensions.any { it.id == f.guid }
                    Surface(shape = segmentShape(i, list.size), color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (f.icon != null) NetImage(f.icon, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                            else MIcon(Sym.Extension, null, tint = cs.primary)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(f.summary, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    (if (f.rating > 0) "★ %.1f · ".format(f.rating) else "") + "%,d users".format(f.users),
                                    style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            FilledTonalButton(enabled = !installed && busy == null, onClick = { install(f.name, f.xpi) }) {
                                Text(if (installed) "Added" else if (busy == f.name) "…" else "Add")
                            }
                        }
                    }
                }
            }
            item {
                TextButton(onClick = { Browser.newTab("https://addons.mozilla.org/android/"); onBack() }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Open addons.mozilla.org")
                }
            }
        }
    }

    // ---- The extension's own popup document, rendered in a sheet instead of a new tab.
    val popupExt = Engine.extensions.firstOrNull { it.id == (popup ?: lastPopup)?.extId }
    val attached = remember { arrayOfNulls<org.mozilla.geckoview.GeckoSession>(1) }
    val popupView = remember { arrayOfNulls<org.mozilla.geckoview.GeckoView>(1) }
    ArcSheet(popup != null, onDismiss = { Engine.popup.value = null }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (popupExt != null) { ExtIcon(popupExt, 30.dp); Spacer(Modifier.width(12.dp)) }
            Text(
                popupExt?.let { Engine.nameOf(it) } ?: "Add-on",
                style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { Engine.popup.value = null }) { MIcon(Sym.Close, "Close") }
        }
        Spacer(Modifier.height(10.dp))
        AndroidView(
            factory = { ctx ->
                org.mozilla.geckoview.GeckoView(ctx).apply {
                    // A texture view sits over the browsing view behind the sheet without fighting it for the window's surface.
                    setViewBackend(org.mozilla.geckoview.GeckoView.BACKEND_TEXTURE_VIEW)
                    popupView[0] = this
                }
            },
            update = { gv ->
                val s = popup?.session
                if (s !== attached[0]) {
                    // GeckoView only takes a non-null session: release the old one first (that's the
                    // detach), then hand over the new popup — or nothing, once it has been dismissed.
                    val old = gv.releaseSession()
                    attached[0] = s
                    if (s != null) gv.setSession(s)
                    if (old != null && old !== s) runCatching { old.close() }
                }
            },
            modifier = Modifier.fillMaxWidth().height((LocalConfiguration.current.screenHeightDp * 0.6f).coerceAtMost(560f).dp),
        )
    }

    // ---- Long press on an installed add-on: its real controls.
    val menuExt = menuFor ?: lastMenu
    ArcSheet(menuFor != null, onDismiss = { menuFor = null }) {
        val e = menuExt ?: return@ArcSheet
        val md = e.metaData
        val name = Engine.nameOf(e)
        Text(name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(18.dp))
        val options = md?.optionsPageUrl?.takeIf { it.isNotBlank() }
        val openSettings: (() -> Unit)? = if (options == null) null else fun() { menuFor = null; Browser.newTab(options); onBack() }
        MenuRow(Sym.Settings, "Settings", if (options == null) "This add-on has none" else null, onClick = openSettings)
        MenuRow(Sym.Refresh, "Update", null, onClick = {
            menuFor = null
            Engine.runtime.webExtensionController.update(e).accept({ u ->
                Engine.refreshExtensions()
                Browser.host?.snack(if (u == null) "$name is up to date" else "$name updated")
            }, { err -> Browser.host?.snack("Couldn't update $name" + (err?.message?.let { ": $it" } ?: "")) })
        })
        MenuRow(Sym.Description, "About", md?.version?.let { "Version $it" }, onClick = {
            if (md != null) { details = e; menuFor = null }
        })
    }

    // The popup's session outlives the sheet's slide-away; drop it when this screen goes away.
    DisposableEffect(Unit) {
        onDispose {
            val released = popupView[0]?.releaseSession()
            val live = Engine.popup.value
            val s = attached[0]
            attached[0] = null
            Engine.popup.value = null
            listOfNotNull(released, s, live?.session).distinct().forEach { runCatching { it.close() } }
        }
    }

    details?.let { e ->
        val md = e.metaData ?: return@let
        val ctrl = Engine.runtime.webExtensionController
        AlertDialog(
            onDismissRequest = { details = null },
            icon = { ExtIcon(e, 40.dp) },
            title = { Text(Engine.nameOf(e)) },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    // An unresolved "__MSG_…__" placeholder from the manifest is not a description.
                    md.description?.takeIf { it.isNotBlank() && !it.contains("__MSG_") }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    Text("Version ${md.version}" + (md.creatorName?.let { " · by $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    // The homepage from the manifest, when it declares one.
                    md.homepageUrl?.takeIf { it.isNotBlank() }?.let { hp ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(CircleShape)
                                .clickable { Browser.newTab(hp); details = null; onBack() }
                                .heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MIcon(Sym.Public, null, Modifier.size(20.dp), tint = cs.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                hp.removePrefix("https://").removePrefix("http://"),
                                style = MaterialTheme.typography.bodyMedium, color = cs.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val plain = dev.jsg.arq.browser.Addons.plain(md.requiredPermissions.toList(), md.requiredOrigins.toList())
                    if (plain.isNotEmpty()) {
                        Text("It can:", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
                        plain.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp).clip(CircleShape).toggleable(md.allowedInPrivateBrowsing, role = androidx.compose.ui.semantics.Role.Switch) { on ->
                            ctrl.setAllowedInPrivateBrowsing(e, on).accept { Engine.refreshExtensions(); details = null }
                        }.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { Text("Run in private tabs", Modifier.weight(1f)); Switch(md.allowedInPrivateBrowsing, null) }
                }
            },
            confirmButton = { TextButton({ details = null }) { Text("Done") } },
            dismissButton = {
                TextButton({ ctrl.uninstall(e).accept { Engine.refreshExtensions() }; details = null }) { Text("Remove", color = cs.error) }
            },
        )
    }
}
