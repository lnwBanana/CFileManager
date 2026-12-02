@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.example.simplefiles

import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

private fun fmtDate(f: File): String =
    DateFormat.format("d MMM yyyy HH:mm", Date(f.lastModified())).toString()

// ───────────────────────── Home ─────────────────────────

@Composable
fun HomeScreen(onBrowse: (String) -> Unit, onCategory: (Category) -> Unit) {
    val (total, free) = remember { FileOps.storage() }
    val used = total - free
    val progress = if (total > 0) used.toFloat() / total else 0f

    Scaffold(topBar = { TopAppBar(title = { Text("Simple Files") }) }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(onClick = { onBrowse(FileOps.root.path) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(64.dp), strokeWidth = 6.dp)
                        Text("${(progress * 100).toInt()}%", fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("ที่เก็บข้อมูลภายใน", style = MaterialTheme.typography.titleMedium)
                        Text("${formatSize(used)} / ${formatSize(total)}")
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    Category.entries.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { c ->
                                CategoryTile(c, Modifier.weight(1f)) { onCategory(c) }
                            }
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column {
                    listOf(
                        "Download" to "Download",
                        "กล้อง (DCIM)" to "DCIM",
                        "เอกสาร (Documents)" to "Documents",
                        "Pictures" to "Pictures"
                    ).forEach { (label, folder) ->
                        val f = File(FileOps.root, folder)
                        if (f.exists()) {
                            ListItem(
                                headlineContent = { Text(label) },
                                leadingContent = { Icon(Icons.Filled.Folder, null, tint = AppBlue) },
                                modifier = Modifier.clickable { onBrowse(f.path) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Rows / Cells ─────────────────────────

@Composable
fun GridCell(f: File, selected: Boolean, loader: ImageLoader, onClick: () -> Unit, onLong: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            FileIcon(f, Modifier.size(56.dp), loader)
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(f.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun ListRow(f: File, selected: Boolean, loader: ImageLoader, onClick: () -> Unit, onLong: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileIcon(f, Modifier.size(40.dp), loader)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = if (f.isDirectory) fmtDate(f) else "${fmtDate(f)}  •  ${formatSize(f.length())}"
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
    }
}

// ───────────────────────── Category ─────────────────────────

@Composable
fun CategoryScreen(cat: Category, onBack: () -> Unit, onShowFolder: (File) -> Unit) {
    val ctx = LocalContext.current
    val loader = rememberLoader()
    var data by remember { mutableStateOf<List<File>?>(null) }

    LaunchedEffect(cat) {
        data = null
        data = withContext(Dispatchers.IO) { FileOps.byCategory(cat) }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(cat.label + (data?.let { " (${it.size})" } ?: "")) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            }
        )
    }) { pad ->
        val list = data
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("ไม่พบไฟล์")
            }
            cat == Category.IMAGES || cat == Category.VIDEOS -> LazyVerticalGrid(
                columns = GridCells.Adaptive(100.dp),
                modifier = Modifier.padding(pad),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(list, key = { it.path }) { f ->
                    Box(
                        Modifier.aspectRatio(1f).combinedClickable(
                            onClick = { FileOps.openFile(ctx, f) },
                            onLongClick = { f.parentFile?.let(onShowFolder) }
                        )
                    ) { FileIcon(f, Modifier.fillMaxSize(), loader) }
                }
            }
            else -> LazyColumn(Modifier.padding(pad)) {
                items(list, key = { it.path }) { f ->
                    ListRow(
                        f, false, loader,
                        onClick = { FileOps.openFile(ctx, f) },
                        onLong = { f.parentFile?.let(onShowFolder) }
                    )
                }
            }
        }
    }
}

// ───────────────────────── Browser ─────────────────────────

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { fr.requestFocus() }
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text("ค้นหาในโฟลเดอร์นี้") },
        singleLine = true,
        modifier = Modifier.focusRequester(fr),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun Breadcrumb(dir: File, onPath: (String) -> Unit) {
    val rootPath = FileOps.root.path
    val parts = remember(dir.path) {
        val l = mutableListOf<File>()
        var c: File? = dir
        while (c != null) {
            l.add(0, c)
            if (c.path == rootPath) break
            c = c.parentFile
        }
        l.toList()
    }
    val state = rememberLazyListState()
    LaunchedEffect(dir.path) { state.scrollToItem(parts.lastIndex.coerceAtLeast(0)) }
    LazyRow(state = state, verticalAlignment = Alignment.CenterVertically) {
        itemsIndexed(parts) { i, f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (i > 0) Icon(Icons.Filled.ChevronRight, null, modifier = Modifier.size(16.dp))
                Text(
                    if (f.path == rootPath) "ที่เก็บข้อมูล" else f.name,
                    color = if (i == parts.lastIndex) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.clickable { onPath(f.path) }.padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun BrowserScreen(
    path: String,
    clip: MutableState<Clip?>,
    onPath: (String) -> Unit,
    onHome: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = rememberLoader()
    val dir = File(path)

    var refresh by remember { mutableIntStateOf(0) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(SortMode.NAME) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }

    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var selected by remember(path) { mutableStateOf(emptySet<String>()) }

    var confirmDelete by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var newFolderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(path, refresh, showHidden, sort, query) {
        loading = true
        val q = query
        if (!q.isNullOrBlank()) delay(300)
        files = withContext(Dispatchers.IO) {
            if (q.isNullOrBlank()) FileOps.list(dir, showHidden, sort) else FileOps.search(dir, q)
        }
        loading = false
    }

    BackHandler(enabled = query != null) { query = null }
    BackHandler(enabled = selected.isNotEmpty()) { selected = emptySet() }

    val selFiles = files.filter { it.path in selected }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    fun goUp() {
        val p = dir.parentFile
        if (dir.path == FileOps.root.path || p == null) onHome() else onPath(p.path)
    }

    fun click(f: File) {
        when {
            selected.isNotEmpty() ->
                selected = if (f.path in selected) selected - f.path else selected + f.path
            f.isDirectory -> { query = null; onPath(f.path) }
            else -> FileOps.openFile(ctx, f)
        }
    }

    fun longClick(f: File) {
        selected = selected + f.path
    }

    Scaffold(
        topBar = {
            val q = query
            when {
                selected.isNotEmpty() -> TopAppBar(
                    title = { Text("เลือก ${selected.size}") },
                    navigationIcon = {
                        IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Filled.Close, null) }
                    },
                    actions = {
                        IconButton(onClick = { selected = files.map { it.path }.toSet() }) {
                            Icon(Icons.Filled.SelectAll, null)
                        }
                    }
                )
                q != null -> TopAppBar(
                    title = { SearchField(q) { query = it } },
                    navigationIcon = {
                        IconButton(onClick = { query = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    }
                )
                else -> TopAppBar(
                    title = {
                        Text(
                            if (dir.path == FileOps.root.path) "ที่เก็บข้อมูลภายใน" else dir.name,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { goUp() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    },
                    actions = {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Search, null) }
                        IconButton(onClick = { grid = !grid }) {
                            Icon(if (grid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView, null)
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, null) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text("โฟลเดอร์ใหม่") },
                                    onClick = { menu = false; newFolderDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showHidden) "ซ่อนไฟล์ที่ซ่อน" else "แสดงไฟล์ที่ซ่อน") },
                                    onClick = { menu = false; showHidden = !showHidden }
                                )
                                HorizontalDivider()
                                SortMode.entries.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("เรียงตาม${m.label}" + if (sort == m) "  ✓" else "") },
                                        onClick = { menu = false; sort = m }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            val c = clip.value
            if (selected.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        BarAction(Icons.Filled.ContentCopy, "คัดลอก") {
                            clip.value = Clip(selFiles, false); selected = emptySet()
                        }
                        BarAction(Icons.Filled.ContentCut, "ตัด") {
                            clip.value = Clip(selFiles, true); selected = emptySet()
                        }
                        BarAction(Icons.Filled.Delete, "ลบ") { confirmDelete = true }
                        if (selFiles.size == 1) {
                            BarAction(Icons.Filled.DriveFileRenameOutline, "เปลี่ยนชื่อ") {
                                renameTarget = selFiles.first()
                            }
                        }
                    }
                }
            } else if (c != null) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            (if (c.cut) "ย้าย " else "คัดลอก ") + "${c.files.size} รายการ",
                            Modifier.weight(1f)
                        )
                        TextButton(onClick = { clip.value = null }) { Text("ยกเลิก") }
                        Button(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    c.files.count { if (c.cut) FileOps.move(it, dir) else FileOps.copy(it, dir) }
                                }
                                clip.value = null
                                refresh++
                                toast("สำเร็จ $ok/${c.files.size} รายการ")
                            }
                        }) { Text("วางที่นี่") }
                    }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (query == null) Breadcrumb(dir) { onPath(it) }
            if (files.isEmpty() && !loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (query.isNullOrBlank()) "โฟลเดอร์ว่าง" else "ไม่พบไฟล์")
                }
            } else if (grid) {
                LazyVerticalGrid(columns = GridCells.Adaptive(88.dp), contentPadding = PaddingValues(8.dp)) {
                    items(files, key = { it.path }) { f ->
                        GridCell(f, f.path in selected, loader, { click(f) }, { longClick(f) })
                    }
                }
            } else {
                LazyColumn {
                    items(files, key = { it.path }) { f ->
                        ListRow(f, f.path in selected, loader, { click(f) }, { longClick(f) })
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("ลบ ${selFiles.size} รายการ?") },
            text = { Text("ลบแล้วกู้คืนไม่ได้") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val targets = selFiles
                    scope.launch {
                        withContext(Dispatchers.IO) { targets.forEach { FileOps.delete(it) } }
                        selected = emptySet()
                        refresh++
                    }
                }) { Text("ลบ") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("ยกเลิก") } }
        )
    }

    renameTarget?.let { t ->
        TextInputDialog("เปลี่ยนชื่อ", t.name, { renameTarget = null }) { name ->
            renameTarget = null
            if (FileOps.rename(t, name)) { selected = emptySet(); refresh++ } else toast("เปลี่ยนชื่อไม่ได้ (ชื่อซ้ำ?)")
        }
    }

    if (newFolderDialog) {
        TextInputDialog("โฟลเดอร์ใหม่", "", { newFolderDialog = false }) { name ->
            newFolderDialog = false
            if (FileOps.newFolder(dir, name)) refresh++ else toast("สร้างโฟลเดอร์ไม่ได้ (ชื่อซ้ำ?)")
        }
    }
}
