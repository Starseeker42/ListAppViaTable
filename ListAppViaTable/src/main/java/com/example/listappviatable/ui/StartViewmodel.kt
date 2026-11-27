package com.example.listappviatable.ui

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.listappviatable.data.ApiHttpException
import com.example.listappviatable.data.ApiResponseException
import com.example.listappviatable.data.DataClasses.SqlListFields
import com.example.listappviatable.data.DataClasses.SqlTableFields
import com.example.listappviatable.data.DataClasses.SqlTables
import com.example.listappviatable.data.ListRepositoryInterface
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

class StartViewmodel(
    private val repository: ListRepositoryInterface,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ListAppUiState(selectedListId = savedStateHandle[SELECTED_LIST_ID]),
    )
    val uiState: StateFlow<ListAppUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    private var deleteJob: Job? = null

    //lädt Listenauswahl
    fun loadLists(benutzer: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    listsDurationMs = null
                )
            }
            try {
                val startedAt = SystemClock.elapsedRealtime()
                val lists = repository.getLists(benutzer)
                val durationMs = SystemClock.elapsedRealtime() - startedAt
                val selectedId = _uiState.value.selectedListId?.takeIf { id -> lists.any { it.id == id } }
                savedStateHandle[SELECTED_LIST_ID] = selectedId
                _uiState.update {
                    it.copy(
                        lists = lists,
                        selectedListId = selectedId,
                        isLoading = false,
                        listsDurationMs = durationMs
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = error.userMessage()) }
            }
        }
    }

    //speichert Schlüsselwert der ausgewählten Liste
    fun selectList(id: Int) {
        if (_uiState.value.lists.any { it.id == id }) {
            savedStateHandle[SELECTED_LIST_ID] = id
            _uiState.update { it.copy(selectedListId = id) }
        }
    }

    //ausgewählte Liste löschen
    fun deleteList(benutzer: String) {

        if(deleteJob?.isActive == true) return

        val id = _uiState.value.selectedListId ?: return

        deleteJob = viewModelScope.launch {
            try {
                repository.deleteList(id)

                //Stand der Maske zurücksetzen
                _uiState.update { state ->
                    state.copy(
                        selectedListId = null,
                        lists = state.lists.filterNot { it.id == id }
                    )

                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("ListDelete", error.userMessage(), error)
                _uiState.update { it.copy(isLoading = false, errorMessage = error.userMessage()) }
            }

            //Listen neu laden
            loadLists(benutzer)
        }
    }

    //lädt Tabellenauswahl
    fun loadTables() {
       if(_uiState.value.tablesLoading) return

       viewModelScope.launch {
           _uiState.update {
               it.copy(
                   tablesLoading = true,
                   tablesError = null
               )
           }

           try{
               val tables = repository.getTables()

               _uiState.update {
                   it.copy(
                       tables = tables,
                       tablesLoading = false
                   )
               }
           } catch (cancelled: CancellationException){
               throw cancelled
           } catch (error: Exception){
               _uiState.update {
                   it.copy(
                       tablesLoading = false,
                       tablesError = error.userMessage()
                   )
               }
           }
       }
    }

    //Spalten zu ausgewählter Tabelle holen
    suspend fun getTableFields(table: SqlTables): List<SqlTableFields> {
        return repository.getTableFields(table.schema, table.name)
    }

    suspend fun saveListRequest(body: JSONObject): Int = repository.saveList(body)

    suspend fun getListFieldsRequest(id: Int): List<SqlListFields> {
        return repository.getListFields(id)
    }

    suspend fun updateListRequest(id: Int, body: JSONObject): Int {
        return repository.updateList(id, body)
    }

    private fun Exception.userMessage(): String = when (this) {
        is ApiHttpException -> "Listen konnten nicht geladen werden (HTTP $statusCode)."
        is ApiResponseException -> "Die API hat ein unerwartetes Listenformat geliefert."
        is SocketTimeoutException -> "Zeitüberschreitung beim Laden der Listen. Bitte erneut versuchen."
        is UnknownHostException -> "Der API-Server wurde nicht gefunden."
        is IOException -> "Keine Verbindung zur API. Bitte Netzwerk und Serveradresse prüfen."
        else -> "Listen konnten nicht geladen werden."
    }
    companion object {
        private const val SELECTED_LIST_ID = "selectedListId"

        fun factory(repository: ListRepositoryInterface) = viewModelFactory {
            initializer {
                StartViewmodel(
                    repository = repository,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }
    }

}
