@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.jsg.arq.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.jsg.arq.R
import dev.jsg.arq.browser.Browser
import dev.jsg.arq.browser.Engine
import dev.jsg.arq.data.Prefs
import org.mozilla.geckoview.WebExtension

/** A password manager offered on first run. [xpi] installs it from addons.mozilla.org; null is Android autofill. */
private data class PmOption(val name: String, val note: String, val xpi: String? = null, val id: String? = null)

private val AMO = "https://addons.mozilla.org/firefox/downloads/latest/"

private val passwordManagers = listOf(
    // Bitwarden also ships inside Arq (see Engine.DEFAULT_ADDONS), so [id] lets the install skip it
    // when the bundled copy has already landed.
    PmOption("Bitwarden", "Free and open source. Holds your vault itself, in the browser.", AMO + "bitwarden-password-manager/latest.xpi", dev.jsg.arq.browser.Engine.BW_ID),
    PmOption("Proton Pass", "End-to-end encrypted, free tier, from Proton.", AMO + "proton-pass/latest.xpi"),
    PmOption("1Password", "Paid. Family and team vaults, travel and identity features.", AMO + "1password-x-password-manager/latest.xpi"),
    PmOption("KeePassXC-Browser", "Fills from the KeePassXC database on your computer.", AMO + "keepassxc-browser/latest.xpi"),
)

/**
 * First run: welcome, then who keeps the passwords. Arq stores none of its own — picking anything
 * here turns Arq's password manager off, so sign-ins live in the chosen manager's encrypted vault
 * instead of a list on this phone.
 */
@Composable
fun Onboarding(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var step by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }

    fun finish(xpi: String? = null, name: String? = null, id: String? = null) {
        Prefs.arkPasswords = false
        Prefs.onboarded = true
        if (xpi != null && name != null) {
            Engine.install(xpi, name, skipIf = id) { err ->
                val cancelled = (err as? WebExtension.InstallException)?.code == WebExtension.InstallException.ErrorCodes.ERROR_USER_CANCELED
                if (err == null) Browser.host?.snack("$name added")
                else if (!cancelled) Browser.host?.snack("Couldn't add $name: ${err.message}")
            }
        }
        onDone()
    }

    Surface(color = cs.surface, contentColor = cs.onSurface, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Image(painterResource(R.drawable.ic_launcher_fg), "Arq", Modifier.size(96.dp))
            Spacer(Modifier.height(24.dp))

            if (step == 0) {
                Text("Arq", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(12.dp))
                Text(
                    "A fast, private browser. No account, no sync, no AI — everything stays on this phone.",
                    style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(40.dp))
                Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Get started")
                }
                TextButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Skip for now", color = cs.onSurfaceVariant)
                }
            } else {
                Text("Who keeps your passwords?", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Arq won't save your passwords. A plain list on your phone is the first thing malware goes " +
                        "looking for — a password manager keeps them encrypted in its own vault and only opens it for you.",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))

                passwordManagers.forEach { pm ->
                    val installing = busy == pm.name
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(enabled = busy == null) {
                            busy = pm.name
                            finish(pm.xpi, pm.name, pm.id)
                        },
                    ) {
                        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                                MIcon(Sym.Extension, null, tint = cs.onPrimaryContainer)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pm.name, style = MaterialTheme.typography.titleMedium)
                                Text(pm.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            if (installing) LoadingIndicator(Modifier.size(24.dp))
                            else MIcon(Sym.ArrowForward, null, tint = cs.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).clickable(enabled = busy == null) { finish() },
                ) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                            MIcon(Sym.Lock, null, tint = cs.onSecondaryContainer)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("My phone's autofill app", style = MaterialTheme.typography.titleMedium)
                            Text("Bitwarden, Google, 1Password or any app already set as Android's autofill service", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        MIcon(Sym.ArrowForward, null, tint = cs.onSurfaceVariant)
                    }
                }

                Text(
                    "You can change this any time in Settings › Passwords, and install any add-on from Add-ons.",
                    style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                )
                FilledTonalButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = busy == null) {
                    Text("Decide later")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
