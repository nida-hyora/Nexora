package com.nida.nexora.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nida.nexora.data.*
import java.io.File
import java.util.Calendar

@Composable
fun Editor(note: Note, onSave: (Note) -> Unit, onCopy: (Note) -> Unit, onDelete: () -> Unit, onBack: () -> Unit) {
    var title by rememberSaveable(note.id) { mutableStateOf(note.title) }
    var json by rememberSaveable(note.id) { mutableStateOf(encode(decode(note.body))) }
    var category by rememberSaveable(note.id) { mutableStateOf(note.category) }
    var tags by rememberSaveable(note.id) { mutableStateOf(note.tags) }
    var folder by rememberSaveable(note.id) { mutableStateOf(note.folder) }
    var reminder by rememberSaveable(note.id) { mutableLongStateOf(note.reminder) }
    var pinned by rememberSaveable(note.id) { mutableStateOf(note.pinned) }
    var at by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val blocks = decode(json)

    var undo by remember { mutableStateOf(listOf<String>()) }
    var redo by remember { mutableStateOf(listOf<String>()) }
    fun put(list: List<Block>) {
        undo = (undo + json).takeLast(50); redo = emptyList()
        json = encode(list.ifEmpty { listOf(Block()) })
    }
    fun edit(i: Int, b: Block) = put(blocks.toMutableList().also { it[i] = b })
    fun add(b: Block) { val i = (at + 1).coerceAtMost(blocks.size); put(blocks.toMutableList().also { it.add(i, b) }); at = i }
    fun current(change: (Block) -> Block) { blocks.getOrNull(at)?.let { edit(at, change(it)) } }
    fun move(by: Int) {
        val to = at + by
        if (at in blocks.indices && to in blocks.indices) {
            put(blocks.toMutableList().also { it.add(to, it.removeAt(at)) }); at = to
        }
    }
    fun result() = note.copy(title = title, body = json, category = category, pinned = pinned, tags = tags.trim(),
        folder = folder.trim().trim('/'), reminder = reminder, updatedAt = System.currentTimeMillis())
    fun done() {
        val old = note.copy(body = encode(decode(note.body)), updatedAt = 0)
        val empty = note.id == 0 && title.isBlank() && plain(json).isBlank() && blocks.none { it.type == "image" }
        if (!empty && result().copy(updatedAt = 0) != old) onSave(result()) else onBack()
    }
    BackHandler { done() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val file = File(context.filesDir, "img_${System.currentTimeMillis()}")
            context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            add(Block("image", file.path))
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun remind() {
        if (Build.VERSION.SDK_INT >= 33) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        val c = Calendar.getInstance()
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min -> c.set(y, m, d, h, min, 0)
                if (c.timeInMillis > System.currentTimeMillis()) reminder = c.timeInMillis
                else android.widget.Toast.makeText(context, "Pick a time in the future", android.widget.Toast.LENGTH_SHORT).show()
            },
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
    }

    var menu by remember { mutableStateOf(false) }
    var focus by remember { mutableIntStateOf(-1) }
    val active = blocks.getOrNull(at)
    fun toggleType(type: String) {
        if (active == null || active.type == "image") { add(Block(type)); focus = at }
        else edit(at, active.copy(type = if (active.type == type) "text" else type))
    }
    // Enter starts a new line; Enter on an empty list item ends the list
    fun type(i: Int, b: Block, text: String) {
        if (b.type == "code" || '\n' !in text) return edit(i, b.copy(text = text))
        val list = b.type == "bullet" || b.type == "todo"
        if (list && b.text.isEmpty() && text == "\n") return edit(i, b.copy(type = "text"))
        val parts = text.split("\n")
        val next = if (b.type == "heading") "text" else b.type
        val added = parts.drop(1).map { b.copy(type = next, text = it, checked = false) }
        put(blocks.toMutableList().also { it[i] = b.copy(text = parts[0]); it.addAll(i + 1, added) })
        at = i + added.size; focus = at
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ done() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Save and go back") }
            Spacer(Modifier.weight(1f))
            IconButton({ redo = redo + json; json = undo.last(); undo = undo.dropLast(1) }, enabled = undo.isNotEmpty()) { Text("↶", fontSize = 22.sp) }
            IconButton({ undo = undo + json; json = redo.last(); redo = redo.dropLast(1) }, enabled = redo.isNotEmpty()) { Text("↷", fontSize = 22.sp) }
            IconButton({ pinned = !pinned }) {
                Icon(Icons.Default.Star, if (pinned) "Unpin" else "Pin",
                    tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            }
            IconButton({ remind() }) { Icon(Icons.Default.Notifications, "Set reminder") }
            IconButton({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$title\n\n${shareText(json)}")
                context.startActivity(Intent.createChooser(send, "Share note"))
            }) { Icon(Icons.Default.Share, "Share") }
            if (note.id != 0) Box {
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Duplicate") }, { menu = false; onCopy(result().copy(id = 0, title = "$title (copy)", reminder = 0, remoteId = "")) })
                    DropdownMenuItem({ Text("Archive") }, { menu = false; onSave(result().copy(archived = true, pinned = false)) })
                    DropdownMenuItem({ Text("Delete") }, { menu = false; confirm = true })
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = { Text("Title") }, shape = round)
            Chips(categories, category) { category = it }
            OutlinedTextField(tags, { tags = it }, Modifier.fillMaxWidth(), label = { Text("Tags (comma separated)") }, singleLine = true, shape = round)
            OutlinedTextField(folder, { folder = it }, Modifier.fillMaxWidth(), label = { Text("Folder, e.g. University/MAD") }, singleLine = true, shape = round)
            if (reminder > 0) AssistChip({ reminder = 0 }, { Text("Reminder ${java.text.DateFormat.getDateTimeInstance(3, 3).format(reminder)} (tap to remove)") })
            blocks.forEachIndexed { i, b ->
                if (b.type == "image") {
                    val bitmap = remember(b.text) { BitmapFactory.decodeFile(b.text, BitmapFactory.Options().apply { inSampleSize = 4 }) }
                    bitmap?.let { Image(it.asImageBitmap(), "Note image", Modifier.fillMaxWidth().heightIn(max = 240.dp)) }
                    TextButton({ put(blocks.filterIndexed { n, _ -> n != i }) }) { Text("Remove image") }
                } else if (b.type == "table") {
                    TableBlock(b.text, { edit(i, b.copy(text = it)) }) { at = i }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    if (b.type == "todo") Checkbox(b.checked, { edit(i, b.copy(checked = it)) })
                    if (b.type == "bullet") Text("•  ")
                    val style = TextStyle(
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = if (b.type == "heading") 22.sp else 16.sp,
                        fontWeight = if (b.bold || b.type == "heading") FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (b.italic) FontStyle.Italic else FontStyle.Normal,
                        fontFamily = if (b.type == "code") FontFamily.Monospace else FontFamily.Default,
                        textDecoration = if (b.under) TextDecoration.Underline else TextDecoration.None
                    )
                    Surface(Modifier.weight(1f), shape = round,
                        color = if (b.type == "code") MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent) {
                        val requester = remember { FocusRequester() }
                        LaunchedEffect(focus) { if (focus == i) { requester.requestFocus(); focus = -1 } }
                        BasicTextField(b.text, { type(i, b, it) },
                            Modifier.fillMaxWidth().padding(8.dp).focusRequester(requester).onFocusChanged { if (it.isFocused) at = i },
                            textStyle = style, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { field -> if (b.text.isEmpty()) Text("Write here", color = MaterialTheme.colorScheme.outline); field() })
                    }
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable fun tool(label: String, on: Boolean, click: () -> Unit) = FilterChip(on, click, { Text(label) }, shape = round)
            tool("B", active?.bold == true) { current { it.copy(bold = !it.bold) } }
            tool("I", active?.italic == true) { current { it.copy(italic = !it.italic) } }
            tool("U", active?.under == true) { current { it.copy(under = !it.under) } }
            tool("Heading", active?.type == "heading") { toggleType("heading") }
            tool("• List", active?.type == "bullet") { toggleType("bullet") }
            tool("☐ To-do", active?.type == "todo") { toggleType("todo") }
            tool("Code", active?.type == "code") { toggleType("code") }
            tool("Table", false) { add(Block("table", "|\n|")) }
            tool("Image", false) { picker.launch("image/*") }
            tool("+ Line", false) { add(Block()); focus = at }
            tool("↑", false) { move(-1) }
            tool("↓", false) { move(1) }
            tool("Delete line", false) { put(blocks.filterIndexed { n, _ -> n != at }); at = (at - 1).coerceAtLeast(0) }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete this note?") },
        confirmButton = { TextButton(onDelete) { Text("Delete") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } }
    )
}
