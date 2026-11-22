package com.example.listappviatable.ui.ListView

import android.os.SystemClock
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.listappviatable.data.DataClasses.SqlContentPage
import com.example.listappviatable.data.DataClasses.SqlContentRow
import com.example.listappviatable.data.ListRepositoryInterface
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class ListContentPagingSource(
    private val repository: ListRepositoryInterface,
    private val id: Int,
    private val sortColumn: String?,
    private val ascending: Boolean,
    private val filters: Map<String, String>,
    private val onPageLoaded: (SqlContentPage, Int, Long) -> Unit
) : PagingSource<Int, SqlContentRow>() {

    override suspend fun load(
        params: LoadParams<Int>
    ): LoadResult<Int, SqlContentRow> {
        val page = params.key ?: 1
        return try {
            val startedAt = SystemClock.elapsedRealtime()
            // Jede API-Seite enthält höchstens 100 Zeilen. Auch REFRESH lädt
            // genau eine Seite; initialLoadSize im Pager ist ebenfalls 100.
            val result = repository.getListContentPage(
                id = id,
                page = page,
                sortColumn = sortColumn,
                ascending = ascending,
                filters = filters
            )
            val duration = SystemClock.elapsedRealtime() - startedAt
            currentCoroutineContext().ensureActive()
            if (invalid) return LoadResult.Invalid()
            onPageLoaded(result, page, duration)

            LoadResult.Page(
                data = result.rows,
                prevKey = if (page > 1) page - 1 else null,
                nextKey = if (result.hasMore) page + 1 else null
            )
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            LoadResult.Error(error)

        }
    }

    override fun getRefreshKey(
        state: PagingState<Int, SqlContentRow>
    ): Int? {
        val anchor = state.anchorPosition ?: return null
        val closestPage = state.closestPageToPosition(anchor)
        return closestPage?.prevKey?.plus(1)
            ?: closestPage?.nextKey?.minus(1)
    }
}