package com.yiyu.app.data.parser

import org.json.JSONArray
import org.json.JSONObject

fun JSONObject.optObj(key: String): JSONObject? = opt(key) as? JSONObject

fun JSONObject.optArr(key: String): JSONArray? = opt(key) as? JSONArray

fun JSONArray.objAt(index: Int): JSONObject? = opt(index) as? JSONObject

fun JSONObject.optText(key: String): String {
    val v = opt(key) ?: return ""
    if (v == JSONObject.NULL) return ""
    val s = v.toString().trim()
    return if (s.equals("null", ignoreCase = true)) "" else s
}

fun JSONObject.optTextOrNull(key: String): String? = optText(key).ifBlank { null }

fun JSONObject.optInt2(key: String, default: Int = 0): Int {
    val v = opt(key) ?: return default
    if (v == JSONObject.NULL) return default
    if (v is Number) return v.toInt()
    return v.toString().replace(",", "").trim().toDoubleOrNull()?.toInt() ?: default
}

fun JSONObject.optLong2(key: String, default: Long = 0L): Long {
    val v = opt(key) ?: return default
    if (v == JSONObject.NULL) return default
    if (v is Number) return v.toLong()
    return v.toString().replace(",", "").trim().toDoubleOrNull()?.toLong() ?: default
}

fun JSONObject.optDouble2(key: String, default: Double = 0.0): Double {
    val v = opt(key) ?: return default
    if (v == JSONObject.NULL) return default
    if (v is Number) return v.toDouble()
    return v.toString().trim().toDoubleOrNull() ?: default
}

fun JSONObject.optBool2(key: String, default: Boolean = false): Boolean {
    val v = opt(key) ?: return default
    if (v == JSONObject.NULL) return default
    if (v is Boolean) return v
    return when (v.toString().trim().lowercase()) {
        "true", "1" -> true
        "false", "0" -> false
        else -> default
    }
}
