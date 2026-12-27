package com.nida.nexora.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nida.nexora.data.*
import com.nida.nexora.R
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import java.util.Calendar

fun catIcon(c: String) = when (c) {
    "Study" -> Icons.Default.Create; "Work" -> Icons.Default.Build; "Personal" -> Icons.Default.Favorite
    "Projects" -> Icons.Default.Settings; else -> Icons.Default.Info
}

val round = RoundedCornerShape(18.dp)

@Composable
fun Heading(text: String) = Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp)

@Composable
fun Title(text: String) = Text(text, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.headlineMedium)

@Composable
fun Chips(items: List<String>, selected: String, onPick: (String) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { FilterChip(it == selected, { onPick(it) }, { Text(it) }, shape = round) }
    }

@Composable
fun NoteCard(n: Note, modifier: Modifier, open: (Int) -> Unit) =
    Card({ open(n.id) }, modifier, shape = round) {
        val path = decode(n.body).firstOrNull { it.type == "image" }?.text
        val picture = remember(path) { path?.let { android.graphics.BitmapFactory.decodeFile(it, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }) } }
        if (picture != null) Image(picture.asImageBitmap(), null, Modifier.fillMaxWidth().height(70.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else Cover(n.id, Modifier.fillMaxWidth().height(48.dp))
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row { Icon(catIcon(n.category), n.category, tint = MaterialTheme.colorScheme.primary); if (n.pinned) Icon(Icons.Default.Star, "Pinned") }
            Text(n.title.ifBlank { "Untitled" }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(plain(n.body), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
    }

val templates = listOf(
    "Study" to "# Topic\n\n• Key points\n\n☐ Revise",
    "Meeting" to "# Agenda\n\n• \n\n☐ Next steps",
    "Planner" to "# Today\n\n☐ Morning\n☐ Afternoon\n☐ Evening",
    "To-do" to "☐ Task 1\n☐ Task 2"
)

@Composable
fun Home(name: String, notes: List<Note>, tasks: List<Task>, saveTask: (Task) -> Unit, goTab: (Int) -> Unit, open: (Int) -> Unit, openFolder: (String) -> Unit, use: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greet = if (hour < 12) "Good morning," else if (hour < 17) "Good afternoon," else "Good evening,"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(greet); Title(name) }
            Image(painterResource(R.drawable.cat_sit), null, Modifier.size(96.dp))
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), shape = round, singleLine = true, placeholder = { Text("Search your notes...") })
        if (query.isNotBlank()) {
            val found = notes.filter { it.title.contains(query, true) || plain(it.body).contains(query, true) || it.tags.contains(query, true) }
            if (found.isEmpty()) Text("No matching notes")
            found.forEach { NoteCard(it, Modifier.fillMaxWidth(), open) }
        } else {
            val pinned = notes.filter { it.pinned }
            if (pinned.isNotEmpty()) {
                Heading("Pinned Notes")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pinned.forEach { NoteCard(it, Modifier.width(200.dp), open) }
                }
            }
            val now = Calendar.getInstance()
            val today = now.get(Calendar.YEAR) * 10000 + (now.get(Calendar.MONTH) + 1) * 100 + now.get(Calendar.DAY_OF_MONTH)
            val upcoming = tasks.filter { !it.done && it.day >= today }.take(3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Heading("Upcoming Tasks") }
                TextButton({ goTab(3) }) { Text("See all →") }
            }
            if (upcoming.isEmpty()) Text("No upcoming tasks")
            upcoming.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(false, { saveTask(t.copy(done = true)) })
                    Text(t.title, Modifier.weight(1f))
                    Text(if (t.day == today) "Today" else "${t.day % 100}/${t.day / 100 % 100}")
                }
            }
            Heading("Quick Actions")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val actions = listOf(Triple("New Note", Icons.Default.Add, { use("") }),
                    Triple("New Task", Icons.Default.CheckCircle, { goTab(3) }),
                    Triple("Templates", Icons.Default.List, { goTab(5) }),
                    Triple("Search", Icons.Default.Search, { goTab(6) }))
                actions.forEach { (label, icon, click) ->
                    Card(click, Modifier.weight(1f), shape = round) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            Heading("Recent Notes")
            if (notes.isEmpty()) Text("Your ideas start here. Tap New to write.")
            notes.take(3).forEach { NoteCard(it, Modifier.fillMaxWidth(), open) }
            Heading("Your Collections")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.forEach { c ->
                    Card({ openFolder(c) }, Modifier.width(104.dp), shape = round) {
                        Column(Modifier.padding(14.dp)) {
                            Icon(catIcon(c), null, tint = MaterialTheme.colorScheme.primary); Text(c); Text("${notes.count { it.category == c }}")
                        }
                    }
                }
            }
            Heading("Templates")
            Chips(templates.map { it.first }, "") { name -> use(templates.first { it.first == name }.second) }
        }
    }
}

