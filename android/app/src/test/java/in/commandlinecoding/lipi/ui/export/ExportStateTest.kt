package `in`.commandlinecoding.lipi.ui.export

import `in`.commandlinecoding.lipi.scan.Compression
import `in`.commandlinecoding.lipi.scan.ExportFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportStateTest {
    @Test
    fun aNewExportStartsAtBalancedAndPdf() {
        val state = ExportState(title = "Scan")
        assertEquals(Compression.Balanced, state.compression)
        assertEquals(ExportFormat.Pdf, state.format)
    }

    @Test
    fun balancedIsBetweenSmallAndHigh() {
        // The Export screen lists the options in this order, so the default is the middle one.
        val order = Compression.entries.toList()
        assertEquals(listOf(Compression.Small, Compression.Balanced, Compression.High), order)
        assertTrue(Compression.Small.maxSide < Compression.Balanced.maxSide && Compression.Balanced.maxSide < Compression.High.maxSide)
    }
}
