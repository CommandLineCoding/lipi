package `in`.commandlinecoding.lipi.ui.append

import android.content.ContentResolver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import `in`.commandlinecoding.lipi.data.DocumentRepository
import `in`.commandlinecoding.lipi.scan.Compression
import `in`.commandlinecoding.lipi.scan.PageExporter
import `in`.commandlinecoding.lipi.scan.ScanSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AddPhase {
    data class Working(val done: Int, val total: Int) : AddPhase
    /** The pages are in the document [documentId]. */
    data class Added(val documentId: Long) : AddPhase
    data object Failed : AddPhase
}

/**
 * Finishes a scan that was started from a saved document: renders the pages as a new scan's pages would be (at the
 * Balanced strength, the Export screen's default) and adds them after the document's last page.
 */
class AddPagesViewModel(
    private val session: ScanSession,
    private val repository: DocumentRepository,
    resolver: ContentResolver,
) : ViewModel() {
    private val exporter = PageExporter(session, repository, resolver)
    private val _phase = MutableStateFlow<AddPhase>(AddPhase.Working(0, session.pages.value.size))
    val phase: StateFlow<AddPhase> = _phase.asStateFlow()

    init {
        add()
    }

    fun add() {
        val documentId = session.target.value
        val total = session.pages.value.size
        if (documentId == null || total == 0) {
            _phase.value = AddPhase.Failed
            return
        }
        _phase.value = AddPhase.Working(0, total)
        viewModelScope.launch {
            _phase.value = withContext(Dispatchers.IO) {
                val pages = exporter.render(Compression.Balanced) { done, all -> _phase.value = AddPhase.Working(done, all) }
                when {
                    pages == null -> AddPhase.Failed
                    !repository.appendPages(documentId, pages.map { it.file }) -> {
                        pages.forEach { it.file.delete() }
                        AddPhase.Failed
                    }
                    else -> {
                        session.clear()
                        AddPhase.Added(documentId)
                    }
                }
            }
        }
    }
}
