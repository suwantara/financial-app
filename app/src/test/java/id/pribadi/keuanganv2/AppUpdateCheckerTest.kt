package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.update.AppUpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regresi perbandingan versi pemeriksa update: dialog update hanya boleh
 * muncul bila versi rilis GitHub lebih baru dari versi terpasang, dengan
 * prefiks "v" dan segmen angka yang tidak seragam.
 */
class AppUpdateCheckerTest {

    @Test
    fun `versi sama tidak dianggap lebih baru`() {
        assertFalse(AppUpdateChecker.isNewer("0.14.0", "v0.14.0"))
        assertFalse(AppUpdateChecker.isNewer("v0.14.0", "0.14.0"))
    }

    @Test
    fun `versi lebih baru terdeteksi lintas segmen`() {
        assertTrue(AppUpdateChecker.isNewer("0.13.1", "v0.14.0"))
        assertTrue(AppUpdateChecker.isNewer("0.14.0", "0.14.1"))
        assertTrue(AppUpdateChecker.isNewer("0.14.0", "1.0.0"))
    }

    @Test
    fun `versi lama tidak memunculkan dialog`() {
        assertFalse(AppUpdateChecker.isNewer("0.14.1", "v0.14.0"))
        assertFalse(AppUpdateChecker.isNewer("1.0.0", "0.99.99"))
    }

    @Test
    fun `segmen hilang diperlakukan nol`() {
        assertTrue(AppUpdateChecker.isNewer("0.14", "0.14.1"))
        assertFalse(AppUpdateChecker.isNewer("0.14.0", "0.14"))
    }
}
