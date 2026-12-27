package com.nida.nexora

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nida.nexora.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = NoteDb.get(app).dao()
    private val uid = FirebaseAuth.getInstance().currentUser!!.uid
    private val cloud = FirebaseFirestore.getInstance().collection("users").document(uid).collection("notes")
    val notes = dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = dao.tasks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val status = MutableStateFlow("")

    fun saveTask(t: Task) = viewModelScope.launch { dao.saveTask(t) }
    fun deleteTask(t: Task) = viewModelScope.launch { dao.deleteTask(t) }

    fun save(n: Note) = viewModelScope.launch {
        val note = if (n.remoteId.isEmpty()) n.copy(remoteId = UUID.randomUUID().toString()) else n
        val row = dao.save(note)
        schedule(getApplication(), if (note.id == 0) row.toInt() else note.id, note.title, if (note.archived) 0 else note.reminder)
        push(note)
    }

    fun delete(id: Int) = viewModelScope.launch {
        val old = dao.snapshot().find { it.id == id }
        schedule(getApplication(), id, "", 0)
        dao.delete(id)
        if (old != null && old.remoteId.isNotEmpty())
            cloud.document(old.remoteId).set(mapOf("deleted" to true, "updatedAt" to System.currentTimeMillis()))
    }

    // Firestore queues writes while offline, so they are not awaited
    private fun push(n: Note) {
        cloud.document(n.remoteId).set(mapOf(
            "title" to n.title, "body" to n.body, "category" to n.category, "pinned" to n.pinned,
            "archived" to n.archived, "updatedAt" to n.updatedAt, "tags" to n.tags,
            "folder" to n.folder, "reminder" to n.reminder, "deleted" to false))
    }

    /** Two-way merge: the newest edit of each note wins. */
    fun sync() = viewModelScope.launch {
        status.value = "Syncing..."
        status.value = runCatching {
            val remote = cloud.get().await().documents.associateBy { it.id }
            val local = dao.snapshot()
            val byId = local.associateBy { it.remoteId }
            for ((key, d) in remote) {
                val mine = byId[key]
                val time = d.getLong("updatedAt") ?: 0
                if (mine != null && mine.updatedAt >= time) continue
                if (d.getBoolean("deleted") == true) {
                    if (mine != null) { schedule(getApplication(), mine.id, "", 0); dao.delete(mine.id) }
                    continue
                }
                val note = Note(mine?.id ?: 0, d.getString("title") ?: "", d.getString("body") ?: "",
                    d.getString("category") ?: "Study", d.getBoolean("pinned") == true, d.getBoolean("archived") == true,
                    time, d.getString("tags") ?: "", d.getString("folder") ?: "", d.getLong("reminder") ?: 0, key)
                val row = dao.save(note)
                schedule(getApplication(), mine?.id ?: row.toInt(), note.title, if (note.archived) 0 else note.reminder)
            }
            for (n in local) {
                if (n.remoteId.isEmpty()) {
                    val fresh = n.copy(remoteId = UUID.randomUUID().toString())
                    dao.save(fresh); push(fresh)
                } else if (n.updatedAt > (remote[n.remoteId]?.getLong("updatedAt") ?: 0)) push(n)
            }
            if (cloud.get().await().metadata.isFromCache) "Offline: will sync later" else "Synced"
        }.getOrElse { "Sync failed: ${it.localizedMessage}" }
    }
}
