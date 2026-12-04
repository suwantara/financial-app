# Design System Kendali

Sumber kebenaran token: `app/src/main/java/id/pribadi/keuanganv2/ui/theme/`.
Dokumen ini mencatat arah desain, skala, dan alasan tiap keputusan.

## Arah desain

Kendali adalah jurnal keuangan pribadi yang dibuka malam hari, setelah
belanja atau saat mengecek tagihan. Karena itu tema tetap gelap: layar tidak
menyilaukan di malam hari dan angka uang berperan sebagai bintang layar.
Identitasnya jurnal yang tenang: permukaan hampir hitam, satu aksen limau
yang bermakna uang masuk dan aksi utama, koral untuk pengeluaran dan bahaya,
lavender untuk langganan dan kartu.

Dial: ENERGY 2 / RHYTHM 2 / MOTION 2.

- ENERGY 2: tegas di angka dan aksi utama, tenang di sekitarnya. Aksen hanya
  di satu titik per layar supaya tetap menjadi aksen.
- RHYTHM 2: satu pola kartu yang konsisten dengan beberapa jeda; tanpa
  variasi dekoratif yang tidak berfungsi.
- MOTION 2: transisi layar 300 ms (tumpukan) dan 200 ms (tab), tanpa animasi
  dekoratif yang berulang.

## Palet dan kontras

Aturan: warna selalu bermakna, sisanya netral. Rasio diukur dengan rumus
WCAG 2.x.

| Token | Hex | Peran | Kontras terukur |
|---|---|---|---|
| Canvas | `#0B0C0E` | latar | - |
| Surface | `#17181B` | kartu | - |
| SurfaceRaised | `#212226` | kartu di atas kartu | - |
| SurfaceMuted | `#292A2E` | chip, kolom isian kecil | - |
| Line | `#2A2B2F` | pemisah dekoratif | 1.38:1 di Canvas (bukan batas kontrol) |
| LineStrong | `#76787A` | batas kontrol dan kartu | 4.42:1 di Canvas, 4.01:1 di Surface |
| Ink | `#F6F7F2` | teks utama | 18.18:1 di Canvas |
| Muted | `#A3A5A2` | teks sekunder | 7.88:1 di Canvas, 7.15:1 di Surface, 5.78:1 di SurfaceMuted |
| Accent | `#B9F55A` | uang masuk, aksi utama | 13.76:1 di Surface |
| Negative | `#FF9087` | pengeluaran, bahaya | 8.11:1 di Surface |
| Lavender | `#AAA2FF` | langganan | 6.62:1 di LavenderSoft |

Aturan non-teks (WCAG 1.4.11): batas kontrol, field, tombol garis, dan kartu
yang dapat diketuk memakai `LineStrong` (minimal 3:1). `Line` hanya untuk
pemisah dekoratif. `MaterialTheme.colorScheme.outline` dipetakan ke
LineStrong supaya seluruh field dan tombol di aplikasi ikut benar tanpa
pengecualian per layar.

Teks lulus WCAG AA dengan margin lebar; tidak ada pasangan teks di bawah
4.5:1.

## Skala spacing

Satu skala: 4, 8, 12, 16, 20, 24 dp. Gutter layar 20 dp, padding kartu 16 dp,
jarak antar-blok 16 dp, jarak antar-baris 8 dp, jarak mikro 4 dp. Nilai di
luar skala (10, 14, 15, 17, 18, 22) dinormalisasi ke tetangga terdekat.

## Skala radius

- 4/8 dp: elemen mikro (bar, chip kecil)
- 12 dp: kontrol (tombol, field, kartu menu)
- 16 dp: kartu kecil di dalam kartu
- 20 dp: kartu utama, sheet, panel besar
- 999 dp: pil (hanya untuk status yang memang berbentuk pil)

## Tipografi

Font sistem Android dengan ketebalan eksplisit. Judul layar besar dan tebal
(headlineMedium/headlineSmall), angka uang memakai skala terbesar di layar,
label kecil huruf besar dengan spasi untuk pemisah bagian. Tidak ada font
khusus yang diunduh: aplikasi tetap ringan dan mengikuti bahasa visual
perangkat, sementara identitas dibawa oleh palet dan komposisi.

## Microcopy

- Bahasa Indonesia, sapaan "Anda", tanpa em dash.
- Tombol menyebut verba dan objek: "Simpan rekening", "Catat transaksi",
  "Unduh & pasang". Bukan "OK" atau "Lanjut" tanpa konteks.
- Empty state menyebut penyebab dan aksi berikutnya, loading menyebut apa
  yang dimuat, error menyebut apa yang gagal dan langkah berikutnya.
- Angka uang selalu berformat Rp dengan pemisah ribuan; nominal negatif
  memakai tanda minus di depan, bukan warna saja.
