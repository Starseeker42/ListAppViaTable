package com.example.listappviatable.data

import com.example.listappviatable.data.DataClasses.CONTENT_PAGE_SIZE
import com.example.listappviatable.data.DataClasses.SqlContentPage
import com.example.listappviatable.data.DataClasses.SqlContentRow
import com.example.listappviatable.data.DataClasses.SqlTableFields
import com.example.listappviatable.data.DataClasses.SqlTables
import org.json.JSONObject
import com.example.listappviatable.data.DataClasses.SqlList
import com.example.listappviatable.data.DataClasses.SqlListColumn
import com.example.listappviatable.data.DataClasses.SqlListFields

// Beispieldaten
interface ListRepositoryInterface {
    suspend fun getLists(benutzer: String): List<SqlList>
    suspend fun getListFields(id: Int): List<SqlListFields>
    suspend fun getTables(): List<SqlTables>
    suspend fun getTableFields(schema: String, table: String): List<SqlTableFields>
    suspend fun saveList(body: JSONObject): Int
    suspend fun updateList(id: Int, body: JSONObject): Int
    suspend fun deleteList(id: Int): Int

    suspend fun getListContentPage(
        id: Int,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage
}

// Beispieldaten
class DemoListRepository : ListRepositoryInterface {
    override suspend fun getLists(benutzer: String) = sampleLists
    override suspend fun getListFields(id: Int): List<SqlListFields> =
        listOf(
            SqlListFields(id = 1, listenID = 1, spalte = "Artikelnummer", titel = "Artikelnummer", datentyp = "varchar(31)", spaltennummer = 1, orientierung = "left", breite = 1 ),
            SqlListFields(id = 2, listenID = 1, spalte = "Matchcode", titel = "Matchcode", datentyp = "varchar(50)", spaltennummer = 2, orientierung = "left", breite = 1 ),
            SqlListFields(id = 3, listenID = 1, spalte = "Artikelgruppe", titel = "Artikelgruppe", datentyp = "varchar(10)", spaltennummer = 3, orientierung = "left", breite = 1 )
            )


    companion object {
        val sampleLists = listOf(
            SqlList(id = 1, liste = "Artikel", schema = "dbo", tabelle = "KHKArtikel", "alexander", "Public"),
            SqlList(id = 2,liste = "Kontokorrent", schema = "dbo", tabelle = "KHKKontokorrent","alexander", "Public"),
        )
    }

    override suspend fun getTables(): List<SqlTables> =
        listOf(
            SqlTables("dbo", "KHKArtikel"),
            SqlTables("dbo", "KHKAdressen")
        )

    override suspend fun getTableFields(schema: String, table: String): List<SqlTableFields> =
        listOf(
            SqlTableFields("Artikelnummer", "varchar", 31, false ),
            SqlTableFields("Matchcode", "varchar", 50, true),
            SqlTableFields("Verkaufsmengeneinheit", "varchar", 5, true),
            SqlTableFields("PreiseinheitVK", "smallint", 2, true)
        )

    override suspend fun saveList(body: JSONObject): Int {
        TODO("Preview not implemented")
    }

    override suspend fun updateList(id: Int, body: JSONObject): Int {
        TODO("Preview not implemented")
    }

    override suspend fun deleteList(id: Int): Int {
        TODO("Preview not implemented")
    }

    override suspend fun getListContentPage(
        id: Int,
        page: Int,
        sortColumn: String?,
        ascending: Boolean,
        filters: Map<String, String>
    ): SqlContentPage {
        require(page >= 1)
        val columns = listOf(
            SqlListColumn("Artikelnummer", "Artikelnummer", 1, "varchar", 40, "left"),
            SqlListColumn("Matchcode", "Matchcode", 2, "varchar", 60, "left")
        )
        val source = listOf(
            listOf<String?>("00000111", "GefahrgutTest1"),
            listOf<String?>("00000123", "TestArtikel")
        )
        val sortIndex = columns.indexOfFirst { it.name == sortColumn }
        val ordered = if (sortIndex >= 0) {
            val comparator = compareBy<List<String?>> { it[sortIndex].orEmpty() }
            source.sortedWith(if (ascending) comparator else comparator.reversed())
        } else {
            source
        }
        val offset = (page - 1L) * CONTENT_PAGE_SIZE
        val values = if (offset >= ordered.size) emptyList() else {
            ordered.drop(offset.toInt()).take(CONTENT_PAGE_SIZE)
        }
        return SqlContentPage(
            columns = columns,
            rows = values.mapIndexed { index, row -> SqlContentRow(offset + index, row) },
            hasMore = offset + values.size < ordered.size
        )
    }
}
