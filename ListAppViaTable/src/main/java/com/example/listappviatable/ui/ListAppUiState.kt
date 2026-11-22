package com.example.listappviatable.ui

import com.example.listappviatable.data.DataClasses.SqlTables
import com.example.listappviatable.data.DataClasses.SqlList

data class ListAppUiState(
    val lists: List<SqlList> = emptyList(),
    val selectedListId: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val tables: List<SqlTables> = emptyList(),
    val tablesLoading: Boolean = false,
    val tablesError: String? = null,
    val contentLoading: Boolean = false,
    val contentError: String? = null,
    val contentDurationMs: Long? = null,
    val listsDurationMs: Long? = null,
    val filterVisible: Boolean = false,
) {
    val selectedList: SqlList?
        get() = lists.firstOrNull { it.id == selectedListId }
}