@Composable
fun Library(notes: List<Note>, path: String, go: (String) -> Unit, folder: String, pick: (String) -> Unit, open: (Int) -> Unit) =
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Title("All Notes")
        Chips(listOf("All") + categories, folder, pick)
        if (path.isNotEmpty()) TextButton({ go(path.substringBeforeLast('/', "")) }) { Text("Back from $path") }
        val prefix = if (path.isEmpty()) "" else "$path/"
        val children = notes.filter { it.folder.startsWith(prefix) && it.folder.length > prefix.length }
            .map { it.folder.removePrefix(prefix).substringBefore('/') }.distinct()
        if (children.isNotEmpty()) Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            children.forEach { child ->
                val full = prefix + child
                Card({ go(full) }, Modifier.fillMaxWidth(), shape = round) {
                    Row(Modifier.padding(14.dp)) {
                        Text("📁 $child", Modifier.weight(1f))
                        Text("${notes.count { it.folder == full || it.folder.startsWith("$full/") }} notes")
                    }
                }
            }
        }
        val shown = notes.filter { (folder == "All" || it.category == folder) && (path.isEmpty() || it.folder == path) }
        if (shown.isEmpty()) {
            Cover(0, Modifier.fillMaxWidth().height(140.dp))
            Text("Nothing in this folder yet.")
        }
        LazyVerticalGrid(GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(shown, key = { it.id }) { NoteCard(it, Modifier.height(190.dp), open) }
        }
    }

@Composable
fun CalendarScreen(tasks: List<Task>, save: (Task) -> Unit, delete: (Task) -> Unit) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("") }
    fun key(c: Calendar, d: Int) = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + d
    val now = Calendar.getInstance()
    val today = key(now, now.get(Calendar.DAY_OF_MONTH))
    val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) }
    val selected = if (picked == 0) today else picked
    val blanks = month.get(Calendar.DAY_OF_WEEK) - 1
    val cells = List(blanks) { 0 } + (1..month.getActualMaximum(Calendar.DAY_OF_MONTH)).toList()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Title("Tasks")
        var view by rememberSaveable { mutableStateOf("Calendar") }
        Chips(listOf("Calendar", "Board", "Stats"), view) { view = it }
        if (view == "Stats") TaskStats(tasks)
        if (view == "Board") listOf("Today and overdue" to tasks.filter { !it.done && it.day <= today },
            "Upcoming" to tasks.filter { !it.done && it.day > today }, "Done" to tasks.filter { it.done }).forEach { (label, list) ->
            Card(Modifier.fillMaxWidth(), shape = round) {
                Column(Modifier.padding(12.dp)) {
                    Heading("$label (${list.size})")
                    list.forEach { t -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(t.done, { save(t.copy(done = it)) }); Text(t.title) } }
                }
            }
        }
        if (view != "Calendar") return@Column
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton({ offset-- }) { Text("‹") }
            Text(String.format("%tB %tY", month, month), Modifier.weight(1f), textAlign = TextAlign.Center)
            TextButton({ offset++ }) { Text("›") }
        }
        cells.chunked(7).forEach { week ->
            Row {
                (week + List(7 - week.size) { 0 }).forEach { d ->
                    val k = key(month, d)
                    Surface(Modifier.weight(1f).height(40.dp).clickable(enabled = d != 0) { picked = k }, shape = round,
                        color = if (d != 0 && k == selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent) {
                        Box(contentAlignment = Alignment.Center) {
                            if (d != 0) Text(if (tasks.any { it.day == k }) "$d•" else "$d")
                        }
                    }
                }
            }
        }
        Heading("Tasks on ${selected % 100}/${selected / 100 % 100}")
        tasks.filter { it.day == selected }.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(t.done, { save(t.copy(done = it)) })
                Text(t.title, Modifier.weight(1f))
                TextButton({ delete(t) }) { Text("Delete") }
            }
        }
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), shape = round, placeholder = { Text("New task") })
        Button({ save(Task(title = text.trim(), day = selected)); text = "" }, enabled = text.isNotBlank()) { Text("Add task") }
    }
}

