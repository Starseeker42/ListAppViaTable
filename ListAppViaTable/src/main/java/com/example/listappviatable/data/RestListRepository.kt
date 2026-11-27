package com.example.listappviatable.data

import android.os.SystemClock
import android.util.Log
import androidx.core.net.toUri
import com.example.listappviatable.data.DataClasses.CONTENT_PAGE_SIZE
import com.example.listappviatable.data.DataClasses.SqlContentPage
import com.example.listappviatable.data.DataClasses.SqlContentRow
import com.example.listappviatable.data.DataClasses.SqlTableFields
import com.example.listappviatable.data.DataClasses.SqlList
import com.example.listappviatable.data.DataClasses.SqlListColumn
import com.example.listappviatable.data.DataClasses.SqlListFields
import com.example.listappviatable.data.DataClasses.SqlTables
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ApiHttpException(
    val statusCode: Int,
    message: String = "API antwortet mit HTTP $statusCode."
) : IOException(message)

class ApiResponseException(cause: Throwable) : IOException("Die API-Antwort entspricht nicht dem Listenformat.", cause)

//Netzwerk und JSON-Verarbeitung laufen außerhalb des UI-Threads.
class RestListRepository(
    baseUrl: String = ApiConfig.BASE_URL,
    private  val baseURLProvider: () -> String = { baseUrl},
    private val tokenProvider: () -> String?,
    private val connectionFactory: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    },
) : ListRepositoryInterface {

    private fun HttpURLConnection.addAuthHeader() {
        val token = tokenProvider()
            ?.takeIf { it.isNotBlank() }
            ?: throw ApiHttpException(
                401,
                "Bitte erneut anmelden."
            )

        setRequestProperty(
            "Authorization",
            "Bearer $token"
        )
    }

    //alle Listendefinitionen holen
    override suspend fun getLists(benutzer: String): List<SqlList> = withContext(Dispatchers.IO) {
        val listsUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/Lists"
        )

        require(
            listsUrl.protocol == "http" ||
                    listsUrl.protocol == "https"
        )

        val connection = connectionFactory(listsUrl)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val startedAt = SystemClock.elapsedRealtime()

            val status = connection.responseCode

            val headersReceivedAt  = SystemClock.elapsedRealtime()

            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val bodyReadAt = SystemClock.elapsedRealtime()

            val array = JSONArray(json)

            val result: List<SqlList> = (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlList(
                    id = item.getInt("id"),
                    liste = item.getString("liste"),
                    schema = item.getString("schema"),
                    tabelle = item.getString("tabelle"),
                    besitzer = item.getString("besitzer"),
                    sichtbarkeit = item.getString("sichtbarkeit"),
                )
            }
            val parsedAt = SystemClock.elapsedRealtime()

            Log.d(
                "ListTiming",
                "Table-Version: " +
                        "bis HTTP-Status=${headersReceivedAt - startedAt} ms, " +
                        "Antwort lesen=${bodyReadAt - headersReceivedAt} ms, " +
                        "JSON verarbeiten=${parsedAt - bodyReadAt} ms, " +
                        "Gesamt=${parsedAt - startedAt} ms"
            )


            result
        } finally {
            connection.disconnect()
        }
    }

    //Spalteninformationen zu ausgewählter Liste holen
    override suspend fun getListFields(id: Int): List<SqlListFields>  = withContext(Dispatchers.IO) {
        val listsUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/"+ id +"/ListFields"
        )

        require(
            listsUrl.protocol == "http" ||
                    listsUrl.protocol == "https"
        )

        val connection = connectionFactory(listsUrl)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlListFields(
                    id = item.getInt("id"),
                    listenID = item.getInt("listenId"),
                    spalte = item.getString("spalte"),
                    titel = item.getString("titel"),
                    datentyp = item.getString("datentyp"),
                    spaltennummer = item.getInt("spaltennummer"),
                    orientierung = item.getString("orientierung"),
                    breite = item.getInt("breite"),
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    //Tabellen in Datenbank holen
    override suspend fun getTables(): List<SqlTables> = withContext(Dispatchers.IO) {
        val tablesUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables"
        )

        require(
            tablesUrl.protocol == "http" ||
                    tablesUrl.protocol == "https"
        )

        val connection = connectionFactory(tablesUrl)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlTables(
                    schema = item.getString("schema"),
                    name = item.getString("name")
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    //Spalteninformationen zu ausgewählter Tabelle holen
    override suspend fun getTableFields(schema: String, table: String): List<SqlTableFields> = withContext(Dispatchers.IO) {
        val tablesUrl = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/" + schema + "/" + table + "/columns"
        )

        require(
            tablesUrl.protocol == "http" ||
                    tablesUrl.protocol == "https"
        )

        val connection = connectionFactory(tablesUrl)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )
            connection.addAuthHeader()

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val array = JSONArray(json)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                SqlTableFields(
                    name = item.getString("name"),
                    dataType = item.getString("dataType"),
                    maxLength = item.getInt("maxLength"),
                    nullable = item.getBoolean("nullable")
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    //Liste neu anlegen
    override suspend fun saveList(body: JSONObject): Int = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/WriteList"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty(
                "Content-Type", "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(body.toString()) }

            val status = connection.responseCode
            Log.d("ApiWrite", "${connection.requestMethod} $url → HTTP $status")
            if (status !in 200..299) {
                val response = connection.errorStream
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }

                Log.e("ApiWrite", "Antwort: $response")

                throw ApiHttpException(status)
            }

            //connection.checkApiResponse(status)

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            JSONObject(response).getInt("id")
        }  finally {
            connection.disconnect()
        }
    }

    //Liste ändern
    override suspend fun updateList(id: Int, body: JSONObject): Int = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/"+ id +"/UpdateList"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty(
                "Content-Type", "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(body.toString()) }

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            JSONObject(response).getInt("id")
        } finally {
            connection.disconnect()
        }
    }

    //Liste löschen
    override suspend fun deleteList(id: Int): Int = withContext(Dispatchers.IO) {
        val url = URL(
            "${baseURLProvider().trimEnd('/')}/api/tables/"+ id +"/DeleteList"
        )
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty(
                "Content-Type", "application/json; charset=utf-8"
            )
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            connection.outputStream
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(id.toString()) }

            val status = connection.responseCode
            connection.checkApiResponse(status)

            val response = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            JSONObject(response).getInt("id")
        } finally {
            connection.disconnect()
        }
    }

    //Liste samt Inhalt holen, seitenweise
    override suspend fun getListContentPage(
        id: Int,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage = withContext(Dispatchers.IO) {
        require(id >= 1)
        require(page >= 1)



        val builder = "${baseURLProvider().trimEnd('/')}/api/tables/".toUri().buildUpon()
            .appendPath(id.toString())
            .appendPath("ListContent")
            .appendQueryParameter("page", page.toString())
            .appendQueryParameter("ascending", ascending.toString())

        filters.forEach { (column, value) ->
            if (value.isNotBlank()) {
                builder.appendQueryParameter(
                    "filters[$column]",
                    value
                )
            }
        }

        if (!sortColumn.isNullOrBlank()) {
            builder.appendQueryParameter("sortColumn", sortColumn)
        }

        val url = URL(builder.build().toString())
        require(url.protocol == "http" || url.protocol == "https")
        val connection = connectionFactory(url)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            connection.addAuthHeader()

            val startedAt = SystemClock.elapsedRealtime()

            val status = connection.responseCode

            val headersReceivedAt  = SystemClock.elapsedRealtime()

            connection.checkApiResponse(status)

            val json = connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

            val bodyReadAt = SystemClock.elapsedRealtime()

            val responseObject = JSONObject(json)
            val columnsArray = responseObject.getJSONArray("columns")
            val rowsArray = responseObject.getJSONArray("rows")
            val hasMore = responseObject.getBoolean("hasMore")

            require(rowsArray.length() <= CONTENT_PAGE_SIZE) {
                "Die API liefert mehr als $CONTENT_PAGE_SIZE Datensätze pro Seite."
            }
            require(rowsArray.length() > 0 || !hasMore) {
                "Die API meldet weitere Seiten, liefert aber keine Datensätze."
            }
            if (responseObject.has("page")) {
                require(responseObject.getInt("page") == page) {
                    "Die API hat eine andere Seite als angefordert geliefert."
                }
            }

            val columns = (0 until columnsArray.length()).map { index ->
                val column = columnsArray.getJSONObject(index)
                SqlListColumn(
                    name = column.getString("name"),
                    titel = column.getString("titel"),
                    nummer = column.getInt("nummer"),
                    datentyp = column.getString("datentyp"),
                    breite = column.getInt("breite"),
                    orientierung = column.getString("orientierung")
                )
            }

            val offset = (page - 1L) * CONTENT_PAGE_SIZE
            val rows = (0 until rowsArray.length()).map { rowIndex ->
                val row = rowsArray.getJSONArray(rowIndex)
                require(row.length() == columns.size) {
                    "Zeile und Spaltenmetadaten haben unterschiedliche Längen."
                }
                SqlContentRow(
                    position = offset + rowIndex,
                    values = (0 until row.length()).map { columnIndex ->
                        if (row.isNull(columnIndex)) {
                            null
                        } else {
                            row.get(columnIndex).toString()
                        }
                    }
                )
            }

            val result = SqlContentPage(
                columns = columns,
                rows = rows,
                hasMore = hasMore
            )

            val parsedAt = SystemClock.elapsedRealtime()
            Log.d(
                "ListTiming",
                "Page=$page, " +
                        "bis HTTP-Status=${headersReceivedAt - startedAt} ms, " +
                        "Antwort lesen=${bodyReadAt - headersReceivedAt} ms, " +
                        "JSON verarbeiten=${parsedAt - bodyReadAt} ms, " +
                        "Gesamt=${parsedAt - startedAt} ms"
            )
            result
        } finally {
            connection.disconnect()
        }
    }
}

