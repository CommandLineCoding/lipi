package `in`.commandlinecoding.lipi.scan

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The pages captured or imported for the document being scanned, before they are cropped, cleaned up and saved.
 * Images are kept as files in the app's cache, so they survive screen changes and are removed when the session ends.
 */
class ScanSession(private val dir: File) {
    private val _pages = MutableStateFlow<List<File>>(emptyList())
    val pages: StateFlow<List<File>> = _pages.asStateFlow()
    private var counter = 0
    private val quads = ConcurrentHashMap<File, PageQuad>()

    private val edits = ConcurrentHashMap<File, PageEdit>()

    private val _target = MutableStateFlow<Long?>(null)

    /** The saved document the pages will be added to, or null for a new document. */
    val target: StateFlow<Long?> = _target.asStateFlow()

    /** Starts a scan whose pages are added to the saved document [documentId] instead of becoming a new one. */
    fun startAppending(documentId: Long) {
        clear()
        _target.value = documentId
    }

    /**
     * Called before a scan for a new document. Pages left from an unfinished scan for a new document stay, but a scan that
     * was meant for a saved document is dropped, so its pages never end up somewhere the user did not choose.
     */
    fun startNewScan() {
        if (_target.value != null) clear()
    }

    /** The filter, sliders and turns the user chose for [file]; the defaults until they change something. */
    fun editOf(file: File): PageEdit = edits[file] ?: PageEdit()

    fun setEdit(file: File, edit: PageEdit) {
        edits[file] = edit
    }

    /** The page outline the user confirmed for [file], if any. */
    fun quadOf(file: File): PageQuad? = quads[file]

    /** The first page whose outline the user has not confirmed yet, or 0 when every page has one (or there are none). */
    fun firstUnconfirmedIndex(): Int = _pages.value.indexOfFirst { quads[it] == null }.coerceAtLeast(0)

    fun setQuad(file: File, quad: PageQuad) {
        quads[file] = quad
    }

    /** Drops one page and its image, for example when the user retakes it. */
    fun remove(file: File) {
        quads.remove(file)
        edits.remove(file)
        _pages.update { it - file }
        file.delete()
    }

    /** A new, empty file for the next raw page image. */
    @Synchronized
    fun newRawFile(): File {
        dir.mkdirs()
        counter += 1
        return File(dir, "raw-${System.nanoTime()}-$counter.jpg")
    }

    fun add(file: File) {
        _pages.update { it + file }
    }

    /** Copies an image the user picked into the session. Returns false if it could not be read. */
    suspend fun addImported(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val target = newRawFile()
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext false
            input.use { source -> target.outputStream().use { source.copyTo(it) } }
            add(target)
            true
        } catch (e: java.io.IOException) {
            target.delete()
            false
        }
    }

    /** Throws away every page of the session and its files. */
    fun clear() {
        _pages.value.forEach { it.delete() }
        _pages.value = emptyList()
        quads.clear()
        edits.clear()
        _target.value = null
        dir.listFiles()?.forEach { it.delete() }
    }
}
