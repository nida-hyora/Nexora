package com.nida.nexora.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nida.nexora.data.*

// drawn cover art: sky, sun and two mountains, coloured by note
@Composable
fun Cover(seed: Int, modifier: Modifier) {
    val c = listOf(Color(0xFF7C6BC4), Color(0xFFD4749A), Color(0xFF5B9A8B), Color(0xFFD89A5B))[seed.mod(4)]
    Canvas(modifier) {
        drawRect(c.copy(alpha = 0.25f))
        drawCircle(c.copy(alpha = 0.6f), size.height * 0.18f, Offset(size.width * 0.78f, size.height * 0.3f))
        fun hill(start: Float, peak: Float, end: Float, top: Float, a: Float) = drawPath(Path().apply {
            moveTo(size.width * start, size.height); lineTo(size.width * peak, size.height * top)
            lineTo(size.width * end, size.height); close()
        }, c.copy(alpha = a))
        hill(0f, 0.3f, 0.7f, 0.25f, 0.55f)
        hill(0.3f, 0.65f, 1f, 0.45f, 0.85f)
    }
}

@Composable
fun TaskStats(tasks: List<Task>) {
    val done = tasks.count { it.done }
    val part = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
    val main = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.secondaryContainer
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(160.dp)) {
            drawArc(track, 0f, 360f, false, style = Stroke(36f))
            drawArc(main, -90f, 360f * part, false, style = Stroke(36f))
        }
        Title("${(part * 100).toInt()}%")
    }
    Text("$done done, ${tasks.size - done} to do")
}

@Composable
fun Panel(title: String, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(back) { Text("← Back") }
        Title(title)
        content()
    }
}

@Composable
fun Templates(use: (String) -> Unit, back: () -> Unit) = Panel("Templates", back) {
    val all = templates + listOf(
        "Project" to "# Goal\\n\\n• Scope\\n\\n☐ First milestone",
        "Reading" to "# Book\\n\\n• Takeaways\\n\\n☐ Next chapter")
    all.chunked(2).forEachIndexed { r, row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEachIndexed { i, (name, body) ->
                Card({ use(body) }, Modifier.weight(1f), shape = round) {
                    Cover(r * 2 + i, Modifier.fillMaxWidth().height(70.dp))
                    Text(name, Modifier.padding(14.dp))
                }
            }
        }
    }
}

@Composable
fun Search(notes: List<Note>, tasks: List<Task>, open: (Int) -> Unit, openTasks: () -> Unit, back: () -> Unit) = Panel("Search", back) {
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var filter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("All") }
    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), shape = round, singleLine = true, placeholder = { Text("Search notes and tasks") })
    Chips(listOf("All", "Notes", "Tasks"), filter) { filter = it }
    if (query.isNotBlank()) {
        val n = if (filter == "Tasks") emptyList() else notes.filter { it.title.contains(query, true) || plain(it.body).contains(query, true) || it.tags.contains(query, true) }
        val t = if (filter == "Notes") emptyList() else tasks.filter { it.title.contains(query, true) }
        n.forEach { NoteCard(it, Modifier.fillMaxWidth(), open) }
        t.forEach { Card(openTasks, Modifier.fillMaxWidth(), shape = round) { Text((if (it.done) "☑ " else "☐ ") + it.title, Modifier.padding(14.dp)) } }
        if (n.isEmpty() && t.isEmpty()) Text("No results")
    }
}

// table text: one row per line, cells separated by |
@Composable
fun TableBlock(text: String, change: (String) -> Unit, focused: () -> Unit) {
    val rows = text.split("\n").map { it.split("|") }
    fun join(r: List<List<String>>) = change(r.joinToString("\n") { it.joinToString("|") })
    Column {
        rows.forEachIndexed { y, row ->
            Row {
                row.forEachIndexed { x, cell ->
                    OutlinedTextField(cell, { value ->
                        join(rows.mapIndexed { j, line -> line.mapIndexed { i, old -> if (i == x && j == y) value.replace("|", "").replace("\n", "") else old } })
                    }, Modifier.weight(1f).onFocusChanged { if (it.isFocused) focused() })
                }
            }
        }
        Row {
            TextButton({ join(rows + listOf(List(rows[0].size) { "" })) }) { Text("+ Row") }
            TextButton({ join(rows.map { it + "" }) }, enabled = rows[0].size < 4) { Text("+ Column") }
        }
    }
}