@Composable
private fun Section(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), shape = round) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(title, Modifier.weight(1f).padding(start = 14.dp))
            Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, if (open) "Collapse" else "Expand")
        }
        if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Profile(name: String, email: String, logout: () -> Unit, status: String, sync: () -> Unit, notes: List<Note>, tasks: List<Task>,
            archived: List<Note>, dark: Boolean, setDark: (Boolean) -> Unit, templatesScreen: () -> Unit, restore: (Note) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var message by remember { mutableStateOf("") }
    val done = tasks.count { it.done }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Title("Profile")
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.cat_sleep), null, Modifier.size(110.dp)); Heading(name); Text(email)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Notes" to notes.size, "Tasks" to tasks.size, "Done" to done).forEach { (label, n) ->
                Card(Modifier.weight(1f), shape = round) { Column(Modifier.padding(14.dp)) { Title("$n"); Text(label) } }
            }
        }
        Section("My Activity", Icons.Default.DateRange) {
            Text("${notes.count { it.pinned }} pinned, ${archived.size} archived, $done tasks completed")
            categories.forEach { c -> Text("$c: ${notes.count { it.category == c }} notes") }
        }
        Section("Achievements", Icons.Default.Star) {
            listOf("First note" to notes.isNotEmpty(), "10 notes" to (notes.size >= 10),
                "First task done" to (done > 0), "10 tasks done" to (done >= 10)).forEach { (label, earned) ->
                Text((if (earned) "✓ " else "🔒 ") + label)
            }
        }
        Section("Templates", Icons.Default.List) { Button(templatesScreen) { Text("Browse templates") } }
        Section("Archive", Icons.Default.Delete) {
            if (archived.isEmpty()) Text("Archive is empty")
            archived.forEach { n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n.title.ifBlank { "Untitled" }, Modifier.weight(1f))
                    TextButton({ restore(n) }) { Text("Restore") }
                }
            }
        }
        Heading("Settings")
        Section("Appearance", Icons.Default.Settings) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Dark mode", Modifier.weight(1f)); Switch(dark, setDark) }
        }
        Section("Notifications", Icons.Default.Notifications) {
            Button({
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + context.packageName)))
            }) { Text("Open phone settings for Nexora") }
        }
        Section("Sync & Backup", Icons.Default.Refresh) {
            Text("Notes sync to your account. Tasks and images stay on this phone.")
            Button(sync) { Text("Sync now") }
            Text(status)
        }
        Section("Privacy & Security", Icons.Default.Lock) {
            Button({
                com.google.firebase.auth.FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener { message = if (it.isSuccessful) "Reset link sent to $email" else "Could not send the link" }
            }) { Text("Change password by email") }
            Text(message)
        }
        Section("About Nexora", Icons.Default.Info) { Text("Nexora 1.0. Think. Organize. Create.") }
        OutlinedButton(logout, Modifier.fillMaxWidth()) { Text("Log out") }
    }
}
