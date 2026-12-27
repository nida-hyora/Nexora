package com.nida.nexora.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.nida.nexora.NotesViewModel
import com.nida.nexora.data.Note
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun NexoraApp(vm: NotesViewModel, dark: Boolean, setDark: (Boolean) -> Unit, name: String, email: String, logout: () -> Unit) {
    val all by vm.notes.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val status by vm.status.collectAsState()
    LaunchedEffect(vm) { vm.sync() }
    val notes = all.filter { !it.archived }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by rememberSaveable { mutableIntStateOf(-1) } // -1 none, 0 new
    var template by rememberSaveable { mutableStateOf("") }
    var folder by rememberSaveable { mutableStateOf("All") }
    var path by rememberSaveable { mutableStateOf("") }
    var templatesOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val open: (Int) -> Unit = { template = ""; editing = it }
    val tabs = listOf("Home" to Icons.Default.Home, "Folders" to Icons.Default.Menu, "New" to Icons.Default.Add,
        "Calendar" to Icons.Default.DateRange, "Profile" to Icons.Default.Person)

    androidx.activity.compose.BackHandler(editing == -1 && tab != 0) { tab = 0 }

    Scaffold(containerColor = Color.Transparent, bottomBar = {
        if (editing == -1) NavigationBar {
            tabs.forEachIndexed { i, (name, icon) ->
                NavigationBarItem(tab == i, { if (i == 2) open(0) else tab = i }, { if (i == 2) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) { Icon(icon, name, Modifier.padding(10.dp), tint = Color.White) } else Icon(icon, name) }, label = { Text(name) })
            }
        }
    }) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad).imePadding()) {
            if (editing != -1) {
                val note = if (editing == 0) Note(body = template, folder = path, category = if (folder == "All") "Study" else folder)
                           else all.find { it.id == editing }
                if (note != null) Editor(note,
                    onSave = { vm.save(it); editing = -1 },
                    onCopy = { vm.save(it); editing = -1 },
                    onDelete = { vm.delete(note.id); editing = -1 },
                    onBack = { editing = -1 })
            } else if (searchOpen) {
                Search(notes, tasks, open, { searchOpen = false; tab = 3 }) { searchOpen = false }
            } else if (templatesOpen) {
                Templates({ template = it; templatesOpen = false; editing = 0 }) { templatesOpen = false }
            } else when (tab) {
                0 -> Home(name, notes, tasks, { vm.saveTask(it) }, { if (it == 6) searchOpen = true else if (it == 5) templatesOpen = true else tab = it }, open, { folder = it; tab = 1 }) { template = it; editing = 0 }
                1 -> Library(notes, path, { path = it }, folder, { folder = it }, open)
                3 -> CalendarScreen(tasks, { vm.saveTask(it) }, { vm.deleteTask(it) })
                else -> Profile(name, email, logout, status, { vm.sync() }, notes, tasks, all.filter { it.archived }, dark, setDark, { templatesOpen = true }) { vm.save(it.copy(archived = false)) }
            }
        }
    }
}
