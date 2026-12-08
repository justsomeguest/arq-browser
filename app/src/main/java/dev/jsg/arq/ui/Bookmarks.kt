@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.jsg.arq.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.jsg.arq.browser.Browser
import dev.jsg.arq.data.Prefs
import dev.jsg.arq.net.Net

/** Local bookmarks list. */
@Composable
fun BookmarksContent(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bookmarks = Prefs.bookmarks
    // The sheet gives its content an unbounded height, so cap the list the way the other sheets do.
    Column(Modifier.fillMaxSize().heightIn(max = 640.dp)) {
        Text("Bookmarks", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 16.dp))
        if (bookmarks.isEmpty()) {
            Text("No bookmarks yet. Tap Bookmark in the menu to save a page.", color = cs.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(bookmarks, key = { it.url }) { bm ->
                    val host = android.net.Uri.parse(bm.url).host?.removePrefix("www.") ?: bm.url
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().clickable {
                            Browser.newTab(bm.url)
                            onDone()
                        },
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Favicon(Net.faviconFor(host), host, 36.dp, container = cs.surfaceContainerLow)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(bm.title.ifBlank { host }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(host, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            androidx.compose.material3.IconButton(onClick = { Prefs.removeBookmark(bm.url) }) {
                                MIcon(Sym.Delete, "Remove ${bm.title}", tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
