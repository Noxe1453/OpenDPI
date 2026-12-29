package com.opendpi.app.data

import com.opendpi.app.model.AppSettings
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeHelperTest {

    @Test
    fun encodesCompactConfigIntoValidQrMatrix() {
        val compact = ConfigSerializer.exportCompactJson(AppSettings())
        val matrix = QrCodeHelper.encodeMatrix(compact)
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 21)
        // Top-left finder pattern corner is always dark
        assertTrue(matrix.get(0, 0))
        // Compact JSON must remain round-trip importable
        val parsed = ConfigSerializer.importFromJson(compact)
        assertTrue(parsed.isSuccess)
    }
}
