package com.example.listappviatable

import com.example.listappviatable.data.ListJsonParser
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RestSqlListRepositoryTest {
    private val sample = """
        [
          {"id":1,"list":"Artikel","table":"KHKArtikel"},
          {"id":2,"list":"Adressen","table":"KHKAdressen"}
        ]
    """.trimIndent()

    @Test
    fun apiNamesAreMappedToExistingDataClass() {
        val lists = ListJsonParser.parse(sample)
        assertEquals(2, lists.size)
        assertEquals(1, lists[0].id)
        assertEquals("Artikel", lists[0].liste)
        assertEquals("KHKArtikel", lists[0].tabelle)
        assertEquals("Adressen", lists[1].liste)
    }

    @Test
    fun emptyArrayIsAValidResult() {
        assertTrue(ListJsonParser.parse("[]").isEmpty())
    }

    @Test
    fun nullNameIsRejectedInsteadOfBeingDisplayedAsNull() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[{"id":1,"list":null,"table":"KHKArtikel"}]""")
        }
    }

    @Test
    fun duplicateIdsAreRejectedToKeepNavigationUnambiguous() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[
                {"id":1,"list":"A","table":"A"},
                {"id":1,"list":"B","table":"B"}
            ]""")
        }
    }

    @Test
    fun missingTableIsRejected() {
        assertThrows(JSONException::class.java) {
            ListJsonParser.parse("""[{"id":1,"list":"Artikel"}]""")
        }
    }
}
