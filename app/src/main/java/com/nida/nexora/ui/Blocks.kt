package com.nida.nexora.ui

import org.json.JSONArray
import org.json.JSONObject

data class Block(val type: String = "text", val text: String = "", val checked: Boolean = false,
                 val bold: Boolean = false, val italic: Boolean = false, val under: Boolean = false)

fun encode(list: List<Block>): String = JSONArray(list.map {
    JSONObject().put("t", it.type).put("x", it.text).put("c", it.checked)
        .put("b", it.bold).put("i", it.italic).put("u", it.under)
}).toString()

fun decode(body: String): List<Block> = runCatching {
    val a = JSONArray(body)
    List(a.length()) { a.getJSONObject(it).run {
        Block(getString("t"), getString("x"), optBoolean("c"), optBoolean("b"), optBoolean("i"), optBoolean("u"))
    } }
}.getOrElse {
    // notes written before blocks existed
    body.split("\n").map { l -> when {
        l.startsWith("# ") -> Block("heading", l.drop(2))
        l.startsWith("• ") -> Block("bullet", l.drop(2))
        l.startsWith("☐") -> Block("todo", l.drop(1).trim())
        l.startsWith("☑") -> Block("todo", l.drop(1).trim(), true)
        else -> Block("text", l)
    } }
}.ifEmpty { listOf(Block()) }

fun shareText(body: String) = decode(body).filter { it.type != "image" }.joinToString("\n") {
    when (it.type) { "bullet" -> "• "; "todo" -> if (it.checked) "☑ " else "☐ "; else -> "" } + it.text
}.trim()

fun plain(body: String) = decode(body).filter { it.type != "image" }.joinToString(" ") { it.text }.trim()
