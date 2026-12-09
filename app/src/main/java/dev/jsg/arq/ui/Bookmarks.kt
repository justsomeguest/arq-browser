@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.jsg.arq.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.jsg.arq.browser.Browser
import dev.jsg.arq.data.Bookmark
import dev.jsg.arq.data.Prefs
import dev.jsg.arq.net.Net

/**
 * Local bookmarks: folders at the root, a flat list of names you can rename or delete, and per-bookmark
 * editing of name, url and folder.
 */
@Composable
fun BookmarksContent(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bookmarks = Prefs.bookmarks
    val folders = Prefs.folders
    var folder by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Bookmark?>(null) }
    var creating by remember { mutableStateOf(false) }
    // null = closed, "" = new folder, otherwise the folder being renamed.
    var folderDialog by remember { mutableStateOf<String?>(null) }

    // The sheet gives its content an unbounded height, so cap the list the way the other sheets do.
    Column(Modifier.fillMaxSize().heightIn(max = 640.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (folder.isNotEmpty()) {
                IconButton(onClick = { folder = "" }) { MIcon(Sym.ArrowBack, "Back to all bookmarks") }
            }
            Text(
                folder.ifEmpty { "Bookmarks" },
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { creating = true }) { MIcon(Sym.Add, "New bookmark") }
            IconButton(onClick = { folderDialog = "" }) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                    MIcon(Sym.Folder, null, Modifier.size(26.dp))
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.size(16.dp).align(Alignment.TopEnd),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            MIcon(Sym.Add, null, Modifier.size(12.dp), tint = cs.onPrimary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        val shown = bookmarks.filter { it.folder == folder }
        val shownFolders = if (folder.isEmpty()) folders else emptyList()
        if (shown.isEmpty() && shownFolders.isEmpty()) {
            Text(
                if (folder.isEmpty()) "No bookmarks yet. Tap Bookmark in the menu to save a page."
                else "Nothing saved in this folder yet.",
                color = cs.onSurfaceVariant,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(shownFolders, key = { "f:$it" }) { f ->
                    val count = bookmarks.count { it.folder == f }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().clickable { folder = f },
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            MIcon(Sym.Folder, null, Modifier.size(30.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (count == 1) "1 bookmark" else "$count bookmarks", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            IconButton(onClick = { folderDialog = f }) { MIcon(Sym.Edit, "Rename $f", tint = cs.onSurfaceVariant) }
                            IconButton(onClick = { Prefs.deleteFolder(f) }) { MIcon(Sym.Delete, "Delete $f", tint = cs.onSurfaceVariant) }
                        }
                    }
                }
                items(shown, key = { "b:" + it.url }) { bm ->
                    val host = android.net.Uri.parse(bm.url).host?.removePrefix("www.") ?: bm.url
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().clickable {
                            Browser.newTab(bm.url)
                            onDone()
                        },
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Favicon(Net.faviconFor(host), host, 36.dp, container = cs.surfaceContainerLow)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(bm.title.ifBlank { host }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(host, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { editing = bm }) { MIcon(Sym.Edit, "Edit ${bm.title.ifBlank { host }}", tint = cs.onSurfaceVariant) }
                            IconButton(onClick = { Prefs.removeBookmark(bm.url) }) { MIcon(Sym.Delete, "Remove ${bm.title.ifBlank { host }}", tint = cs.onSurfaceVariant) }
                        }
                    }
                }
            }
        }
    }

    editing?.let { bm ->
        var name by remember(bm) { mutableStateOf(bm.title) }
        var url by remember(bm) { mutableStateOf(bm.url) }
        var sel by remember(bm) { mutableStateOf(bm.folder) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit bookmark") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        url, { url = it }, label = { Text("URL") }, singleLine = true,
                        placeholder = { Text("example.com — https:// is added for you") }, modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Folder", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(sel.isEmpty(), { sel = "" }, label = { Text("None") })
                        folders.forEach { f -> FilterChip(sel == f, { sel = f }, label = { Text(f) }) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { Prefs.updateBookmark(bm.url, name, url, sel); editing = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }

    if (creating) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("New bookmark") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        url, { url = it }, label = { Text("URL") }, singleLine = true,
                        placeholder = { Text("example.com") }, modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val u = Prefs.fixUrlInput(url)
                    if (u.isNotBlank()) Prefs.addBookmark(u, name.ifBlank { u }, folder)
                    creating = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancel") } },
        )
    }

    folderDialog?.let { target ->
        var input by remember(target) { mutableStateOf(target) }
        AlertDialog(
            onDismissRequest = { folderDialog = null },
            title = { Text(if (target.isEmpty()) "New folder" else "Rename folder") },
            text = {
                OutlinedTextField(input, { input = it }, label = { Text("Folder name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    if (target.isEmpty()) Prefs.addFolder(input) else Prefs.renameFolder(target, input)
                    folderDialog = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { folderDialog = null }) { Text("Cancel") } },
        )
    }
}