private fun HttpURLConnection.checkApiResponse(status: Int) {
    if (status in 200..299) return

    val body = errorStream
        ?.bufferedReader(Charsets.UTF_8)
        ?.use { it.readText() }
        .orEmpty()

    throw ApiHttpException(
        statusCode = status,
        message = parseApiError(body, status)
    )
}

private fun parseApiError(body: String, status: Int): String {
    val fallback = "API antwortet mit HTTP $status."

    if (body.isBlank()) return fallback

    val response = try {
        org.json.JSONTokener(body).nextValue()
    } catch (_: org.json.JSONException) {
        return fallback
    }

    return when (response) {
        // BadRequest("Fehlermeldung"), als Text oder JSON-String
        is String -> response.takeIf { it.isNotBlank() } ?: fallback

        is JSONObject -> {
            val errors = response.optJSONObject("errors")
            val messages = mutableListOf<String>()

            // Automatische Validierungsfehler von ASP.NET Core
            if (errors != null) {
                for (key in errors.keys()) {
                    val entries = errors.optJSONArray(key) ?: continue

                    for (index in 0 until entries.length()) {
                        messages.add(entries.getString(index))
                    }
                }
            }

            messages.takeIf { it.isNotEmpty() }?.joinToString("\n")
                ?: response.optString("message").takeIf { it.isNotBlank() }
                ?: response.optString("detail").takeIf { it.isNotBlank() }
                ?: response.optString("title").takeIf { it.isNotBlank() }
                ?: fallback
        }

        else -> fallback
    }
}

fun Throwable.userMessage(): String = when (this) {
    is ApiHttpException ->
        message ?: "Die API hat einen Fehler gemeldet."

    is java.net.SocketTimeoutException ->
        "Zeitüberschreitung. Bitte erneut versuchen."

    is java.net.UnknownHostException ->
        "Der API-Server wurde nicht gefunden."

    is java.net.ConnectException ->
        "Der API-Server ist nicht erreichbar."

    is IOException ->
        "Verbindung fehlgeschlagen. Bitte Netzwerk und Server prüfen."

    is IllegalArgumentException ->
        "Bitte prüfe die eingegebenen Werte."

    else ->
        "Ein unerwarteter Fehler ist aufgetreten."
}