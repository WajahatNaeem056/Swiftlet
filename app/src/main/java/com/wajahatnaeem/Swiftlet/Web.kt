package com.wajahatnaeem.Swiftlet

import org.json.JSONArray
import org.json.JSONObject

data class Mark(val url: String, val title: String)

fun marksToJson(marks: List<Mark>) = JSONArray(marks.map { JSONObject().put("u", it.url).put("t", it.title) })

fun marksFromJson(text: String): List<Mark> = runCatching {
    val a = JSONArray(text)
    (0 until a.length()).map { a.getJSONObject(it) }.map { Mark(it.getString("u"), it.optString("t")) }
        .filter { it.url.startsWith("http") }
}.getOrDefault(emptyList())
