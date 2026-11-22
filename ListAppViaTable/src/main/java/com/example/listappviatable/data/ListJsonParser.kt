package com.example.listappviatable.data

import com.example.listappviatable.data.DataClasses.SqlList as ListDefinition
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object ListJsonParser {
    fun parse(json: String): List<ListDefinition> {
        val array = JSONArray(json)
        val ids = mutableSetOf<Int>()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val id = item.get("id").toString().toIntOrNull()
                ?: throw JSONException("id muss eine Ganzzahl im Int-Bereich sein.")
            if (!ids.add(id)) throw JSONException("Doppelte Listen-ID: $id")
            ListDefinition(
                id = id,
                liste = item.requiredString("list"),
                schema = item.requiredString("schema"),
                tabelle = item.requiredString("table"),
                besitzer = item.requiredString("besitzer"),
                sichtbarkeit = item.requiredString("sichtbarkeit"),
            )
        }
    }

    private fun JSONObject.requiredString(key: String): String =
        get(key) as? String ?: throw JSONException("$key muss eine Zeichenfolge sein.")
}
