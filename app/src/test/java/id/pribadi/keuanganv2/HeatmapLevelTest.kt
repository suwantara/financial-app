package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.ui.components.heatmapLevel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regresi ambang intensitas heatmap setahun: level menentukan warna sel,
 * jadi batas 25/50/75% harus tepat dan nominal nol/negatif selalu level 0.
 */
class HeatmapLevelTest {

    @Test
    fun `nominal nol atau negatif selalu level 0`() {
        assertEquals(0, heatmapLevel(0L, 1_000_000L))
        assertEquals(0, heatmapLevel(-5_000L, 1_000_000L))
    }

    @Test
    fun `puncak nol membuat semua sel level 0`() {
        assertEquals(0, heatmapLevel(250_000L, 0L))
    }

    @Test
    fun `ambang 25 persen tepat memisahkan level 1 dan 2`() {
        // 249_999/1_000_000 = 24,999% -> 1; 250_000/1_000_000 = 25% -> 2
        assertEquals(1, heatmapLevel(249_999L, 1_000_000L))
        assertEquals(2, heatmapLevel(250_000L, 1_000_000L))
    }

    @Test
    fun `ambang 50 persen tepat memisahkan level 2 dan 3`() {
        assertEquals(2, heatmapLevel(499_999L, 1_000_000L))
        assertEquals(3, heatmapLevel(500_000L, 1_000_000L))
    }

    @Test
    fun `ambang 75 persen tepat memisahkan level 3 dan 4`() {
        assertEquals(3, heatmapLevel(749_999L, 1_000_000L))
        assertEquals(4, heatmapLevel(750_000L, 1_000_000L))
    }

    @Test
    fun `puncak tahun adalah level tertinggi`() {
        assertEquals(4, heatmapLevel(1_000_000L, 1_000_000L))
    }
}
