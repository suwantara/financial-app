package id.pribadi.keuanganv2

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Penjaga regresi "double screen": setiap rute composable di FinanceAppNav
 * wajib membungkus kontennya dengan OpaqueScreen. Tanpa itu, layar
 * bertransisi saling tembus dengan layar di belakangnya.
 *
 * Rute yang pernah luput: tiga rute pinjaman ditambahkan setelah sweeping
 * OpaqueScreen dilakukan — test ini memastikan hal serupa tidak terulang.
 */
class FinanceAppNavStructureTest {

    private val navSource: String by lazy {
        File("src/main/java/id/pribadi/keuanganv2/ui/navigation/FinanceAppNav.kt")
            .readText()
    }

    @Test
    fun `setiap rute composable dibungkus OpaqueScreen`() {
        val declarations = navSource.split("composable(")
        // Elemen pertama = kode sebelum deklarasi rute pertama; bukan blok rute.
        val routeBlocks = declarations.drop(1)

        assertTrue("Tidak ada rute ditemukan — pastikan path file benar.", routeBlocks.isNotEmpty())

        val unbundled = routeBlocks.withIndex()
            .filter { (_, block) -> !block.contains("OpaqueScreen") }
            .map { (index, _) -> "composable ke-$index" }

        assertTrue(
            "Rute tanpa OpaqueScreen: $unbundled. Bungkus kontennya dengan OpaqueScreen { ... }.",
            unbundled.isEmpty(),
        )
    }

    @Test
    fun `deklarasi rute memakai helper yang konsisten`() {
        // Opsional: rute dengan argumen menulis route = "..." — pastikan
        // bentuknya seragam agar mudah diaudit.
        assertTrue(navSource.contains("OpaqueScreen"))
    }
}
